package brutalvanilla.lab.test;

import brutalvanilla.kit.ChangeMode;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The ground's {@code change_mode} (#385), driven without the routine: the test leads the animal along a path and ticks
 * the component, as the routine does. The last test runs it in the routine itself.
 */
public final class ChangeModeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final ChangeMode.Plan LEDGE_HOP =
			new ChangeMode.Plan(new ChangeMode.Hop("ledge_hop", "leap", "cliff"), null);
	private static final ChangeMode.Plan SHAKE_OFF =
			new ChangeMode.Plan(null, new ChangeMode.Shake("shake_off", "shake"));
	private static final Vec3 START = new Vec3(2.5, 2, 6.5);
	/** The first and last block of the ledge along x, and where the walk goes. */
	private static final int LEDGE = 7, END = 11;

	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void anIbexLeapsOntoALedgeOnceAndWalksOn(GameTestHelper helper) {
		leapsOntoTheLedge(helper, Species.ALPINE_IBEX, 2);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aChamoisLeapsUpOntoAHigherLedge(GameTestHelper helper) {
		leapsOntoTheLedge(helper, Species.ALPINE_CHAMOIS, 3);
	}

	/** A dry bear walking the same way never shakes. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 40)
	public void aDryBearDoesNotShake(GameTestHelper helper) {
		floor(helper);
		Walker bear = new Walker(helper, Species.POLAR_BEAR, SHAKE_OFF, START, new Vec3(END + 0.5, 2, 6.5));
		helper.onEachTick(() -> helper.assertTrue(bear.animal.action() == null, "plays " + bear.animal.action()));
		helper.succeedWhen(bear::assertArrived);
	}

	/** Out of the pool it shakes once, standing on dry ground, and then walks on. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 40)
	public void aBearShakesOnceItIsOutOfTheWater(GameTestHelper helper) {
		floor(helper);
		for (int x = 1; x <= 4; x++) {
			for (int z = 4; z <= 8; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, 1, z, Blocks.WATER);
			}
		}
		Walker bear = new Walker(helper, Species.POLAR_BEAR, SHAKE_OFF, new Vec3(2.5, 1, 6.5),
				new Vec3(END + 0.5, 2, 6.5));
		helper.onEachTick(() -> helper.assertFalse(bear.playing && bear.animal.isInWater(), "shakes in the water"));
		helper.succeedWhen(() -> {
			bear.assertArrived();
			helper.assertTrue(bear.clips == 1, "shook " + bear.clips + " times");
		});
	}

	/** In its own routine the polar bear swims out of a pool by its cross_water, then shakes once on dry ground. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 40)
	public void theRoutineShakesTheBearOutOfThePool(GameTestHelper helper) {
		for (int x = 0; x < 14; x++) {
			for (int z = 0; z < 13; z++) {
				boolean pool = x >= 4 && x <= 9 && z >= 4 && z <= 8;
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, 1, z, pool ? Blocks.WATER : Blocks.STONE);
				helper.setBlock(x, 2, z, pool ? Blocks.WATER : Blocks.AIR);
			}
		}
		Grazer bear = helper.spawnWithNoFreeWill(Species.POLAR_BEAR, new Vec3(6.5, 2, 6.5));
		bear.automatic("day");
		boolean[] wet = {false};
		int[] shakes = {0};
		String[] last = {""};
		helper.onEachTick(() -> {
			wet[0] |= bear.isInWater();
			String now = bear.behaviour();
			if (now.equals("shake_off") && !last[0].equals(now)) {
				shakes[0]++;
				helper.assertFalse(bear.isInWater(), "shakes in the water");
			}
			last[0] = now;
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(shakes[0] == 1 && !bear.behaviour().equals("shake_off"),
						"no shake after " + bear.tickCount + ": " + bear.behaviour() + ", " + bear.reason() + " at "
								+ helper.relativeVec(bear.position())))
				.thenExecute(() -> helper.assertTrue(wet[0], "never in the water"))
				.thenIdle(100)
				.thenExecute(() -> helper.assertTrue(shakes[0] == 1, "shook " + shakes[0] + " times"))
				.thenSucceed();
	}

	/** {@code ledgeY}: the height of the feet on the ledge, 2 level with the floor. */
	private static void leapsOntoTheLedge(GameTestHelper helper, EntityType<Grazer> type, int ledgeY) {
		floor(helper);
		for (int x = LEDGE; x <= END; x++) {
			for (int z = 5; z <= 7; z++) {
				if (ledgeY == 3) {
					helper.setBlock(x, 2, z, Blocks.STONE);
				}
				helper.setBlock(x, ledgeY, z, Blocks.CARPET.gray());
			}
		}
		Walker animal = new Walker(helper, type, LEDGE_HOP, START, new Vec3(END + 0.5, ledgeY, 6.5));
		Vec3[] last = {animal.animal.position()};
		double takeOff = helper.absoluteVec(new Vec3(LEDGE, 0, 0)).x;
		Vec3 onto = helper.absoluteVec(new Vec3(LEDGE + 0.5, ledgeY, 6.5));
		boolean[] leaping = {false};
		helper.onEachTick(() -> {
			if (leaping[0] && !animal.playing) {
				helper.assertTrue(animal.animal.position().distanceTo(onto) < 0.4,
						"came down at " + animal.animal.position() + ", not " + onto);
			}
			leaping[0] = animal.playing;
			Vec3 now = animal.animal.position();
			helper.assertTrue(now.distanceTo(last[0]) < 0.6, "jumped " + now.distanceTo(last[0]) + " in one tick");
			last[0] = now;
			if (animal.playing && animal.started == animal.animal.tickCount) {
				helper.assertTrue(now.x < takeOff, "takes off on the ledge");
			}
		});
		helper.succeedWhen(() -> {
			animal.assertArrived();
			helper.assertTrue(animal.clips == 1, "leapt " + animal.clips + " times");
		});
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < 14; x++) {
			for (int z = 0; z < 13; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
	}

	/** An animal on a path to {@code to}, with the component ticked. */
	private static final class Walker {
		private final GameTestHelper helper;
		private final Grazer animal;
		private final Vec3 to;
		private boolean led, playing;
		private int clips, started;

		private Walker(GameTestHelper helper, EntityType<Grazer> type, ChangeMode.Plan plan, Vec3 at, Vec3 to) {
			this.helper = helper;
			this.to = helper.absoluteVec(to);
			animal = helper.spawnWithNoFreeWill(type, at);
			// Without this its lab routine runs beside the test.
			animal.manual();
			ChangeMode modes = new ChangeMode(animal, plan, Marks.SITE);
			helper.onEachTick(() -> {
				if (!led && animal.onGround() | animal.isInWater()) {
					led = animal.getNavigation().moveTo(this.to.x, this.to.y, this.to.z, animal.speedModifier(1));
				}
				boolean busy = modes.tick();
				if (busy && !playing) {
					clips++;
					started = animal.tickCount;
				}
				playing = busy;
			});
		}

		private void assertArrived() {
			helper.assertTrue(led && !playing && animal.position().distanceTo(to) < 1.6,
					"at " + animal.position() + " of " + to + ", " + clips + " clips");
		}
	}
}
