package net.alexthecreator.immersive_engines.datagen;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.advancement.MultiblockFormedTrigger;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.data.AdvancementProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.alexthecreator.immersive_engines.advancement.EngineServicedTrigger;
import net.minecraft.advancements.critereon.ItemUsedOnLocationTrigger;

/**
 * Advancement datagen: the mod's advancement tree (root, engines, drivetrain, propellers). Titles and descriptions are lang keys in {@code en_us.json}.
 */
public class IEAdvancements extends AdvancementProvider {
    /**
     * Tab background, tiled. Must be the full texture path <b>including {@code .png}</b>: in 1.21.1 the advancement
     * screen binds it as a plain texture (not an atlas sprite), so without the extension the file is not found.
     */
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            ImmersiveEngines.MOD_ID, "textures/gui/advancements/background.png");
    private static final String SAVE_LOC = ImmersiveEngines.MOD_ID + ":immersive_engines/";
    private static final String LANG = "advancement." + ImmersiveEngines.MOD_ID + ".";
    private static final String DESC = ".description";

    /** Engines whose first formation grants "engine_assembled" (any one of them is enough). */
    private static final List<MultiblockDefinition> ENGINES = List.of(IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE,
            IEMultiblocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE, IEMultiblocks.GIGANTIC_MARINE_DIESEL, IEMultiblocks.ELECTRIC_ENGINE,
            IEMultiblocks.TURBOFAN);

    public IEAdvancements(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, ExistingFileHelper existingFileHelper) {
        super(output, registries, existingFileHelper, List.of(new ImmersiveEnginesAdvancements()));
    }

    private static final class ImmersiveEnginesAdvancements implements AdvancementProvider.AdvancementGenerator {
        @Override
        public void generate(HolderLookup.Provider registries, Consumer<AdvancementHolder> saver, ExistingFileHelper existingFileHelper) {
            var items =  registries.lookupOrThrow(Registries.ITEM);


            AdvancementHolder root = Advancement.Builder.advancement()
                    .display(IEItems.DRIVETRAIN_ANALYZER,
                            Component.translatable(LANG + "root.title"),
                            Component.translatable(LANG + "root" + DESC).withStyle(ChatFormatting.GOLD),
                            BACKGROUND,
                            AdvancementType.TASK,
                            false,
                            false,
                            false)
                    // No items listed = any inventory change, i.e. granted almost at once (opens the tab).
                    .addCriterion("award_immediately", InventoryChangeTrigger.TriggerInstance.hasItems(new ItemLike[]{}))
                    .save(saver, SAVE_LOC + "root");

            Advancement.Builder engineAssembledBuilder = Advancement.Builder.advancement()
                    .parent(root)
                    .display(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get(),
                            Component.translatable(LANG + "engine_assembled.title"),
                            Component.translatable(LANG + "engine_assembled" + DESC).withStyle(ChatFormatting.GOLD),
                            null,
                            AdvancementType.TASK,
                            false,
                            true,
                            false)
                    .requirements(AdvancementRequirements.Strategy.OR);
            for (MultiblockDefinition engine : ENGINES) {
                engineAssembledBuilder.addCriterion(engine.id().getPath(), MultiblockFormedTrigger.TriggerInstance.formed(engine.id()));
            }
            AdvancementHolder engineAssembled = engineAssembledBuilder.save(saver, SAVE_LOC + "engine_assembled");

            Advancement.Builder simpleGearboxBuiltBuilder = Advancement.Builder.advancement()
                    .parent(engineAssembled)
                    .display(IEBlocks.MECHANICAL_GEARBOX_CONTROLLER.get(),
                            Component.translatable(LANG + "simple_gearbox_built.title"),
                            Component.translatable(LANG + "simple_gearbox_built" + DESC).withStyle(ChatFormatting.GOLD),
                            null,
                            AdvancementType.TASK,
                            false,
                            true,
                            false)
                    .addCriterion("formed", MultiblockFormedTrigger.TriggerInstance.formed(IEMultiblocks.MECHANICAL_GEARBOX.id()));
            AdvancementHolder simpleGearboxBuilt = simpleGearboxBuiltBuilder.save(saver, SAVE_LOC + "simple_gearbox_built");

            Advancement.Builder advancedGearboxBuiltBuilder = Advancement.Builder.advancement()
                    .parent(simpleGearboxBuilt)
                    .display(IEBlocks.ADVANCED_GEARBOX_CONTROLLER.get(),
                            Component.translatable(LANG + "advanced_gearbox_built.title"),
                            Component.translatable(LANG + "advanced_gearbox_built" + DESC).withStyle(ChatFormatting.GOLD),
                            null,
                            AdvancementType.TASK,
                            false,
                            true,
                            false)
                    .addCriterion("formed", MultiblockFormedTrigger.TriggerInstance.formed(IEMultiblocks.ADVANCED_GEARBOX.id()));
            AdvancementHolder advancedGearboxBuilt = advancedGearboxBuiltBuilder.save(saver, SAVE_LOC + "advanced_gearbox_built");

            Advancement.Builder oilAnEngineBuilder = Advancement.Builder.advancement()
                    .parent(engineAssembled)
                    .display(IEItems.ENGINE_OIL,
                            Component.translatable(LANG + "oil_an_engine.title"),
                            Component.translatable(LANG + "oil_an_engine" + DESC).withStyle(ChatFormatting.GOLD),
                            null,
                            AdvancementType.TASK,
                            false,
                            true,
                            false)
                    .addCriterion("oil_changed", EngineServicedTrigger.TriggerInstance.serviced(EngineServicedTrigger.OIL));
            AdvancementHolder oilAnEngine = oilAnEngineBuilder.save(saver, SAVE_LOC + "oil_an_engine");

            Advancement.Builder maintainAnEngineBuilder = Advancement.Builder.advancement()
                    .parent(oilAnEngine)
                    .display(IEItems.ENGINE_REPAIR_KIT,
                            Component.translatable(LANG + "maintain_an_engine.title"),
                            Component.translatable(LANG + "maintain_an_engine" + DESC).withStyle(ChatFormatting.GOLD),
                            null,
                            AdvancementType.TASK,
                            false,
                            true,
                            false)
                    .addCriterion("repaired", EngineServicedTrigger.TriggerInstance.serviced(EngineServicedTrigger.REPAIR));
            AdvancementHolder maintainAnEngine = maintainAnEngineBuilder.save(saver, SAVE_LOC + "maintain_an_engine");

            Advancement.Builder largePropBuilder = Advancement.Builder.advancement()
                    .parent(engineAssembled)
                    .display(IEBlocks.HIGH_SPEED_LARGE_PROPELLER,
                            Component.translatable(LANG + "large_prop.title"),
                            Component.translatable(LANG + "large_prop" + DESC).withStyle(ChatFormatting.GOLD),
                            null,
                            AdvancementType.TASK,
                            false,
                            true,
                            false)
                    .addCriterion("placed", ItemUsedOnLocationTrigger.TriggerInstance.placedBlock(IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get()));
            AdvancementHolder largeProp = largePropBuilder.save(saver, SAVE_LOC + "large_prop");

            Advancement.Builder gigaPropBuilder = Advancement.Builder.advancement()
                    .parent(largeProp)
                    .display(IEBlocks.GIGANTIC_PROPELLER_CONTROLLER,
                            Component.translatable(LANG + "giga_prop.title"),
                            Component.translatable(LANG + "giga_prop" + DESC).withStyle(ChatFormatting.GOLD),
                            null,
                            AdvancementType.TASK,
                            false,
                            true,
                            false)
                    .addCriterion("formed", MultiblockFormedTrigger.TriggerInstance.formed(IEMultiblocks.GIGANTIC_PROPELLER.id()));
            AdvancementHolder gigaProp = gigaPropBuilder.save(saver, SAVE_LOC + "giga_prop");
        }
    }
}
