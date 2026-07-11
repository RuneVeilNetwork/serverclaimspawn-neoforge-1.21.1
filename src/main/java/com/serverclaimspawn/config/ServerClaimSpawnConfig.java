package com.serverclaimspawn.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public class ServerClaimSpawnConfig {
    public static final ModConfigSpec SPEC;
    public static final ServerClaimSpawnConfig INSTANCE;

    public final ModConfigSpec.BooleanValue enabled;
    public final ModConfigSpec.ConfigValue<String> serverTeamName;
    public final ModConfigSpec.BooleanValue requireServerTeamType;
    public final ModConfigSpec.BooleanValue enableOpacServerClaims;
    public final ModConfigSpec.BooleanValue enableFtbChunksClaims;
    public final ModConfigSpec.ConfigValue<List<? extends String>> opacSubConfigAllowlist;
    public final ModConfigSpec.BooleanValue blockNaturalHostileSpawn;
    public final ModConfigSpec.BooleanValue blockSpawnerHostileSpawn;
    public final ModConfigSpec.BooleanValue removeExistingHostileMobs;
    public final ModConfigSpec.IntValue cleanupIntervalSeconds;
    public final ModConfigSpec.BooleanValue logBlockedSpawns;

    public final ModConfigSpec.BooleanValue enablePlayerClaimSpawnBlocking;
    public final ModConfigSpec.BooleanValue enableOpacPlayerClaims;
    public final ModConfigSpec.BooleanValue enableFtbPlayerClaims;
    public final ModConfigSpec.BooleanValue blockNaturalHostileSpawnInPlayerClaims;
    public final ModConfigSpec.BooleanValue blockSpawnerHostileSpawnInPlayerClaims;
    public final ModConfigSpec.ConfigValue<List<? extends String>> allowedSpawnTypesInPlayerClaims;

    static {
        var pair = new ModConfigSpec.Builder().configure(ServerClaimSpawnConfig::new);
        SPEC = pair.getRight();
        INSTANCE = pair.getLeft();
    }

    private ServerClaimSpawnConfig(ModConfigSpec.Builder builder) {
        builder.comment(
                """
                Safe Spawn
                ==========
                Server-side mod — players do NOT need this on their client.
                Config file: config/safespawn-server.toml

                This mod blocks hostile mob spawning in claimed chunks. It supports TWO separate modes:

                ┌─────────────────────────────────────────────────────────────────────────────┐
                │ A) SERVER / ADMIN ZONES  —  sections [ftb], [opac], [spawn]                 │
                │    Protects admin areas: OPAC Server Claims and FTB server-team chunks.     │
                │    Can block natural + spawner spawns and REMOVE existing hostile mobs.     │
                └─────────────────────────────────────────────────────────────────────────────┘

                ┌─────────────────────────────────────────────────────────────────────────────┐
                │ B) PLAYER BASE ZONES  —  section [playerClaims]                             │
                │    Protects regular player-owned claims (OPAC player/party + FTB player      │
                │    teams). Blocks NEW hostile spawns only — does NOT remove existing mobs.  │
                │                                                                               │
                │    • Set [playerClaims] enabled = true to turn this on.                       │
                │    • Natural darkness spawns are blocked by default in player bases.          │
                │    • Mob farms are allowed via allowedSpawnTypes (default includes SPAWNER).  │
                │    • Add or remove MobSpawnType names in allowedSpawnTypes to fine-tune       │
                │      which spawn reasons stay permitted (e.g. MOB_SUMMONED for /summon).      │
                └─────────────────────────────────────────────────────────────────────────────┘

                If a chunk matches BOTH a server zone and a player zone, server zone rules apply.
                Changes take effect after a server restart.
                """
        ).push("general");

        enabled = builder
                .comment(
                        """
                        Master on/off switch for the entire mod.
                        When false, all hostile mobs spawn normally everywhere.
                        When true, both server/admin zones and (optionally) player claim zones are checked.
                        """
                )
                .define("enabled", true);

        builder.pop();

        builder.comment(
                """
                FTB Teams + FTB Chunks  (server/admin zones only)
                ===================================================
                Matches chunks claimed by your admin FTB server team (NOT regular player teams).
                Player team chunks are handled separately in [playerClaims] below.

                Setup: /ftbteams server create server  →  claim chunks with FTB Chunks as that team.
                """
        ).push("ftb");

        serverTeamName = builder
                .comment(
                        """
                        Admin FTB server team whose claimed chunks use [spawn] rules below.
                        Does NOT affect regular player/party FTB teams — see [playerClaims].
                        """
                )
                .define("serverTeamName", "server");

        requireServerTeamType = builder
                .comment(
                        """
                        When true (recommended), only FTB *server teams* can match serverTeamName.
                        Player teams and party teams are ignored, even if they happen to be named "server".

                        When false, any FTB team (player, party, or server) with a matching name qualifies.
                        Leave true unless you have a specific reason to match non-server teams.
                        """
                )
                .define("requireServerTeamType", true);

        enableFtbChunksClaims = builder
                .comment(
                        """
                        When true, hostile spawn blocking applies to chunks claimed in FTB Chunks
                        by the FTB team matched by serverTeamName above.

                        When false, FTB Chunks claims are ignored entirely (OPAC checks may still apply).
                        Disable this if you only use OPAC Server Claims and not FTB Chunks for admin zones.
                        """
                )
                .define("enableFtbChunksClaims", true);

        builder.pop();

        builder.comment(
                """
                Open Parties and Claims (OPAC)  (server/admin zones only)
                =========================================================
                Matches OPAC Server Claims (admin-owned). Regular player/party OPAC claims are
                handled separately in [playerClaims] below.
                """
        ).push("opac");

        enableOpacServerClaims = builder
                .comment(
                        """
                        When true, OPAC Server Claims (admin) use [spawn] rules below.
                        Regular player and party OPAC claims are NOT affected unless [playerClaims] is enabled.
                        """
                )
                .define("enableOpacServerClaims", true);

        opacSubConfigAllowlist = builder
                .comment(
                        """
                        Optional filter for which OPAC Server Claim *sub-configs* are protected.
                        Sub-configs let you assign different protection profiles to different server claim areas in OPAC.

                        - Leave empty [] to protect ALL OPAC Server Claims regardless of sub-config.
                        - Or list specific sub-config IDs, e.g. ["safezone", "spawn"]

                        Only chunks claimed with a listed sub-config will block hostile spawns.
                        Chunks using other sub-configs (or the default "main" config) will NOT be protected
                        when this list is non-empty.

                        Example: ["no_mobs"] — only server claims using the "no_mobs" OPAC sub-config are affected.
                        """
                )
                .defineList("opacSubConfigAllowlist", List.of(), obj -> obj instanceof String);

        builder.pop();

        builder.comment(
                """
                Spawn rules — server/admin zones only
                =====================================
                Applies to OPAC Server Claims and FTB server-team chunks (sections [ftb] and [opac]).
                Does NOT apply to regular player bases — player base rules are in [playerClaims].

                These settings can block new spawns AND remove existing hostile mobs in admin zones.
                """
        ).push("spawn");

        blockNaturalHostileSpawn = builder
                .comment(
                        """
                        Blocks natural world hostile spawns in SERVER/ADMIN zones only:
                          NATURAL, PATROL, REINFORCEMENT, STRUCTURE, JOCKEY, CHUNK_GENERATION, EVENT
                        (darkness spawns, patrols, raid reinforcements, etc.)
                        """
                )
                .define("blockNaturalHostileSpawn", true);

        blockSpawnerHostileSpawn = builder
                .comment(
                        """
                        When true, also blocks spawner-based hostile spawns in SERVER/ADMIN zones.
                        Default false. Does not affect spawn eggs or /summon.
                        """
                )
                .define("blockSpawnerHostileSpawn", false);

        removeExistingHostileMobs = builder
                .comment(
                        """
                        Removes existing hostile mobs in SERVER/ADMIN zones (walk-ins, summons, etc.).
                        Does NOT remove mobs in player bases — only blocks new spawns there.
                        """
                )
                .define("removeExistingHostileMobs", true);

        cleanupIntervalSeconds = builder
                .comment(
                        """
                        How often (in seconds) the server sweeps loaded hostile mobs and removes any in protected zones.
                        Default: 5 seconds. Set to 0 to disable periodic sweeps (join-time removal still applies).

                        Lower values react faster but use slightly more CPU on busy servers.
                        """
                )
                .defineInRange("cleanupIntervalSeconds", 5, 0, 600);

        builder.pop();

        builder.comment(
                """
                Player base zones — hostile spawn blocking for regular players
                ==============================================================
                When enabled, blocks NEW hostile mob spawns inside player-owned claims:
                  • OPAC player claims and party claims
                  • FTB Chunks claims owned by player/party teams (not the admin server team)

                This lets server owners keep player bases mob-free while still allowing mob farms.
                Existing hostile mobs already in a player base are NOT removed — only new spawns blocked.

                Quick start:
                  enabled = true
                  blockNaturalHostileSpawn = true
                  allowedSpawnTypes = ["SPAWNER"]    ← mob farms keep working

                Spawn reason filter:
                  allowedSpawnTypes lists MobSpawnType names that are ALWAYS permitted in player claims,
                  even when blockNaturalHostileSpawn or blockSpawnerHostileSpawn would block them.
                  Remove "SPAWNER" from the list to block mob farms too.
                  Add "MOB_SUMMONED" to allow /summon inside player claims.
                """
        ).push("playerClaims");

        enablePlayerClaimSpawnBlocking = builder
                .comment(
                        """
                        REQUIRED to protect player bases. When false, player claims allow all hostile spawns.
                        When true, hostile spawn blocking runs in player-owned claims using the settings below.
                        Server/admin zones always use [spawn] regardless of this setting.
                        """
                )
                .define("enabled", false);

        enableOpacPlayerClaims = builder
                .comment(
                        """
                        Include OPAC player and party claims as player base zones.
                        """
                )
                .define("enableOpacPlayerClaims", true);

        enableFtbPlayerClaims = builder
                .comment(
                        """
                        Include FTB Chunks claims owned by player/party teams as player base zones.
                        Chunks owned by the admin server team (serverTeamName) use [spawn] rules instead.
                        """
                )
                .define("enableFtbPlayerClaims", true);

        blockNaturalHostileSpawnInPlayerClaims = builder
                .comment(
                        """
                        Block natural world hostile spawns in PLAYER bases (darkness, patrols, raids, etc.).
                        Spawn types listed in allowedSpawnTypes below are still permitted.
                        """
                )
                .define("blockNaturalHostileSpawn", true);

        blockSpawnerHostileSpawnInPlayerClaims = builder
                .comment(
                        """
                        Block spawner-based hostile spawns in PLAYER bases.
                        Default false — mob farms allowed. SPAWNER is in allowedSpawnTypes by default,
                        so spawner farms stay allowed even if this is true unless you remove SPAWNER from the list.
                        """
                )
                .define("blockSpawnerHostileSpawn", false);

        allowedSpawnTypesInPlayerClaims = builder
                .comment(
                        """
                        Spawn reasons ALWAYS allowed in player bases (MobSpawnType enum names, case-insensitive).
                        These override blockNaturalHostileSpawn and blockSpawnerHostileSpawn.

                        Default ["SPAWNER"] — mob farms work, natural spawns blocked.

                        All MobSpawnType values:
                          NATURAL, CHUNK_GENERATION, SPAWNER, STRUCTURE, BREEDING, MOB_SUMMONED,
                          JOCKEY, EVENT, CONVERSION, REINFORCEMENT, TRIGGERED, PATROL, DEFAULT, DISPENSER

                        Examples:
                          ["SPAWNER"]                          — mob farms only
                          ["SPAWNER", "MOB_SUMMONED"]          — farms + /summon allowed
                          []                                   — strict: only block flags apply, no exceptions
                        """
                )
                .defineList("allowedSpawnTypes", List.of("SPAWNER"), obj -> obj instanceof String);

        builder.pop();

        builder.comment(
                """
                Debug
                =====
                """
        ).push("debug");

        logBlockedSpawns = builder
                .comment(
                        """
                        Log each blocked hostile spawn to the server console, including zone type
                        ("server claim" or "player claim"), position, dimension, and spawn reason.
                        """
                )
                .define("logBlockedSpawns", false);

        builder.pop();
    }
}
