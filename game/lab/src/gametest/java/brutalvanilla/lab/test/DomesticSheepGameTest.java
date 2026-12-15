package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.DomesticSheep;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Review;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Headless scenarios for the domestic sheep's solitary ground routine and its lab scenes: wandering at the planned
 * 0.7 blocks a second on the walk gait, grazing on grass with walking allowed, stone alone not starting grazing,
 * night rest with a standing shape after waking, and replay of its lab scene. They run with
 * {@code ./gradlew :lab:runGameTest}.
 */
public final class DomesticSheepGameTest {
	private static final Vec3 POS = new Vec3(2.5, 2.0, 2.5);
	private static final int FLOOR_Y = 1;
	private static final int FLOOR_SIZE = 8;
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final BlockPos CENTRE = new BlockPos(12, 2, 12);

	/** From a repeatable start the sheep wanders at 0.7 blocks a second and the player selects the walk. */
	@GameTest(maxTicks = 200)
	public void wandersAtWalkSpeed(GameTestHelper helper) {
		placeFloor(helper, Blocks.GRASS_BLOCK);
		DomesticSheep sheep = spawn(helper);
		sheep.automatic("morning");
		Vec3[] from = new Vec3[1];
		long[] tick = {-1};
		helper.startSequence()
				.thenWaitUntil(() -> {
					helper.assertTrue(sheep.isMoving() || sheep.position().distanceTo(POS) > 0.05,
							"not wandering: " + sheep.reason());
					helper.assertValueEqual(sheep.behaviour(), "wander", "behaviour");
					helper.assertValueEqual(sheep.gait(), "walk", "gait");
					helper.assertValueEqual(sheep.rig().gaitFor(0.7F).name(), "walk", "selected gait");
				})
				.thenExecuteAfter(5, () -> {
					from[0] = sheep.position();
					tick[0] = helper.getLevel().getGameTime();
				})
				.thenExecuteAfter(10, () -> {
					double seconds = (helper.getLevel().getGameTime() - tick[0]) / 20.0;
					double speed = horizontal(sheep.position().subtract(from[0])) / seconds;
					helper.assertTrue(Math.abs(speed - 0.7) <= 0.25, "wander speed " + speed + " blocks/s");
				})
				.thenSucceed();
	}

	/** Hungry on grass it enters graze with walking allowed, holds it and releases it on its own. */
	@GameTest(maxTicks = 600)
	public void hungryGrazesOnGrassWithWalkingAllowedAndReleases(GameTestHelper helper) {
		placeFloor(helper, Blocks.GRASS_BLOCK);
		DomesticSheep sheep = spawn(helper);
		sheep.automatic("day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(is(sheep, "graze") && sheep.phase() == Phase.HOLD,
						"no graze hold: " + sheep.reason()))
				.thenExecute(() -> {
					helper.assertValueEqual(sheep.behaviour(), "graze", "behaviour");
					helper.assertTrue(sheep.mayMoveAt(0.7F), "graze does not allow the walk");
					helper.assertValueEqual(sheep.rig().gaitFor(0.7F).name(), "walk", "selected gait");
				})
				.thenWaitUntil(() -> helper.assertTrue(sheep.action() == null && !sheep.behaviour().equals("graze"),
						"graze did not end: " + sheep.action() + ", " + sheep.behaviour()))
				.thenExecute(() -> helper.assertTrue(Math.abs(sheep.getBbHeight() - DomesticSheep.SHAPE.height()) < 0.001,
						"height " + sheep.getBbHeight() + " after grazing"))
				.thenSucceed();
	}

	/** Stone alone cannot start grazing, even with hunger high. */
	@GameTest(maxTicks = 140)
	public void stoneAloneDoesNotStartGrazing(GameTestHelper helper) {
		placeFloor(helper, Blocks.STONE);
		DomesticSheep sheep = spawn(helper);
		sheep.automatic("day");
		helper.startSequence()
				.thenExecuteAfter(100, () -> {
					helper.assertFalse(is(sheep, "graze") || sheep.behaviour().equals("graze"),
							"grazed on stone: " + sheep.reason());
					helper.assertTrue(sheep.action() == null, "action on stone: " + sheep.action());
				})
				.thenSucceed();
	}

	/** Tired at night it sleeps; woken in the morning its standing shape returns. */
	@GameTest(maxTicks = 600)
	public void sleepsAtNightAndWakesStanding(GameTestHelper helper) {
		placeFloor(helper, Blocks.GRASS_BLOCK);
		DomesticSheep sheep = spawn(helper);
		sheep.automatic("night");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(is(sheep, "sleep") && sheep.phase() == Phase.HOLD,
						"no sleep hold: " + sheep.reason()))
				.thenExecute(() -> {
					helper.assertValueEqual(sheep.behaviour(), "sleep", "behaviour");
					helper.assertTrue(Math.abs(sheep.getBbHeight() - DomesticSheep.SHAPE.height()) < 0.001,
							"height " + sheep.getBbHeight() + " while sleeping");
					sheep.automatic("morning");
				})
				.thenWaitUntil(() -> helper.assertTrue(sheep.action() == null && !sheep.behaviour().equals("sleep"),
						"did not wake: " + sheep.action() + ", " + sheep.behaviour()))
				.thenExecute(() -> {
					helper.assertFalse(sheep.behaviour().equals("sleep"), "still asleep");
					helper.assertTrue(Math.abs(sheep.getBbHeight() - DomesticSheep.SHAPE.height()) < 0.001,
							"height " + sheep.getBbHeight() + " after waking");
				})
				.thenSucceed();
	}

	/** The lab's own sheep scene runs to its last expectation and replays with a fresh sheep. */
	@GameTest(structure = PAD, maxTicks = 2000)
	public void labSceneShowsAndReplaysTheSheep(GameTestHelper helper) {
		Path folder = folder("sheep-routine");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		for (int left = review.view().scene().count(); left > 0
				&& !review.view().scene().id().equals("sheep-routine"); left--) {
			review.previous();
		}
		helper.assertValueEqual(review.view().scene().id(), "sheep-routine", "scene");
		DomesticSheep first = only(helper);
		helper.startSequence()
				.thenWaitUntil(() -> awaitRoutine(helper, review))
				.thenExecute(() -> {
					review.replay();
					helper.assertTrue(first.isRemoved() && !review.view().setUp(), "replay kept the old scene");
				})
				.thenWaitUntil(() -> awaitRoutine(helper, review))
				.thenExecute(review::close)
				.thenSucceed();
	}

	private static void awaitRoutine(GameTestHelper helper, Review review) {
		review.tick();
		Review.View view = review.view();
		helper.assertTrue(view.setUp(), view.notice() == null ? view.mob().line() : view.notice());
	}

	private static DomesticSheep only(GameTestHelper helper) {
		BlockPos from = helper.absolutePos(BlockPos.ZERO);
		BlockPos to = helper.absolutePos(new BlockPos(24, 12, 24));
		AABB pad = new AABB(from.getX(), from.getY(), from.getZ(), to.getX() + 1, to.getY() + 1, to.getZ() + 1);
		List<DomesticSheep> sheep = helper.getLevel().getEntitiesOfClass(DomesticSheep.class, pad,
				s -> !s.isRemoved());
		helper.assertValueEqual(sheep.size(), 1, "sheep on the pad");
		return sheep.getFirst();
	}

	private static boolean is(DomesticSheep sheep, String action) {
		Clip clip = sheep.action();
		return clip != null && clip.name().equals(action);
	}

	private static DomesticSheep spawn(GameTestHelper helper) {
		DomesticSheep sheep = helper.spawnWithNoFreeWill(LabMod.DOMESTIC_SHEEP, POS);
		sheep.stopMove();
		return sheep;
	}

	private static double horizontal(Vec3 v) {
		return Math.hypot(v.x, v.z);
	}

	/** A floor of {@code block} at {@link #FLOOR_Y}, so the test does not depend on what lies below. */
	private static void placeFloor(GameTestHelper helper, Block block) {
		for (int x = 0; x < FLOOR_SIZE; x++) {
			for (int z = 0; z < FLOOR_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, block);
			}
		}
	}

	/** An empty folder for one test. */
	private static Path folder(String test) {
		Path folder = FabricLoader.getInstance().getGameDir().resolve("lab-review-test").resolve(test);
		try {
			if (Files.exists(folder)) {
				try (Stream<Path> files = Files.walk(folder)) {
					for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
						Files.delete(file);
					}
				}
			}
			Files.createDirectories(folder);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return folder;
	}
}
