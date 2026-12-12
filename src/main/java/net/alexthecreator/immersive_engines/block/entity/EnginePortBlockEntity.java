package net.alexthecreator.immersive_engines.block.entity;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;

/**
 * Engine Port block entity: holds no data of its own. It exists because Create's fluid pipes only connect to (and
 * pumps only push into) positions that have a block entity ({@code FluidPropagator.hasFluidCapability} in Create
 * 6.0.10); the port's fluid/energy handlers are still the block capabilities in {@link IECapabilities}.
 *
 * <p>A Create {@link SmartBlockEntity} (Create is required) with no behaviours, so that with Create: Power Grid
 * installed the block entity type creates {@code compat/powergrid/ElectricEnginePortBlockEntity} instead, which adds
 * Power Grid's electric and thermal behaviours (wire terminals for the 12 V starter circuit). It only ticks then.
 *
 * <p>Prerelease7: Create goggles show the port's mode and sub-mode (from the blockstate), or for a Radiator port its
 * role and the radiator's tank behind it.
 */
public class EnginePortBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    public EnginePortBlockEntity(BlockPos pos, BlockState state) {
        this(IEBlockEntities.ENGINE_PORT.get(), pos, state);
    }

    protected EnginePortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        BlockState state = getBlockState();
        GoggleLines.title(tooltip, state.getBlock().getName());
        if (!MultiblockFormation.isFormed(state)) {
            GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "port.not_formed"), ChatFormatting.GRAY);
            return true;
        }
        int piece = state.getValue(MultiblockFormation.PIECE);
        if (piece == EnginePortBlock.PIECE_GEARBOX_INPUT || piece == EnginePortBlock.PIECE_GEARBOX_OUTPUT) {
            GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "port.gearbox"), ChatFormatting.GRAY);
            return true;
        }
        if (piece == EnginePortBlock.PIECE_RADIATOR) {
            addRadiatorLines(tooltip, state);
            return true;
        }
        EnginePortMode mode = state.getValue(EnginePortBlock.MODE);
        String group = mode.group().name().toLowerCase(Locale.ROOT);
        GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "port.mode",
                Component.translatable(GoggleLines.KEY + "port.group." + group)), ChatFormatting.GOLD);
        if (mode.group().hasSubModes()) {
            GoggleLines.line(tooltip, 2, Component.translatable(GoggleLines.KEY + "port.submode." + mode.getSerializedName()),
                    ChatFormatting.YELLOW);
        }
        return true;
    }

    private void addRadiatorLines(List<Component> tooltip, BlockState state) {
        if (level != null
                && MultiblockFormation.findOwner(level, worldPosition, state, null) instanceof MultiblockFormation.OwnerLookup.Found found
                && found.controller() instanceof RadiatorControllerBlockEntity radiator) {
            RadiatorControllerBlockEntity.PortRole role = radiator.portRole(worldPosition);
            if (role != RadiatorControllerBlockEntity.PortRole.NONE) {
                boolean input = role == RadiatorControllerBlockEntity.PortRole.INPUT;
                GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + (input ? "port.radiator_in" : "port.radiator_out")),
                        input ? ChatFormatting.GOLD : ChatFormatting.AQUA);
                radiator.addTankLine(tooltip, role);
                return;
            }
        }
        GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "port.radiator"), ChatFormatting.GRAY);
    }
}
