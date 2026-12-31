import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Olay tabanlı kabuk (event-driven shell).
 * Karar mantığını DEĞİŞMEZ + SAF çekirdeğe ({@link HughsonWestlake}) devreder;
 * kendisi yalnızca seri port G/Ç ve arayüz güncellemeleriyle ilgilenir.
 */
public class TestController {

    private static final int RESPONSE_TIMEOUT_MS = 3000; // 3 sn cevap yoksa "duymadı"

    private final AudiometerApp app;
    private final SerialPortDriver communicator;
    private final Timer responseTimer;

    // Tek değişken alan: o anki immutable durum (her adımda yeni nesneyle değiştirilir)
    private HearingTestState state = HearingTestState.initial();

    public TestController(AudiometerApp app, SerialPortDriver communicator) {
        this.app = app;
        this.communicator = communicator;
        this.responseTimer = new Timer(RESPONSE_TIMEOUT_MS, e -> apply(Response.NO_RESPONSE));
        responseTimer.setRepeats(false);
    }

    public void startTest() {
        state = HearingTestState.initial();
        presentCurrentTone();
    }

    /** Donanımdan "RESPONSE" gelince çağrılır => hasta DUYDU. */
    public void handlePatientResponse() {
        SwingUtilities.invokeLater(() -> apply(Response.HEARD));
    }

    /** Yanıtı saf çekirdeğe uygula, yeni duruma göre arayüzü/donanımı sür. */
    private void apply(Response response) {
        responseTimer.stop();
        HearingTestState previous = state;
        state = HughsonWestlake.step(previous, response); // SAF GEÇİŞ

        logResponse(previous, response);

        // Yeni bulunan eşikleri grafiğe çiz (filter + forEach)
        state.thresholds().entrySet().stream()
                .filter(e -> !previous.thresholds().containsKey(e.getKey()))
                .forEach(e -> {
                    app.logMessage(">>> EŞİK: " + e.getKey() + " Hz = " + e.getValue() + " dB HL");
                    app.plotDataPoint(e.getKey(), e.getValue());
                });

        if (state.completed()) {
            app.logMessage("Test tamamlandı!");
            app.updateUI(0, 0, "Bitti");
            return;
        }
        presentCurrentTone();
    }

    /** O anki frekans/şiddet için komutu gönder ve cevap beklemeye başla. */
    private void presentCurrentTone() {
        int freq = state.currentFrequency();
        int db = state.currentDb();
        java.util.OptionalDouble dPeakOpt = CalibrationMath.calculateDPeak(freq, db);
        double dPeak;
        if (dPeakOpt.isEmpty()) {
            app.logMessage("Uyarı: " + freq + " Hz için RETSPL tanımlı değil, DPEAK=0 kullanılıyor.");
            dPeak = 0.0;
        } else {
            dPeak = dPeakOpt.getAsDouble();
        }
        String command = "FREQ:" + freq + ",DPEAK:" + (int) dPeak + "\n";
        communicator.sendCommand(command);

        app.updateUI(freq, db, "Testing...");
        responseTimer.restart();
    }

    private void logResponse(HearingTestState before, Response r) {
        String msg = (r == Response.HEARD ? "Duydu" : "Cevap yok")
                + " @ " + before.currentDb() + " dB (" + before.currentFrequency() + " Hz)";
        app.logMessage(msg);
    }
}
