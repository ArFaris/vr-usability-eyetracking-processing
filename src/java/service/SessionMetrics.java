package service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import model.Emotion;
import model.EmotionCategory;
import model.GazePoint;

public class SessionMetrics {
    private final int rawGazePoints;
    private final int removedBlinks;
    private final int totalGazePoints;
    private final int totalEmotionPoints;
    private final GazePoint maxPupilPoint;
    private final Map<Integer, Double> avgPupilPerAoi;
    private final Map<Integer, Double> dwellTimePerAoi;
    private final Set<Integer> visitedAoiIds;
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
            Map<Integer, Double> avgPupilPerAoi,
            Map<Integer, Double> dwellTimePerAoi,
            Set<Integer> visitedAoiIds,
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

    public Map<Integer, Double> getAvgPupilPerAoi() {
        return Collections.unmodifiableMap(avgPupilPerAoi);
    }

    public Map<Integer, Double> getDwellTimePerAoi() {
        return Collections.unmodifiableMap(dwellTimePerAoi);
    }

    public Set<Integer> getVisitedAoiIds() {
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
