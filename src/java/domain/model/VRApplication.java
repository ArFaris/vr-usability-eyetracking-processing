package domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class VRApplication {
    private final UUID id;
    private final String name;
    private final String version;
    private final List<AreaOfInterest> areasOfInterest;

    public VRApplication(UUID id, String name, String version, List<AreaOfInterest> areasOfInterest) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.version = Objects.requireNonNull(version, "version must not be null");
        this.areasOfInterest = new ArrayList<>();
        if (areasOfInterest != null) {
            this.areasOfInterest.addAll(areasOfInterest);
        }
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getVersion() {
        return version;
    }

    public List<AreaOfInterest> getAreasOfInterest() {
        return Collections.unmodifiableList(areasOfInterest);
    }

    public void addAoi(AreaOfInterest aoi) {
        areasOfInterest.add(Objects.requireNonNull(aoi, "aoi must not be null"));
    }

    public Optional<AreaOfInterest> findAoiByCoords(int x, int y) {
        for (AreaOfInterest aoi : areasOfInterest) {
            if (aoi.containsPoint(x, y)) {
                return Optional.of(aoi);
            }
        }
        return Optional.empty();
    }

    public Optional<AreaOfInterest> findAoiById(UUID aoiId) {
        for (AreaOfInterest aoi : areasOfInterest) {
            if (aoi.getId().equals(aoiId)) {
                return Optional.of(aoi);
            }
        }
        return Optional.empty();
    }
}
