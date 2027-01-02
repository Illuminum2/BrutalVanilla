package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundProgress;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The registered squirrel's decisions and effects. The two foods deliberately use the same clip. */
public final class RedSquirrelGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final BlockPos MARK = new BlockPos(12, 2, 12);
	private static final BlockPos LANDING = new BlockPos(9, 6, 8);

	@GameTest(structure = PAD, maxTicks = 900, padding = 24)
	public void fruitWaitsForAutumn(GameTestHelper helper) {
		LabAnimal animal = hungry(helper, Blocks.CARPET.red(), Season.SUMMER);
		helper.startSequence()
				.thenExecuteFor(80, () -> {
					helper.assertFalse(eating(animal, "feed_nuts"), "ate out of season");
					helper.assertTrue(animal.needs().hunger() >= 0.8, "fruit fed it in summer");
				})
				.thenExecute(() -> animal.season(Season.AUTUMN))
				.thenWaitUntil(() -> helper.assertTrue(eating(animal, "feed_nuts"), "ignored autumn fruit"))
				.thenWaitUntil(() -> helper.assertTrue(animal.needs().hunger() < 0.05, "fruit never fed it"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 24)
	public void missingSeedsEndTheMealAndItCanTryAgain(GameTestHelper helper) {
		LabAnimal animal = hungry(helper, Blocks.CARPET.orange(), Season.WINTER);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(eating(animal, "feed"), "no winter seed meal"))
				.thenExecute(() -> helper.setBlock(MARK, Blocks.AIR))
				.thenWaitUntil(() -> helper.assertTrue(animal.action() == null, "never put its paws down"))
				.thenExecute(() -> {
					helper.assertTrue(animal.needs().hunger() >= 0.8, "a missing meal fed it");
					helper.setBlock(MARK, Blocks.CARPET.orange());
				})
				.thenWaitUntil(() -> helper.assertTrue(eating(animal, "feed"), "no second meal"))
				.thenWaitUntil(() -> helper.assertTrue(animal.needs().hunger() < 0.05, "still hungry"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 24)
	public void buryingIsNeitherAMealNorABlockEdit(GameTestHelper helper) {
		helper.setBlock(MARK.below(), Blocks.GRASS_BLOCK);
		LabAnimal animal = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, MARK);
		animal.season(Season.SPRING);
		animal.automatic("idle");
		helper.startSequence()
				.thenExecuteFor(60, () -> helper.assertFalse(animal.behaviour().equals("cache"), "buried in spring"))
				.thenExecute(() -> animal.season(Season.AUTUMN))
				.thenWaitUntil(() -> helper.assertTrue(animal.behaviour().equals("cache") && animal.action() != null
						&& animal.action().name().equals("bury"), "no autumn burial"))
				.thenWaitUntil(() -> helper.assertTrue(animal.action() == null, "burying never ended"))
				.thenExecute(() -> {
					helper.assertTrue(animal.needs().hunger() > 0.05, "the cache fed it");
					helper.assertTrue(helper.getBlockState(MARK.below()).is(Blocks.GRASS_BLOCK), "dug up the soil");
					helper.assertTrue(helper.getBlockState(MARK).isAir(), "placed a block");
				})
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 24)
	public void aKitWalksBackToItsAdult(GameTestHelper helper) {
		for (int x = 5; x <= 17; x++) {
			for (int z = 10; z <= 14; z++) helper.setBlock(x, 1, z, Blocks.STONE);
		}
		LabAnimal adult = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, new Vec3(15.5, 2, 12.5));
		adult.manual();
		LabAnimal kit = helper.spawn(Species.RED_SQUIRREL, new Vec3(7.5, 2, 12.5));
		kit.setForm(LabAnimal.YOUNG);
		kit.automatic("morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(kit.behaviour().equals("follow_parent"), "no reunion"))
				.thenWaitUntil(() -> helper.assertTrue(kit.distanceTo(adult) <= 3.5, "kit still separated"))
				.thenExecute(() -> helper.assertTrue(kit.isYoung() && kit.getBbWidth() < adult.getBbWidth(), "adult size"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 240, padding = 32)
	public void aGroundEscapeKeepsItsHeightAroundTheTrunk(GameTestHelper helper) {
		for (int x = 3; x <= 18; x++) {
			for (int z = 5; z <= 11; z++) helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
		}
		for (int y = 2; y <= 8; y++) helper.setBlock(13, y, 8, Blocks.OAK_LOG);
		for (int x = 13; x <= 16; x++) helper.setBlock(x, 8, 7, Blocks.OAK_LOG);
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(4.5, 2, 8.5));
		LabAnimal animal = helper.spawn(Species.RED_SQUIRREL, new Vec3(9.5, 2, 8.5));
		animal.asInGame();
		animal.automatic("morning", 369009L);
		helper.onEachTick(new Runnable() {
			Vec3 last;
			float yaw;
			boolean front;

			@Override
			public void run() {
				Vec3 at = helper.relativeVec(animal.position());
				if (last == null && at.y <= 2) return;
				String note = animal.reason() + " from " + last + " to " + at;
				helper.assertTrue(animal.isAlive() && animal.isNoGravity(), note);
				if (last != null) {
					helper.assertTrue(at.y >= last.y - 1E-5 && at.distanceTo(last) < 0.25, note);
					if (animal.progress() != null) {
						helper.assertTrue(Math.abs(Mth.wrapDegrees(animal.yBodyRot - yaw)) <= 15.01, note);
					}
				}
				double clearance = Math.max(Math.abs(at.x - 13.5), Math.abs(at.z - 8.5)) - 0.5;
				helper.assertTrue(clearance + 1E-5 >= animal.getBbWidth() / 2, note);
				front |= at.x < 13;
				if (front && at.x > 14 && at.y >= 6) helper.succeed();
				last = at;
				yaw = animal.yBodyRot;
			}
		});
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aCalmApproachCanContinueAcrossAGap(GameTestHelper helper) {
		if (!"trial".equals(System.getenv("BV_MOVEMENT"))) {
			helper.succeed();
			return;
		}
		for (int x = 5; x <= 12; x++) {
			if (x != 8) helper.setBlock(x, 4, 7, Blocks.OAK_LOG);
		}
		for (int x = 7; x <= 9; x += 2) helper.setBlock(x, 5, 8, Blocks.OAK_LOG);
		LabAnimal animal = helper.spawn(Species.RED_SQUIRREL, new Vec3(7.5, 6, 8.5));
		animal.asInGame();
		animal.automatic("morning", 369009L);
		helper.onEachTick(new Runnable() {
			Vec3 last = animal.position();
			BlockPos goal;
			boolean airborne;

			@Override
			public void run() {
				GroundProgress now = animal.progress();
				String note = animal.reason() + " at " + helper.relativeVec(animal.position()) + ", " + now;
				helper.assertTrue(animal.isAlive() && now != null && !animal.reason().equals("lost its hold"), note);
				helper.assertFalse(now.outcome() == GroundProgress.Outcome.LOST_SUPPORT, note);
				// Require the continuous route. A fresh jump after an idle pause never exercises this handoff.
				if (goal == null && now.landing() != null && now.phase() == GroundProgress.Phase.APPROACH
						&& animal.position().distanceTo(last) > 1E-5) {
					goal = now.landing();
				}
				if (goal != null) {
					if (airborne && animal.onGround() && animal.blockPosition().equals(goal)) {
						helper.succeed();
						return;
					}
					helper.assertTrue(goal.equals(now.landing()) && now.intent() == GroundProgress.Intent.CLIMB, note);
					airborne |= now.phase() == GroundProgress.Phase.AIRBORNE;
				}
				last = animal.position();
			}
		});
	}

	@GameTest(structure = PAD, maxTicks = 240, padding = 32)
	public void escapingOverALostBranch(GameTestHelper helper) {
		wolfOnFirstPerch(helper);
		LabAnimal animal = escaping(helper);
		boolean trial = "trial".equals(System.getenv("BV_MOVEMENT"));
		helper.onEachTick(new Runnable() {
			int flight;
			boolean falling;
			Vec3 grounded;

			@Override
			public void run() {
				GroundProgress now = animal.progress();
				Vec3 at = helper.relativeVec(animal.position());
				String note = animal.reason() + " at " + at + ", " + now;
				helper.assertTrue(animal.isAlive() && trial == (now != null), note);
				boolean safe = animal.onGround() && Math.abs(at.y - 4) < 0.01;
				if (!trial) {
					// The comparison descends the first tree.
					if (safe) helper.succeed();
					return;
				}
				if (grounded != null) {
					if (animal.position().distanceTo(grounded) > 0.5) helper.succeed();
					return;
				}
				if (now.phase() == GroundProgress.Phase.AIRBORNE) {
					helper.assertTrue(now.intent() == GroundProgress.Intent.FLEE
							&& helper.absolutePos(LANDING).equals(now.landing()), note);
					if (++flight == 4) helper.setBlock(LANDING.below(), Blocks.AIR);
				} else if (flight > 0) {
					helper.assertTrue(flight == 4 && now.outcome() == GroundProgress.Outcome.LOST_SUPPORT, note);
					helper.assertFalse(animal.isNoGravity(), note);
					if (!safe) {
						helper.assertTrue(animal.getNavigation().isDone() && !animal.isMoving(), note);
						helper.assertTrue(now.intent() == GroundProgress.Intent.FLEE
								&& now.phase() == GroundProgress.Phase.RECOVERY
								&& now.owner() == GroundProgress.Owner.GRAVITY, note);
						falling = true;
					} else {
						helper.assertTrue(falling && at.x > 9 && now.previous() == GroundProgress.Intent.FLEE, note);
						grounded = animal.position();
					}
				}
			}
		});
	}

	@GameTest(structure = PAD, maxTicks = 240, padding = 32)
	public void aReloadedEscapeChecksForDangerBeforeWandering(GameTestHelper helper) {
		if (!"trial".equals(System.getenv("BV_MOVEMENT"))) {
			helper.succeed();
			return;
		}
		wolfOnFirstPerch(helper);
		BlockPos end = helper.absolutePos(LANDING);
		helper.onEachTick(new Runnable() {
			LabAnimal animal = escaping(helper);
			boolean loaded;
			boolean airborne;

			@Override
			public void run() {
				GroundProgress now = animal.progress();
				String note = animal.reason() + " at " + helper.relativeVec(animal.position()) + ", " + now;
				helper.assertTrue(animal.isAlive() && now != null, note);
				if (!loaded) {
					if (now.intent() == GroundProgress.Intent.FLEE && end.equals(now.landing())
							&& now.phase() == GroundProgress.Phase.APPROACH) {
						helper.setBlock(7, 5, 9, Blocks.OAK_LOG);
						animal = NeedsGameTest.reload(helper, animal);
						loaded = true;
					}
					return;
				}
				if (airborne && animal.onGround() && end.equals(animal.blockPosition())) {
					helper.succeed();
					return;
				}
				if (now.owner() == GroundProgress.Owner.TREE) {
					helper.assertTrue(now.intent() == GroundProgress.Intent.FLEE && end.equals(now.landing()), note);
					airborne |= now.phase() == GroundProgress.Phase.AIRBORNE;
				}
			}
		});
	}

	@GameTest(structure = PAD, maxTicks = 240, padding = 32)
	public void aWolfTakesTheLandingBeforeLaunch(GameTestHelper helper) {
		Wolf wolf = wolfOnFirstPerch(helper);
		wolf.tame(helper.makeMockPlayer(GameType.SURVIVAL));
		wolf.setOrderedToSit(true);
		wolf.setInSittingPose(true);
		LabAnimal animal = escaping(helper);
		BlockPos occupied = helper.absolutePos(LANDING);
		boolean trial = "trial".equals(System.getenv("BV_MOVEMENT"));
		helper.onEachTick(new Runnable() {
			int watched;

			@Override
			public void run() {
				GroundProgress now = animal.progress();
				String note = animal.reason() + " at " + helper.relativeVec(animal.position()) + ", " + now;
				helper.assertTrue(animal.isAlive() && trial == (now != null), note);
				if (!trial) {
					if (animal.onGround() && helper.relativeVec(animal.position()).y == 4) helper.succeed();
					return;
				}
				if (watched == 0) {
					if (occupied.equals(now.landing()) && now.phase() == GroundProgress.Phase.APPROACH) {
						wolf.snapTo(Vec3.atBottomCenterOf(occupied));
						watched++;
					}
					return;
				}
				helper.assertTrue(wolf.isTame() && wolf.isInSittingPose() && wolf.blockPosition().equals(occupied), note);
				helper.assertFalse(occupied.equals(now.landing()) && now.phase() == GroundProgress.Phase.AIRBORNE, note);
				helper.assertFalse(animal.blockPosition().equals(occupied), note);
				if (++watched >= 100) helper.succeed();
			}
		});
	}

	private static Wolf wolfOnFirstPerch(GameTestHelper helper) {
		for (int x = 3; x <= 16; x++) {
			for (int z = 4; z <= 12; z++) helper.setBlock(x, 3, z, Blocks.GRASS_BLOCK);
		}
		for (int x = 5; x <= 9; x += 2) helper.setBlock(x, 5, 8, Blocks.OAK_LOG);
		return helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(5.5, 6, 8.5));
	}

	private static LabAnimal escaping(GameTestHelper helper) {
		LabAnimal animal = helper.spawn(Species.RED_SQUIRREL, new Vec3(7.5, 6, 8.5));
		animal.asInGame();
		animal.automatic("morning", 369009L);
		return animal;
	}

	private static LabAnimal hungry(GameTestHelper helper, Block food, Season season) {
		helper.setBlock(MARK.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(MARK, food);
		// Feet just above the carpet. Keep the animal there to isolate the season and the food source.
		LabAnimal animal = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, new Vec3(12.5, 2.0625, 12.5));
		animal.season(season);
		animal.automatic("day");
		return animal;
	}

	private static boolean eating(LabAnimal animal, String feed) {
		return animal.behaviour().equals(feed) && animal.action() != null
				&& animal.action().name().equals("eat_held") && animal.phase() == Phase.HOLD;
	}
}
