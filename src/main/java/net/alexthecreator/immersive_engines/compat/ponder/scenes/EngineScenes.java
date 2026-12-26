package net.alexthecreator.immersive_engines.compat.ponder.scenes;

import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockDefinition;
import net.alexthecreator.immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortKind;
import net.alexthecreator.immersive_engines.block.custom.MultiblockPartBlock;
import net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.MultiblockPartBlockEntity;
import net.alexthecreator.immersive_engines.multiblock.FormedState;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import javax.annotation.Nullable;

/**
 * Ponder scenes that show how to build engines (I4, Gigantic Marine Diesel), including the visual forming step.
 */
public class EngineScenes {
    /**
     * Forms {@code def} like {@link MultiblockFormation#tryForm} does: every member that is not an
     * Engine Port becomes a Multiblock Part (block entity: multiblock + offset, which picks its cell of the split model),
     * Engine Ports get FORMED and the kind their slot gives (so the marine diesel shows
     * I4 side ports instead of full blocks). {@code extra} are ports shown elsewhere than their layout position (moved
     * in from outside in the scene): FORMED and {@code extraKind}.
     */
    private static void transformEngine(SceneBuilder scene, SceneBuildingUtil util, BlockPos controller, Direction facing, MultiblockDefinition def,
                                        List<BlockPos> extra, EnginePortKind extraKind, boolean spawnParticles) {
        FormedState formed = FormedState.of(facing);
        BlockState part = IEBlocks.MULTIBLOCK_PART.get().defaultBlockState().setValue(MultiblockPartBlock.FACING, facing);
        for (MultiblockMember member : def.members()) {
            BlockPos pos = StructureOrientation.toWorld(controller, facing, member.offset());
            setPortKind(scene, util, pos, EnginePortKind.fromPiece(member.piece())); // before the state change redraws it
            scene.world().modifyBlock(pos, state -> {
                if (MultiblockFormation.becomesPart(state)) {
                    return part;
                }
                return state.setValue(MultiblockFormation.FORMED, formed); // engine ports: kind ENGINE is the default
            }, spawnParticles);
            scene.world().modifyBlockEntityNBT(util.select().position(pos), MultiblockPartBlockEntity.class, tag -> {
                tag.putString("Multiblock", def.id().toString());
                tag.putIntArray("Offset", new int[]{member.offset().getX(), member.offset().getY(), member.offset().getZ()});
            }, true);
        }
        for (BlockPos pos : extra) {
            setPortKind(scene, util, pos, extraKind);
            scene.world().modifyBlock(pos, state -> state.hasProperty(MultiblockFormation.FORMED)
                    ? state.setValue(MultiblockFormation.FORMED, formed) : state, false);
        }
        scene.world().modifyBlock(controller, state -> state.setValue(MultiblockFormation.FORMED, formed), spawnParticles);
    }

    /** Sets an Engine Port's formed look (its block entity's kind); does nothing for other blocks. */
    private static void setPortKind(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos, EnginePortKind kind) {
        scene.world().modifyBlockEntityNBT(util.select().position(pos), EnginePortBlockEntity.class,
                tag -> tag.putString("Kind", kind.getSerializedName()), true);
    }

    /**
     * Displays a selection by building it slowly from ground up
     */
    private static void presentEngine(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos1,
                                      BlockPos pos2, int startLayer, int iterations, boolean placeKeyframes) {
        presentEngine(scene, util, pos1, pos2, startLayer, iterations, placeKeyframes, 30, Direction.DOWN);
    }

    /**
     * A more advanced version of {@link EngineScenes#presentEngine(SceneBuilder, SceneBuildingUtil, BlockPos, BlockPos, int, int, boolean)}
     */
    private static void presentEngine(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos1,
                                      BlockPos pos2, int startLayer, int iterations,
                                      boolean placeKeyframes, int idleTime, Direction direction) {
        presentEngine(scene, util, pos1, pos2, startLayer, iterations, placeKeyframes, idleTime, direction, null);
    }

    /**
     * Same, merging every layer into {@code link} (null = the base section). Used while the scene is moved
     * like a camera (see {@link #marineDiesel}): new layers then appear where that section has been moved to.
     */
    private static void presentEngine(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos1,
                                      BlockPos pos2, int startLayer, int iterations,
                                      boolean placeKeyframes, int idleTime, Direction direction,
                                      @Nullable ElementLink<WorldSectionElement> link) {
        for(int layer = startLayer; layer < (startLayer + iterations); layer++) {
            Selection selection = util.select().fromTo(pos1.atY(layer), pos2.atY(layer));
            if (link == null) {
                scene.world().showSection(selection, direction);
            } else {
                scene.world().showSectionAndMerge(selection, direction, link);
            }
            scene.idle(idleTime);
            if(placeKeyframes) {
                scene.addKeyframe();
            }
        }
    }

    public static void simple4StrokeI4Gas(final SceneBuilder scene, final SceneBuildingUtil util) {
        BlockPos enginePort1 = util.grid().at(3, 1, 2);
        BlockPos enginePort2 = util.grid().at(3, 1, 4);
        Selection enginePorts = util.select().fromTo(3, 2, 2, 3, 2, 4);

        // Setup
        scene.title("building_simple_4s_i4_gas", "Building a Simple 4-Stroke I4 Gasoline Engine");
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
        scene.overlay().showOutlineWithText(util.select().position(4, 1, 6), 60)
                .text("The Maintenance Hatch: change the oil and repair the engine here")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);
        scene.idle(70);
        scene.rotateCameraY(90f);

        // Engine assembly showcase
        scene.idle(40);
        scene.addKeyframe();

        scene.overlay().showOutline(PonderPalette.GREEN, "engineAssemblyHighlight", util.select().position(4, 1, 1), 40);
        scene.overlay().showControls(util.vector().blockSurface(new BlockPos(4, 1, 1), Direction.NORTH),
                Pointing.RIGHT, 40).rightClick();

        scene.idle(5);

        // Visual assembly
        transformEngine(scene, util, new BlockPos(4, 1, 1), Direction.NORTH, IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE,
                List.of(new BlockPos(3, 2, 2), new BlockPos(3, 2, 4)), EnginePortKind.ENGINE, true);

        // Finalizing
        scene.addKeyframe();
        scene.idle(20);
        scene.markAsFinished();
    }

    public static void marineDiesel(final SceneBuilder scene, final SceneBuildingUtil util) {
        BlockPos enginePort1 = util.grid().at(4, 1, 1);
        BlockPos enginePort2 = util.grid().at(4, 1, 4);
        BlockPos controller = util.grid().at(5, 2, 6);
        BlockPos engineCorner1 = util.grid().at(5, 1, 1);
        BlockPos engineCorner2 = util.grid().at(8, 7, 11);
        Selection engineBlock = util.select().fromTo(engineCorner1, engineCorner2);
        Selection fuelTank = util.select().fromTo(4, 1, 10, 4, 2, 11);
        Selection scaffolding = util.select().fromTo(4, 4, 1, 4, 4, 11);
        Selection staircase = util.select().fromTo(3, 1, 7, 3, 4, 11);
        Selection possiblePorts = util.select().fromTo(engineCorner1, engineCorner2.atY(1))
                .substract(util.select().fromTo(6, 1, 2, 7, 1, 10));
        Selection allPorts = util.select().position(enginePort1).add(util.select().position(enginePort2));
        Selection portsToReplace = util.select().position(5, 1, 1).add(util.select().position(5, 1, 4));

        // Setup
        scene.title("building_gigantic_marine_diesel", "Building a Gigantic Marine Diesel");
        scene.configureBasePlate(0,0, 13);
        scene.scaleSceneView(0.8f);

        scene.showBasePlate();
        scene.world().showSection(util.select().fromTo(engineCorner1, engineCorner2.atY(1)), Direction.UP);
        scene.idle(30);

        // Ports
        scene.overlay().showOutlineWithText(possiblePorts, 70)
                .text("All outer Engine Casing Blocks of the first layer can be replaced with Engine Ports")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);
        scene.idle(60);

        scene.world().hideSection(portsToReplace, Direction.WEST);
        scene.idle(15);

        ElementLink<WorldSectionElement> portLink = scene.world().makeSectionIndependent(allPorts);
        scene.world().moveSection(portLink, util.vector().of(1, 0, 0), 15);
        scene.idle(20);
        scene.addKeyframe();

        // Camera up by 4 blocks (Ponder has no camera: like Create's ElevatorScenes#elevator, everything shown so far
        // moves down as one section, and the new layers are merged into it)
        Selection shown = util.select().fromTo(0, 0, 0, 12, 0, 12)
                .add(util.select().fromTo(engineCorner1, engineCorner2.atY(1)))
                .substract(portsToReplace); // hidden, must not come back
        ElementLink<WorldSectionElement> cameraLink = scene.world().makeSectionIndependent(shown);
        scene.world().moveSection(cameraLink, util.vector().of(0, -4, 0), 20);
        scene.world().moveSection(portLink, util.vector().of(0, -4, 0), 20);
        scene.idle(20);

        // Building Main Engine Block
        scene.idle(15);
        presentEngine(scene, util, engineCorner1, engineCorner2, 2,
                engineCorner2.getY() - engineCorner1.getY(), true, 30, Direction.DOWN, cameraLink);

        // Camera back down
        scene.world().moveSection(cameraLink, util.vector().of(0, 4, 0), 20);
        scene.world().moveSection(portLink, util.vector().of(0, 4, 0), 20);
        scene.idle(20);

        // Fuel Tank
        scene.idle(15);
        scene.addKeyframe();
        scene.world().showSection(fuelTank, Direction.EAST);
        scene.idle(25);

        // Scaffolding
        scene.world().showSection(scaffolding, Direction.EAST);
        scene.idle(25);

        // Stairs
        scene.world().showSection(staircase, Direction.EAST);
        scene.idle(25);

        // Quick Spin
        scene.rotateCameraY(90f);
        scene.idle(5);
        scene.overlay().showOutlineWithText(util.select().position(controller.east(3)), 40)
                .text("Engine Maintenance Hatch")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);
        scene.idle(50);
        scene.rotateCameraY(-90f);
        scene.idle(40);

        // Assembly
        scene.overlay().showOutline(PonderPalette.GREEN, "engineAssemblyHighlight", util.select().position(controller), 40);
        scene.overlay().showControls(util.vector().blockSurface(controller, Direction.WEST),
                Pointing.LEFT, 40).rightClick();

        scene.idle(5);

        // Visual assembly
        transformEngine(scene, util, controller, Direction.WEST, IEMultiblocks.GIGANTIC_MARINE_DIESEL,
                List.of(enginePort1, enginePort2), EnginePortKind.ENGINE_FULL_CROSS, false); // front-face slots

        // Finalizing
        scene.addKeyframe();
        scene.idle(20);
        scene.markAsFinished();
    }
}
