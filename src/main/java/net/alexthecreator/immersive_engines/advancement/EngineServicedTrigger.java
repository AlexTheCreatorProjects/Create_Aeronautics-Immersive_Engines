package net.alexthecreator.immersive_engines.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Advancement trigger {@code immersive_engines:engine_serviced}: a player serviced an engine at its Maintenance Hatch
 * successfully. Optional condition {@code "service"}: {@code "oil"} (oil change) or {@code "repair"} (Repair Kit);
 * without it either counts.
 */
public class EngineServicedTrigger extends SimpleCriterionTrigger<EngineServicedTrigger.TriggerInstance> {
    public static final String OIL = "oil";
    public static final String REPAIR = "repair";

    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, String service) {
        trigger(player, instance -> instance.matches(service));
    }

    public record TriggerInstance(Optional<ContextAwarePredicate> player, Optional<String> service)
            implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                Codec.STRING.optionalFieldOf("service").forGetter(TriggerInstance::service)
        ).apply(instance, TriggerInstance::new));

        public static Criterion<TriggerInstance> serviced(String service) {
            return IECriteriaTriggers.ENGINE_SERVICED.get()
                    .createCriterion(new TriggerInstance(Optional.empty(), Optional.of(service)));
        }

        public boolean matches(String done) {
            return service.isEmpty() || service.get().equals(done);
        }
    }
}
