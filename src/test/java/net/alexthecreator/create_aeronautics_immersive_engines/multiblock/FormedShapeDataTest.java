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

    @Test
    void noFileMeansNoFormedShape() {
        assertTrue(FormedShapeData.load(files(Map.of()), "m", "block").isEmpty());
    }

    @Test
    void boxesDefaultAndPiecesAreReadAndClampedToTheBlock() {
        Map<Integer, List<FormedShapeData.Box>> data = FormedShapeData.load(files(Map.of(
                "data/m/formed_shapes/b.json",
                "{\"default\":{\"boxes\":[[1,-2,0,15,20,16]]},\"pieces\":{\"1\":{\"boxes\":[[0,0,0,16,8,16],[4,8,4,12,16,12]]}}}")),
                "m", "b");
        assertEquals(List.of(new FormedShapeData.Box(1, 0, 0, 15, 16, 16)), data.get(FormedShapeData.DEFAULT));
        assertEquals(2, data.get(1).size());
    }

    @Test
    void modelShapeTakesElementsAndFollowsParents() {
        Map<String, String> files = Map.of(
                "data/m/formed_shapes/b.json", "{\"default\":{\"model\":\"m:block/child\"}}",
                "assets/m/models/block/child.json", "{\"parent\":\"m:block/base\",\"textures\":{}}",
                "assets/m/models/block/base.json",
                "{\"parent\":\"minecraft:block/block\",\"elements\":[{\"from\":[3,-2,1],\"to\":[13,16,15]},{\"from\":[20,0,0],\"to\":[30,1,1]}]}");
        List<FormedShapeData.Box> boxes = FormedShapeData.load(files(files), "m", "b").get(FormedShapeData.DEFAULT);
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
                Map<Integer, List<FormedShapeData.Box>> data =
                        FormedShapeData.load(FormedShapeData.classpath(), "create_aeronautics_immersive_engines", block);
                assertFalse(data.isEmpty(), block);
                data.values().forEach(boxes -> assertFalse(boxes.isEmpty(), block));
            }
        }
    }
}
