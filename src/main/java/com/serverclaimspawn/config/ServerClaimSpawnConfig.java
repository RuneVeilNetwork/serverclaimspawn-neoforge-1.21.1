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
                Server Claim Spawn Control
                ==========================
                This mod stops hostile mobs from spawning inside admin/server-protected areas.
                It works on the dedicated server only — players do NOT need this mod installed.

                A chunk is treated as a protected zone when ANY enabled check below matches:
                  1) Open Parties and Claims (OPAC) — chunk is a Server Claim, OR
                  2) FTB Chunks — chunk is claimed by your configured FTB server team.

                Changes take effect after a server restart.
                Config file: config/serverclaimspawn-server.toml
                """
        ).push("general");

        enabled = builder
                .comment(
                        """
                        Master on/off switch for the entire mod.
                        When false, hostile mobs spawn normally everywhere (all other settings are ignored).
                        When true, the mod checks spawn locations against OPAC and/or FTB rules below.
                        """
                )
                .define("enabled", true);

        builder.pop();

        builder.comment(
                """
                FTB Teams + FTB Chunks
                ======================
                Use this section when your server uses FTB Chunks for admin zones claimed under an FTB server team.

                Setup example:
                  /ftbteams server create server
                  Then claim chunks with FTB Chunks while that server team is active.
                """
        ).push("ftb");

        serverTeamName = builder
                .comment(
                        """
                        The name of the FTB server team whose claimed chunks should block hostile spawns.
                        Default: "server"

                        Matching is case-insensitive. The mod checks, in order:
                          - FTB short name (e.g. "server#1A2B3C4D")
                          - FTB display name (the human-readable team name)

                        This should match the team you created with /ftbteams server create <name>.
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
                Open Parties and Claims (OPAC)
                ================================
                Use this section when admins mark chunks as Server Claims in OPAC
                (requires xaero.pac_server_claims permission or OP status).
                """
        ).push("opac");

        enableOpacServerClaims = builder
                .comment(
                        """
                        When true, hostile spawn blocking applies to OPAC Server Claims
                        (admin/server-owned claims, not regular player or party claims).

                        When false, OPAC claims are ignored entirely (FTB checks may still apply).
                        Disable this if you only use FTB Chunks for admin zones and not OPAC Server Claims.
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
                Spawn rules
                ===========
                Controls hostile mob spawning and removal inside protected zones.
                New spawns can be blocked; existing hostiles can be removed on join and by periodic cleanup.
                """
        ).push("spawn");

        blockNaturalHostileSpawn = builder
                .comment(
                        """
                        When true (default), blocks normal world hostile spawning inside protected zones:
                          - Darkness / low-light spawns (zombies, skeletons, creepers, etc.)
                          - Patrols, raids reinforcement, structure spawns, chunk generation spawns

                        This is what most servers want for safe admin builds and spawn hubs.
                        Set false only if you still want natural mob spawning in protected areas.
                        """
                )
                .define("blockNaturalHostileSpawn", true);

        blockSpawnerHostileSpawn = builder
                .comment(
                        """
                        When true, also blocks hostile mobs spawned by vanilla mob spawners
                        inside protected zones.

                        Default false — spawner dungeons in admin areas will still work unless you enable this.
                        Does NOT affect spawn eggs or /summon commands.
                        """
                )
                .define("blockSpawnerHostileSpawn", false);

        removeExistingHostileMobs = builder
                .comment(
                        """
                        When true (default), removes hostile mobs that are already present in protected zones.
                        This includes mobs that walk in, are summoned, spawned from eggs, or were present before a claim.

                        Removal happens in two ways:
                          - Immediately when a hostile tries to enter the world in a protected chunk
                          - Periodically via cleanupIntervalSeconds (see below)

                        Set false to only block new natural/spawner spawns without removing existing mobs.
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
                Player claims
                =============
                Optional rules for player-owned claims (OPAC player/party claims and FTB player/party team chunks).
                Mob farms (spawner spawns) are allowed by default; natural world spawns can be blocked.

                Server/admin zones above still use the [spawn] section rules instead of these.
                """
        ).push("playerClaims");

        enablePlayerClaimSpawnBlocking = builder
                .comment(
                        """
                        Master switch for player claim spawn blocking.
                        When false, natural hostile spawns are allowed in player claims (server claim rules still apply in admin zones).
                        When true, the player claim spawn rules below are enforced.
                        """
                )
                .define("enabled", false);

        enableOpacPlayerClaims = builder
                .comment(
                        """
                        When true, OPAC player and party claims count as player-protected zones.
                        OPAC Server Claims are still handled separately by the [opac] and [spawn] sections.
                        """
                )
                .define("enableOpacPlayerClaims", true);

        enableFtbPlayerClaims = builder
                .comment(
                        """
                        When true, FTB Chunks claims owned by player/party teams count as player-protected zones.
                        Chunks owned by the configured FTB server team (serverTeamName) are excluded and use server rules instead.
                        """
                )
                .define("enableFtbPlayerClaims", true);

        blockNaturalHostileSpawnInPlayerClaims = builder
                .comment(
                        """
                        When true, blocks normal world hostile spawning inside player claims:
                          NATURAL, PATROL, REINFORCEMENT, STRUCTURE, JOCKEY, CHUNK_GENERATION, EVENT

                        Does not affect spawn types listed in allowedSpawnTypes below.
                        """
                )
                .define("blockNaturalHostileSpawn", true);

        blockSpawnerHostileSpawnInPlayerClaims = builder
                .comment(
                        """
                        When true, also blocks hostile mobs spawned by vanilla mob spawners inside player claims.
                        Default false so mob farms keep working unless you explicitly enable this.

                        SPAWNER is in allowedSpawnTypes by default, so spawner farms remain allowed even if this is true.
                        Remove SPAWNER from allowedSpawnTypes to enforce this flag.
                        """
                )
                .define("blockSpawnerHostileSpawn", false);

        allowedSpawnTypesInPlayerClaims = builder
                .comment(
                        """
                        Spawn types that are always allowed in player claims, regardless of the block flags above.
                        Uses MobSpawnType enum names (case-insensitive).

                        Default: ["SPAWNER"] — keeps mob farms working while blocking natural spawns.

                        Common values:
                          SPAWNER, MOB_SUMMONED, BREEDING, CONVERSION, TRIGGERED, DISPENSER, DEFAULT

                        Example: ["SPAWNER", "MOB_SUMMONED"] — allow spawner farms and /summon, block natural spawns.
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
                        When true, writes a log line to the server console/log every time a hostile spawn
                        is cancelled, including chunk position and dimension.

                        Useful for verifying the mod is working. Can be noisy on busy servers — leave false normally.
                        """
                )
                .define("logBlockedSpawns", false);

        builder.pop();
    }
}
