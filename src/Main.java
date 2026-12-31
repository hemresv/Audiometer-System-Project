import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AudiometerApp app = new AudiometerApp();
            app.setVisible(true);
        });
    }
}