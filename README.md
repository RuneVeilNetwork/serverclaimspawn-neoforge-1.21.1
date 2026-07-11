# Safe Spawn (NeoForge 1.21.1)

Server-side NeoForge mod that blocks hostile mob spawning in claimed chunks — both **admin zones** and **player bases**.

Integrates with **Open Parties and Claims** and **FTB Teams / FTB Chunks**.

Players do **not** need this mod on their client.

## Two protection modes

| Mode | Config sections | What it protects |
|------|-----------------|------------------|
| **Server/admin zones** | `[ftb]`, `[opac]`, `[spawn]` | OPAC Server Claims, FTB server-team chunks |
| **Player bases** | `[playerClaims]` | OPAC player/party claims, FTB player/party team chunks |

- **Admin zones:** block spawns + optionally remove existing hostiles
- **Player bases:** block new spawns only; mob farms allowed via `allowedSpawnTypes` (default: `SPAWNER`)

## Requirements

- Minecraft **1.21.1**, NeoForge **21.1.234+**, Java **21**
- Optional at runtime: OPAC, FTB Teams, FTB Chunks

## Build

```powershell
.\gradlew.bat build
```

Output: `build/libs/safe-spawn-neoforge-1.21.1-1.2.2.jar`

## Config

**File:** `config/safespawn-server.toml` (generated on first run)

### Enable player base protection

```toml
[playerClaims]
enabled = true
blockNaturalHostileSpawn = true
blockSpawnerHostileSpawn = false
allowedSpawnTypes = ["SPAWNER"]
```

Set `[playerClaims] enabled = true` — this is **off by default**. Without it, only admin/server zones are protected.

`allowedSpawnTypes` lists `MobSpawnType` names always permitted in player bases (`SPAWNER`, `MOB_SUMMONED`, etc.).

See `ServerClaimSpawnConfig.java` for full inline documentation.

## License

MIT
