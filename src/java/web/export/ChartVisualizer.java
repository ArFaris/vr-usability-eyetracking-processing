package web.export;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.Comparator;
import domain.model.AreaOfInterest;
import javax.imageio.ImageIO;
import domain.model.FacialExpressionEvent;
import domain.model.GazePoint;
import domain.model.TestSession;
import domain.service.TelemetryDictionaries;

public class ChartVisualizer {
    private final int width;
    private final int height;
    private final TelemetryDictionaries dictionaries;

    public ChartVisualizer(int width, int height, TelemetryDictionaries dictionaries) {
        this.width = width;
        this.height = height;
        this.dictionaries = Objects.requireNonNull(dictionaries, "dictionaries must not be null");
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /**
     * Генерация scatter plot динамики ширины зрачка по зонам AOI.
     */
    public String generatePupilChart(TestSession session, String outputPath) throws IOException {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = createConfiguredGraphics(img);

        int padLeft = 90;
        int padRight = 40;
        int padTop = 70;
        int padBottom = 75;
        int plotW = width - padLeft - padRight;
        int plotH = height - padTop - padBottom;

        List<GazePoint> points = session.getGazePoints();
        int maxTime = 600;
        double minPupil = 0.0;
        double maxPupil = 5.2;
        for (GazePoint pt : points) {
            maxTime = Math.max(maxTime, (int) Math.ceil(pt.getElapsedSeconds()));
            maxPupil = Math.max(maxPupil, pt.getPupilSize() + 0.3);
        }

        drawAxesAndGrid(g, padLeft, padTop, plotW, plotH,
                "Динамика ширины зрачка по зонам интереса (Scatter plot)",
                "Время (сек)", "Ширина зрачка (мм)",
                0, maxTime, minPupil, maxPupil, 6, 5);

        List<AreaOfInterest> zones = session.getApplication().getAreasOfInterest();
        Map<UUID, Color> zoneColors = new LinkedHashMap<>();
        List<String> legendLabels = new ArrayList<>();
        List<Color> legendColors = new ArrayList<>();
        for (int i = 0; i < zones.size(); i++) {
            AreaOfInterest zone = zones.get(i);
            Color color = seriesColor(i);
            zoneColors.put(zone.getId(), color);
            legendLabels.add(zone.getName());
            legendColors.add(color);
        }

        for (GazePoint pt : points) {
            if (!pt.getAoi().isPresent()) {
                continue;
            }
            UUID aoiId = pt.getAoi().get().getId();
            Color color = zoneColors.get(aoiId);
            if (color == null) {
                continue;
            }
            int px = padLeft + (int) Math.round((pt.getElapsedSeconds() / maxTime) * plotW);
            int py = padTop + plotH - (int) Math.round(((pt.getPupilSize() - minPupil) / (maxPupil - minPupil)) * plotH);
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 145));
            g.fillOval(px - 3, py - 3, 6, 6);
        }

        drawLegend(g, padLeft + plotW - 305, padTop + 14, 295, legendLabels, legendColors);

        g.dispose();
        ImageIO.write(img, "png", new File(outputPath));
        return outputPath;
    }

    /**
     * Генерация единого графика динамики категорий эмоций.
     */
    public String generateEmotionChart(TestSession session, String outputPath) throws IOException {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = createConfiguredGraphics(img);

        int padLeft = 90;
        int padRight = 40;
        int padTop = 70;
        int padBottom = 75;
        int plotW = width - padLeft - padRight;
        int plotH = height - padTop - padBottom;

        List<FacialExpressionEvent> events = session.getFacialEvents();
        int maxTime = 600;
        for (FacialExpressionEvent ev : events) {
            maxTime = Math.max(maxTime, (int) Math.ceil(ev.getElapsedSeconds()));
        }

        double minY = -0.05;
        double maxY = 1.10;
        drawAxesAndGrid(g, padLeft, padTop, plotW, plotH,
                "Динамика интенсивности эмоций по категориям",
                "Время (сек)", "Интенсивность (0-1)",
                0, maxTime, minY, maxY, 6, 5);

        Map<Integer, List<FacialExpressionEvent>> byCategory = new LinkedHashMap<>();
        List<Integer> order = new ArrayList<>(dictionaries.getCategories().keySet());
        for (int catId : order) {
            byCategory.put(catId, new ArrayList<>());
        }
        for (FacialExpressionEvent ev : events) {
            int catId = ev.getEmotion().getCategory().getId();
            if (byCategory.containsKey(catId)) {
                byCategory.get(catId).add(ev);
            }
        }

        Map<Integer, Color> catColors = new LinkedHashMap<>();
        for (int i = 0; i < order.size(); i++) {
            catColors.put(order.get(i), seriesColor(i));
        }

        g.setStroke(new BasicStroke(2.2f));
        List<String> legendLabels = new ArrayList<>();
        List<Color> legendColors = new ArrayList<>();

        for (int catId : order) {
            List<FacialExpressionEvent> catEvents = byCategory.get(catId);
            if (catEvents.isEmpty()) {
                continue;
            }
            catEvents.sort(Comparator.comparing(FacialExpressionEvent::getExactTime));
            Color color = catColors.get(catId);
            g.setColor(color);
            legendLabels.add(dictionaries.getCategoryById(catId).getName());
            legendColors.add(color);

            int prevX = -1;
            int prevY = -1;
            for (FacialExpressionEvent ev : catEvents) {
                int px = padLeft + (int) Math.round((ev.getElapsedSeconds() / maxTime) * plotW);
                int py = padTop + plotH - (int) Math.round(((ev.getIntensity() - minY) / (maxY - minY)) * plotH);
                if (prevX >= 0) {
                    g.drawLine(prevX, prevY, px, py);
                }
                g.fillOval(px - 4, py - 4, 8, 8);
                prevX = px;
                prevY = py;
            }
        }

        drawLegend(g, padLeft + 18, padTop + 14, 210, legendLabels, legendColors);

        g.dispose();
        ImageIO.write(img, "png", new File(outputPath));
        return outputPath;
    }

    private Color seriesColor(int index) {
        Color[] palette = {
                new Color(33, 97, 220), new Color(214, 48, 49),
                new Color(39, 174, 96), new Color(142, 68, 173)
        };
        if (index < palette.length) {
            return palette[index];
        }
        return Color.getHSBColor((float) ((index * 0.61803398875) % 1), 0.8f, 0.75f);
    }

    private Graphics2D createConfiguredGraphics(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        return g;
    }

    private void drawAxesAndGrid(
            Graphics2D g, int left, int top, int plotW, int plotH,
            String title, String xLabel, String yLabel,
            int minX, int maxX, double minY, double maxY,
            int xTicks, int yTicks) {

        g.setColor(new Color(27, 43, 58));
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        FontMetrics titleFm = g.getFontMetrics();
        g.drawString(title, left + (plotW - titleFm.stringWidth(title)) / 2, top - 24);

        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        FontMetrics tickFm = g.getFontMetrics();

        BasicStroke dashed = new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10.0f, new float[]{5.0f, 5.0f}, 0.0f);
        for (int i = 0; i <= yTicks; i++) {
            double frac = (double) i / yTicks;
            double val = minY + frac * (maxY - minY);
            int py = top + plotH - (int) Math.round(frac * plotH);

            g.setStroke(dashed);
            g.setColor(new Color(215, 222, 230));
            g.drawLine(left, py, left + plotW, py);

            g.setColor(new Color(60, 60, 60));
            String lbl = String.format(Locale.US, "%.2f", val);
            g.drawString(lbl, left - tickFm.stringWidth(lbl) - 10, py + 5);
        }

        for (int i = 0; i <= xTicks; i++) {
            double frac = (double) i / xTicks;
            int val = minX + (int) Math.round(frac * (maxX - minX));
            int px = left + (int) Math.round(frac * plotW);

            g.setStroke(dashed);
            g.setColor(new Color(215, 222, 230));
            g.drawLine(px, top, px, top + plotH);

            g.setColor(new Color(60, 60, 60));
            String lbl = String.valueOf(val);
            g.drawString(lbl, px - tickFm.stringWidth(lbl) / 2, top + plotH + 22);
        }

        g.setStroke(new BasicStroke(1.5f));
        g.setColor(new Color(44, 62, 80));
        g.drawRect(left, top, plotW, plotH);

        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        FontMetrics axFm = g.getFontMetrics();
        g.drawString(xLabel, left + (plotW - axFm.stringWidth(xLabel)) / 2, top + plotH + 54);

        Graphics2D gRot = (Graphics2D) g.create();
        gRot.rotate(-Math.PI / 2.0);
        gRot.drawString(yLabel, -(top + plotH / 2 + axFm.stringWidth(yLabel) / 2), 28);
        gRot.dispose();
    }

    private void drawLegend(Graphics2D g, int x, int y, int boxW, List<String> labels, List<Color> colors) {
        int lineH = 22;
        int boxH = labels.size() * lineH + 14;
        g.setColor(new Color(255, 255, 255, 235));
        g.fillRoundRect(x, y, boxW, boxH, 8, 8);
        g.setStroke(new BasicStroke(1.0f));
        g.setColor(new Color(180, 190, 200));
        g.drawRoundRect(x, y, boxW, boxH, 8, 8);

        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        for (int i = 0; i < labels.size(); i++) {
            int rowY = y + 18 + i * lineH;
            g.setColor(colors.get(i));
            g.fillOval(x + 12, rowY - 9, 10, 10);
            g.setColor(new Color(30, 30, 30));
            g.drawString(labels.get(i), x + 30, rowY);
        }
    }
}
