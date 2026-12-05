package net.alexthecreator.create_aeronautics_immersive_engines.gametest;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * In-world tests of I4 formation/invalidation. Registered only when GameTests are enabled (dev runs; see the
 * gameTestServer run in build.gradle) — never in production. Template: data/.../structure/empty_5x5x9.nbt (all air).
 * Run with: ./gradlew runGameTestServer
 */
@GameTestHolder(CreateAeronauticsImmersiveEngines.MOD_ID)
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

    private static BlockPos memberPos(net.minecraft.world.level.block.Block block, int occurrence) {
        int seen = 0;
        for (MultiblockMember member : I4.members()) {
            if (member.block().get() == block && seen++ == occurrence) {
                return memberPos(member);
            }
        }
        throw new IllegalArgumentException("No member " + block + " #" + occurrence);
    }

    private static void buildI4(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        for (MultiblockMember member : I4.members()) {
            BlockState state = member.block().get().defaultBlockState();
            if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, FACING.getOpposite()); // hatch faces rearwards
            }
            helper.setBlock(memberPos(member), state);
        }
    }

    private static MultiblockFormation.FormResult form(GameTestHelper helper) {
        return MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(CONTROLLER), I4);
    }

    private static boolean formed(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getBlockState(pos);
        return MultiblockFormation.isFormed(state);
    }

    /** Asserts that no position of the layout (controller included) is FORMED. */
    private static void assertNothingFormed(GameTestHelper helper) {
        helper.assertTrue(!formed(helper, CONTROLLER), "controller still formed");
        for (MultiblockMember member : I4.members()) {
            helper.assertTrue(!formed(helper, memberPos(member)), "member still formed at " + memberPos(member));
        }
    }

    private static void assertAllFormed(GameTestHelper helper) {
        helper.assertTrue(formed(helper, CONTROLLER), "controller not formed");
        for (MultiblockMember member : I4.members()) {
            helper.assertTrue(formed(helper, memberPos(member)), "member not formed at " + memberPos(member));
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
        helper.setBlock(memberPos(IEBlocks.ENGINE_CYLINDER.get(), 2), Blocks.AIR);
        helper.assertTrue(form(helper) instanceof MultiblockFormation.FormResult.Mismatch, "expected Mismatch");
        assertNothingFormed(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void doesNotFormWithAWrongPart(GameTestHelper helper) {
        buildI4(helper);
        helper.setBlock(memberPos(IEBlocks.ENGINE_CYLINDER_HEAD.get(), 0), IEBlocks.ENGINE_CYLINDER.get());
        helper.assertTrue(form(helper) instanceof MultiblockFormation.FormResult.Mismatch, "expected Mismatch");
        assertNothingFormed(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void doesNotFormWithWrongHatchFacing(GameTestHelper helper) {
        buildI4(helper);
        BlockPos hatch = memberPos(IEBlocks.ENGINE_MAINTENANCE_HATCH.get(), 0);
        helper.setBlock(hatch, helper.getBlockState(hatch).setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        MultiblockFormation.FormResult result = form(helper);
        if (!(result instanceof MultiblockFormation.FormResult.WrongOrientation wrong)) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("expected WrongOrientation, got " + result);
        }
        helper.assertTrue(wrong.required() == FACING.getOpposite() && wrong.actual() == FACING,
                "wrong directions reported: required " + wrong.required() + ", actual " + wrong.actual());
        assertNothingFormed(helper);
        helper.succeed();
    }

    /** Formed hitboxes come from data/.../formed_shapes (here: the cylinder model, 3..13 x 1..15 px); unformed = cube. */
    @GameTest(template = TEMPLATE)
    public static void formedBlocksUseDataDrivenHitboxes(GameTestHelper helper) {
        buildI4(helper);
        BlockPos cylinder = memberPos(IEBlocks.ENGINE_CYLINDER.get(), 0);
        BlockPos abs = helper.absolutePos(cylinder);
        helper.assertTrue(helper.getBlockState(cylinder).getShape(helper.getLevel(), abs).equals(net.minecraft.world.phys.shapes.Shapes.block()),
                "unformed cylinder should be a full cube");
        form(helper);
        BlockState formed = helper.getBlockState(cylinder);
        net.minecraft.world.phys.AABB outline = formed.getShape(helper.getLevel(), abs).bounds();
        net.minecraft.world.phys.AABB collision = formed.getCollisionShape(helper.getLevel(), abs).bounds();
        net.minecraft.world.phys.AABB expected = new net.minecraft.world.phys.AABB(3 / 16.0, 0, 1 / 16.0, 13 / 16.0, 1, 15 / 16.0);
        helper.assertTrue(outline.equals(expected), "formed outline " + outline + " expected " + expected);
        helper.assertTrue(collision.equals(expected), "formed collision " + collision + " expected " + expected);
        helper.destroyBlock(memberPos(IEBlocks.ENGINE_CYLINDER_HEAD.get(), 0));
        helper.assertTrue(helper.getBlockState(cylinder).getShape(helper.getLevel(), abs).equals(net.minecraft.world.phys.shapes.Shapes.block()),
                "released cylinder should be a full cube again");
        helper.succeed();
    }

    /**
     * Stage 10 prototype: with the formed chunk geometry hidden (FormedRenderHook), every component block must still be
     * a real block: same identity, collision, outline, hardness, drops, and breaking it still unforms the engine.
     * Own batch (batches run one after another) and fully synchronous, so the temporary global hook cannot leak into
     * other tests; it is restored in {@code finally}.
     */
    @GameTest(template = TEMPLATE, batch = "unified_render_prototype")
    public static void hiddenFormedBlocksStayRealBlocks(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        assertAllFormed(helper);
        BlockPos cylinder = memberPos(IEBlocks.ENGINE_CYLINDER.get(), 0);
        BlockPos casing = memberPos(IEBlocks.ENGINE_CASING.get(), 1);
        FormedRenderHook.install(MultiblockFormation::isFormed);
        try {
            for (BlockPos pos : new BlockPos[]{CONTROLLER, cylinder, casing}) {
                BlockState state = helper.getBlockState(pos);
                BlockPos abs = helper.absolutePos(pos);
                helper.assertTrue(state.getRenderShape() == RenderShape.INVISIBLE, "hook should hide the chunk model at " + pos);
                helper.assertTrue(!state.getCollisionShape(helper.getLevel(), abs).isEmpty(), "collision kept at " + pos);
                helper.assertTrue(!state.getShape(helper.getLevel(), abs).isEmpty(), "outline/selection kept at " + pos);
                helper.assertTrue(state.getDestroySpeed(helper.getLevel(), abs) > 0, "still mineable at " + pos);
            }
            helper.assertTrue(helper.getBlockState(cylinder).is(IEBlocks.ENGINE_CYLINDER.get()), "block identity kept (Jade, pick block)");
            helper.getLevel().destroyBlock(helper.absolutePos(cylinder), true);
            helper.assertItemEntityPresent(IEBlocks.ENGINE_CYLINDER.get().asItem(), cylinder, 2.0);
            assertNothingFormed(helper);
            helper.assertTrue(helper.getBlockState(casing).getRenderShape() == RenderShape.MODEL, "unformed blocks are never hidden");
        } finally {
            FormedRenderHook.install(state -> false);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void formedBlocksCarryEngineFacingAndDoNotBlockLight(GameTestHelper helper) {
        buildI4(helper);
        BlockPos part = memberPos(IEBlocks.ENGINE_CASING.get(), 1);
        helper.assertTrue(helper.getBlockState(part).isSolidRender(helper.getLevel(), helper.absolutePos(part)), "unformed part should be a solid cube");
        form(helper);
        for (BlockPos pos : new BlockPos[]{CONTROLLER, part}) {
            BlockState state = helper.getBlockState(pos);
            helper.assertTrue(state.getValue(MultiblockFormation.FORMED) == FormedState.of(FACING), "formed state should carry the engine facing at " + pos);
            helper.assertTrue(state.getRenderShape() == RenderShape.MODEL, "formed block renders its piece model at " + pos);
            helper.assertTrue(state.getLightBlock(helper.getLevel(), helper.absolutePos(pos)) == 0, "formed block should not block light at " + pos);
            helper.assertTrue(!state.isSolidRender(helper.getLevel(), helper.absolutePos(pos)), "formed block should not occlude at " + pos);
        }
        helper.destroyBlock(memberPos(IEBlocks.ENGINE_CYLINDER.get(), 0));
        helper.assertTrue(helper.getBlockState(part).getValue(MultiblockFormation.FORMED) == FormedState.NONE, "released part should be unformed");
        helper.assertTrue(helper.getBlockState(part).isSolidRender(helper.getLevel(), helper.absolutePos(part)), "released part should be solid again");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void breakingAPartUnformsImmediately(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        BlockPos broken = memberPos(IEBlocks.ENGINE_CYLINDER.get(), 1);
        helper.destroyBlock(broken);
        assertNothingFormed(helper); // same tick: no ghost structure
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void replacingAPartUnformsImmediately(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        helper.setBlock(memberPos(IEBlocks.ENGINE_CASING.get(), 3), Blocks.STONE);
        assertNothingFormed(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void removingTheControllerReleasesAllParts(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        helper.destroyBlock(CONTROLLER);
        assertNothingFormed(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void rotatingTheControllerReleasesAllParts(GameTestHelper helper) {
        buildI4(helper);
        form(helper);
        helper.setBlock(CONTROLLER, helper.getBlockState(CONTROLLER).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        assertNothingFormed(helper);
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

    @GameTest(template = TEMPLATE)
    public static void staleFormedPartIsClaimableAndHeals(GameTestHelper helper) {
        // A part left FORMED without an owner (e.g. its controller vanished while the part's chunk was unloaded).
        buildI4(helper);
        BlockPos stale = memberPos(IEBlocks.ENGINE_CASING.get(), 0);
        helper.setBlock(stale, helper.getBlockState(stale).setValue(MultiblockFormation.FORMED, FormedState.of(FACING)));

        // Healing path: a random tick on an ownerless formed part clears FORMED.
        MultiblockParts.randomTick(helper.getBlockState(stale), helper.getLevel(), helper.absolutePos(stale));
        helper.assertTrue(!formed(helper, stale), "stale part did not heal");

        // Claim path: formation is not blocked by an ownerless formed part.
        helper.setBlock(stale, helper.getBlockState(stale).setValue(MultiblockFormation.FORMED, FormedState.of(FACING)));
        helper.assertTrue(form(helper) instanceof MultiblockFormation.FormResult.Formed, "stale part blocked formation");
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
