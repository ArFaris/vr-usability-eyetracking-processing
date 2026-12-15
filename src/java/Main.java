import datasource.repository.JdbcEmotionCategoryRepository;
import datasource.repository.JdbcEmotionRepository;
import datasource.repository.JdbcTestSessionRepository;
import domain.model.AnalysisResult;
import domain.model.SessionMetrics;
import domain.model.TestSession;
import domain.service.SessionAnalyzer;
import domain.service.TelemetryDictionaries;
import web.export.ChartVisualizer;
import web.export.PdfReportExporter;
import web.export.ReportExporter;
import web.export.TextReportExporter;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class Main {
    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        try {
            run(args);
        } catch (SQLException | IOException | RuntimeException ex) {
            System.err.println("[!] Ошибка: " + ex.getMessage());
            System.exit(1);
        }
    }

    private static void run(String[] args) throws SQLException, IOException {
        if (args.length == 1 && "--help".equals(args[0])) {
            System.out.println("Main --list | Main <session UUID> [--preview]");
            return;
        }
        JdbcTestSessionRepository repository = new JdbcTestSessionRepository();
        if (args.length == 0 || (args.length == 1 && "--list".equals(args[0]))) {
            System.out.println("Доступные сессии:");
            for (UUID id : repository.findAllIds()) {
                System.out.println(id);
            }
            return;
        }
        if (args.length > 2 || (args.length == 2 && !"--preview".equals(args[1]))) {
            throw new IllegalArgumentException("Используйте Main --list или Main <UUID> [--preview]");
        }
        boolean preview = args.length == 2;
        UUID sessionId = UUID.fromString(args[0]);
        TestSession session = repository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Сессия не найдена: " + sessionId));

        TelemetryDictionaries dictionaries = new TelemetryDictionaries(
                new JdbcEmotionCategoryRepository().findAll(), new JdbcEmotionRepository().findAll());

        System.out.println("[*] Сессия загружена из PostgreSQL: " + sessionId);
        SessionAnalyzer analyzer = new SessionAnalyzer(SessionAnalyzer.DEFAULT_GAZE_RATE_HZ, dictionaries);
        AnalysisResult result = analyzer.analyze(session);
        SessionMetrics metrics = result.getMetrics();
        System.out.println("[*] Фильтрация: удалено морганий " + metrics.getRemovedBlinks()
                + ", осталось точек " + metrics.getTotalGazePoints());
        System.out.println("[*] AOI: посещено зон " + metrics.getVisitedAoiIds().size());

        if (preview) {
            System.out.println("[*] Предпросмотр: данные в PostgreSQL не изменяются.");
        } else {
            repository.saveAnalysis(session, result.getRemovedBlinkIds());
            System.out.println("[+] Результаты обработки сохранены в PostgreSQL.");
        }

        ChartVisualizer visualizer = new ChartVisualizer(1200, 500, dictionaries);
        String pupil = visualizer.generatePupilChart(session, "pupil_dynamics.png");
        String emotions = visualizer.generateEmotionChart(session, "emotion_categories.png");
        List<String> charts = java.util.Arrays.asList(pupil, emotions);
        List<ReportExporter> exporters = java.util.Arrays.asList(
                new PdfReportExporter(dictionaries), new TextReportExporter(dictionaries));
        List<String> outputs = java.util.Arrays.asList("final_report.pdf", "final_report.txt");
        for (int i = 0; i < exporters.size(); i++) {
            exporters.get(i).export(session, metrics, charts, outputs.get(i));
            System.out.println("[+] Отчёт сформирован: " + outputs.get(i));
        }
    }
}
