package presentation.export;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import domain.model.GazePoint;
import domain.model.TestSession;
import domain.model.SessionMetrics;
import domain.service.TelemetryDictionaries;
import java.nio.file.Paths;

public class TextReportExporter implements ReportExporter {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final TelemetryDictionaries dictionaries;

    public TextReportExporter(TelemetryDictionaries dictionaries) {
        this.dictionaries = Objects.requireNonNull(dictionaries, "dictionaries must not be null");
    }

    @Override
    public String getFormatName() {
        return "TXT";
    }

    @Override
    public void export(TestSession session, SessionMetrics metrics, List<String> chartPaths, String outputPath)
            throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("  ИТОГОВЫЙ ОТЧЕТ: ЮЗАБИЛИТИ-ТЕСТИРОВАНИЕ VR (ТЕЛЕМЕТРИЯ)\n");
        sb.append("============================================================\n");
        sb.append("Сессия ID: ").append(session.getId()).append("\n");
        sb.append("Дата обработки: ").append(session.getSessionDate().format(DATE_FMT)).append("\n");
        sb.append("VR-приложение: ").append(session.getApplication().getName())
          .append(" v").append(session.getApplication().getVersion()).append("\n");
        sb.append("Респондент: возраст ").append(session.getRespondent().getAge())
          .append(", пол: ").append(session.getRespondent().getGender())
          .append(", коррекция зрения: ").append(session.getRespondent().getVisionCorrection()).append("\n\n");

        sb.append("1. ОБЩИЕ МЕТРИКИ\n");
        sb.append("   • Исходных точек взгляда: ").append(metrics.getRawGazePoints()).append("\n");
        sb.append("   • Отфильтровано морганий: ").append(metrics.getRemovedBlinks()).append("\n");
        sb.append("   • Валидных точек взгляда: ").append(metrics.getTotalGazePoints()).append("\n");
        sb.append("   • Событий мимики: ").append(metrics.getTotalEmotionPoints()).append("\n\n");

        sb.append("2. АНАЛИЗ ВЗГЛЯДА (GAZE & AOI)\n");
        GazePoint maxP = metrics.getMaxPupilPoint();
        if (maxP != null) {
            String aoiStr = maxP.getAoi().map(a -> String.valueOf(a.getId())).orElse("None");
            sb.append(String.format(Locale.US,
                    "   • Максимальный зрачок: %.2f мм (Время: %s, Зона: %s)%n",
                    maxP.getPupilSize(), maxP.getExactTime(), aoiStr));
        }
        sb.append("   • Посещённые зоны (Set AOI ID): ").append(metrics.getVisitedAoiIds()).append("\n");
        sb.append("   • Средний зрачок по зонам:\n");
        for (Map.Entry<Integer, Double> entry : metrics.getAvgPupilPerAoi().entrySet()) {
            String aoiName = session.getApplication().findAoiById(entry.getKey())
                    .map(a -> a.getName()).orElse("Неизвестная зона");
            sb.append(String.format(Locale.US, "       - Зона %d (%s): %.2f мм%n",
                    entry.getKey(), aoiName, entry.getValue()));
        }
        sb.append("   • Общее время фиксации взгляда:\n");
        for (Map.Entry<Integer, Double> entry : metrics.getDwellTimePerAoi().entrySet()) {
            String aoiName = session.getApplication().findAoiById(entry.getKey())
                    .map(a -> a.getName()).orElse("Неизвестная зона");
            sb.append(String.format(Locale.US, "       - Зона %d (%s): %.2f сек.%n",
                    entry.getKey(), aoiName, entry.getValue()));
        }
        sb.append("\n");

        sb.append("3. АНАЛИЗ ЭМОЦИЙ\n");
        sb.append("   • Зафиксированные категории:\n");
        for (Map.Entry<Integer, Integer> entry : metrics.getEmotionsByCategory().entrySet()) {
            String catName = dictionaries.getCategoryById(entry.getKey()).getName();
            sb.append("       - ").append(catName).append(": ").append(entry.getValue()).append(" фиксаций\n");
        }
        if (metrics.getPredominantCategory() != null) {
            sb.append("   • Преобладающая категория: ")
              .append(metrics.getPredominantCategory().getName())
              .append(" (").append(metrics.getPredominantCategoryDurationSec()).append(" сек.)\n");
        }
        if (metrics.getPredominantEmotionIntensity() != null) {
            sb.append(String.format(Locale.US,
                    "   • Главная эмоция (интенсивность): %s (Интенсивность: %.2f)%n",
                    metrics.getPredominantEmotionIntensity().getName(), metrics.getMaxEmotionIntensity()));
        }
        if (metrics.getPredominantEmotionDuration() != null) {
            sb.append("   • Главная эмоция (длительность): ")
              .append(metrics.getPredominantEmotionDuration().getName())
              .append(" (").append(metrics.getPredominantEmotionDurationSec()).append(" сек.)\n");
        }

        if (chartPaths != null && !chartPaths.isEmpty()) {
            sb.append("\n4. СФОРМИРОВАННЫЕ ГРАФИКИ\n");
            for (String path : chartPaths) {
                sb.append("   • ").append(path).append("\n");
            }
        }

        Files.write(Paths.get(outputPath), sb.toString().getBytes(StandardCharsets.UTF_8));
    }
}
