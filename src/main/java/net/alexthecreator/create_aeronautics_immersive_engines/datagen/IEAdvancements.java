package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.advancement.MultiblockFormedTrigger;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.item.IEItems;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.data.AdvancementProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class IEAdvancements extends AdvancementProvider {
    /**
     * Tab background, tiled. Must be the full texture path <b>including {@code .png}</b>: in 1.21.1 the advancement
     * screen binds it as a plain texture (not an atlas sprite), so without the extension the file is not found.
     */
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            CreateAeronauticsImmersiveEngines.MOD_ID, "textures/gui/advancements/background.png");
    private static final String SAVE_LOC = CreateAeronauticsImmersiveEngines.MOD_ID + ":immersive_engines/";
    private static final String LANG = "advancement." + CreateAeronauticsImmersiveEngines.MOD_ID + ".";
    private static final String DESC = ".description";

    /** Engines whose first formation grants "engine_assembled" (any one of them is enough). */
    private static final List<MultiblockDefinition> ENGINES = List.of(IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE);

    public IEAdvancements(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, ExistingFileHelper existingFileHelper) {
        super(output, registries, existingFileHelper, List.of(new ImmersiveEnginesAdvancements()));
    }

    private static final class ImmersiveEnginesAdvancements implements AdvancementProvider.AdvancementGenerator {
        @Override
        public void generate(HolderLookup.Provider registries, Consumer<AdvancementHolder> saver, ExistingFileHelper existingFileHelper) {
            AdvancementHolder root = Advancement.Builder.advancement()
                    .display(IEItems.ENGINE_OIL,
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

            Advancement.Builder engineAssembled = Advancement.Builder.advancement()
                    .parent(root)
                    .display(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get(),
                            Component.translatable(LANG + "engine_assembled.title"),
                            Component.translatable(LANG + "engine_assembled" + DESC),
                            null,
                            AdvancementType.TASK,
                            true,
                            true,
                            false)
                    .requirements(AdvancementRequirements.Strategy.OR);
            for (MultiblockDefinition engine : ENGINES) {
                engineAssembled.addCriterion(engine.id().getPath(), MultiblockFormedTrigger.TriggerInstance.formed(engine.id()));
            }
            engineAssembled.save(saver, SAVE_LOC + "engine_assembled");
        }
    }
}
