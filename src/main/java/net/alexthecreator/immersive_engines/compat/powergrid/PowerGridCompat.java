package net.alexthecreator.immersive_engines.compat.powergrid;

import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.config.IEConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Optional Create: Power Grid integration (verified against Power Grid 0.6.2 for NeoForge 1.21.1, Modrinth version
 * {@code jCkPHjmP}, sources of branch {@code architectury-1.21.1/dev}).
 *
 * <p><b>This class references no Power Grid class</b> (it is loaded with or without Power Grid). Two ways in:
 * <ol>
 *   <li><b>Direct wiring (Prerelease3.1):</b> with Power Grid the Engine Port block entity type creates
 *       {@link ElectricEnginePortBlockEntity} (through {@link #newEnginePort} → {@code PowerGridBlockEntityFactory}, so that class
 *       and its Power Grid interfaces load only when Power Grid is present): two light-wire terminals on the outer face
 *       of a formed port in energy mode, a 12 V starter circuit ({@code simulation/electric/StarterCircuit}) and Power
 *       Grid's thermal behaviour.</li>
 *   <li><b>Device Connector</b> (no own code):</li>
 * </ol>
 * Power Grid's own Device Connector already bridges its electrical network to
 * any block offering a receiving {@code Capabilities.EnergyStorage.BLOCK} on the face it is placed against
 * ({@code DeviceConnectorBlock#canSurvive} → {@code DeviceConnectorBlockImpl.hasEnergyStorage(level, neighbour,
 * facing.getOpposite())} + {@code canReceive()}, and the neighbour's collision shape must cover a 4×4 px bar on that
 * face). Its {@code BridgeElectricBehaviour} acts as a resistor between its two terminals whose resistance follows the
 * FE the neighbour still accepts, and pushes the converted energy with {@code receiveEnergy} every tick (it also needs
 * the neighbour to have a block entity — the Engine Port has one). The Engine Port in ENERGY_INPUT mode and the engine
 * controller already offer that capability, so the connector works with them as they are.
 *
 * <p>This class only adds the config rule {@code powerGrid.allowPlainFe} (default false): while Power Grid is installed,
 * engine FE inputs answer only towards a Device Connector, so ordinary FE cables cannot start engines. The check is by
 * block id; while a connector is being placed its position is still empty, so empty/replaceable neighbours are allowed
 * too (the connector checks {@code canSurvive} before it exists).
 */
public final class PowerGridCompat {
    public static final String MOD_ID = "powergrid";
    public static final ResourceLocation DEVICE_CONNECTOR = ResourceLocation.fromNamespaceAndPath(MOD_ID, "device_connector");

    private static Boolean loaded;

    private PowerGridCompat() {
    }

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
        }
        return loaded;
    }

    /** Called only when {@link #isLoaded()}: the wireable port. Indirect so no Power Grid type is verified here. */
    public static net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity newEnginePort(BlockPos pos, BlockState state) {
        return PowerGridBlockEntityFactory.enginePort(pos, state);
    }

    /** Called only when {@link #isLoaded()} (the alternator is only registered then). */
    public static com.simibubi.create.foundation.blockEntity.SmartBlockEntity newAlternator(BlockPos pos, BlockState state) {
        return PowerGridBlockEntityFactory.alternator(pos, state);
    }

    public static boolean isDeviceConnector(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(DEVICE_CONNECTOR);
    }

    /**
     * Whether an engine FE input at {@code pos} may answer a capability query from {@code side}. Always true without
     * Power Grid or with {@code allowPlainFe}; otherwise only towards this mod's Creative Energy Source (creative testing
     * block). Since Prerelease3.2 that also refuses Power Grid's Device Connector: it would charge at Power Grid's FE
     * rate (10 FE per watt-tick, a full buffer in about a second), bypassing the balanced 12 V circuit of the directly
     * wired port. A null side (no neighbour) is refused.
     */
    public static boolean mayOfferEnergy(@Nullable Level level, BlockPos pos, @Nullable Direction side) {
        if (level == null || !isLoaded() || IEConfig.powerGridAllowsPlainFe()) {
            return true;
        }
        if (side == null) {
            return false;
        }
        BlockState neighbour = level.getBlockState(pos.relative(side));
        return neighbour.is(IEBlocks.CREATIVE_ENERGY_SOURCE.get());
    }
}
