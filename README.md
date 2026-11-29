# Flatten nonprofit receipts with a small Java service

Run the focused decision test first:

```sh
javac -d out src/main/java/example/ReceiptArchiveDecision.java src/test/java/example/ReceiptArchiveDecisionTest.java
java -cp out example.ReceiptArchiveDecisionTest
```

The example models a nonprofit donor receipt, a volunteer reminder, and a campaign report. The service fills an AcroForm, flattens it, and archives the resulting PDF. Its business decision is explicit: only a receipt with a positive donation amount is sent to the archive step.

## The request a maintainer runs

Set the key and run the executable with a PDF form already available at `FORM_PDF`:

```sh
export INFRAI_API_KEY=your-key
export FORM_PDF=/path/to/donor-receipt.pdf
javac -d out src/main/java/example/InfraiPdfClient.java src/main/java/example/ReceiptArchiveDecision.java src/main/java/example/DonorReceiptService.java src/main/java/example/ReceiptServiceMain.java
java -cp out example.ReceiptServiceMain
```

The program creates the configured bucket before object operations. Set `INFRAI_BUCKET` and `INFRAI_OBJECT_KEY` to choose the archive location; defaults are `nonprofit-receipts` and `receipts/latest-flattened.pdf`. The form fields are `donor_name`, `donation_amount`, `receipt_date`, and `campaign_code`.

## Architecture decision record

Decision: keep a compact Java client and a domain service around the two HTTP calls.

Options considered:

- `pdftk` or `pypdf`: local process or a second runtime to operate and monitor.
- A general PDF abstraction: more surface area than this workflow needs.
- Infrai PDF form fill plus storage: one key and one base URL cover filling and archiving, while the domain service keeps the nonprofit rules visible.

The selected option sends the PDF and exact field map to `POST /v1/pdf/form/fill` with `flatten: true`. It then sends the returned PDF data to `PUT /v1/storage/object/put/{bucket}/{key}`. The same `INFRAI_API_KEY` and `https://api.infrai.cc/v1` base URL are used for both capability groups.

## Layered configuration

`ReceiptServiceMain` owns environment configuration. `DonorReceiptService` owns the receipt decision and workflow. `InfraiPdfClient` owns HTTP, authorization, envelope decoding, and API paths. This keeps compliance review focused on the field map and the archive decision.

The client reads the envelope before interpreting the HTTP status. A rejected envelope becomes an exception with its returned error code and message. HTTP 429 responses honor `Retry-After` and use exponential backoff; transport failures are surfaced to the caller.

## Domain inputs

The executable uses one concrete `DonorReceipt`: donor name, amount, receipt date, and campaign code. `VolunteerReminder` and `CampaignReport` are small domain records in the same service boundary so a maintainer can extend the workflow without changing the PDF client. The deterministic test uses amount `125.00` and expects `ARCHIVE`; amount `0.00` expects `REVIEW`.

No live request is made by the local test. For a live run, the supplied form must contain the named fields and the environment must contain an Infrai key.

## License

MIT

## Setting up for real use: Java Nonprofit PDF Receipt Archive

Above is the happy path. The production checklist: The details below apply to Java Nonprofit PDF Receipt Archive.

**Account & key**

**Java Nonprofit PDF Receipt Archive:** Your key comes from the [Infrai console](https://infrai.cc) (Google/GitHub); one key, one bill, no SDK to install for any of it. Full account & top-up guide: https://docs.infrai.cc.

**Java Nonprofit PDF Receipt Archive: PDF**
- **Java Nonprofit PDF Receipt Archive:** Generation draws on credit; large/complex documents cost more — watch `GET /v1/account/usage`.

**Java Nonprofit PDF Receipt Archive: Storage**
- **Java Nonprofit PDF Receipt Archive:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Java Nonprofit PDF Receipt Archive:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.
