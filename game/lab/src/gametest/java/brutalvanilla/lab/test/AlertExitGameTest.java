package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.DonkeyPlan;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * An alert's {@code hold} delays neither its end nor an escalation (owner's decision on #351). The donkey's is 6 to
 * 20 s, around its {@code threat_gone} of 10 s, so waiting for it would show in both.
 */
public final class AlertExitGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 SPOT = new Vec3(12.5, 2.0, 19.5);
	private static final int GONE = DonkeyPlan.PLAN.threats().alert().goneTicks();
	/** The routine looks at threats every 10 ticks: one such pass to notice, one to spare. */
	private static final int NOTICE = 20;

	/** Five donkeys, as a sampled hold could by chance be the shorter one for a single donkey. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void endsOnceTheThreatIsGone(GameTestHelper helper) {
		floor(helper);
		List<Grazer> donkeys = new ArrayList<>();
		for (int x = -8; x <= 8; x += 4) {
			donkeys.add(donkey(helper, SPOT.add(x, 0, 0)));
		}
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, SPOT.add(0, 0, -8));
		helper.startSequence()
				.thenWaitUntil(() -> donkeys.forEach(d -> assertChose(helper, d, "alert")))
				.thenExecute(wolf::discard)
				.thenExecuteFor(GONE - NOTICE, () -> donkeys.forEach(d -> assertChose(helper, d, "alert")))
				.thenExecuteAfter(2 * NOTICE, () -> donkeys.forEach(d -> helper.assertFalse(
						d.behaviour().equals("alert"), "still watching " + (GONE + NOTICE) + " ticks after the threat")))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void escalatesAtOnce(GameTestHelper helper) {
		floor(helper);
		Grazer donkey = donkey(helper, SPOT);
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, SPOT.add(0, 0, -8));
		helper.startSequence()
				.thenWaitUntil(() -> assertChose(helper, donkey, "alert"))
				.thenExecute(() -> {
					Vec3 near = donkey.position().add(0, 0, -2);
					wolf.snapTo(near.x, near.y, near.z);
				})
				.thenExecuteAfter(NOTICE, () -> assertChose(helper, donkey, "flee"))
				.thenSucceed();
	}

	/** A wolf that stays where it is in sight holds nobody for good; one that then comes nearer is watched again. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void endsWhenTheThreatComesNoNearer(GameTestHelper helper) {
		floor(helper);
		Grazer donkey = donkey(helper, SPOT);
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, SPOT.add(0, 0, -9));
		helper.startSequence()
				.thenWaitUntil(() -> assertChose(helper, donkey, "alert"))
				.thenExecuteFor(GONE - NOTICE, () -> assertChose(helper, donkey, "alert"))
				.thenExecuteAfter(2 * NOTICE, () -> helper.assertFalse(donkey.behaviour().equals("alert"),
						"still watching: " + donkey.reason()))
				.thenExecuteFor(GONE, () -> helper.assertFalse(donkey.behaviour().equals("alert"),
						"watches it again: " + donkey.reason()))
				.thenExecute(() -> {
					Vec3 nearer = donkey.position().add(0, 0, -5.5);
					wolf.snapTo(nearer.x, nearer.y, nearer.z);
				})
				.thenExecuteAfter(NOTICE, () -> assertChose(helper, donkey, "alert"))
				.thenSucceed();
	}

	private static void assertChose(GameTestHelper helper, Grazer donkey, String behaviour) {
		helper.assertTrue(donkey.behaviour().equals(behaviour),
				"chose " + donkey.behaviour() + " (" + donkey.reason() + "), not " + behaviour);
	}

	/** Neither hungry nor tired, and on stone with nowhere to wander to. */
	private static Grazer donkey(GameTestHelper helper, Vec3 at) {
		Grazer donkey = helper.spawnWithNoFreeWill(Species.DONKEY, at);
		donkey.automatic("morning");
		return donkey;
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
	}
}
