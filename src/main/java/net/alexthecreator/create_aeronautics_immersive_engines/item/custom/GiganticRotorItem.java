package net.alexthecreator.create_aeronautics_immersive_engines.item.custom;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.GiganticRotor;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerMath;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A rotor for the Gigantic Propeller (put into the controller's rotor slot). Its durability is the blade fatigue:
 * 0 damage = new, {@link #MAX_DAMAGE} = shattered. The rotor keeps its fatigue when taken out.
 */
public class GiganticRotorItem extends Item {
    public static final int MAX_DAMAGE = 1000;

    private final GiganticRotor rotor;

    public GiganticRotorItem(Properties properties, GiganticRotor rotor) {
        super(properties.durability(MAX_DAMAGE));
        this.rotor = rotor;
    }

    public GiganticRotor rotor() {
        return rotor;
    }

    /** Blade fatigue stored in a rotor stack (0 = new, {@link PropellerMath#FATIGUE_LIMIT} = broken). */
    public static double fatigueOf(ItemStack stack) {
        return PropellerMath.FATIGUE_LIMIT * stack.getDamageValue() / (double) MAX_DAMAGE;
    }

    /** Item damage for a fatigue value (rounded down, so a rotor never looks more damaged than it is). */
    public static int damageFor(double fatigue) {
        return (int) Math.max(0, Math.min(MAX_DAMAGE - 1, Math.floor(fatigue / PropellerMath.FATIGUE_LIMIT * MAX_DAMAGE)));
    }

    /** Translation key of the rotor's item name. */
    public static String descriptionKey(GiganticRotor rotor) {
        return "item." + CreateAeronauticsImmersiveEngines.MOD_ID + ".gigantic_rotor_" + rotor.radiusBlocks();
    }

    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }
}
