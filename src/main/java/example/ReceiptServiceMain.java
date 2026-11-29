package example;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;

public final class ReceiptServiceMain {
    public static void main(String[] args) throws Exception {
        String apiKey = required("INFRAI_API_KEY");
        Path form = Path.of(required("FORM_PDF"));
        String bucket = System.getenv().getOrDefault("INFRAI_BUCKET", "nonprofit-receipts");
        String objectKey = System.getenv().getOrDefault("INFRAI_OBJECT_KEY", "receipts/latest-flattened.pdf");
        DonorReceiptService service = new DonorReceiptService(new InfraiPdfClient(apiKey));
        DonorReceiptService.DonorReceipt receipt = new DonorReceiptService.DonorReceipt("Ada Lovelace", new BigDecimal("125.00"), LocalDate.now(), "SPRING-26");
        System.out.println(service.issue(receipt, form, bucket, objectKey));
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value;
    }
}
