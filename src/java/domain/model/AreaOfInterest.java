package domain.model;

import java.util.Objects;

public class AreaOfInterest {
    private final int id;
    private final String name;
    private final int xMin;
    private final int xMax;
    private final int yMin;
    private final int yMax;

    public AreaOfInterest(int id, String name, int xMin, int xMax, int yMin, int yMax) {
        if (xMin > xMax || yMin > yMax) {
            throw new IllegalArgumentException("Invalid AOI bounds for " + name);
        }
        this.id = id;
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.xMin = xMin;
        this.xMax = xMax;
        this.yMin = yMin;
        this.yMax = yMax;
    }

    public int getId() {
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
