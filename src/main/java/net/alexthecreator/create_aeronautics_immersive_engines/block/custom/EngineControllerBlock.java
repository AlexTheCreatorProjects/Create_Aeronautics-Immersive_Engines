package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.component.IEDataComponents;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineMaintenance;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;
import java.util.Locale;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedState;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockParts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedShapes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Engine controller: anchor and interaction point of an engine multiblock. Right-click attempts to form the structure
 * (or reports its status). Removing or rotating a formed controller releases the structure.
 */
public class EngineControllerBlock extends HorizontalFacingBlock implements EntityBlock {
    public static final MapCodec<EngineControllerBlock> CODEC = simpleCodec(EngineControllerBlock::new);

    private static final String TOOLTIP = "tooltip." + CreateAeronauticsImmersiveEngines.MOD_ID + ".engine_controller.";
    private static final String TELEMETRY = "gui." + CreateAeronauticsImmersiveEngines.MOD_ID + ".engine.telemetry.";

    /** Saved engine of a broken controller ({@link IEDataComponents#ENGINE_STATE}). */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        CustomData data = stack.get(IEDataComponents.ENGINE_STATE.get());
        if (data == null) {
            tooltip.add(Component.translatable(TOOLTIP + "new").withStyle(ChatFormatting.GRAY));
            return;
        }
        CompoundTag tag = data.copyTag();
        CompoundTag e = tag.getCompound("Engine");
        CompoundTag t = tag.getCompound("Telemetry");
        double condition = e.contains("Condition") ? e.getDouble("Condition") : 1.0;
        double oil = e.contains("OilLife") ? e.getDouble("OilLife") : 1.0;
        long minutes = t.getLong("RunningTicks") / (20 * 60);
        tooltip.add(Component.translatable(TOOLTIP + "saved").withStyle(ChatFormatting.GRAY));
        stat(tooltip, TELEMETRY + "condition", Component.literal(percent(condition)),
                condition <= 0 ? ChatFormatting.RED : condition < EngineMaintenance.WORN ? ChatFormatting.GOLD : ChatFormatting.GREEN);
        stat(tooltip, TELEMETRY + "oil", Component.literal(percent(oil)),
                oil <= 0 ? ChatFormatting.RED : oil < EngineMaintenance.OIL_LOW ? ChatFormatting.GOLD : ChatFormatting.GREEN);
        stat(tooltip, TELEMETRY + "run_time", Component.translatable(TELEMETRY + "run_time.value",
                minutes / 60, String.format(Locale.ROOT, "%02d", minutes % 60)), ChatFormatting.WHITE);
        stat(tooltip, TELEMETRY + "starts", Component.literal(Integer.toString(t.getInt("Starts"))), ChatFormatting.WHITE);
        stat(tooltip, TELEMETRY + "fuel_used", Component.literal(t.getLong("FuelUsedMb") / 1000 + " L"), ChatFormatting.WHITE);
        if ("FAULTED".equals(e.getString("State"))) {
            tooltip.add(Component.translatable(TOOLTIP + "faulted").withStyle(ChatFormatting.RED));
        }
    }

    private static String percent(double fraction) {
        return String.format(Locale.ROOT, "%.1f %%", Math.max(0, fraction) * 100);
    }

    private static void stat(List<Component> tooltip, String labelKey,
                             Component value, ChatFormatting color) {
        tooltip.add(Component.translatable(TOOLTIP + "stat",
                Component.translatable(labelKey), value.copy().withStyle(color)).withStyle(ChatFormatting.GRAY));
    }

    public EngineControllerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MultiblockFormation.FORMED, FormedState.NONE));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MultiblockFormation.FORMED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EngineControllerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != IEBlockEntities.ENGINE_CONTROLLER.get()) {
            return null;
        }
        if (level.isClientSide) {
            // Client: only advances the animation crank angle from synced RPM; no simulation.
            return (lvl, pos, st, blockEntity) -> ((EngineControllerBlockEntity) blockEntity).clientTick();
        }
        return (lvl, pos, st, blockEntity) -> ((EngineControllerBlockEntity) blockEntity).serverTick();
    }

    /** Unformed: right-click tries to form the structure. Formed: right-click opens the engine GUI. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof EngineControllerBlockEntity controller) {
            if (controller.isFormed()) {
                player.openMenu(controller, pos);
            } else {
                controller.onUse(player);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && MultiblockFormation.isFormed(state)) {
            boolean removed = !newState.is(this);
            boolean rotated = !removed && newState.getValue(FACING) != state.getValue(FACING);
            if (removed || rotated) {
                if (level.getBlockEntity(pos) instanceof EngineControllerBlockEntity controller) {
                    controller.onUnformed();
                }
                // Use the OLD facing: that is the orientation the structure was formed with.
                IEMultiblocks.forController(this).ifPresent(def ->
                        MultiblockFormation.release(level, pos, state.getValue(FACING), def));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // Formed appearance: the blockstate model is this block's piece of the formed engine (see MultiblockParts).
    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        float value = MultiblockParts.shadeBrightnessOrNaN(state);
        return Float.isNaN(value) ? super.getShadeBrightness(state, level, pos) : value;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        VoxelShape shape = MultiblockParts.occlusionShapeOrNull(state);
        return shape != null ? shape : super.getOcclusionShape(state, level, pos);
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        int value = MultiblockParts.lightBlockOrDefault(state);
        return value >= 0 ? value : super.getLightBlock(state, level, pos);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return MultiblockParts.isFormed(state) || super.propagatesSkylightDown(state, level, pos);
    }

    /** Formed hitbox (outline + collision) from data/<modid>/formed_shapes/<block>.json, see FormedShapes. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = FormedShapes.shapeOrNull(state);
        return shape != null ? shape : super.getShape(state, level, pos, context);
    }
}
