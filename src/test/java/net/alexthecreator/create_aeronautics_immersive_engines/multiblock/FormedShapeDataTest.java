package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormedShapeDataTest {
    private static FormedShapeData.Source files(Map<String, String> files) {
        return files::get;
    }

    private static List<FormedShapeData.Box> fixed(FormedShapeData.Shape shape) {
        return ((FormedShapeData.Fixed) shape).boxes();
    }

    @Test
    void noFileMeansNoFormedShape() {
        assertTrue(FormedShapeData.load(files(Map.of()), "m", "block").isEmpty());
    }

    @Test
    void boxesDefaultAndPiecesAreReadAndClampedToTheBlock() {
        Map<Integer, FormedShapeData.Shape> data = FormedShapeData.load(files(Map.of(
                "data/m/formed_shapes/b.json",
                "{\"default\":{\"boxes\":[[1,-2,0,15,20,16]]},\"pieces\":{\"1\":{\"boxes\":[[0,0,0,16,8,16],[4,8,4,12,16,12]]}}}")),
                "m", "b");
        assertEquals(List.of(new FormedShapeData.Box(1, 0, 0, 15, 16, 16)), fixed(data.get(FormedShapeData.DEFAULT)));
        assertEquals(2, fixed(data.get(1)).size());
    }

    @Test
    void modelShapeTakesElementsAndFollowsParents() {
        Map<String, String> files = Map.of(
                "data/m/formed_shapes/b.json", "{\"default\":{\"model\":\"m:block/child\"}}",
                "assets/m/models/block/child.json", "{\"parent\":\"m:block/base\",\"textures\":{}}",
                "assets/m/models/block/base.json",
                "{\"parent\":\"minecraft:block/block\",\"elements\":[{\"from\":[3,-2,1],\"to\":[13,16,15]},{\"from\":[20,0,0],\"to\":[30,1,1]}]}");
        List<FormedShapeData.Box> boxes = fixed(FormedShapeData.load(files(files), "m", "b").get(FormedShapeData.DEFAULT));
        assertEquals(List.of(new FormedShapeData.Box(3, 0, 1, 13, 16, 15)), boxes, "clamped; the element outside the block is dropped");
    }

    @Test
    void malformedFilesFailWithTheFileName() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> FormedShapeData.load(files(Map.of(
                "data/m/formed_shapes/b.json", "{\"default\":{\"boxes\":[[1,2,3]]}}")), "m", "b"));
        assertTrue(e.getMessage().contains("formed_shapes/b.json"));
        assertThrows(IllegalArgumentException.class, () -> FormedShapeData.load(files(Map.of(
                "data/m/formed_shapes/b.json", "{\"default\":{\"model\":\"m:block/missing\"}}")), "m", "b"));
        assertThrows(IllegalArgumentException.class, () -> FormedShapeData.load(files(Map.of(
                "data/m/formed_shapes/b.json", "{\"default\":{\"boxes\":[[17,0,0,20,1,1]]}}")), "m", "b"));
    }

    @Test
    void rotationMatchesBlockstateYRotation() {
        FormedShapeData.Box northStrip = new FormedShapeData.Box(0, 0, 0, 16, 4, 2); // along the north face
        assertEquals(new FormedShapeData.Box(14, 0, 0, 16, 4, 16), northStrip.rotatedY(1), "y=90: north face -> east face");
        assertEquals(new FormedShapeData.Box(0, 0, 14, 16, 4, 16), northStrip.rotatedY(2), "y=180: -> south face");
        assertEquals(new FormedShapeData.Box(0, 0, 0, 2, 4, 16), northStrip.rotatedY(3), "y=270: -> west face");
        assertEquals(northStrip, northStrip.rotatedY(4));
    }

    /** Every shipped shape file must load from the real mod resources (incl. generated models). */
    @Test
    void shippedShapeFilesLoad() throws IOException {
        Path dir = Path.of("src/main/resources/data/create_aeronautics_immersive_engines/formed_shapes");
        try (Stream<Path> paths = Files.list(dir)) {
            List<String> blocks = paths.map(p -> p.getFileName().toString().replace(".json", "")).toList();
            assertFalse(blocks.isEmpty());
            for (String block : blocks) {
                Map<Integer, FormedShapeData.Shape> data =
                        FormedShapeData.load(FormedShapeData.classpath(), "create_aeronautics_immersive_engines", block);
                assertFalse(data.isEmpty(), block);
                for (FormedShapeData.Shape shape : data.values()) {
                    if (shape instanceof FormedShapeData.Split split) {
                        assertFalse(split.wholeModelBoxes().isEmpty(), block);
                        assertFalse(split.cell(0, 0, 0).isEmpty(), block + ": the controller cell has geometry");
                    } else {
                        assertFalse(fixed(shape).isEmpty(), block);
                    }
                }
            }
        }
    }

    @Test
    void objObjectsBecomeBoxesInPixels() {
        String obj = """
                v 0 0 0
                v 1 0 0
                v 1 0.5 1
                v -1 0 2
                o first
                f 1 2 3
                o second
                f 2/1/1 -1/2/1 3
                """;
        assertEquals(List.of(new FormedShapeData.Box(0, 0, 0, 16, 8, 16), new FormedShapeData.Box(-16, 0, 0, 16, 8, 32)),
                FormedShapeData.objObjectBoxes(obj));
    }

    @Test
    void splitShapeCutsTheWholeModelPerCell() {
        Map<String, String> files = Map.of(
                "data/m/formed_shapes/b.json", "{\"default\":{\"split\":\"m:block/engine\",\"multiblock\":\"m:engine\"}}",
                "assets/m/models/block/engine.json", "{\"loader\":\"neoforge:obj\",\"model\":\"m:models/block/engine.obj\"}",
                "assets/m/models/block/engine.obj", "v 0.25 0 0\nv 0.75 2 1.5\no tall\nf 1 2 1\n");
        FormedShapeData.Split split = (FormedShapeData.Split) FormedShapeData.load(files(files), "m", "b").get(FormedShapeData.DEFAULT);
        assertEquals("m:engine", split.multiblock());
        assertEquals(List.of(new FormedShapeData.Box(4, 0, 0, 12, 16, 16)), split.cell(0, 0, 0));
        assertEquals(List.of(new FormedShapeData.Box(4, 0, 0, 12, 16, 8)), split.cell(0, 1, 1));
        assertTrue(split.cell(1, 0, 0).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> FormedShapeData.load(files(Map.of(
                "data/m/formed_shapes/b.json", "{\"default\":{\"split\":\"m:block/engine\"}}")), "m", "b"), "multiblock is required");
    }
}
