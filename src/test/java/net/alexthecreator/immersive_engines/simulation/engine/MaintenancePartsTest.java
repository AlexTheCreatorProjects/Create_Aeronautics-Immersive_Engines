package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineUnits;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Individually worn parts, exhaust deposits and intake air. */
class MaintenancePartsTest {
    private static final EngineDefinition I4 = EngineDefinitions.GASOLINE_I4;
    private static final double DT = EngineUnits.SECONDS_PER_TICK;

    private static void parts(EngineMaintenance m, int seconds, double rpm, double load, double temp, boolean firing, boolean cranking) {
        for (int i = 0; i < seconds * 20; i++) {
            m.updateParts(DT, rpm, load, temp, I4, 1.0, true, firing, cranking);
        }
    }

    @Test
    void coolingWearsFastOnlyCloseToOverheating() {
        EngineMaintenance normal = new EngineMaintenance();
        parts(normal, 60, I4.peakTorqueRpm(), 0.8, 90, true, false);
        EngineMaintenance hot = new EngineMaintenance();
        parts(hot, 60, I4.peakTorqueRpm(), 0.8, I4.overheatC() - 1, true, false);
        assertTrue(normal.part(EnginePart.COOLING) > 0.999, "normal " + normal.part(EnginePart.COOLING));
        assertTrue(hot.part(EnginePart.COOLING) < 0.98, "near overheat " + hot.part(EnginePart.COOLING));
        assertTrue(hot.coolingFactor() == 1.0, "still full cooling above 50 %");
    }

    @Test
    void idlingSootsUpAndHardRunningBurnsItOff() {
        EngineMaintenance m = new EngineMaintenance();
        parts(m, 20 * 60, I4.idleRpm(), 0.1, 90, true, false);
        double sooted = m.deposits();
        assertTrue(sooted > 0.4, "20 min of idling: " + sooted);
        assertTrue(m.fuelTorqueFactor() < 1 && m.fuelUseFactor() > 1, "costs torque and fuel");
        parts(m, 60, I4.peakTorqueRpm(), 0.9, 90, true, false);
        assertTrue(m.deposits() < sooted - 0.5 || m.deposits() == 0, "1 min hard: " + m.deposits());
        double cleaned = m.deposits();
        parts(m, 60, I4.peakTorqueRpm() * 0.8, 0.5, 90, true, false);
        assertEquals(cleaned, m.deposits(), 1e-9, "medium running neither soots nor cleans");
    }

    @Test
    void crankingWearsTheStarter() {
        EngineMaintenance m = new EngineMaintenance();
        parts(m, 30, 200, 0, 20, false, true);
        assertEquals(1 - 30 * EngineMaintenance.STARTER_WEAR_PER_SECOND, m.part(EnginePart.STARTER), 1e-6);
        assertEquals(1.0, m.starterFactor(), 1e-9, "full torque above 50 %");
    }

    @Test
    void aKitRepairsOnePartAndTheHatchPicksTheWorst() {
        SparkIgnitionEngineController e = new SparkIgnitionEngineController(I4);
        e.maintenance().restoreParts(0.9, 0.4, 0.7, 0);
        assertEquals(EnginePart.FUEL_SYSTEM, e.mostWornPart());
        assertEquals(EngineController.ServiceResult.DONE, e.repair(EnginePart.COOLING, 0.25));
        assertEquals(1.0, e.maintenance().part(EnginePart.COOLING), 1e-9);
        assertEquals(0.4, e.maintenance().part(EnginePart.FUEL_SYSTEM), 1e-9, "other parts untouched");
        assertEquals(EngineController.ServiceResult.DONE, e.repair(0.25));
        assertEquals(0.65, e.maintenance().part(EnginePart.FUEL_SYSTEM), 1e-9, "hatch kit: the worst part");
        assertEquals(EngineController.ServiceResult.NOT_NEEDED, e.repair(EnginePart.COOLING, 0.25));
    }

    @Test
    void anElectricMotorHasNoFuelSystemStarterOrDeposits() {
        ElectricMotorController e = new ElectricMotorController(EngineDefinitions.ELECTRIC_MOTOR);
        assertFalse(e.hasPart(EnginePart.FUEL_SYSTEM));
        assertFalse(e.hasPart(EnginePart.STARTER));
        assertFalse(e.hasDeposits());
        assertTrue(e.hasPart(EnginePart.COOLING));
        assertEquals(EngineController.ServiceResult.NOT_NEEDED, e.repair(EnginePart.STARTER, 0.25));
    }

    @Test
    void intakeAirGivesMoreTorqueOnlyWhenSupplied() {
        double without = loadedSpeed(false);
        double with = loadedSpeed(true);
        System.out.println("air: " + without + " RPM without, " + with + " RPM with a full air supply");
        assertTrue(with > without + 100, "air boost: " + without + " -> " + with);
    }

    /** I4 at full throttle against a propeller-like load, 35 % air boost, with or without air; returns the settled speed. */
    private static double loadedSpeed(boolean air) {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(1_000_000, 1_000_000) {
            @Override
            public double supplyIntakeAir(double demandMb) {
                return air ? 1 : 0;
            }
        };
        SparkIgnitionEngineController e = new SparkIgnitionEngineController(I4);
        e.setAirBoost(0.35);
        e.requestStart(env);
        for (int i = 0; i < 200; i++) {
            e.tick(env);
        }
        e.setThrottle(1);
        for (int i = 0; i < 600; i++) {
            double x = e.rpm() / I4.peakTorqueRpm();
            e.setLoadTorqueNm(I4.peakTorqueNm() * 0.9 * x * x); // propeller-like load: settles where torque meets it
            e.tick(env);
        }
        return e.rpm();
    }
}
