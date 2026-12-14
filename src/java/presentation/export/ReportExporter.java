package presentation.export;

import java.io.IOException;
import java.util.List;
import domain.model.TestSession;
import domain.model.SessionMetrics;

public interface ReportExporter {
    String getFormatName();

    void export(TestSession session, SessionMetrics metrics, List<String> chartPaths, String outputPath)
            throws IOException;
}
