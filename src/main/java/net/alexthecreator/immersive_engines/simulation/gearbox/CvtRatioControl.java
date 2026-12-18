package net.alexthecreator.immersive_engines.simulation.gearbox;

/** Advanced gearbox (CVT): rate-limited continuous ratio, updated every {@link GearboxMath#CVT_UPDATE_TICKS}. */
public final class CvtRatioControl implements RatioControl {
    private double ratio = 1.0;
    private int ticksSinceUpdate;

    @Override
    public double ratio() {
        return ratio;
    }

    /** A CVT always has one variator "stage" carrying the load. */
    @Override
    public int meshingStages() {
        return 1;
    }

    @Override
    public boolean tick(double inputRpm, double outputRpm, double outputTorqueNm, double demand, int targetRpm, ClutchMode mode) {
        if (++ticksSinceUpdate < GearboxMath.CVT_UPDATE_TICKS) {
            return false;
        }
        ticksSinceUpdate = 0;
        double next = GearboxMath.nextCvtRatio(ratio, inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, mode);
        if (next == ratio) {
            return false;
        }
        ratio = next;
        return true;
    }

    @Override
    public double saveState() {
        return ratio;
    }

    @Override
    public void loadState(double state) {
        ratio = state > 0 && Double.isFinite(state) ? GearboxMath.clampCvt(state) : 1.0;
    }
}
