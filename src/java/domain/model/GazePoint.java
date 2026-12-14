package domain.model;

import java.util.Locale;
import java.util.Optional;

public class GazePoint extends TelemetryRecord {
    public static final double BLINK_THRESHOLD = 0.0;

    private final int pointX;
    private final int pointY;
    private final double pupilSize;
    private AreaOfInterest aoi;

    public GazePoint(int id, String exactTime, int pointX, int pointY, double pupilSize, AreaOfInterest aoi) {
        super(id, exactTime);
        this.pointX = pointX;
        this.pointY = pointY;
        this.pupilSize = pupilSize;
        this.aoi = aoi;
    }

    public int getPointX() {
        return pointX;
    }

    public int getPointY() {
        return pointY;
    }

    public double getPupilSize() {
        return pupilSize;
    }

    public Optional<AreaOfInterest> getAoi() {
        return Optional.ofNullable(aoi);
    }

    public void setAoi(AreaOfInterest aoi) {
        this.aoi = aoi;
    }

    public boolean isBlink() {
        return pupilSize <= BLINK_THRESHOLD;
    }

    @Override
    public boolean isValid() {
        return id > 0 && hasValidTimestamp() && pupilSize >= 0.0;
    }

    @Override
    public String describe() {
        String aoiLabel = (aoi != null) ? ("AOI #" + aoi.getId() + " (" + aoi.getName() + ")") : "None";
        return String.format(Locale.US, "GazePoint{id=%d, time=%s, coords=(%d,%d), pupil=%.2f mm, aoi=%s}",
                id, exactTime, pointX, pointY, pupilSize, aoiLabel);
    }
}
