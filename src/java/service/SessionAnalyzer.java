package service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import model.AreaOfInterest;
import model.Emotion;
import model.EmotionCategory;
import model.FacialExpressionEvent;
import model.GazePoint;
import model.TestSession;
import model.VRApplication;
import java.util.HashSet;

public class SessionAnalyzer {
    public static final int DEFAULT_GAZE_RATE_HZ = 10;
    public static final int LAST_EVENT_DEFAULT_DURATION_SEC = 1;

    private final int gazeRateHz;
    private final TelemetryDictionaries dictionaries;

    public SessionAnalyzer(int gazeRateHz, TelemetryDictionaries dictionaries) {
        if (gazeRateHz <= 0) {
            throw new IllegalArgumentException("gazeRateHz must be positive");
        }
        this.gazeRateHz = gazeRateHz;
        this.dictionaries = Objects.requireNonNull(dictionaries, "dictionaries must not be null");
    }

    public int getGazeRateHz() {
        return gazeRateHz;
    }

    /**
     * Алгоритм 1 (из КТ2): фильтрация артефактов трекинга (моргания, pupil_size <= 0).
     */
    public int filterBlinks(TestSession session) {
        List<GazePoint> original = session.getGazePoints();
        List<GazePoint> cleaned = new ArrayList<>(original.size());
        for (GazePoint pt : original) {
            if (!pt.isBlink()) {
                cleaned.add(pt);
            }
        }
        int removed = original.size() - cleaned.size();
        session.replaceGazePoints(cleaned);
        return removed;
    }

    /**
     * Алгоритм 2 (из КТ2): сопоставление координат взгляда (point_x, point_y) с геометрией зон AOI.
     */
    public void assignAoi(TestSession session) {
        VRApplication app = session.getApplication();
        for (GazePoint pt : session.getGazePoints()) {
            if (!pt.getAoi().isPresent()) {
                AreaOfInterest matched = app.findAoiByCoords(pt.getPointX(), pt.getPointY()).orElse(null);
                pt.setAoi(matched);
            }
        }
    }

    /**
     * Расчёт всех статистических метрик сессии (аналог process_session из КТ2).
     */
    public SessionMetrics calculateMetrics(TestSession session, int rawGazeCount, int removedBlinks) {
        List<GazePoint> gazePoints = session.getGazePoints();
        List<FacialExpressionEvent> events = session.getFacialEvents();

        GazePoint maxPupilPoint = gazePoints.stream()
                .max(Comparator.comparingDouble(GazePoint::getPupilSize))
                .orElse(null);

        Map<Integer, Double> pupilSums = new TreeMap<>();
        Map<Integer, Integer> aoiCounts = new TreeMap<>();
        Set<Integer> visitedAois = new TreeSet<>();

        Map<Integer, Set<String>> uniqueTimesPerAoi = new TreeMap<>();
        for (GazePoint pt : gazePoints) {
            if (pt.getAoi().isPresent()) {
                int aoiId = pt.getAoi().get().getId();
                visitedAois.add(aoiId);
                pupilSums.put(aoiId, pupilSums.getOrDefault(aoiId, 0.0) + pt.getPupilSize());
                aoiCounts.put(aoiId, aoiCounts.getOrDefault(aoiId, 0) + 1);
                uniqueTimesPerAoi.computeIfAbsent(aoiId, k -> new HashSet<>()).add(pt.getExactTime());
            }
        }

        Map<Integer, Double> avgPupilPerAoi = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> entry : aoiCounts.entrySet()) {
            int aoiId = entry.getKey();
            int count = entry.getValue();
            avgPupilPerAoi.put(aoiId, round2(pupilSums.get(aoiId) / count));
        }

        Map<Integer, Double> dwellTimePerAoi = new LinkedHashMap<>();
        for (Map.Entry<Integer, Set<String>> entry : uniqueTimesPerAoi.entrySet()) {
            dwellTimePerAoi.put(entry.getKey(), (double) entry.getValue().size());
        }

        Map<Integer, Integer> emotionsByCategory = new TreeMap<>();
        Map<Integer, Integer> categoryDurations = new TreeMap<>();
        Map<Integer, Integer> emotionDurations = new TreeMap<>();

        FacialExpressionEvent peakEvent = null;
        for (int i = 0; i < events.size(); i++) {
            FacialExpressionEvent current = events.get(i);
            Emotion emotion = current.getEmotion();
            int categoryId = emotion.getCategory().getId();
            int emotionId = emotion.getId();

            emotionsByCategory.put(categoryId, emotionsByCategory.getOrDefault(categoryId, 0) + 1);

            if (peakEvent == null || current.getIntensity() > peakEvent.getIntensity()) {
                peakEvent = current;
            }

            int durationSec;
            if (i + 1 < events.size()) {
                int delta = events.get(i + 1).getTimeInSeconds() - current.getTimeInSeconds();
                durationSec = Math.max(1, delta);
            } else {
                durationSec = LAST_EVENT_DEFAULT_DURATION_SEC;
            }

            categoryDurations.put(categoryId, categoryDurations.getOrDefault(categoryId, 0) + durationSec);
            emotionDurations.put(emotionId, emotionDurations.getOrDefault(emotionId, 0) + durationSec);
        }

        EmotionCategory predominantCategory = null;
        int predominantCategoryDur = 0;
        for (Map.Entry<Integer, Integer> entry : categoryDurations.entrySet()) {
            if (entry.getValue() > predominantCategoryDur) {
                predominantCategoryDur = entry.getValue();
                predominantCategory = dictionaries.getCategoryById(entry.getKey());
            }
        }

        Emotion predominantEmotionDurObj = null;
        int predominantEmotionDur = 0;
        for (Map.Entry<Integer, Integer> entry : emotionDurations.entrySet()) {
            if (entry.getValue() > predominantEmotionDur) {
                predominantEmotionDur = entry.getValue();
                predominantEmotionDurObj = dictionaries.getEmotionById(entry.getKey());
            }
        }

        Emotion predominantEmotionInt = (peakEvent != null) ? peakEvent.getEmotion() : null;
        double maxEmotionInt = (peakEvent != null) ? round2(peakEvent.getIntensity()) : 0.0;

        return new SessionMetrics(
                rawGazeCount,
                removedBlinks,
                gazePoints.size(),
                events.size(),
                maxPupilPoint,
                avgPupilPerAoi,
                dwellTimePerAoi,
                visitedAois,
                emotionsByCategory,
                predominantCategory,
                predominantCategoryDur,
                predominantEmotionInt,
                maxEmotionInt,
                predominantEmotionDurObj,
                predominantEmotionDur
        );
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
