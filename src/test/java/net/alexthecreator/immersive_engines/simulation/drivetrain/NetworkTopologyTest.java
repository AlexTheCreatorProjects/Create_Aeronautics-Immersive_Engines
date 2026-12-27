package net.alexthecreator.immersive_engines.simulation.drivetrain;

import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainComponent;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainNode;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainPort;
import net.alexthecreator.immersive_engines.api.drivetrain.NetworkStatus;
import net.alexthecreator.immersive_engines.api.drivetrain.PortLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.ArrayList;

class NetworkTopologyTest {
    /** Map-backed world. Positions in {@code unloaded} are unreadable. */
    static final class FakeView implements NetworkTopology.View {
        final Map<BlockPos, DrivetrainComponent> blocks = new HashMap<>();
        final Set<BlockPos> unloaded = new HashSet<>();

        @Override
        public boolean isLoaded(BlockPos pos) {
            return !unloaded.contains(pos);
        }

        @Override
        public DrivetrainComponent componentAt(BlockPos pos) {
            return blocks.get(pos);
        }

        FakeView shaft(int x, int y, int z, Direction.Axis axis) {
            blocks.put(new BlockPos(x, y, z), new DrivetrainComponent(PortLayouts.axial(axis, 0, 0), 10_000, null));
            return this;
        }

        FakeView clutch(int x, int y, int z, Direction.Axis axis, boolean engaged) {
            blocks.put(new BlockPos(x, y, z), new DrivetrainComponent(PortLayouts.axial(axis, 0, engaged ? 0 : 1), 10_000, null));
            return this;
        }

        FakeView gearbox(int x, int y, int z) {
            blocks.put(new BlockPos(x, y, z), new DrivetrainComponent(PortLayouts.allSides(), 10_000, null));
            return this;
        }

        FakeView member(int x, int y, int z) {
            BlockPos pos = new BlockPos(x, y, z);
            blocks.put(pos, new DrivetrainComponent(PortLayouts.allSides(), 10_000, pos));
            return this;
        }

        /** Engine-port-like member with a single port facing {@code side}. */
        FakeView port(int x, int y, int z, Direction side) {
            BlockPos pos = new BlockPos(x, y, z);
            blocks.put(pos, new DrivetrainComponent(List.of(new DrivetrainPort(side, 0, 1.0)), 6500, pos));
            return this;
        }
    }

    private static DrivetrainNode node(int x, int y, int z, int group) {
        return new DrivetrainNode(new BlockPos(x, y, z), group);
    }

    private static NetworkTopology.Result discover(FakeView view, int x, int y, int z) {
        return NetworkTopology.discover(view, node(x, y, z, 0));
    }

    @Test
    void straightShaftLineConnectsEndToEnd() {
        FakeView view = new FakeView().member(0, 0, 0).shaft(1, 0, 0, Direction.Axis.X).shaft(2, 0, 0, Direction.Axis.X).member(3, 0, 0);
        NetworkTopology.Result r = discover(view, 0, 0, 0);
        assertEquals(NetworkStatus.OK, r.status());
        assertEquals(4, r.speedFactors().size());
        assertEquals(2, r.members().size());
        assertEquals(1.0, r.members().get(new BlockPos(3, 0, 0)), 1e-12);
    }

    @Test
    void shaftConnectsOnlyThroughItsOppositeEndFaces() {
        // A Z-axis shaft beside an X line does not connect sideways, and nothing connects to its side faces.
        FakeView view = new FakeView().member(0, 0, 0).shaft(1, 0, 0, Direction.Axis.Z).member(2, 0, 0);
        NetworkTopology.Result r = discover(view, 0, 0, 0);
        assertEquals(1, r.speedFactors().size(), "only the start member");
        assertFalse(r.members().containsKey(new BlockPos(2, 0, 0)));

        // Two parallel X shafts side by side do not connect to each other.
        FakeView parallel = new FakeView().shaft(0, 0, 0, Direction.Axis.X).shaft(0, 0, 1, Direction.Axis.X);
        assertEquals(1, discover(parallel, 0, 0, 0).speedFactors().size());
    }

    @Test
    void enginePortConnectsOnlyOnItsPortFace() {
        FakeView view = new FakeView().port(0, 0, 0, Direction.SOUTH).shaft(0, 0, 1, Direction.Axis.Z).member(0, 0, 2);
        assertEquals(2, discover(view, 0, 0, 0).members().size());

        FakeView wrongFace = new FakeView().port(0, 0, 0, Direction.SOUTH).shaft(1, 0, 0, Direction.Axis.X).member(2, 0, 0);
        assertEquals(1, discover(wrongFace, 0, 0, 0).members().size());
    }

    @Test
    void gearboxRoutesAllSixFacesOneToOne() {
        // Engine port into the gearbox's west face; consumers on the east, south and top faces.
        FakeView view = new FakeView()
                .port(0, 0, 0, Direction.EAST)
                .gearbox(1, 0, 0)
                .member(2, 0, 0)
                .shaft(1, 0, 1, Direction.Axis.Z)
                .member(1, 0, 2)
                .member(1, 1, 0);
        NetworkTopology.Result r = discover(view, 0, 0, 0);
        assertEquals(NetworkStatus.OK, r.status());
        assertEquals(4, r.members().size());
        for (double k : r.members().values()) {
            assertEquals(1.0, k, 1e-12, "no speed change through the gearbox");
        }
    }

    @Test
    void enginePortsLinkThroughTheEngineHub() {
        // Hub (controller) at (0,5,0) with two ports far apart; a consumer at each port. One network, same speed.
        BlockPos hub = new BlockPos(0, 5, 0);
        DrivetrainNode hubNode = new DrivetrainNode(hub, 0);
        FakeView view = new FakeView();
        view.blocks.put(hub, new DrivetrainComponent(List.of(), 6500, hub,
                List.of(node(0, 0, 0, 0), node(10, 0, 0, 0))));
        view.blocks.put(new BlockPos(0, 0, 0), new DrivetrainComponent(
                List.of(new DrivetrainPort(Direction.WEST, 0, 1.0)), 6500, null, List.of(hubNode)));
        view.blocks.put(new BlockPos(10, 0, 0), new DrivetrainComponent(
                List.of(new DrivetrainPort(Direction.EAST, 0, 1.0)), 6500, null, List.of(hubNode)));
        view.member(-1, 0, 0).member(11, 0, 0);
        NetworkTopology.Result fromConsumer = discover(view, -1, 0, 0);
        assertEquals(3, fromConsumer.members().size(), "both consumers and the engine");
        assertTrue(fromConsumer.members().containsKey(new BlockPos(11, 0, 0)));
        assertEquals(1.0, fromConsumer.members().get(hub), 1e-12);
    }

    @Test
    void portSpeedFactorScalesDownstreamSpeed() {
        // Generic ratio port (topology feature; the gearboxes no longer use it, they couple two networks by a clutch):
        // members beyond a port with speed factor 2.5 turn at 2.5 × the hub speed.
        BlockPos hub = new BlockPos(5, 3, 0);
        DrivetrainNode hubNode = new DrivetrainNode(hub, 0);
        FakeView view = new FakeView();
        view.blocks.put(hub, new DrivetrainComponent(List.of(), 10_000, hub, List.of(node(4, 0, 0, 0), node(6, 0, 0, 0))));
        view.blocks.put(new BlockPos(4, 0, 0), new DrivetrainComponent(
                List.of(new DrivetrainPort(Direction.WEST, 0, 1.0)), 10_000, null, List.of(hubNode)));
        view.blocks.put(new BlockPos(6, 0, 0), new DrivetrainComponent(
                List.of(new DrivetrainPort(Direction.EAST, 0, 2.5)), 10_000, null, List.of(hubNode)));
        view.member(3, 0, 0).shaft(7, 0, 0, Direction.Axis.X).member(8, 0, 0);
        NetworkTopology.Result r = discover(view, 3, 0, 0);
        assertEquals(NetworkStatus.OK, r.status());
        assertEquals(1.0, r.members().get(hub), 1e-12, "hub turns at input speed");
        assertEquals(2.5, r.members().get(new BlockPos(8, 0, 0)), 1e-12);
        NetworkTopology.Result fromOutput = discover(view, 8, 0, 0);
        assertEquals(0.4, fromOutput.members().get(new BlockPos(3, 0, 0)), 1e-12, "same relation from the other end");
    }

    @Test
    void oneSidedLinkIsIgnored() {
        BlockPos hub = new BlockPos(0, 5, 0);
        FakeView view = new FakeView();
        view.blocks.put(hub, new DrivetrainComponent(List.of(), 6500, hub, List.of(node(0, 0, 0, 0))));
        view.blocks.put(new BlockPos(0, 0, 0), new DrivetrainComponent(
                List.of(new DrivetrainPort(Direction.WEST, 0, 1.0)), 6500, null, List.of())); // no link back
        assertEquals(1, NetworkTopology.discover(view, new DrivetrainNode(hub, 0)).speedFactors().size());
    }

    @Test
    void loopWithInconsistentRatiosIsJammed() {
        // No current block changes speed, but the topology supports ratios (Port.speedFactor) for future parts:
        // a hypothetical 2:1 face reaching the same node as a 1:1 path must be reported as JAMMED.
        FakeView view = new FakeView().member(0, 0, 0).member(1, 0, -2).shaft(0, 0, -1, Direction.Axis.Z).member(0, 0, -2);
        List<DrivetrainPort> ports = new ArrayList<>(PortLayouts.allSides());
        ports.replaceAll(p -> p.side() == Direction.NORTH ? new DrivetrainPort(Direction.NORTH, 0, 0.5) : p);
        view.blocks.put(new BlockPos(1, 0, 0), new DrivetrainComponent(ports, 10_000, null));
        view.shaft(1, 0, -1, Direction.Axis.Z);
        assertEquals(NetworkStatus.JAMMED, discover(view, 0, 0, 0).status());
    }

    @Test
    void consistentLoopIsNotJammed() {
        FakeView view = new FakeView()
                .gearbox(0, 0, 0).shaft(1, 0, 0, Direction.Axis.X).gearbox(2, 0, 0)
                .shaft(0, 0, 1, Direction.Axis.Z).shaft(2, 0, 1, Direction.Axis.Z)
                .gearbox(0, 0, 2).shaft(1, 0, 2, Direction.Axis.X).gearbox(2, 0, 2);
        assertEquals(NetworkStatus.OK, discover(view, 0, 0, 0).status());
    }

    @Test
    void disengagedClutchSplitsTheNetwork() {
        FakeView engaged = new FakeView().member(0, 0, 0).clutch(1, 0, 0, Direction.Axis.X, true).member(2, 0, 0);
        assertEquals(2, discover(engaged, 0, 0, 0).members().size());

        FakeView open = new FakeView().member(0, 0, 0).clutch(1, 0, 0, Direction.Axis.X, false).member(2, 0, 0);
        NetworkTopology.Result left = discover(open, 0, 0, 0);
        assertEquals(1, left.members().size());
        assertTrue(left.speedFactors().containsKey(node(1, 0, 0, 0)));
        assertFalse(left.speedFactors().containsKey(node(1, 0, 0, 1)));
        NetworkTopology.Result right = discover(open, 2, 0, 0);
        assertTrue(right.speedFactors().containsKey(node(1, 0, 0, 1)));
    }

    @Test
    void unloadedNeighbourMakesTheNetworkIncomplete() {
        FakeView view = new FakeView().member(0, 0, 0).shaft(1, 0, 0, Direction.Axis.X);
        view.unloaded.add(new BlockPos(2, 0, 0));
        assertEquals(NetworkStatus.INCOMPLETE, discover(view, 0, 0, 0).status());
    }

    @Test
    void oversizedNetworkIsReportedTooLarge() {
        FakeView view = new FakeView();
        for (int x = 0; x <= NetworkTopology.MAX_NODES + 5; x++) {
            view.shaft(x, 0, 0, Direction.Axis.X);
        }
        assertEquals(NetworkStatus.TOO_LARGE, discover(view, 0, 0, 0).status());
    }
}
