package brutalvanilla.lab.test;

import brutalvanilla.kit.BodyTurn;
import brutalvanilla.kit.ClimbDriver;
import brutalvanilla.kit.ClimbRoutine;
import brutalvanilla.kit.Grip;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.kit.Surface;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.BrownThroatedSlothClimb;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.LongStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Climbing up a trunk and living in the crown, by the species' own plans. */
public final class ClimbGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The grass, the lowest log over it and the trunk's column. */
	private static final int GRASS = 1, FOOT = 2, TRUNK = 12;
	private static final int LOGS = 4;
	/** Blocks the {@link #stilts} hold a trunk above the ground. */
	private static final int STILTS = 4;
	/** Blocks an animal may read in one tick. */
	private static final int MOST_READS = 2500;
	/** The logs of a {@link #fork}. */
	private static final int LOW = 3;
	/** Over the leaves on the {@link #branch}. */
	private static final int ON_BRANCH = FOOT + 6;
	/** Ticks an animal has to turn along the branch it got onto, and blocks of its muzzle and rump that may stick out. */
	private static final int SETTLES = 40;
	private static final double ENDS = 0.3;
	/** The bear's length on its card, in blocks. */
	private static final double BEAR_LENGTH = 2.1;
	/** The widest an edge may be off the underside that slides over it, in body lengths: 0.08 blocks for the bear. */
	private static final double GAP = 0.04;
	/** Beside the trunk at {@link #BESIDE}, head up. */
	private static final Surface UP_THE_TRUNK = new Surface(Direction.WEST, Direction.UP);
	/** On the grass beside the trunk, and on top of the crown. */
	private static final Vec3 BESIDE = new Vec3(TRUNK + 1.5, FOOT, TRUNK + 0.5);
	private static final Vec3 TOP = new Vec3(TRUNK + 0.5, FOOT + LOGS + 2, TRUNK + 0.5);

	/** On the wide layers of the crown, just over their edge: the leaves carry it, but not under its middle. */
	private static final Vec3 RIM = new Vec3(TRUNK + 0.5, FOOT + LOGS, TRUNK - 2.1);

	/** Hungry on the ground, the sloth climbs up through the leaves, eats them and sleeps on them. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theSlothFeedsAndSleepsInTheCrown(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, BESIDE);
		sloth.automatic("day");
		var seen = new TreeSet<String>();
		helper.onEachTick(() -> seen.add(sloth.behaviour() + ": " + sloth.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sloth.behaviour().equals("climb") && sloth.gait().equals("climb")
						&& sloth.isNoGravity(), "does not climb: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "browse") && onLeaves(helper, sloth),
						"does not feed in the crown: " + seen))
				.thenExecute(() -> {
					helper.assertFalse(sloth.isNoGravity(), "has no gravity on the leaves");
					sloth.automatic("night");
				})
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "sleep") && onLeaves(helper, sloth),
						"does not sleep in the crown: " + seen))
				.thenExecute(() -> helper.assertTrue(sloth.getHealth() == sloth.getMaxHealth(), "was hurt: " + seen))
				.thenSucceed();
	}

	/** Half as big, a young one climbs to the crown, sleeps there as the grown do and grows up in its sleep. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 32)
	public void aYoungSlothSleepsInTheCrown(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, BESIDE);
		sloth.setForm(LabAnimal.YOUNG);
		sloth.automatic("night");
		Runnable sleeps = () -> helper.assertTrue(holds(sloth, "sleep") && onLeaves(helper, sloth),
				"does not sleep in the crown: " + sloth.behaviour() + ", " + sloth.reason());
		helper.startSequence()
				.thenWaitUntil(sleeps)
				.thenExecute(() -> helper.assertTrue(sloth.growUp(), "has no room to grow up in the crown"))
				.thenExecuteFor(40, sleeps)
				.thenSucceed();
	}

	/** On the grass a few blocks from the tree it crawls to the trunk, at its crawl, and climbs it. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theSlothCrawlsToItsTree(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		sloth.automatic("morning");
		Vec3[] from = {null};
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(sloth.behaviour() + ": " + sloth.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sloth.behaviour().equals("crawl") && sloth.gait().equals("walk"),
						"does not crawl: " + seen))
				.thenExecute(() -> from[0] = sloth.position())
				.thenExecuteAfter(200, () -> {
					double went = sloth.position().distanceTo(from[0]);
					helper.assertTrue(went > 0.3 && went < 0.9, "crawled " + went + " blocks in 10 s");
				})
				.thenWaitUntil(() -> helper.assertTrue(sloth.behaviour().equals("climb") && sloth.isNoGravity(),
						"does not climb: " + seen))
				.thenSucceed();
	}

	/** Dropped into a pool it swims to land, unhurt, and crawls on from there. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 32)
	public void theSlothSwimsOutOfAPool(GameTestHelper helper) {
		ground(helper);
		for (int x = 8; x <= 16; x++) {
			for (int z = 8; z <= 16; z++) {
				helper.setBlock(x, GRASS, z, Blocks.WATER);
			}
		}
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, new Vec3(12.5, GRASS + 0.3, 12.5));
		sloth.automatic("morning");
		boolean[] swum = {false};
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> {
			swum[0] |= sloth.isInWater() && sloth.behaviour().equals("swim") && sloth.gait().equals("swim");
			seen.add(sloth.behaviour() + ": " + sloth.reason());
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!sloth.isInWater() && sloth.onGround()
						&& sloth.behaviour().equals("crawl"), "not ashore: " + seen))
				.thenExecute(() -> {
					helper.assertTrue(swum[0], "never swam: " + seen);
					helper.assertTrue(sloth.getHealth() == sloth.getMaxHealth(), "was hurt: " + seen);
				})
				.thenSucceed();
	}

	/** Hit in its sleep up in the crown, the sloth wakes, swipes once at who hit it and stays in its tree. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theSlothSwipesAtWhatHitIt(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, TOP);
		sloth.automatic("night");
		// The hit would knock it off this small crown.
		sloth.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		var husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, TOP.add(1, 0, 0));
		int[] swipes = {0};
		boolean[] swiping = {false};
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> {
			seen.add(sloth.behaviour() + ": " + sloth.reason());
			boolean now = sloth.action() != null && sloth.action().name().equals("attack");
			swipes[0] += now && !swiping[0] ? 1 : 0;
			swiping[0] = now;
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "sleep"), "does not sleep: " + seen))
				.thenExecute(() -> {
					helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "struck unprovoked: " + seen);
					sloth.hurtServer(helper.getLevel(), sloth.damageSources().mobAttack(husk), 1);
				})
				.thenWaitUntil(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "strikes nothing: " + seen))
				.thenExecuteAfter(120, () -> {
					helper.assertTrue(swipes[0] == 1, "swiped " + swipes[0] + " times: " + seen);
					helper.assertFalse(sloth.behaviour().equals("defend"), "still at it: " + seen);
					helper.assertTrue(onLeaves(helper, sloth), "left its tree: " + seen);
				})
				.thenSucceed();
	}

	/** Hit in its sleep it stays awake while what hit it is near, and for 10 seconds after. Its own plan without the hang, which would put its sleep off. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theSlothStaysAwakeAfterAHit(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, TOP);
		sloth.manual();
		ClimbRoutine own = BrownThroatedSlothClimb.ROUTINE;
		ClimbDriver driver = new ClimbDriver(new ClimbRoutine(own.climb(), own.wander(), own.minutes(), own.feed(), own.rest(),
				own.recovery(), own.crawl(), own.swim(), own.defend(), null), sloth, GroundSite.GRASS, 1);
		driver.drives(0, 0.9, false);
		helper.onEachTick(() -> driver.tick(LabAnimal.NIGHT));
		sloth.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		var husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, TOP.add(1, 0, 0));
		long[] left = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "sleep"), "does not sleep: " + driver.reason()))
				.thenExecute(() -> sloth.hurtServer(helper.getLevel(), sloth.damageSources().mobAttack(husk), 1))
				.thenWaitUntil(() -> helper.assertFalse(holds(sloth, "sleep"), "sleeps on: " + driver.reason()))
				.thenExecuteFor(300, () -> {
					driver.drives(0, 0.9, false);
					helper.assertFalse(holds(sloth, "sleep"), "asleep beside what hit it: " + driver.reason());
				})
				.thenExecute(() -> {
					husk.discard();
					left[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "sleep"), "does not sleep again since tick " + left[0] + ": " + driver.reason()))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - left[0] >= 190, "slept again too soon"))
				.thenSucceed();
	}

	/** Never hit, tired beside a wolf it does not lie down, and does 10 seconds after that one is gone. Its plan without the hang. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theSlothDoesNotLieDownBesideAThreat(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, TOP);
		sloth.manual();
		ClimbRoutine own = BrownThroatedSlothClimb.ROUTINE;
		ClimbDriver driver = new ClimbDriver(new ClimbRoutine(own.climb(), own.wander(), own.minutes(), own.feed(),
				own.rest(), own.recovery(), own.crawl(), own.swim(), own.defend(), null), sloth, GroundSite.GRASS, 1);
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, TOP.add(3, 0, 0));
		wolf.setNoGravity(true);
		helper.onEachTick(() -> {
			driver.drives(0, 0.9, false);
			driver.tick(LabAnimal.NIGHT);
		});
		long[] left = {0};
		helper.startSequence()
				.thenExecuteFor(300, () -> helper.assertFalse(sloth.action() != null && sloth.action().name().equals("sleep"),
						"lies down beside a wolf: " + driver.reason()))
				.thenExecute(() -> {
					helper.assertTrue(driver.reason().contains("a threat near"), "awake for another reason: " + driver.reason());
					wolf.discard();
					left[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "sleep"), "does not sleep: " + driver.reason()))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - left[0] >= 190, "slept too soon"))
				.thenSucceed();
	}

	/** The sloth's plan with a short sleep. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aClimbersBrokenSleepTakesOffItsShare(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, TOP);
		sloth.manual();
		sloth.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		ClimbRoutine own = BrownThroatedSlothClimb.ROUTINE;
		var rest = own.rest();
		int hold = 200;
		ClimbDriver driver = new ClimbDriver(new ClimbRoutine(own.climb(), own.wander(), own.minutes(), own.feed(),
				new GroundPlan.Rest(new GroundPlan.Action(rest.action().name(), rest.action().clip(),
						new GroundPlan.Duration(hold, hold)), rest.tiredAbove(), rest.time(), rest.either(), rest.hurry(),
						rest.wakeAbove(), rest.at()),
				own.recovery(), own.crawl(), own.swim(), own.defend(), own.hang()), sloth, GroundSite.GRASS, 1);
		driver.drives(0, 0.9, false);
		helper.onEachTick(() -> driver.tick(LabAnimal.NIGHT));
		BrokenSleep.takesOffItsShare(helper, () -> holds(sloth, "sleep"), hold, () -> sloth.hurtServer(helper.getLevel(),
				sloth.damageSources().mobAttack(helper.spawnWithNoFreeWill(EntityTypes.HUSK, TOP.add(1, 0, 0))), 1),
				() -> driver.needs().tired());
	}

	/** Now and then it moves on to another place of the crown, at its climb, and stays up there. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theSlothWandersAboutTheCrown(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, TOP);
		sloth.automatic("idle");
		Vec3[] from = {null};
		int[] moved = {0};
		helper.startSequence()
				.thenWaitUntil(() -> {
					helper.assertTrue(sloth.behaviour().equals("wander"), sloth.behaviour() + ": " + sloth.reason());
					from[0] = sloth.position();
				})
				.thenExecuteFor(20, () -> {
					double step = sloth.position().distanceTo(from[0]);
					from[0] = sloth.position();
					helper.assertTrue(step <= 0.26 / 20 + 1.0E-3, "went " + step + " blocks in a tick");
					moved[0] += step > 0 ? 1 : 0;
				})
				.thenExecute(() -> helper.assertTrue(moved[0] > 10, "moved in " + moved[0] + " ticks of 20"))
				.thenWaitUntil(() -> helper.assertTrue(!sloth.behaviour().equals("wander") && onLeaves(helper, sloth)
						&& !sloth.isNoGravity(), "not at another place: " + sloth.reason()))
				.thenSucceed();
	}

	/** Idle in its crown it climbs down under the leaves, hangs there by its claws and climbs back up. */
	@GameTest(structure = PAD, maxTicks = 5200, padding = 32)
	public void theSlothHangsUnderABranch(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, TOP);
		sloth.automatic("morning");
		var seen = new LinkedHashSet<String>();
		int[] held = {0};
		helper.onEachTick(() -> {
			seen.add(sloth.behaviour() + ": " + sloth.reason());
			if (sloth.action() != null && sloth.action().name().equals("hang")) {
				BlockPos feet = sloth.blockPosition();
				// The clip grips the underside of the block above; under it are free air and no trunk to be in the way.
				helper.assertTrue(helper.getLevel().getBlockState(feet.above()).is(BlockTags.LEAVES)
						&& helper.getLevel().getBlockState(feet).isAir() && sloth.position().equals(Vec3.atBottomCenterOf(feet))
						&& sloth.isNoGravity(), "hangs from nothing at " + sloth.position() + ": " + seen);
				held[0] += sloth.phase() == Phase.HOLD ? 1 : 0;
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sloth.behaviour().equals("hang") && sloth.gait().equals("climb"),
						"does not go to hang: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "hang"), "does not hang: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(sloth.behaviour().equals("climb"), "does not climb back: " + seen))
				.thenExecute(() -> helper.assertTrue(held[0] >= 600, "hung only " + held[0] + " ticks"))
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, sloth) && !sloth.isNoGravity(), "not back up: " + seen))
				.thenExecute(() -> helper.assertTrue(sloth.getHealth() == sloth.getMaxHealth(), "was hurt: " + seen))
				.thenSucceed();
	}

	/** Saved while it hangs, it still holds on after the load and climbs back up instead of falling out of its tree. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void aReloadedSlothDoesNotFallFromItsBranch(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, TOP);
		sloth.automatic("morning");
		LabAnimal[] copy = {null};
		double[] hung = {0};
		helper.onEachTick(() -> {
			if (copy[0] != null) {
				helper.assertTrue(copy[0].getY() >= hung[0] - 1.0E-3, "fell to " + copy[0].position());
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "hang"), sloth.behaviour() + ": " + sloth.reason()))
				.thenExecute(() -> {
					hung[0] = sloth.getY();
					copy[0] = NeedsGameTest.reload(helper, sloth);
				})
				.thenWaitUntil(() -> helper.assertTrue(copy[0].getY() > hung[0] + 1 && onLeaves(helper, copy[0])
						&& !copy[0].isNoGravity(), "not back up: " + copy[0].behaviour() + ", " + copy[0].reason()))
				.thenSucceed();
	}

	/** Its branch cut while it hangs, it lets go of the clip and climbs back to its crown. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theSlothLeavesABranchThatGoes(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, TOP);
		sloth.automatic("morning");
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(sloth.behaviour() + ": " + sloth.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "hang"), "does not hang: " + seen))
				.thenExecute(() -> helper.getLevel().setBlockAndUpdate(sloth.blockPosition().above(),
						Blocks.AIR.defaultBlockState()))
				.thenExecuteAfter(2, () -> helper.assertTrue(sloth.reason().equals("its branch is gone"), "still hangs: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, sloth) && !sloth.isNoGravity(), "not back up: " + seen))
				.thenSucceed();
	}

	/** On a bare trunk there is no branch: it stays where it is. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theSlothOnABareTrunkDoesNotHang(GameTestHelper helper) {
		ground(helper);
		trunk(helper, LOGS);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, new Vec3(TRUNK + 0.5, FOOT + LOGS, TRUNK + 0.5));
		sloth.automatic("morning");
		Vec3 at = sloth.position();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sloth.reason().contains("no branch to hang under"), sloth.reason()))
				.thenExecuteFor(200, () -> helper.assertTrue(sloth.action() == null && sloth.position().distanceTo(at) < 0.1,
						sloth.behaviour() + ": " + sloth.reason()))
				.thenSucceed();
	}

	/** From the crown it climbs over its rim and round it onto the underside, and along that to where it hangs. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theSlothGoesToHangAlongTheUnderside(GameTestHelper helper) {
		branch(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, new Vec3(TRUNK + 2.5, ON_BRANCH, TRUNK + 0.5));
		sloth.automatic("morning");
		var sides = new ArrayList<Direction>();
		watchHold(helper, sloth, sides);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "hang"),
						"does not hang: " + sloth.behaviour() + ", " + sloth.reason() + ", " + sides))
				.thenExecute(() -> helper.assertTrue(sides.size() > 1 && sides.getLast() == Direction.UP
						&& sides.get(sides.size() - 2).getAxis().isHorizontal(), "not down a side and round it: " + sides))
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, sloth) && !sloth.isNoGravity(), "not back up: " + sides))
				.thenExecute(() -> helper.assertTrue(sides.getLast().getAxis().isHorizontal(), "not up a side: " + sides))
				.thenSucceed();
	}

	/** In a big closed crown with no branch near its rim it still finds the way, down along the trunk. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theSlothFindsItsBranchFromTheTopOfABigCrown(GameTestHelper helper) {
		ground(helper);
		BlockPos middle = new BlockPos(TRUNK, FOOT + 12, TRUNK);
		for (BlockPos at : BlockPos.betweenClosed(middle.offset(-8, -6, -8), middle.offset(8, 6, 8))) {
			BlockPos from = at.subtract(middle);
			if (Math.hypot(Math.hypot(from.getX(), from.getZ()), 1.3 * from.getY()) < 8) {
				helper.setBlock(at, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			}
		}
		trunk(helper, 17);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, Vec3.atBottomCenterOf(middle.above(7)));
		sloth.automatic("morning");
		helper.succeedWhen(() -> helper.assertTrue(holds(sloth, "hang"),
				"does not hang: " + sloth.behaviour() + ", " + sloth.reason() + " at " + helper.relativeVec(sloth.position())));
	}

	/**
	 * On a wide closed crown the only way down is far off, along a trunk two logs thick: it looks for it over several
	 * thinks, none of them dear, goes to hang there and comes back up.
	 */
	@GameTest(structure = PAD, maxTicks = 8000, padding = 48)
	public void theSlothLooksOverAWideCrownInTurns(GameTestHelper helper) {
		Walls.open(helper);
		ground(helper);
		int under = FOOT + 6, top = under + 3, reach = 20;
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				boolean trunk = (dx == 8 || dx == 9) && (dz == 8 || dz == 9);
				for (int y = trunk ? FOOT : under; y < top; y++) {
					helper.setBlock(TRUNK + dx, y, TRUNK + dz, trunk && y < top - 1 ? Blocks.OAK_LOG.defaultBlockState()
							: Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				}
			}
		}
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, new Vec3(TRUNK + 0.5, top, TRUNK + 0.5));
		sloth.automatic("morning");
		TickCost cost = TickCost.watch(sloth);
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(sloth.behaviour() + ": " + sloth.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "hang"), "does not hang: " + seen))
				.thenExecute(() -> helper.assertTrue(cost.mostReads <= MOST_READS,
						"read " + cost.mostReads + " blocks in one tick on its way down"))
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, sloth) && !sloth.isNoGravity(), "not back up: " + seen))
				.thenExecute(() -> {
					TickCost.forget(List.of(sloth));
					helper.assertTrue(cost.mostReads <= MOST_READS, "read " + cost.mostReads + " blocks in one tick");
					helper.assertTrue(seen.stream().anyMatch(did -> did.contains("looks for a branch")),
							"found it at the first look, which proves nothing: " + seen);
				})
				.thenSucceed();
	}

	/** Up its trunk, over the corner to the underside of a branch and round its edge up onto the leaves. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theSlothClimbsRoundTheCornersOfABranch(GameTestHelper helper) {
		branch(helper);
		LabAnimal sloth = holding(helper, new Vec3(TRUNK + 1.25, FOOT + 1, TRUNK + 0.5), Direction.WEST, Direction.UP);
		var sides = new ArrayList<Direction>();
		watchHold(helper, sloth, sides);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, sloth) && !sloth.isNoGravity(),
						"not up: " + sloth.reason() + ", " + sides))
				.thenExecute(() -> helper.assertTrue(sides.size() >= 3 && sides.subList(0, 2).equals(
						List.of(Direction.WEST, Direction.UP)) && sides.get(2).getAxis().isHorizontal(), "held on to " + sides))
				.thenExecute(() -> helper.assertTrue(sloth.getHealth() == sloth.getMaxHealth(), "was hurt: " + sides))
				.thenSucceed();
	}

	/** Two at the same place on the bark climb on; here, with leaves on one side only, they used to push each other for ever. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void twoSlothsClimbRoundABranchTogether(GameTestHelper helper) {
		ground(helper);
		for (int dx = -1; dx <= 4; dx++) {
			for (int dz = -2; dz <= 0; dz++) {
				helper.setBlock(TRUNK + dx, ON_BRANCH - 1, TRUNK + dz,
						Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			}
		}
		trunk(helper, 6);
		for (int dx = 1; dx <= 3; dx++) {
			helper.setBlock(TRUNK + dx, ON_BRANCH - 2, TRUNK, Blocks.OAK_LOG);
		}
		Vec3 at = new Vec3(TRUNK + 1.25, FOOT + 1, TRUNK + 0.5);
		List<LabAnimal> sloths = List.of(holding(helper, at, Direction.WEST, Direction.UP),
				holding(helper, at, Direction.WEST, Direction.UP));
		sloths.getFirst().setForm("male");
		sloths.getLast().setForm(LabAnimal.YOUNG);
		helper.startSequence()
				.thenWaitUntil(() -> sloths.forEach(sloth -> helper.assertTrue(onLeaves(helper, sloth) && !sloth.isNoGravity(),
						"not up: " + sloth.reason())))
				.thenSucceed();
	}

	/** Loaded under a branch on its way, it holds on and climbs on up. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void aSlothReloadedUnderABranchClimbsOn(GameTestHelper helper) {
		branch(helper);
		LabAnimal first = holding(helper, new Vec3(TRUNK + 3.5, FOOT + 3, TRUNK + 0.5), Direction.UP, Direction.WEST);
		Vec3 start = first.position();
		LabAnimal[] copy = {null};
		helper.onEachTick(() -> {
			if (copy[0] != null) {
				helper.assertTrue(copy[0].getY() >= helper.absoluteVec(BESIDE).y + 1, "fell to " + copy[0].position());
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(first.position().distanceTo(start) > 0.5, "not along the branch"))
				.thenExecute(() -> {
					Surface under = first.surface();
					helper.assertTrue(under != null && under.towards() == Direction.UP, "not under it any more: " + under);
					copy[0] = NeedsGameTest.reload(helper, first);
					helper.assertTrue(under.equals(copy[0].surface()), "loaded turned to " + copy[0].surface());
				})
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, copy[0]) && !copy[0].isNoGravity(),
						"not up: " + copy[0].reason()))
				.thenSucceed();
	}

	/** The branch over it gone with all it could reach, it falls. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aSlothFallsWithItsBranch(GameTestHelper helper) {
		branch(helper);
		LabAnimal sloth = holding(helper, new Vec3(TRUNK + 3.5, FOOT + 3, TRUNK + 0.5), Direction.UP, Direction.WEST);
		helper.startSequence()
				.thenExecuteFor(20, () -> helper.assertTrue(sloth.isNoGravity(), "does not hold on"))
				.thenExecute(() -> {
					for (int dx = 1; dx <= 4; dx++) {
						for (int dz = -1; dz <= 1; dz++) {
							helper.setBlock(TRUNK + dx, FOOT + 4, TRUNK + dz, Blocks.AIR);
							helper.setBlock(TRUNK + dx, FOOT + 5, TRUNK + dz, Blocks.AIR);
						}
					}
				})
				.thenWaitUntil(() -> helper.assertTrue(!sloth.isNoGravity() && sloth.onGround() && sloth.surface() == null,
						"did not fall: " + sloth.reason()))
				.thenSucceed();
	}

	/**
	 * Every tick: off its feet it holds on to a log or leaves, and is never far out in the air. Collects the sides in order,
	 * without the tops it bends over to.
	 */
	private static void watchHold(GameTestHelper helper, LabAnimal sloth, List<Direction> sides) {
		helper.onEachTick(() -> {
			Surface surface = sloth.surface();
			if (surface == null || surface.towards() == Direction.DOWN) {
				return;
			}
			if (sides.isEmpty() || sides.getLast() != surface.towards()) {
				sides.add(surface.towards());
			}
			helper.assertTrue(BlockPos.betweenClosedStream(sloth.getBoundingBox().inflate(0.5)).anyMatch(at ->
					helper.getLevel().getBlockState(at).is(BlockTags.LOGS)
							|| helper.getLevel().getBlockState(at).is(BlockTags.LEAVES)), "in the air at " + sloth.position());
		});
	}

	/** A sloth as if loaded while it held on to this side. */
	private static LabAnimal holding(GameTestHelper helper, Vec3 at, Direction towards, Direction heading) {
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, at);
		sloth.automatic("morning");
		return NeedsGameTest.reload(helper, sloth, tag -> {
			CompoundTag surface = new CompoundTag();
			surface.putString("towards", towards.getSerializedName());
			surface.putString("heading", heading.getSerializedName());
			tag.put("Surface", surface);
			tag.putBoolean("NoGravity", true);
		});
	}

	/** Its trunk felled under it, a climber falls and has its gravity back. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aClimberFallsWhenItsTrunkGoes(GameTestHelper helper) {
		ground(helper);
		trunk(helper, 6);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, BESIDE);
		sloth.automatic("morning");
		double foot = helper.absoluteVec(BESIDE).y;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sloth.getY() > foot + 2 && sloth.isNoGravity(), "not up the trunk"))
				.thenExecute(() -> {
					for (int y = 0; y < 6; y++) {
						helper.setBlock(TRUNK, FOOT + y, TRUNK, Blocks.AIR);
					}
				})
				.thenWaitUntil(() -> helper.assertTrue(!sloth.isNoGravity() && sloth.onGround() && sloth.getY() == foot,
						"did not fall, at " + (sloth.getY() - foot)))
				.thenExecute(() -> helper.assertTrue(sloth.behaviour().equals("idle"), "still " + sloth.behaviour()))
				.thenSucceed();
	}

	/** A wolf near, the squirrel runs to the trunk and up it, watches from there, and comes down hungry once it is gone. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theSquirrelFleesUpATreeAndComesDown(GameTestHelper helper) {
		tree(helper);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, new Vec3(TRUNK + 5.5, FOOT, TRUNK + 0.5));
		squirrel.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(TRUNK + 10.5, FOOT, TRUNK + 0.5));
		double foot = helper.absoluteVec(BESIDE).y;
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(squirrel.behaviour() + ": " + squirrel.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(squirrel.behaviour().equals("flee"), "does not flee: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(squirrel.behaviour().equals("climb")
						&& squirrel.gait().equals("climb") && squirrel.isNoGravity(), "does not climb: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(squirrel.behaviour().equals("alert") && onLeaves(helper, squirrel),
						"does not watch from the crown: " + seen))
				.thenExecuteFor(300, () -> helper.assertTrue(squirrel.getY() > foot + 3 && onLeaves(helper, squirrel),
						"left the crown: " + seen))
				.thenExecute(() -> {
					wolf.discard();
					squirrel.automatic("day");
				})
				.thenWaitUntil(() -> helper.assertTrue(squirrel.getY() == foot && squirrel.onGround()
						&& !squirrel.isNoGravity(), "did not come down: " + seen))
				.thenExecute(() -> helper.assertTrue(squirrel.getHealth() == squirrel.getMaxHealth(), "was hurt: " + seen))
				.thenSucceed();
	}

	/** A cat runs from a wolf up a tree and stays up there. With that gone and nothing to do it comes down, unhurt. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theDomesticCatFleesUpATreeAndComesDown(GameTestHelper helper) {
		aCatFleesUpATree(helper, Species.DOMESTIC_CAT, LabAnimal.MAIN);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOcelotFleesUpATreeAndComesDown(GameTestHelper helper) {
		aCatFleesUpATree(helper, Species.OCELOT, LabAnimal.MAIN);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aKittenFleesUpATreeAndComesDown(GameTestHelper helper) {
		aCatFleesUpATree(helper, Species.DOMESTIC_CAT, LabAnimal.YOUNG);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aYoungOcelotFleesUpATreeAndComesDown(GameTestHelper helper) {
		aCatFleesUpATree(helper, Species.OCELOT, LabAnimal.YOUNG);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theLynxFleesUpATreeAndComesDown(GameTestHelper helper) {
		aCatFleesUpATree(helper, Species.EURASIAN_LYNX, LabAnimal.MAIN);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aYoungLynxFleesUpATreeAndComesDown(GameTestHelper helper) {
		aCatFleesUpATree(helper, Species.EURASIAN_LYNX, LabAnimal.YOUNG);
	}

	/** The young of the heavy cats still get into any crown. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aLionCubFleesUpATreeAndComesDown(GameTestHelper helper) {
		aCatFleesUpATree(helper, Species.LION, LabAnimal.YOUNG);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aTigerCubFleesUpATreeAndComesDown(GameTestHelper helper) {
		aCatFleesUpATree(helper, Species.TIGER, LabAnimal.YOUNG);
	}

	/** Grown they are too heavy for it: from something heavier they get onto low wood, and come down once it is gone. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theLionFleesOntoLowWood(GameTestHelper helper) {
		aHeavyCatFleesOntoLowWood(helper, Species.LION);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theTigerFleesOntoLowWood(GameTestHelper helper) {
		aHeavyCatFleesOntoLowWood(helper, Species.TIGER);
	}

	private static void aHeavyCatFleesOntoLowWood(GameTestHelper helper, EntityType<? extends LabAnimal> type) {
		fork(helper);
		LabAnimal cat = helper.spawn(type, new Vec3(TRUNK + 5.5, FOOT, TRUNK + 0.5));
		cat.automatic("morning");
		LabAnimal bear = helper.spawnWithNoFreeWill(Species.POLAR_BEAR, new Vec3(TRUNK + 11.5, FOOT, TRUNK + 0.5));
		bear.manual();
		double fork = helper.absoluteVec(new Vec3(0, FOOT + LOW, 0)).y;
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(cat.behaviour() + ": " + cat.reason()));
		Set<String> along = standsAlongTheBranch(helper, cat);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.gait().equals("scramble") && cat.isNoGravity(),
						"does not scramble up: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(cat.getY() == fork && !cat.isNoGravity(), "not on the wood: " + seen))
				// Near enough for either to warn it.
				.thenExecute(() -> bear.setPos(helper.absoluteVec(new Vec3(TRUNK + 5.5, FOOT, TRUNK + 0.5))))
				.thenExecuteFor(300, () -> helper.assertTrue(cat.getY() == fork, "does not stay there: " + seen))
				.thenExecute(() -> {
					helper.assertTrue(along.contains("warn"), "does not warn up there: " + along);
					bear.discard();
					cat.automatic("morning");
				})
				.thenWaitUntil(() -> helper.assertTrue(along.contains("idle"), "does not idle up there: " + along))
				.thenWaitUntil(() -> isDown(helper, cat, seen))
				.thenSucceed();
	}

	private static void aCatFleesUpATree(GameTestHelper helper, EntityType<? extends LabAnimal> type, String form) {
		tree(helper);
		LabAnimal cat = helper.spawn(type, new Vec3(TRUNK + 5.5, FOOT, TRUNK + 0.5));
		cat.setForm(form);
		cat.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(TRUNK + 10.5, FOOT, TRUNK + 0.5));
		double foot = helper.absoluteVec(BESIDE).y;
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(cat.behaviour() + ": " + cat.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.gait().equals("scramble") && cat.isNoGravity(),
						"does not scramble up: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(!cat.behaviour().equals("climb") && !cat.isNoGravity()
						&& onLeaves(helper, cat), "does not stay in the crown: " + seen))
				.thenExecuteFor(300, () -> helper.assertTrue(cat.getY() > foot + 2, "came down to the wolf: " + seen))
				.thenExecute(() -> {
					wolf.discard();
					cat.automatic("morning");
				})
				.thenWaitUntil(() -> isDown(helper, cat, seen))
				.thenSucceed();
	}

	/** The trunk of a tall mangrove begins above its roots, as each grows them: a climber gets up over those and down again. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theSquirrelFleesUpAMangrove(GameTestHelper helper) {
		mangrove(helper, 1);
		fleesUpOverRoots(helper, Species.RED_SQUIRREL);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theSquirrelFleesUpAnotherMangrove(GameTestHelper helper) {
		mangrove(helper, 2);
		fleesUpOverRoots(helper, Species.RED_SQUIRREL);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theDomesticCatFleesUpAMangrove(GameTestHelper helper) {
		mangrove(helper, 3);
		fleesUpOverRoots(helper, Species.DOMESTIC_CAT);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOcelotFleesUpAMangrove(GameTestHelper helper) {
		mangrove(helper, 4);
		fleesUpOverRoots(helper, Species.OCELOT);
	}

	/** The same up roots that only touch at their corners, as a stilt-rooted tree of the library has them. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theSquirrelFleesUpATreeOnStilts(GameTestHelper helper) {
		stilts(helper);
		fleesUpOverRoots(helper, Species.RED_SQUIRREL);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theDomesticCatFleesUpATreeOnStilts(GameTestHelper helper) {
		stilts(helper);
		fleesUpOverRoots(helper, Species.DOMESTIC_CAT);
	}

	private static void fleesUpOverRoots(GameTestHelper helper, EntityType<? extends LabAnimal> type) {
		LabAnimal climber = helper.spawn(type, new Vec3(TRUNK + 8.5, FOOT, TRUNK + 0.5));
		climber.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(TRUNK + 12.0, FOOT, TRUNK + 0.5));
		double foot = helper.absoluteVec(BESIDE).y;
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(climber.behaviour() + ": " + climber.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!climber.behaviour().equals("climb") && !climber.isNoGravity()
						&& climber.onGround() && climber.getY() > foot + 2, "not up its trunk: " + seen))
				.thenExecute(() -> {
					wolf.discard();
					climber.automatic("morning");
				})
				.thenWaitUntil(() -> isDown(helper, climber, seen))
				.thenSucceed();
	}

	/** The lynx's plan has a flight alone, no alert to name what it does up there with the wolf in sight. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void oneWithNoAlertWatchesTheWolfFromItsTree(GameTestHelper helper) {
		tree(helper);
		LabAnimal lynx = helper.spawn(Species.EURASIAN_LYNX, new Vec3(TRUNK + 5.5, FOOT, TRUNK + 0.5));
		lynx.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(TRUNK + 10.5, FOOT, TRUNK + 0.5));
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(lynx.behaviour() + ": " + lynx.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!lynx.behaviour().equals("climb") && onLeaves(helper, lynx),
						"is not in the crown: " + seen))
				.thenExecute(() -> {
					wolf.setNoGravity(true);
					wolf.snapTo(lynx.position().add(3, 0.5, 0));
				})
				.thenWaitUntil(() -> helper.assertTrue(lynx.behaviour().equals("watch"), "does not watch: " + seen))
				.thenSucceed();
	}

	/** An ocelot could come after it up a tree, so a cat wary of one runs over the ground. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aCatFleesFromAClimberOnTheGround(GameTestHelper helper) {
		tree(helper);
		LabAnimal cat = helper.spawn(Species.DOMESTIC_CAT, new Vec3(TRUNK + 3.5, FOOT, TRUNK + 0.5));
		cat.automatic("morning");
		LabAnimal ocelot = helper.spawn(Species.OCELOT, new Vec3(TRUNK + 6.2, FOOT, TRUNK + 0.5));
		ocelot.automatic("morning");
		boolean[] fled = {false};
		helper.onEachTick(() -> {
			fled[0] |= cat.behaviour().equals("flee");
			helper.assertFalse(cat.behaviour().equals("climb"), "climbs from it: " + cat.reason());
		});
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(fled[0], "does not flee: " + cat.behaviour() + ", " + cat.reason());
			helper.succeed();
		});
	}

	/** A branch over every side of its trunk stops a hungry squirrel on its way up: it goes round it to the crown, then down to eat. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void aHungrySquirrelClimbsRoundABranch(GameTestHelper helper) {
		tree(helper);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(new BlockPos(TRUNK, FOOT + 2, TRUNK).relative(side), Blocks.OAK_LOG);
		}
		var seen = new LinkedHashSet<String>();
		LabAnimal squirrel = hungry(helper, seen);
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(TRUNK + 10.5, FOOT, TRUNK + 0.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(squirrel.isNoGravity(), "does not climb: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, squirrel) && !squirrel.isNoGravity(),
						"not in the crown: " + seen))
				.thenExecute(wolf::discard)
				.thenWaitUntil(() -> isDown(helper, squirrel, seen))
				.thenSucceed();
	}

	/** Under a roof with no way round it a hungry squirrel holds on while the wolf is there, and then comes down. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void aHungrySquirrelUnderARoofComesDown(GameTestHelper helper) {
		ground(helper);
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				helper.setBlock(TRUNK + dx, FOOT + 3, TRUNK + dz, Blocks.STONE);
			}
		}
		trunk(helper, 3);
		var seen = new LinkedHashSet<String>();
		LabAnimal squirrel = hungry(helper, seen);
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(TRUNK + 10.5, FOOT, TRUNK + 0.5));
		double foot = helper.absoluteVec(BESIDE).y;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(squirrel.getY() > foot + 1.5, "not up the trunk: " + seen))
				.thenExecuteFor(100, () -> helper.assertTrue(squirrel.getY() > foot + 1.5, "came down to the wolf: " + seen))
				.thenExecute(wolf::discard)
				.thenWaitUntil(() -> isDown(helper, squirrel, seen))
				.thenSucceed();
	}

	private static LabAnimal hungry(GameTestHelper helper, LinkedHashSet<String> seen) {
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, new Vec3(TRUNK + 5.5, FOOT, TRUNK + 0.5));
		squirrel.automatic("day");
		helper.onEachTick(() -> seen.add(squirrel.behaviour() + ": " + squirrel.reason()));
		return squirrel;
	}

	private static void isDown(GameTestHelper helper, LabAnimal squirrel, LinkedHashSet<String> seen) {
		helper.assertTrue(squirrel.getY() == helper.absoluteVec(BESIDE).y && squirrel.onGround() && !squirrel.isNoGravity(),
				"did not come down, at " + helper.relativeVec(squirrel.position()) + " on " + squirrel.getInBlockState()
						+ " over " + squirrel.getBlockStateOn() + ": " + seen);
		helper.assertTrue(squirrel.getHealth() == squirrel.getMaxHealth(), "was hurt: " + seen);
	}

	/** The client draws it by its surface: the bark, head up and head down, and none at the foot, in the crown or on the ground. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theSquirrelIsTurnedToItsTrunk(GameTestHelper helper) {
		tree(helper);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, new Vec3(TRUNK + 3.5, FOOT, TRUNK + 0.5));
		squirrel.automatic("tired");
		var seen = new LinkedHashSet<Surface>();
		Vec3[] before = {squirrel.position()};
		List<Surface> sides = new ArrayList<>();
		helper.onEachTick(() -> {
			bends(helper, squirrel, sides);
			Surface surface = squirrel.surface();
			Vec3 step = squirrel.position().subtract(before[0]);
			before[0] = squirrel.position();
			if (!squirrel.isNoGravity()) {
				helper.assertTrue(surface == null, "on its feet turned to " + surface);
			} else if (step.y != 0 && step.horizontalDistanceSqr() == 0
					&& (surface == null || surface.towards() != Direction.DOWN)) {
				helper.assertTrue(surface != null && surface.heading() == (step.y > 0 ? Direction.UP : Direction.DOWN),
						"moves " + step.y + " up turned to " + surface);
				seen.add(surface);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, squirrel) && !squirrel.isNoGravity(), "not up: " + seen))
				.thenExecute(() -> {
					helper.assertTrue(seen.equals(Set.of(UP_THE_TRUNK)), "went up on " + seen);
					squirrel.automatic("day");
				})
				.thenWaitUntil(() -> helper.assertTrue(squirrel.getY() == helper.absoluteVec(BESIDE).y && squirrel.onGround()
						&& !squirrel.isNoGravity(), "did not come down: " + seen))
				.thenExecute(() -> helper.assertTrue(seen.stream().anyMatch(s -> s.heading() == Direction.DOWN),
						"never head first down: " + seen))
				.thenSucceed();
	}

	/** At the top of a climb the body bends over the edge onto what it climbed and never stands up out of the tree. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theSlothBendsOverTheTopOfAnOak(GameTestHelper helper) {
		tree(helper);
		bendsOverTheTop(helper, Species.BROWN_THROATED_SLOTH, "day");
	}

	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theSquirrelBendsOverTheTopOfAnOak(GameTestHelper helper) {
		tree(helper);
		bendsOverTheTop(helper, Species.RED_SQUIRREL, "tired");
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theBearBendsOverTheTopOfAnOak(GameTestHelper helper) {
		tree(helper);
		bendsOverTheTop(helper, Species.BEAR, "idle");
	}

	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theSlothBendsOverTheTopOfABareTrunk(GameTestHelper helper) {
		ground(helper);
		trunk(helper, LOGS);
		bendsOverTheTop(helper, Species.BROWN_THROATED_SLOTH, "day");
	}

	/** Two logs wide, under one layer of leaves. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theSlothBendsOverTheTopOfAWideTrunk(GameTestHelper helper) {
		flatTree(helper);
		for (int dx = -1; dx <= 0; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				for (int y = FOOT; y < FOOT + LOGS; y++) {
					helper.setBlock(TRUNK + dx, y, TRUNK + dz, Blocks.OAK_LOG);
				}
			}
		}
		bendsOverTheTop(helper, Species.BROWN_THROATED_SLOTH, "day");
	}

	private static void bendsOverTheTop(GameTestHelper helper, EntityType<? extends LabAnimal> type, String setting) {
		LabAnimal animal = helper.spawn(type, BESIDE);
		animal.automatic(setting);
		List<Surface> sides = new ArrayList<>();
		helper.onEachTick(() -> bends(helper, animal, sides));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!sides.isEmpty() && animal.surface() == null && animal.onGround()
						&& carries(helper, animal.blockPosition().below()), "not up: " + animal.reason() + ", " + sides))
				.thenExecute(() -> helper.assertTrue(sides.stream().anyMatch(side -> side != null && side.towards() == Direction.DOWN),
						"did not bend over the top: " + sides))
				.thenSucceed();
	}

	/**
	 * It goes over the edges of its tree bent round them: on its way up there is tree beside its upper end, and it only goes
	 * down head first from lying on the top, its head to that edge. {@code sides} are those it was on, null on its feet.
	 */
	private static void bends(GameTestHelper helper, LabAnimal animal, List<Surface> sides) {
		Surface surface = animal.surface(), before = sides.isEmpty() ? null : sides.getLast();
		if (surface != null && surface.heading() == Direction.UP) {
			Vec3 front = animal.position().add(0, animal.bodyLength() - 0.1, 0);
			helper.assertTrue(carries(helper, BlockPos.containing(front).relative(surface.towards())),
					"stands up out of the tree at " + helper.relativeVec(animal.position()) + ": " + sides);
		}
		if (Objects.equals(surface, before)) {
			return;
		}
		sides.add(surface);
		if (surface != null && surface.heading() == Direction.DOWN) {
			helper.assertTrue(new Surface(Direction.DOWN, surface.towards().getOpposite()).equals(before),
					"does not bend over the edge down from " + before + " to " + surface);
		}
	}

	private static boolean carries(GameTestHelper helper, BlockPos at) {
		var state = helper.getLevel().getBlockState(at);
		return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
	}

	/** Saved halfway up the trunk, a squirrel and a bear keep their hold after the load and climb on up. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void aSquirrelReloadedOnATrunkClimbsOn(GameTestHelper helper) {
		reloadedOnTheTrunk(helper, Species.RED_SQUIRREL, "tired");
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void aBearReloadedOnATrunkClimbsOn(GameTestHelper helper) {
		reloadedOnTheTrunk(helper, Species.BEAR, "idle");
	}

	private static void reloadedOnTheTrunk(GameTestHelper helper, EntityType<? extends LabAnimal> type, String setting) {
		tree(helper);
		LabAnimal animal = helper.spawn(type, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		animal.automatic(setting);
		double foot = helper.absoluteVec(BESIDE).y;
		LabAnimal[] copy = {null};
		double[] held = {0};
		List<Surface> sides = new ArrayList<>();
		helper.onEachTick(() -> {
			if (copy[0] != null) {
				bends(helper, copy[0], sides);
				helper.assertTrue(copy[0].getY() >= held[0] - 1.0E-3, "fell to " + (copy[0].getY() - foot));
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(animal.isNoGravity() && animal.getY() > foot + 1.5,
						"not up the trunk: " + animal.behaviour() + ", " + animal.reason()))
				.thenExecute(() -> {
					held[0] = animal.getY();
					helper.assertTrue(UP_THE_TRUNK.equals(animal.surface()), "turned to " + animal.surface());
					onTheBark(helper, animal);
					copy[0] = NeedsGameTest.reload(helper, animal);
					helper.assertTrue(UP_THE_TRUNK.equals(copy[0].surface()), "loaded turned to " + copy[0].surface());
				})
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, copy[0]) && !copy[0].isNoGravity(),
						"not up: " + copy[0].behaviour() + ", " + copy[0].reason()))
				.thenSucceed();
	}

	/** Idle up in its tree, the squirrel goes about the crown and stays up there. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theSquirrelScampersAboutTheCrown(GameTestHelper helper) {
		tree(helper);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, TOP);
		squirrel.automatic("morning");
		double foot = helper.absoluteVec(BESIDE).y;
		var places = new LinkedHashSet<BlockPos>();
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> {
			seen.add(squirrel.behaviour() + ": " + squirrel.reason());
			if (squirrel.behaviour().equals("scamper")) {
				places.add(squirrel.blockPosition());
				helper.assertTrue(squirrel.getY() > foot + 2, "scampers down: " + seen);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(places.size() > 4, "was at " + places.size() + " places: " + seen))
				.thenExecute(() -> helper.assertTrue(squirrel.getHealth() == squirrel.getMaxHealth(), "was hurt: " + seen))
				.thenSucceed();
	}

	/** Now and then it goes along the underside of a branch, holding on all the way, and is back on the crown. */
	@GameTest(structure = PAD, maxTicks = 6000, padding = 32)
	public void theSquirrelScampersUnderABranch(GameTestHelper helper) {
		branch(helper);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, new Vec3(TRUNK + 2.5, ON_BRANCH, TRUNK + 0.5));
		squirrel.automatic("morning");
		var sides = new ArrayList<Direction>();
		watchHold(helper, squirrel, sides);
		helper.onEachTick(() -> squirrel.drives(0, 0, false));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sides.contains(Direction.UP), "not under it: " + squirrel.reason()))
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, squirrel) && !squirrel.isNoGravity(),
						"not back up: " + squirrel.reason() + ", " + sides))
				.thenExecute(() -> helper.assertTrue(squirrel.getHealth() == squirrel.getMaxHealth(), "was hurt: " + sides))
				.thenSucceed();
	}

	/** On the level over its crown an animal moves in a gait of the ground, up and down a trunk in its climb. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theSquirrelRunsOverTheLeaves(GameTestHelper helper) {
		goesLevel(helper, Species.RED_SQUIRREL, "morning");
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theSlothCrawlsOverTheLeaves(GameTestHelper helper) {
		goesLevel(helper, Species.BROWN_THROATED_SLOTH, "idle");
	}

	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theBearWalksOverTheLeaves(GameTestHelper helper) {
		goesLevel(helper, Species.BEAR, "day");
	}

	private static void goesLevel(GameTestHelper helper, EntityType<? extends LabAnimal> type, String setting) {
		int top = FOOT + LOGS;
		flatTree(helper);
		LabAnimal animal = helper.spawn(type, new Vec3(TRUNK + 4.5, top, TRUNK + 0.5));
		animal.automatic(setting);
		double crown = helper.absoluteVec(TOP).y - 2;
		int[] level = {0};
		Vec3[] last = {animal.position()};
		helper.onEachTick(() -> {
			Vec3 step = animal.position().subtract(last[0]);
			last[0] = animal.position();
			if (step.horizontalDistance() < 0.005 || step.y != 0 || animal.getY() != crown || !onLeaves(helper, animal)) {
				level[0] = 0;
				return;
			}
			// The first step after a climb may still end one.
			if (++level[0] > 2) {
				String shown = animal.movingRig().gaitFor((float) step.horizontalDistance() * 20).name();
				helper.assertFalse(shown.equals("climb") || animal.gait().equals("climb"),
						"shows " + shown + " and reports " + animal.gait() + " on the level: " + animal.reason());
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(level[0] > 10, "went nowhere: " + animal.reason()))
				.thenSucceed();
	}

	/** Onto leaves one block higher or lower an animal hops on its feet, it does not climb. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theSquirrelHopsUpAndDownALeaf(GameTestHelper helper) {
		hops(helper, Species.RED_SQUIRREL, "morning", new Vec3(TRUNK - 0.5, FOOT + LOGS, TRUNK + 0.5), 2);
	}

	/** Hungry, on its way to the trunk. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theBearHopsDownALeaf(GameTestHelper helper) {
		hops(helper, Species.BEAR, "day", new Vec3(TRUNK + 3.5, FOOT + LOGS + 1, TRUNK + 0.5), 1);
	}

	/** Over a crown one leaf higher from two blocks east of the trunk on, until it has changed floors so many times. */
	private static void hops(GameTestHelper helper, EntityType<? extends LabAnimal> type, String setting, Vec3 from, int changes) {
		int top = FOOT + LOGS;
		flatTree(helper);
		for (int dx = 2; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				helper.setBlock(TRUNK + dx, top, TRUNK + dz,
						Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			}
		}
		LabAnimal animal = helper.spawn(type, from);
		animal.automatic(setting);
		double low = helper.absoluteVec(new Vec3(0, top, 0)).y;
		var floors = new ArrayList<Double>(List.of(animal.getY()));
		helper.onEachTick(() -> {
			if (floors.size() > changes) {
				return;
			}
			animal.automatic(setting);
			helper.assertTrue(animal.surface() == null && !animal.gait().equals("climb"),
					"climbs on " + animal.surface() + ": " + animal.reason());
			if ((animal.getY() == low || animal.getY() == low + 1) && animal.getY() != floors.getLast()) {
				floors.add(animal.getY());
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(floors.size() > changes, "was on " + floors + ": " + animal.reason()));
	}

	/** Tired at night near a tree, a squirrel climbs it before it sleeps. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aTiredSquirrelSleepsUpInItsTree(GameTestHelper helper) {
		sleepsInTheTree(helper, Species.RED_SQUIRREL, "night", 0);
	}

	/** Hungry too, it still sleeps up there. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aHungryTiredSquirrelSleepsUpInItsTree(GameTestHelper helper) {
		sleepsInTheTree(helper, Species.RED_SQUIRREL, "night", 0.8);
	}

	/** The ocelot goes out at night and rests up in a tree by day. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theOcelotRestsUpInItsTreeByDay(GameTestHelper helper) {
		sleepsInTheTree(helper, Species.OCELOT, "tired", 0);
	}

	/** The lynx does so now and then. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theLynxRestsUpInItsTreeNowAndThen(GameTestHelper helper) {
		tree(helper);
		LabAnimal lynx = tiredWithAClimbDue(helper, Species.EURASIAN_LYNX);
		helper.succeedWhen(() -> helper.assertTrue(holds(lynx, "sleep") && onLeaves(helper, lynx),
				"does not sleep up there: " + lynx.behaviour() + ", " + lynx.reason()));
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theLionRestsOnLowWoodNowAndThen(GameTestHelper helper) {
		fork(helper);
		LabAnimal lion = tiredWithAClimbDue(helper, Species.LION);
		Set<String> along = standsAlongTheBranch(helper, lion);
		helper.succeedWhen(() -> helper.assertTrue(holds(lion, "sleep") && along.contains("sleep"),
				"does not sleep up there: " + lion.behaviour() + ", " + lion.reason()));
	}

	/** Where the branch only goes to one side of the trunk, it stands a block out on it. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theLionRestsOutOnABranchToOneSide(GameTestHelper helper) {
		fork(helper);
		for (int out = 1; out < 4; out++) {
			helper.setBlock(TRUNK, FOOT + LOW - 1, TRUNK - out, Blocks.AIR);
		}
		LabAnimal lion = tiredWithAClimbDue(helper, Species.LION);
		Set<String> along = standsAlongTheBranch(helper, lion);
		helper.succeedWhen(() -> helper.assertTrue(holds(lion, "sleep") && along.contains("sleep"),
				"does not sleep up there: " + lion.behaviour() + ", " + lion.reason()));
	}

	/** So does the bear, which climbs higher too. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theBearStandsAlongABranch(GameTestHelper helper) {
		fork(helper);
		LabAnimal bear = helper.spawn(Species.BEAR, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		bear.automatic("idle");
		bear.drives(0, 0, true);
		Set<String> along = standsAlongTheBranch(helper, bear);
		helper.succeedWhen(() -> helper.assertTrue(along.contains("idle"),
				"does not idle up there: " + bear.behaviour() + ", " + bear.reason()));
	}

	/**
	 * From {@link #SETTLES} ticks after it is up on the {@link #fork} until it goes on, both ends of its body are over the
	 * wood, on the middle of it. All it does there meanwhile.
	 */
	private static Set<String> standsAlongTheBranch(GameTestHelper helper, LabAnimal animal) {
		double fork = helper.absoluteVec(new Vec3(0, FOOT + LOW, 0)).y;
		double middle = helper.absoluteVec(new Vec3(TRUNK + 0.5, 0, 0)).x;
		var does = new LinkedHashSet<String>();
		int[] stands = {0};
		helper.onEachTick(() -> {
			boolean up = animal.getY() == fork && !animal.isNoGravity();
			stands[0] = up && (stands[0] < SETTLES || !animal.behaviour().equals("climb")) ? stands[0] + 1 : 0;
			if (stands[0] <= SETTLES) {
				return;
			}
			does.add(animal.behaviour());
			Vec3 half = Vec3.directionFromRotation(0, animal.yBodyRot).scale(animal.bodyLength() / 2 - ENDS);
			for (Vec3 end : List.of(animal.position().add(half), animal.position().subtract(half))) {
				helper.assertTrue(helper.getLevel().getBlockState(BlockPos.containing(end).below()).is(Blocks.OAK_LOG),
						"an end over the air at " + end + ", turned " + animal.yBodyRot + ": " + animal.behaviour());
			}
			helper.assertTrue(Math.abs(animal.getX() - middle) < 0.1, "at the edge: " + animal.position());
		});
		return does;
	}

	/** A wood of trunks too high for it: a tired lion looks at them all, cheaply, and sleeps on the ground. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32, skyAccess = true)
	public void theLionLeavesTallTreesAlone(GameTestHelper helper) {
		Walls.open(helper);
		ground(helper);
		for (int x = 0; x < PAD_SIZE; x += 4) {
			for (int z = 0; z < PAD_SIZE; z += 4) {
				for (int y = 0; y < 8; y++) {
					helper.setBlock(x, FOOT + y, z, Blocks.OAK_LOG);
				}
			}
		}
		LabAnimal lion = helper.spawn(Species.LION, new Vec3(TRUNK + 2.5, FOOT, TRUNK + 2.5));
		lion.automatic("idle");
		lion.drives(0, 0.9, true);
		TickCost cost = TickCost.watch(lion);
		helper.onEachTick(() -> helper.assertFalse(lion.isNoGravity(), "climbs: " + lion.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(lion, "sleep"),
						"does not sleep: " + lion.behaviour() + ", " + lion.reason()))
				.thenExecute(() -> {
					TickCost.forget(List.of(lion));
					helper.assertTrue(cost.mostReads <= MOST_READS, "read " + cost.mostReads + " blocks in one tick");
				})
				.thenSucceed();
	}

	private static LabAnimal tiredWithAClimbDue(GameTestHelper helper, EntityType<? extends LabAnimal> type) {
		LabAnimal animal = helper.spawn(type, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		animal.automatic("idle");
		animal.drives(0, 0.9, true);
		return animal;
	}

	private static void sleepsInTheTree(GameTestHelper helper, EntityType<? extends LabAnimal> type, String setting,
			double hunger) {
		tree(helper);
		LabAnimal animal = helper.spawn(type, new Vec3(TRUNK + 3.5, FOOT, TRUNK + 0.5));
		animal.automatic(setting);
		animal.drives(hunger, 0.9, false);
		helper.onEachTick(() -> helper.assertFalse(animal.behaviour().equals("sleep") && !onLeaves(helper, animal),
				"sleeps on the ground: " + animal.reason()));
		helper.succeedWhen(() -> helper.assertTrue(holds(animal, "sleep"),
				"does not sleep: " + animal.behaviour() + ", " + animal.reason()));
	}

	/** With no tree in reach it sleeps where it is. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aTiredSquirrelWithNoTreeSleepsOnTheGround(GameTestHelper helper) {
		ground(helper);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, BESIDE);
		squirrel.automatic("night");
		helper.succeedWhen(() -> helper.assertTrue(holds(squirrel, "sleep"), "does not sleep: " + squirrel.reason()));
	}

	/**
	 * With nothing else to do, the bear now and then walks to a tree and climbs it, and comes down hungry, far enough
	 * out for its hind half beside the trunk.
	 */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theBearClimbsNowAndThen(GameTestHelper helper) {
		tree(helper);
		LabAnimal bear = helper.spawn(Species.BEAR, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		bear.automatic("idle");
		double foot = helper.absoluteVec(BESIDE).y;
		Vec3 trunk = helper.absoluteVec(new Vec3(TRUNK + 0.5, FOOT, TRUNK + 0.5));
		var seen = new LinkedHashSet<String>();
		List<Surface> sides = new ArrayList<>();
		helper.onEachTick(() -> {
			seen.add(bear.behaviour() + ": " + bear.reason());
			bends(helper, bear, sides);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.getY() > foot + 3 && onLeaves(helper, bear)
						&& !bear.isNoGravity(), "not up the tree: " + seen))
				.thenExecute(() -> bear.automatic("day"))
				.thenWaitUntil(() -> helper.assertTrue(bear.getY() == foot && bear.onGround() && !bear.isNoGravity(),
						"did not come down: " + seen))
				.thenExecute(() -> {
					Vec3 out = bear.position().subtract(trunk);
					helper.assertTrue(Math.max(Math.abs(out.x), Math.abs(out.z)) >= 0.5 + BEAR_LENGTH / 2 - 1.0E-3,
							"landed with its body in the trunk, " + out);
				})
				.thenSucceed();
	}

	/** At its ease it climbs; a young one with a wolf near scrambles up, faster. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theBearClimbsAtItsEase(GameTestHelper helper) {
		LabAnimal bear = helper.spawn(Species.BEAR, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		climbsAt(helper, bear, "idle", "climb", 1.3);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aYoungBearScramblesFromAWolf(GameTestHelper helper) {
		LabAnimal bear = helper.spawn(Species.BEAR, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		bear.setForm(LabAnimal.YOUNG);
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(TRUNK + 10.5, FOOT, TRUNK + 0.5));
		climbsAt(helper, bear, "morning", "scramble", 2);
	}

	/** The cats go up in bounds from a wolf and one leg after the other at their ease. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theDomesticCatScramblesFromAWolf(GameTestHelper helper) {
		LabAnimal cat = helper.spawn(Species.DOMESTIC_CAT, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(TRUNK + 10.5, FOOT, TRUNK + 0.5));
		climbsAt(helper, cat, "morning", "scramble", 2.8);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theOcelotClimbsAtItsEase(GameTestHelper helper) {
		LabAnimal ocelot = helper.spawn(Species.OCELOT, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		climbsAt(helper, ocelot, "tired", "climb", 1.4);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theLionClimbsSlowly(GameTestHelper helper) {
		LabAnimal lion = helper.spawn(Species.LION, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		ground(helper);
		trunk(helper, LOW + 1);
		lion.automatic("idle");
		lion.drives(0, 0.9, true);
		climbsAt(helper, lion, "climb", 0.8);
	}

	/** From danger the young bear bends over the top as fast as it scrambles up. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aYoungBearScramblesOverTheTop(GameTestHelper helper) {
		ground(helper);
		trunk(helper, 8);
		LabAnimal bear = helper.spawn(Species.BEAR, new Vec3(TRUNK + 4.5, FOOT, TRUNK + 0.5));
		bear.setForm(LabAnimal.YOUNG);
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(TRUNK + 10.5, FOOT, TRUNK + 0.5));
		bear.automatic("morning");
		// Drawn as a client does.
		BodyTurn drawn = new BodyTurn(bear);
		int[] over = new int[1];
		double[] level = new double[1];
		helper.onEachTick(() -> {
			drawn.tick();
			if (bear.surface() != null && bear.surface().towards() == Direction.DOWN) {
				over[0]++;
				level[0] = drawn.at(1).inBody(new Vec3(0, 1, 0)).y;
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(over[0] > 0 && bear.surface() == null, "not up: " + bear.reason()))
				.thenExecute(() -> {
					double ticks = bear.bodyLength() / 2 * 20;
					helper.assertTrue(Math.abs(over[0] - ticks) <= 2, "takes " + over[0] + " ticks over the edge, not " + ticks);
					helper.assertTrue(level[0] > 0.99, "is drawn only " + level[0] + " level as it stands up");
				})
				.thenSucceed();
	}

	/** Up over the top of a bare trunk and down again the edge stays at the underside, from the chest to the hips. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theBearSlidesOverTheEdge(GameTestHelper helper) {
		slidesOverTheEdge(helper, Species.BEAR, "idle", "day");
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theSquirrelSlidesOverTheEdge(GameTestHelper helper) {
		slidesOverTheEdge(helper, Species.RED_SQUIRREL, "tired", "day");
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theSlothSlidesOverTheEdge(GameTestHelper helper) {
		slidesOverTheEdge(helper, Species.BROWN_THROATED_SLOTH, "day", null);
	}

	/** {@code down} is the setting in which it comes down again, null for one that is only watched up. */
	private static void slidesOverTheEdge(GameTestHelper helper, EntityType<? extends LabAnimal> type, String up, String down) {
		ground(helper);
		trunk(helper, LOGS);
		LabAnimal animal = helper.spawn(type, BESIDE);
		animal.automatic(up);
		// Drawn as a client does.
		BodyTurn drawn = new BodyTurn(animal);
		Grip grip = animal.shape().grip();
		Vec3 top = helper.absoluteVec(new Vec3(TRUNK + 0.5, FOOT + LOGS, TRUNK + 0.5));
		// The widest gap and how many ticks it turned, up and down.
		double[] gap = new double[2];
		int[] turning = new int[2];
		Surface[] wall = new Surface[1];
		helper.onEachTick(() -> {
			drawn.tick();
			Surface surface = animal.surface();
			wall[0] = surface != null && surface.towards().getAxis().isHorizontal() ? surface : wall[0];
			BodyTurn.Turn turn = drawn.at(0);
			// Not as it turns from its feet to the trunk at the foot of it.
			if (turn == null || surface == null || wall[0] == null || surface.heading() == Direction.UP) {
				return;
			}
			double level = turn.inBody(new Vec3(0, 1, 0)).y;
			if (level < 0.05 || level > 0.95) {
				return;
			}
			int way = wall[0].heading() == Direction.UP ? 0 : 1;
			Vec3 edge = turn.inBody(top.add(wall[0].towards().getUnitVec3().scale(-0.5))
					.subtract(animal.getPosition(0).add(turn.offset())));
			double beyond = Math.max(0, Math.max(-edge.z - grip.chest(), edge.z - grip.hips()));
			gap[way] = Math.max(gap[way], Math.hypot(beyond, edge.y - grip.underside()));
			turning[way]++;
		});
		var sequence = helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(turning[0] > 0 && animal.surface() == null && animal.onGround(),
						"not up: " + animal.reason()));
		if (down != null) {
			sequence.thenExecute(() -> animal.automatic(down))
					.thenWaitUntil(() -> helper.assertTrue(turning[1] > 0 && animal.surface() == null && animal.onGround(),
							"not down: " + animal.reason()));
		}
		sequence.thenExecute(() -> helper.assertTrue(Math.max(gap[0], gap[1]) < animal.bodyLength() * GAP,
						"hangs " + gap[0] + " blocks off the edge up and " + gap[1] + " down"))
				.thenSucceed();
	}

	/** Once at the bark of a tall trunk, over ten ticks, it plays this clip at this speed, in blocks per second. */
	private static void climbsAt(GameTestHelper helper, LabAnimal animal, String setting, String gait, double speed) {
		ground(helper);
		trunk(helper, 8);
		animal.automatic(setting);
		climbsAt(helper, animal, gait, speed);
	}

	private static void climbsAt(GameTestHelper helper, LabAnimal animal, String gait, double speed) {
		var heights = new ArrayList<Double>();
		helper.onEachTick(() -> {
			// On any side: one in danger may climb the side away from it.
			if (animal.surface() != null && animal.surface().heading() == Direction.UP && animal.gait().equals(gait)) {
				heights.add(animal.getY());
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(heights.size() > 25, "does not " + gait + ": " + animal.gait() + ", " + animal.reason());
			// The first block also goes in to the bark, so it rises slower there.
			double climbed = (heights.getLast() - heights.get(heights.size() - 11)) * 2;
			helper.assertTrue(Math.abs(climbed - speed) < 0.05, "climbs " + climbed + " blocks a second");
		});
	}

	/** Up in a tree the bear neither rears at a wolf in sight nor charges it off the crown: it watches. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theBearInItsTreeOnlyWatches(GameTestHelper helper) {
		tree(helper);
		LabAnimal bear = helper.spawn(Species.BEAR, TOP);
		bear.automatic("idle");
		// Level with the bear, as the crown hides one below.
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, TOP.add(7, 0, 0)).setNoGravity(true);
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(bear.behaviour() + ": " + bear.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.behaviour().equals("alert"), "does not watch: " + seen))
				.thenExecuteFor(300, () -> helper.assertTrue(bear.behaviour().equals("alert") && onLeaves(helper, bear),
						"does not stay and watch: " + seen))
				.thenSucceed();
	}

	/** Very hungry with a sheep in sight, the bear comes down its tree before it hunts. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theBearDoesNotHuntFromItsTree(GameTestHelper helper) {
		tree(helper);
		LabAnimal bear = helper.spawn(Species.BEAR, TOP);
		bear.automatic("day");
		LabAnimal sheep = helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, TOP.add(7, 0, 0));
		sheep.manual();
		sheep.setNoGravity(true);
		double foot = helper.absoluteVec(BESIDE).y;
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> {
			seen.add(bear.behaviour() + ": " + bear.reason());
			helper.assertFalse(bear.getY() > foot + 1 && bear.behaviour().equals("hunt"), "hunts from its tree: " + seen);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.getY() == foot && bear.onGround(), "did not come down: " + seen))
				.thenSucceed();
	}

	/** Pushed half over the edge of its crown, its middle over air, the sloth steps back and sleeps there. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void aSlothOnTheRimStaysInItsTree(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, RIM);
		sloth.automatic("night");
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(sloth.behaviour() + ": " + sloth.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "sleep") && onLeaves(helper, sloth),
						"does not sleep in its crown: " + seen))
				.thenExecute(() -> helper.assertFalse(seen.stream().anyMatch(s -> s.startsWith("crawl")),
						"took the rim for the ground: " + seen))
				.thenSucceed();
	}

	/** Nudged there in its sleep, it sleeps on. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aSleepingSlothNudgedToTheRimSleepsOn(GameTestHelper helper) {
		tree(helper);
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, RIM.add(0, 0, 0.6));
		sloth.automatic("night");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(sloth, "sleep"), "does not sleep: " + sloth.reason()))
				.thenExecute(() -> sloth.setPos(helper.absoluteVec(RIM)))
				.thenExecuteFor(200, () -> helper.assertTrue(holds(sloth, "sleep"), "woke: " + sloth.reason()))
				.thenSucceed();
	}

	private static boolean holds(LabAnimal animal, String clip) {
		return animal.action() != null && animal.action().name().equals(clip) && animal.phase() == Phase.HOLD;
	}

	/** Its hit parts lie along the trunk with the body: out from the bark, the head over the middle of the box. */
	private static void onTheBark(GameTestHelper helper, LabAnimal animal) {
		double bark = helper.absoluteVec(new Vec3(TRUNK + 1, 0, 0)).x;
		for (AABB part : animal.hitParts()) {
			helper.assertTrue(part.minX >= bark - 1.0E-6, "a hit part is in the trunk: " + part);
		}
		helper.assertTrue(animal.hitParts().isEmpty()
				|| animal.hitParts().getFirst().getCenter().y > animal.getBoundingBox().getCenter().y,
				"its head part is not up the trunk");
	}

	private static boolean onLeaves(GameTestHelper helper, LabAnimal animal) {
		return helper.getLevel().getBlockState(animal.blockPosition().below()).is(BlockTags.LEAVES);
	}

	private static void ground(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, GRASS, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	private static void trunk(GameTestHelper helper, int height) {
		for (int y = 0; y < height; y++) {
			helper.setBlock(TRUNK, FOOT + y, TRUNK, Blocks.OAK_LOG);
		}
	}

	/** A low trunk that ends in a level branch to either side. */
	private static void fork(GameTestHelper helper) {
		ground(helper);
		trunk(helper, LOW);
		for (int out = 1; out < 4; out++) {
			helper.setBlock(TRUNK, FOOT + LOW - 1, TRUNK + out, Blocks.OAK_LOG);
			helper.setBlock(TRUNK, FOOT + LOW - 1, TRUNK - out, Blocks.OAK_LOG);
		}
	}

	/** A trunk with one wide layer of leaves level with its top log. */
	private static void flatTree(GameTestHelper helper) {
		ground(helper);
		trunk(helper, LOGS);
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				if (dx != 0 || dz != 0) {
					helper.setBlock(TRUNK + dx, FOOT + LOGS - 1, TRUNK + dz,
							Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				}
			}
		}
	}

	/** A trunk with a side branch of three logs to the east, leaves over it, beside its outer end and before it. */
	private static void branch(GameTestHelper helper) {
		ground(helper);
		for (int dx = -1; dx <= 4; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int y = dx < 2 ? ON_BRANCH - 1 : ON_BRANCH - 2; y < ON_BRANCH; y++) {
					helper.setBlock(TRUNK + dx, y, TRUNK + dz,
							Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				}
			}
		}
		trunk(helper, 6);
		for (int dx = 1; dx <= 3; dx++) {
			helper.setBlock(TRUNK + dx, ON_BRANCH - 2, TRUNK, Blocks.OAK_LOG);
		}
	}

	/** A small oak, its leaves closed round the trunk: two wide layers, two narrow ones over them. */
	private static void tree(GameTestHelper helper) {
		ground(helper);
		crown(helper, FOOT + LOGS);
		trunk(helper, LOGS);
	}

	/** The game's own tall mangrove, as the {@code nth} seed that grows one there does it: not every one finds room for its roots. */
	private static void mangrove(GameTestHelper helper, int nth) {
		ground(helper);
		var level = helper.getLevel();
		var tree = level.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(TreeFeatures.TALL_MANGROVE).value();
		BlockPos trunk = helper.absolutePos(new BlockPos(TRUNK, FOOT, TRUNK));
		helper.assertTrue(LongStream.range(100L * nth, 100L * nth + 100).anyMatch(seed -> tree.place(level,
				level.getChunkSource().getGenerator(), RandomSource.create(seed), trunk)), "no mangrove grows");
	}

	/** A trunk held up by four roots, each a step out for a step down. */
	private static void stilts(GameTestHelper helper) {
		ground(helper);
		crown(helper, FOOT + STILTS + LOGS);
		for (int y = 0; y < LOGS; y++) {
			helper.setBlock(TRUNK, FOOT + STILTS + y, TRUNK, Blocks.MANGROVE_LOG);
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			for (int y = 0; y < STILTS; y++) {
				helper.setBlock(new BlockPos(TRUNK, FOOT + y, TRUNK).relative(side, Math.min(STILTS - y, STILTS - 1)), Blocks.MANGROVE_ROOTS);
			}
		}
	}

	/** Leaves about the top of a trunk, whose logs end below {@code top}. */
	private static void crown(GameTestHelper helper, int top) {
		for (int y = top - 2; y < top + 2; y++) {
			int radius = y < top ? 2 : 1;
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (Math.abs(dx) + Math.abs(dz) < 2 * radius) {
						helper.setBlock(TRUNK + dx, y, TRUNK + dz,
								Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
					}
				}
			}
		}
	}
}
