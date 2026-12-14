package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.MultiblockPartBlock;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.FuelTankBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.MultiblockPartBlockEntity;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.multiblock.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * In-world tests of I4 formation/disassembly (Prerelease10.3: members become Multiblock Parts while formed). Registered
 * only when GameTests are enabled (dev runs; see the gameTestServer run in build.gradle) — never in production.
 * Template: data/.../structure/empty_5x5x9.nbt (all air). Run with: ./gradlew runGameTestServer
 */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class MultiblockGameTests {
    private static final String TEMPLATE = "empty_5x5x9";
    private static final BlockPos CONTROLLER = new BlockPos(2, 1, 1);
    private static final Direction FACING = Direction.NORTH;
    private static final MultiblockDefinition I4 = IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE;

    // ---------------------------------------------------------------- helpers

    private static BlockPos memberPos(MultiblockMember member) {
        return StructureOrientation.toWorld(CONTROLLER, FACING, member.offset());
    }

    /** Position of the {@code occurrence}-th member whose structure-file block is {@code block}. */
    private static BlockPos memberPos(Block block, int occurrence) {
        int seen = 0;
        for (MultiblockMember member : I4.members()) {
            if (member.block() == block && seen++ == occurrence) {
                return memberPos(member);
            }
        }
        throw new IllegalArgumentException("No member " + block + " #" + occurrence);
    }

    private static void buildI4(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        for (MultiblockMember member : I4.members()) {
            helper.setBlock(memberPos(member), member.stateFor(FACING)); // exactly as in the structure file
        }
    }

    private static MultiblockFormation.FormResult form(GameTestHelper helper) {
        return MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(CONTROLLER), I4);
    }

    private static boolean isPart(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).is(IEBlocks.MULTIBLOCK_PART.get());
    }

    /** Controller unformed; every other position holds no part and (if still there) exactly its structure-file block. */
    private static void assertDisassembled(GameTestHelper helper, BlockPos... gone) {
        helper.assertTrue(!MultiblockFormation.isFormed(helper.getBlockState(CONTROLLER)), "controller still formed");
        List<BlockPos> skip = List.of(gone);
        for (MultiblockMember member : I4.members()) {
            BlockPos pos = memberPos(member);
            helper.assertTrue(!isPart(helper, pos), "part left at " + pos);
            if (!skip.contains(pos)) {
                BlockState state = helper.getBlockState(pos);
                helper.assertTrue(state.equals(member.stateFor(FACING)),
                        "expected " + member.stateFor(FACING) + " restored at " + pos + ", found " + state);
            }
        }
    }

    private static void assertAllFormed(GameTestHelper helper) {
        helper.assertTrue(MultiblockFormation.isFormed(helper.getBlockState(CONTROLLER)), "controller not formed");
        for (MultiblockMember member : I4.members()) {
            BlockPos pos = memberPos(member);
            helper.assertTrue(isPart(helper, pos) || MultiblockFormation.isFormed(helper.getBlockState(pos)),
                    "member not formed at " + pos);
        }
    }

    // ---------------------------------------------------------------- tests

    @GameTest(template = TEMPLATE)
    public static void formsWhenComplete(GameTestHelper helper) {
        buildI4(helper);
        helper.assertTrue(form(helper) instanceof MultiblockFormation.FormResult.Formed, "expected Formed");
        assertAllFormed(helper);
        helper.assertTrue(helper.getBlockEntity(CONTROLLER) instanceof EngineControllerBlockEntity, "controller block entity missing");
        helper.assertTrue(form(helper) instanceof MultiblockFormation.FormResult.AlreadyFormed, "second form must not re-form");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void doesNotFormWhenAPartIsMissing(GameTestHelper helper) {
        buildI4(helper);
        BlockPos missing = memberPos(IEBlocks.ENGINE_CYLINDER.get(), 2);
        helper.setBlock(missing, Blocks.AIR);
        helper.assertTrue(form(helper) instanceof MultiblockFormation.FormResult.Mismatch, "expected Mismatch");
        assertDisassembled(helper, missing);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void doesNotFormWithAWrongPart(GameTestHelper helper) {
        buildI4(helper);
        BlockPos wrong = memberPos(IEBlocks.ENGINE_CYLINDER_HEAD.get(), 0);
        helper.setBlock(wrong, IEBlocks.ENGINE_CYLINDER.get());
        helper.assertTrue(form(helper) instanceof MultiblockFormation.FormResult.Mismatch, "expected Mismatch");
        assertDisassembled(helper, wrong);
        helper.succeed();
    }

    /** Exact matching: the hatch from the structure file faces rearwards; facing the front is the "wrong way". */
    @GameTest(template = TEMPLATE)
    public static void doesNotFormWithWrongHatchFacing(GameTestHelper helper) {
        buildI4(helper);
        BlockPos hatch = memberPos(IEBlocks.ENGINE_MAINTENANCE_HATCH.get(), 0);
        helper.setBlock(hatch, helper.getBlockState(hatch).setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        MultiblockFormation.FormResult result = form(helper);
        if (!(result instanceof MultiblockFormation.FormResult.WrongOrientation wrong)) {
            throw new GameTestAssertException("expected WrongOrientation, got " + result);
        }
        helper.assertTrue(wrong.required() == FACING.getOpposite() && wrong.actual() == FACING,
                "wrong directions reported: required " + wrong.required() + ", actual " + wrong.actual());
        helper.assertTrue(wrong.relative() == MultiblockMember.RelativeFacing.BACK, "relative hint " + wrong.relative());
        assertDisassembled(helper, hatch);
        helper.succeed();
    }

    /** Part hitboxes come from the hand-written formed_shapes/multiblock file (cylinder: 3..13 x 1..15 px). */
    @GameTest(template = TEMPLATE)
    public static void formedPartsUseDataDrivenHitboxes(GameTestHelper helper) {
        buildI4(helper);
        BlockPos cylinder = memberPos(IEBlocks.ENGINE_CYLINDER.get(), 0);
        BlockPos abs = helper.absolutePos(cylinder);
        helper.assertTrue(helper.getBlockState(cylinder).getShape(helper.getLevel(), abs).equals(Shapes.block()),
                "unformed cylinder should be a full cube");
        form(helper);
        BlockState formed = helper.getBlockState(cylinder);
        AABB outline = formed.getShape(helper.getLevel(), abs).bounds();
        AABB collision = formed.getCollisionShape(helper.getLevel(), abs).bounds();
        AABB expected = new AABB(3 / 16.0, 0, 1 / 16.0, 13 / 16.0, 1, 15 / 16.0);
        helper.assertTrue(outline.equals(expected), "formed outline " + outline + " expected " + expected);
        helper.assertTrue(collision.equals(expected), "formed collision " + collision + " expected " + expected);
        // Per-position entry: a lower casing (0,0,1) is 1..15 x 14 px, a side casing (1,0,2) 9 px tall.
        AABB lower = helper.getBlockState(memberPos(I4.memberAt(new net.minecraft.core.Vec3i(0, 0, 1))))
                .getShape(helper.getLevel(), helper.absolutePos(memberPos(I4.memberAt(new net.minecraft.core.Vec3i(0, 0, 1))))).bounds();
        helper.assertTrue(lower.equals(new AABB(1 / 16.0, 0, 0, 15 / 16.0, 14 / 16.0, 1)), "lower casing hitbox " + lower);
        BlockPos side = memberPos(I4.memberAt(new net.minecraft.core.Vec3i(1, 0, 2)));
        AABB skirt = helper.getBlockState(side).getShape(helper.getLevel(), helper.absolutePos(side)).bounds();
        helper.assertTrue(skirt.equals(new AABB(0, 0, 0, 1, 9 / 16.0, 1)), "side casing hitbox " + skirt);
        helper.destroyBlock(memberPos(IEBlocks.ENGINE_CYLINDER_HEAD.get(), 0));
        helper.assertTrue(helper.getBlockState(cylinder).getShape(helper.getLevel(), abs).equals(Shapes.block()),
                "restored cylinder should be a full cube again");
        helper.succeed();
    }

    /**
     * Forming turns every member except Engine Ports into a Multiblock Part that knows its multiblock, offset and
     * original block; parts do not block light or occlude; disassembly restores the original blocks.
     */
    @GameTest(template = TEMPLATE)
    public static void formingTurnsMembersIntoParts(GameTestHelper helper) {
        buildI4(helper);
        BlockPos casing = memberPos(IEBlocks.ENGINE_CASING.get(), 1);
        helper.assertTrue(helper.getBlockState(casing).isSolidRender(helper.getLevel(), helper.absolutePos(casing)), "unformed casing should be solid");
        form(helper);
        helper.assertTrue(helper.getBlockState(CONTROLLER).getValue(MultiblockFormation.FORMED) == FormedState.of(FACING), "controller formed");
        for (MultiblockMember member : I4.members()) {
            BlockPos pos = memberPos(member);
            BlockState state = helper.getBlockState(pos);
            helper.assertTrue(state.is(IEBlocks.MULTIBLOCK_PART.get()), "expected a part at " + pos + ", found " + state);
            helper.assertTrue(state.getValue(MultiblockPartBlock.FACING) == FACING, "part facing at " + pos);
            MultiblockPartBlockEntity part = helper.getBlockEntity(pos);
            helper.assertTrue(member.offset().equals(part.offset()) && I4.id().equals(part.multiblockId()), "part data at " + pos);
            helper.assertTrue(member.stateFor(FACING).equals(part.originalState()), "original state at " + pos);
            helper.assertTrue(helper.getBlockEntity(CONTROLLER) == part.controller(), "part controller at " + pos);
            BlockPos abs = helper.absolutePos(pos);
            helper.assertTrue(state.getRenderShape() == RenderShape.MODEL, "part renders a model");
            helper.assertTrue(state.getLightBlock(helper.getLevel(), abs) == 0, "part blocks light at " + pos);
            helper.assertTrue(!state.isSolidRender(helper.getLevel(), abs), "part occludes at " + pos);
        }
        helper.destroyBlock(CONTROLLER);
        assertDisassembled(helper, CONTROLLER);
        helper.assertTrue(helper.getBlockState(casing).isSolidRender(helper.getLevel(), helper.absolutePos(casing)), "restored casing should be solid");
        helper.succeed();
    }

    /** A broken part drops its original block (here with the right tool), the rest is restored exactly. */
    @GameTest(template = TEMPLATE)
    public static void brokenPartDropsItsOriginalBlock(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        BlockPos hatch = memberPos(IEBlocks.ENGINE_MAINTENANCE_HATCH.get(), 0);
        BlockPos abs = helper.absolutePos(hatch);
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(hatch), helper.getLevel(), abs, helper.getLevel().getBlockEntity(abs),
                null, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(IEBlocks.ENGINE_MAINTENANCE_HATCH.get().asItem()), "drops " + drops);
        helper.destroyBlock(hatch);
        assertDisassembled(helper, hatch);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void breakingAPartDisassemblesImmediately(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        BlockPos broken = memberPos(IEBlocks.ENGINE_CYLINDER.get(), 1);
        helper.destroyBlock(broken);
        assertDisassembled(helper, broken); // same tick: no ghost structure
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void replacingAPartDisassemblesImmediately(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        BlockPos replaced = memberPos(IEBlocks.ENGINE_CASING.get(), 3);
        helper.setBlock(replaced, Blocks.STONE);
        assertDisassembled(helper, replaced);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void removingTheControllerReleasesAllParts(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        helper.destroyBlock(CONTROLLER);
        assertDisassembled(helper, CONTROLLER);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void rotatingTheControllerReleasesAllParts(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        helper.setBlock(CONTROLLER, helper.getBlockState(CONTROLLER).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        assertDisassembled(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void canReformAfterRepair(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        BlockPos part = memberPos(IEBlocks.ENGINE_FUEL_TANK.get(), 0);
        helper.destroyBlock(part);
        helper.setBlock(part, IEBlocks.ENGINE_FUEL_TANK.get());
        helper.assertTrue(form(helper) instanceof MultiblockFormation.FormResult.Formed, "expected Formed after repair");
        assertAllFormed(helper);
        helper.succeed();
    }

    /** Fuel moves from the tank into the engine when forming and back into the restored tank on disassembly. */
    @GameTest(template = TEMPLATE)
    public static void fuelMovesIntoTheEngineAndBack(GameTestHelper helper) {
        buildI4(helper);
        BlockPos tank = memberPos(IEBlocks.ENGINE_FUEL_TANK.get(), 0);
        FuelTankBlockEntity loose = helper.getBlockEntity(tank);
        loose.fluidHandler().fill(new FluidStack(IEFluids.GASOLINE.get(), 3000), IFluidHandler.FluidAction.EXECUTE);
        form(helper);
        EngineControllerBlockEntity engine = helper.getBlockEntity(CONTROLLER);
        IFluidHandler fuel = engine.fuelInputHandler();
        helper.assertTrue(fuel != null && fuel.getFluidInTank(0).getAmount() == 3000, "engine fuel after forming");
        // The formed tank (a part) offers the same fuel to pipes.
        IFluidHandler atTank = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(tank), Direction.UP);
        helper.assertTrue(atTank == fuel, "formed tank should expose the engine fuel");
        helper.destroyBlock(memberPos(IEBlocks.ENGINE_CYLINDER.get(), 0));
        FuelTankBlockEntity restored = helper.getBlockEntity(tank);
        helper.assertTrue(restored.fuelAmountMb() == 3000, "fuel back in the tank: " + restored.fuelAmountMb());
        helper.succeed();
    }

    /** A part whose controller no longer owns it heals into its original block and does not block re-forming. */
    @GameTest(template = TEMPLATE)
    public static void orphanedPartsHealAndAreClaimable(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        // Unform the controller behind the framework's back (like a disassembly while the parts were unloaded).
        helper.setBlock(CONTROLLER, helper.getBlockState(CONTROLLER).setValue(MultiblockFormation.FORMED, FormedState.NONE));
        BlockPos orphan = memberPos(IEBlocks.ENGINE_CASING.get(), 0);
        helper.assertTrue(isPart(helper, orphan), "precondition: still a part");
        MultiblockFormation.healOrphanedPart(helper.getLevel(), helper.absolutePos(orphan));
        helper.assertTrue(helper.getBlockState(orphan).equals(I4.members().stream()
                .filter(m -> memberPos(m).equals(orphan)).findFirst().orElseThrow().stateFor(FACING)), "orphan did not heal");
        // The other parts are still orphaned: forming claims them.
        helper.assertTrue(form(helper) instanceof MultiblockFormation.FormResult.Formed, "orphaned parts blocked formation");
        assertAllFormed(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void periodicCheckKeepsAValidStructureFormed(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        // Let several integrity checks run (interval 20 ticks); a valid structure must stay formed.
        helper.runAfterDelay(50, () -> {
            assertAllFormed(helper);
            EngineControllerBlockEntity be = helper.getBlockEntity(CONTROLLER);
            helper.assertTrue(be.isStructureAvailable(), "structure should be available");
            helper.succeed();
        });
    }
}
