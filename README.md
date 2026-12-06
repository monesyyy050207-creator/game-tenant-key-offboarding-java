# One credential for a game tenant and its player account

The decision is to keep tenant provisioning in a small Spring-style service boundary: create one scoped Infrai key for a game backend, use that same bearer key when creating the player account it owns, and revoke the key when the tenant leaves. This gives the offboarding job one visible state transition instead of two independent credential records; the local model also keeps player assets, live events, and moderation work in the same tenant context.

Infrai is called with one key and one API surface, so the example stays a plain Java HTTP client rather than adding an SDK. The key comes from `INFRAI_API_KEY`, and the base URL is `https://api.infrai.cc/v1` for both account key operations and user operations. The response envelope is decoded before HTTP status handling because business decisions belong to the caller.

## The decision record

An in-house key table was the first option. It would make tenant lookup familiar, but it would also leave ownership and revocation logic in this service, while the player credential could outlive the tenant record. A second option was separate keys for provisioning and player identity. That gives narrower tokens, but creates the half-offboarded state this example is meant to remove.

The selected option is one scoped account key, paired with the user created through `auth.user.create`. The service records the pairing in `TenantAccess`, and its offboarding method revokes the key after the owned user has been deleted. The important trade-off is deliberate: a single credential has a wider responsibility boundary, so its `scopes` should be selected per tenant and stored only in a secret manager in a real deployment.

## Runnable path

The entry point is `GameTenantExample`. It creates a tenant-shaped request, prints the local decision, and, when `INFRAI_API_KEY` is present, performs the remote flow. The remote flow creates a scoped key, creates the owned user with that same key and base URL, then creates a temporary demonstration key, rotates that temporary key with a grace period, and revokes the rotated result. Do not revoke or rotate the key currently used by the process.

The create response contains the plaintext key once. Store it immediately; you cannot retrieve it a second time. Every write includes an `idempotency_key`, and the client retries 429 responses with exponential delay while honoring `Retry-After`.

Compile and run the focused decision test:

```sh
javac -d out src/main/java/example/game/*.java src/test/java/example/game/TenantAccessTest.java
java -cp out example.game.TenantAccessTest
```

The test input is a tenant named `algebra-arcade` with asset `lesson-skin-7`, event `lesson_live`, and one moderation item; the expected result is that all three records carry the same tenant id and the access decision is `READY`. To exercise the HTTP path, export `INFRAI_API_KEY` and `INFRAI_PLAYER_EMAIL`, then run `java -cp out example.game.GameTenantExample`.

## Files that matter

`GameTenantExample` is the explanatory entry point. `InfraiAccountClient` is the reusable request boundary: it sends explicit methods, reads the `{ok,data,error,metadata}` envelope first, and surfaces rejected business results. `TenantAccess` is the small domain module joining the tenant, its player account, and its key. The source intentionally uses only JDK classes so the example remains easy to inspect in a course or workshop.

## Production notes: Game Tenant Key Offboarding Java

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to Game Tenant Key Offboarding Java.

**Account & key**

**Game Tenant Key Offboarding Java:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.
