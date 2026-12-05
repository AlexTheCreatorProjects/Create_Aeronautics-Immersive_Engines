package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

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
 *   "default": { "model": "create_aeronautics_immersive_engines:block/formed/i4/cylinder" },
 *   "pieces":  { "1": { "boxes": [[1, 0, 0, 15, 14, 16]] } }
 * }
 * }</pre>
 * <ul>
 *   <li>{@code default} applies to every formed state; {@code pieces} overrides it per value of the block's
 *       {@code piece} blockstate property. A state without a shape stays a full cube.</li>
 *   <li>A shape is {@code "boxes"} — {@code [x1, y1, z1, x2, y2, z2]} in pixels —, {@code "model"} — the
 *       {@code from}/{@code to} of every element of that block model (following {@code parent}) —, or
 *       {@code "split"} + {@code "multiblock"} — this block's cell of a whole-structure model, see {@link Split}.
 *       The last two make the hitbox follow the art. Rotations of elements are ignored (boxes are axis-aligned).</li>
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
    public static Map<Integer, Shape> load(Source source, String namespace, String blockPath) {
        String file = "data/" + namespace + "/formed_shapes/" + blockPath + ".json";
        String text = source.apply(file);
        Map<Integer, Shape> result = new HashMap<>();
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

    /** A formed shape: either fixed boxes, or this block's cell of a whole-structure (split) model. */
    public sealed interface Shape {
    }

    /** Boxes inside the block, pixels, authored for engine facing NORTH. */
    public record Fixed(List<Box> boxes) implements Shape {
    }

    /**
     * {@code "split": "<whole model>", "multiblock": "<definition id>"}: the parts of the whole-structure model
     * (OBJ objects/groups, or JSON elements) inside this block's cell, using the same model space as the split model
     * loader (controller cell 0..1, engine facing north, back = +Z, engine right = −X).
     *
     * @param wholeModelBoxes bounding boxes of the model's objects, model space, pixels (16 per block), unclamped
     */
    public record Split(String multiblock, List<Box> wholeModelBoxes) implements Shape {
        /** Boxes of the cell whose min corner is {@code (cx, cy, cz)} (blocks), in block pixels; empty if none. */
        public List<Box> cell(int cx, int cy, int cz) {
            List<Box> boxes = new ArrayList<>();
            for (Box b : wholeModelBoxes) {
                add(boxes, new Box(b.x1 - cx * 16, b.y1 - cy * 16, b.z1 - cz * 16, b.x2 - cx * 16, b.y2 - cy * 16, b.z2 - cz * 16));
            }
            return boxes;
        }
    }

    private static Shape shape(Source source, JsonObject shape) {
        if (shape.has("split")) {
            if (!shape.has("multiblock")) {
                throw new IllegalArgumentException("a \"split\" shape also needs \"multiblock\": \"<definition id>\"");
            }
            List<Box> whole = wholeModelBoxes(source, shape.get("split").getAsString());
            if (whole.isEmpty()) {
                throw new IllegalArgumentException("the split model has no geometry");
            }
            return new Split(shape.get("multiblock").getAsString(), List.copyOf(whole));
        }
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
        } else if (shape.has("model")) {
            List<Box> raw = new ArrayList<>();
            elementBoxes(source, shape.get("model").getAsString(), raw, 0);
            raw.forEach(box -> add(boxes, box));
        } else {
            throw new IllegalArgumentException("a shape needs \"boxes\", \"model\" or \"split\"");
        }
        if (boxes.isEmpty()) {
            throw new IllegalArgumentException("the shape has no box inside the block (0-16)");
        }
        return new Fixed(List.copyOf(boxes));
    }

    private static String modelFile(String modelId, String folder, String extension) {
        int colon = modelId.indexOf(':');
        String namespace = colon < 0 ? "minecraft" : modelId.substring(0, colon);
        String path = colon < 0 ? modelId : modelId.substring(colon + 1);
        return "assets/" + namespace + "/" + folder + path + extension;
    }

    /** Boxes of a whole model: its OBJ's objects if it uses {@code neoforge:obj}, otherwise its JSON elements. */
    private static List<Box> wholeModelBoxes(Source source, String modelId) {
        String file = modelFile(modelId, "models/", ".json");
        String text = source.apply(file);
        if (text == null) {
            throw new IllegalArgumentException("model not found in the mod jar: " + file);
        }
        JsonObject model = JsonParser.parseString(text).getAsJsonObject();
        if (model.has("loader") && "neoforge:obj".equals(model.get("loader").getAsString())) {
            String objFile = modelFile(model.get("model").getAsString(), "", ""); // "ns:models/....obj"
            String obj = source.apply(objFile);
            if (obj == null) {
                throw new IllegalArgumentException("OBJ not found in the mod jar: " + objFile);
            }
            return objObjectBoxes(obj);
        }
        List<Box> boxes = new ArrayList<>();
        elementBoxes(source, modelId, boxes, 0);
        return boxes;
    }

    /**
     * One bounding box per OBJ object/group ({@code o}/{@code g}), from the vertices its faces use, converted from
     * blocks to pixels. Blockbench exports one object per cube, so this matches the modelled cubes.
     */
    static List<Box> objObjectBoxes(String obj) {
        List<float[]> positions = new ArrayList<>();
        List<Box> boxes = new ArrayList<>();
        double[] current = null;
        for (String raw : obj.split("\\R")) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] t = line.split("\\s+");
            switch (t[0]) {
                case "v" -> positions.add(new float[]{Float.parseFloat(t[1]), Float.parseFloat(t[2]), Float.parseFloat(t[3])});
                case "o", "g" -> {
                    addObject(boxes, current);
                    current = null;
                }
                case "f" -> {
                    for (int i = 1; i < t.length; i++) {
                        int index = Integer.parseInt(t[i].split("/")[0]);
                        float[] p = positions.get(index < 0 ? positions.size() + index : index - 1);
                        if (current == null) {
                            current = new double[]{p[0], p[1], p[2], p[0], p[1], p[2]};
                        }
                        for (int a = 0; a < 3; a++) {
                            current[a] = Math.min(current[a], p[a]);
                            current[a + 3] = Math.max(current[a + 3], p[a]);
                        }
                    }
                }
                default -> {
                }
            }
        }
        addObject(boxes, current);
        return boxes;
    }

    private static void addObject(List<Box> boxes, double[] b) {
        if (b != null) {
            boxes.add(new Box(b[0] * 16, b[1] * 16, b[2] * 16, b[3] * 16, b[4] * 16, b[5] * 16));
        }
    }

    /** Raw (unclamped) element boxes of a JSON model, following parents inside the mod jar. */
    private static void elementBoxes(Source source, String modelId, List<Box> boxes, int depth) {
        if (depth > 8) {
            throw new IllegalArgumentException("model parent chain too deep at " + modelId);
        }
        String file = modelFile(modelId, "models/", ".json");
        String text = source.apply(file);
        if (text == null) {
            if (depth > 0) {
                return; // a parent outside the mod jar (e.g. minecraft:block/block) adds no elements
            }
            throw new IllegalArgumentException("model not found in the mod jar: " + file);
        }
        JsonObject model = JsonParser.parseString(text).getAsJsonObject();
        if (model.has("elements")) {
            for (JsonElement element : model.getAsJsonArray("elements")) {
                JsonArray from = element.getAsJsonObject().getAsJsonArray("from");
                JsonArray to = element.getAsJsonObject().getAsJsonArray("to");
                boxes.add(new Box(from.get(0).getAsDouble(), from.get(1).getAsDouble(), from.get(2).getAsDouble(),
                        to.get(0).getAsDouble(), to.get(1).getAsDouble(), to.get(2).getAsDouble()));
            }
        } else if (model.has("parent")) {
            elementBoxes(source, model.get("parent").getAsString(), boxes, depth + 1); // inherits the parent's elements
        }
    }

    private static void add(List<Box> boxes, Box box) {
        Box clamped = box.clamped();
        if (clamped != null) {
            boxes.add(clamped);
        }
    }
}
