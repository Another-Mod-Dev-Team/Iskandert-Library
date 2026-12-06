package net.unfamily.iskalib.liquid;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.fml.ModList;
import net.unfamily.iskalib.IskaLib;
import net.unfamily.iskalib.load.LoadFilesystemBootstrap;
import net.unfamily.iskalib.load.LoadJson;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Loads liquid definitions from {@code data/<namespace>/iska_lib/liquids/<id>.json}.
 * Root {@code type} must be {@link #TYPE_LIQUID}; fluid path id from {@code id} (default: file name).
 * <p>
 * JSON cannot supply a custom {@link LiquidBlockFactory}. At Library init, jar resources under
 * {@code iska_lib} are scanned and registered via {@link IskaLibLiquids#registerLibraryLiquid}
 * (fluid + block + bucket). Datapack reload updates {@link LiquidBehaviorRegistry} overlays
 * (infinity / loggable / dimension ticks) for matching fluid ids; new fluid ids still require a restart.
 */
public final class LiquidJsonLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger(LiquidJsonLoader.class);
    private static final Gson GSON = new Gson();
    public static final String TYPE_LIQUID = "iska_lib:liquid";
    /** Relative to {@code data/<namespace>/}. */
    public static final String LIQUIDS_SUBDIR = "iska_lib/liquids";
    private static final String JAR_DIR = "data/" + IskaLib.MOD_ID + "/" + LIQUIDS_SUBDIR;

    private LiquidJsonLoader() {}

    public static void bootstrapFromJar() {
        bootstrapAndRegister(false);
    }

    /**
     * Scans Library jar liquids JSON, applies overlays, and registers brand-new {@code iska_lib} fluids.
     *
     * @param registerFluids when true, calls {@link IskaLibLiquids#registerLibraryLiquid} for each
     *                       parsed {@code iska_lib} spec not already registered (mod-init only)
     */
    public static void bootstrapAndRegister(boolean registerFluids) {
        Map<ResourceLocation, JsonObject> parsed = scanJarLiquids();
        int external = mergeExternalLiquids(parsed);
        if (external > 0) {
            LOGGER.info("Liquid JSON bootstrap: merged {} file(s) from kubejs/datapacks on disk", external);
        }
        if (registerFluids) {
            registerParsedLibraryFluids(parsed);
        }
        applyParsed(parsed, true);
    }

    private static int mergeExternalLiquids(Map<ResourceLocation, JsonObject> parsed) {
        Map<ResourceLocation, JsonElement> external = new LinkedHashMap<>();
        int count = LoadFilesystemBootstrap.mergeIntoDataDir(external, LIQUIDS_SUBDIR);
        count += LoadFilesystemBootstrap.mergeIntoForType(external, TYPE_LIQUID);
        int objects = 0;
        for (Map.Entry<ResourceLocation, JsonElement> entry : external.entrySet()) {
            if (entry.getValue() != null && entry.getValue().isJsonObject()) {
                parsed.put(entry.getKey(), entry.getValue().getAsJsonObject());
                objects++;
            }
        }
        return objects > 0 ? count : 0;
    }

    private static Map<ResourceLocation, JsonObject> scanJarLiquids() {
        Map<ResourceLocation, JsonObject> parsed = new LinkedHashMap<>();
        ModList.get().getModContainerById(IskaLib.MOD_ID).ifPresent(container -> {
            var owning = container.getModInfo().getOwningFile();
            if (owning == null) {
                return;
            }
            Path root = owning.getFile().getFilePath();
            try {
                if (Files.isDirectory(root)) {
                    Path buildDir = root.getParent() != null && root.getParent().getParent() != null
                            ? root.getParent().getParent().getParent()
                            : null;
                    Path resources = buildDir != null ? buildDir.resolve("resources").resolve("main") : null;
                    Path base = resources != null && Files.exists(resources.resolve(JAR_DIR))
                            ? resources.resolve(JAR_DIR)
                            : root.resolve(JAR_DIR);
                    if (Files.exists(base)) {
                        try (Stream<Path> walk = Files.walk(base)) {
                            walk.filter(Files::isRegularFile)
                                    .filter(p -> p.toString().endsWith(".json"))
                                    .sorted()
                                    .forEach(file -> readPathJson(parsed, base, file, IskaLib.MOD_ID));
                        }
                    }
                } else {
                    try (var fs = FileSystems.newFileSystem(root)) {
                        Path base = fs.getPath(JAR_DIR);
                        if (Files.exists(base)) {
                            try (Stream<Path> walk = Files.walk(base)) {
                                walk.filter(Files::isRegularFile)
                                        .filter(p -> p.toString().endsWith(".json"))
                                        .sorted()
                                        .forEach(file -> readPathJson(parsed, base, file, IskaLib.MOD_ID));
                            }
                        }
                    }
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to bootstrap liquid JSON from jar: {}", e.getMessage());
            }
        });
        return parsed;
    }

    private static void registerParsedLibraryFluids(Map<ResourceLocation, JsonObject> parsed) {
        int registered = 0;
        for (Map.Entry<ResourceLocation, JsonObject> entry : parsed.entrySet()) {
            try {
                ParsedLiquid parsedLiquid = parse(entry.getKey(), entry.getValue());
                LiquidSpec spec = asLibraryOwned(parsedLiquid.spec());
                ResourceLocation fluidId = ResourceLocation.fromNamespaceAndPath(IskaLib.MOD_ID, spec.name());
                if (IskaLibLiquids.isRegistered(fluidId)) {
                    continue;
                }
                IskaLibLiquids.registerLibraryLiquid(spec);
                registered++;
                LOGGER.info("Registered library liquid from JSON: {} (source {})", fluidId, entry.getKey());
            } catch (RuntimeException error) {
                LOGGER.warn("Skipping library liquid registration for {}: {}", entry.getKey(), error.getMessage());
            }
        }
        if (registered > 0) {
            LOGGER.info("Library JSON liquids registered at bootstrap: {}", registered);
        }
    }

    private static LiquidSpec asLibraryOwned(LiquidSpec spec) {
        return IskaLib.MOD_ID.equals(spec.modId()) ? spec : spec.withModId(IskaLib.MOD_ID);
    }

    public static void reload(ResourceManager resourceManager) {
        if (resourceManager == null) {
            bootstrapFromJar();
            return;
        }
        Map<ResourceLocation, JsonObject> parsed = new LinkedHashMap<>();
        Map<ResourceLocation, List<Resource>> stacks = resourceManager.listResourceStacks(
                LIQUIDS_SUBDIR,
                id -> id.getPath().endsWith(".json"));
        for (Map.Entry<ResourceLocation, List<Resource>> entry : stacks.entrySet()) {
            List<Resource> stack = entry.getValue();
            if (stack.isEmpty()) {
                continue;
            }
            Resource top = stack.get(stack.size() - 1);
            try (var reader = new BufferedReader(new InputStreamReader(top.open(), StandardCharsets.UTF_8))) {
                JsonElement element = GSON.fromJson(reader, JsonElement.class);
                if (element != null && element.isJsonObject()) {
                    parsed.put(entry.getKey(), element.getAsJsonObject());
                }
            } catch (IOException | JsonParseException ex) {
                LOGGER.warn("Failed to read liquid JSON {}: {}", entry.getKey(), ex.getMessage());
            }
        }
        for (Map.Entry<ResourceLocation, JsonElement> entry :
                LoadJson.collectMergedJsonForTypes(resourceManager, Set.of(TYPE_LIQUID)).entrySet()) {
            if (entry.getValue() != null && entry.getValue().isJsonObject()) {
                parsed.put(entry.getKey(), entry.getValue().getAsJsonObject());
            }
        }
        applyParsed(parsed, false);
    }

    private static void applyParsed(Map<ResourceLocation, JsonObject> parsed, boolean fromJar) {
        Map<ResourceLocation, LiquidBehaviorRegistry.Overlay> overlays = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonObject> entry : parsed.entrySet()) {
            ResourceLocation resourceId = entry.getKey();
            try {
                ParsedLiquid parsedLiquid = parse(resourceId, entry.getValue());
                LiquidSpec librarySpec = asLibraryOwned(parsedLiquid.spec());
                ResourceLocation fluidId = ResourceLocation.fromNamespaceAndPath(IskaLib.MOD_ID, librarySpec.name());
                overlays.put(fluidId, parsedLiquid.overlay());
                if (fromJar) {
                    LOGGER.debug("Loaded liquid JSON {} -> {}", resourceId, fluidId);
                }
            } catch (RuntimeException error) {
                LOGGER.warn("Invalid liquid JSON {}: {}", resourceId, error.getMessage());
            }
        }
        // Preserve Java-registered overlays that datapacks did not redefine.
        Map<ResourceLocation, LiquidBehaviorRegistry.Overlay> merged = new LinkedHashMap<>(LiquidBehaviorRegistry.all());
        merged.putAll(overlays);
        LiquidBehaviorRegistry.putAll(merged);
        LOGGER.info("Liquid JSON overlays loaded: {} (source={})", overlays.size(), fromJar ? "jar" : "datapack");
    }

    public static Optional<LiquidSpec> parseSpec(ResourceLocation resourceId, JsonObject json) {
        try {
            return Optional.of(parse(resourceId, json).spec());
        } catch (RuntimeException error) {
            LOGGER.warn("Failed to parse LiquidSpec from {}: {}", resourceId, error.getMessage());
            return Optional.empty();
        }
    }

    private static ParsedLiquid parse(ResourceLocation resourceId, JsonObject json) {
        assertLiquidType(resourceId, json);
        String namespace = resourceId.getNamespace();
        String fileName = fileNameWithoutExtension(resourceId);
        String id = resolveId(json, fileName);
        int tint = parseTint(json.get("tint"));
        String descriptionId = stringOr(json, "description_id", LiquidSpec.defaultDescriptionId(namespace, id));
        int light = json.has("light") ? json.get("light").getAsInt() : 0;
        boolean bucket = !json.has("bucket") || json.get("bucket").getAsBoolean();
        Boolean infinityOverride = optionalBool(json, "infinity");
        Boolean loggableOverride = optionalBool(json, "loggable");
        boolean infinity = infinityOverride != null && infinityOverride;
        boolean loggable = loggableOverride != null && loggableOverride;

        ResourceLocation still = parseTexture(json, "still", LiquidSpec.VANILLA_THIN_STILL);
        ResourceLocation flowing = parseTexture(json, "flow", LiquidSpec.VANILLA_THIN_FLOW);
        ResourceLocation overlay = parseOptionalTexture(json, "overlay");

        LiquidTypeProperties type = LiquidTypeProperties.DEFAULT.withCanConvertToSource(infinity);
        JsonObject typeProps = typePropertiesObject(json);
        if (typeProps != null) {
            type = applyTypeSubset(type, typeProps);
        }
        if (loggable) {
            type = type.withLoggableDefaults().withCanConvertToSource(infinity || type.canConvertToSource());
        }

        FlowingFluidProperties flow = FlowingFluidProperties.DEFAULT;
        if (json.has("flow_properties") && json.get("flow_properties").isJsonObject()) {
            flow = applyFlowSubset(flow, json.getAsJsonObject("flow_properties"));
        }

        List<DimensionTickTransform> ticks = parseDimensionTicks(json.get("dimension_ticks"));

        LiquidSpec spec = new LiquidSpec(
                namespace, id, tint, descriptionId, light, still, flowing, bucket,
                type, flow, LiquidBlockProperties.STANDARD.withLoggable(loggable),
                overlay == null ? LiquidClientProperties.NONE : LiquidClientProperties.withOverlay(overlay),
                LiquidSoundSet.DEFAULT,
                ticks);

        ResourceLocation fluidId = ResourceLocation.fromNamespaceAndPath(namespace, id);
        LiquidBehaviorRegistry.Overlay overlayBehavior =
                new LiquidBehaviorRegistry.Overlay(infinityOverride, loggableOverride, ticks);
        return new ParsedLiquid(fluidId, spec, overlayBehavior);
    }

    private static void assertLiquidType(ResourceLocation resourceId, JsonObject json) {
        if (!json.has("type") || !json.get("type").isJsonPrimitive()) {
            throw new IllegalArgumentException("missing type " + TYPE_LIQUID + " in " + resourceId);
        }
        String type = json.get("type").getAsString();
        if (!TYPE_LIQUID.equals(type)) {
            throw new IllegalArgumentException("expected type " + TYPE_LIQUID + ", got " + type);
        }
    }

    private static String resolveId(JsonObject json, String fileName) {
        if (json.has("id") && json.get("id").isJsonPrimitive()) {
            String id = json.get("id").getAsString().trim();
            if (!id.isEmpty()) {
                return id;
            }
        }
        return fileName;
    }

    @Nullable
    private static JsonObject typePropertiesObject(JsonObject json) {
        if (json.has("type_properties") && json.get("type_properties").isJsonObject()) {
            return json.getAsJsonObject("type_properties");
        }
        return null;
    }

    private static LiquidTypeProperties applyTypeSubset(LiquidTypeProperties base, JsonObject obj) {
        double motionScale = obj.has("motion_scale") ? obj.get("motion_scale").getAsDouble() : base.motionScale();
        boolean canPushEntity = obj.has("can_push_entity") ? obj.get("can_push_entity").getAsBoolean() : base.canPushEntity();
        boolean canSwim = obj.has("can_swim") ? obj.get("can_swim").getAsBoolean() : base.canSwim();
        boolean canDrown = obj.has("can_drown") ? obj.get("can_drown").getAsBoolean() : base.canDrown();
        float fallDistanceModifier = obj.has("fall_distance_modifier")
                ? obj.get("fall_distance_modifier").getAsFloat()
                : base.fallDistanceModifier();
        boolean canExtinguish = obj.has("can_extinguish") ? obj.get("can_extinguish").getAsBoolean() : base.canExtinguish();
        boolean canConvertToSource = obj.has("can_convert_to_source")
                ? obj.get("can_convert_to_source").getAsBoolean()
                : base.canConvertToSource();
        boolean supportsBoating = obj.has("supports_boating") ? obj.get("supports_boating").getAsBoolean() : base.supportsBoating();
        boolean canHydrate = obj.has("can_hydrate") ? obj.get("can_hydrate").getAsBoolean() : base.canHydrate();
        int density = obj.has("density") ? obj.get("density").getAsInt() : base.density();
        int temperature = obj.has("temperature") ? obj.get("temperature").getAsInt() : base.temperature();
        int viscosity = obj.has("viscosity") ? obj.get("viscosity").getAsInt() : base.viscosity();
        boolean fullWaterTravel = obj.has("full_water_travel")
                ? obj.get("full_water_travel").getAsBoolean()
                : base.fullWaterTravel();
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier,
                canExtinguish, canConvertToSource, supportsBoating, canHydrate,
                base.pathType(), base.adjacentPathType(), base.rarity(),
                density, temperature, viscosity, fullWaterTravel);
    }

    private static FlowingFluidProperties applyFlowSubset(FlowingFluidProperties base, JsonObject obj) {
        FlowingFluidProperties flow = base;
        if (obj.has("tick_rate")) {
            flow = flow.withTickRate(obj.get("tick_rate").getAsInt());
        }
        if (obj.has("slope_find_distance")) {
            flow = flow.withSlopeFindDistance(obj.get("slope_find_distance").getAsInt());
        }
        if (obj.has("level_decrease_per_block")) {
            flow = flow.withLevelDecreasePerBlock(obj.get("level_decrease_per_block").getAsInt());
        }
        if (obj.has("explosion_resistance")) {
            flow = flow.withExplosionResistance(obj.get("explosion_resistance").getAsFloat());
        }
        return flow;
    }

    private static List<DimensionTickTransform> parseDimensionTicks(JsonElement element) {
        if (element == null || !element.isJsonArray()) {
            return List.of();
        }
        JsonArray array = element.getAsJsonArray();
        List<DimensionTickTransform> out = new ArrayList<>();
        for (JsonElement entry : array) {
            if (!entry.isJsonObject()) {
                continue;
            }
            JsonObject obj = entry.getAsJsonObject();
            if (!obj.has("dimension")) {
                continue;
            }
            ResourceLocation dimension = ResourceLocation.parse(obj.get("dimension").getAsString());
            int interval = obj.has("interval") ? obj.get("interval").getAsInt() : 20;
            ResourceLocation transformTo = null;
            if (obj.has("transform_to")) {
                transformTo = ResourceLocation.parse(obj.get("transform_to").getAsString());
            }
            String effect = null;
            if (obj.has("effect")) {
                effect = obj.get("effect").getAsString();
            }
            out.add(new DimensionTickTransform(dimension, interval, transformTo, effect));
        }
        return List.copyOf(out);
    }

    private static int parseTint(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return 0xFFFFFFFF;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            return element.getAsInt();
        }
        String text = element.getAsString().trim();
        if (text.startsWith("#")) {
            text = text.substring(1);
        }
        if (text.length() == 6) {
            return (int) Long.parseLong(text, 16) | 0xFF000000;
        }
        if (text.length() == 8) {
            return (int) Long.parseLong(text, 16);
        }
        throw new IllegalArgumentException("Invalid tint: " + element);
    }

    private static ResourceLocation parseTexture(JsonObject json, String key, ResourceLocation fallback) {
        if (json.has(key)) {
            return ResourceLocation.parse(json.get(key).getAsString());
        }
        return fallback;
    }

    @Nullable
    private static ResourceLocation parseOptionalTexture(JsonObject json, String key) {
        if (json.has(key)) {
            return ResourceLocation.parse(json.get(key).getAsString());
        }
        return null;
    }

    @Nullable
    private static Boolean optionalBool(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsBoolean() : null;
    }

    private static String stringOr(JsonObject json, String key, String fallback) {
        return json.has(key) ? json.get(key).getAsString() : fallback;
    }

    private static String fileNameWithoutExtension(ResourceLocation resourceId) {
        String path = resourceId.getPath();
        int slash = path.lastIndexOf('/');
        String file = slash >= 0 ? path.substring(slash + 1) : path;
        if (file.toLowerCase(Locale.ROOT).endsWith(".json")) {
            return file.substring(0, file.length() - 5);
        }
        return file;
    }

    private static void readPathJson(Map<ResourceLocation, JsonObject> out, Path base, Path file, String namespace) {
        try {
            String relative = base.relativize(file).toString().replace('\\', '/');
            if (!relative.endsWith(".json")) {
                return;
            }
            String idPath = LIQUIDS_SUBDIR + "/" + relative;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, idPath);
            try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonElement element = GSON.fromJson(reader, JsonElement.class);
                if (element != null && element.isJsonObject()) {
                    out.put(id, element.getAsJsonObject());
                }
            }
        } catch (IOException | RuntimeException ex) {
            LOGGER.warn("Failed to read liquid JSON {}: {}", file, ex.getMessage());
        }
    }

    private record ParsedLiquid(ResourceLocation fluidId, LiquidSpec spec, LiquidBehaviorRegistry.Overlay overlay) {}
}
