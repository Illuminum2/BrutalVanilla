package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * An alarm about a hunter is none to that hunter (#385, #450). Bear and sheep each live by their own plan: the sheep,
 * hit, runs and warns of the bear, whose own alert starts at a neighbour's alarm.
 */
public final class OwnAlarmGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 BEAR = new Vec3(5.5, 2.0, 12.5), SHEEP = new Vec3(12.5, 2.0, 12.5);
	/** Blows of the lab's bear that its sheep takes: it dies of the second one after the first made it call. */
	private static final float HEALTH = 10;

	/** It hunts on after the first blow, although the sheep's alarm is about it. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aBearHuntsOnWhenItsPreyWarnsOfIt(GameTestHelper helper) {
		List<String> trace = new ArrayList<>();
		grass(helper);
		Grazer bear = spawn(helper, Species.BEAR, BEAR, 0.9);
		Grazer sheep = spawn(helper, Species.DOMESTIC_SHEEP, SHEEP, 0);
		sheep.setHealth(HEALTH);
		helper.onEachTick(() -> {
			note(trace, bear);
			note(trace, sheep);
			helper.assertFalse(bear.reason().contains("alarm from a neighbour"), "alarmed by itself: " + trace);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.behaviour().equals("hunt"), "no hunt: " + trace))
				// The sheep minds even a calm bear, so whether its first blow lands is chance: here it does.
				.thenExecute(() -> sheep.hurtServer(helper.getLevel(), sheep.damageSources().mobAttack(bear), 1))
				.thenWaitUntil(() -> helper.assertTrue(sheep.getHealth() < HEALTH && sheep.behaviour().equals("flee"),
						"does not flee: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(bear.behaviour().equals("hunt"), "broke off: " + trace))
				.thenIdle(20)
				.thenSucceed();
	}

	/** The same sheep's alarm about a wolf still alarms the bear. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void anAlarmAboutAnotherStillAlarmsIt(GameTestHelper helper) {
		List<String> trace = new ArrayList<>();
		grass(helper);
		Grazer bear = spawn(helper, Species.BEAR, BEAR, 0);
		Grazer sheep = spawn(helper, Species.DOMESTIC_SHEEP, SHEEP, 0);
		// Too far for either to mind it by sight.
		Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, new Vec3(23.5, 2, 20.5));
		wolf.manual();
		helper.onEachTick(() -> {
			note(trace, bear);
			note(trace, sheep);
		});
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> {
					sheep.earTarget(wolf);
					bear.hear("alarm", sheep);
				})
				.thenWaitUntil(() -> helper.assertTrue(trace.stream().anyMatch(t -> t.contains("alarm from a neighbour")),
						"not alarmed: " + trace))
				.thenSucceed();
	}

	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, Vec3 at, double hunger) {
		Grazer mob = helper.spawnWithNoFreeWill(type, at);
		mob.automatic("day");
		mob.drives(hunger, 0, false);
		return mob;
	}

	private static void grass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	private static void note(List<String> trace, Grazer mob) {
		String now = mob.name() + " " + mob.behaviour() + ": " + mob.reason();
		if (trace.stream().noneMatch(t -> t.endsWith(now))) {
			trace.add(mob.tickCount + " " + now);
		}
	}
}
