package domain.model;

import java.util.Objects;
import java.util.UUID;

public class AreaOfInterest {
    private final UUID id;
    private final String name;
    private final int xMin;
    private final int xMax;
    private final int yMin;
    private final int yMax;

    public AreaOfInterest(UUID id, String name, int xMin, int xMax, int yMin, int yMax) {
        if (xMin > xMax || yMin > yMax) {
            throw new IllegalArgumentException("Invalid AOI bounds for " + name);
        }
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.xMin = xMin;
        this.xMax = xMax;
        this.yMin = yMin;
        this.yMax = yMax;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getXMin() {
        return xMin;
    }

    public int getXMax() {
        return xMax;
    }

    public int getYMin() {
        return yMin;
    }

    public int getYMax() {
        return yMax;
    }

    public boolean containsPoint(int x, int y) {
        return x >= xMin && x <= xMax && y >= yMin && y <= yMax;
    }

    @Override
    public String toString() {
        return "AreaOfInterest{id=" + id + ", name='" + name + "'}";
    }
}
