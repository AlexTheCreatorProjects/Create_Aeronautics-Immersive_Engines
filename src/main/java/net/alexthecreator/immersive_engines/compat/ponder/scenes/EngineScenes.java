package net.alexthecreator.immersive_engines.compat.ponder.scenes;

import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockDefinition;
import net.alexthecreator.immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.MultiblockPartBlock;
import net.alexthecreator.immersive_engines.block.entity.MultiblockPartBlockEntity;
import net.alexthecreator.immersive_engines.multiblock.FormedState;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public class EngineScenes {
    /**
     * Forms {@code def} like {@link MultiblockFormation#tryForm} does (Prerelease10.3): every member that is not an
     * Engine Port becomes a Multiblock Part (block entity: multiblock + offset, which picks its cell of the split model),
     * Engine Ports get FORMED and PIECE. {@code extra} are blocks shown elsewhere than their layout position (the ports
     * moved down in this scene): FORMED only.
     */
    private static void transformEngine(SceneBuilder scene, SceneBuildingUtil util, BlockPos controller, Direction facing, MultiblockDefinition def,
                                        List<BlockPos> extra) {
        FormedState formed = FormedState.of(facing);
        BlockState part = IEBlocks.MULTIBLOCK_PART.get().defaultBlockState().setValue(MultiblockPartBlock.FACING, facing);
        for (MultiblockMember member : def.members()) {
            BlockPos pos = StructureOrientation.toWorld(controller, facing, member.offset());
            scene.world().modifyBlock(pos, state -> {
                if (MultiblockFormation.becomesPart(state)) {
                    return part;
                }
                BlockState next = state.setValue(MultiblockFormation.FORMED, formed);
                return next.hasProperty(MultiblockFormation.PIECE) ? next.setValue(MultiblockFormation.PIECE, member.piece()) : next;
            }, true);
            scene.world().modifyBlockEntityNBT(util.select().position(pos), MultiblockPartBlockEntity.class, tag -> {
                tag.putString("Multiblock", def.id().toString());
                tag.putIntArray("Offset", new int[]{member.offset().getX(), member.offset().getY(), member.offset().getZ()});
            }, true);
        }
        for (BlockPos pos : extra) {
            scene.world().modifyBlock(pos, state -> state.hasProperty(MultiblockFormation.FORMED)
                    ? state.setValue(MultiblockFormation.FORMED, formed) : state, false);
        }
        scene.world().modifyBlock(controller, state -> state.setValue(MultiblockFormation.FORMED, formed), true);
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
        scene.overlay().showOutlineWithText(util.select().position(4, 1, 6), 40)
                .text("The Maintenance Hatch: change the oil and repair the engine here")
                .placeNearTarget()
                .colored(PonderPalette.GREEN);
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
        transformEngine(scene, util, new BlockPos(4, 1, 1), Direction.NORTH, IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE,
                List.of(new BlockPos(3, 2, 2), new BlockPos(3, 2, 4)));

        // Finalizing
        scene.addKeyframe();
        scene.idle(20);
        scene.markAsFinished();
    }
}
