package domain.model;

import java.time.Duration;
import java.util.Locale;
import java.util.UUID;

public abstract class TelemetryRecord {
    protected final UUID id;
    protected final Duration exactTime;

    protected TelemetryRecord(UUID id, Duration exactTime) {
        this.id = id;
        this.exactTime = exactTime;
    }

    public UUID getId() {
        return id;
    }

    public Duration getExactTime() {
        return exactTime;
    }

    /** Whole elapsed seconds, retained for the original KT3 statistics. */
    public int getTimeInSeconds() {
        if (!hasValidTimestamp()) {
            return -1;
        }
        return Math.toIntExact(exactTime.getSeconds());
    }

    /** Exact elapsed time for chart coordinates (including fractions). */
    public double getElapsedSeconds() {
        if (!hasValidTimestamp()) {
            return -1;
        }
        return exactTime.getSeconds() + exactTime.getNano() / 1_000_000_000.0;
    }

    public String formatExactTime() {
        if (!hasValidTimestamp()) {
            return "Invalid";
        }
        long seconds = exactTime.getSeconds();
        String result = String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
        if (exactTime.getNano() != 0) {
            String fraction = String.format(Locale.ROOT, "%09d", exactTime.getNano())
                    .replaceFirst("0+$", "");
            return result + "." + fraction;
        }
        return result;
    }

    protected boolean hasValidTimestamp() {
        return exactTime != null && !exactTime.isNegative()
                && exactTime.getSeconds() < Integer.MAX_VALUE;
    }

    public abstract boolean isValid();

    public abstract String describe();
}
