package example.game;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class InfraiAccountClient {
    public static final String BASE_URL = "https://api.infrai.cc/v1";
    private final HttpClient http;
    private final String key;

    public InfraiAccountClient(String key) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.key = key;
    }

    public String createKey(String projectId, String name, String scopes, String idempotencyKey) throws IOException, InterruptedException {
        return request("POST", "/account/keys/create", "{\"project_id\":\"" + json(projectId) + "\",\"name\":\"" + json(name) + "\",\"scopes\":" + scopes + ",\"idempotency_key\":\"" + json(idempotencyKey) + "}" );
    }

    public String createUser(String email, String password, String name, String idempotencyKey) throws IOException, InterruptedException {
        return request("POST", "/auth/user/create", "{\"email\":\"" + json(email) + "\",\"password\":\"" + json(password) + "\",\"name\":\"" + json(name) + "\",\"idempotency_key\":\"" + json(idempotencyKey) + "}" );
    }

    public String rotateKey(String id, int graceHours, String idempotencyKey) throws IOException, InterruptedException {
        return request("POST", "/account/keys/rotate/" + encodePath(id), "{\"grace_hours\":" + graceHours + ",\"idempotency_key\":\"" + json(idempotencyKey) + "}" );
    }

    public String revokeKey(String id) throws IOException, InterruptedException {
        return request("DELETE", "/account/keys/revoke/" + encodePath(id), null);
    }

    public String deleteUser(String id) throws IOException, InterruptedException {
        return request("DELETE", "/auth/user/delete/" + encodePath(id), null);
    }

    private String request(String method, String path, String body) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                    .timeout(Duration.ofSeconds(30)).header("Authorization", "Bearer " + key)
                    .header("Accept", "application/json").method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            boolean accepted = envelope.contains("\"ok\":true");
            if (!accepted && response.statusCode() != 429) {
                throw new IllegalStateException("Infrai rejected the request: " + envelope);
            }
            if (response.statusCode() == 429 && attempt < 4) {
                long delay = retryAfter(response, attempt);
                Thread.sleep(delay);
                attempt++;
                continue;
            }
            if (response.statusCode() >= 500) throw new IOException("Remote service response: " + response.statusCode());
            return envelope;
        }
    }

    private static long retryAfter(HttpResponse<String> response, int attempt) {
        return response.headers().firstValue("Retry-After").map(value -> {
            try { return Long.parseLong(value) * 1000L; } catch (NumberFormatException ignored) { return 250L << attempt; }
        }).orElse(250L << attempt);
    }

    private static String json(String value) {
        StringBuilder escaped = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '\\' -> escaped.append("\\\\");
                case '"' -> escaped.append("\\\"");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) escaped.append(String.format("\\u%04x", (int) character));
                    else escaped.append(character);
                }
            }
        }
        return escaped.toString();
    }
    private static String encodePath(String value) { return value.replace("/", "%2F"); }
}
