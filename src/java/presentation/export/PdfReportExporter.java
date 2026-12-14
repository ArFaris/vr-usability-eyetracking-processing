package presentation.export;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import javax.imageio.ImageIO;
import domain.model.GazePoint;
import domain.model.TestSession;
import domain.model.SessionMetrics;
import domain.service.TelemetryDictionaries;

public class PdfReportExporter implements ReportExporter {
    public static final int A4_PIXEL_WIDTH = 1240;
    public static final int A4_PIXEL_HEIGHT = 1754;
    public static final int A4_POINTS_WIDTH = 595;
    public static final int A4_POINTS_HEIGHT = 842;

    private final TelemetryDictionaries dictionaries;

    public PdfReportExporter(TelemetryDictionaries dictionaries) {
        this.dictionaries = Objects.requireNonNull(dictionaries, "dictionaries must not be null");
    }

    @Override
    public String getFormatName() {
        return "PDF";
    }

    @Override
    public void export(TestSession session, SessionMetrics metrics, List<String> chartPaths, String outputPath)
            throws IOException {
        List<BufferedImage> pages = new ArrayList<>();
        pages.add(renderCoverPage(session, metrics));

        if (chartPaths != null) {
            for (String chartPath : chartPaths) {
                File chartFile = new File(chartPath);
                if (chartFile.exists()) {
                    pages.add(renderChartPage(chartFile));
                }
            }
        }

        writeMultiPagePdf(pages, outputPath);
    }

    private BufferedImage renderCoverPage(TestSession session, SessionMetrics metrics) {
        BufferedImage page = new BufferedImage(A4_PIXEL_WIDTH, A4_PIXEL_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = page.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, A4_PIXEL_WIDTH, A4_PIXEL_HEIGHT);

        int headerHeight = 230;
        g.setColor(new Color(27, 43, 58));
        g.fillRect(0, 0, A4_PIXEL_WIDTH, headerHeight);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 44));
        drawCenteredText(g, "ИТОГОВЫЙ ОТЧЕТ", A4_PIXEL_WIDTH, 115);

        g.setColor(new Color(169, 204, 227));
        g.setFont(new Font("SansSerif", Font.PLAIN, 24));
        drawCenteredText(g, "Юзабилити-тестирование VR: Анализ телеметрии", A4_PIXEL_WIDTH, 175);

        int y = 310;
        int leftX = 110;
        int lineStep = 40;

        y = drawSectionHeader(g, "1. ОБЩИЕ МЕТРИКИ", leftX, y);
        y = drawBulletLine(g, "• Приложение: " + session.getApplication().getName()
                + " v" + session.getApplication().getVersion(), leftX + 30, y, lineStep);
        y = drawBulletLine(g, "• Валидных точек взгляда: " + metrics.getTotalGazePoints()
                + " (отфильтровано морганий: " + metrics.getRemovedBlinks() + ")", leftX + 30, y, lineStep);
        y = drawBulletLine(g, "• Событий мимики: " + metrics.getTotalEmotionPoints(), leftX + 30, y, lineStep);

        y += 30;
        y = drawSectionHeader(g, "2. АНАЛИЗ ВЗГЛЯДА (GAZE & AOI)", leftX, y);
        GazePoint maxP = metrics.getMaxPupilPoint();
        if (maxP != null) {
            String aoiIdStr = maxP.getAoi().map(a -> String.valueOf(a.getId())).orElse("None");
            String maxLine = String.format(Locale.US,
                    "• Максимальный зрачок: %.2f мм (Время: %s, Зона: %s)",
                    maxP.getPupilSize(), maxP.getExactTime(), aoiIdStr);
            y = drawBulletLine(g, maxLine, leftX + 30, y, lineStep);
        }

        y = drawBulletLine(g, "• Средний зрачок по зонам:", leftX + 30, y, lineStep);
        for (Map.Entry<Integer, Double> entry : metrics.getAvgPupilPerAoi().entrySet()) {
            String name = session.getApplication().findAoiById(entry.getKey())
                    .map(a -> a.getName()).orElse("Зона " + entry.getKey());
            String line = String.format(Locale.US, "- Зона %d (%s): %.2f мм",
                    entry.getKey(), name, entry.getValue());
            y = drawBulletLine(g, line, leftX + 80, y, lineStep);
        }

        y = drawBulletLine(g, "• Общее время фиксации взгляда:", leftX + 30, y, lineStep);
        for (Map.Entry<Integer, Double> entry : metrics.getDwellTimePerAoi().entrySet()) {
            String name = session.getApplication().findAoiById(entry.getKey())
                    .map(a -> a.getName()).orElse("Зона " + entry.getKey());
            String line = String.format(Locale.US, "- Зона %d (%s): %.2f сек.",
                    entry.getKey(), name, entry.getValue());
            y = drawBulletLine(g, line, leftX + 80, y, lineStep);
        }

        y += 30;
        y = drawSectionHeader(g, "3. АНАЛИЗ ЭМОЦИЙ", leftX, y);
        y = drawBulletLine(g, "• Зафиксированные категории:", leftX + 30, y, lineStep);
        for (Map.Entry<Integer, Integer> entry : metrics.getEmotionsByCategory().entrySet()) {
            String catName = dictionaries.getCategoryById(entry.getKey()).getName();
            y = drawBulletLine(g, "- " + catName + ": " + entry.getValue() + " фиксаций",
                    leftX + 80, y, lineStep);
        }

        y += 12;
        if (metrics.getPredominantCategory() != null) {
            y = drawBulletLine(g, "• Преобладающая категория: "
                    + metrics.getPredominantCategory().getName()
                    + " (" + metrics.getPredominantCategoryDurationSec() + " сек.)", leftX + 30, y, lineStep);
        }
        if (metrics.getPredominantEmotionIntensity() != null) {
            String line = String.format(Locale.US,
                    "• Главная эмоция (интенсивность): %s (%.2f)",
                    metrics.getPredominantEmotionIntensity().getName(), metrics.getMaxEmotionIntensity());
            y = drawBulletLine(g, line, leftX + 30, y, lineStep);
        }
        if (metrics.getPredominantEmotionDuration() != null) {
            drawBulletLine(g, "• Главная эмоция (длительность): "
                    + metrics.getPredominantEmotionDuration().getName()
                    + " (" + metrics.getPredominantEmotionDurationSec() + " сек.)", leftX + 30, y, lineStep);
        }

        g.dispose();
        return page;
    }

    private BufferedImage renderChartPage(File chartFile) throws IOException {
        BufferedImage chart = ImageIO.read(chartFile);
        BufferedImage page = new BufferedImage(A4_PIXEL_WIDTH, A4_PIXEL_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = page.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, A4_PIXEL_WIDTH, A4_PIXEL_HEIGHT);

        int marginX = (int) Math.round(A4_PIXEL_WIDTH * 0.05);
        int drawW = A4_PIXEL_WIDTH - 2 * marginX;
        int drawH = (int) Math.round((double) chart.getHeight() * drawW / chart.getWidth());
        int drawY = (A4_PIXEL_HEIGHT - drawH) / 2;

        g.drawImage(chart, marginX, drawY, drawW, drawH, null);
        g.dispose();
        return page;
    }

    private void drawCenteredText(Graphics2D g, String text, int pageWidth, int y) {
        FontMetrics fm = g.getFontMetrics();
        int x = (pageWidth - fm.stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

    private int drawSectionHeader(Graphics2D g, String text, int x, int y) {
        g.setColor(new Color(27, 43, 58));
        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.drawString(text, x, y);
        return y + 44;
    }

    private int drawBulletLine(Graphics2D g, String text, int x, int y, int step) {
        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.PLAIN, 20));
        g.drawString(text, x, y);
        return y + step;
    }

    private void writeMultiPagePdf(List<BufferedImage> pages, String outputPath) throws IOException {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();

        writeAscii(pdf, "%PDF-1.4\n");
        pdf.write(new byte[]{(byte) '%', (byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3, (byte) '\n'});

        int pageCount = pages.size();
        offsets.add(pdf.size());
        writeAscii(pdf, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(pdf.size());
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pageCount; i++) {
            int pageObjId = 3 + i * 3;
            kids.append(pageObjId).append(" 0 R ");
        }
        writeAscii(pdf, "2 0 obj\n<< /Type /Pages /Kids [ " + kids + "] /Count " + pageCount + " >>\nendobj\n");

        for (int i = 0; i < pageCount; i++) {
            BufferedImage img = pages.get(i);
            ByteArrayOutputStream jpegOut = new ByteArrayOutputStream();
            ImageIO.write(img, "jpg", jpegOut);
            byte[] jpegBytes = jpegOut.toByteArray();

            int pageObjId = 3 + i * 3;
            int contentObjId = pageObjId + 1;
            int imageObjId = pageObjId + 2;

            offsets.add(pdf.size());
            writeAscii(pdf, pageObjId + " 0 obj\n"
                    + "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + A4_POINTS_WIDTH + " " + A4_POINTS_HEIGHT + "] "
                    + "/Resources << /XObject << /Im0 " + imageObjId + " 0 R >> >> "
                    + "/Contents " + contentObjId + " 0 R >>\nendobj\n");

            String streamCmd = "q " + A4_POINTS_WIDTH + " 0 0 " + A4_POINTS_HEIGHT + " 0 0 cm /Im0 Do Q\n";
            byte[] streamBytes = streamCmd.getBytes(StandardCharsets.US_ASCII);
            offsets.add(pdf.size());
            writeAscii(pdf, contentObjId + " 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
            pdf.write(streamBytes);
            writeAscii(pdf, "endstream\nendobj\n");

            offsets.add(pdf.size());
            writeAscii(pdf, imageObjId + " 0 obj\n"
                    + "<< /Type /XObject /Subtype /Image /Width " + img.getWidth()
                    + " /Height " + img.getHeight()
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "
                    + jpegBytes.length + " >>\nstream\n");
            pdf.write(jpegBytes);
            writeAscii(pdf, "\nendstream\nendobj\n");
        }

        int xrefStart = pdf.size();
        int totalObjects = offsets.size() + 1;
        writeAscii(pdf, "xref\n0 " + totalObjects + "\n");
        writeAscii(pdf, "0000000000 65535 f \n");
        for (int offset : offsets) {
            writeAscii(pdf, String.format(Locale.US, "%010d 00000 n \n", offset));
        }

        writeAscii(pdf, "trailer\n<< /Size " + totalObjects + " /Root 1 0 R >>\n");
        writeAscii(pdf, "startxref\n" + xrefStart + "\n%%EOF\n");

        try (FileOutputStream fos = new FileOutputStream(outputPath)) {
            pdf.writeTo(fos);
        }
    }

    private void writeAscii(ByteArrayOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.US_ASCII));
    }
}
