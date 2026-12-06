package example.game;

import java.util.List;

public final class GameTenantExample {
    public static void main(String[] args) throws Exception {
        TenantAccess access = new TenantAccess();
        String playerEmail = System.getenv("INFRAI_PLAYER_EMAIL");
        TenantAccess.Tenant tenant = new TenantAccess.Tenant("algebra-arcade", playerEmail,
                List.of(new TenantAccess.Asset("algebra-arcade", "lesson-skin-7")),
                List.of(new TenantAccess.LiveEvent("algebra-arcade", "lesson_live")),
                List.of(new TenantAccess.ModerationItem("algebra-arcade", "chat-42")));
        System.out.println(access.decide(tenant));

        String apiKey = System.getenv("INFRAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            System.out.println("Set INFRAI_API_KEY to run the Infrai account flow.");
            return;
        }
        if (playerEmail == null || playerEmail.isBlank()) throw new IllegalArgumentException("Set INFRAI_PLAYER_EMAIL to run the Infrai account flow.");
        InfraiAccountClient infrai = new InfraiAccountClient(apiKey);
        String created = infrai.createKey("algebra-arcade", "lesson-backend", "[\"account.keys.create\"]", "tenant-create-algebra-arcade");
        String createdId = extractId(created);
        System.out.println("Tenant key created; store the plaintext from this one-time response.");
        String user = null;
        String temporaryId = null;
        String rotatedId = null;
        try {
            user = infrai.createUser(tenant.playerEmail(), "course-password-from-secret-store", "Algebra Arcade Player", "user-create-algebra-arcade");
            System.out.println("Owned player account created with the same key and base URL: " + user.contains("\"ok\":true"));
            String temporary = infrai.createKey("algebra-arcade", "rotation-check", "[\"account.keys.create\"]", "temporary-key-algebra-arcade");
            temporaryId = extractId(temporary);
            String rotated = infrai.rotateKey(temporaryId, 1, "rotate-temporary-algebra-arcade");
            rotatedId = extractId(rotated);
            infrai.revokeKey(rotatedId);
            rotatedId = null;
            System.out.println("Temporary key rotated with one hour overlap and revoked: " + created.contains("\"ok\":true"));
        } finally {
            if (rotatedId != null) infrai.revokeKey(rotatedId);
            if (temporaryId != null) infrai.revokeKey(temporaryId);
            if (user != null) infrai.deleteUser(extractUserId(user));
            infrai.revokeKey(createdId);
        }
    }

    private static String extractId(String envelope) {
        int at = envelope.indexOf("\"id\":\"");
        if (at < 0) throw new IllegalStateException("The key response did not contain an id.");
        int start = at + 6;
        int end = envelope.indexOf('"', start);
        if (end < 0) throw new IllegalStateException("The key response did not contain a complete id.");
        return envelope.substring(start, end);
    }

    private static String extractUserId(String envelope) {
        int at = envelope.indexOf("\"user_id\":\"");
        if (at < 0) throw new IllegalStateException("The user response did not contain a user_id.");
        int start = at + 11;
        int end = envelope.indexOf('"', start);
        if (end < 0) throw new IllegalStateException("The user response did not contain a complete user_id.");
        return envelope.substring(start, end);
    }
}
