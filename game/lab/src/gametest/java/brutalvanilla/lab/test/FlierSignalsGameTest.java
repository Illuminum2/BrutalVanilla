package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.FlightDriver;
import brutalvanilla.kit.FlightRoutine;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.Needs;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.DomesticCatPlan;
import brutalvanilla.lab.gen.EurasianLynxPlan;
import brutalvanilla.lab.gen.GoldenEagleFlight;
import brutalvanilla.lab.gen.GriffonVultureFlight;
import brutalvanilla.lab.gen.PreyProfiles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Fliers and the signals {@code food} and {@code threat} (#385, #449, #450), each bird by its own generated plan: a
 * vulture and an eagle at one carcass with others, by the rules the animals on the ground go by.
 */
public final class FlierSignalsGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	/** An environment of its own, which runs its test while no others do. */
	private static final String APART = "brutalvanilla-lab-test:apart_kill";
	private static final int PAD_SIZE = 25, SECOND = 20;
	/** Blocks round the pad kept loaded: more than its circle reaches past the pad. */
	private static final int AROUND = 40;
	/** Where the hyena waits before it comes to take the kill. */
	private static final Vec3 AWAY = new Vec3(23.5, 2, 1.5);
	private static final long DAWN = 23500;
	private static final String WARNING = "threat";
	private static final BlockPos CARCASS = new BlockPos(8, 2, 12), LEDGE = new BlockPos(18, 4, 12);
	/** Within 32 blocks of the kill, away from the flight in from the ledge. */
	private static final BlockPos RETREAT = CARCASS.west(29);

	/** Remove the meal on the very tick that would satisfy hunger, between ordinary decisions. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 56, skyAccess = true)
	public void aVultureCannotFinishAMissingMeal(GameTestHelper helper) {
		stage(helper, true);
		var plan = GriffonVultureFlight.PLAN;
		var routine = plan.routine();
		var feed = routine.feed();
		var bite = new GroundPlan.Action(feed.action().name(), feed.action().clip(), new GroundPlan.Duration(1, 1));
		var shortFeed = new FlightRoutine.Feed(bite, feed.hungerAbove(), feed.carcassWithin(), feed.zones(), feed.comes());
		var shortMeal = new FlightRoutine(routine.soar(), shortFeed, routine.flyTo(), routine.rest(), routine.watch());
		Grazer bird = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE, Vec3.atBottomCenterOf(CARCASS.east()));
		bird.manual();
		var driver = new FlightDriver(shortMeal, plan.times(), plan.soar(), plan.fly(), plan.walk(), bird,
				helper.absolutePos(LEDGE), (level, from, within) -> Marks.SITE.carcasses(level, from, within).stream()
						.map(s -> new Vec3(s.x(), s.y(), s.z())).findFirst().orElse(null), 1);
		driver.drives(0.9, 0);
		helper.onEachTick(() -> {
			if (bird.isHeld() && bird.action().name().equals(bite.clip())) {
				helper.setBlock(CARCASS, Blocks.AIR);
				driver.tick(LabAnimal.DAY);
				helper.assertTrue(driver.needs().hunger() > 0.8, "got credit for a carcass that was gone");
				helper.succeed();
				return;
			}
			driver.tick(LabAnimal.DAY);
		});
	}

	/** The lighter eagle leaves its kill to the vulture, which eats its fill there. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 56, skyAccess = true)
	public void aVultureTakesALighterEaglesKill(GameTestHelper helper) {
		Vec3 kill = stage(helper, false);
		Bird eagle = new Bird(helper, Species.GOLDEN_EAGLE, GoldenEagleFlight.PLAN, CARCASS);
		eagle.driver.restore(new Needs(0.9, 0, 0, new Needs.Kill(kill.x, kill.y, kill.z, GroundSite.GROUND, 0, true)));
		Bird vulture = new Bird(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, LEDGE);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(eagle.eats(), "the eagle does not eat: " + eagle.trace))
				.thenExecute(() -> {
					vulture.driver.drives(0.8, 0);
					vulture.on = true;
				})
				.thenWaitUntil(() -> helper.assertTrue(vulture.eats(), "does not eat: " + vulture.trace + eagle.trace))
				.thenExecute(() -> {
					helper.assertTrue(vulture.said("drawn to another's kill"), "came by itself: " + vulture.trace);
					helper.assertTrue(eagle.said("gave way to the griffon_vulture"), "still at it: " + eagle.trace);
					helper.assertTrue(eagle.driver.needs().kill() == null, "still has " + eagle.driver.needs().kill());
				})
				.thenWaitUntil(() -> helper.assertTrue(vulture.driver.needs().hunger() < 0.05, "not fed: " + vulture.trace))
				.thenSucceed();
	}

	/**
	 * In sight and near enough for the signal, but heavier than the bird: it waits until the lynx has left. Apart from
	 * the other tests: a vulture sees 96 blocks, and may go to a carcass in one of theirs.
	 */
	@GameTest(structure = PAD, environment = APART, maxTicks = 2400, padding = 56, skyAccess = true)
	public void aVultureLeavesAHeavierHunterItsKill(GameTestHelper helper) {
		Vec3 kill = stage(helper, false);
		var lynx = new Hunter(helper, Species.EURASIAN_LYNX, EurasianLynxPlan.PLAN, kill);
		Bird vulture = new Bird(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, LEDGE);
		vulture.driver.drives(0.8, 0);
		vulture.on = true;
		helper.startSequence()
				.thenExecuteFor(15 * SECOND, () -> helper.assertFalse(vulture.driver.behaviour().equals("feed"),
						"came with the lynx at it: " + vulture.trace))
				.thenExecute(() -> lynx.atIt(false))
				.thenWaitUntil(() -> helper.assertTrue(vulture.eats(), "does not eat: " + vulture.trace))
				.thenExecute(() -> {
					helper.assertTrue(lynx.mob.isAlive() && lynx.mob.blockPosition().equals(helper.absolutePos(RETREAT)),
							"lost the hunter at " + helper.relativeVec(lynx.mob.position()));
					helper.assertTrue(lynx.routine.needs().kill() != null, "took it from the heavier one");
				})
				.thenSucceed();
	}

	/** The same kill, its hunter lighter than the bird: that one is told to give way. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 56, skyAccess = true)
	public void aLighterHunterGivesWayToAVulture(GameTestHelper helper) {
		Vec3 kill = stage(helper, false);
		var cat = new Hunter(helper, Species.DOMESTIC_CAT, DomesticCatPlan.PLAN, kill);
		Bird vulture = new Bird(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, LEDGE);
		vulture.driver.drives(0.8, 0);
		vulture.on = true;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.routine.reason().equals("gave way to the griffon_vulture")
						&& cat.routine.needs().kill() == null, "not driven off: " + vulture.trace))
				.thenWaitUntil(() -> helper.assertTrue(vulture.eats(), "does not eat: " + vulture.trace))
				.thenSucceed();
	}

	/** The heavier hyena comes to the carcass a vulture eats from, and the bird leaves it. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 56, skyAccess = true)
	public void aHyenaDrivesAVultureOffItsCarcass(GameTestHelper helper) {
		stage(helper, true);
		Bird vulture = new Bird(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, CARCASS.east());
		vulture.driver.drives(0.95, 0);
		vulture.on = true;
		Ground hyena = new Ground(helper, Species.SPOTTED_HYENA, AWAY);
		// Near enough to arrive while the bird still eats.
		Vec3 comes = helper.absoluteVec(new Vec3(15.5, 2, 12.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(vulture.eats(), "does not eat: " + vulture.trace))
				.thenExecute(() -> {
					hyena.mob.teleportTo(comes.x, comes.y, comes.z);
					hyena.start(0.9);
				})
				.thenWaitUntil(() -> helper.assertTrue(vulture.said("gave way to the spotted_hyena"),
						"stays: " + vulture.trace + hyena.trace))
				.thenWaitUntil(() -> helper.assertTrue(vulture.mob.position().distanceTo(hyena.mob.position()) > 4,
						"does not go: " + vulture.trace))
				.thenExecuteFor(3 * SECOND, () -> helper.assertFalse(vulture.eats(), "eats beside it: " + vulture.trace))
				.thenSucceed();
	}

	/** Its own kind it does not drive off: the second eats from the kill the first one eats from. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 56, skyAccess = true)
	public void vulturesShareAKill(GameTestHelper helper) {
		Vec3 kill = stage(helper, false);
		var lynx = new Hunter(helper, Species.EURASIAN_LYNX, EurasianLynxPlan.PLAN, kill);
		lynx.atIt(false);
		Bird first = new Bird(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, CARCASS.east());
		Bird second = new Bird(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, LEDGE);
		// Not hungry enough to squabble over it.
		first.driver.drives(0.39, 0);
		first.on = true;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(first.eats(), "does not eat: " + first.trace))
				.thenExecute(() -> {
					second.driver.drives(0.39, 0);
					second.on = true;
				})
				.thenWaitUntil(() -> helper.assertTrue(second.eats(), "does not come: " + second.trace))
				.thenExecute(() -> helper.assertFalse(first.said("gave way"), "driven off: " + first.trace))
				.thenSucceed();
	}

	/** A cat that hit it at its carcass is what it warns there: the lighter, shyer cat goes away. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 56, skyAccess = true)
	public void aVulturesWarningDrivesACatOff(GameTestHelper helper) {
		stage(helper, true);
		Bird vulture = new Bird(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, CARCASS.east());
		vulture.driver.drives(0.95, 0);
		vulture.on = true;
		Ground cat = new Ground(helper, Species.DOMESTIC_CAT, new Vec3(12.5, 2, 12.5));
		cat.start(0);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(vulture.eats(), "does not eat: " + vulture.trace))
				.thenExecute(() -> vulture.mob.hurtServer(helper.getLevel(),
						vulture.mob.damageSources().mobAttack(cat.mob), 1))
				.thenWaitUntil(() -> helper.assertTrue(vulture.driver.behaviour().equals("guard_carcass"),
						"does not warn: " + vulture.trace))
				.thenWaitUntil(() -> helper.assertTrue(cat.said("warned off by the griffon_vulture"),
						"not warned off: " + cat.trace + vulture.trace))
				.thenSucceed();
	}

	/** Idle on the ground a vulture walks off from a heavier animal's warning at it; a lighter one's it does not mind. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 56, skyAccess = true)
	public void anIdleVultureGivesWayToAWarning(GameTestHelper helper) {
		stage(helper, false);
		Bird vulture = new Bird(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, CARCASS);
		vulture.dayTime = DAWN;
		vulture.driver.drives(0, 0);
		vulture.on = true;
		Vec3 beside = Vec3.atBottomCenterOf(CARCASS.west(3));
		Grazer cat = helper.spawnWithNoFreeWill(Species.DOMESTIC_CAT, beside);
		cat.manual();
		// Heavier, but no predator: from one of those this near it flees unwarned.
		Grazer boar = helper.spawnWithNoFreeWill(Species.WILD_BOAR, beside);
		boar.manual();
		Vec3[] stood = {null};
		helper.startSequence()
				.thenIdle(2 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(vulture.driver.behaviour().equals("idle"), "not idle: " + vulture.trace);
					warn(cat, vulture);
					boar.earTarget(cat);
					vulture.driver.hear(WARNING, boar);
				})
				.thenExecuteFor(2 * SECOND, () -> helper.assertFalse(vulture.said("warned off"), "gave way: " + vulture.trace))
				.thenExecute(() -> {
					stood[0] = vulture.mob.position();
					warn(boar, vulture);
				})
				.thenWaitUntil(() -> helper.assertTrue(vulture.said("warned off by the wild_boar"), "stays: " + vulture.trace))
				.thenWaitUntil(() -> helper.assertTrue(vulture.mob.position().distanceTo(stood[0]) > 2
						&& vulture.driver.gait().equals("walk"), "does not walk off: " + vulture.trace))
				.thenSucceed();
	}

	private static void warn(AnimatedMob warner, Bird at) {
		warner.earTarget(at.mob);
		at.driver.hear(WARNING, warner);
	}

	private static HuntRoutine.@Nullable Profile profile(LivingEntity other) {
		return other instanceof LabAnimal animal ? PreyProfiles.BY_MOB.get(animal.name()) : null;
	}

	/** Grass and its ledge; where the carcass lies, marked for all or not. */
	private static Vec3 stage(GameTestHelper helper, boolean marked) {
		Walls.open(helper);
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		for (int y = 2; y < LEDGE.getY(); y++) {
			helper.setBlock(LEDGE.getX(), y, LEDGE.getZ(), Blocks.STONE);
		}
		BlockPos a = helper.absolutePos(new BlockPos(-AROUND, 0, -AROUND));
		BlockPos b = helper.absolutePos(new BlockPos(PAD_SIZE + AROUND, 0, PAD_SIZE + AROUND));
		for (int cx = Math.min(a.getX(), b.getX()) >> 4; cx <= Math.max(a.getX(), b.getX()) >> 4; cx++) {
			for (int cz = Math.min(a.getZ(), b.getZ()) >> 4; cz <= Math.max(a.getZ(), b.getZ()) >> 4; cz++) {
				helper.getLevel().setChunkForced(cx, cz, true);
			}
		}
		if (marked) {
			helper.setBlock(CARCASS, Blocks.CARPET.pink());
		}
		return Vec3.atBottomCenterOf(helper.absolutePos(CARCASS));
	}

	/** What an animal did, each new reason once. */
	private abstract static class Animal {
		final Grazer mob;
		final List<String> trace = new ArrayList<>();
		boolean on;

		Animal(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
			mob = helper.spawnWithNoFreeWill(type, at);
			mob.manual();
		}

		final void run(GameTestHelper helper, Runnable tick, Supplier<String> says) {
			helper.onEachTick(() -> {
				if (!on) {
					return;
				}
				tick.run();
				String now = mob.name() + " " + says.get();
				if (trace.isEmpty() || !trace.getLast().endsWith(now)) {
					trace.add(helper.getTick() + " " + now);
				}
			});
		}

		final boolean said(String part) {
			return trace.stream().anyMatch(t -> t.contains(part));
		}
	}

	private static final class Bird extends Animal {
		final FlightDriver driver;
		long dayTime = LabAnimal.DAY;

		Bird(GameTestHelper helper, EntityType<Grazer> type, FlightDriver.Plan plan, BlockPos at) {
			super(helper, type, Vec3.atBottomCenterOf(at));
			on = type == Species.GOLDEN_EAGLE;
			driver = new FlightDriver(plan, mob, helper.absolutePos(LEDGE), (level, from, within) ->
					Marks.SITE.carcasses(level, from, within).stream().map(s -> new Vec3(s.x(), s.y(), s.z()))
							.min(Comparator.comparingDouble(from::distanceToSqr)).orElse(null),
					FlierSignalsGameTest::profile, Marks.SITE, 1);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					driver.mark(mark);
				}
			});
			run(helper, () -> driver.tick(dayTime),
					() -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		}

		boolean eats() {
			return mob.action() != null && mob.action().name().equals("eat_ground")
					&& mob.phase() == MobAnimation.Phase.HOLD;
		}
	}

	/** One of the lab's animals on its own routine, once it is on. */
	private static final class Ground extends Animal {
		Ground(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
			super(helper, type, at);
			run(helper, () -> { }, () -> mob.behaviour() + ": " + mob.reason());
		}

		void start(double hunger) {
			mob.automatic("day");
			mob.drives(hunger, 0, false);
			on = true;
		}
	}

	/** An animal that stands at its kill, or has left it; it does nothing else. */
	private static final class Hunter {
		private final Grazer mob;
		private final GameTestHelper helper;
		private final GroundPlan plan;
		private final Vec3 kill;
		GroundRoutine routine;

		Hunter(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, Vec3 kill) {
			this.helper = helper;
			this.plan = plan;
			this.kill = kill;
			mob = helper.spawnWithNoFreeWill(type, Vec3.atBottomCenterOf(CARCASS.west()));
			mob.manual();
			atIt(true);
		}

		void atIt(boolean atIt) {
			// Afresh, as after a load: a kill it is at is not replaced by another.
			routine = new GroundRoutine(plan, mob, Marks.SITE, FlierSignalsGameTest::profile, 1);
			routine.restore(new Needs(0.9, 0, 0, new Needs.Kill(kill.x, kill.y, kill.z, GroundSite.GROUND, 1, atIt)));
			if (!atIt) {
				// Leaving it beneath the bird's circle can provoke a second flight from the lynx.
				// This spot lies inside the loaded margin but beyond the grass of the pad.
				helper.setBlock(RETREAT.below(), Blocks.GRASS_BLOCK);
				Vec3 away = Vec3.atBottomCenterOf(helper.absolutePos(RETREAT));
				mob.teleportTo(away.x, away.y, away.z);
			}
		}
	}
}
