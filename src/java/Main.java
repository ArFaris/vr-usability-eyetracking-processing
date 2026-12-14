import java.io.IOException;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import presentation.export.ChartVisualizer;
import presentation.export.PdfReportExporter;
import presentation.export.ReportExporter;
import presentation.export.TextReportExporter;
import domain.model.Respondent;
import domain.model.TestSession;
import domain.model.VRApplication;
import datasource.JsonTelemetryLoader;
import domain.service.SessionAnalyzer;
import domain.model.SessionMetrics;
import domain.service.TelemetryDictionaries;

public class Main {
    public static final String DEFAULT_INPUT_FILE = "src/session_1042_telemetry.json";

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        String inputPath = (args.length > 0) ? args[0] : DEFAULT_INPUT_FILE;

        try {
            // 1. Инициализация справочников и сущностей
            TelemetryDictionaries dictionaries = new TelemetryDictionaries();
            Respondent respondent = new Respondent(UUID.randomUUID(), 21, "female", "none");
            VRApplication vrApp = new VRApplication(
                    UUID.randomUUID(),
                    "VR Racing Simulator",
                    "1.0",
                    dictionaries.getDefaultAois()
            );

            // 2. Загрузка и валидация JSON телеметрии
            System.out.println("[*] Загрузка логов из: " + inputPath);
            JsonTelemetryLoader loader = new JsonTelemetryLoader(dictionaries);
            TestSession session = loader.loadSession(Paths.get(inputPath), respondent, vrApp);
            int rawGazeCount = session.getGazePoints().size();
            System.out.println("    [+] Успешно загружено и провалидировано: "
                    + rawGazeCount + " точек взгляда, "
                    + session.getFacialEvents().size() + " событий эмоций.");

            // 3. Фильтрация артефактов и привязка AOI
            SessionAnalyzer analyzer = new SessionAnalyzer(SessionAnalyzer.DEFAULT_GAZE_RATE_HZ, dictionaries);
            System.out.println("[*] Фильтрация артефактов трекинга...");
            int removedBlinks = analyzer.filterBlinks(session);
            System.out.println("    [+] Удалено морганий: " + removedBlinks
                    + ", осталось валидных точек: " + session.getGazePoints().size());

            System.out.println("[*] Сопоставление координат с геометрией зон (AOI)...");
            analyzer.assignAoi(session);

            // 4. Расчёт статистических метрик
            System.out.println("[*] Выполнение: SessionAnalyzer.calculateMetrics (расчет метрик)");
            SessionMetrics metrics = analyzer.calculateMetrics(session, rawGazeCount, removedBlinks);

            // 5. Визуализация графиков
            System.out.println("[*] Выполнение: ChartVisualizer (построение графиков)");
            ChartVisualizer visualizer = new ChartVisualizer(1200, 500, dictionaries);
            String pupilChartPath = visualizer.generatePupilChart(session, "pupil_dynamics.png");
            String emotionChartPath = visualizer.generateEmotionChart(session, "emotion_categories.png");
            List<String> charts = Arrays.asList(pupilChartPath, emotionChartPath);
            System.out.println("    [+] Графики успешно сохранены: " + pupilChartPath + ", " + emotionChartPath);

            // 6. Полиморфный экспорт через интерфейс ReportExporter (2 реализации: PDF и TXT)
            List<ReportExporter> exporters = Arrays.asList(
                    new PdfReportExporter(dictionaries),
                    new TextReportExporter(dictionaries)
            );
            List<String> outputFiles = Arrays.asList("final_report.pdf", "final_report.txt");

            for (int i = 0; i < exporters.size(); i++) {
                ReportExporter exporter = exporters.get(i);
                String targetFile = outputFiles.get(i);
                System.out.println("[*] Выполнение: ReportExporter[" + exporter.getFormatName()
                        + "] -> " + targetFile);
                exporter.export(session, metrics, charts, targetFile);
                System.out.println("    [+] Отчет успешно сформирован: " + targetFile);
            }
        } catch (IOException | IllegalArgumentException ex) {
            System.err.println("[!] Ошибка выполнения пайплайна: " + ex.getMessage());
            System.exit(1);
        }
    }
}
