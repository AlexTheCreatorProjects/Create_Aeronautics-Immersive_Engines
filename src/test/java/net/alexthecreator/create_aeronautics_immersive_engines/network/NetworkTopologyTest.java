package net.alexthecreator.create_aeronautics_immersive_engines.network;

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

class NetworkTopologyTest {
    /** Map-backed world. Positions in {@code unloaded} are unreadable. */
    static final class FakeView implements NetworkTopology.View {
        final Map<BlockPos, NetworkTopology.Component> blocks = new HashMap<>();
        final Set<BlockPos> unloaded = new HashSet<>();

        @Override
        public boolean isLoaded(BlockPos pos) {
            return !unloaded.contains(pos);
        }

        @Override
        public NetworkTopology.Component componentAt(BlockPos pos) {
            return blocks.get(pos);
        }

        FakeView shaft(int x, int y, int z, Direction.Axis axis) {
            blocks.put(new BlockPos(x, y, z), new NetworkTopology.Component(PortLayouts.axial(axis, 0, 0), 10_000, null));
            return this;
        }

        FakeView clutch(int x, int y, int z, Direction.Axis axis, boolean engaged) {
            blocks.put(new BlockPos(x, y, z), new NetworkTopology.Component(PortLayouts.axial(axis, 0, engaged ? 0 : 1), 10_000, null));
            return this;
        }

        FakeView gearbox(int x, int y, int z, Direction.Axis primary) {
            blocks.put(new BlockPos(x, y, z), new NetworkTopology.Component(PortLayouts.gearbox(primary), 10_000, null));
            return this;
        }

        FakeView member(int x, int y, int z) {
            BlockPos pos = new BlockPos(x, y, z);
            blocks.put(pos, new NetworkTopology.Component(PortLayouts.allSides(), 10_000, pos));
            return this;
        }

        /** Engine-port-like member with a single port facing {@code side}. */
        FakeView port(int x, int y, int z, Direction side) {
            BlockPos pos = new BlockPos(x, y, z);
            blocks.put(pos, new NetworkTopology.Component(List.of(new NetworkTopology.Port(side, 0, 1.0)), 6500, pos));
            return this;
        }
    }

    private static NetworkTopology.NodeKey node(int x, int y, int z, int group) {
        return new NetworkTopology.NodeKey(new BlockPos(x, y, z), group);
    }

    private static NetworkTopology.Result discover(FakeView view, int x, int y, int z) {
        return NetworkTopology.discover(view, node(x, y, z, 0));
    }

    @Test
    void straightShaftLineConnectsEndToEnd() {
        FakeView view = new FakeView().member(0, 0, 0).shaft(1, 0, 0, Direction.Axis.X).shaft(2, 0, 0, Direction.Axis.X).member(3, 0, 0);
        NetworkTopology.Result r = discover(view, 0, 0, 0);
        assertEquals(HighSpeedNetwork.Status.OK, r.status());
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
    void gearboxRatiosAreDeterministicAndDocumented() {
        // Engine on the gearbox's primary (X) face; consumers on a secondary face (south) and on the far primary face.
        FakeView view = new FakeView()
                .port(0, 0, 0, Direction.EAST)
                .gearbox(1, 0, 0, Direction.Axis.X)
                .member(2, 0, 0)            // primary, other end
                .shaft(1, 0, 1, Direction.Axis.Z)
                .member(1, 0, 2);           // secondary
        NetworkTopology.Result r = discover(view, 0, 0, 0);
        assertEquals(HighSpeedNetwork.Status.OK, r.status());
        assertEquals(1.0, r.members().get(new BlockPos(2, 0, 0)), 1e-12, "primary to primary is 1:1");
        assertEquals(0.5, r.members().get(new BlockPos(1, 0, 2)), 1e-12, "primary to secondary halves the speed");

        // Discovery from the other side gives the reciprocal factors (step-up 1:2).
        NetworkTopology.Result back = NetworkTopology.discover(view, node(1, 0, 2, 0));
        assertEquals(2.0, back.members().get(new BlockPos(0, 0, 0)), 1e-12);
    }

    @Test
    void secondaryToSecondaryIsOneToOne() {
        FakeView view = new FakeView().member(1, 0, -1).gearbox(1, 0, 0, Direction.Axis.X).member(1, 0, 1);
        assertEquals(1.0, discover(view, 1, 0, -1).members().get(new BlockPos(1, 0, 1)), 1e-12);
    }

    @Test
    void loopWithInconsistentRatiosIsJammed() {
        // M -> gearbox primary -> secondary (north, half speed) -> N, but also M -> 1:1 shaft -> P -> N at full speed.
        FakeView view = new FakeView()
                .member(0, 0, 0)
                .gearbox(1, 0, 0, Direction.Axis.X)
                .shaft(1, 0, -1, Direction.Axis.Z)
                .member(1, 0, -2)
                .shaft(0, 0, -1, Direction.Axis.Z)
                .member(0, 0, -2);
        assertEquals(HighSpeedNetwork.Status.JAMMED, discover(view, 0, 0, 0).status());
    }

    @Test
    void consistentLoopIsNotJammed() {
        // A ring of four gearboxes (primary Y) joined through their secondary faces: every path has the same ratio.
        FakeView view = new FakeView()
                .gearbox(0, 0, 0, Direction.Axis.Y).shaft(1, 0, 0, Direction.Axis.X).gearbox(2, 0, 0, Direction.Axis.Y)
                .shaft(0, 0, 1, Direction.Axis.Z).shaft(2, 0, 1, Direction.Axis.Z)
                .gearbox(0, 0, 2, Direction.Axis.Y).shaft(1, 0, 2, Direction.Axis.X).gearbox(2, 0, 2, Direction.Axis.Y);
        assertEquals(HighSpeedNetwork.Status.OK, discover(view, 0, 0, 0).status());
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
        assertEquals(HighSpeedNetwork.Status.INCOMPLETE, discover(view, 0, 0, 0).status());
    }

    @Test
    void oversizedNetworkIsReportedTooLarge() {
        FakeView view = new FakeView();
        for (int x = 0; x <= NetworkTopology.MAX_NODES + 5; x++) {
            view.shaft(x, 0, 0, Direction.Axis.X);
        }
        assertEquals(HighSpeedNetwork.Status.TOO_LARGE, discover(view, 0, 0, 0).status());
    }
}
