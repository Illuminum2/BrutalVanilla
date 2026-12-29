package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.FoodSignal;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.BearPlan;
import brutalvanilla.lab.gen.EurasianLynxPlan;
import brutalvanilla.lab.gen.GreyWolfPlan;
import brutalvanilla.lab.gen.LionPlan;
import brutalvanilla.lab.gen.PolarBearPlan;
import brutalvanilla.lab.gen.PreyProfiles;
import brutalvanilla.lab.gen.SpottedHyenaPlan;
import brutalvanilla.lab.gen.StripedSkunkPlan;
import brutalvanilla.lab.gen.WildBoarPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The {@code food} signal (#385, #450), each animal by its own generated plan: a hunter kills and eats, and a hungry
 * carrion eater that sees it comes when it is the heavier one, or whatever its weight when its plan says so (the
 * hyena). The lighter one gives way.
 */
public final class FoodSignalGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Vec3 HUNTER = new Vec3(4.5, 2.0, 12.5);
	private static final Vec3 PREY = new Vec3(8.5, 2.0, 12.5);
	/** 10 blocks from the prey: within the signal's 16. */
	private static final Vec3 COMER = new Vec3(18.5, 2.0, 12.5);
	/** Within the signal's 16 too, but further than the 12 at which a hunter answers one that stays away. */
	private static final Vec3 ONLOOKER = new Vec3(22, 2.0, 12.5);
	/** Where a fed hunter goes and the others wait: 18 blocks from the prey, where none of them is a threat yet. */
	private static final Vec3 AWAY = new Vec3(23.5, 2.0, 2.5);

	/** 450 kg against 38: it comes, though its own feed eats only where it stands, and the wolf leaves it the kill. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aPolarBearTakesAWolfsKill(GameTestHelper helper) {
		var wolf = new Animal(helper, Species.GREY_WOLF, GreyWolfPlan.PLAN, HUNTER, LabAnimal.DAY);
		var bear = new Animal(helper, Species.POLAR_BEAR, PolarBearPlan.PLAN, COMER, LabAnimal.DAY);
		kills(helper, Species.DOMESTIC_SHEEP, wolf)
				.thenExecute(() -> bear.comes(0.8))
				.thenWaitUntil(() -> helper.assertTrue(bear.eats("forage"), "not eating: " + bear.trace + wolf.trace))
				.thenExecute(() -> {
					helper.assertTrue(bear.said("drawn to another's kill") || bear.said("going to the carcass"),
							"no reason: " + bear.trace);
					helper.assertTrue(wolf.said("gave way to the polar_bear") && !wolf.eats("eat_kill"),
							"did not give way: " + wolf.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(bear.routine.needs().hunger() < 0.05, "not fed: " + bear.trace))
				.thenExecute(() -> helper.assertTrue(wolf.trace.stream().filter(t -> t.endsWith("eating")).count() <= 1,
						"went back to its meal: " + wolf.trace))
				.thenSucceed();
	}

	/** A cub weighs its own 25 kg, not its mother's 450: more than a lynx of 22. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aPolarBearCubTakesALynxsKill(GameTestHelper helper) {
		var lynx = new Animal(helper, Species.EURASIAN_LYNX, EurasianLynxPlan.PLAN, HUNTER, LabAnimal.NIGHT);
		var cub = new Animal(helper, Species.POLAR_BEAR, PolarBearPlan.PLAN, COMER, LabAnimal.NIGHT);
		cub.mob.setForm(AnimatedMob.YOUNG);
		kills(helper, Species.ALPINE_CHAMOIS, lynx)
				.thenExecute(() -> cub.comes(0.8))
				.thenWaitUntil(() -> helper.assertTrue(cub.eats("forage"), "not eating: " + cub.trace + lynx.trace))
				.thenExecute(() -> helper.assertTrue(lynx.said("gave way to the polar_bear"),
						"did not give way: " + lynx.trace))
				.thenSucceed();
	}

	/** Less than a wolf of 38: the kill its mother would take, it leaves alone. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 40)
	public void aPolarBearCubLeavesAWolfItsKill(GameTestHelper helper) {
		var wolf = new Animal(helper, Species.GREY_WOLF, GreyWolfPlan.PLAN, HUNTER, LabAnimal.DAY);
		// Without its hunt, which would take the wolf for prey.
		GroundPlan plan = PolarBearPlan.PLAN;
		var cub = new Animal(helper, Species.POLAR_BEAR, new GroundPlan(plan.wander(), plan.feeds(), plan.rest(),
				null, null, null, null, plan.carrion()), ONLOOKER, LabAnimal.DAY);
		cub.mob.setForm(AnimatedMob.YOUNG);
		kills(helper, Species.DOMESTIC_SHEEP, wolf)
				.thenExecute(() -> cub.comes(0.8))
				.thenWaitUntil(() -> helper.assertTrue(cub.said("its hunter is still at the kill"),
						"no reason: " + cub.trace))
				.thenExecuteFor(5 * SECOND, () -> helper.assertFalse(cub.routine.behaviour().equals("forage")
						|| wolf.said("gave way"), "took it: " + cub.trace + wolf.trace))
				.thenSucceed();
	}

	/** What the bear's plan promises the lynx (kill_under_cover): it comes, and the lynx leaves it the kill. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aBearTakesALynxsKill(GameTestHelper helper) {
		takesALynxsKill(helper, Species.BEAR, BearPlan.PLAN, "bear");
	}

	/** 100 kg against 22: a boar takes it too, with its snout down as when it roots. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aWildBoarTakesALynxsKill(GameTestHelper helper) {
		takesALynxsKill(helper, Species.WILD_BOAR, WildBoarPlan.PLAN, "wild_boar");
	}

	private static void takesALynxsKill(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, String name) {
		var lynx = new Animal(helper, Species.EURASIAN_LYNX, EurasianLynxPlan.PLAN, HUNTER, LabAnimal.NIGHT);
		var comer = new Animal(helper, type, plan, COMER, LabAnimal.NIGHT);
		kills(helper, Species.ALPINE_CHAMOIS, lynx)
				.thenExecute(() -> comer.comes(0.8))
				.thenWaitUntil(() -> helper.assertTrue(comer.eats("scavenge"),
						"not eating: " + comer.trace + lynx.trace))
				.thenExecute(() -> helper.assertTrue(lynx.said("gave way to the " + name) && !lynx.eats("eat_kill"),
						"did not give way: " + lynx.trace))
				.thenWaitUntil(() -> helper.assertTrue(comer.routine.needs().hunger() < 0.05, "not fed: " + comer.trace))
				.thenSucceed();
	}

	/** 100 kg against 250, by its whole plan, threats too: it never eats there, and the bear keeps its kill. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 40)
	public void aWildBoarLeavesABearItsKill(GameTestHelper helper) {
		var bear = new Animal(helper, Species.BEAR, BearPlan.PLAN, HUNTER, LabAnimal.DAY);
		var boar = new Animal(helper, Species.WILD_BOAR, WildBoarPlan.PLAN, COMER, LabAnimal.DAY);
		kills(helper, Species.RED_DEER, bear)
				.thenExecute(() -> boar.comes(0.8))
				.thenExecuteFor(10 * SECOND, () -> helper.assertFalse(boar.routine.behaviour().equals("scavenge")
						|| bear.said("gave way"), "came: " + boar.trace + bear.trace))
				.thenExecute(() -> helper.assertFalse(boar.trace.isEmpty(), "its routine never ran"))
				.thenSucceed();
	}

	/** 60 kg against 190, but its plan comes to any kill: it eats beside the lion, which stays. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aHyenaEatsBesideALion(GameTestHelper helper) {
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, HUNTER, LabAnimal.NIGHT);
		var hyena = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, COMER, LabAnimal.NIGHT);
		kills(helper, Species.PLAINS_ZEBRA, lion)
				.thenExecute(() -> hyena.comes(0.8))
				.thenWaitUntil(() -> helper.assertTrue(hyena.eats("scavenge") && lion.eats("eat_kill"),
						"do not both eat: " + hyena.trace + lion.trace))
				.thenExecute(() -> helper.assertFalse(lion.said("gave way"), "gave way: " + lion.trace))
				.thenSucceed();
	}

	/** One that is not hungry comes to no kill: the eating lion is the threat to it that it is anywhere else. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 40)
	public void aFedHyenaFleesAnEatingLion(GameTestHelper helper) {
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, HUNTER, LabAnimal.NIGHT);
		var hyena = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, PREY.add(0, 0, 8), LabAnimal.NIGHT);
		kills(helper, Species.PLAINS_ZEBRA, lion)
				.thenExecute(() -> hyena.comes(0))
				.thenWaitUntil(() -> helper.assertTrue(hyena.said("flee: lion at "), "stays: " + hyena.trace))
				.thenSucceed();
	}

	/** The same hyena without its plan's own reaction (and no hunt): the signal's default keeps the lighter one away. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 40)
	public void aLighterOneStaysAway(GameTestHelper helper) {
		GroundPlan plan = SpottedHyenaPlan.PLAN;
		var shy = plan.carrion().with(new FoodSignal.Comes(plan.carrion().comes().signal(), Map.of()));
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, HUNTER, LabAnimal.NIGHT);
		var hyena = new Animal(helper, Species.SPOTTED_HYENA, new GroundPlan(plan.wander(), plan.feeds(), plan.rest(),
				null, null, null, null, shy), ONLOOKER, LabAnimal.NIGHT);
		kills(helper, Species.PLAINS_ZEBRA, lion)
				.thenExecute(() -> hyena.comes(0.8))
				.thenWaitUntil(() -> helper.assertTrue(hyena.said("its hunter is still at the kill"),
						"no reason: " + hyena.trace))
				.thenExecuteFor(5 * SECOND, () -> helper.assertFalse(hyena.routine.behaviour().equals("scavenge"),
						"came: " + hyena.trace))
				.thenSucceed();
	}

	/**
	 * The first drives the wolf off; at the kill it is the one the second sees there. The second starts 4 blocks from the
	 * kill: the first eats for some 12 seconds, and one that is pushed off on the way in needs a second more.
	 */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aSecondHyenaJoinsTheFirstAtTheKillItTook(GameTestHelper helper) {
		var wolf = new Animal(helper, Species.GREY_WOLF, GreyWolfPlan.PLAN, HUNTER, LabAnimal.NIGHT);
		var first = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, COMER, LabAnimal.NIGHT);
		var second = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, PREY.add(1, 0, 4), LabAnimal.NIGHT);
		kills(helper, Species.DOMESTIC_SHEEP, wolf)
				.thenExecute(() -> first.comes(0.8))
				.thenWaitUntil(() -> helper.assertTrue(first.eats("scavenge"), "not eating: " + first.trace))
				.thenExecute(() -> {
					helper.assertTrue(wolf.said("gave way to the spotted_hyena"), "did not give way: " + wolf.trace);
					second.comes(0.8);
				})
				.thenWaitUntil(() -> helper.assertTrue(first.eats("scavenge") && second.eats("scavenge"),
						"do not both eat: " + first.trace + second.trace))
				.thenSucceed();
	}

	/**
	 * 2.5 kg against 22: it keeps off while the lynx is there, and eats what the lynx leaves. Its walk there takes up to
	 * half a minute, as far as it strolled off meanwhile.
	 */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40)
	public void aSkunkEatsWhatALynxLeaves(GameTestHelper helper) {
		var lynx = new Animal(helper, Species.EURASIAN_LYNX, EurasianLynxPlan.PLAN, HUNTER, LabAnimal.NIGHT);
		var skunk = new Animal(helper, Species.STRIPED_SKUNK, StripedSkunkPlan.PLAN, COMER, LabAnimal.NIGHT);
		kills(helper, Species.ALPINE_CHAMOIS, lynx)
				.thenExecute(() -> skunk.comes(0.8))
				.thenExecuteFor(5 * SECOND, () -> helper.assertFalse(skunk.routine.behaviour().equals("scavenge")
						|| lynx.said("gave way"), "took it: " + skunk.trace + lynx.trace))
				.thenWaitUntil(() -> helper.assertTrue(!lynx.routine.behaviour().equals("eat_kill")
						&& lynx.routine.needs().hunger() < 0.05, "the lynx is not fed: " + lynx.trace))
				.thenExecute(() -> {
					lynx.leaves(helper.absoluteVec(AWAY));
					skunk.comes(0.8);
				})
				.thenWaitUntil(() -> helper.assertTrue(skunk.eats("scavenge"), "not eating: " + skunk.trace))
				.thenWaitUntil(() -> helper.assertTrue(skunk.routine.needs().hunger() < 0.05, "not fed: " + skunk.trace))
				.thenSucceed();
	}

	/** The hunter kills weak prey in front of it and eats; the others wait out of its way until they come. */
	private static GameTestSequence kills(GameTestHelper helper, EntityType<Grazer> takes, Animal hunter) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		Grazer prey = helper.spawnWithNoFreeWill(takes, PREY);
		prey.manual();
		prey.setHealth(1);
		hunter.comes(0.9);
		return helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.eats("eat_kill"), "not eating: " + hunter.trace));
	}

	/** An animal whose routine the test ticks itself, at one time of day. */
	private static final class Animal {
		final Grazer mob;
		final GroundRoutine routine;
		final List<String> trace = new ArrayList<>();
		private final Vec3 starts;
		private boolean runs;

		Animal(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, Vec3 at, long time) {
			starts = helper.absoluteVec(at);
			mob = helper.spawnWithNoFreeWill(type, AWAY);
			mob.manual();
			routine = new GroundRoutine(plan, mob, GroundSite.GRASS,
					other -> other instanceof LabAnimal animal ? PreyProfiles.of(animal.name(), animal.form()) : null, 1);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					routine.mark(mark);
				}
			});
			helper.onEachTick(() -> {
				if (!runs) {
					return;
				}
				routine.tick(time);
				String now = routine.behaviour() + ": " + routine.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		/** Its routine runs from now on and from its place, this hungry and rested. */
		void comes(double hunger) {
			if (!runs) {
				mob.teleportTo(starts.x, starts.y, starts.z);
			}
			routine.drives(hunger, 0, false);
			runs = true;
		}

		/** It is off its kill and stays there, its routine at rest. */
		void leaves(Vec3 to) {
			runs = false;
			mob.stopMove();
			mob.getNavigation().stop();
			mob.teleportTo(to.x, to.y, to.z);
		}

		boolean eats(String behaviour) {
			return routine.behaviour().equals(behaviour) && mob.action() != null
					&& mob.phase() == MobAnimation.Phase.HOLD;
		}

		boolean said(String reason) {
			return trace.stream().anyMatch(t -> t.contains(reason));
		}
	}
}
