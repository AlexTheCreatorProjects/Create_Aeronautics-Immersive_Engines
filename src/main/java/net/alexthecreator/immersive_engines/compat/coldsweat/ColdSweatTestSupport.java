package net.alexthecreator.immersive_engines.compat.coldsweat;

import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import net.alexthecreator.immersive_engines.multiblock.HeatEmitter;
import net.minecraft.world.level.block.entity.BlockEntity;

/** GameTest helpers that touch Cold Sweat classes; call only when {@link ColdSweatCompat#isLoaded()}. */
public final class ColdSweatTestSupport {
    private ColdSweatTestSupport() {
    }

    public static double ambientC(EngineControllerBlockEntity engine) {
        return ColdSweatHooks.ambientC(engine.getLevel(), engine.getBlockPos());
    }

    /** Heat each structure block gives {@code entity} (as Cold Sweat would ask: distance block centre → entity). */
    public static List<Double> heatPerBlock(HeatEmitter engine, LivingEntity entity) {
        MultiblockHeatBlockTemp temp = new MultiblockHeatBlockTemp();
        Level level = ((BlockEntity) engine).getLevel();
        List<BlockPos> blocks = new ArrayList<>();
        blocks.add(engine.getBlockPos());
        for (MultiblockMember member : engine.heatShape().members()) {
            blocks.add(StructureOrientation.toWorld(engine.getBlockPos(), engine.facing(), member.offset()));
        }
        List<Double> heat = new ArrayList<>();
        for (BlockPos pos : blocks) {
            var state = level.getBlockState(pos);
            heat.add(temp.hasBlock(state.getBlock())
                    ? temp.getTemperature(level, entity, state, pos, Vec3.atCenterOf(pos).distanceTo(entity.position())) : 0.0);
        }
        return heat;
    }
}
