package domain.model;

import java.util.Locale;

public class FacialExpressionEvent extends TelemetryRecord {
    public static final double MIN_INTENSITY = 0.0;
    public static final double MAX_INTENSITY = 1.0;

    private final Emotion emotion;
    private final double intensity;

    public FacialExpressionEvent(int id, String exactTime, Emotion emotion, double intensity) {
        super(id, exactTime);
        this.emotion = emotion;
        this.intensity = intensity;
    }

    public Emotion getEmotion() {
        return emotion;
    }

    public double getIntensity() {
        return intensity;
    }

    @Override
    public boolean isValid() {
        return id > 0
                && hasValidTimestamp()
                && emotion != null
                && intensity >= MIN_INTENSITY
                && intensity <= MAX_INTENSITY;
    }

    @Override
    public String describe() {
        String emoName = (emotion != null) ? emotion.getName() : "Unknown";
        return String.format(Locale.US, "FacialExpressionEvent{id=%d, time=%s, emotion=%s, intensity=%.2f}",
                id, exactTime, emoName, intensity);
    }
}
