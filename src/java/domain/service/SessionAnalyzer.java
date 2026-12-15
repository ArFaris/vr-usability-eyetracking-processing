package domain.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import domain.model.SessionMetrics;
import domain.model.AnalysisResult;
import domain.model.AreaOfInterest;
import domain.model.Emotion;
import domain.model.EmotionCategory;
import domain.model.FacialExpressionEvent;
import domain.model.GazePoint;
import domain.model.TestSession;
import domain.model.VRApplication;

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

    /** Checks persisted telemetry before either algorithm can change the session. */
    public void validateSession(TestSession session) {
        Objects.requireNonNull(session, "session");
        Set<UUID> gazeIds = new HashSet<>();
        for (GazePoint point : session.getGazePoints()) {
            if (!point.isValid() || !gazeIds.add(point.getId())) {
                throw new IllegalArgumentException("Invalid or duplicate gaze point: " + point.getId());
            }
            if (point.getAoi().isPresent()
                    && !session.getApplication().findAoiById(point.getAoi().get().getId()).isPresent()) {
                throw new IllegalArgumentException("AOI belongs to another application: " + point.getId());
            }
        }
        Set<UUID> eventIds = new HashSet<>();
        for (FacialExpressionEvent event : session.getFacialEvents()) {
            if (!event.isValid() || !eventIds.add(event.getId())
                    || dictionaries.getEmotionById(event.getEmotion().getId()) == null
                    || dictionaries.getEmotionById(event.getEmotion().getId()).getCategory().getId()
                       != event.getEmotion().getCategory().getId()) {
                throw new IllegalArgumentException("Invalid or duplicate facial event: " + event.getId());
            }
        }
    }

    /** Orchestration of the two separate KT2/KT3 algorithms and metric calculation. */
    public AnalysisResult analyze(TestSession session) {
        validateSession(session);
        int rawCount = session.getGazePoints().size();
        Set<UUID> removedIds = new LinkedHashSet<>();
        for (GazePoint point : session.getGazePoints()) {
            if (point.isBlink()) {
                removedIds.add(point.getId());
            }
        }
        int removed = filterBlinks(session);
        assignAoi(session);
        return new AnalysisResult(calculateMetrics(session, rawCount, removed), removedIds);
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
            AreaOfInterest existing = pt.getAoi()
                    .flatMap(aoi -> app.findAoiById(aoi.getId()))
                    .filter(aoi -> aoi.containsPoint(pt.getPointX(), pt.getPointY()))
                    .orElse(null);
            if (existing != null) {
                pt.setAoi(existing);
            } else {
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

        Map<UUID, Double> pupilSums = new TreeMap<>();
        Map<UUID, Integer> aoiCounts = new TreeMap<>();
        Set<UUID> visitedAois = new TreeSet<>();

        for (GazePoint pt : gazePoints) {
            if (pt.getAoi().isPresent()) {
                UUID aoiId = pt.getAoi().get().getId();
                visitedAois.add(aoiId);
                pupilSums.put(aoiId, pupilSums.getOrDefault(aoiId, 0.0) + pt.getPupilSize());
                aoiCounts.put(aoiId, aoiCounts.getOrDefault(aoiId, 0) + 1);
            }
        }

        Map<UUID, Double> avgPupilPerAoi = new LinkedHashMap<>();
        Map<UUID, Double> dwellTimePerAoi = new LinkedHashMap<>();
        for (Map.Entry<UUID, Integer> entry : aoiCounts.entrySet()) {
            UUID aoiId = entry.getKey();
            int count = entry.getValue();
            avgPupilPerAoi.put(aoiId, round2(pupilSums.get(aoiId) / count));
            dwellTimePerAoi.put(aoiId, round2((double) count / gazeRateHz));
        }

        Map<Integer, Integer> emotionsByCategory = new TreeMap<>();
        Map<Integer, Integer> categoryDurations = new TreeMap<>();
        Map<Integer, Integer> emotionDurations = new TreeMap<>();

        List<FacialExpressionEvent> sortedEvents = new ArrayList<>(events);
        sortedEvents.sort(Comparator.comparing(FacialExpressionEvent::getExactTime));

        FacialExpressionEvent peakEvent = null;
        for (int i = 0; i < sortedEvents.size(); i++) {
            FacialExpressionEvent current = sortedEvents.get(i);
            Emotion emotion = current.getEmotion();
            int categoryId = emotion.getCategory().getId();
            int emotionId = emotion.getId();

            emotionsByCategory.put(categoryId, emotionsByCategory.getOrDefault(categoryId, 0) + 1);

            if (peakEvent == null || current.getIntensity() > peakEvent.getIntensity()) {
                peakEvent = current;
            }

            int durationSec;
            if (i + 1 < sortedEvents.size()) {
                int delta = sortedEvents.get(i + 1).getTimeInSeconds() - current.getTimeInSeconds();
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
