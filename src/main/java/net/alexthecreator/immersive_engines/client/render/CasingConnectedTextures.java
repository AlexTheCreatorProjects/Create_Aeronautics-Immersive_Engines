package net.alexthecreator.immersive_engines.client.render;

import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.CreateClient;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;

/**
 * CLIENT ONLY. Create's connected textures for the Andesite Casing look of gearboxes, registered like Create registers
 * its own casings (verified in Create 6.0.10): an entry in {@code CreateClient.CASING_CONNECTIVITY} so the blocks connect
 * with each other and with real Andesite Casings, plus a {@code CTModel} wrapper on the models drawing the casing.
 * <ul>
 *   <li>Multiblock Part: connects on every face (only parts that draw an Andesite Casing show it).</li>
 *   <li>Engine Port: only while formed as a gearbox input or output ({@link EnginePortBlock#GEARBOX}; Create's test sees
 *       only the blockstate). Its CT wrapper sits on the gearbox looks inside its model
 *       ({@code EnginePortGeometry}), not on the whole block: a wrapper around the whole model would drop the
 *       block entity's model data, and with it the port's kind (Prerelease10.5: radiator ports looked like engine ports).</li>
 * </ul>
 */
public final class CasingConnectedTextures {
    private CasingConnectedTextures() {
    }

    /** From client setup (needs the registered block instances). */
    public static void registerConnectivity() {
        // Multiblock Parts (Prerelease10.3): a part drawing an Andesite Casing (gearboxes) joins its neighbours like one.
        // Prerelease12.6: only parts that were Andesite Casings (engine casing parts must not join andesite casings).
        CreateClient.CASING_CONNECTIVITY.make(IEBlocks.MULTIBLOCK_PART.get(), AllSpriteShifts.ANDESITE_CASING,
                (state, face) -> state.getValue(net.alexthecreator.immersive_engines.block.custom.MultiblockPartBlock.ANDESITE));
        CreateClient.CASING_CONNECTIVITY.make(IEBlocks.ENGINE_PORT.get(), AllSpriteShifts.ANDESITE_CASING,
                (state, face) -> state.getValue(EnginePortBlock.GEARBOX));
    }
}
