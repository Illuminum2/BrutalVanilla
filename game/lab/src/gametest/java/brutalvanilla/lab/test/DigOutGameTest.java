package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.DigOut;
import brutalvanilla.kit.DigOutDriver;
import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.PredatorFeed;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.PreyProfiles;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A badger digs a rabbit out of its burrow and eats it (#450), run by a {@link DigOutDriver} of its own: no species of
 * the lab digs yet. The burrow is a brown carpet, which the test's site reports as the {@code burrow} zone, as the
 * lab's burrow mark does (#533).
 */
public final class DigOutGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Block BURROW = Blocks.CARPET.brown();
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);
	/** The burrow, 8 blocks from it. */
	private static final BlockPos HOLE = new BlockPos(14, 2, 12);
	private static final Vec3 AT_HOLE = Vec3.atBottomCenterOf(HOLE);
	private static final Action EAT = new Action("eat_kill", "eat_ground", new Duration(400, 1200));
	/** The badger's plan as {@code tools/dig_plan.py} writes it. */
	private static final DigOut BADGER = plan(new Duration(200, 800), EAT);
	/** The same with short holds, for the tests that are not about the whole dig. */
	private static final DigOut QUICK = plan(new Duration(40, 40), new Action("eat_kill", "eat_ground",
			new Duration(60, 60)));

	/** Hungry, it walks to the burrow, digs for its hold, finishes the rabbit with the game's own hit and eats it there. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 32)
	public void aHungryBadgerDigsOutARabbitAndEatsIt(GameTestHelper helper) {
		var badger = new Badger(helper, BADGER, 0.8);
		var rabbit = badger.rabbitAt(AT_HOLE);
		Vec3[] fell = {null};
		helper.onEachTick(() -> {
			if (badger.eating() && badger.driver.kill() != null) {
				fell[0] = new Vec3(badger.driver.kill().x(), badger.driver.kill().y(), badger.driver.kill().z());
				double off = badger.mob.position().distanceTo(fell[0]);
				helper.assertTrue(off <= PredatorFeed.AT_FOOD + 0.1, "eats " + off + " blocks from its kill: " + badger.trace);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!rabbit.isAlive(), "not killed: " + badger.trace))
				.thenExecute(() -> {
					helper.assertTrue(badger.phases.containsAll(EnumSet.of(DigOut.Phase.GO, DigOut.Phase.DIG,
							DigOut.Phase.FINISH)), "went through " + badger.phases + ": " + badger.trace);
					helper.assertTrue(rabbit.getLastHurtByMob() == badger.mob, "killed by something else");
					helper.assertTrue(badger.dug >= 200, "dug only " + badger.dug + " ticks");
					helper.assertTrue(badger.hunger > 0.7, "fed before it ate");
				})
				.thenWaitUntil(() -> helper.assertTrue(badger.eating() && badger.hunger < 0.4, "not eating: " + badger.trace))
				.thenWaitUntil(() -> helper.assertTrue(badger.hunger < 0.01 && !badger.driver.active()
						&& badger.mob.action() == null, "not fed: " + badger.trace))
				.thenExecute(() -> helper.assertTrue(fell[0] != null, "no carcass"))
				.thenSucceed();
	}

	/** A rabbit off its burrow is not dug for: the badger has no chase. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aRabbitInTheOpenIsLeft(GameTestHelper helper) {
		var badger = new Badger(helper, QUICK, 0.8);
		var rabbit = badger.rabbitAt(AT_HOLE.add(0, 0, 3));
		badger.leaves("leaves the european_rabbit not in a burrow", rabbit);
	}

	/** A chicken's places are perches: one that stands on a burrow is not in it. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aChickenThatStandsOnABurrowIsLeft(GameTestHelper helper) {
		var badger = new Badger(helper, QUICK, 0.8);
		var chicken = helper.spawnWithNoFreeWill(Species.CHICKEN, AT_HOLE);
		chicken.manual();
		badger.leaves("leaves the chicken not in a burrow", chicken);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aFedBadgerLeavesItsBurrowAlone(GameTestHelper helper) {
		var badger = new Badger(helper, QUICK, 0.4);
		var rabbit = badger.rabbitAt(AT_HOLE);
		badger.leaves("not hungry enough to dig", rabbit);
	}

	/** One that leaves its burrow while the badger digs is given up, and left alone for a while. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void preyThatLeavesItsBurrowIsGivenUp(GameTestHelper helper) {
		var badger = new Badger(helper, plan(new Duration(400, 400), EAT), 0.8);
		var rabbit = badger.rabbitAt(AT_HOLE);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(badger.driver.phase() == DigOut.Phase.DIG && badger.dug > 20,
						"not digging: " + badger.trace))
				.thenExecute(() -> teleport(helper, rabbit, AT_HOLE.add(0, 0, 4)))
				.thenWaitUntil(() -> helper.assertTrue(badger.said("not in a burrow: gave up the european_rabbit"),
						"not given up: " + badger.trace))
				.thenExecute(() -> teleport(helper, rabbit, AT_HOLE))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> helper.assertTrue(rabbit.isAlive() && !badger.driver.active()
						&& badger.mob.action() == null, "went on at once: " + badger.trace))
				.thenSucceed();
	}

	/** {@code at} on the pad. */
	private static void teleport(GameTestHelper helper, LivingEntity animal, Vec3 at) {
		Vec3 to = helper.absoluteVec(at);
		animal.teleportTo(to.x, to.y, to.z);
	}

	private static DigOut plan(Duration dig, Action eat) {
		return new DigOut(new DigOut.Dig("dig_out", 0.5, 16, "badger", new Gait("walk", 0.5F),
				List.of(new DigOut.Diet(0.05, 2, List.of(), List.of(new HuntRoutine.Selector("kind", "rodent")), false)),
				new Action("dig_out", "dig", dig), "attack"), eat);
	}

	/** A badger on the pad whose dig the test ticks itself, at a hunger that only its meal changes. */
	private static final class Badger {
		final GameTestHelper helper;
		final Grazer mob;
		final DigOutDriver driver;
		final Set<DigOut.Phase> phases = EnumSet.noneOf(DigOut.Phase.class);
		final List<String> trace = new ArrayList<>();
		double hunger;
		int dug;

		Badger(GameTestHelper helper, DigOut plan, double hunger) {
			this.helper = helper;
			this.hunger = hunger;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			helper.setBlock(HOLE, BURROW);
			mob = helper.spawnWithNoFreeWill(Species.BADGER, START);
			mob.manual();
			GroundSite site = new GroundSite() {
				@Override
				public GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
					return level.getBlockState(feet).is(BURROW) ? new GroundRestPlace.Observation("burrow", "burrow") : null;
				}
			};
			driver = new DigOutDriver(plan, mob, Badger::profile, site, 1);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					driver.mark(mark);
				}
			});
			helper.onEachTick(() -> {
				this.hunger = driver.tick(this.hunger);
				if (driver.phase() != null) {
					phases.add(driver.phase());
				}
				if (driver.phase() == DigOut.Phase.DIG && mob.action() != null && mob.action().name().equals("dig")) {
					dug++;
				}
				String now = driver.behaviour() + " " + driver.phase() + ": " + driver.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		Grazer rabbitAt(Vec3 at) {
			Grazer rabbit = helper.spawnWithNoFreeWill(Species.EUROPEAN_RABBIT, at);
			rabbit.manual();
			return rabbit;
		}

		/** As {@code tools/hunt_plan.py} writes the rabbit's profile; the chicken's is its own, and the test knows no other prey. */
		static HuntRoutine.@Nullable Profile profile(LivingEntity other) {
			return EntityType.getKey(other.getType()).getPath().equals("european_rabbit")
					? new HuntRoutine.Profile("european_rabbit", "burrower", 1.6, Set.of("mammal", "rodent"),
							Set.of("group"), 7.3F, Set.of("burrow"))
					: other.getType() == Species.CHICKEN ? PreyProfiles.BY_MOB.get("chicken") : null;
		}

		boolean said(String reason) {
			return trace.stream().anyMatch(t -> t.contains(reason));
		}

		boolean eating() {
			return driver.behaviour().equals("eat_kill") && mob.action() != null && mob.action().name().equals("eat_ground");
		}

		void leaves(String why, LivingEntity prey) {
			helper.onEachTick(() -> helper.assertTrue(!driver.active() && mob.action() == null, "dug: " + trace));
			helper.startSequence()
					.thenWaitUntil(() -> helper.assertTrue(said(why), "no reason: " + trace))
					.thenIdle(5 * SECOND)
					.thenExecute(() -> helper.assertTrue(prey.isAlive() && prey.getHealth() == prey.getMaxHealth(), "hurt"))
					.thenSucceed();
		}
	}
}
