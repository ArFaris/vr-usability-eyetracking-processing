package tests;

import java.sql.SQLException;
import java.util.Objects;

/** Minimal dependency-free test runner; each assertion reports expected/actual. */
final class TestSuite {
    @FunctionalInterface
    interface CheckedSupplier { Object get() throws Exception; }

    @SuppressWarnings("unchecked")
    static <K,V> java.util.Map<K,V> map(K key, V value, Object... rest) {
        java.util.Map<K,V> result = new java.util.LinkedHashMap<>();
        result.put(key, value);
        for (int i = 0; i < rest.length; i += 2) {
            result.put((K) rest[i], (V) rest[i + 1]);
        }
        return result;
    }

    private int passed;
    private int failed;

    void block(String name) {
        System.out.println("\n=== " + name + " ===");
    }

    void check(String id, String scenario, Object expected, CheckedSupplier operation) {
        Object actual;
        try {
            actual = operation.get();
        } catch (Exception | AssertionError ex) {
            actual = ex.getClass().getSimpleName() + ": " + ex.getMessage();
        }
        boolean ok = Objects.equals(expected, actual);
        if (ok) passed++; else failed++;
        System.out.printf("[%s] %s %s | expected=%s | actual=%s%n",
                ok ? "PASS" : "FAIL", id, scenario, expected, actual);
    }

    static String exceptionType(CheckedSupplier operation) throws Exception {
        try {
            operation.get();
            return "no exception";
        } catch (Exception e) {
            return e.getClass().getSimpleName();
        }
    }

    static String sqlState(CheckedSupplier operation) throws Exception {
        try {
            operation.get();
            return "no exception";
        } catch (SQLException e) {
            return e.getSQLState();
        }
    }

    void finish() {
        System.out.printf("%nRESULT: PASS=%d FAIL=%d%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test case(s) failed");
        }
    }
}
