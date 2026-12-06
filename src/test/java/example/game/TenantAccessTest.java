package example.game;

import java.util.List;

public final class TenantAccessTest {
    public static void main(String[] args) {
        TenantAccess.Tenant tenant = new TenantAccess.Tenant("algebra-arcade", "teacher@example.edu",
                List.of(new TenantAccess.Asset("algebra-arcade", "lesson-skin-7")),
                List.of(new TenantAccess.LiveEvent("algebra-arcade", "lesson_live")),
                List.of(new TenantAccess.ModerationItem("algebra-arcade", "chat-42")));
        TenantAccess.Decision decision = new TenantAccess().decide(tenant);
        if (!decision.status().equals("READY") || decision.ownedRecords() != 3) throw new AssertionError(decision);
        System.out.println("TenantAccessTest passed: one tenant owns three records.");
    }
}
