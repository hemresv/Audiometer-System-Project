import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

public class AudiogramPanel extends JPanel {
    
    // Geçmiş verileri tutacak hafıza haritaları
    private Map<Integer, Integer> rightEarData = new HashMap<>();
    private Map<Integer, Integer> leftEarData = new HashMap<>();

    // Odyogram standart frekansları
    private final int[] frekanslar = {125, 250, 500, 1000, 2000, 4000, 8000};
    
    public void addDataPoint(String ear, int freq, int db) {
        if (ear.equals("Sağ Kulak")) {
            rightEarData.put(freq, db);
        } else if (ear.equals("Sol Kulak")) {
            leftEarData.put(freq, db);
        }
        repaint(); // Ekranı temizleyip hafızadaki tüm noktaları baştan çizer
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawGrid(g2d);
        drawDataPoints(g2d, rightEarData, Color.RED, true);  // Sağ (O)
        drawDataPoints(g2d, leftEarData, Color.BLUE, false); // Sol (X)
    }

    private void drawGrid(Graphics2D g2d) {
        int width = getWidth();
        int height = getHeight();
        
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, width, height);

        g2d.setColor(Color.LIGHT_GRAY);
        int marginX = 50;
        int marginY = 30;
        int usableWidth = width - (2 * marginX);
        int usableHeight = height - (2 * marginY);

        // Yatay Çizgiler (Şiddet: -10'dan 120'ye)
        int dbSteps = 14; 
        int stepY = usableHeight / dbSteps;
        for (int i = 0; i <= dbSteps; i++) {
            int y = marginY + (i * stepY);
            g2d.drawLine(marginX, y, width - marginX, y);
            int dbValue = -10 + (i * 10);
            g2d.setColor(Color.BLACK);
            g2d.drawString(dbValue + " dB", 10, y + 5);
            g2d.setColor(Color.LIGHT_GRAY);
        }

        // Dikey Çizgiler (Frekanslar)
        int stepX = usableWidth / (frekanslar.length - 1);
        for (int i = 0; i < frekanslar.length; i++) {
            int x = marginX + (i * stepX);
            g2d.drawLine(x, marginY, x, height - marginY);
            g2d.setColor(Color.BLACK);
            g2d.drawString(frekanslar[i] + " Hz", x - 15, 20);
            g2d.setColor(Color.LIGHT_GRAY);
        }
    }

    private void drawDataPoints(Graphics2D g2d, Map<Integer, Integer> data, Color color, boolean isRightEar) {
        g2d.setColor(color);
        g2d.setStroke(new BasicStroke(2));

        int marginX = 50;
        int marginY = 30;
        int stepY = (getHeight() - (2 * marginY)) / 14;
        int stepX = (getWidth() - (2 * marginX)) / (frekanslar.length - 1);

        for (Map.Entry<Integer, Integer> entry : data.entrySet()) {
            int freq = entry.getKey();
            int db = entry.getValue();

            int xIndex = 0;
            for (int i = 0; i < frekanslar.length; i++) {
                if (frekanslar[i] == freq) xIndex = i;
            }
            int x = marginX + (xIndex * stepX);

            int yIndex = (db + 10) / 10; 
            int y = marginY + (yIndex * stepY);

            if (isRightEar) {
                g2d.drawOval(x - 5, y - 5, 10, 10);
            } else {
                g2d.drawLine(x - 5, y - 5, x + 5, y + 5);
                g2d.drawLine(x - 5, y + 5, x + 5, y - 5);
            }
        }
    }
}