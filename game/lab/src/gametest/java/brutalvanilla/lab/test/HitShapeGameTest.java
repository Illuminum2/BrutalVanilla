package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.Collection;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server game tests of the hit shape on the lab bison: its size from the card, the box lowered while sleep holds and
 * stood up after, never into a block, and hits on the part at its head end. They run with
 * {@code ./gradlew :lab:runGameTest}.
 */
public final class HitShapeGameTest {
	private static final int FLOOR_Y = 1;
	private static final int FLOOR_SIZE = 8;
	/** The bison stands here facing south (+z): its head part reaches 1.3 blocks south of it. */
	private static final Vec3 AT = new Vec3(4.0, 2.0, 3.5);
	/** Clearly in the head part (0.8 to 1.3 out) and clearly out of the centre box (0.5 out). */
	private static final double HEAD = 1.1;
	private static final float EPSILON = 1e-4F;
	/** Ticks of sleep before its loop section (4.0 s) is reached: still on its way down. */
	private static final int SLEEP_GOING_DOWN = 70;
	/** Ticks of sleep well into its loop section. */
	private static final int SLEEP_HOLDING = 90;

	/** The box is the card's width (1.0) and height (1.8). */
	@GameTest
	public void sizeIsTheCards(GameTestHelper helper) {
		Bison bison = spawn(helper);
		helper.assertTrue(Math.abs(bison.getBbWidth() - BisonPlay.SIZE.width()) < EPSILON,
				"width " + bison.getBbWidth() + ", the card says " + BisonPlay.SIZE.width());
		helper.assertTrue(Math.abs(bison.getBbHeight() - BisonPlay.SIZE.height()) < EPSILON,
				"height " + bison.getBbHeight() + ", the card says " + BisonPlay.SIZE.height());
		helper.assertTrue(bison.hitParts().size() == 2, "a bison has " + bison.hitParts().size() + " hit parts");
		helper.succeed();
	}

	/** Sleep keeps the standing box on its way down, lowers it to 1.4 while it holds and stands it up on release. */
	@GameTest(maxTicks = 200)
	public void sleepLowersTheBoxWhileItHolds(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.start("sleep");
		helper.startSequence()
				.thenExecuteAfter(SLEEP_GOING_DOWN, () -> assertHeight(helper, bison, 1.8F, "on the way down"))
				.thenExecuteAfter(SLEEP_HOLDING - SLEEP_GOING_DOWN, () -> {
					helper.assertTrue(bison.phase() == Phase.HOLD, "sleep not holding but " + bison.phase());
					assertHeight(helper, bison, 1.4F, "while sleep holds");
					helper.assertTrue(bison.hitParts().getFirst().getYsize() < 1.5, "the parts did not lower");
					bison.release();
				})
				.thenExecuteAfter(1, () -> assertHeight(helper, bison, 1.8F, "after the release"))
				.thenSucceed();
	}

	/** An action with no height (graze) keeps the standing box while it holds. */
	@GameTest(maxTicks = 100)
	public void actionWithoutHeightKeepsTheBox(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.start("graze");
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(bison.phase() == Phase.HOLD, "graze not holding but " + bison.phase());
			assertHeight(helper, bison, 1.8F, "while graze holds");
			helper.succeed();
		});
	}

	/** Released under a slab that leaves room lying but not standing, the box stays low until the slab is gone. */
	@GameTest(maxTicks = 200)
	public void doesNotStandUpIntoABlock(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.start("sleep");
		BlockPos above = BlockPos.containing(AT.x, AT.y + 1.0, AT.z);
		helper.startSequence()
				.thenExecuteAfter(SLEEP_HOLDING, () -> {
					helper.setBlock(above, Blocks.SMOOTH_STONE_SLAB.defaultBlockState()
							.setValue(SlabBlock.TYPE, SlabType.TOP));
					bison.release();
				})
				.thenExecuteAfter(5, () -> assertHeight(helper, bison, 1.4F, "under the slab"))
				.thenExecuteAfter(1, () -> helper.setBlock(above, Blocks.AIR))
				.thenExecuteAfter(2, () -> assertHeight(helper, bison, 1.8F, "once the slab is gone"))
				.thenSucceed();
	}

	/** A pick straight down onto the head end hits the bison; the same distance off its side does not. */
	@GameTest
	public void pickHitsTheHeadEnd(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Entity viewer = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(0.5, 2.0, 0.5));
		Vec3 head = helper.absoluteVec(AT.add(0.0, 0.0, HEAD));
		Vec3 side = helper.absoluteVec(AT.add(HEAD, 0.0, 0.0));
		helper.assertTrue(pick(viewer, head) == bison, "the pick missed the head end");
		helper.assertTrue(pick(viewer, side) == null, "the pick hit beside the bison");
		helper.assertTrue(reach(viewer, head) == 1, "the reach missed the head end");
		helper.succeed();
	}

	/** An arrow dropped onto the head end hurts the bison. */
	@GameTest(maxTicks = 60)
	public void arrowHitsTheHeadEnd(GameTestHelper helper) {
		Bison bison = spawn(helper);
		dropArrow(helper, AT.add(0.0, 0.0, HEAD));
		helper.succeedWhen(() -> helper.assertTrue(bison.getHealth() < bison.getMaxHealth(), "not hurt yet"));
	}

	/** An arrow dropped the same distance off the bison's side misses it. */
	@GameTest(maxTicks = 60)
	public void arrowMissesBesideTheBody(GameTestHelper helper) {
		Bison bison = spawn(helper);
		dropArrow(helper, AT.add(HEAD, 0.0, 0.0));
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(bison.getHealth() == bison.getMaxHealth(), "an arrow beside the bison hurt it");
			helper.succeed();
		});
	}

	private static void assertHeight(GameTestHelper helper, Bison bison, float height, String when) {
		helper.assertTrue(Math.abs(bison.getBbHeight() - height) < EPSILON,
				"height " + bison.getBbHeight() + " " + when + ", expected " + height);
	}

	/** What a ray from 4 blocks above {@code at} straight down to it picks, as the crosshair does. */
	private static @Nullable Entity pick(Entity viewer, Vec3 at) {
		Vec3 from = at.add(0.0, 4.0, 0.0);
		AABB area = new AABB(from, at).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(viewer, from, at, area, e -> e instanceof Bison, 100.0);
		return hit == null ? null : hit.getEntity();
	}

	/** How many bison a spear's reach straight down onto {@code at} finds. */
	private static int reach(Entity viewer, Vec3 at) {
		Vec3 from = at.add(0.0, 4.0, 0.0);
		Collection<EntityHitResult> hits = ProjectileUtil.getManyEntityHitResult(viewer.level(), viewer, from, at,
				new AABB(from, at).inflate(1.0), e -> e instanceof Bison, 0.0F, ClipContext.Block.COLLIDER, false,
				true);
		return hits.size();
	}

	private static void dropArrow(GameTestHelper helper, Vec3 at) {
		Vec3 from = helper.absoluteVec(at.add(0.0, 3.0, 0.0));
		Arrow arrow = new Arrow(helper.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
		arrow.setDeltaMovement(0.0, -1.5, 0.0);
		helper.getLevel().addFreshEntity(arrow);
	}

	/** The bison on the floor, facing south (+z). */
	private static Bison spawn(GameTestHelper helper) {
		for (int x = 0; x < FLOOR_SIZE; x++) {
			for (int z = 0; z < FLOOR_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.STONE);
			}
		}
		Bison bison = helper.spawnWithNoFreeWill(LabMod.BISON, AT);
		Vec3 at = helper.absoluteVec(AT);
		bison.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		bison.setYBodyRot(0.0F);
		bison.setYHeadRot(0.0F);
		return bison;
	}
}
