package net.alexthecreator.create_aeronautics_immersive_engines.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * Recipe condition {@code create_aeronautics_immersive_engines:recipe_enabled} with a {@code key}: true when the
 * matching switch in {@link IEConfig} is on. Written into the generated recipe JSON as {@code neoforge:conditions}.
 */
public record RecipeEnabledCondition(String key) implements ICondition {
    public static final MapCodec<RecipeEnabledCondition> CODEC = RecordCodecBuilder.mapCodec(builder -> builder
            .group(Codec.STRING.fieldOf("key").forGetter(RecipeEnabledCondition::key))
            .apply(builder, RecipeEnabledCondition::new));

    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITION_CODECS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, CreateAeronauticsImmersiveEngines.MOD_ID);
    public static final Supplier<MapCodec<RecipeEnabledCondition>> TYPE =
            CONDITION_CODECS.register("recipe_enabled", () -> CODEC);

    public RecipeEnabledCondition {
        if (!IEConfig.isKnownRecipeKey(key)) {
            CreateAeronauticsImmersiveEngines.LOGGER.warn("Unknown recipe switch '{}' (treated as enabled)", key);
        }
    }

    public static void register(IEventBus modEventBus) {
        CONDITION_CODECS.register(modEventBus);
    }

    @Override
    public boolean test(IContext context) {
        return IEConfig.recipeEnabled(key);
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
