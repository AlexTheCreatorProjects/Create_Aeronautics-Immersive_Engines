package net.alexthecreator.create_aeronautics_immersive_engines.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Advancement trigger {@code create_aeronautics_immersive_engines:multiblock_formed}: a player formed a multiblock by
 * using its controller. Optional condition {@code "multiblock"}: the multiblock definition id (for example
 * {@code create_aeronautics_immersive_engines:simple_4_stroke_i4_gasoline_engine}); without it any multiblock counts.
 *
 * <p>Fired from the controllers' {@code onUse} (engine, gearbox controllers, gigantic propeller) when the result is
 * {@code Formed}. Formation by other means (GameTests, Ponder) has no player and does not fire it.
 */
public class MultiblockFormedTrigger extends SimpleCriterionTrigger<MultiblockFormedTrigger.TriggerInstance> {

    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, ResourceLocation multiblockId) {
        trigger(player, instance -> instance.matches(multiblockId));
    }

    public record TriggerInstance(Optional<ContextAwarePredicate> player, Optional<ResourceLocation> multiblock)
            implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                ResourceLocation.CODEC.optionalFieldOf("multiblock").forGetter(TriggerInstance::multiblock)
        ).apply(instance, TriggerInstance::new));

        /** Criterion for forming the given multiblock. */
        public static Criterion<TriggerInstance> formed(ResourceLocation multiblockId) {
            return IECriteriaTriggers.MULTIBLOCK_FORMED.get()
                    .createCriterion(new TriggerInstance(Optional.empty(), Optional.of(multiblockId)));
        }

        /** Criterion for forming any multiblock of this mod. */
        public static Criterion<TriggerInstance> anyFormed() {
            return IECriteriaTriggers.MULTIBLOCK_FORMED.get()
                    .createCriterion(new TriggerInstance(Optional.empty(), Optional.empty()));
        }

        public boolean matches(ResourceLocation multiblockId) {
            return multiblock.isEmpty() || multiblock.get().equals(multiblockId);
        }
    }
}
