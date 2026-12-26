package net.alexthecreator.immersive_engines.compat.ponder.scenes;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlock;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.custom.HorizontalFacingBlock;
import net.alexthecreator.immersive_engines.compat.ponder.IEPonderInstructions;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Ponder scenes that show how to use a built engine: Engine Port modes, fuel, energy and redstone.
 */
public class OperationScenes {
    private static void cyclePorts(SceneBuilder scene, BlockPos pos) {
        scene.world().modifyBlock(pos, blockState ->
                blockState.setValue(EnginePortBlock.MODE, blockState.getValue(EnginePortBlock.MODE).next()),
                false);
    }
    private static void cyclePorts(SceneBuilder scene, BlockPos pos, int iterations, int delay) {
        for (int i = 0; i < iterations; i++){
            cyclePorts(scene, pos);
            if(delay > 0){
                scene.idle(delay);
            }
        }
    }
    private static void cyclePortWithVisuals(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos,
                                             int controlsTime, int outlineTime, int idleTime) {
        scene.overlay().showOutline(PonderPalette.GREEN, "cycle_port_visuals", util.select().position(pos), outlineTime);
        scene.overlay().showControls(util.vector().blockSurface(pos, Direction.UP), Pointing.DOWN, controlsTime)
                .rightClick();

        scene.idle(idleTime);

        cyclePorts(scene, pos);
    }
    private static void cyclePortWithVisuals(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos,
                                             int controlsTime, int outlineTime, int idleTime,
                                             int iterations, int delay) {
        scene.overlay().showOutline(PonderPalette.GREEN, "cycle_port_visuals", util.select().position(pos), outlineTime);
        scene.overlay().showControls(util.vector().blockSurface(pos, Direction.UP), Pointing.DOWN, controlsTime)
                .rightClick();

        scene.idle(idleTime);

        cyclePorts(scene, pos, iterations, delay);
    }





    /* ====== Scenes ====== */

    public static void portsUsage(final SceneBuilder scene, final SceneBuildingUtil util) {
        CreateSceneBuilder builder = new CreateSceneBuilder(scene);

        Selection port1 = util.select().position(6, 1, 2);
        Selection port2 = util.select().position(6, 1, 4);
        BlockPos lever = util.grid().at(5, 1, 2);
        BlockPos port1BP = util.grid().at(6, 1, 2);
        BlockPos port2BP = util.grid().at(6, 1, 4);
        Selection nixieTube = util.select().position(5, 2, 4);
        BlockPos nixieTubeBP = util.grid().at(5, 1, 4);

        Selection shafts = util.select().position(0, 0, 2)
                .add(util.select().fromTo(0, 1, 1, 4, 1, 1))
                        .add(util.select().position(4, 1, 2));


        // Setup
        scene.title("using_engine_ports", "Using Engine Ports");
        scene.configureBasePlate(1, 0, 9);

        scene.showBasePlate();
        scene.world().showSection(util.select().fromTo(6, 1, 1, 8, 3, 6), Direction.UP);

        scene.idle(20);
        scene.addKeyframe();


        // Port Output Mode
        scene.overlay().showOutlineWithText(port2, 50)
                .text("By default, Engine Ports output the engine's power")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);

        scene.idle(60);

        scene.world().showSection(util.select().position(5, 1, 4), Direction.DOWN);
        scene.idle(5);
        for(int y = 1; y < 4; y++) {
            scene.world().showSection(util.select().position(4, y, 4), Direction.DOWN);
            scene.idle(5);
        }

        scene.idle(10);

        IEPonderInstructions.setDrivetrainSpeed(scene, util.select().position(4, 3, 4), 300);

        scene.idle(40);

        scene.world().hideSection(util.select().fromTo(4, 1, 4, 5, 3, 4)
                .substract(util.select().position(5, 2, 4)), Direction.UP);

        scene.idle(20);
        scene.addKeyframe();


        // Configure Port Modes
        scene.overlay().showOutlineWithText(port2, 45)
                .text("Right-click an Engine Port to choose its mode")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);

        scene.idle(30);


        // Fuel input
        cyclePortWithVisuals(scene, util, port1BP, 30, 40, 30);

        scene.idle(5);

        scene.overlay().showOutlineWithText(port1, 50)
                .text("In this mode, the port accepts fuel")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);

        scene.idle(30);

        for(int x = 5; x > 2; x--) {
            scene.world().showSection(util.select().position(x, 1, 2), Direction.DOWN);
            scene.idle(5);
        }
        for(int x = 4; x > 0; x--) {
            scene.world().showSection(util.select().position(x, 1, 1), Direction.DOWN);
            scene.idle(5);
        }
        scene.world().showSection(util.select().fromTo(0, 0, 1, 0, 1, 2), Direction.EAST);
        scene.idle(20);

        builder.world().setKineticSpeed(shafts, 32);

        scene.idle(40);

        scene.world().hideSection(util.select().fromTo(1, 1, 1, 5, 1 ,2), Direction.UP);
        scene.world().hideSection(util.select().fromTo(0, 0, 1, 0, 1 ,2), Direction.WEST);

        scene.idle(20);
        scene.addKeyframe();


        // Starter Energy
        cyclePortWithVisuals(scene, util, port2BP, 20, 20, 20, 2, 0);
        scene.idle(15);

        scene.overlay().showText(50)
                .text("In this mode, the port accepts energy to start the engine")
                .placeNearTarget()
                .colored(PonderPalette.GREEN)
                .pointAt(util.vector().blockSurface(port2BP, Direction.UP));
        scene.idle(60);

        scene.overlay().showText(55)
                .text("With Create: Power Grid installed, connect it with wires instead")
                .colored(PonderPalette.GREEN)
                .independent();
        scene.idle(60);
        scene.addKeyframe();


        // Redstone Control
        cyclePortWithVisuals(scene, util, port1BP, 20, 20, 20, 2, 0);
        scene.idle(10);
        scene.world().setBlock(util.grid().at(5, 1, 2), AllBlocks.ANALOG_LEVER.getDefaultState().setValue(AnalogLeverBlock.FACE, AttachFace.FLOOR), false);
        scene.world().showSection(util.select().position(lever), Direction.NORTH);
        scene.idle(20); //.setValue(AnalogLeverBlock.FACING, Direction.NORTH)

        scene.overlay().showOutlineWithText(port1, 50)
                .text("Now the engine can be controlled with Redstone")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);
        scene.idle(30);
        for (int i = 0; i < 7; i++) {
            scene.idle(2);
            final int leverState = i + 1;
            scene.world().modifyBlockEntityNBT(util.select().position(lever), AnalogLeverBlockEntity.class,
                    nbt -> nbt.putInt("State", leverState));
        }
        scene.idle(40);
        scene.overlay().showControls(util.vector().blockSurface(port1BP, Direction.UP), Pointing.DOWN, 60)
                        .rightClick().whileSneaking();
        scene.idle(15);
        scene.overlay().showOutlineWithText(port1, 50)
                .text("Sneak and right-click to choose what the signal controls")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);
        scene.idle(55);
        scene.world().hideSection(util.select().position(lever), Direction.UP);
        scene.idle(20);
        scene.addKeyframe();


        // Redstone Output
        cyclePortWithVisuals(scene, util, port2BP, 20, 20, 20, 2, 0);
        scene.idle(10);
        scene.overlay().showOutlineWithText(port2, 60)
                .text("In this mode, the port outputs a Redstone signal")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);
        scene.idle(65);
        scene.rotateCameraY(-30f);
        scene.idle(20);
        scene.world().moveSection(scene.world().makeSectionIndependent(nixieTube),
                util.vector().of(0, -1, 0), 15);
        scene.idle(15);
        scene.overlay().showText(30)
                .text("Engine stopped")
                .pointAt(util.vector().blockSurface(nixieTubeBP, Direction.UP))
                .placeNearTarget()
                .colored(PonderPalette.GREEN);
        scene.idle(45);
        scene.world().modifyBlockEntityNBT(nixieTube, NixieTubeBlockEntity.class, nbt ->
                nbt.putInt("RedstoneStrength", 15));
        scene.overlay().showText(30)
                .text("Engine running")
                .pointAt(util.vector().blockSurface(nixieTubeBP, Direction.UP))
                .placeNearTarget()
                .colored(PonderPalette.GREEN);
        scene.idle(45);
        scene.rotateCameraY(30f);
        scene.idle(20);
        scene.overlay().showOutlineWithText(port2, 60)
                .text("Sneak and right-click to choose what the signal shows")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);



        // Finalizing
        scene.addKeyframe();
        scene.idle(60);
        scene.markAsFinished();
    }
}
