package dbs;

import javax.swing.SwingUtilities;

public class RunDashboard {
    
    static final int PORT = 8080;
    static final String HOST = "localhost";
    
    public static void main(String[] args) {
        
        SwingUtilities.invokeLater(() -> {
            new DashboardGUI(HOST, PORT);
        });
    }
}
