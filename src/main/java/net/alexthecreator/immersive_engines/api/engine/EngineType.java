package net.alexthecreator.immersive_engines.api.engine;

import net.alexthecreator.immersive_engines.simulation.audio.InlineFourSynth;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockDefinition;
import net.alexthecreator.immersive_engines.simulation.engine.EngineController;
import net.alexthecreator.immersive_engines.simulation.engine.EngineDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * One engine type (Prerelease11 engine registration API): everything the mod needs to run an engine multiblock. Register
 * it with {@link EngineTypes#register} from the mod constructor (before registries fire: the engine controller block
 * entity type is built from the registered controllers). Everything here is common code; models, sounds and animations
 * are client-side and keyed by the structure id.
 *
 * @param id         the type id (also used in logs)
 * @param controller the controller block; an {@code EngineControllerBlock}, using the shared controller block entity
 * @param structure  its multiblock (layout from {@code data/<ns>/structure/multiblock/<id>.nbt}); registered with
 *                   {@link IEMultiblocks#register} by {@link EngineTypes#register} if it is not built in
 * @param portSlots  positions where an Engine Port may replace the structure's block, with their outward face
 * @param definition the engine's limits and tuning (pure Java, see {@link EngineDefinition}); e.g.
 *                   {@code starterStallTorqueNm = 0} for an engine without a starter, {@code throttleFlowRpm = 0} for one
 *                   without a throttle plate
 * @param runtime    creates the engine runtime for a controller, e.g. {@code SparkIgnitionEngineController::new}
 * @param fuel       the fluids it burns (an Engine Fuel Tank holds anything in {@code #immersive_engines:engine_fuel}, so
 *                   add the tag there too), or {@code null} for an engine that burns no fluid
 * @param output     what the engine produces, see {@link Output}
 * @param sound      the character of its live synthesized sound (pure numbers, used on the client)
 */
public record EngineType(ResourceLocation id, Supplier<? extends Block> controller, MultiblockDefinition structure,
                         List<IEMultiblocks.PortSlot> portSlots, EngineDefinition definition,
                         Function<EngineDefinition, ? extends EngineController> runtime, @Nullable TagKey<Fluid> fuel,
                         @Nullable TagKey<Fluid> preferredFuel,
                         Output output, InlineFourSynth.Voice sound, int fePerFuelUnit, int energyCapacityFe,
                         int energyMaxInputFe, @Nullable net.alexthecreator.immersive_engines.simulation.engine.ThrustModel thrust,
                         double airBoost) {

    /** What an engine produces. */
    public enum Output {
        /** Shaft power through Engine Ports in power-output mode: a member of the high-speed drivetrain. */
        SHAFT,
        /**
         * No shaft power (e.g. a future TurboFan, which turns fuel into thrust directly): not part of the drivetrain;
         * the controller steps the engine on its own every tick, its power-output ports connect to nothing.
         */
        NONE
    }

    public EngineType {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(controller, "controller");
        Objects.requireNonNull(structure, "structure");
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(runtime, "runtime");
        Objects.requireNonNull(output, "output");
        Objects.requireNonNull(sound, "sound");
        if (fePerFuelUnit < 0 || energyCapacityFe <= 0 || energyMaxInputFe <= 0) {
            throw new IllegalArgumentException("invalid energy values");
        }
        portSlots = List.copyOf(portSlots);
    }

    /**
     * Upgrades that make sense on this engine (Prerelease12.6). Insulation (quieter) and Air Cooling fit every engine;
     * no Turbocharger on an electric motor or a turbine, no Alternator on an electric motor (it has no starter to charge).
     */
    public boolean allowsUpgrade(net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrade upgrade) {
        return switch (upgrade) {
            case INSULATION, AIR_COOLING -> true;
            case TURBOCHARGER -> !isElectric() && output == Output.SHAFT;
            case ALTERNATOR -> !isElectric();
        };
    }

    /** Electric (Prerelease12.5): it runs on the energy buffer ({@link #fePerFuelUnit} FE per fuel unit) instead of fluid fuel. */
    public boolean isElectric() {
        return fePerFuelUnit > 0;
    }

    public static Builder builder(ResourceLocation id, Supplier<? extends Block> controller) {
        return new Builder(id, controller);
    }

    public boolean hasShaftOutput() {
        return output == Output.SHAFT;
    }

    /** Whether this engine burns {@code stack} (false for an engine without fuel). */
    public boolean burns(FluidStack stack) {
        TagKey<Fluid> active = activeFuel();
        return active != null && !stack.isEmpty() && stack.is(active);
    }

    /**
     * The fuel tag this engine burns now (Prerelease12.7): its preferred fuel (kerosene, heavy oil) when any loaded mod
     * puts a fluid into that tag, otherwise {@link #fuel}. Read live, so it follows data pack reloads.
     */
    public @Nullable TagKey<Fluid> activeFuel() {
        if (preferredFuel != null && net.minecraft.core.registries.BuiltInRegistries.FLUID.getTag(preferredFuel)
                .map(set -> set.size() > 0).orElse(false)) {
            return preferredFuel;
        }
        return fuel;
    }

    /** A new engine runtime for one controller. */
    public EngineController createRuntime() {
        return runtime.apply(definition);
    }

    public static final class Builder {
        private final ResourceLocation id;
        private final Supplier<? extends Block> controller;
        private MultiblockDefinition structure;
        private List<IEMultiblocks.PortSlot> portSlots = List.of();
        private EngineDefinition definition;
        private Function<EngineDefinition, ? extends EngineController> runtime;
        private @Nullable TagKey<Fluid> fuel;
        private @Nullable TagKey<Fluid> preferredFuel;
        private Output output = Output.SHAFT;
        private InlineFourSynth.Voice sound = InlineFourSynth.Voice.GASOLINE;
        private int fePerFuelUnit;
        private int energyCapacityFe = 20_000;
        private int energyMaxInputFe = 1_000;
        private @Nullable net.alexthecreator.immersive_engines.simulation.engine.ThrustModel thrust;
        private double airBoost = 0.05;

        private Builder(ResourceLocation id, Supplier<? extends Block> controller) {
            this.id = id;
            this.controller = controller;
        }

        public Builder structure(MultiblockDefinition structure, List<IEMultiblocks.PortSlot> portSlots) {
            this.structure = structure;
            this.portSlots = portSlots;
            return this;
        }

        public Builder engine(EngineDefinition definition, Function<EngineDefinition, ? extends EngineController> runtime) {
            this.definition = definition;
            this.runtime = runtime;
            return this;
        }

        public Builder fuel(@Nullable TagKey<Fluid> fuel) {
            this.fuel = fuel;
            return this;
        }

        /** Burns {@code preferred} instead of {@code fallback} once any mod fills that tag (Prerelease12.7). */
        public Builder fuel(TagKey<Fluid> preferred, TagKey<Fluid> fallback) {
            this.preferredFuel = preferred;
            this.fuel = fallback;
            return this;
        }

        public Builder output(Output output) {
            this.output = output;
            return this;
        }

        /** Sound character (default: petrol inline-four). */
        public Builder sound(InlineFourSynth.Voice sound) {
            this.sound = sound;
            return this;
        }

        /**
         * Runs on electricity (Prerelease12.5): every fuel unit the engine burns is {@code fePerUnit} FE from its energy
         * buffer (fed by Energy Input ports); no fluid fuel.
         */
        public Builder electric(int fePerUnit) {
            this.fePerFuelUnit = fePerUnit;
            return this;
        }

        /** Size of the energy buffer (starter, or an electric engine's supply) and its input rate per tick. Below 32767. */
        public Builder energyBuffer(int capacityFe, int maxInputFePerTick) {
            this.energyCapacityFe = capacityFe;
            this.energyMaxInputFe = maxInputFePerTick;
            return this;
        }

        /** A fan that makes thrust (Prerelease12.5): for {@link Output#NONE} engines on a Sable ship. */
        public Builder thrust(net.alexthecreator.immersive_engines.simulation.engine.ThrustModel thrust) {
            this.thrust = thrust;
            return this;
        }

        /**
         * Torque gain with a full supply of intake air from an Air In port (Prerelease12.7). Default 5 % (engines that
         * breathe on their own); much more for engines built around forced air (marine diesel, turbofan).
         */
        public Builder airBoost(double airBoost) {
            this.airBoost = airBoost;
            return this;
        }

        public EngineType build() {
            return new EngineType(id, controller, structure, portSlots, definition, runtime, fuel, preferredFuel, output, sound, fePerFuelUnit, energyCapacityFe, energyMaxInputFe, thrust, airBoost);
        }
    }
}
