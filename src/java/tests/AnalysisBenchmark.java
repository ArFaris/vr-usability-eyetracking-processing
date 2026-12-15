package tests;

import domain.model.*;
import java.util.Arrays;

/** Wall-clock estimate for domain processing; excludes JDBC, data creation and export. */
public final class AnalysisBenchmark {
    private static TestSession sample() {
        TestSession s = DomainTests.session();
        for (int i = 0; i < 9000; i++) {
            s.addGazePoint(DomainTests.point(i + 1, i * 100L, i % 1000, (i * 13) % 1000,
                    i % 50 == 0 ? 0 : 3.5, null));
        }
        for (int i = 0; i < 300; i++) {
            s.addFacialEvent(new FacialExpressionEvent(DomainTests.id(10000+i),
                    java.time.Duration.ofSeconds(i*3), DomainTests.HAPPY, 0.5));
        }
        return s;
    }

    public static void main(String[] args) {
        long[] times = new long[21];
        for (int i = -5; i < times.length; i++) {
            TestSession session = sample();
            long start = System.nanoTime();
            SessionMetrics metrics = DomainTests.ANALYZER.analyze(session).getMetrics();
            long elapsed = System.nanoTime() - start;
            if (metrics.getRemovedBlinks() != 180 || metrics.getTotalGazePoints() != 8820
                    || metrics.getTotalEmotionPoints() != 300) throw new AssertionError("Wrong result");
            if (i >= 0) times[i] = elapsed;
        }
        Arrays.sort(times);
        System.out.println("JVM " + System.getProperty("java.version") + "; 9000 gaze, 300 events; removed=180, retained=8820");
        System.out.println("Domain only; warmup=5, runs=21, median_ms=" + times[10]/1000000.0);
    }
}
