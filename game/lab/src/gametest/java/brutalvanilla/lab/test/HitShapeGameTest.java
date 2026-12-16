package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.Collection;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 * stood up after, never into a block, hits on its head and rump parts (from the card's {@code [hit]}: the head from
 * 0.8 to 1.5 above the ground, 0.45 to 1.65 ahead; the rump from 0.7 to 1.45, 0.4 to 1.0 behind), and the parts
 * following its facing and its lowered body; and hits on the far end of the woolly rhinoceros, the longest lab mob,
 * whose derived head part reaches 1.1 past its box, and of one as large as the orca's reach.
 * They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class HitShapeGameTest {
	private static final int FLOOR_Y = 1;
	private static final int FLOOR_SIZE = 8;
	/** The bison stands here facing south (+z): its head part reaches 1.65 blocks south of it. */
	private static final Vec3 AT = new Vec3(4.0, 2.0, 3.5);
	/** Clearly in the head part (0.45 to 1.65 out) and clearly out of the centre box (0.5 out). */
	private static final double HEAD = 1.1;
	/** Clearly in the rump part (0.4 to 1.0 behind) and out of the centre box. */
	private static final double RUMP = -0.8;
	/** Under the head, between the front legs and the chin (0.8): no part there. */
	private static final double LOW = 0.4;
	/** At the head's height, and at the rump's. */
	private static final double HEAD_HEIGHT = 1.2;
	private static final double RUMP_HEIGHT = 1.1;
	/** At the grazing head's height: the card's graze puts the head part from 0.05 to 1.0 while it holds. */
	private static final double GRAZING_HEIGHT = 0.5;
	/** Ticks of graze well into its loop section (1.35 s to 3.75 s). */
	private static final int GRAZE_HOLDING = 60;
	private static final float EPSILON = 1e-4F;
	/** Ticks of sleep before its loop section (4.0 s) is reached: still on its way down. */
	private static final int SLEEP_GOING_DOWN = 70;
	/** Ticks of sleep well into its loop section. */
	private static final int SLEEP_HOLDING = 90;
	/**
	 * The woolly rhinoceros's head part (3.4 long, a box 1.2 wide: derived, 0.5 to 1.7 ahead) just short of its end,
	 * 1.05 past the box: beyond the block around a ray within which vanilla looks for entities.
	 */
	private static final double RHINO_TIP = 1.65;
	/** A rhinoceros this much larger reaches 2.64 past its box, as far as the orca's 2.625. */
	private static final double ORCA_SCALE = 2.4;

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

	/**
	 * While graze holds, a pick across at the grazing head's height hits and one at the standing head's height misses;
	 * once released, the head part is back at standing height.
	 */
	@GameTest(maxTicks = 100)
	public void headPartFollowsTheGrazingHead(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Entity viewer = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(0.5, 2.0, 0.5));
		bison.start("graze");
		helper.startSequence()
				.thenExecuteAfter(GRAZE_HOLDING, () -> {
					helper.assertTrue(bison.phase() == Phase.HOLD, "graze not holding but " + bison.phase());
					helper.assertTrue(pickAcross(helper, viewer, HEAD, GRAZING_HEIGHT) == bison,
							"the pick at the grazing head missed");
					helper.assertTrue(pickAcross(helper, viewer, HEAD, HEAD_HEIGHT) == null,
							"the pick at the standing head's height hit while grazing");
					bison.release();
				})
				.thenExecuteAfter(1, () -> {
					helper.assertTrue(pickAcross(helper, viewer, HEAD, HEAD_HEIGHT) == bison,
							"the pick at the head missed after the release");
					helper.assertTrue(pickAcross(helper, viewer, HEAD, GRAZING_HEIGHT) == null,
							"the pick under the head hit after the release");
				})
				.thenSucceed();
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

	/** A pick across the bison under its head misses; at the head's height it hits. Arrows alike. */
	@GameTest
	public void headPartDoesNotReachTheGround(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Entity viewer = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(0.5, 2.0, 0.5));
		helper.assertTrue(pickAcross(helper, viewer, HEAD, LOW) == null, "the pick under the head hit");
		helper.assertTrue(pickAcross(helper, viewer, HEAD, HEAD_HEIGHT) == bison, "the pick at the head missed");
		helper.succeed();
	}

	/** An arrow shot across the bison under its head misses it. */
	@GameTest(maxTicks = 60)
	public void arrowUnderTheHeadMisses(GameTestHelper helper) {
		Bison bison = spawn(helper);
		shootAcross(helper, HEAD, LOW);
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(bison.getHealth() == bison.getMaxHealth(), "an arrow under the head hurt it");
			helper.succeed();
		});
	}

	/** An arrow shot across the bison at its head's height hurts it. */
	@GameTest(maxTicks = 60)
	public void arrowAtTheHeadHits(GameTestHelper helper) {
		Bison bison = spawn(helper);
		shootAcross(helper, HEAD, HEAD_HEIGHT);
		helper.succeedWhen(() -> helper.assertTrue(bison.getHealth() < bison.getMaxHealth(), "not hurt yet"));
	}

	/** A pick across the rump hits; the same pick past the rump's end (1.2 behind) misses. */
	@GameTest
	public void pickHitsTheRump(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Entity viewer = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(0.5, 2.0, 0.5));
		helper.assertTrue(pickAcross(helper, viewer, RUMP, RUMP_HEIGHT) == bison, "the pick at the rump missed");
		helper.assertTrue(pickAcross(helper, viewer, -1.2, RUMP_HEIGHT) == null, "the pick past the rump hit");
		helper.assertTrue(pick(viewer, helper.absoluteVec(AT.add(0.0, 0.0, RUMP))) == bison, "the pick down missed");
		helper.succeed();
	}

	/** Turned a quarter (facing -x), the head part lies west of the bison, and nothing is left south of it. */
	@GameTest
	public void partsFollowTheYaw(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Vec3 at = helper.absoluteVec(AT);
		bison.snapTo(at.x, at.y, at.z, 90.0F, 0.0F);
		bison.setYBodyRot(90.0F);
		bison.setYHeadRot(90.0F);
		Entity viewer = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(0.5, 2.0, 0.5));
		helper.assertTrue(pick(viewer, helper.absoluteVec(AT.add(-HEAD, 0.0, 0.0))) == bison, "missed the head, west");
		helper.assertTrue(pick(viewer, helper.absoluteVec(AT.add(0.0, 0.0, HEAD))) == null, "hit south, where it was");
		helper.assertTrue(pick(viewer, helper.absoluteVec(AT.add(-RUMP, 0.0, 0.0))) == bison, "missed the rump, east");
		helper.succeed();
	}

	/** While sleep holds, both parts lie within the lowered box's height, 0.4 lower than standing. */
	@GameTest(maxTicks = 200)
	public void partsStayWithinTheLoweredBody(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.start("sleep");
		helper.runAfterDelay(SLEEP_HOLDING, () -> {
			helper.assertTrue(bison.phase() == Phase.HOLD, "sleep not holding but " + bison.phase());
			AABB box = bison.getBoundingBox();
			for (AABB part : bison.hitParts()) {
				helper.assertTrue(part.maxY <= box.maxY + EPSILON && part.minY >= box.minY - EPSILON,
						"a part " + part + " sticks out of the lowered box " + box);
			}
			AABB head = bison.hitParts().getFirst();
			helper.assertTrue(Math.abs(head.minY - box.minY - 0.4) < EPSILON
					&& Math.abs(head.maxY - box.minY - 1.1) < EPSILON, "the head part is not 0.4 to 1.1: " + head);
			helper.succeed();
		});
	}

	/** A pick, a spear's reach and an arrow straight down onto the far end of the rhinoceros's head hit it. */
	@GameTest(maxTicks = 60)
	public void longestMobIsHitAtItsFarEnd(GameTestHelper helper) {
		Grazer rhino = spawnRhino(helper);
		Entity viewer = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(0.5, 2.0, 0.5));
		Vec3 tip = helper.absoluteVec(AT.add(0.0, 0.0, RHINO_TIP));
		helper.assertTrue(pickDown(viewer, tip, 4.0) == rhino, "the pick missed the far end");
		helper.assertTrue(pickDown(viewer, tip.add(0.0, 0.0, 0.1), 4.0) == null, "the pick hit past the end");
		helper.assertTrue(reachDown(viewer, tip) == 1, "the reach missed the far end");
		dropArrow(helper, AT.add(0.0, 0.0, RHINO_TIP));
		helper.succeedWhen(() -> helper.assertTrue(rhino.getHealth() < rhino.getMaxHealth(), "not hurt yet"));
	}

	/** Scaled up to reach as far past its box as the orca, the rhinoceros is still picked at its far end. */
	@GameTest
	public void orcaReachIsFound(GameTestHelper helper) {
		Grazer rhino = spawnRhino(helper);
		rhino.getAttribute(Attributes.SCALE).setBaseValue(ORCA_SCALE);
		rhino.refreshDimensions();
		Entity viewer = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(0.5, 2.0, 0.5));
		double tip = RHINO_TIP * ORCA_SCALE;
		double past = tip - rhino.getBbWidth() / 2.0;
		helper.assertTrue(past > 2.5, "the far end is only " + past + " past the box");
		Vec3 at = helper.absoluteVec(AT.add(0.0, 0.0, tip));
		helper.assertTrue(pickDown(viewer, at, 6.0) == rhino, "the pick missed the far end, " + past + " past the box");
		helper.assertTrue(reachDown(viewer, at) == 1, "the reach missed the far end");
		helper.succeed();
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

	/** What a ray from 3 blocks west of the bison to 3 east picks, {@code along} its body at {@code height}. */
	private static @Nullable Entity pickAcross(GameTestHelper helper, Entity viewer, double along, double height) {
		Vec3 from = helper.absoluteVec(AT.add(-3.0, height, along));
		Vec3 to = helper.absoluteVec(AT.add(3.0, height, along));
		AABB area = new AABB(from, to).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(viewer, from, to, area, e -> e instanceof Bison, 100.0);
		return hit == null ? null : hit.getEntity();
	}

	/** What a ray from {@code above} blocks above {@code at} straight down to it picks, of the animated mobs. */
	private static @Nullable Entity pickDown(Entity viewer, Vec3 at, double above) {
		Vec3 from = at.add(0.0, above, 0.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(viewer, from, at, new AABB(from, at).inflate(1.0),
				e -> e instanceof AnimatedMob, 100.0);
		return hit == null ? null : hit.getEntity();
	}

	/** How many animated mobs a spear's reach from 6 blocks above {@code at} straight down to it finds. */
	private static int reachDown(Entity viewer, Vec3 at) {
		Vec3 from = at.add(0.0, 6.0, 0.0);
		return ProjectileUtil.getManyEntityHitResult(viewer.level(), viewer, from, at, new AABB(from, at).inflate(1.0),
				e -> e instanceof AnimatedMob, 0.0F, ClipContext.Block.COLLIDER, false, true).size();
	}

	/** The woolly rhinoceros at the bison's place, facing south (+z). */
	private static Grazer spawnRhino(GameTestHelper helper) {
		floor(helper);
		Grazer rhino = helper.spawnWithNoFreeWill(Species.WOOLLY_RHINOCEROS, AT);
		Vec3 at = helper.absoluteVec(AT);
		rhino.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		rhino.setYBodyRot(0.0F);
		rhino.setYHeadRot(0.0F);
		return rhino;
	}

	/** How many bison a spear's reach straight down onto {@code at} finds. */
	private static int reach(Entity viewer, Vec3 at) {
		Vec3 from = at.add(0.0, 4.0, 0.0);
		Collection<EntityHitResult> hits = ProjectileUtil.getManyEntityHitResult(viewer.level(), viewer, from, at,
				new AABB(from, at).inflate(1.0), e -> e instanceof Bison, 0.0F, ClipContext.Block.COLLIDER, false,
				true);
		return hits.size();
	}

	/**
	 * An arrow falling onto {@code at} from 3.2 blocks above: not a whole number of its 1.5-block steps, so no step
	 * ends exactly on a part's top face (the head part's top is 1.5).
	 */
	private static void dropArrow(GameTestHelper helper, Vec3 at) {
		Vec3 from = helper.absoluteVec(at.add(0.0, 3.2, 0.0));
		Arrow arrow = new Arrow(helper.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
		arrow.setDeltaMovement(0.0, -1.5, 0.0);
		helper.getLevel().addFreshEntity(arrow);
	}

	/** An arrow shot east across the bison from 2.5 blocks west of it, {@code along} its body at {@code height}. */
	private static void shootAcross(GameTestHelper helper, double along, double height) {
		Vec3 from = helper.absoluteVec(AT.add(-2.5, height, along));
		Arrow arrow = new Arrow(helper.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
		arrow.setDeltaMovement(1.5, 0.0, 0.0);
		helper.getLevel().addFreshEntity(arrow);
	}

	/** The bison on the floor, facing south (+z). */
	private static Bison spawn(GameTestHelper helper) {
		floor(helper);
		Bison bison = helper.spawnWithNoFreeWill(LabMod.BISON, AT);
		Vec3 at = helper.absoluteVec(AT);
		bison.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		bison.setYBodyRot(0.0F);
		bison.setYHeadRot(0.0F);
		return bison;
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < FLOOR_SIZE; x++) {
			for (int z = 0; z < FLOOR_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.STONE);
			}
		}
	}
}
