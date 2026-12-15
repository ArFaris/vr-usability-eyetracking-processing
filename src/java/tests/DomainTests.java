package tests;

import domain.model.*;
import domain.service.*;
import web.export.*;

import java.nio.file.*;
import java.time.*;
import java.util.*;
import javax.imageio.ImageIO;

final class DomainTests {
    static final LocalDateTime DATE = LocalDateTime.of(2026, 1, 1, 12, 0);
    static final AreaOfInterest SPEED = new AreaOfInterest(id(1), "Спидометр", 100, 300, 100, 300);
    static final AreaOfInterest ROAD = new AreaOfInterest(id(2), "Дорога", 300, 900, 100, 600);
    static final AreaOfInterest OTHER = new AreaOfInterest(id(3), "Чужая зона", 0, 1000, 0, 1000);
    static final EmotionCategory JOY = new EmotionCategory(31, "Joy");
    static final EmotionCategory FEAR = new EmotionCategory(42, "Fear");
    static final Emotion HAPPY = new Emotion(81, "Happy", JOY);
    static final Emotion ANXIETY = new Emotion(92, "Anxiety", FEAR);
    static final TelemetryDictionaries DICTIONARIES =
            new TelemetryDictionaries(java.util.Arrays.asList(JOY, FEAR), java.util.Arrays.asList(HAPPY, ANXIETY));
    static final SessionAnalyzer ANALYZER = new SessionAnalyzer(10, DICTIONARIES);

    private DomainTests() {}

    static UUID id(long n) { return new UUID(0, n); }

    static TestSession session() {
        return new TestSession(id(10), new Respondent(id(11), 21, "F", "none"),
                new VRApplication(id(12), "VR Racing", "1.0", java.util.Arrays.asList(SPEED, ROAD)), DATE);
    }

    static GazePoint point(long id, long millis, int x, int y, double pupil, AreaOfInterest aoi) {
        return new GazePoint(id(id), Duration.ofMillis(millis), x, y, pupil, aoi);
    }

    static TestSession fixture() {
        TestSession s = session();
        s.addGazePoint(point(101, 0, 150, 150, 0, null));
        s.addGazePoint(point(102, 100, 300, 200, 3, null));
        s.addGazePoint(point(103, 200, 150, 150, 4, null));
        s.addGazePoint(point(104, 300, 600, 300, 5, null));
        s.addGazePoint(point(105, 400, 999, 999, 3, null));
        s.addFacialEvent(new FacialExpressionEvent(id(201), Duration.ofSeconds(1), HAPPY, 0.5));
        s.addFacialEvent(new FacialExpressionEvent(id(202), Duration.ofSeconds(3), ANXIETY, 0.9));
        return s;
    }

    static void run(TestSuite suite, Path exportDir) {
        testFilterBlinks(suite);
        testAssignAoi(suite);
        testValidation(suite);
        testMetricsAndExport(suite, exportDir);
    }

    private static void testFilterBlinks(TestSuite suite) {
        suite.block("Алгоритм 1 — filterBlinks");
        suite.check("F01", "5 точек, 1 моргание", java.util.Arrays.asList(1, 4), () -> {
            TestSession s = fixture();
            return java.util.Arrays.asList(ANALYZER.filterBlinks(s), s.getGazePoints().size());
        });
        suite.check("F02", "сохраняется порядок и идентификаторы", java.util.Arrays.asList(id(102), id(103), id(104), id(105)), () -> {
            TestSession s = fixture(); ANALYZER.filterBlinks(s);
            return s.getGazePoints().stream().map(GazePoint::getId).collect(java.util.stream.Collectors.toList());
        });
        suite.check("F03", "все моргания", java.util.Arrays.asList(2, 0), () -> {
            TestSession s = session();
            s.addGazePoint(point(1, 0, 0, 0, 0, null));
            s.addGazePoint(point(2, 100, 0, 0, 0, null));
            return java.util.Arrays.asList(ANALYZER.filterBlinks(s), s.getGazePoints().size());
        });
        suite.check("F04", "нет морганий; положительное значение около нуля", java.util.Arrays.asList(0, 1), () -> {
            TestSession s = session();
            s.addGazePoint(point(1, 0, 0, 0, 0.001, null));
            return java.util.Arrays.asList(ANALYZER.filterBlinks(s), s.getGazePoints().size());
        });
        suite.check("F05", "пустой список", 0, () -> ANALYZER.filterBlinks(session()));
        suite.check("F06", "повторная фильтрация", 0, () -> {
            TestSession s = fixture(); ANALYZER.filterBlinks(s); return ANALYZER.filterBlinks(s);
        });

    }

    private static void testAssignAoi(TestSuite suite) {
        suite.block("Алгоритм 2 — assignAoi");
        suite.check("A01", "точка внутри зоны", SPEED.getId(), () -> assigned(150, 150, null));
        suite.check("A02", "нижняя граница включена", SPEED.getId(), () -> assigned(100, 100, null));
        suite.check("A03", "верхняя граница включена", SPEED.getId(), () -> assigned(300, 300, null));
        suite.check("A04", "пересечение: первая подходящая зона", SPEED.getId(), () -> assigned(300, 200, null));
        suite.check("A05", "вне зон", "null", () -> assigned(999, 999, null));
        suite.check("A06", "существующая корректная AOI сохраняется", ROAD.getId(), () -> assigned(300, 200, ROAD));
        suite.check("A07", "устаревшая AOI заменяется", ROAD.getId(), () -> assigned(600, 300, SPEED));
        suite.check("A08", "у приложения нет зон", false, () -> {
            TestSession s = new TestSession(id(10), session().getRespondent(),
                    new VRApplication(id(12), "VR", "1", java.util.Arrays.asList()), DATE);
            s.addGazePoint(point(1, 0, 10, 10, 3, null));
            ANALYZER.assignAoi(s); return s.getGazePoints().get(0).getAoi().isPresent();
        });
        suite.check("A09", "вторая зона", ROAD.getId(), () -> assigned(900, 600, null));

    }

    private static void testValidation(TestSuite suite) {
        suite.block("Валидация и пограничные значения");
        suite.check("V01", "отрицательный pupil_size отклоняется", false, () -> point(1, 0, 0, 0, -0.1, null).isValid());
        suite.check("V02", "NaN отклоняется", false, () -> point(1, 0, 0, 0, Double.NaN, null).isValid());
        suite.check("V03", "бесконечность отклоняется", false, () -> point(1, 0, 0, 0, Double.POSITIVE_INFINITY, null).isValid());
        suite.check("V04", "нулевой elapsed time допустим", true, () -> point(1, 0, 0, 0, 0, null).isValid());
        suite.check("V05", "отрицательный elapsed time", false, () -> point(1, -1, 0, 0, 3, null).isValid());
        suite.check("V06", "intensity = 0 и 1 допустимы", java.util.Arrays.asList(true, true), () -> java.util.Arrays.asList(
                event(0).isValid(), event(1).isValid()));
        suite.check("V07", "intensity вне диапазона", java.util.Arrays.asList(false, false), () -> java.util.Arrays.asList(
                event(-0.01).isValid(), event(1.01).isValid()));
        suite.check("V08", "некорректная геометрия зоны", "IllegalArgumentException", () -> TestSuite.exceptionType(
                () -> new AreaOfInterest(id(3), "bad", 10, 0, 0, 10)));
        suite.check("V09", "возраст 0 и 121", java.util.Arrays.asList("IllegalArgumentException", "IllegalArgumentException"), () -> java.util.Arrays.asList(
                TestSuite.exceptionType(() -> new Respondent(id(1), 0, "F", "none")),
                TestSuite.exceptionType(() -> new Respondent(id(1), 121, "F", "none"))));
        suite.check("V10", "недопустимый пол", "IllegalArgumentException", () -> TestSuite.exceptionType(
                () -> new Respondent(id(1), 21, "X", "none")));
        suite.check("V11", "чужая AOI отклоняется до фильтрации", "IllegalArgumentException", () -> {
            TestSession s = fixture(); s.addGazePoint(point(999, 500, 150, 150, 3, OTHER));
            return TestSuite.exceptionType(() -> ANALYZER.analyze(s));
        });
        suite.check("V12", "повтор UUID точки", "IllegalArgumentException", () -> {
            TestSession s = fixture(); s.addGazePoint(s.getGazePoints().get(0));
            return TestSuite.exceptionType(() -> ANALYZER.analyze(s));
        });
        suite.check("V13", "неизвестная эмоция", "IllegalArgumentException", () -> {
            TestSession s = fixture();
            s.addFacialEvent(new FacialExpressionEvent(id(999), Duration.ZERO, new Emotion(999, "unknown", JOY), 0.7));
            return TestSuite.exceptionType(() -> ANALYZER.analyze(s));
        });
        suite.check("V14", "проверка перед обработкой оставляет данные неизменными", 6, () -> {
            TestSession s = fixture(); s.addGazePoint(point(999, 500, 1, 1, -1, null));
            TestSuite.exceptionType(() -> ANALYZER.analyze(s)); return s.getGazePoints().size();
        });
        suite.check("V15", "дробная отметка времени", "00:00.1", () -> fixture().getGazePoints().get(1).formatExactTime());

    }

    private static void testMetricsAndExport(TestSuite suite, Path exportDir) {
        suite.block("Статистика и экспорт");
        suite.check("M01", "исходное/удалено/валидное/мимика", java.util.Arrays.asList(5, 1, 4, 2), () -> {
            SessionMetrics m = ANALYZER.analyze(fixture()).getMetrics();
            return java.util.Arrays.asList(m.getRawGazePoints(), m.getRemovedBlinks(), m.getTotalGazePoints(), m.getTotalEmotionPoints());
        });
        suite.check("M02", "средние зрачки, мм", TestSuite.map(SPEED.getId(), 3.5, ROAD.getId(), 5.0), () ->
                ANALYZER.analyze(fixture()).getMetrics().getAvgPupilPerAoi());
        suite.check("M03", "фиксации, с при 10 Гц", TestSuite.map(SPEED.getId(), 0.2, ROAD.getId(), 0.1), () ->
                ANALYZER.analyze(fixture()).getMetrics().getDwellTimePerAoi());
        suite.check("M04", "максимум pupil_size", 5.0, () -> ANALYZER.analyze(fixture()).getMetrics().getMaxPupilPoint().getPupilSize());
        suite.check("M05", "категории по интенсивности/длительности", java.util.Arrays.asList(92, 31, 2, 81, 2), () -> {
            SessionMetrics m = ANALYZER.analyze(fixture()).getMetrics();
            return java.util.Arrays.asList(m.getPredominantEmotionIntensity().getId(), m.getPredominantCategory().getId(),
                    m.getPredominantCategoryDurationSec(), m.getPredominantEmotionDuration().getId(),
                    m.getPredominantEmotionDurationSec());
        });
        suite.check("M06", "пустая сессия без мимики и взгляда", java.util.Arrays.asList(0, 0, "null"), () -> {
            SessionMetrics m = ANALYZER.analyze(session()).getMetrics();
            return java.util.Arrays.asList(m.getTotalGazePoints(), m.getTotalEmotionPoints(), String.valueOf(m.getMaxPupilPoint()));
        });
        suite.check("M07", "отсутствие мимики не мешает анализу взгляда", java.util.Arrays.asList(1, 0), () -> {
            TestSession s = session(); s.addGazePoint(point(1, 0, 150, 150, 3, null));
            SessionMetrics m = ANALYZER.analyze(s).getMetrics();
            return java.util.Arrays.asList(m.getTotalGazePoints(), m.getTotalEmotionPoints());
        });
        suite.check("M08", "UUID удаленного моргания", Collections.singleton(id(101)), () -> ANALYZER.analyze(fixture()).getRemovedBlinkIds());
        suite.check("E01", "PNG, PDF, TXT созданы и читаются", java.util.Arrays.asList(true, true, true, true), () -> export(exportDir));
    }

    private static Object assigned(int x, int y, AreaOfInterest existing) {
        TestSession s = session(); s.addGazePoint(point(1, 0, x, y, 3, existing));
        ANALYZER.assignAoi(s);
        return s.getGazePoints().get(0).getAoi().<Object>map(AreaOfInterest::getId).orElse("null");
    }

    private static FacialExpressionEvent event(double intensity) {
        return new FacialExpressionEvent(id(1), Duration.ZERO, HAPPY, intensity);
    }

    private static List<Boolean> export(Path dir) throws Exception {
        Files.createDirectories(dir);
        TestSession s = fixture();
        SessionMetrics m = ANALYZER.analyze(s).getMetrics();
        ChartVisualizer chart = new ChartVisualizer(1200, 500, DICTIONARIES);
        String p = chart.generatePupilChart(s, dir.resolve("pupil.png").toString());
        String e = chart.generateEmotionChart(s, dir.resolve("emotions.png").toString());
        List<String> charts = java.util.Arrays.asList(p, e);
        Path pdf = dir.resolve("report.pdf");
        Path txt = dir.resolve("report.txt");
        new PdfReportExporter(DICTIONARIES).export(s, m, charts, pdf.toString());
        new TextReportExporter(DICTIONARIES).export(s, m, charts, txt.toString());
        byte[] bytes = Files.readAllBytes(pdf);
        String content = new String(Files.readAllBytes(txt), java.nio.charset.StandardCharsets.UTF_8);
        return java.util.Arrays.asList(ImageIO.read(java.nio.file.Paths.get(p).toFile()) != null,
                ImageIO.read(java.nio.file.Paths.get(e).toFile()) != null,
                bytes.length > 5 && new String(bytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-"),
                content.contains("Отфильтровано морганий: 1") && content.contains("3.50 мм"));
    }
}
