package tests;

import java.nio.file.Path;

public final class UnitTests {
    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        TestSuite suite = new TestSuite();
        DomainTests.run(suite, java.nio.file.Paths.get(args.length == 0 ? "out/test-artifacts" : args[0]));
        MapperTests.run(suite);
        suite.finish();
    }
}
