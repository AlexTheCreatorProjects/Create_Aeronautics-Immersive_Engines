package net.alexthecreator.immersive_engines.block.custom;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * What an Engine Port does (blockstate {@code mode}). Ports only act while their engine is formed.
 * Modes are grouped: right-click cycles the {@link Group} (power → fuel → energy → redstone control → redstone output
 * → external cooling),
 * sneak + right-click cycles the sub-mode inside the cooling and the two redstone groups. The serialized names are blockstate values;
 * never rename them (saved worlds).
 */
public enum EnginePortMode implements StringRepresentable {
    /** Crankshaft output to the high-speed drivetrain through the port's outer face. */
    POWER_OUTPUT(Group.POWER),
    /** Gasoline input (fluid capability) into the engine's fuel tank, e.g. from pipes. */
    FUEL_INPUT(Group.FUEL),
    /** FE input (energy capability) into the engine controller's starter buffer. */
    ENERGY_INPUT(Group.ENERGY),
    /** External cooling (Prerelease6): hot coolant leaves the engine here (drain only), e.g. pumped to a Radiator. */
    COOLANT_HOT_OUT(Group.COOLANT),
    /** External cooling: cold coolant enters the engine here (fill only). */
    COOLANT_COLD_IN(Group.COOLANT),
    /** Redstone on the outer face: rising edge = start, falling edge = stop. */
    REDSTONE_START_STOP(Group.REDSTONE_CONTROL),
    /** Redstone on the outer face sets the throttle: signal / 15 (level-based). */
    REDSTONE_THROTTLE(Group.REDSTONE_CONTROL),
    /** Emits 15 while the engine is RUNNING, else 0. */
    REDSTONE_OUTPUT_RUNNING(Group.REDSTONE_OUTPUT),
    /** Emits ceil(15 · RPM / redline); 0 when stopped. */
    REDSTONE_OUTPUT_RPM(Group.REDSTONE_OUTPUT),
    /** Emits ceil(15 · shaft load torque / peak torque); 0 when unloaded or driven. */
    REDSTONE_OUTPUT_LOAD(Group.REDSTONE_OUTPUT),
    /** Emits ceil(15 · (T − 20 °C) / (overheat − 20 °C)), so 15 = overheat. */
    REDSTONE_OUTPUT_TEMPERATURE(Group.REDSTONE_OUTPUT),
    /** Emits like a comparator on a container: 0 empty, 1..15 by fuel fill. */
    REDSTONE_OUTPUT_FUEL(Group.REDSTONE_OUTPUT),
    /** Prerelease12.7: intake air from another mod (#immersive_engines:intake_air) in (fill only): more power. */
    AIR_INPUT(Group.AIR),
    /** Prerelease12.7: the engine's exhaust gas (first fluid of #immersive_engines:exhaust) out (drain only). */
    EXHAUST_OUTPUT(Group.AIR);

    public enum Group {
        // External cooling last (Prerelease7), so the cycle the Ponder scenes show stays the same. Air last (Prerelease12.7).
        POWER, FUEL, ENERGY, REDSTONE_CONTROL, REDSTONE_OUTPUT, COOLANT, AIR;

        public boolean hasSubModes() {
            return this == COOLANT || this == REDSTONE_CONTROL || this == REDSTONE_OUTPUT || this == AIR;
        }

        /** Whether the group is offered (Prerelease12.7): air and exhaust only when some mod has such a fluid. */
        public boolean isAvailable() {
            return this != AIR || net.alexthecreator.immersive_engines.util.IETags.Fluids.hasAny(net.alexthecreator.immersive_engines.util.IETags.Fluids.INTAKE_AIR)
                    || net.alexthecreator.immersive_engines.util.IETags.Fluids.hasAny(net.alexthecreator.immersive_engines.util.IETags.Fluids.EXHAUST);
        }
    }

    private final Group group;

    EnginePortMode(Group group) {
        this.group = group;
    }

    public Group group() {
        return group;
    }

    public boolean isRedstoneOutput() {
        return group == Group.REDSTONE_OUTPUT;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** First mode of the next group (right-click). */
    public EnginePortMode next() {
        Group[] groups = Group.values();
        Group nextGroup = groups[(group.ordinal() + 1) % groups.length];
        for (int i = 2; !nextGroup.isAvailable() && i <= groups.length; i++) {
            nextGroup = groups[(group.ordinal() + i) % groups.length];
        }
        for (EnginePortMode mode : values()) {
            if (mode.group == nextGroup) {
                return mode;
            }
        }
        throw new IllegalStateException("empty group " + nextGroup);
    }

    /** Next mode within the same group (sneak + right-click); itself for groups without sub-modes. */
    public EnginePortMode nextInGroup() {
        EnginePortMode[] values = values();
        for (int i = 1; i <= values.length; i++) {
            EnginePortMode candidate = values[(ordinal() + i) % values.length];
            if (candidate.group == group) {
                return candidate;
            }
        }
        return this;
    }
}
