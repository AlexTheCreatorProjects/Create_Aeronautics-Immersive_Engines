package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.FacingBlock;
import net.alexthecreator.immersive_engines.compat.sable.HighSpeedLargePropellerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * A drivetrain load for GameTests: a High-Speed Large Propeller off a ship (no thrust is applied, but it absorbs
 * {@code PropellerMath.loadTorqueNm}: bearing friction plus a load that grows with the square of the speed, ≈ 8 N·m at
 * 1000 RPM, ≈ 29 N·m at 2500 RPM, ≈ 68 N·m at 4000 RPM). Its port is the back face, so it is placed with its front
 * pointing away from the drivetrain.
 */
final class TestLoad {
    private final HighSpeedLargePropellerBlockEntity propeller;

    private TestLoad(HighSpeedLargePropellerBlockEntity propeller) {
        this.propeller = propeller;
    }

    /** Places the load at {@code pos} (relative), driven from the neighbour in direction {@code input}. */
    static TestLoad place(GameTestHelper helper, BlockPos pos, Direction input) {
        helper.setBlock(pos, IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get().defaultBlockState()
                .setValue(FacingBlock.FACING, input.getOpposite()));
        return new TestLoad(helper.getBlockEntity(pos));
    }

    /** Speed of the load's input shaft, RPM. */
    double rpm() {
        return propeller.rotor().rpm();
    }

    /** Torque the load takes from the drivetrain at its current speed, N·m. */
    double torqueNm() {
        return propeller.rotor().loadTorqueNm();
    }
}
