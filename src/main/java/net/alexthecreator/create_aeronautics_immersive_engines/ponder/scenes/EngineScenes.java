package net.alexthecreator.create_aeronautics_immersive_engines.ponder.scenes;

import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EngineCasingBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedState;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public class EngineScenes {
    public static void simple4StrokeI4Gas(final SceneBuilder scene, final SceneBuildingUtil util) {
        BlockPos enginePort1 = util.grid().at(3, 1, 2);
        BlockPos enginePort2 = util.grid().at(3, 1, 4);
        Selection enginePorts = util.select().fromTo(3, 2, 2, 3, 2, 4);

        // Setup
        scene.title("building_simple_4s_i4_gas", "Building a Simple 4 Stroke I4 Gasoline Engine");
        scene.configureBasePlate(0,0, 9);

        scene.showBasePlate();
        scene.world().showSection(util.select().layer(1), Direction.UP);

        // Port functionality showcase
        Selection possiblePorts = util.select().fromTo(3, 1, 2, 3, 1, 5)
                .add(util.select().fromTo(5, 1, 2, 5, 1, 5));
        scene.idle(30);
        scene.addKeyframe();
        scene.overlay().showOutlineWithText(possiblePorts, 50)
                .text("Some Engine Casings can be replaced with Engine Ports")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);

        scene.idle(20);

        // Port exchange
        scene.world().hideSection(util.select().position(enginePort1), Direction.WEST);
        scene.world().hideSection(util.select().position(enginePort2), Direction.WEST);
        scene.idle(15);
        scene.world().moveSection(scene.world().makeSectionIndependent(util.select().fromTo(3, 2, 2, 3, 2, 4)),
                util.vector().of(0, -1, 0), 15);

        // Show layer 2
        scene.idle(50);
        scene.addKeyframe();
        scene.world().showSection(util.select().layer(2).substract(enginePorts), Direction.DOWN);

        // Show layer 3
        scene.idle(30);
        scene.addKeyframe();
        scene.world().showSection(util.select().layer(3), Direction.DOWN);

        // Spin
        scene.idle(20);
        scene.rotateCameraY(-90f);
        scene.idle(50);
        scene.rotateCameraY(90f);

        // Engine assembly showcase
        scene.idle(40);
        scene.addKeyframe();

        scene.overlay().showOutline(PonderPalette.GREEN, "engineAssemblyHighlight", util.select().position(4, 1, 1), 40);
        scene.overlay().showControls(util.vector().blockSurface(new BlockPos(4, 1, 1), Direction.NORTH),
                Pointing.RIGHT, 40).rightClick();

        scene.idle(5);

        // Visual assembly
        scene.world().modifyBlocks(util.select().fromTo(3, 1, 1, 5, 3, 5),
                blockState -> blockState.setValue(MultiblockFormation.FORMED, FormedState.NORTH), true);
        scene.world().modifyBlock(new BlockPos(4, 1, 6),
                blockState -> blockState.setValue(MultiblockFormation.FORMED, FormedState.NORTH), true);
        scene.world().modifyBlocks(util.select().fromTo(4, 1, 2, 4, 1, 5),
                blockState -> blockState.setValue(MultiblockFormation.PIECE, EngineCasingBlock.PIECE_LOWER), false);

        // Finalizing
        scene.idle(20);
        scene.addKeyframe();
        scene.markAsFinished();
    }
}
