package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The calls that start by more than chance (#385): a stag's roar in its rut, a donkey's bray at an intruder and a
 * beaver's slap in the water.
 */
public final class MoreCallsGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";

	/** A stag roars at dusk in autumn; the other, behind a wall so they cannot fight, answers once and it ends there. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 40)
	public void aStagAnswersARoarOnce(GameTestHelper helper) {
		floor(helper);
		wall(helper);
		Grazer listener = stag(helper, new Vec3(2.5, 2, 6.5), "day", Season.AUTUMN);
		Grazer caller = stag(helper, new Vec3(20.5, 2, 6.5), "dusk", Season.AUTUMN);
		Starts roars = new Starts(), answers = new Starts();
		helper.onEachTick(() -> {
			roars.see(caller.behaviour().equals("roar"));
			answers.see(listener.behaviour().equals("roar"));
			helper.assertFalse(caller.reason().equals("answers a call"), "the caller answered back");
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(answers.count == 1,
						"no answer: " + listener.behaviour() + ", " + listener.reason() + "; roared " + roars.count))
				.thenIdle(300)
				.thenExecute(() -> helper.assertTrue(roars.count == 1 && answers.count == 1,
						"roared " + roars.count + ", answered " + answers.count))
				.thenSucceed();
	}

	/** Out of its rut it does not roar, whatever urge a scene gave it. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 40)
	public void noRoarInSpring(GameTestHelper helper) {
		floor(helper);
		Grazer caller = stag(helper, new Vec3(12.5, 2, 6.5), "dusk", Season.SPRING);
		helper.onEachTick(() -> helper.assertFalse(caller.behaviour().equals("roar"), "roared: " + caller.reason()));
		helper.runAfterDelay(300, helper::succeed);
	}

	/** It watches a wolf 12 blocks off, brays as its freeze ends, and only once. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aDonkeyBraysAtAWolf(GameTestHelper helper) {
		floor(helper);
		Grazer donkey = spawn(helper, Species.DONKEY, new Vec3(6.5, 2, 6.5), "day");
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(18.5, 2, 6.5));
		Starts brays = new Starts();
		helper.onEachTick(() -> brays.see(donkey.action() != null && donkey.action().name().equals("roar")));
		helper.startSequence()
				.thenIdle(100)
				.thenExecute(() -> helper.assertTrue(brays.count == 0, "brayed at once: " + donkey.reason()))
				.thenWaitUntil(() -> helper.assertTrue(brays.count == 1,
						"no bray: " + donkey.behaviour() + ", " + donkey.reason()))
				.thenIdle(500)
				.thenExecute(() -> helper.assertTrue(brays.count == 1, "brayed " + brays.count + " times"))
				.thenSucceed();
	}

	/** In the water it slaps at a wolf 15 blocks off, and does not slap again when it then flees where it is. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 40)
	public void aBeaverSlapsOnceForOneWolf(GameTestHelper helper) {
		floor(helper);
		for (int x = 2; x < 10; x++) {
			for (int z = 3; z < 11; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, 1, z, Blocks.WATER);
			}
		}
		Grazer beaver = spawn(helper, Species.EURASIAN_BEAVER, new Vec3(5.5, 1.5, 6.5), "day");
		Entity wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(20.5, 2, 6.5));
		Starts slaps = new Starts();
		helper.onEachTick(() -> slaps.see(beaver.action() != null && beaver.action().name().equals("tail_slap")));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(slaps.count == 1,
						"no slap: " + beaver.behaviour() + ", " + beaver.reason()))
				.thenExecute(() -> wolf.setPos(helper.absoluteVec(new Vec3(12.5, 2, 6.5))))
				.thenWaitUntil(() -> helper.assertTrue(beaver.behaviour().equals("flee"),
						"no flight: " + beaver.behaviour() + ", " + beaver.reason()))
				.thenIdle(200)
				.thenExecute(() -> helper.assertTrue(slaps.count == 1, "slapped " + slaps.count + " times"))
				.thenSucceed();
	}

	/** A gull gives its long call when it is due, and once at a neighbour's alarm; the gull beside it stays calm at it. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 40)
	public void aGullCallsWhenDueAndOnceAtAnAlarm(GameTestHelper helper) {
		floor(helper);
		Grazer gull = spawn(helper, Species.EUROPEAN_HERRING_GULL, new Vec3(6.5, 2, 6.5), "morning");
		Grazer other = spawn(helper, Species.EUROPEAN_HERRING_GULL, new Vec3(9.5, 2, 6.5), "morning");
		gull.drives(0, 0, true);
		Starts calls = new Starts();
		helper.onEachTick(() -> calls.see(gull.action() != null && gull.action().name().equals("call")));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(calls.count == 1 && gull.behaviour().equals("long_call"),
						"no call: " + gull.behaviour() + ", " + gull.reason()))
				.thenWaitUntil(() -> helper.assertTrue(gull.action() == null, "still calls"))
				.thenExecute(() -> {
					helper.assertFalse(other.behaviour().equals("alert"), "alarmed by it: " + other.reason());
					gull.hear("alarm", other);
				})
				.thenWaitUntil(() -> helper.assertTrue(calls.count == 2 && gull.behaviour().equals("alert"),
						"no call at the alarm: " + gull.behaviour() + ", " + gull.reason()))
				.thenIdle(100)
				.thenExecute(() -> helper.assertTrue(calls.count == 2, "called " + calls.count + " times"))
				.thenSucceed();
	}

	/** How often something began. */
	private static final class Starts {
		int count;
		private boolean on;

		void see(boolean now) {
			count += now && !on ? 1 : 0;
			on = now;
		}
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < 24; x++) {
			for (int z = 0; z < 13; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
	}

	private static void wall(GameTestHelper helper) {
		for (int z = 0; z < 13; z++) {
			for (int y = 2; y < 6; y++) {
				helper.setBlock(11, y, z, Blocks.STONE);
			}
		}
	}

	private static Grazer stag(GameTestHelper helper, Vec3 at, String setting, Season season) {
		Grazer stag = spawn(helper, Species.RED_DEER, at, setting);
		stag.season(season);
		stag.drives(0, 0, true);
		return stag;
	}

	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, Vec3 at, String setting) {
		Grazer animal = helper.spawnWithNoFreeWill(type, at);
		animal.automatic(setting);
		return animal;
	}
}
