
import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;

public class Database {

    private static final String DB_FOLDER = "database";

    private static final String USER_FILE =
            DB_FOLDER + "/users.txt";

    private static final String PATIENT_FILE =
            DB_FOLDER + "/patients.txt";

    private static final String DOCTOR_FILE =
            DB_FOLDER + "/doctors.txt";

    private static final String APPOINTMENT_FILE =
            DB_FOLDER + "/appointments.txt";

    // Initialize database folder and files
    public static void initialize() {

        try {
            Files.createDirectories(Paths.get(DB_FOLDER));

            String[] files = {
                    USER_FILE,
                    PATIENT_FILE,
                    DOCTOR_FILE,
                    APPOINTMENT_FILE
            };

            for (String filename : files) {
                File file = new File(filename);

                if (!file.exists()) {
                    file.createNewFile();
                }
            }

            // Default admin account
            if (getUsers().isEmpty()) {
                addUser(new String[]{
                        "admin", "admin123", "ADMIN"
                });
            }

            // Default doctors
            if (getDoctors().isEmpty()) {
                addDoctor(new String[]{
                        "D1",
                        "Dr. Kelly Santos",
                        "General Medicine",
                        "Mon-Fri, 9:00 AM-5:00 PM"
                });

                addDoctor(new String[]{
                        "D2",
                        "Dr. Andrea Cruz",
                        "Pediatrics",
                        "Mon-Sat, 10:00 AM-4:00 PM"
                });

                addDoctor(new String[]{
                        "D3",
                        "Dr. Miguel Reyes",
                        "Dentistry",
                        "Tue-Sat, 9:00 AM-3:00 PM"
                });
            }

        } catch (IOException e) {
            throw new RuntimeException(
                    "Database initialization failed: " + e.getMessage(), e
            );
        }
    }

    // Save a record
    private static void saveRecord(
            String filename, String[] data) {

        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(filename, true))) {

            writer.write(String.join("|", data));
            writer.newLine();

        } catch (IOException e) {
            throw new RuntimeException(
                    "Error saving record: " + e.getMessage(), e
            );
        }
    }

    // Load records
    private static ArrayList<String[]> loadRecords(
            String filename, int expectedFields) {

        ArrayList<String[]> records = new ArrayList<>();

        File file = new File(filename);

        if (!file.exists()) {
            return records;
        }

        try (BufferedReader reader =
                     new BufferedReader(new FileReader(file))) {

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] data = line.split("\\|", -1);

                if (data.length == expectedFields
                        && !data[0].isEmpty()) {
                    records.add(data);
                }
            }

        } catch (IOException e) {
            throw new RuntimeException(
                    "Error loading records: " + e.getMessage(), e
            );
        }

        return records;
    }

    // Rewrite a file after deleting or updating records
    private static void rewriteFile(
            String filename, ArrayList<String[]> records) {

        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(filename))) {

            for (String[] record : records) {
                writer.write(String.join("|", record));
                writer.newLine();
            }

        } catch (IOException e) {
            throw new RuntimeException(
                    "Error updating file: " + e.getMessage(), e
            );
        }
    }

    // USERS
    public static void addUser(String[] user) {
        saveRecord(USER_FILE, user);
    }

    public static ArrayList<String[]> getUsers() {
        return loadRecords(USER_FILE, 3);
    }

    // PATIENTS
    public static void addPatient(String[] patient) {
        saveRecord(PATIENT_FILE, patient);
    }

    public static ArrayList<String[]> getPatients() {
        return loadRecords(PATIENT_FILE, 5);
    }

    public static void deletePatient(String id) {

        ArrayList<String[]> patients = getPatients();

        patients.removeIf(patient ->
                patient[0].equals(id)
        );

        rewriteFile(PATIENT_FILE, patients);
    }

    // DOCTORS
    public static void addDoctor(String[] doctor) {
        saveRecord(DOCTOR_FILE, doctor);
    }

    public static ArrayList<String[]> getDoctors() {
        return loadRecords(DOCTOR_FILE, 4);
    }

    public static void deleteDoctor(String id) {

        ArrayList<String[]> doctors = getDoctors();

        doctors.removeIf(doctor ->
                doctor[0].equals(id)
        );

        rewriteFile(DOCTOR_FILE, doctors);
    }

    // APPOINTMENTS
    public static void addAppointment(String[] appointment) {
        saveRecord(APPOINTMENT_FILE, appointment);
    }

    public static ArrayList<String[]> getAppointments() {
        return loadRecords(APPOINTMENT_FILE, 8);
    }

    public static void updateAppointmentStatus(
            String id, String newStatus) {

        ArrayList<String[]> appointments = getAppointments();

        for (String[] appointment : appointments) {

            if (appointment[0].equals(id)) {
                appointment[7] = newStatus;
                break;
            }
        }

        rewriteFile(APPOINTMENT_FILE, appointments);
    }
}