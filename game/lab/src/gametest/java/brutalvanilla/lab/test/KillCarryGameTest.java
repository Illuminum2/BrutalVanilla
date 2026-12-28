package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.Carcass;
import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.HuntDriver;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.PredatorFeed;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a ground hunter does with its kill (#450): carries it to the place its plan names and eats there, comes back to
 * it for the meals its {@code returns} allows, eats where it killed when no place is in reach, and drops it where it is
 * when a threat stops it. As in {@link HuntGameTest} no species of the lab hunts, so it is a bear with a plan built by
 * hand, on the lab's marks (a blue carpet is cover).
 */
public final class KillCarryGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final int HOLD = 100;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);
	private static final Vec3 NEAR = new Vec3(12.5, 2.0, 12.5);
	/** The cover, 8 blocks from where the pig stands. */
	private static final Vec3 COVER = new Vec3(20.5, 2.0, 18.5);

	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void aHunterCarriesItsKillToItsCoverAndEatsThere(GameTestHelper helper) {
		var hunter = new Hunter(helper, 0, true);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		boolean[] carried = {false};
		helper.onEachTick(() -> {
			if (hunter.eating()) {
				helper.assertTrue(hunter.mob.carried() == null, "eats it and still draws it in its mouth");
			}
			if (hunter.driver.behaviour().equals("carry") && hunter.driver.kill() != null) {
				carried[0] = true;
				helper.assertTrue(hunter.mob.carried() == EntityTypes.PIG, "carries no pig to draw: " + hunter.mob.carried());
				helper.assertTrue(pig.isRemoved(), "in its mouth and still on the ground");
				helper.assertTrue(hunter.carcass().holder() == hunter.mob, "its carcass is not in its jaws");
				var kill = hunter.driver.kill();
				helper.assertTrue(new Vec3(kill.x(), kill.y(), kill.z()).distanceTo(hunter.mob.position()) < 0.5,
						"the kill is not with it: " + hunter.trace);
			}
			if (hunter.eating()) {
				helper.assertTrue(carried[0], "ate before it carried: " + hunter.trace);
				helper.assertTrue(hunter.mob.position().distanceTo(helper.absoluteVec(COVER)) < 1.2, "eats away from its cover: " + hunter.trace);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunter.eating(), "not eating: " + hunter.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunter.hunger < 0.01 && !hunter.driver.active(),
						"not fed: " + hunter.trace))
				.thenExecute(() -> helper.assertTrue(carried[0] && hunter.said("set its kill down at the cover"),
						"never set it down: " + hunter.trace))
				.thenSucceed();
	}

	/**
	 * The tick it dies the prey becomes a carcass where it stood, so no dead pig turns red and puffs away. The carcass
	 * is at the kill, goes down over the meal, and is gone soon after it.
	 */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void theKillLiesAsACarcassUntilItIsEatenUp(GameTestHelper helper) {
		var hunter = new Hunter(helper, 0, false);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		double[] left = {1};
		double[] atMeal = {-1};
		helper.onEachTick(() -> {
			helper.assertTrue(pig.isAlive() || pig.isRemoved(), "a dead pig is still in the world");
			if (!hunter.eating()) {
				return;
			}
			Carcass carcass = hunter.carcass();
			helper.assertTrue(carcass.preyType() == EntityTypes.PIG && carcass.holder() == null, "no pig lying: " + carcass);
			var kill = hunter.driver.kill();
			helper.assertTrue(new Vec3(kill.x(), kill.y(), kill.z()).distanceTo(carcass.position()) < 0.1,
					"the kill is not where its carcass lies: " + hunter.trace);
			helper.assertTrue(carcass.left() <= left[0], "grew again");
			left[0] = carcass.left();
			atMeal[0] = atMeal[0] < 0 ? carcass.left() : atMeal[0];
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace))
				.thenExecute(() -> helper.assertTrue(hunter.carcass().position().distanceTo(pig.position()) < 1,
						"the carcass is not where the pig fell"))
				.thenWaitUntil(() -> helper.assertTrue(hunter.hunger < 0.01 && !hunter.driver.active(),
						"not fed: " + hunter.trace))
				.thenExecute(() -> helper.assertTrue(atMeal[0] > 0.9 && left[0] < 0.1,
						"from " + atMeal[0] + " of it down to " + left[0]))
				.thenIdle(SECOND + Carcass.VANISH + 2)
				.thenExecute(() -> helper.assertTrue(hunter.carcasses().isEmpty(), "eaten up and still there"))
				.thenSucceed();
	}

	/** Its hunter gone, the carcass lies on where it was, half eaten, and goes when nobody has come for a minute. */
	@GameTest(structure = PAD, maxTicks = 2600, padding = 32)
	public void aKillOutlastsItsHunter(GameTestHelper helper) {
		var hunter = new Hunter(helper, 0, false);
		helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		Vec3[] lay = {null};
		double[] left = {1};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.eating() && hunter.carcass().left() < 0.6,
						"not half eaten: " + hunter.trace))
				.thenExecute(() -> {
					lay[0] = hunter.carcass().position();
					left[0] = hunter.carcass().left();
					hunter.gone = true;
					hunter.mob.discard();
				})
				.thenIdle(Carcass.ABANDONED / 2)
				.thenExecute(() -> helper.assertTrue(hunter.carcass().position().equals(lay[0])
						&& hunter.carcass().left() == left[0], "moved or was eaten with nobody there"))
				.thenIdle(Carcass.ABANDONED / 2 + Carcass.VANISH + 2 * SECOND)
				.thenExecute(() -> helper.assertTrue(hunter.carcasses().isEmpty(), "never goes"))
				.thenSucceed();
	}

	/** A saved carcass is the same after a reload: its prey, what is left of it and where it lies. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void aCarcassIsSaved(GameTestHelper helper) {
		var hunter = new Hunter(helper, 0, false);
		helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.eating() && hunter.carcass().left() < 0.6,
						"not half eaten: " + hunter.trace))
				.thenExecute(() -> {
					Carcass carcass = hunter.carcass();
					var registries = helper.getLevel().registryAccess();
					var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
					carcass.saveWithoutId(out);
					var again = new Carcass(Carcass.TYPE, helper.getLevel());
					again.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, out.buildResult()));
					helper.assertTrue(!again.isRemoved() && again.preyType() == EntityTypes.PIG
							&& again.left() == carcass.left() && again.position().equals(carcass.position()),
							"reloaded as " + again + " with " + again.left() + " left");
				})
				.thenSucceed();
	}

	/** What a player kills dies as the game has it. */
	@GameTest(structure = PAD, maxTicks = 100)
	public void aPlayersKillLeavesNoCarcass(GameTestHelper helper) {
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(6.5, 2, 6.5));
		var player = helper.makeMockPlayer(GameType.SURVIVAL);
		pig.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 100);
		helper.assertTrue(pig.isDeadOrDying() && !pig.isRemoved(), "not dying as the game's animals do");
		helper.runAfterDelay(SECOND + 5, () -> {
			helper.assertTrue(pig.isRemoved() && helper.getLevel()
					.getEntitiesOfClass(Carcass.class, helper.getBounds()).isEmpty(), "left a carcass");
			helper.succeed();
		});
	}

	/** One meal, and it leaves; hungry again it comes back for the one more that its returns allow, and then no more. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void aHunterWithReturnsLeavesItsKillAndEatsAgain(GameTestHelper helper) {
		var hunter = new Hunter(helper, 1, false);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		int[] bouts = {0};
		boolean[] was = {false};
		helper.onEachTick(() -> {
			boolean now = hunter.eating();
			if (now && !was[0]) {
				bouts[0]++;
			}
			was[0] = now;
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace))
				.thenWaitUntil(() -> helper.assertTrue(bouts[0] == 1 && hunter.hunger < 0.01 && !hunter.driver.active(),
						"not away from its kill: " + hunter.trace))
				.thenExecute(() -> {
					var kill = hunter.driver.kill();
					helper.assertTrue(kill != null && !kill.hunterAtIt(), "no kill left for others to sense");
					hunter.hunger = 0.9;
				})
				.thenWaitUntil(() -> helper.assertTrue(bouts[0] == 2, "did not come back: " + hunter.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunter.hunger < 0.01 && !hunter.driver.active(),
						"not fed again: " + hunter.trace))
				.thenExecute(() -> {
					helper.assertTrue(hunter.driver.kill() == null, "kept its kill beyond its returns");
					hunter.hunger = 0.9;
				})
				.thenIdle(8 * SECOND)
				.thenExecute(() -> helper.assertTrue(bouts[0] == 2 && !hunter.driver.active(),
						"came back once too often: " + hunter.trace))
				.thenSucceed();
	}

	/** Hungry again with a wall between it and the kill it left, it walks round to it and eats. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void aHunterWalksRoundAWallBackToItsKill(GameTestHelper helper) {
		var hunter = new Hunter(helper, 1, false);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		Vec3[] lies = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunter.hunger < 0.01 && !hunter.driver.active(),
						"not away from its kill: " + hunter.trace))
				.thenExecute(() -> {
					var kill = hunter.driver.kill();
					helper.assertTrue(kill != null, "left no kill: " + hunter.trace);
					lies[0] = new Vec3(kill.x(), kill.y(), kill.z());
					Vec3 at = helper.relativeVec(lies[0]);
					Vec3 behind = helper.absoluteVec(new Vec3(at.x - 7, 2, at.z));
					hunter.mob.snapTo(behind.x, behind.y, behind.z);
					for (int dz = -3; dz <= 3; dz++) {
						for (int y = 2; y <= 4; y++) {
							helper.setBlock((int) at.x - 3, y, (int) at.z + dz, Blocks.STONE);
						}
					}
					hunter.hunger = 0.9;
				})
				.thenWaitUntil(() -> helper.assertTrue(hunter.eating(), "does not eat again: " + hunter.trace))
				.thenExecute(() -> helper.assertTrue(hunter.mob.position().distanceTo(lies[0]) <= PredatorFeed.AT_FOOD + 0.1,
						"eats away from its kill: " + hunter.trace))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void withNoPlaceInReachItEatsWhereItKilled(GameTestHelper helper) {
		var hunter = new Hunter(helper, 0, false);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		Vec3[] fell = {null};
		helper.onEachTick(() -> {
			helper.assertTrue(!hunter.driver.behaviour().equals("carry"), "carried it nowhere: " + hunter.trace);
			if (hunter.eating() && fell[0] == null) {
				fell[0] = hunter.mob.position();
				var kill = hunter.driver.kill();
				helper.assertTrue(new Vec3(kill.x(), kill.y(), kill.z()).distanceTo(fell[0]) <= PredatorFeed.AT_FOOD + 0.1,
						"eats away from its kill: " + hunter.trace);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunter.hunger < 0.01 && !hunter.driver.active(),
						"not fed: " + hunter.trace))
				.thenExecute(() -> helper.assertTrue(fell[0] != null && !hunter.said("carry null"),
						"no reason: " + hunter.trace))
				.thenSucceed();
	}

	/** A threat's {@code stop} on the way: the kill lies where it was dropped, and it eats it there. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void aThreatDuringTheCarryLeavesTheKillWhereItIs(GameTestHelper helper) {
		var hunter = new Hunter(helper, 0, true);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		Vec3[] dropped = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunter.driver.behaviour().equals("carry")
						&& hunter.mob.position().distanceTo(helper.absoluteVec(COVER)) < 6, "not carrying yet: " + hunter.trace))
				.thenExecute(() -> {
					helper.assertTrue(hunter.mob.carried() == EntityTypes.PIG, "carries no pig to draw");
					hunter.driver.stop("a threat");
					helper.assertTrue(hunter.mob.carried() == null, "dropped it and still draws it");
					dropped[0] = hunter.mob.position();
					var kill = hunter.driver.kill();
					helper.assertTrue(kill != null && new Vec3(kill.x(), kill.y(), kill.z()).distanceTo(dropped[0]) < 0.1,
							"the kill is not where it was dropped");
					helper.assertTrue(hunter.driver.active() && !hunter.driver.behaviour().equals("carry"), "went on carrying");
				})
				.thenWaitUntil(() -> helper.assertTrue(hunter.eating(), "not eating: " + hunter.trace))
				.thenExecute(() -> {
					helper.assertTrue(hunter.mob.position().distanceTo(dropped[0]) <= PredatorFeed.AT_FOOD + 0.1,
							"ate away from where it dropped the kill: " + hunter.trace);
					helper.assertTrue(hunter.mob.position().distanceTo(helper.absoluteVec(COVER)) > 3, "carried it on: " + hunter.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(hunter.hunger < 0.01 && !hunter.driver.active(),
						"not fed: " + hunter.trace))
				.thenSucceed();
	}

	/** A reload ends the carry, as the kill then lies where the hunter was: nothing is left in its mouth. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void aReloadedHunterKeepsItsKillButCarriesNothing(GameTestHelper helper) {
		var hunter = new Hunter(helper, 0, true);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.mob.carried() == EntityTypes.PIG, "not carrying: " + hunter.trace))
				.thenExecute(() -> {
					var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
					hunter.mob.saveWithoutId(out);
					var loaded = helper.spawnWithNoFreeWill(Species.BEAR, START);
					loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
							out.buildResult()));
					var again = new HuntDriver(routine(0), loaded, Hunter::profile, 1, Marks.SITE);
					again.restore(hunter.driver.saved());
					helper.assertTrue(again.kill() != null && loaded.carried() == null, "draws a kill it does not carry");
					loaded.discard();
				})
				.thenSucceed();
	}

	private static HuntRoutine routine(int returns) {
		var diet = new HuntRoutine.Diet(1, 500, Map.of("ground", 7.9F), HuntRoutine.How.PURSUIT,
				List.of(new HuntRoutine.Selector("kind", "carnivore")), List.of(), false);
		var carry = new HuntRoutine.Carry("carry", new Gait("walk", 1.5F), new GroundRestPlace("cover", "ground"), null);
		return new HuntRoutine(new HuntRoutine.Hunt("hunt", 0.6, 16, null, "bear", Set.of("ground"), List.of(diet), null,
				new HuntRoutine.Chase(new Gait("run", 7.9F), 40), "attack", false, new GroundPlan.Duration(900, 900)),
				new GroundPlan.Action("eat_kill", "eat_ground", new GroundPlan.Duration(HOLD, HOLD)),
				carry, returns);
	}

	/** A bear on the pad whose hunt the test ticks, at a hunger that only its meals and the test change. */
	private static final class Hunter {
		final GameTestHelper helper;
		final Grazer mob;
		final HuntDriver driver;
		final List<String> trace = new ArrayList<>();
		double hunger = 0.8;
		boolean gone;

		Hunter(GameTestHelper helper, int returns, boolean cover) {
			this.helper = helper;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			if (cover) {
				helper.setBlock((int) COVER.x, (int) COVER.y, (int) COVER.z, Blocks.CARPET.blue());
			}
			mob = helper.spawnWithNoFreeWill(Species.BEAR, START);
			mob.manual();
			driver = new HuntDriver(routine(returns), mob, Hunter::profile, 1, Marks.SITE);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					driver.mark(mark);
				}
			});
			helper.onEachTick(() -> {
				if (gone) {
					return;
				}
				this.hunger = driver.tick(this.hunger);
				String now = driver.behaviour() + " " + driver.phase() + ": " + driver.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		static HuntRoutine.@Nullable Profile profile(LivingEntity other) {
			String name = EntityType.getKey(other.getType()).getPath();
			return name.equals("pig")
					? new HuntRoutine.Profile(name, null, 80, Set.of("mammal"), Set.of(), 4, Set.of()) : null;
		}

		List<Carcass> carcasses() {
			return helper.getLevel().getEntitiesOfClass(Carcass.class, helper.getBounds().inflate(4));
		}

		/** The one carcass on the pad. */
		Carcass carcass() {
			List<Carcass> all = carcasses();
			helper.assertTrue(all.size() == 1, all.size() + " carcasses: " + trace);
			return all.getFirst();
		}

		boolean said(String reason) {
			return trace.stream().anyMatch(t -> t.contains(reason));
		}

		boolean eating() {
			return driver.behaviour().equals("eat_kill") && mob.action() != null && mob.action().name().equals("eat_ground");
		}
	}
}
