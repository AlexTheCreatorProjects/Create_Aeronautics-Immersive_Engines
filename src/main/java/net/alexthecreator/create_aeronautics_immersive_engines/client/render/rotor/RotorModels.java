package net.alexthecreator.create_aeronautics_immersive_engines.client.render.rotor;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.stream.Stream;

/**
 * CLIENT ONLY. Rotor drawing table: which JSON models make up each rotor and how they are arranged. Every rotor is a
 * hub model plus one blade <i>segment</i> model (one block long) repeated {@code segments} times outwards along each of
 * the {@code blades} blades, so any radius works with ordinary JSON models (elements are limited to −16..32 px) and the
 * blade texture tiles instead of stretching.
 *
 * <p>Model space of the rotor models (edit the JSONs freely): the rotor axis is +Y through the model centre (8, 8, 8),
 * the air side is up (+Y), blade segments extend along +X over the whole block (x 0..16), centred at y = 8, z = 8.
 * The rotor centre is placed {@code axialOffset} blocks in front of the block entity's centre along its FACING.
 */
public final class RotorModels {
    private RotorModels() {
    }

    /**
     * @param bladeStart  distance from the axis to the inner end of the first segment, blocks
     * @param axialOffset rotor centre in front of the block entity's centre, blocks
     */
    public record RotorLayout(ModelResourceLocation hub, ModelResourceLocation bladeSegment, int blades, int segments,
                              float bladeStart, float axialOffset) {
        /** Blade tip radius, blocks. */
        public float radius() {
            return bladeStart + segments;
        }
    }

    private static final Map<String, RotorLayout> LAYOUTS = Map.of(
            // High-Speed Large Propeller: 4-block radius, 2 px in front of its front face.
            "large", new RotorLayout(model("large_hub"), model("large_blade"), 4, 4, 0.0F, 0.5F + 2 / 16F),
            // Gigantic rotors: centred 0.5 block in front of the 3×3×3 housing (controller = back centre).
            "radius_16", new RotorLayout(model("gigantic_hub"), model("gigantic_blade_16"), 4, 15, 1.0F, 3.0F),
            "radius_32", new RotorLayout(model("gigantic_hub"), model("gigantic_blade_32"), 4, 31, 1.0F, 3.0F));

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CreateAeronauticsImmersiveEngines.MOD_ID, "block/rotor/" + name));
    }

    @Nullable
    public static RotorLayout layout(@Nullable String kind) {
        return kind == null ? null : LAYOUTS.get(kind);
    }

    /** The rotor models are not referenced by blockstates, so they must be registered to be baked. */
    public static void registerAdditional(ModelEvent.RegisterAdditional event) {
        LAYOUTS.values().stream().flatMap(l -> Stream.of(l.hub(), l.bladeSegment())).distinct().forEach(event::register);
    }
}
