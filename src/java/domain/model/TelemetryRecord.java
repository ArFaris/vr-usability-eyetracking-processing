package domain.model;

import java.util.regex.Pattern;

public abstract class TelemetryRecord {
    public static final Pattern TIME_PATTERN = Pattern.compile("^\\d{2}:\\d{2}$");

    protected final int id;
    protected final String exactTime;

    protected TelemetryRecord(int id, String exactTime) {
        this.id = id;
        this.exactTime = exactTime;
    }

    public int getId() {
        return id;
    }

    public String getExactTime() {
        return exactTime;
    }

    public int getTimeInSeconds() {
        if (!hasValidTimestamp()) {
            return -1;
        }
        String[] parts = exactTime.split(":");
        int minutes = Integer.parseInt(parts[0]);
        int seconds = Integer.parseInt(parts[1]);
        return minutes * 60 + seconds;
    }

    protected boolean hasValidTimestamp() {
        if (exactTime == null || !TIME_PATTERN.matcher(exactTime).matches()) {
            return false;
        }
        String[] parts = exactTime.split(":");
        int seconds = Integer.parseInt(parts[1]);
        return seconds >= 0 && seconds < 60;
    }

    public abstract boolean isValid();

    public abstract String describe();
}
