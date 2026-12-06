package example.game;

import java.util.List;

public final class TenantAccess {
    public record Asset(String tenantId, String assetId) {}
    public record LiveEvent(String tenantId, String eventId) {}
    public record ModerationItem(String tenantId, String itemId) {}
    public record Tenant(String id, String playerEmail, List<Asset> assets, List<LiveEvent> events, List<ModerationItem> queue) {}
    public record Decision(String tenantId, String status, int ownedRecords) {}

    public Decision decide(Tenant tenant) {
        boolean consistent = tenant.assets().stream().allMatch(a -> a.tenantId().equals(tenant.id()))
                && tenant.events().stream().allMatch(e -> e.tenantId().equals(tenant.id()))
                && tenant.queue().stream().allMatch(q -> q.tenantId().equals(tenant.id()));
        return new Decision(tenant.id(), consistent ? "READY" : "REVIEW", tenant.assets().size() + tenant.events().size() + tenant.queue().size());
    }
}
