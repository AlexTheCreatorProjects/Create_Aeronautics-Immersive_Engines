package net.alexthecreator.immersive_engines.client.render;

import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.foundation.block.connected.CTModel;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;

/**
 * CLIENT ONLY. Create's connected textures for the Andesite Casing look of gearboxes, registered exactly like Create
 * registers its own casings ({@code CreateRegistrate.connectedTextures} / {@code casingConnectivity}, verified in
 * Create 6.0.10): a {@link CTModel} wrapper through {@code CreateClient.MODEL_SWAPPER}, and an entry in
 * {@code CreateClient.CASING_CONNECTIVITY} so the blocks connect with each other and with real Andesite Casings.
 * <ul>
 *   <li>Multiblock Part: connects on every face (only parts that draw an Andesite Casing show it).</li>
 *   <li>Engine Port: while formed (all faces; its shaft stub is a separate, unchanged element). Only gearbox ports draw
 *       an Andesite Casing; the engine and radiator looks contain none, so the CT wrapper leaves them unchanged (a casing
 *       next to a formed engine port may still join towards it: cosmetic).</li>
 * </ul>
 */
public final class CasingConnectedTextures {
    private CasingConnectedTextures() {
    }

    /** From the client mod constructor: before the first model bake (models are looked up by id later). */
    public static void registerModels() {
        for (var id : java.util.List.of(IEBlocks.ENGINE_PORT.getId())) {
            CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                    .register(id, model -> new CTModel(model, new EncasedCTBehaviour(AllSpriteShifts.ANDESITE_CASING)));
        }
    }

    /** From client setup (needs the registered block instances). */
    public static void registerConnectivity() {
        // Multiblock Parts (Prerelease10.3): a part drawing an Andesite Casing (gearboxes) joins its neighbours like one.
        CreateClient.CASING_CONNECTIVITY.makeCasing(IEBlocks.MULTIBLOCK_PART.get(), AllSpriteShifts.ANDESITE_CASING);
        CreateClient.CASING_CONNECTIVITY.make(IEBlocks.ENGINE_PORT.get(), AllSpriteShifts.ANDESITE_CASING,
                (state, face) -> MultiblockFormation.isFormed(state)); // the kind is in the block entity, which this test cannot see
    }
}
