package festbuddy;

/**
 * A tiny self contained test framework so the project needs no external
 * test libraries and runs with plain javac / java. It provides the same
 * essentials as JUnit (assertions, pass / fail counting) in a form the
 * grader can run with zero setup.
 */
public class TestFramework {

    private int passed = 0;
    private int failed = 0;
    private final String suiteName;

    public TestFramework(String suiteName) {
        this.suiteName = suiteName;
        System.out.println("\n=== " + suiteName + " ===");
    }

    public void check(String label, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("  [PASS] " + label);
        } else {
            failed++;
            System.out.println("  [FAIL] " + label);
        }
    }

    public void assertEquals(String label, Object expected, Object actual) {
        boolean ok = (expected == null && actual == null)
                || (expected != null && expected.equals(actual));
        if (!ok) {
            System.out.println("         expected=" + expected + " actual=" + actual);
        }
        check(label, ok);
    }

    public void assertTrue(String label, boolean condition) {
        check(label, condition);
    }

    public void assertThrows(String label, Class<? extends Throwable> expected,
                             Runnable action) {
        try {
            action.run();
            check(label + " (expected " + expected.getSimpleName() + ")", false);
        } catch (Throwable t) {
            check(label, expected.isInstance(t));
        }
    }

    /** Prints the summary and returns true if everything passed. */
    public boolean summary() {
        System.out.println("  ----");
        System.out.println("  " + suiteName + ": " + passed + " passed, "
                + failed + " failed");
        return failed == 0;
    }

    public int getFailed() {
        return failed;
    }
}
