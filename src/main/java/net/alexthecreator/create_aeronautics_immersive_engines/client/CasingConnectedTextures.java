package net.alexthecreator.create_aeronautics_immersive_engines.client;

import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.foundation.block.connected.CTModel;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortBlock;

/**
 * CLIENT ONLY. Create's connected textures for the Andesite Casing look of gearboxes, registered exactly like Create
 * registers its own casings ({@code CreateRegistrate.connectedTextures} / {@code casingConnectivity}, verified in
 * Create 6.0.10): a {@link CTModel} wrapper through {@code CreateClient.MODEL_SWAPPER}, and an entry in
 * {@code CreateClient.CASING_CONNECTIVITY} so the blocks connect with each other and with real Andesite Casings.
 * <ul>
 *   <li>Gearbox Casing: connects on every face.</li>
 *   <li>Engine Port: only while formed into a gearbox, and not on its connection face (the shaft end keeps a border).
 *       Its engine looks contain no Andesite Casing sprite, so the CT wrapper leaves them unchanged.</li>
 * </ul>
 */
public final class CasingConnectedTextures {
    private CasingConnectedTextures() {
    }

    /** From the client mod constructor: before the first model bake (models are looked up by id later). */
    public static void registerModels() {
        for (var id : java.util.List.of(IEBlocks.GEARBOX_CASING.getId(), IEBlocks.ENGINE_PORT.getId())) {
            CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                    .register(id, model -> new CTModel(model, new EncasedCTBehaviour(AllSpriteShifts.ANDESITE_CASING)));
        }
    }

    /** From client setup (needs the registered block instances). */
    public static void registerConnectivity() {
        CreateClient.CASING_CONNECTIVITY.makeCasing(IEBlocks.GEARBOX_CASING.get(), AllSpriteShifts.ANDESITE_CASING);
        CreateClient.CASING_CONNECTIVITY.make(IEBlocks.ENGINE_PORT.get(), AllSpriteShifts.ANDESITE_CASING,
                (state, face) -> EnginePortBlock.isGearboxPiece(state) && face != EnginePortBlock.gearboxConnectionFace(state));
    }
}
