package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A call and its signal (#385) with two donkeys: one brays ({@code contact}, heard 64 blocks away), the other comes until
 * it is within its {@code keep_within} (12). A wall hides them from each other, so without the call it would count as
 * alone and stay.
 * The floor is stone, so neither has grass to feed on. Two lions show a roar answered ({@code courting}). Marmots and
 * chamois show the whistle, a gesture at a threat.
 */
public final class GroundCallsGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final Vec3 LISTENER = new Vec3(2.5, 2, 6.5);
	private static final double APART = 18;

	/** The call plays through, and the member that hears it walks up; the caller stays where it is. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 40)
	public void aMemberComesToTheCall(GameTestHelper helper) {
		floor(helper);
		Grazer listener = spawn(helper, Species.DONKEY, LISTENER, "morning");
		Grazer caller = spawn(helper, Species.DONKEY, LISTENER.add(APART, 0, 0), "idle");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(caller.behaviour().equals("bray"),
						"no call: " + caller.behaviour() + ", " + caller.reason()))
				.thenExecute(() -> helper.assertTrue(caller.action().name().equals("roar"), "plays " + caller.action()))
				.thenWaitUntil(() -> helper.assertTrue(listener.reason().startsWith("called by its group"),
						"does not come: " + listener.behaviour() + ", " + listener.reason()))
				.thenWaitUntil(() -> helper.assertTrue(listener.distanceTo(caller) <= 12.5,
						"still " + listener.distanceTo(caller) + " away"))
				.thenWaitUntil(() -> helper.assertFalse(caller.behaviour().equals("bray"), "it brays on"))
				.thenSucceed();
	}

	/** Without a call it does not go: it cannot see the other. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 40)
	public void withoutACallItStays(GameTestHelper helper) {
		floor(helper);
		Grazer listener = spawn(helper, Species.DONKEY, LISTENER, "morning");
		spawn(helper, Species.DONKEY, LISTENER.add(APART, 0, 0), "morning");
		helper.onEachTick(() -> helper.assertFalse(listener.behaviour().equals("follow_herd"),
				"it went: " + listener.reason()));
		helper.runAfterDelay(250, helper::succeed);
	}

	/** Cattle are no members of a donkey's group: they hear the bray and stay. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 40)
	public void anotherSpeciesIgnoresIt(GameTestHelper helper) {
		floor(helper);
		Grazer cow = spawn(helper, Species.CATTLE, LISTENER, "morning");
		Grazer caller = spawn(helper, Species.DONKEY, LISTENER.add(APART, 0, 0), "idle");
		boolean[] called = {false};
		helper.onEachTick(() -> {
			called[0] |= caller.behaviour().equals("bray");
			helper.assertFalse(cow.reason().startsWith("called"), "it came: " + cow.reason());
		});
		helper.runAfterDelay(300, () -> {
			helper.assertTrue(called[0], "no call: " + caller.reason());
			helper.succeed();
		});
	}

	/**
	 * A lion roars at dusk ({@code courting}, whose reaction is {@code answer}); the other answers with its own roar once,
	 * and the first does not answer that back, so it ends there.
	 */
	@GameTest(structure = PAD, maxTicks = 900, padding = 40)
	public void aLionAnswersARoarOnce(GameTestHelper helper) {
		floor(helper);
		Grazer listener = spawn(helper, Species.LION, LISTENER, "morning");
		Grazer caller = spawn(helper, Species.LION, LISTENER.add(APART, 0, 0), "dusk");
		int[] roars = {0, 0};
		String[] was = {"", ""};
		helper.onEachTick(() -> {
			Grazer[] lions = {caller, listener};
			for (int i = 0; i < 2; i++) {
				String now = lions[i].behaviour();
				if (now.equals("roar") && !was[i].equals("roar")) {
					roars[i]++;
					helper.assertTrue(i == 0 || lions[i].reason().equals("answers a call"),
							"roared for itself: " + lions[i].reason());
				}
				was[i] = now;
			}
			helper.assertFalse(caller.reason().equals("answers a call"), "the caller answered back");
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(roars[1] == 1 && !listener.behaviour().equals("roar"),
						"no answer: " + listener.behaviour() + ", " + listener.reason() + "; the caller roared " + roars[0]))
				.thenIdle(200)
				.thenExecute(() -> helper.assertTrue(roars[1] == 1, "answered " + roars[1] + " times"))
				.thenSucceed();
	}

	/**
	 * A wolf 20 blocks off is within the marmot's 32 but beyond its flight's 12, so only its whistle can reach the one
	 * behind the wall, which runs at the alarm.
	 */
	@GameTest(structure = PAD, maxTicks = 500, padding = 64)
	public void aMarmotsWhistleWarnsItsColony(GameTestHelper helper) {
		ground(helper);
		Grazer caller = spawn(helper, Species.ALPINE_MARMOT, new Vec3(21.5, 2, 2.5), "morning");
		Grazer hidden = spawn(helper, Species.ALPINE_MARMOT, new Vec3(21.5, 2, 18.5), "morning");
		for (int x = 0; x < 25; x++) {
			for (int y = 2; y < 6; y++) {
				helper.setBlock(x, y, 10, Blocks.STONE);
			}
		}
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(1.5, 2, 2.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(whistles(caller), "no whistle: " + caller.reason()))
				.thenWaitUntil(() -> helper.assertTrue(hidden.behaviour().equals("flee"),
						"not warned: " + hidden.behaviour() + ", " + hidden.reason()))
				.thenSucceed();
	}

	/** Each of a colony whistles once, although each whistle is an alarm that the others answer, past a call's pause. */
	@GameTest(structure = PAD, maxTicks = 1700, padding = 64)
	public void aColonyWhistlesOnceForADanger(GameTestHelper helper) {
		ground(helper);
		Grazer[] colony = new Grazer[4];
		for (int i = 0; i < colony.length; i++) {
			colony[i] = spawn(helper, Species.ALPINE_MARMOT, new Vec3(16.5, 2, 3.5 + 4 * i), "morning");
		}
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(1.5, 2, 9.5));
		long[] started = new long[colony.length];
		int[] whistles = new int[colony.length];
		helper.onEachTick(() -> {
			for (int i = 0; i < colony.length; i++) {
				if (whistles(colony[i]) && colony[i].gestureStarted() != started[i]) {
					started[i] = colony[i].gestureStarted();
					whistles[i]++;
				}
			}
		});
		helper.runAfterDelay(1600, () -> {
			for (int i = 0; i < colony.length; i++) {
				helper.assertTrue(whistles[i] == 1, "marmot " + i + " whistled " + whistles[i] + " times");
			}
			helper.succeed();
		});
	}

	/** The far chamois is beyond the 24 it senses a wolf in: it whistles as it joins its group's flight. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 64)
	public void aChamoisWhistlesWhenItsGroupFlees(GameTestHelper helper) {
		ground(helper);
		spawn(helper, Species.ALPINE_CHAMOIS, new Vec3(7.5, 2, 7.5), "morning");
		Grazer far = spawn(helper, Species.ALPINE_CHAMOIS, new Vec3(18.5, 2, 19.5), "morning");
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(1.5, 2, 1.5));
		helper.succeedWhen(() -> helper.assertTrue(whistles(far), far.behaviour() + ", " + far.reason()));
	}

	private static boolean whistles(Grazer animal) {
		return animal.lastGesture() != null && animal.lastGesture().name().equals("whistle");
	}

	private static void ground(GameTestHelper helper) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < 24; x++) {
			for (int z = 0; z < 13; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		for (int z = 2; z < 13; z++) {
			for (int y = 2; y < 6; y++) {
				helper.setBlock(11, y, z, Blocks.STONE);
			}
		}
	}

	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, Vec3 at, String setting) {
		Grazer animal = helper.spawnWithNoFreeWill(type, at);
		animal.automatic(setting);
		return animal;
	}
}
