package domain.model;

import java.util.Locale;
import java.time.Duration;
import java.util.UUID;

public class FacialExpressionEvent extends TelemetryRecord {
    public static final double MIN_INTENSITY = 0.0;
    public static final double MAX_INTENSITY = 1.0;

    private final Emotion emotion;
    private final double intensity;

    public FacialExpressionEvent(UUID id, Duration exactTime, Emotion emotion, double intensity) {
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
        return id != null
                && hasValidTimestamp()
                && emotion != null
                && intensity >= MIN_INTENSITY
                && intensity <= MAX_INTENSITY;
    }

    @Override
    public String describe() {
        String emoName = (emotion != null) ? emotion.getName() : "Unknown";
        return String.format(Locale.US, "FacialExpressionEvent{id=%s, time=%s, emotion=%s, intensity=%.2f}",
                id, formatExactTime(), emoName, intensity);
    }
}
