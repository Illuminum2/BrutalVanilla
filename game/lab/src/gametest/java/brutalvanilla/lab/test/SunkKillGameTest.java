package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.phys.Vec3;

/**
 * A kill in the water draws other swimmers that eat carrion, by the {@code food} signal's rules on land (#385, #450):
 * two crocodiles by their own plan, one of 400 kg and the old form of 600 kg, in the pool of {@link CrocodileGameTest}.
 */
public final class SunkKillGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20;
	/** 12 blocks from the zebra: farther than a hunt starts, within the signal's 16. */
	private static final Vec3 COMER = new Vec3(8.5, 5, 7.5);

	/** The heavier one drives the hunter off and eats its kill. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void anOldCrocodileTakesAnothersKill(GameTestHelper helper) {
		var hunter = new Crocodile(helper, CrocodileGameTest.IN_POOL, false);
		var old = new Crocodile(helper, COMER, true);
		kills(helper, hunter)
				.thenExecute(old::comes)
				.thenWaitUntil(() -> helper.assertTrue(old.eats(), "not eating: " + old.trace + hunter.trace))
				.thenExecute(() -> {
					helper.assertTrue(old.said("drawn to another's kill"), "no reason: " + old.trace);
					helper.assertTrue(hunter.said("gave way to the crocodile") && !hunter.eats(),
							"did not give way: " + hunter.trace);
					helper.assertTrue(hunter.mob.needs().kill() == null && old.mob.needs().kill() != null,
							"whose kill: " + hunter.mob.needs() + old.mob.needs());
				})
				.thenWaitUntil(() -> helper.assertTrue(old.mob.needs().hunger() < 0.05, "not fed: " + old.trace))
				.thenExecute(() -> helper.assertFalse(hunter.eats(), "both eat: " + hunter.trace))
				.thenSucceed();
	}

	/** The lighter one leaves the heavier its kill, and eats from it once that one has gone. */
	@GameTest(structure = PAD, maxTicks = 4800, padding = 40)
	public void aLighterOneWaitsUntilTheKillIsLeft(GameTestHelper helper) {
		var old = new Crocodile(helper, CrocodileGameTest.IN_POOL, true);
		var lighter = new Crocodile(helper, COMER, false);
		kills(helper, old)
				.thenExecute(lighter::comes)
				.thenExecuteFor(5 * SECOND, () -> helper.assertFalse(lighter.said("drawn to another's kill")
						|| old.said("gave way"), "came: " + lighter.trace + old.trace))
				.thenWaitUntil(() -> helper.assertTrue(lighter.eats(), "not eating: " + lighter.trace + old.trace))
				.thenExecute(() -> helper.assertFalse(old.eats() || old.said("gave way"), "drove it off: " + old.trace))
				.thenSucceed();
	}

	/** The hunter kills the zebra at the pool's edge and eats. */
	private static GameTestSequence kills(GameTestHelper helper, Crocodile hunter) {
		CrocodileGameTest.pool(helper);
		LabAnimal zebra = helper.spawn(Species.PLAINS_ZEBRA, CrocodileGameTest.AT_THE_EDGE);
		zebra.manual();
		zebra.setHealth(CrocodileGameTest.ONE_BITE);
		hunter.comes();
		return helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.eats(), "no kill to eat: " + hunter.trace));
	}

	private static final class Crocodile {
		private final LabAnimal mob;
		private final List<String> trace = new ArrayList<>();

		Crocodile(GameTestHelper helper, Vec3 at, boolean old) {
			mob = helper.spawn(Species.CROCODILE, at);
			if (old) {
				mob.setForm("old");
			}
			mob.manual();
			helper.onEachTick(() -> {
				String now = mob.behaviour() + ": " + mob.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		void comes() {
			mob.automatic("day");
			mob.drives(0.9, 0, false);
		}

		boolean said(String what) {
			return trace.stream().anyMatch(t -> t.contains(what));
		}

		boolean eats() {
			return mob.behaviour().equals("eat_kill") && mob.action() != null
					&& mob.action().name().equals("eat_ground");
		}
	}
}
