package domain.model;

import java.util.Set;
import java.util.UUID;

/** Results of the domain algorithms, independent of SQL and report export. */
public final class AnalysisResult {
    private final SessionMetrics metrics;
    private final Set<UUID> removedBlinkIds;

    public AnalysisResult(SessionMetrics metrics, Set<UUID> removedBlinkIds) {
        this.metrics = metrics;
        this.removedBlinkIds = Set.copyOf(removedBlinkIds);
    }

    public SessionMetrics getMetrics() { return metrics; }
    public Set<UUID> getRemovedBlinkIds() { return removedBlinkIds; }
}
