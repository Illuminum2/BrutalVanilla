package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.LionPlan;
import brutalvanilla.lab.gen.PlainsZebraPlan;
import brutalvanilla.lab.gen.PreyProfiles;
import brutalvanilla.lab.gen.RedDeerPlan;
import brutalvanilla.lab.gen.TigerPlan;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A stalk ends once its prey has spotted the hunter ({@code spotted}). No animal takes a cat for a threat yet, so this
 * mod's data tags the tiger as one, standing in for the food web. A prey that does not notice is struck:
 * {@link HunterGameTest}.
 */
public final class SpottedGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);

	/** Past the deer's flee distance and within its alert's: it stands and looks. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aTigerGivesUpOnADeerThatLooksAtIt(GameTestHelper helper) {
		grass(helper);
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(14, 0, 0));
		tiger.routine.drives(0.8, 0, false);
		givesUp(helper, tiger, deer, "spotted by the red_deer");
	}

	/** The zebra does not see the lion as a threat, but the alarm of one of its herd is about it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aLionGivesUpOnAZebraThatHeardAnAlarmAboutIt(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, START);
		var zebra = new Animal(helper, Species.PLAINS_ZEBRA, PlainsZebraPlan.PLAN, START.add(8, 0, 0));
		var sentry = helper.spawnWithNoFreeWill(Species.PLAINS_ZEBRA, START.add(8, 0, 10));
		sentry.manual();
		lion.routine.drives(0.8, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(lion.routine.behaviour().equals("hunt"), "no hunt: " + lion.trace))
				.thenExecute(() -> {
					sentry.earTarget(lion.mob);
					zebra.routine.hear(GroundRoutine.ALARM, sentry);
				})
				.thenWaitUntil(() -> helper.assertTrue(lion.said("spotted by the plains_zebra"),
						"not given up: " + lion.trace))
				.thenSucceed();
	}

	/** It gives up once, unhurt prey, and does not start the same stalk again. */
	private static void givesUp(GameTestHelper helper, Animal hunter, Animal prey, String why) {
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.said(why), "not given up: " + hunter.trace))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(prey.mob.getHealth() == prey.mob.getMaxHealth(), "hurt: " + hunter.trace);
					helper.assertFalse(hunter.routine.behaviour().equals("hunt"), "stalks on: " + hunter.trace);
					helper.assertTrue(hunter.trace.stream().filter(t -> t.contains(" hunt: hungry")).count() == 1,
							"tried again: " + hunter.trace);
				})
				.thenSucceed();
	}

	private static void grass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	/** One whose routine the test ticks itself, at the middle of the day. */
	private static final class Animal {
		final Grazer mob;
		final GroundRoutine routine;
		final List<String> trace = new ArrayList<>();

		Animal(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, Vec3 at) {
			mob = helper.spawnWithNoFreeWill(type, at);
			mob.manual();
			routine = new GroundRoutine(plan, mob, GroundSite.GRASS,
					other -> other instanceof LabAnimal animal ? PreyProfiles.BY_MOB.get(animal.name()) : null, 1);
			routine.drives(0, 0, false);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					routine.mark(mark);
				}
			});
			helper.onEachTick(() -> {
				routine.tick(LabAnimal.DAY);
				String now = routine.behaviour() + ": " + routine.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		boolean said(String reason) {
			return trace.stream().anyMatch(t -> t.contains(reason));
		}
	}
}
