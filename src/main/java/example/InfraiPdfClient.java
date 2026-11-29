package example;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

public final class InfraiPdfClient {
    private static final String base_url="https://api.infrai.cc/v1";
    private final HttpClient http;
    private final String key;

    public InfraiPdfClient(String key) {
        this.key = key;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    }

    public String fillAndFlatten(byte[] pdf, Map<String, String> fields) throws IOException, InterruptedException {
        String fieldJson = fields.entrySet().stream()
                .map(e -> quote(e.getKey()) + ":" + quote(e.getValue()))
                .reduce((a, b) -> a + "," + b).orElse("");
        String body = "{\"pdf\":\"" + Base64.getEncoder().encodeToString(pdf)
                + "\",\"fields\":{" + fieldJson + "},\"flatten\":true}";
        String response = send("POST", base_url + "/pdf/form/fill", body);
        return extractBase64(response, "data_base64");
    }

    public void createBucket(String bucket) throws IOException, InterruptedException {
        send("POST", base_url + "/storage/bucket/create", "{\"name\":" + quote(bucket) + "}");
    }

    public void archive(String bucket, String keyName, String flattenedPdfBase64) throws IOException, InterruptedException {
        String body = "{\"data_base64\":" + quote(flattenedPdfBase64) + "}";
        send("PUT", base_url + "/storage/object/put/" + encode(bucket) + "/" + encode(keyName), body);
    }

    private String send(String method, String url, String body) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(60)).header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (response.statusCode() == 429 && attempt < 3) {
                long delay = retryDelay(response, attempt++);
                Thread.sleep(delay);
                continue;
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IOException("Infrai transport status " + response.statusCode() + ": " + envelope);
            }
            if (!envelope.contains("\"ok\":true")) {
                throw new IOException("Infrai request rejected: " + envelope);
            }
            return envelope;
        }
    }

    private static long retryDelay(HttpResponse<String> response, int attempt) {
        return response.headers().firstValue("Retry-After").map(Long::parseLong).orElse(1L << attempt) * 1000L;
    }

    private static String extractBase64(String json, String field) throws IOException {
        String marker = "\"" + field + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) throw new IOException("Flattened PDF data was not returned");
        int valueStart = start + marker.length();
        int end = json.indexOf('"', valueStart);
        return json.substring(valueStart, end);
    }

    private static String quote(String value) { return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""; }
    private static String encode(String value) { return value.replace("/", "%2F"); }
}
