
import javax.swing.*;

public class Main {

    public static void main(String[] args) {

        Database.initialize();

        SwingUtilities.invokeLater(() -> {

            try {
                UIManager.setLookAndFeel(
                        UIManager.getSystemLookAndFeelClassName()
                );
            } catch (Exception e) {
                e.printStackTrace();
            }

            new HospitalManagementGUI().setVisible(true);
        });
    }
}