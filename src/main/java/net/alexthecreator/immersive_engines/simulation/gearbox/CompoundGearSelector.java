package net.alexthecreator.immersive_engines.simulation.gearbox;

/** Mechanical gearbox: picks one of {@link GearboxMath#COMPOUND_RATIOS} with hysteresis and a dwell time. */
public final class CompoundGearSelector implements RatioControl {
    private int index = GearboxMath.directIndex();
    private int ticksSinceShift = GearboxMath.SHIFT_DWELL_TICKS;

    public GearboxMath.CompoundRatio current() {
        return GearboxMath.COMPOUND_RATIOS.get(index);
    }

    public int index() {
        return index;
    }

    @Override
    public double ratio() {
        return current().ratio();
    }

    @Override
    public int meshingStages() {
        return current().meshingStages();
    }

    @Override
    public boolean tick(double inputRpm, double outputRpm, double outputTorqueNm, double demand, int targetRpm, ClutchMode mode) {
        if (ticksSinceShift < GearboxMath.SHIFT_DWELL_TICKS) {
            ticksSinceShift++;
            return false;
        }
        int next = GearboxMath.selectCompoundIndex(inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, index, mode);
        if (next == index) {
            return false;
        }
        index = next;
        ticksSinceShift = 0;
        return true;
    }

    @Override
    public double saveState() {
        return index;
    }

    @Override
    public void loadState(double state) {
        int i = (int) Math.round(state);
        index = i >= 0 && i < GearboxMath.COMPOUND_RATIOS.size() ? i : GearboxMath.directIndex();
    }
}
