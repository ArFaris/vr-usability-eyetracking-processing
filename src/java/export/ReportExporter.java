package export;

import java.io.IOException;
import java.util.List;
import model.TestSession;
import service.SessionMetrics;

public interface ReportExporter {
    String getFormatName();

    void export(TestSession session, SessionMetrics metrics, List<String> chartPaths, String outputPath)
            throws IOException;
}
