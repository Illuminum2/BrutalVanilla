package brutalvanilla.lab.test;

import brutalvanilla.kit.FlightDriver;
import brutalvanilla.kit.Squabble;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.GriffonVultureFlight;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Two griffon vultures at one carcass by their compiled plan (#385, {@code Squabble}): they weigh the same, so with a
 * sure chance one of them displays and the other walks off, once.
 */
public final class SquabbleGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;

	@GameTest(structure = PAD, maxTicks = 1200, padding = 16, skyAccess = true)
	public void twoVulturesSquabbleOnceAtACarcass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		Vec3 carcass = helper.absoluteVec(new Vec3(12.5, FLOOR_Y + 1.0, 12.5));
		var plan = GriffonVultureFlight.PLAN;
		var sure = new Squabble.Plan("squabble", 4, 0.4, "warn", "walk", 3, 1);
		var flight = new FlightDriver.Plan(plan.routine(), plan.times(), plan.soar(), plan.fly(), plan.walk(),
				plan.threats(), null, null, sure);
		List<Grazer> birds = new ArrayList<>();
		List<FlightDriver> drivers = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			Grazer bird = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE,
					new Vec3(11.5 + 2 * i, FLOOR_Y + 1.0, 12.5));
			bird.manual();
			var driver = new FlightDriver(flight, bird, BlockPos.containing(bird.position()).above(10),
					(level, from, within) -> from.distanceTo(carcass) <= within ? carcass : null, i);
			driver.drives(0.8, 0);
			birds.add(bird);
			drivers.add(driver);
		}
		int[] begun = {0};
		boolean[] fought = {false}, displayed = {false, false};
		Vec3[] from = {null, null};
		helper.onEachTick(() -> {
			long day = 6000;
			drivers.forEach(d -> d.tick(day));
			boolean now = drivers.stream().anyMatch(d -> d.behaviour().equals("squabble"));
			if (now && !fought[0]) {
				begun[0]++;
				from[0] = birds.get(0).position();
				from[1] = birds.get(1).position();
			}
			fought[0] = now;
			for (int i = 0; i < 2; i++) {
				displayed[i] |= birds.get(i).action() != null && birds.get(i).action().name().equals("warn");
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(begun[0] == 1 && !fought[0], "no squabble over: "
						+ drivers.get(0).reason() + " / " + drivers.get(1).reason()))
				.thenExecute(() -> {
					helper.assertTrue(displayed[0] != displayed[1], "one displays: " + displayed[0] + displayed[1]);
					int lighter = displayed[0] ? 1 : 0;
					double moved = birds.get(lighter).position().distanceTo(from[lighter]);
					helper.assertTrue(moved >= 2.5, "not driven off: " + moved);
				})
				// Past the pause after a fight: still the same encounter.
				.thenIdle(800)
				.thenExecute(() -> helper.assertTrue(begun[0] == 1, "squabbled " + begun[0] + " times"))
				.thenSucceed();
	}

	/** On the ground it looks for the carcass once a think, not every tick. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 16, skyAccess = true)
	public void aGroundedVultureLooksForItsSquabbleOnceAThink(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		var plan = GriffonVultureFlight.PLAN;
		Grazer bird = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE, new Vec3(12.5, FLOOR_Y + 1.0, 12.5));
		bird.manual();
		int[] looks = {0};
		double within = plan.squabble().within();
		var driver = new FlightDriver(plan, bird, BlockPos.containing(bird.position()).above(10),
				(level, from, reach) -> {
					looks[0] += reach == within ? 1 : 0;
					return null;
				}, 1);
		driver.drives(0, 0);
		helper.onEachTick(() -> driver.tick(6000));
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(bird.onGround(), "not on the ground: " + driver.reason());
			helper.assertTrue(looks[0] > 0 && looks[0] <= 11, "looked " + looks[0] + " times in 100 ticks");
			helper.succeed();
		});
	}
}
