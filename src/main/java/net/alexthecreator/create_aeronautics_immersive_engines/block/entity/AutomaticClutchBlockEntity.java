package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedClutchBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.menu.AutomaticClutchMenu;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.AutomaticClutchLogic;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.NetworkTopology;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Settings and switching of the automatic clutch. The engaged/disengaged state itself is the blockstate
 * (ENGAGED, source of truth for topology); this block entity stores the two speeds and the time in the current state.
 * It reads the speeds the drivetrain simulated in the previous tick, so a trip takes effect one tick later.
 */
public class AutomaticClutchBlockEntity extends BlockEntity implements MenuProvider {
    public static final String GUI_TITLE = "container." + CreateAeronauticsImmersiveEngines.MOD_ID + ".automatic_clutch";

    private int thresholdRpm = AutomaticClutchLogic.DEFAULT_THRESHOLD_RPM;
    private int reconnectRpm = AutomaticClutchLogic.DEFAULT_RECONNECT_RPM;
    private int ticksInState;
    private double lastSpeedRpm;

    public AutomaticClutchBlockEntity(BlockPos pos, BlockState state) {
        super(IEBlockEntities.AUTOMATIC_CLUTCH.get(), pos, state);
    }

    public int thresholdRpm() {
        return thresholdRpm;
    }

    public int reconnectRpm() {
        return reconnectRpm;
    }

    /** Sets the disengage speed (clamped); the re-engage speed is pulled down if needed to keep the gap. */
    public void setThresholdRpm(int rpm) {
        thresholdRpm = AutomaticClutchLogic.clampThreshold(rpm);
        reconnectRpm = AutomaticClutchLogic.clampReconnect(reconnectRpm, thresholdRpm);
        setChanged();
    }

    public void setReconnectRpm(int rpm) {
        reconnectRpm = AutomaticClutchLogic.clampReconnect(rpm, thresholdRpm);
        setChanged();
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
        lastSpeedRpm = Math.max(negSide, posSide);
        boolean next = AutomaticClutchLogic.nextEngaged(engaged, negSide, posSide, ticksInState, thresholdRpm, reconnectRpm);
        if (next != engaged) {
            ticksInState = 0;
            level.setBlock(worldPosition, state.setValue(HighSpeedClutchBlock.ENGAGED, next), Block.UPDATE_ALL);
            setChanged();
        }
    }

    // ---------------------------------------------------------------- GUI

    @Override
    public Component getDisplayName() {
        return Component.translatable(GUI_TITLE);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new AutomaticClutchMenu(containerId, playerInventory, this, menuData);
    }

    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case AutomaticClutchMenu.DATA_THRESHOLD -> thresholdRpm;
                case AutomaticClutchMenu.DATA_RECONNECT -> reconnectRpm;
                case AutomaticClutchMenu.DATA_ENGAGED -> getBlockState().getValue(HighSpeedClutchBlock.ENGAGED) ? 1 : 0;
                case AutomaticClutchMenu.DATA_SPEED -> (int) Math.min(Short.MAX_VALUE, Math.round(lastSpeedRpm));
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return AutomaticClutchMenu.DATA_COUNT;
        }
    };

    // ---------------------------------------------------------------- persistence

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("ThresholdRpm", thresholdRpm);
        tag.putInt("ReconnectRpm", reconnectRpm);
        tag.putInt("TicksInState", ticksInState);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("ThresholdRpm")) {
            thresholdRpm = AutomaticClutchLogic.clampThreshold(tag.getInt("ThresholdRpm"));
        }
        reconnectRpm = AutomaticClutchLogic.clampReconnect(
                tag.contains("ReconnectRpm") ? tag.getInt("ReconnectRpm") : (int) Math.round(thresholdRpm * 0.9), thresholdRpm);
        ticksInState = Math.max(0, tag.getInt("TicksInState"));
    }
}
