package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedClutchBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.network.AutomaticClutchLogic;
import net.alexthecreator.create_aeronautics_immersive_engines.network.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.network.NetworkTopology;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Configuration and switching of the automatic clutch. The engaged/disengaged state itself is the blockstate
 * (ENGAGED, source of truth for topology); this block entity stores the threshold and the time in the current state.
 * It reads the speeds the drivetrain simulated in the previous tick, so a trip takes effect one tick later.
 */
public class AutomaticClutchBlockEntity extends BlockEntity {
    public static final String MSG_STATUS = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".automatic_clutch.status";

    private int thresholdRpm = AutomaticClutchLogic.DEFAULT_THRESHOLD_RPM;
    private int ticksInState;

    public AutomaticClutchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AUTOMATIC_CLUTCH.get(), pos, state);
    }

    public int thresholdRpm() {
        return thresholdRpm;
    }

    public void serverTick() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (ticksInState < Integer.MAX_VALUE) {
            ticksInState++;
        }
        BlockState state = getBlockState();
        boolean engaged = state.getValue(HighSpeedClutchBlock.ENGAGED);
        HighSpeedNetworkManager manager = HighSpeedNetworkManager.get(serverLevel);
        double negSide = manager.speedAt(new NetworkTopology.NodeKey(worldPosition, 0));
        double posSide = engaged ? negSide : manager.speedAt(new NetworkTopology.NodeKey(worldPosition, 1));
        boolean next = AutomaticClutchLogic.nextEngaged(engaged, negSide, posSide, ticksInState, thresholdRpm);
        if (next != engaged) {
            ticksInState = 0;
            level.setBlock(worldPosition, state.setValue(HighSpeedClutchBlock.ENGAGED, next), Block.UPDATE_ALL);
            setChanged();
        }
    }

    public void cycleThreshold(boolean down) {
        thresholdRpm = AutomaticClutchLogic.cycleThreshold(thresholdRpm, down);
        setChanged();
    }

    public void sendStatus(Player player) {
        boolean engaged = getBlockState().getValue(HighSpeedClutchBlock.ENGAGED);
        player.displayClientMessage(Component.translatable(MSG_STATUS, thresholdRpm,
                Math.round(AutomaticClutchLogic.reconnectBelowRpm(thresholdRpm)),
                Component.translatable(engaged ? HighSpeedClutchBlock.MSG_ENGAGED : HighSpeedClutchBlock.MSG_DISENGAGED)), false);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("ThresholdRpm", thresholdRpm);
        tag.putInt("TicksInState", ticksInState);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("ThresholdRpm")) {
            thresholdRpm = Math.max(AutomaticClutchLogic.MIN_THRESHOLD_RPM,
                    Math.min(AutomaticClutchLogic.MAX_THRESHOLD_RPM, tag.getInt("ThresholdRpm")));
        }
        ticksInState = Math.max(0, tag.getInt("TicksInState"));
    }
}
