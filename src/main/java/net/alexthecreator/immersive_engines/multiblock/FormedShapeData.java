package net.alexthecreator.immersive_engines.multiblock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Pure data side of the formed hitboxes (see {@link FormedShapes}). One optional file per block type:
 * {@code data/<modid>/formed_shapes/<block>.json}, read from the mod jar (classpath), so the dedicated server and
 * every client use identical collision shapes. It is not a datapack resource and cannot be overridden by packs.
 *
 * <pre>{@code
 * {
 *   "default": { "boxes": [[3, 0, 1, 13, 16, 15]] },
 *   "pieces":  { "1": { "boxes": [[1, 0, 0, 15, 14, 16]] } }
 * }
 * }</pre>
 * <ul>
 *   <li>{@code default} applies to every formed state; {@code pieces} overrides it per value of the block's
 *       {@code piece} blockstate property. A state without a shape stays a full cube.</li>
 *   <li>A shape is {@code "boxes"}: {@code [x1, y1, z1, x2, y2, z2]} in pixels, written by hand. Hitboxes are
 *       deliberately not derived from the models (user decision 2026-12-05): a few hand-picked boxes stay cheap and
 *       predictable for collision, and changing the art never changes gameplay.</li>
 *   <li>Coordinates are authored like the formed models: for an engine facing NORTH; they are rotated to the actual
 *       engine facing. Everything is clamped to the block (0–16): Minecraft's collision only reliably handles shapes
 *       inside their own block.</li>
 * </ul>
 */
public final class FormedShapeData {
    /** Key of {@code default} in {@link #load}'s result. */
    public static final int DEFAULT = -1;

    private FormedShapeData() {
    }

    /** One box, pixels, min/max per axis. */
    public record Box(double x1, double y1, double z1, double x2, double y2, double z2) {
        /** Clamped to 0–16 and sorted; null when nothing of it is inside the block. */
        @Nullable
        Box clamped() {
            Box b = new Box(clamp(Math.min(x1, x2)), clamp(Math.min(y1, y2)), clamp(Math.min(z1, z2)),
                    clamp(Math.max(x1, x2)), clamp(Math.max(y1, y2)), clamp(Math.max(z1, z2)));
            return b.x1 < b.x2 && b.y1 < b.y2 && b.z1 < b.z2 ? b : null;
        }

        /** Rotated clockwise (seen from above) about the block centre by {@code quarterTurns} × 90°. */
        public Box rotatedY(int quarterTurns) {
            Box b = this;
            for (int i = 0; i < Math.floorMod(quarterTurns, 4); i++) {
                // (x, z) -> (16 - z, x): north side (small z) goes to the east side (large x), like a blockstate y=90
                b = new Box(16 - b.z2, b.y1, b.x1, 16 - b.z1, b.y2, b.x2);
            }
            return b;
        }

        private static double clamp(double v) {
            return Math.max(0, Math.min(16, v));
        }
    }

    /**
     * Reads a resource as text, or null when it does not exist. Production: the mod jar via
     * {@link #classpath()}; tests can pass a map.
     */
    @FunctionalInterface
    public interface Source extends Function<String, @Nullable String> {
    }

    public static Source classpath() {
        return path -> {
            try (InputStream in = FormedShapeData.class.getResourceAsStream("/" + path)) {
                return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + path, e);
            }
        };
    }

    /**
     * @return piece value ({@link #DEFAULT} for "default") → clamped boxes; empty map when the block has no file
     * @throws IllegalArgumentException on a malformed file (message names the file)
     */
    public static Map<Integer, List<Box>> load(Source source, String namespace, String blockPath) {
        String file = "data/" + namespace + "/formed_shapes/" + blockPath + ".json";
        String text = source.apply(file);
        Map<Integer, List<Box>> result = new HashMap<>();
        if (text == null) {
            return result;
        }
        try {
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();
            if (root.has("default")) {
                result.put(DEFAULT, shape(source, root.getAsJsonObject("default")));
            }
            if (root.has("pieces")) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("pieces").entrySet()) {
                    result.put(Integer.parseInt(e.getKey()), shape(source, e.getValue().getAsJsonObject()));
                }
            }
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid formed shape file " + file + ": " + e.getMessage(), e);
        }
        return result;
    }


    /**
     * Hitboxes of one multiblock's {@code MultiblockPartBlock}s (Prerelease10.3), from
     * {@code data/<modid>/formed_shapes/multiblock/<multiblock>.json}:
     * <pre>{@code
     * {
     *   "blocks":    { "immersive_engines:engine_cylinder": { "boxes": [[3, 0, 1, 13, 16, 15]] } },
     *   "positions": { "0,0,1": { "boxes": [[1, 0, 0, 15, 14, 16]] } }
     * }
     * }</pre>
     * {@code positions} (controller-local {@code right,up,back}) wins over {@code blocks} (the structure file's block at
     * that position); a part with neither is a full cube. Same box rules as the per-block files.
     */
    public record PartShapeFile(Map<String, List<Box>> blocks, Map<String, List<Box>> positions) {
        public static final PartShapeFile EMPTY = new PartShapeFile(Map.of(), Map.of());

        /** Key of {@link #positions} for an offset. */
        public static String key(int right, int up, int back) {
            return right + "," + up + "," + back;
        }

        @Nullable
        public List<Box> shapeFor(int right, int up, int back, String blockId) {
            List<Box> boxes = positions.get(key(right, up, back));
            return boxes != null ? boxes : blocks.get(blockId);
        }
    }

    /** @throws IllegalArgumentException on a malformed file (message names the file) */
    public static PartShapeFile loadMultiblock(Source source, String namespace, String multiblockPath) {
        String file = "data/" + namespace + "/formed_shapes/multiblock/" + multiblockPath + ".json";
        String text = source.apply(file);
        if (text == null) {
            return PartShapeFile.EMPTY;
        }
        try {
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();
            Map<String, List<Box>> blocks = new HashMap<>();
            Map<String, List<Box>> positions = new HashMap<>();
            if (root.has("blocks")) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("blocks").entrySet()) {
                    blocks.put(e.getKey(), shape(source, e.getValue().getAsJsonObject()));
                }
            }
            if (root.has("positions")) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("positions").entrySet()) {
                    String[] parts = e.getKey().split(",");
                    if (parts.length != 3) {
                        throw new IllegalArgumentException("position key must be \"right,up,back\", got " + e.getKey());
                    }
                    String key = PartShapeFile.key(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()),
                            Integer.parseInt(parts[2].trim()));
                    positions.put(key, shape(source, e.getValue().getAsJsonObject()));
                }
            }
            return new PartShapeFile(Map.copyOf(blocks), Map.copyOf(positions));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid formed shape file " + file + ": " + e.getMessage(), e);
        }
    }
    private static List<Box> shape(Source source, JsonObject shape) {
        List<Box> boxes = new ArrayList<>();
        if (shape.has("boxes")) {
            for (JsonElement element : shape.getAsJsonArray("boxes")) {
                JsonArray a = element.getAsJsonArray();
                if (a.size() != 6) {
                    throw new IllegalArgumentException("a box needs 6 numbers, got " + a);
                }
                add(boxes, new Box(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(),
                        a.get(3).getAsDouble(), a.get(4).getAsDouble(), a.get(5).getAsDouble()));
            }
        } else {
            throw new IllegalArgumentException("a shape needs \"boxes\"");
        }
        if (boxes.isEmpty()) {
            throw new IllegalArgumentException("the shape has no box inside the block (0-16)");
        }
        return List.copyOf(boxes);
    }

    private static void add(List<Box> boxes, Box box) {
        Box clamped = box.clamped();
        if (clamped != null) {
            boxes.add(clamped);
        }
    }
}
