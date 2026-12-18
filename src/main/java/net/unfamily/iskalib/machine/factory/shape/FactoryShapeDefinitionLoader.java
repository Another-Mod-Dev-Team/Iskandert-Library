package net.unfamily.iskalib.machine.factory.shape;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.fml.loading.FMLPaths;
import net.unfamily.iskalib.machine.factory.FactoryShape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Loads {@link FactoryShapeDefinition}s from:
 * <ul>
 *   <li>{@code config/iska_lib/factory_shapes/*.json} (filesystem, hand-editable)</li>
 *   <li>datapacks at {@code data/<namespace>/iska_lib_factory_shapes/*.json}</li>
 * </ul>
 *
 * <p><strong>Fully private registry:</strong> no shared registry with
 * {@code net.unfamily.iskalib.structure}; shapes never appear in the Structure Placer machine,
 * iska_utils builder commands, or client structure sync. Reload on {@code /reload} or server start.
 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class FactoryShapeDefinitionLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger(FactoryShapeDefinitionLoader.class);
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    /** Datapack directory name (dedicated namespace; separate from structure loader). */
    public static final String DATAPACK_DIR = "iska_lib_factory_shapes";
    /** Config subdirectory scanned on every (re)load. */
    public static final Path CONFIG_DIR =
            FMLPaths.GAMEDIR.get().resolve("config").resolve("iska_lib").resolve("factory_shapes");

    private static final Map<ResourceLocation, FactoryShapeDefinition> DEFINITIONS = new HashMap<>();

    private FactoryShapeDefinitionLoader() {}

    /** All loaded definitions (unordered copy). */
    public static synchronized Map<ResourceLocation, FactoryShapeDefinition> all() {
        return Map.copyOf(DEFINITIONS);
    }

    @javax.annotation.Nullable
    public static synchronized FactoryShapeDefinition get(ResourceLocation id) {
        return DEFINITIONS.get(id);
    }

    /** Full reload: clears the registry, scans config dir + datapack resources. */
    public static synchronized void reload(@javax.annotation.Nullable ResourceManager resourceManager) {
        DEFINITIONS.clear();
        int fromConfig = scanConfigDir();
        int fromDatapack = 0;
        if (resourceManager != null) {
            fromDatapack = scanDatapack(resourceManager);
        }
        LOGGER.info(
                "Factory shapes loaded: {} from config {}, {} from datapack {}",
                fromConfig,
                CONFIG_DIR,
                fromDatapack,
                DATAPACK_DIR);
    }

    private static int scanConfigDir() {
        if (!Files.exists(CONFIG_DIR)) {
            try {
                Files.createDirectories(CONFIG_DIR);
            } catch (Exception e) {
                LOGGER.warn("Cannot create factory shape config dir {}: {}", CONFIG_DIR, e.toString());
                return 0;
            }
            return 0;
        }
        int count = 0;
        try (Stream<Path> files = Files.walk(CONFIG_DIR)) {
            for (Path file : (Iterable<Path>) files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".json"))::iterator) {
                String name = file.getFileName().toString().replace(".json", "");
                ResourceLocation id = ResourceLocation.tryParse("iska_lib:" + name);
                if (id == null) {
                    LOGGER.warn("Factory shape file name '{}' is not a valid id suffix — skipped", name);
                    continue;
                }
                try (InputStream in = Files.newInputStream(file)) {
                    FactoryShapeDefinition def = parseJson(id, in);
                    DEFINITIONS.put(def.id(), def);
                    count++;
                } catch (Exception e) {
                    LOGGER.warn("Invalid factory shape {}: {}", file, e.toString());
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed scanning factory shape config dir: {}", e.toString());
        }
        return count;
    }

    private static int scanDatapack(ResourceManager resourceManager) {
        int count = 0;
        // listResources(path, filter): path is relative to data/<ns>/.
        Map<ResourceLocation, Resource> resources =
                resourceManager.listResources(DATAPACK_DIR, p -> p.getPath().endsWith(".json"));
        for (Map.Entry<ResourceLocation, Resource> entry : resources.entrySet()) {
            ResourceLocation fileKey = entry.getKey();
            // fileKey = <ns>:iska_lib_factory_shapes/<name>.json → shape id = <ns>:<name>
            String path = fileKey.getPath();
            String name = path.substring(DATAPACK_DIR.length() + 1, path.length() - ".json".length());
            ResourceLocation shapeId = ResourceLocation.fromNamespaceAndPath(fileKey.getNamespace(), name);
            try (InputStream in = entry.getValue().open()) {
                FactoryShapeDefinition def = parseJson(shapeId, in);
                DEFINITIONS.put(def.id(), def);
                count++;
            } catch (Exception e) {
                LOGGER.warn("Invalid factory shape {} (datapack): {}", shapeId, e.toString());
            }
        }
        return count;
    }

    private static FactoryShapeDefinition parseJson(ResourceLocation id, InputStream in) throws Exception {
        JsonElement element = GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonElement.class);
        if (element == null || !element.isJsonObject()) {
            throw new IllegalArgumentException("not a JSON object");
        }
        return FactoryShapeDefinition.parse(id, element.getAsJsonObject());
    }

    /**
     * Validates a definition against the placed world blocks inside {@code shape}: every pattern
     * char must either match the key (block alternatives) or be the controller char, and the
     * controller char must be at {@code controllerPos}.
     *
     * @return per-position mismatch list (empty when valid)
     */
    public static List<String> validate(
            FactoryShapeDefinition def, FactoryShape shape, LevelReader level) {
        List<String> errors = new ArrayList<>();
        int sx = def.sizeX();
        int sy = def.sizeY();
        int sz = def.sizeZ();
        if (shape.sizeX() != sx || shape.sizeY() != sy || shape.sizeZ() != sz) {
            errors.add("size mismatch: shape " + shape.sizeX() + "x" + shape.sizeY() + "x" + shape.sizeZ()
                    + " != pattern " + sx + "x" + sy + "x" + sz);
            return errors;
        }
        char ctrl = def.controllerChar() == null || def.controllerChar().isEmpty()
                ? '@' : def.controllerChar().charAt(0);
        // Pattern axis convention (axis-aligned): pattern x → facing axis (x=0 = front),
        // pattern y → world Y, pattern z → right axis from front-left corner.
        Direction facing = shape.facing();
        Direction right = facing.getClockWise();
        BlockPos minCorner = shape.minCorner();
        for (int px = 0; px < sx; px++) {
            for (int py = 0; py < sy; py++) {
                for (int pz = 0; pz < sz; pz++) {
                    char ch = def.charAt(px, py, pz);
                    if (ch == ' ' || ch == '_') {
                        continue; // wildcards: any block
                    }
                    // World pos: front face at x=0 → depth offset px walks along facing.
                    BlockPos pos = minCorner
                            .relative(facing, px)
                            .above(py)
                            .relative(right, pz);
                    var state = level.getBlockState(pos);
                    // Registered name (no "Block{...}" wrapper from Block.toString).
                    String blockId = BuiltInRegistries.BLOCK
                            .wrapAsHolder(state.getBlock())
                            .getRegisteredName();
                    if (ch == ctrl) {
                        var be = level.getBlockEntity(pos);
                        if (be == null) {
                            errors.add("controller char at pattern (" + px + "," + py + "," + pz
                                    + ") → " + pos.toShortString() + ": no block entity");
                        }
                        continue;
                    }
                    var keyEntry = def.key().get(String.valueOf(ch));
                    if (keyEntry == null) {
                        errors.add("pattern char '" + ch + "' has no key entry");
                        continue;
                    }
                    boolean match = false;
                    for (FactoryShapeDefinition.BlockDef alt : keyEntry.alternatives()) {
                        if (blockId.equals(alt.block())) {
                            boolean propsOk = true;
                            for (var prop : alt.properties().entrySet()) {
                                Property<?> expected = null;
                                for (Property<?> p : state.getProperties()) {
                                    if (p.getName().equals(prop.getKey())) {
                                        expected = p;
                                        break;
                                    }
                                }
                                if (expected == null) {
                                    propsOk = false;
                                    break;
                                }
                                // Name of the current value (wildcard-safe via raw capture helper).
                                String actual = propertyValueName(state, expected);
                                if (!prop.getValue().equals(actual)) {
                                    propsOk = false;
                                    break;
                                }
                            }
                            if (propsOk) {
                                match = true;
                                break;
                            }
                        }
                    }
                    if (!match) {
                        errors.add("pattern (" + px + "," + py + "," + pz + ") → " + pos.toShortString()
                                + ": expected key '" + ch + "', found " + blockId);
                    }
                }
            }
        }
        return errors;
    }

    /** Wildcard-safe value name lookup ({@code Property#getName(T)} needs a captured T). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String propertyValueName(BlockState state, Property<?> property) {
        return ((Property) property).getName(state.getValue((Property) property));
    }
}
