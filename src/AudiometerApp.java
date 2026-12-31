import javax.swing.*;
import java.awt.*;

public class AudiometerApp extends JFrame {

    private JComboBox<String> earSelection;
    private JLabel currentFreqLabel;
    private JLabel currentDbLabel;
    private JLabel standingsLabel; 
    private JTextArea logArea;
    private JButton btnStartTest;
    
   
    private AudiogramPanel audiogramPanel;

    private SerialCommunicator communicator;
    private TestController testController;

    public AudiometerApp() {
        setTitle("Klinik Odyometre Sistemi - COM2044");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Modülleri Başlat
        communicator = new SerialCommunicator();
        testController = new TestController(this, communicator);
        communicator.setTestController(testController);

        initComponents();
        
        // sistem acildiginda port arar.
        if (communicator.connect()) {
            logMessage("Seri porta başarıyla bağlanıldı. Donanım bağlantısı hazır.");
        } else {
            logMessage("Sisteme bağlı cihaz/sanal port bulunamadı.");
        }
    }

    private void initComponents() {
        // --- ÜST KONTROL PANELİ ---
        JPanel controlPanel = new JPanel();
        
        controlPanel.add(new JLabel("Kulak Seçimi:"));
        earSelection = new JComboBox<>(new String[]{"Sağ Kulak", "Sol Kulak"});
        controlPanel.add(earSelection);

        btnStartTest = new JButton("Testi Başlat");
        btnStartTest.addActionListener(e -> testController.startTest());
        controlPanel.add(btnStartTest);

        currentFreqLabel = new JLabel("Frekans: -- Hz");
        currentDbLabel = new JLabel("Şiddet: -- dB HL");
        standingsLabel = new JLabel("Durum: Bekleniyor"); 
        
        controlPanel.add(currentFreqLabel);
        controlPanel.add(currentDbLabel);
        controlPanel.add(standingsLabel);

        add(controlPanel, BorderLayout.NORTH);

        // --- MERKEZ ODYOGRAM PANELİ ---
        audiogramPanel = new AudiogramPanel();
        add(audiogramPanel, BorderLayout.CENTER);

        // --- ALT LOG PANELİ ---
        logArea = new JTextArea(5, 50);
        logArea.setEditable(false);
        add(new JScrollPane(logArea), BorderLayout.SOUTH);
    }

    // Algoritma (TestController) çalıştıkça üst paneli güncelleyecek metod
    public void updateUI(int freq, int dbHL, String standingsText) {
        currentFreqLabel.setText("Frekans: " + freq + " Hz");
        currentDbLabel.setText("Şiddet: " + dbHL + " dB HL");
        standingsLabel.setText("Durum: " + standingsText);
    }

    // EE Takımından "RESPONSE" geldiğinde grafiğe noktayı otomatik ekleyecek köprü metod
    public void plotDataPoint(int freq, int dbHL) {
        String selectedEar = (String) earSelection.getSelectedItem();
        audiogramPanel.addDataPoint(selectedEar, freq, dbHL);
    }

    // Bilgi mesajlarını alt ekrana yazdırır
    public void logMessage(String message) {
        logArea.append(message + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }
}