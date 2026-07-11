# Server Claim Spawn Control (NeoForge 1.21.1)

Server-side NeoForge mod that disables hostile mob spawning and removes existing hostiles in admin/server-protected areas.

Integrates with:

- **Open Parties and Claims** — OPAC Server Claims
- **FTB Teams** — server team named `server` (configurable)
- **FTB Chunks** — chunks claimed by that server team

Players do **not** need this mod on their client.

## Features

- Block natural (and optional spawner) hostile spawns in server/admin protected chunks
- Optionally block natural hostile spawns in **player claims** while allowing mob farms (configurable spawn-type allowlist)
- Remove hostiles on world join and via periodic cleanup sweep (server claims only)
- Configurable OPAC sub-config allowlist
- Soft dependencies — loads without OPAC/FTB (integrations disabled with a log warning)

## Requirements

- Minecraft **1.21.1**
- NeoForge **21.1.234+**
- Java **21**

Optional at runtime: Open Parties and Claims, FTB Teams, FTB Chunks

## Build

```powershell
.\gradlew.bat build
```

Output: `build/libs/serverclaimspawn-1.2.0.jar`

## Config

Generated at: `config/serverclaimspawn-server.toml` (server root, not inside the world folder)

See `ServerClaimSpawnConfig.java` for all options.

### Player claims (optional)

In `config/serverclaimspawn-server.toml`, section `[playerClaims]`:

```toml
[playerClaims]
enabled = true
blockNaturalHostileSpawn = true
blockSpawnerHostileSpawn = false
allowedSpawnTypes = ["SPAWNER"]
```

`allowedSpawnTypes` uses `MobSpawnType` names (`SPAWNER`, `MOB_SUMMONED`, etc.) for spawn reasons that stay allowed in player claims.

## License

MIT
