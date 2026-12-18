package net.unfamily.iskalib.machine.factory.shape;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.unfamily.iskalib.machine.factory.FactoryShape;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.annotation.Nullable;

/**
 * Declarative factory shape parsed from JSON — <strong>completely decoupled</strong> from
 * {@code net.unfamily.iskalib.structure} (no Structure Placer / iska_utils builders / command
 * visibility; this is a private machine-engine format that only borrows the character-pattern
 * approach).
 *
 * <p>JSON layout (same conceptual shape as structure patterns):
 * <pre>{@code
 * {
 *   "id": "another_industrialization:foundry_5x3x5",
 *   "pattern": [                      // [X][Y] layers, each Y is a list of Z strings
 *     [ ["###", "###", "###"],
 *       ["#D#", "#@#", "#E#"],
 *       ["###", "###", "###"] ],
 *     [ ... ]                          // more X columns
 *   ],
 *   "key": {
 *     "#": { "alternatives": [ { "block": "another_industrialization:factory_frame" } ] },
 *     "@": { "controller": true },
 *     "D": { "block": "another_industrialization:factory_door" },
 *     "E": { "block": "another_industrialization:factory_energy_port" }
 *   },
 *   "layers": [
 *     { "y": 0, "role": "bottom", "parallelLanes": 9 },
 *     { "y": 1, "role": "mid" },
 *     { "y": 2, "role": "top" }
 *   ]
 * }
 * }</pre>
 *
 * <p>Dimensions come from the pattern itself: {@code sizeX = pattern.length},
 * {@code sizeY = pattern[0].length}, {@code sizeZ = pattern[0][0].length}. The controller char
 * marks the front-center of the middle layer — same convention as the hard-coded 3×3×3.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class FactoryShapeDefinition {
    private final ResourceLocation id;
    private final List<List<List<String>>> pattern; // [X][Y][Z strings]
    private final Map<String, BlockKey> key;
    private final List<LayerSpec> layers;
    @Nullable private final String controllerChar;
    @Nullable private final String displayName;

    private FactoryShapeDefinition(
            ResourceLocation id,
            List<List<List<String>>> pattern,
            Map<String, BlockKey> key,
            List<LayerSpec> layers,
            @Nullable String controllerChar,
            @Nullable String displayName) {
        this.id = id;
        this.pattern = pattern;
        this.key = key;
        this.layers = layers;
        this.controllerChar = controllerChar;
        this.displayName = displayName;
    }

    public ResourceLocation id() {
        return id;
    }

    /** Pattern as {@code [X][Y][Z]}; each Z entry is one character string. */
    public List<List<List<String>>> pattern() {
        return pattern;
    }

    public Map<String, BlockKey> key() {
        return key;
    }

    public List<LayerSpec> layers() {
        return layers;
    }

    @Nullable
    public String controllerChar() {
        return controllerChar;
    }

    @Nullable
    public String displayName() {
        return displayName;
    }

    /** Volume sizes derived from the pattern ({@code X = pattern.length}, etc.). */
    public int sizeX() {
        return pattern.size();
    }

    public int sizeY() {
        return pattern.isEmpty() || pattern.get(0).isEmpty() ? 0 : pattern.get(0).size();
    }

    public int sizeZ() {
        if (sizeY() == 0) {
            return 0;
        }
        return pattern.get(0).get(0).size();
    }

    /** Char at pattern position {@code (x, y, z)}, or space when out of bounds. */
    public char charAt(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= sizeX() || y >= sizeY() || z >= sizeZ()) {
            return ' ';
        }
        String s = pattern.get(x).get(y).get(z);
        return s == null || s.isEmpty() ? ' ' : s.charAt(0);
    }

    /** One block-key entry: either a controller marker or a list of accepted block alternatives. */
    public record BlockKey(@Nullable BlockDef single, List<BlockDef> alternatives, boolean controller) {
        public BlockKey {
            alternatives = alternatives == null ? List.of() : List.copyOf(alternatives);
        }

        public boolean matches(String blockId) {
            if (single != null && single.block().equals(blockId)) {
                return true;
            }
            for (BlockDef alt : alternatives) {
                if (alt.block().equals(blockId)) {
                    return true;
                }
            }
            return false;
        }
    }

    /** A single accepted block (id + optional state properties). */
    public record BlockDef(String block, Map<String, String> properties) {
        public BlockDef {
            properties = properties == null ? Map.of() : Map.copyOf(properties);
        }
    }

    /** Factory-layer metadata: frame role + optional parallel lane count for that Y layer. */
    public record LayerSpec(int y, LayerRole role, @Nullable Integer parallelLanes) {}

    public enum LayerRole {
        BOTTOM,
        MID,
        TOP
    }

    // ------------------------------------------------------------------ parsing

    /** Parses a definition from JSON (throws {@link IllegalArgumentException} on invalid input). */
    public static FactoryShapeDefinition parse(ResourceLocation id, JsonObject json) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(json, "json");

        List<List<List<String>>> pattern = parsePattern(json, id);
        Map<String, BlockKey> key = parseKey(json, id);
        @Nullable String controllerChar = findControllerChar(key);
        List<LayerSpec> layers = parseLayers(json);

        if (controllerChar == null) {
            throw new IllegalArgumentException("Factory shape " + id + ": key has no controller char");
        }
        int sx = pattern.size();
        int sy = sx == 0 ? 0 : pattern.get(0).size();
        int sz = sy == 0 ? 0 : pattern.get(0).get(0).size();
        if (sx < 1 || sy < 1 || sz < 1) {
            throw new IllegalArgumentException("Factory shape " + id + ": pattern must be 3-dimensional");
        }
        String display = json.has("display") && json.get("display").isJsonPrimitive()
                ? json.get("display").getAsString()
                : null;
        return new FactoryShapeDefinition(id, pattern, key, layers, controllerChar, display);
    }

    private static List<List<List<String>>> parsePattern(JsonObject json, ResourceLocation id) {
        if (!json.has("pattern") || !json.get("pattern").isJsonArray()) {
            throw new IllegalArgumentException("Factory shape " + id + ": missing 'pattern' array");
        }
        JsonArray xArr = json.getAsJsonArray("pattern");
        List<List<List<String>>> out = new ArrayList<>();
        for (int x = 0; x < xArr.size(); x++) {
            if (!xArr.get(x).isJsonArray()) {
                throw new IllegalArgumentException("Factory shape " + id + ": pattern[" + x + "] must be an array (Y layers)");
            }
            JsonArray yArr = xArr.get(x).getAsJsonArray();
            List<List<String>> yList = new ArrayList<>();
            for (int y = 0; y < yArr.size(); y++) {
                if (!yArr.get(y).isJsonArray()) {
                    throw new IllegalArgumentException("Factory shape " + id + ": pattern[" + x + "][" + y + "] must be an array (Z strings)");
                }
                JsonArray zArr = yArr.get(y).getAsJsonArray();
                List<String> zList = new ArrayList<>();
                for (int z = 0; z < zArr.size(); z++) {
                    zList.add(zArr.get(z).getAsString());
                }
                yList.add(zList);
            }
            out.add(yList);
        }
        return out;
    }

    private static Map<String, BlockKey> parseKey(JsonObject json, ResourceLocation id) {
        if (!json.has("key") || !json.get("key").isJsonObject()) {
            throw new IllegalArgumentException("Factory shape " + id + ": missing 'key' object");
        }
        JsonObject keyJson = json.getAsJsonObject("key");
        Map<String, BlockKey> out = new LinkedHashMap<>();
        for (String ch : keyJson.keySet()) {
            JsonObject entry = keyJson.getAsJsonObject(ch);
            boolean controller = entry.has("controller") && entry.get("controller").isJsonPrimitive()
                    && entry.get("controller").getAsBoolean();
            List<BlockDef> alternatives = new ArrayList<>();
            if (entry.has("alternatives") && entry.get("alternatives").isJsonArray()) {
                for (var alt : entry.getAsJsonArray("alternatives")) {
                    if (!alt.isJsonObject()) {
                        continue;
                    }
                    JsonObject altObj = alt.getAsJsonObject();
                    Map<String, String> props = new LinkedHashMap<>();
                    if (altObj.has("properties") && altObj.get("properties").isJsonObject()) {
                        JsonObject propsObj = altObj.getAsJsonObject("properties");
                        for (String p : propsObj.keySet()) {
                            props.put(p, propsObj.get(p).getAsString());
                        }
                    }
                    if (altObj.has("block")) {
                        alternatives.add(new BlockDef(altObj.get("block").getAsString(), props));
                    }
                }
            }
            if (!controller && alternatives.isEmpty()) {
                throw new IllegalArgumentException(
                        "Factory shape " + id + ": key '" + ch + "' has neither 'controller' nor 'alternatives'");
            }
            out.put(ch, new BlockKey(null, alternatives, controller));
        }
        return out;
    }

    @Nullable
    private static String findControllerChar(Map<String, BlockKey> key) {
        for (Map.Entry<String, BlockKey> e : key.entrySet()) {
            if (e.getValue().controller()) {
                return e.getKey();
            }
        }
        return null;
    }

    private static List<LayerSpec> parseLayers(JsonObject json) {
        List<LayerSpec> out = new ArrayList<>();
        if (json.has("layers") && json.get("layers").isJsonArray()) {
            for (var el : json.getAsJsonArray("layers")) {
                if (!el.isJsonObject()) {
                    continue;
                }
                JsonObject layerObj = el.getAsJsonObject();
                int y = layerObj.has("y") ? layerObj.get("y").getAsInt() : out.size();
                LayerRole role = LayerRole.MID;
                if (layerObj.has("role")) {
                    try {
                        role = LayerRole.valueOf(layerObj.get("role").getAsString().toUpperCase());
                    } catch (IllegalArgumentException ignored) {
                        role = LayerRole.MID;
                    }
                }
                Integer lanes = layerObj.has("parallelLanes") && layerObj.get("parallelLanes").isJsonPrimitive()
                        ? layerObj.get("parallelLanes").getAsInt()
                        : null;
                out.add(new LayerSpec(y, role, lanes));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ shape build

    /**
     * Builds a {@link FactoryShape} from this definition. Pattern axis convention (axis-aligned
     * shapes): pattern {@code x} → world facing axis (front row {@code x=0}), {@code y} → world Y,
     * {@code z} → world right axis; {@code facing} is the direction the front face looks toward.
     *
     * <p>The {@code minCorner} origin (front-left-bottom) is derived from the controller char
     * position inside the pattern: {@code minCorner = controllerPos - facing*cx - up*cy - right*cz}.
     * Any controller placement works (front face, center, corner), matching the hard-coded 3×3×3
     * where the controller sits front-center of the middle layer.
     *
     * @param controllerPos world position of the controller block (char {@code @})
     * @param facing        factory front direction (must match the pattern orientation used at
     *                      formation time)
     */
    public FactoryShape toShape(BlockPos controllerPos, Direction facing) {
        int sx = sizeX();
        int sy = sizeY();
        int sz = sizeZ();
        if (sx < 1 || sy < 1 || sz < 1) {
            throw new IllegalStateException("Factory shape " + id + ": empty pattern");
        }
        char ctrl = controllerChar() == null || controllerChar().isEmpty()
                ? '@' : controllerChar().charAt(0);
        int cx = -1;
        int cy = -1;
        int cz = -1;
        for (int x = 0; x < sx; x++) {
            for (int y = 0; y < sy; y++) {
                for (int z = 0; z < sz; z++) {
                    if (charAt(x, y, z) == ctrl) {
                        if (cx >= 0) {
                            throw new IllegalStateException(
                                    "Factory shape " + id + ": controller char '" + ctrl + "' appears multiple times");
                        }
                        cx = x;
                        cy = y;
                        cz = z;
                    }
                }
            }
        }
        if (cx < 0) {
            throw new IllegalStateException(
                    "Factory shape " + id + ": controller char '" + ctrl + "' not present in pattern");
        }
        // World pos of pattern (px,py,pz) = minCorner + facing*px + up*py + right*pz, so the
        // controller world pos inverts to the front-left-bottom origin.
        Direction right = facing.getClockWise();
        BlockPos minCorner = controllerPos
                .relative(facing.getOpposite(), cx)
                .below(cy)
                .relative(right.getOpposite(), cz);
        return new FactoryShape(sx, sy, sz, minCorner, facing);
    }
}
