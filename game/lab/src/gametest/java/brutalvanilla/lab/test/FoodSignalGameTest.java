package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.FoodSignal;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.GreyWolfPlan;
import brutalvanilla.lab.gen.LionPlan;
import brutalvanilla.lab.gen.PolarBearPlan;
import brutalvanilla.lab.gen.PreyProfiles;
import brutalvanilla.lab.gen.SpottedHyenaPlan;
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

	/** The same hyena without its plan's own reaction (and no hunt): the signal's default keeps the lighter one away. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 40)
	public void aLighterOneStaysAway(GameTestHelper helper) {
		GroundPlan plan = SpottedHyenaPlan.PLAN;
		var shy = plan.carrion().with(new FoodSignal.Comes(plan.carrion().comes().signal(), Map.of()));
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, HUNTER, LabAnimal.NIGHT);
		var hyena = new Animal(helper, Species.SPOTTED_HYENA, new GroundPlan(plan.wander(), plan.feeds(), plan.rest(),
				null, null, null, null, shy), COMER, LabAnimal.NIGHT);
		kills(helper, Species.PLAINS_ZEBRA, lion)
				.thenExecute(() -> hyena.comes(0.8))
				.thenWaitUntil(() -> helper.assertTrue(hyena.said("its hunter is still at the kill"),
						"no reason: " + hyena.trace))
				.thenExecuteFor(5 * SECOND, () -> helper.assertFalse(hyena.routine.behaviour().equals("scavenge"),
						"came: " + hyena.trace))
				.thenSucceed();
	}

	/** The first drives the wolf off; at the kill it is the one the second sees there. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aSecondHyenaJoinsTheFirstAtTheKillItTook(GameTestHelper helper) {
		var wolf = new Animal(helper, Species.GREY_WOLF, GreyWolfPlan.PLAN, HUNTER, LabAnimal.NIGHT);
		var first = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, COMER, LabAnimal.NIGHT);
		var second = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, PREY.add(1, 0, 6), LabAnimal.NIGHT);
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

	/** The hunter kills weak prey in front of it and eats; the others stand where they are until they come. */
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
		private boolean runs;

		Animal(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, Vec3 at, long time) {
			mob = helper.spawnWithNoFreeWill(type, at);
			mob.manual();
			routine = new GroundRoutine(plan, mob, GroundSite.GRASS,
					other -> other instanceof LabAnimal animal ? PreyProfiles.BY_MOB.get(animal.name()) : null, 1);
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

		/** Its routine runs from now on, this hungry and rested. */
		void comes(double hunger) {
			routine.drives(hunger, 0, false);
			runs = true;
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
