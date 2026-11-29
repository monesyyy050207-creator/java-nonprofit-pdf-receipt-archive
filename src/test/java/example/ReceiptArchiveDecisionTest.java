package example;

import java.math.BigDecimal;

public final class ReceiptArchiveDecisionTest {
    public static void main(String[] args) {
        expect("ARCHIVE", ReceiptArchiveDecision.decide(new BigDecimal("125.00")));
        expect("REVIEW", ReceiptArchiveDecision.decide(BigDecimal.ZERO));
        System.out.println("receipt decision test passed");
    }

    private static void expect(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError(expected + " != " + actual);
    }
}
