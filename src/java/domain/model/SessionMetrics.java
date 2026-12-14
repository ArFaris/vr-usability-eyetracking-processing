package domain.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class SessionMetrics {
    private final int rawGazePoints;
    private final int removedBlinks;
    private final int totalGazePoints;
    private final int totalEmotionPoints;
    private final GazePoint maxPupilPoint;
    private final Map<UUID, Double> avgPupilPerAoi;
    private final Map<UUID, Double> dwellTimePerAoi;
    private final Set<UUID> visitedAoiIds;
    private final Map<Integer, Integer> emotionsByCategory;
    private final EmotionCategory predominantCategory;
    private final int predominantCategoryDurationSec;
    private final Emotion predominantEmotionIntensity;
    private final double maxEmotionIntensity;
    private final Emotion predominantEmotionDuration;
    private final int predominantEmotionDurationSec;

    public SessionMetrics(
            int rawGazePoints,
            int removedBlinks,
            int totalGazePoints,
            int totalEmotionPoints,
            GazePoint maxPupilPoint,
            Map<UUID, Double> avgPupilPerAoi,
            Map<UUID, Double> dwellTimePerAoi,
            Set<UUID> visitedAoiIds,
            Map<Integer, Integer> emotionsByCategory,
            EmotionCategory predominantCategory,
            int predominantCategoryDurationSec,
            Emotion predominantEmotionIntensity,
            double maxEmotionIntensity,
            Emotion predominantEmotionDuration,
            int predominantEmotionDurationSec) {
        this.rawGazePoints = rawGazePoints;
        this.removedBlinks = removedBlinks;
        this.totalGazePoints = totalGazePoints;
        this.totalEmotionPoints = totalEmotionPoints;
        this.maxPupilPoint = maxPupilPoint;
        this.avgPupilPerAoi = new LinkedHashMap<>(avgPupilPerAoi);
        this.dwellTimePerAoi = new LinkedHashMap<>(dwellTimePerAoi);
        this.visitedAoiIds = new LinkedHashSet<>(visitedAoiIds);
        this.emotionsByCategory = new LinkedHashMap<>(emotionsByCategory);
        this.predominantCategory = predominantCategory;
        this.predominantCategoryDurationSec = predominantCategoryDurationSec;
        this.predominantEmotionIntensity = predominantEmotionIntensity;
        this.maxEmotionIntensity = maxEmotionIntensity;
        this.predominantEmotionDuration = predominantEmotionDuration;
        this.predominantEmotionDurationSec = predominantEmotionDurationSec;
    }

    public int getRawGazePoints() {
        return rawGazePoints;
    }

    public int getRemovedBlinks() {
        return removedBlinks;
    }

    public int getTotalGazePoints() {
        return totalGazePoints;
    }

    public int getTotalEmotionPoints() {
        return totalEmotionPoints;
    }

    public GazePoint getMaxPupilPoint() {
        return maxPupilPoint;
    }

    public Map<UUID, Double> getAvgPupilPerAoi() {
        return Collections.unmodifiableMap(avgPupilPerAoi);
    }

    public Map<UUID, Double> getDwellTimePerAoi() {
        return Collections.unmodifiableMap(dwellTimePerAoi);
    }

    public Set<UUID> getVisitedAoiIds() {
        return Collections.unmodifiableSet(visitedAoiIds);
    }

    public Map<Integer, Integer> getEmotionsByCategory() {
        return Collections.unmodifiableMap(emotionsByCategory);
    }

    public EmotionCategory getPredominantCategory() {
        return predominantCategory;
    }

    public int getPredominantCategoryDurationSec() {
        return predominantCategoryDurationSec;
    }

    public Emotion getPredominantEmotionIntensity() {
        return predominantEmotionIntensity;
    }

    public double getMaxEmotionIntensity() {
        return maxEmotionIntensity;
    }

    public Emotion getPredominantEmotionDuration() {
        return predominantEmotionDuration;
    }

    public int getPredominantEmotionDurationSec() {
        return predominantEmotionDurationSec;
    }
}
