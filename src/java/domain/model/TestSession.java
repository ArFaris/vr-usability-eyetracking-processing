package domain.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class TestSession {
    private final UUID id;
    private final Respondent respondent;
    private final VRApplication application;
    private final LocalDateTime sessionDate;
    private final List<GazePoint> gazePoints;
    private final List<FacialExpressionEvent> facialEvents;

    public TestSession(UUID id, Respondent respondent, VRApplication application, LocalDateTime sessionDate) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.respondent = Objects.requireNonNull(respondent, "respondent must not be null");
        this.application = Objects.requireNonNull(application, "application must not be null");
        this.sessionDate = Objects.requireNonNull(sessionDate, "sessionDate must not be null");
        this.gazePoints = new ArrayList<>();
        this.facialEvents = new ArrayList<>();
    }

    public UUID getId() {
        return id;
    }

    public Respondent getRespondent() {
        return respondent;
    }

    public VRApplication getApplication() {
        return application;
    }

    public LocalDateTime getSessionDate() {
        return sessionDate;
    }

    public List<GazePoint> getGazePoints() {
        return Collections.unmodifiableList(gazePoints);
    }

    public List<FacialExpressionEvent> getFacialEvents() {
        return Collections.unmodifiableList(facialEvents);
    }

    public void addGazePoint(GazePoint point) {
        gazePoints.add(Objects.requireNonNull(point, "point must not be null"));
    }

    public void addFacialEvent(FacialExpressionEvent event) {
        facialEvents.add(Objects.requireNonNull(event, "event must not be null"));
    }

    public void replaceGazePoints(List<GazePoint> filteredPoints) {
        Objects.requireNonNull(filteredPoints, "filteredPoints must not be null");
        this.gazePoints.clear();
        this.gazePoints.addAll(filteredPoints);
    }
}
