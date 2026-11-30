package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.network.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.network.PortLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * High-Speed Gearbox: connects on all six faces, one rigid gear train. Placed like a log; its AXIS marks the
 * <b>primary</b> shaft.
 *
 * <pre>
 *   primary faces (the two along AXIS):        speed n_p,                   torque τ_p
 *   secondary faces (the four around it):      n_s = n_p × {@value #SECONDARY_RATIO},   τ_s = τ_p / {@value #SECONDARY_RATIO}
 * </pre>
 * i.e. a 2:1 reduction from primary to secondary (half speed, double torque) and a 1:2 step-up the other way.
 * Ideal and lossless: P_s = P_p. Faces of the same kind turn at the same speed. Deterministic: the ratio depends only
 * on which face is used. Safe limit {@link #SAFE_RPM} at the primary shaft.
 */
public class HighSpeedGearboxBlock extends HighSpeedAxisBlock {
    public static final MapCodec<HighSpeedGearboxBlock> CODEC = simpleCodec(HighSpeedGearboxBlock::new);
    /** Secondary face speed / primary face speed. */
    public static final double SECONDARY_RATIO = PortLayouts.GEARBOX_SECONDARY_RATIO;

    public HighSpeedGearboxBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<? extends RotatedPillarBlock> codec() {
        return CODEC;
    }

    @Override
    public NetworkTopology.Component drivetrainComponent(BlockState state, BlockPos pos) {
        return new NetworkTopology.Component(PortLayouts.gearbox(state.getValue(AXIS)), SAFE_RPM, null);
    }
}
