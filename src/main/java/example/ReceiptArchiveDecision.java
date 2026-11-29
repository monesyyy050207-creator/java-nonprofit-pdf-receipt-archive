package example;

import java.math.BigDecimal;

public final class ReceiptArchiveDecision {
    private ReceiptArchiveDecision() {}

    public static String decide(BigDecimal donationAmount) {
        return donationAmount.signum() > 0 ? "ARCHIVE" : "REVIEW";
    }
}
