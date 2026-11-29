package example;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;

public final class DonorReceiptService {
    public record DonorReceipt(String donorName, BigDecimal donationAmount, LocalDate receiptDate, String campaignCode) {}
    public record VolunteerReminder(String volunteerName, LocalDate dueDate) {}
    public record CampaignReport(String campaignCode, int receiptCount) {}

    private final InfraiPdfClient client;
    public DonorReceiptService(InfraiPdfClient client) { this.client = client; }

    public String issue(DonorReceipt receipt, Path form, String bucket, String objectKey) throws IOException, InterruptedException {
        if (!"ARCHIVE".equals(ReceiptArchiveDecision.decide(receipt.donationAmount()))) return "REVIEW";
        client.createBucket(bucket);
        Map<String, String> fields = Map.of("donor_name", receipt.donorName(), "donation_amount", receipt.donationAmount().toPlainString(), "receipt_date", receipt.receiptDate().toString(), "campaign_code", receipt.campaignCode());
        String flattened = client.fillAndFlatten(Files.readAllBytes(form), fields);
        client.archive(bucket, objectKey, flattened);
        return "ARCHIVE";
    }
}
