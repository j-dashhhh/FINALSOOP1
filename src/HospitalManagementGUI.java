import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;

public class HospitalManagementGUI extends JFrame {
    private static final Color NAVY = new Color(19, 45, 76);
    private static final Color BLUE = new Color(37, 117, 210);
    private static final Color BG = new Color(243, 246, 250);
    private static final Color WHITE = Color.WHITE;
    private static final Color TEXT = new Color(43, 55, 70);
    private static final Color MUTED = new Color(120, 135, 153);
    private static final Path DB = Paths.get("database");

    private final List<String[]> patients = new ArrayList<>();
    private final List<String[]> doctors = new ArrayList<>();
    private final List<String[]> appointments = new ArrayList<>();
    private String currentUsername = "";
    private String currentPatientName = "";
    private String currentRole = "";
    private JPanel contentPanel;

    private DefaultTableModel patientModel = model("Patient ID", "Name", "Age", "Phone", "Username");
    private DefaultTableModel doctorModel = model("Doctor ID", "Doctor Name", "Specialization", "Schedule");
    private DefaultTableModel appointmentModel = model("Appointment ID", "Patient", "Doctor", "Date", "Time", "Reason", "Status");
    private JLabel patientCount, doctorCount, appointmentCount, pendingCount;

    public HospitalManagementGUI() {
        ensureDatabase();
        loadAll();
        setTitle("Kelly and Friends Clinic | Appointment System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1450, 750);
        setMinimumSize(new Dimension(980, 620));
        setLocationRelativeTo(null);
        showLogin();
    }

    private static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private void ensureDatabase() {
        try {
            Files.createDirectories(DB);
            for (String f : new String[]{"users.txt", "patients.txt", "doctors.txt", "appointments.txt"}) {
                Path p = DB.resolve(f);
                if (!Files.exists(p)) Files.createFile(p);
            }
            if (Files.size(DB.resolve("users.txt")) == 0) {
                append("users.txt", new String[]{"admin", "admin123", "ADMIN"});
            }
            if (Files.size(DB.resolve("doctors.txt")) == 0) {
                append("doctors.txt", new String[]{"D1", "Dr. Kelly Santos", "General Medicine", "Mon-Fri, 9:00 AM-5:00 PM"});
                append("doctors.txt", new String[]{"D2", "Dr. Andrea Cruz", "Pediatrics", "Mon-Sat, 10:00 AM-4:00 PM"});
                append("doctors.txt", new String[]{"D3", "Dr. Miguel Reyes", "Dentistry", "Tue-Sat, 9:00 AM-3:00 PM"});
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Cannot prepare database folder: " + e.getMessage());
        }
    }

    private void append(String file, String[] values) throws IOException {
        String line = String.join("|", values).replace("\n", " ").replace("\r", " ");
        Files.write(DB.resolve(file), (line + System.lineSeparator()).getBytes(),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private List<String[]> read(String file, int fields) {
        List<String[]> rows = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(DB.resolve(file))) {
                if (line.trim().isEmpty()) continue;
                String[] a = line.split("\\|", -1);
                if (a.length == fields) rows.add(a);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not read " + file + ": " + e.getMessage());
        }
        return rows;
    }

    private void rewrite(String file, List<String[]> rows) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String[] row : rows) lines.add(String.join("|", row).replace("\n", " ").replace("\r", " "));
        Files.write(DB.resolve(file), lines);
    }

    private void loadAll() {
        patients.clear();
        doctors.clear();
        appointments.clear();
        patients.addAll(read("patients.txt", 5));
        doctors.addAll(read("doctors.txt", 4));
        appointments.addAll(read("appointments.txt", 8));
    }

    private String nextId(List<String[]> rows, String prefix) {
        int max = 0;
        for (String[] r : rows) {
            try { max = Math.max(max, Integer.parseInt(r[0].substring(1)));
            }
            catch (Exception ignored) {}
        }
        return prefix + (max + 1);
    }

    private void showLogin() {
        getContentPane().removeAll();
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(BG);

        JPanel card = new JPanel(new BorderLayout(0, 18));
        card.setBackground(WHITE);
        card.setBorder(new CompoundBorder(new LineBorder(new Color(225,231,238)),
                new EmptyBorder(30, 38, 30, 38)));
        card.setPreferredSize(new Dimension(470, 550));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel("+  KELLY AND FRIENDS CLINIC");
        logo.setFont(new Font("Arial", Font.BOLD, 23));
        logo.setForeground(NAVY);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel sub = new JLabel("CLINIC APPOINTMENT SYSTEM");
        sub.setFont(new Font("Arial", Font.BOLD, 10));
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        heading.add(logo);
        heading.add(Box.createVerticalStrut(7)); heading.add(sub);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JLabel choose = new JLabel("Choose your login");
        choose.setFont(new Font("Arial", Font.BOLD, 19));
        choose.setForeground(TEXT);
        choose.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.add(choose);
        form.add(Box.createVerticalStrut(18));

        ButtonGroup group = new ButtonGroup();
        JRadioButton patientChoice = new JRadioButton("Patient Login", true);
        JRadioButton adminChoice = new JRadioButton("Admin Login");
        styleRadio(patientChoice); styleRadio(adminChoice);
        group.add(patientChoice); group.add(adminChoice);
        JPanel choices = new JPanel(new GridLayout(1,2,10,0));
        choices.setOpaque(false);
        choices.add(patientChoice); choices.add(adminChoice);
        form.add(choices);
        form.add(Box.createVerticalStrut(18));

        JTextField username = createField(22);
        JPasswordField password = new JPasswordField(22);

        styleInput(password);

// Center the fields
        username.setAlignmentX(Component.CENTER_ALIGNMENT);
        password.setAlignmentX(Component.CENTER_ALIGNMENT);

// Center the labels
        JLabel usernameLabel = fieldLabel("Username");
        JLabel passwordLabel = fieldLabel("Password");

        usernameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        passwordLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        form.add(usernameLabel);
        form.add(username);

        form.add(Box.createVerticalStrut(12));

        form.add(passwordLabel);
        form.add(password);

        form.add(Box.createVerticalStrut(20));

        JButton login = createButton("LOGIN", BLUE);
        login.setAlignmentX(Component.CENTER_ALIGNMENT);
        login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        JButton register = createButton("CREATE PATIENT ACCOUNT", NAVY);
        register.setAlignmentX(Component.CENTER_ALIGNMENT);
        register.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        form.add(login); form.add(Box.createVerticalStrut(10)); form.add(register);

        JLabel hint = new JLabel("<html><center>Admin demo account: <b>admin</b> / <b>admin123</b><br>Patient? Create an account to get started.</center></html>");
        hint.setForeground(MUTED);
        hint.setFont(new Font("Arial", Font.PLAIN, 11));
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);

        login.addActionListener(e -> {
            String u = username.getText().trim();
            String p = new String(password.getPassword());
            String role = adminChoice.isSelected() ? "ADMIN" : "PATIENT";
            if (u.isEmpty() || p.isEmpty()) {
                message("Enter your username and password.");
                return;
            }
            String[] user = findUser(u, p, role);
            if (user == null) {
                message("Invalid " + role.toLowerCase() + " username or password.");
                return;
            }
            currentUsername = u;
            currentRole = role;
            currentPatientName = patientNameFor(u);
            showMain();
        });
        register.addActionListener(e -> showRegistration());

        card.add(heading, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(hint, BorderLayout.SOUTH);
        outer.add(card);
        add(outer);
        revalidate(); repaint();
    }

    private void styleRadio(JRadioButton r) {
        r.setOpaque(false);
        r.setForeground(TEXT);
        r.setFont(new Font("Arial", Font.BOLD, 13));
        r.setFocusPainted(false);
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Arial", Font.BOLD, 12));
        l.setForeground(TEXT);
        l.setBorder(new EmptyBorder(0,0,6,0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void styleInput(JTextField f) {
        f.setFont(new Font("Arial", Font.PLAIN, 13));
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 39));
        f.setBorder(new CompoundBorder(new LineBorder(new Color(215,224,234)),
                new EmptyBorder(8,9,8,9)));
        f.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    private JTextField createField(int columns) {
        JTextField f = new JTextField(columns); styleInput(f); return f;
    }

    private String[] findUser(String username, String password, String role) {
        for (String[] u : read("users.txt", 3))
            if (u[0].equalsIgnoreCase(username) && u[1].equals(password) && u[2].equals(role)) return u;
        return null;
    }

    private String patientNameFor(String username) {
        for (String[] p : patients)
            if (p[4].equalsIgnoreCase(username)) return p[1];
        return username;
    }

    private void showRegistration() {
        JTextField name = createField(20), age = createField(20), phone = createField(20), user = createField(20);
        JPasswordField pass = new JPasswordField(20);
        styleInput(pass);
        JPanel p = new JPanel(new GridLayout(0,1,5,5));
        p.add(new JLabel("Full name")); p.add(name);
        p.add(new JLabel("Age")); p.add(age);
        p.add(new JLabel("Phone number")); p.add(phone);
        p.add(new JLabel("Create username")); p.add(user);
        p.add(new JLabel("Create password")); p.add(pass);
        int result = JOptionPane.showConfirmDialog(this, p, "Patient Registration",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;
        String n=name.getText().trim(), a=age.getText().trim(), ph=phone.getText().trim();
        String u=user.getText().trim(), pw=new String(pass.getPassword());
        if (n.isEmpty() || a.isEmpty() || ph.isEmpty() || u.isEmpty() || pw.isEmpty()) {
            message("Please complete all registration fields."); return;
        }
        try {
            int ageValue = Integer.parseInt(a);
            if (ageValue < 1 || ageValue > 120) { message("Enter a valid age.");
                return; }
            for (String[] existing : read("users.txt",3))
                if (existing[0].equalsIgnoreCase(u)) { message("Username already exists.");
                    return; }
            String id = nextId(patients, "P");
            append("patients.txt", new String[]{id,n,a,ph,u});
            append("users.txt", new String[]{u,pw,"PATIENT"});
            loadAll();
            message("Patient account created. You can now log in.");
        } catch (NumberFormatException ex) { message("Age must be a number."); }
        catch (IOException ex) { message("Could not save registration: " + ex.getMessage()); }
    }

    private void showMain() {
        loadAll();
        getContentPane().removeAll();
        setLayout(new BorderLayout());
        add(createSidebar(), BorderLayout.WEST);
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(BG);
        main.add(createTopBar(), BorderLayout.NORTH);
        contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(BG);
        contentPanel.setBorder(new EmptyBorder(24,28,24,28));
        main.add(contentPanel, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);
        showPage("Dashboard");
        revalidate(); repaint();
    }

    private JPanel createSidebar() {
        JPanel side = new JPanel();
        side.setBackground(NAVY);
        side.setPreferredSize(new Dimension(235,0));
        side.setLayout(new BoxLayout(side,BoxLayout.Y_AXIS));
        side.setBorder(new EmptyBorder(25,15,20,15));
        JLabel logo = new JLabel("  ✚  KELLY & FRIENDS");
        logo.setForeground(WHITE);
        logo.setFont(new Font("Arial",Font.BOLD,18));
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sub = new JLabel("     CLINIC APPOINTMENTS");
        sub.setForeground(new Color(164,188,215));
        sub.setFont(new Font("Arial",Font.PLAIN,9));
        sub.setBorder(new EmptyBorder(7,0,35,0));
        side.add(logo); side.add(sub);
        JLabel menu = new JLabel("  MAIN MENU");
        menu.setForeground(new Color(146,169,195));
        menu.setFont(new Font("Arial",Font.BOLD,10));
        menu.setBorder(new EmptyBorder(0,0,12,0));
        side.add(menu);
        addMenu(side,"Dashboard","▦");
        if (currentRole.equals("ADMIN")) {
            addMenu(side,"Patients","♙"); addMenu(side,"Doctors","+");
            addMenu(side,"Appointments","▣");
        } else {
            addMenu(side,"Book Appointment","+");
            addMenu(side,"My Appointments","▣");
        }
        side.add(Box.createVerticalGlue());
        JLabel foot = new JLabel("<html><font color='#A4BCD7'>Kelly and Friends Clinic<br>Appointment System</font></html>");
        foot.setBorder(new EmptyBorder(10,5,0,0)); side.add(foot);
        return side;
    }

    private void addMenu(JPanel side, String name, String icon) {
        JButton b = new JButton(icon + "     " + name);
        b.setFont(new Font("Arial",Font.BOLD,14)); b.setForeground(NAVY); b.setBackground(NAVY);
        b.setHorizontalAlignment(SwingConstants.LEFT); b.setBorder(new EmptyBorder(14,15,14,10));
        b.setFocusPainted(false); b.setMaximumSize(new Dimension(210,48));
        b.setAlignmentX(Component.LEFT_ALIGNMENT); b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> showPage(name));
        side.add(b); side.add(Box.createVerticalStrut(7));
    }

    private JPanel createTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(WHITE);
        bar.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,new Color(225,231,238)),
                new EmptyBorder(18,28,18,28)));
        JLabel title = new JLabel("Kelly and Friends Clinic");
        title.setFont(new Font("Arial",Font.BOLD,19));
        title.setForeground(TEXT);
        JButton logout = createButton("LOG OUT", NAVY);
        logout.addActionListener(e -> { currentUsername="";
            currentRole="";
            showLogin(); });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT,12,0));
        right.setOpaque(false);
        JLabel user = new JLabel((currentRole.equals("ADMIN") ? "Administrator" : currentPatientName) + "  ●");
        user.setForeground(BLUE);
        user.setFont(new Font("Arial",Font.BOLD,12));
        right.add(user);
        right.add(logout);
        bar.add(title,BorderLayout.WEST);
        bar.add(right,BorderLayout.EAST);
        return bar;
    }

    private void showPage(String page) {
        contentPanel.removeAll();
        switch (page) {
            case "Dashboard": contentPanel.add(currentRole.equals("ADMIN") ? adminDashboard() : patientDashboard()); break;
            case "Patients": contentPanel.add(patientPage()); break;
            case "Doctors": contentPanel.add(doctorPage()); break;
            case "Appointments": contentPanel.add(adminAppointmentsPage());
            break;
            case "Book Appointment": contentPanel.add(bookAppointmentPage());
            break;
            case "My Appointments": contentPanel.add(myAppointmentsPage());
            break;
        }
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private JLabel title(String t, String s) {
        JLabel l = new JLabel("<html><div style='font-size:23px; font-weight:bold;color:#26374A;'>"+t+
                "</div><div style='font-size:12px;color:#8492A3;margin-top:6px;'>"+s+"</div></html>");
        l.setBorder(new EmptyBorder(0,0,22,0));
        return l;
    }

    private JPanel whitePanel() {
        JPanel p = new JPanel(new BorderLayout(10,10));
        p.setBackground(WHITE);
        p.setBorder(new CompoundBorder(new LineBorder(new Color(229,235,242)),new EmptyBorder(20,20,20,20)));
        return p;
    }

    private JPanel statCard(String heading, JLabel value, String symbol, Color iconBg, Color iconColor) {
        JPanel card = new JPanel(new BorderLayout(10,10));
        card.setBackground(WHITE);
        card.setBorder(new CompoundBorder(new LineBorder(new Color(229,235,242)),new EmptyBorder(17,17,17,17)));
        JLabel h = new JLabel(heading);
        h.setFont(new Font("Arial",Font.BOLD,11));
        h.setForeground(MUTED);
        value.setFont(new Font("Arial",Font.BOLD,30));
        value.setForeground(TEXT);
        JLabel icon = new JLabel(symbol,SwingConstants.CENTER);
        icon.setFont(new Font("Arial",Font.BOLD,24));
        icon.setForeground(iconColor); icon.setOpaque(true);
        icon.setBackground(iconBg);
        icon.setPreferredSize(new Dimension(52,52));
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left,BoxLayout.Y_AXIS));
        left.add(h);
        left.add(Box.createVerticalStrut(13));
        left.add(value);
        card.add(left,BorderLayout.CENTER);
        card.add(icon,BorderLayout.EAST);
        return card;
    }

    private JPanel adminDashboard() {
        JPanel p = new JPanel(new BorderLayout(0,22));
        p.setBackground(BG);
        p.add(title("Dashboard","Welcome to Kelly and Friends Clinic administration."),BorderLayout.NORTH);
        patientCount=new JLabel(); doctorCount=new JLabel(); appointmentCount=new JLabel(); pendingCount=new JLabel();
        JPanel cards=new JPanel(new GridLayout(1,4,14,0));
        cards.setBackground(BG);
        cards.add(statCard("TOTAL PATIENTS",patientCount,"P",new Color(232,242,255),BLUE));
        cards.add(statCard("TOTAL DOCTORS",doctorCount,"D",new Color(228,247,239),new Color(29,153,105)));
        cards.add(statCard("TOTAL APPOINTMENTS",appointmentCount,"A",new Color(243,235,255),new Color(135,83,197)));
        cards.add(statCard("PENDING REQUESTS",pendingCount,"!",new Color(255,244,224),new Color(205,135,35)));
        JPanel recent=whitePanel();
        JLabel h=new JLabel("Recent Appointments");
        h.setFont(new Font("Arial",Font.BOLD,17));
        h.setForeground(TEXT);
        JTable table=styledTable(appointmentModel);
        refreshAppointmentModel(appointmentModel, appointments, true);
        recent.add(h,BorderLayout.NORTH);
        recent.add(new JScrollPane(table),BorderLayout.CENTER);
        JPanel center=new JPanel(new BorderLayout(0,24));
        center.setBackground(BG);
        center.add(cards,BorderLayout.NORTH);
        center.add(recent,BorderLayout.CENTER);
        p.add(center,BorderLayout.CENTER);
        updateStats();
        return p;
    }

    private JPanel patientDashboard() {
        JPanel p=new JPanel(new BorderLayout(0,22)); p.setBackground(BG);
        p.add(title("Patient Dashboard","Welcome, "+currentPatientName+". Manage your clinic visits here."),BorderLayout.NORTH);
        long mine = appointments.stream()
                .filter(a -> a[1].equalsIgnoreCase(currentUsername))
                .filter(a -> !a[7].equals("CANCELLED"))
                .filter(a -> !a[7].equals("REJECTED"))
                .count();
        long pending=appointments.stream().filter(a->a[1].equalsIgnoreCase(currentUsername)&&a[7].equals("PENDING")).count();
        JPanel cards=new JPanel(new GridLayout(1,2,18,0));
        cards.setBackground(BG);
        cards.add(statCard("MY APPOINTMENTS",new JLabel(""+mine),"A",new Color(232,242,255),BLUE));
        cards.add(statCard("PENDING REQUESTS",new JLabel(""+pending),"!",new Color(255,244,224),new Color(205,135,35)));
        JPanel welcome=whitePanel();
        JLabel msg=new JLabel("<html><h2 style='color:#26374A'>Your health matters to us.</h2><p style='color:#8492A3'>Book an appointment with one of our clinic doctors.</p></html>");
        JButton book=createButton("BOOK AN APPOINTMENT",BLUE);
        book.addActionListener(e->showPage("Book Appointment"));
        welcome.add(msg,BorderLayout.CENTER);
        welcome.add(book,BorderLayout.SOUTH);
        JPanel center=new JPanel(new BorderLayout(0,24));
        center.setBackground(BG);
        center.add(cards,BorderLayout.NORTH);
        center.add(welcome,BorderLayout.CENTER);
        p.add(center,BorderLayout.CENTER);
        return p;
    }

    private void updateStats() {
        if(patientCount!=null) patientCount.setText(""+patients.size());
        if(doctorCount!=null) doctorCount.setText(""+doctors.size());
        if(appointmentCount!=null) appointmentCount.setText(""+appointments.size());
        if(pendingCount!=null) pendingCount.setText(""+appointments.stream().filter(a->a[7].equals("PENDING")).count());
    }

    private JTable styledTable(DefaultTableModel m) {
        JTable t=new JTable(m); t.setRowHeight(38);
        t.setFont(new Font("Arial",Font.PLAIN,13));
        t.setForeground(TEXT);
        t.setBackground(WHITE);
        t.setGridColor(new Color(235,239,244));
        t.setSelectionBackground(new Color(222,237,255));
        t.setSelectionForeground(TEXT);
        t.setShowVerticalLines(false);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setBackground(new Color(240,244,249));
        t.getTableHeader().setForeground(TEXT);
        t.getTableHeader().setFont(new Font("Arial",Font.BOLD,12));
        t.getTableHeader().setPreferredSize(new Dimension(0,40));
        return t;
    }

    private JButton createButton(String text, Color color) {
        JButton b=new JButton(text);
        b.setFont(new Font("Arial",Font.BOLD,12));
        b.setForeground(Color.WHITE);
        b.setBackground(color); b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(11,17,11,17));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JPanel patientPage() {
        JPanel panel=new JPanel(new BorderLayout(15,15));
        panel.setBackground(BG);
        panel.add(title("Patient Management","View registered clinic patients."),BorderLayout.NORTH);
        JPanel body=whitePanel();
        patientModel.setRowCount(0);
        for(String[] p:patients) patientModel.addRow(p);
        JTable table=styledTable(patientModel);
        JTextField search=createField(18);
        JButton find=createButton("Search",BLUE), all=createButton("Show All",NAVY);
        JPanel top=new JPanel(new FlowLayout(FlowLayout.RIGHT));
        top.setOpaque(false);
        top.add(search);
        top.add(find);
        top.add(all);
        find.addActionListener(e->{patientModel.setRowCount(0);
            String q=search.getText().toLowerCase();
            for(String[] p:patients) if(String.join(" ",p).toLowerCase().contains(q)) patientModel.addRow(p);});
        all.addActionListener(e->{search.setText("");
            patientModel.setRowCount(0);
            for(String[] p:patients)patientModel.addRow(p);});
        body.add(top,BorderLayout.NORTH);
        body.add(new JScrollPane(table),BorderLayout.CENTER);
        panel.add(body,BorderLayout.CENTER);
        return panel;
    }

    private JPanel doctorPage() {
        JPanel panel=new JPanel(new BorderLayout(15,15));
        panel.setBackground(BG);
        panel.add(title("Doctor Management","Add and manage clinic doctors and schedules."),BorderLayout.NORTH);
        JPanel body=whitePanel(); JPanel form=new JPanel(new FlowLayout(FlowLayout.LEFT,9,5));form.setBackground(WHITE);
        JTextField name=createField(13), spec=createField(13), schedule=createField(18);
        form.add(new JLabel("Doctor:"));
        form.add(name);form.add(new JLabel("Specialization:"));
        form.add(spec);
        form.add(new JLabel("Schedule:"));
        form.add(schedule);
        JButton add=createButton("+ Add Doctor",BLUE), del=createButton("Delete Selected",new Color(214,72,72));
        form.add(add);
        form.add(del);
        doctorModel.setRowCount(0);for(String[] d:doctors)doctorModel.addRow(d);
        JTable table=styledTable(doctorModel);
        add.addActionListener(e->{String n=name.getText().trim(),s=spec.getText().trim(),sc=schedule.getText().trim();
            if(n.isEmpty()||s.isEmpty()||sc.isEmpty()){
                message("Complete all doctor fields.")
                ;return;
            }
            String[] d={nextId(doctors,"D"),n,s,sc};
            try{
                append("doctors.txt",d);
                doctors.add(d);
                doctorModel.addRow(d);
                name.setText("");
                spec.setText("");
                schedule.setText("");
                updateStats();
                message("Doctor added.");
            }
            catch(IOException ex){message("Save error: "+ex.getMessage());}});
        del.addActionListener(e->{int r=table.getSelectedRow();
            if(r<0){
                message("Select a doctor first.");
                return;
            }
            String id=(String)doctorModel.getValueAt(r,0);
            boolean used=appointments.stream().anyMatch(a->a[3].equals(id)&&!a[7].equals("REJECTED")&&!a[7].equals("CANCELLED"));
            if(used){
                message("This doctor has appointment records and cannot be deleted.");
                return;
            }
            doctors.removeIf(d->d[0].equals(id));
            try{
                rewrite("doctors.txt",doctors);doctorModel.removeRow(r);updateStats();
            }
            catch(IOException ex){message("Delete error: "+ex.getMessage());}});
        body.add(form,BorderLayout.NORTH);
        body.add(new JScrollPane(table),BorderLayout.CENTER);
        panel.add(body,BorderLayout.CENTER);
        return panel;
    }

    private JPanel adminAppointmentsPage() {
        JPanel panel=new JPanel(new BorderLayout(15,15));
        panel.setBackground(BG);
        panel.add(title("Appointment Management","Review requests and update appointment status."),BorderLayout.NORTH);
        JPanel body=whitePanel(); appointmentModel.setRowCount(0);
        refreshAppointmentModel(appointmentModel,appointments,false);
        JTable table=styledTable(appointmentModel);
        JButton approve=createButton("Approve",new Color(29,153,105)), reject=createButton("Reject",new Color(214,72,72));
        JButton complete=createButton("Mark Completed",BLUE), refresh=createButton("Refresh",NAVY);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setOpaque(false);
        actions.add(approve);actions.add(reject);
        actions.add(complete);actions.add(refresh);
        approve.addActionListener(e->changeStatus(table,"APPROVED"));
        reject.addActionListener(e->changeStatus(table,"REJECTED"));
        complete.addActionListener(e->changeStatus(table,"COMPLETED"));
        refresh.addActionListener(e->{loadAll();refreshAppointmentModel(appointmentModel,appointments,false); updateStats();});
        body.add(actions,BorderLayout.NORTH);
        body.add(new JScrollPane(table),BorderLayout.CENTER);
        panel.add(body,BorderLayout.CENTER);return panel;
    }

    private void changeStatus(JTable table,String status) {
        int r=table.getSelectedRow();if(r<0){message("Select an appointment first.");return;}
        String id=(String)appointmentModel.getValueAt(table.convertRowIndexToModel(r),0);
        for(String[] a:appointments)if(a[0].equals(id))a[7]=status;
        try{rewrite("appointments.txt",appointments);
            refreshAppointmentModel(appointmentModel,appointments,false);
            updateStats();
            message("Appointment status updated to "+status+".");}
        catch(IOException ex){message("Could not update appointment: "+ex.getMessage());}
    }

    private void refreshAppointmentModel(DefaultTableModel m,List<String[]> rows,boolean recentOnly) {
        m.setRowCount(0);
        int start=recentOnly?Math.max(0,rows.size()-8):0;
        for(int i=rows.size()-1;i>=start;i--){String[] a=rows.get(i);m.addRow(new Object[]{a[0],a[2],doctorName(a[3]),a[4],a[5],a[6],a[7]});}
    }

    private String doctorName(String id) {
        for(String[] d:doctors)
            if(d[0].equals(id))
                return d[1];
        return "Unknown doctor";
    }

    private JPanel bookAppointmentPage() {
        JPanel panel=new JPanel(new BorderLayout(15,15));
        panel.setBackground(BG);
        panel.add(title("Book an Appointment","Choose a doctor, date and available time."),BorderLayout.NORTH);
        JPanel body=whitePanel();
        JPanel form=new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c=new GridBagConstraints();
        c.insets=new Insets(9,8,9,8);
        c.fill=GridBagConstraints.HORIZONTAL;
        JTextField patient=createField(25);
        patient.setText(currentPatientName);
        patient.setEditable(false);
        JComboBox<String> doctor=new JComboBox<>();
        for(String[] d:doctors)doctor.addItem(d[0]+" - "+d[1]+" ("+d[2]+")");
        JTextField date=createField(25);
        date.setText(LocalDate.now().plusDays(1).toString());
        String[] times={"09:00 AM","09:30 AM","10:00 AM","10:30 AM","11:00 AM","11:30 AM","12:00 NN", "01:00 PM","01:30 PM","02:00 PM","02:30 PM","03:00 PM","03:30 PM","04:00 PM"};
        JComboBox<String> time=new JComboBox<>(times);
        JTextField reason=createField(25);
        int y=0;addFormRow(form,c,y++,"Patient",patient);
        addFormRow(form,c,y++,"Doctor",doctor);
        addFormRow(form,c,y++,"Date (YYYY-MM-DD)",date);
        addFormRow(form,c,y++,"Time",time);
        addFormRow(form,c,y++,"Reason for visit",reason);
        JButton submit=createButton("SUBMIT APPOINTMENT REQUEST",BLUE);
        submit.addActionListener(e->{
            if(doctor.getSelectedItem()==null){message("No doctors are registered yet.");
                return;}
            String dt=date.getText().trim(),rs=reason.getText().trim();
            if(rs.isEmpty()){message("Please enter the reason for your visit.");
                return;}
            try{LocalDate chosen=LocalDate.parse(dt);
                if(chosen.isBefore(LocalDate.now())){message("Choose today or a future date.");
                return;}
                String docId=doctor.getSelectedItem().toString().split(" - ")[0];
                String tm=(String)time.getSelectedItem();
                for(String[] a:appointments)if(a[3].equals(docId)&&a[4].equals(dt)&&a[5].equals(tm)&&!a[7].equals("REJECTED")&&!a[7].equals("CANCELLED")){
                    message("That doctor already has an appointment at this date and time.");
                    return;}
                String[] a={nextId(appointments,"A"),currentUsername,currentPatientName,docId,dt,tm,rs,"PENDING"};
                append("appointments.txt",a);appointments.add(a);
                reason.setText("");
                message("Appointment request submitted. Status: PENDING.");
                showPage("My Appointments");
            }
            catch(DateTimeParseException ex){
                message("Use date format YYYY-MM-DD.");
            }
            catch(IOException ex){
                message("Could not save appointment: "+ex.getMessage());
            }
        });
        JPanel holder=new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(form,BorderLayout.NORTH);
        JPanel btn=new JPanel(new FlowLayout(FlowLayout.LEFT));
        btn.setOpaque(false);
        btn.add(submit);
        holder.add(btn,BorderLayout.SOUTH);
        body.add(holder,BorderLayout.NORTH);
        panel.add(body,BorderLayout.CENTER);
        return panel;
    }

    private void addFormRow(JPanel p, GridBagConstraints c, int y, String label, Component field) {
        c.gridx=0;
        c.gridy=y;
        c.weightx=0;
        p.add(new JLabel(label+":"),c);
        c.gridx=1;
        c.weightx=1;
        p.add(field,c);
    }

    private JPanel myAppointmentsPage() {
        JPanel panel=new JPanel(new BorderLayout(15,15));
        panel.setBackground(BG);
        panel.add(title("My Appointments","View or cancel your appointment requests."),BorderLayout.NORTH);
        JPanel body=whitePanel();DefaultTableModel mine=model("Appointment ID","Doctor","Date","Time","Reason","Status");
        JTable table=styledTable(mine);
        refreshMyAppointments(mine);
        JButton cancel=createButton("Cancel Selected Appointment",new Color(214,72,72));
        JButton refresh=createButton("Refresh",NAVY);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(refresh);
        cancel.addActionListener(e->{int r=table.getSelectedRow();
            if(r<0){message("Select an appointment first.");
            return;
        }
            String id=(String)mine.getValueAt(table.convertRowIndexToModel(r),0);
            for(String[] a:appointments)if(a[0].equals(id)&&a[1].equals(currentUsername)){
                if(a[7].equals("COMPLETED")||a[7].equals("REJECTED")||a[7].equals("CANCELLED")){message("This appointment cannot be cancelled.");
                    return;}
                a[7]="CANCELLED";
            }
            try{
                rewrite("appointments.txt",appointments);refreshMyAppointments(mine);
                message("Appointment cancelled.");
            }
            catch(IOException ex){message("Could not cancel: "+ex.getMessage());}});

        refresh.addActionListener(e->{loadAll();
            refreshMyAppointments(mine);});
        body.add(actions,BorderLayout.NORTH);
        body.add(new JScrollPane(table),BorderLayout.CENTER);
        panel.add(body,BorderLayout.CENTER);
        return panel;
    }

    private void refreshMyAppointments(DefaultTableModel m) {
        m.setRowCount(0);
        for(String[] a:appointments)if(a[1].equalsIgnoreCase(currentUsername))
            m.addRow(new Object[]{a[0],doctorName(a[3]),a[4],a[5],a[6],a[7]});
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this,text,"Kelly and Friends Clinic",JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(()->{
            try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            }
            catch(Exception ignored){}
            new HospitalManagementGUI().setVisible(true);
        });
    }
}