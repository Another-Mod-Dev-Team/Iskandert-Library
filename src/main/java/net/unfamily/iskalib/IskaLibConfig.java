package net.unfamily.iskalib;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class IskaLibConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger(IskaLibConfig.class);

    private IskaLibConfig() {}

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue FTB_TEAMS_SYNC_ENABLED = BUILDER
            .comment("When true and FTB Teams is loaded, shop teams can sync with FTB team membership.")
            .define("ftbTeamsSyncEnabled", true);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> TEAM_PROVIDER_PRIORITY = BUILDER
            .comment(
                    "Ordered team-provider ids. Sync walks this list and uses only the first loaded provider",
                    "that has a team to synchronize. If that provider has no team for the player, the next",
                    "entry is tried. Never syncs two external providers at once. Internal shop teams stay",
                    "subordinate to the chosen provider. Known ids: ftbteams, openpartiesandclaims,",
                    "embersteamsandclaims. Unknown ids are ignored.")
            .defineList(
                    "teamProviderPriority",
                    List.of("ftbteams", "openpartiesandclaims", "embersteamsandclaims"),
                    obj -> obj instanceof String s && !s.isBlank());

    public static final ModConfigSpec.BooleanValue EXPLOSION_GRIEF_EXTERNAL_CLAIMS = BUILDER
            .comment(
                    "When false (default), Library progressive explosions do not break blocks or damage entities",
                    "inside external claims (FTB Chunks, OPAC, Ember's Teams and Claims, YAWP local regions).",
                    "When true, those explosions may grief external claims. Admin claims still use their own flags.",
                    "Per-explosion bypass is available on /iska_lib_explosion and createExplosion(..., bypassClaims).")
            .define("explosionGriefExternalClaims", false);

    public static final ModConfigSpec.BooleanValue EXPLOSION_GRIEF_FTB_CLAIMS = BUILDER
            .comment(
                    "Legacy alias of explosionGriefExternalClaims. When true, Library explosions may grief external claims.",
                    "Kept so existing configs do not break. Prefer explosionGriefExternalClaims.")
            .define("explosionGriefFtbClaims", false);

    static {
        BUILDER.comment(
                        "Admin-only internal claims. Player claims do not exist.",
                        "Disabled by default. Used by Library explosions, admin chunkload, and map overlays.")
                .push("claims");
    }

    public static final ModConfigSpec.BooleanValue INTERNAL_CLAIMS_ENABLED = BUILDER
            .comment("When false (default), admin internal claims are stored but not enforced.")
            .define("internalClaimsEnabled", false);

    public static final ModConfigSpec.BooleanValue ADMIN_CHUNKLOAD_ENABLED = BUILDER
            .comment("When false (default), admin claims never force-load chunks.")
            .define("adminChunkloadEnabled", false);

    public static final ModConfigSpec.IntValue MAX_ADMIN_CHUNKLOADS = BUILDER
            .comment("Maximum force-loaded chunks across all admin claims when adminChunkloadEnabled is true.")
            .defineInRange("maxAdminChunkloads", 0, 0, 4096);

    public static final ModConfigSpec.BooleanValue MAP_OVERLAYS_ENABLED = BUILDER
            .comment(
                    "When true (default), clients draw Library admin claims on JourneyMap, Xaero, FTB Chunks, and Ember's Atlas maps.",
                    "External claim mods are never redrawn on other maps. Xaero and Atlas mixins honour this flag.")
            .define("mapOverlaysEnabled", true);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Stage-related gates used by Library integrations").push("stages");
        BUILDER.comment("Ultimine stage gate (consumed by Ultimine integration)").push("ultimine");
    }

    public static final ModConfigSpec.BooleanValue ENABLE_ULTIMINE_STAGE_GATE = BUILDER
            .comment("When true, Ultimine requires the configured stage before use")
            .define("enable_ultimine_stage_gate", false);

    public static final ModConfigSpec.ConfigValue<String> ULTIMINE_REQUIRED_STAGE = BUILDER
            .comment("Stage id required for Ultimine when the gate is enabled (empty = none)")
            .define("ultimine_required_stage", "");

    public static final ModConfigSpec.ConfigValue<String> ULTIMINE_STAGE_SCOPE = BUILDER
            .comment("Scope for the Ultimine stage check: player, world, or team")
            .define(
                    "ultimine_stage_scope",
                    "player",
                    value -> value instanceof String scope
                            && (scope.equalsIgnoreCase("player")
                            || scope.equalsIgnoreCase("world")
                            || scope.equalsIgnoreCase("team")));

    static {
        BUILDER.pop(2);
        BUILDER.comment(
                        "Filesystem bootstrap for JSON fluids/tools/gases before a ResourceManager exists.",
                        "Paths are relative to the game directory. Folders and .zip/.jar packs are read in-place (not extracted).",
                        "Order = merge priority (later entries override earlier).")
                .push("bootstrap");
    }

    public static final ModConfigSpec.ConfigValue<List<? extends String>> BOOTSTRAP_DATAPACK_PATHS = BUILDER
            .comment(
                    "Data/pack roots to scan at mod init (KubeJS data root, Open Loader, Global Packs, instance datapacks).",
                    "A path is a pack root if it contains .zip/.jar children or folders with pack.mcmeta; otherwise a data root.")
            .defineList(
                    "datapack_paths",
                    List.of(
                            "kubejs/data",
                            "datapacks",
                            "config/openloader/data",
                            "global_packs/required_data",
                            "global_packs/optional_data"),
                    obj -> obj instanceof String s && !s.isBlank());

    static {
        BUILDER.pop();
        BUILDER.comment(
                        "Sticky / crude fluid movement effects.",
                        "Entries are fluid ids (namespace:path) or tags (#namespace:path).",
                        "Sticky fluids slow entities; crude oils fire Library events (mods may award advancements).")
                .push("sticky_fluids");
    }

    public static final ModConfigSpec.ConfigValue<List<? extends String>> STICKY_FLUIDS = BUILDER
            .comment("Fluids that apply sticky slowdown while an entity stands in them.")
            .defineList(
                    "sticky_fluids",
                    List.of("#c:oil", "#c:crude_oil", "#c:honey"),
                    obj -> obj instanceof String s && !s.isBlank());

    public static final ModConfigSpec.ConfigValue<List<? extends String>> CRUDE_OILS = BUILDER
            .comment("Fluids treated as crude oil (fires StickyFluidEvents.InCrudeOil for integrations).")
            .defineList(
                    "crude_oils",
                    List.of("#c:oil", "#c:crude_oil"),
                    obj -> obj instanceof String s && !s.isBlank());

    static {
        BUILDER.pop();
        BUILDER.comment("Unknown Flux API usage flags.")
                .push("flux");
    }

    public static final ModConfigSpec.BooleanValue UNKNOWN_FLUX_ACTIVELY_USED = BUILDER
            .comment(
                    "Bypass: treat the Unknown Flux API as actively used even when no consumer mod",
                    "claims it via UnknownFlux.markActivelyUsed(). Enables UF-dependent content",
                    "(e.g. Another Dynamics unknown flux duct) without a claiming mod.")
            .define("unknownFluxActivelyUsed", false);

    static {
        BUILDER.pop();
        BUILDER.comment(
                        "Machine engine debug logging.",
                        "Log messages are prefixed with the owning consumer mod id (BE type namespace),",
                        "e.g. [another_industrialization] ActiveTransfer pull ...")
                .push("logging");
    }

    public static final ModConfigSpec.BooleanValue TRANSFER_DEBUG_LOGGING = BUILDER
            .comment("Enable extra ActiveTransfer (push/pull) debug logging (dev).")
            .define("enableTransferDebug", false);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    /** Sticky fluid list safe before COMMON config is loaded. */
    public static List<? extends String> resolveStickyFluids() {
        return SPEC.isLoaded() ? STICKY_FLUIDS.get() : STICKY_FLUIDS.getDefault();
    }

    /** Unknown Flux bypass flag safe before COMMON config is loaded. */
    public static boolean resolveUnknownFluxActivelyUsed() {
        return SPEC.isLoaded() ? UNKNOWN_FLUX_ACTIVELY_USED.get() : UNKNOWN_FLUX_ACTIVELY_USED.getDefault();
    }

    /** Crude oil list safe before COMMON config is loaded. */
    public static List<? extends String> resolveCrudeOils() {
        return SPEC.isLoaded() ? CRUDE_OILS.get() : CRUDE_OILS.getDefault();
    }

    /**
     * Safe for mod-construction bootstrap: NeoForge has not loaded COMMON config yet, so {@link
     * ModConfigSpec.ConfigValue#get()} would throw. Prefer loaded values, else peek on-disk toml, else defaults.
     */
    public static List<? extends String> resolveBootstrapDatapackPaths() {
        if (SPEC.isLoaded()) {
            return BOOTSTRAP_DATAPACK_PATHS.get();
        }
        List<? extends String> peeked = peekBootstrapDatapackPathsFromDisk();
        if (peeked != null && !peeked.isEmpty()) {
            return peeked;
        }
        return BOOTSTRAP_DATAPACK_PATHS.getDefault();
    }

    private static List<? extends String> peekBootstrapDatapackPathsFromDisk() {
        Path path = FMLPaths.CONFIGDIR.get().resolve("iska_lib-common.toml");
        if (!Files.isRegularFile(path)) {
            return null;
        }
        try (CommentedFileConfig file = CommentedFileConfig.builder(path).sync().build()) {
            file.load();
            Object raw = file.get("bootstrap.datapack_paths");
            if (!(raw instanceof List<?> list) || list.isEmpty()) {
                return null;
            }
            List<String> out = new ArrayList<>();
            for (Object entry : list) {
                if (entry instanceof String s && !s.isBlank()) {
                    out.add(s);
                }
            }
            return out.isEmpty() ? null : out;
        } catch (Exception ex) {
            LOGGER.debug("Could not peek bootstrap.datapack_paths from {}: {}", path, ex.getMessage());
            return null;
        }
    }
}
