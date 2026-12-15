package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.PlainsZebra;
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
 * Headless scenarios for the plains zebra's solitary ground routine and its lab scenes: wandering at the planned 1.2
 * blocks a second on the walk gait, grazing on grass with stepping allowed, stone alone not starting grazing, rest
 * during day or night with the standing shape after waking, and replay of its lab scene. They run with
 * {@code ./gradlew :lab:runGameTest}.
 */
public final class PlainsZebraGameTest {
	private static final Vec3 POS = new Vec3(2.5, 2.0, 2.5);
	private static final int FLOOR_Y = 1;
	private static final int FLOOR_SIZE = 8;
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final BlockPos CENTRE = new BlockPos(12, 2, 12);

	/** From a repeatable start the zebra wanders at 1.2 blocks a second and the player selects the walk. */
	@GameTest(maxTicks = 200)
	public void wandersAtWalkSpeed(GameTestHelper helper) {
		placeFloor(helper, Blocks.GRASS_BLOCK);
		PlainsZebra zebra = spawn(helper);
		zebra.automatic("morning");
		Vec3[] from = new Vec3[1];
		long[] tick = {-1};
		helper.startSequence()
				.thenWaitUntil(() -> {
					helper.assertTrue(zebra.isMoving() || zebra.position().distanceTo(POS) > 0.05,
							"not wandering: " + zebra.reason());
					helper.assertValueEqual(zebra.behaviour(), "wander", "behaviour");
					helper.assertValueEqual(zebra.gait(), "walk", "gait");
					helper.assertValueEqual(zebra.rig().gaitFor(1.2F).name(), "walk", "selected gait");
				})
				.thenExecuteAfter(5, () -> {
					from[0] = zebra.position();
					tick[0] = helper.getLevel().getGameTime();
				})
				.thenExecuteAfter(10, () -> {
					double seconds = (helper.getLevel().getGameTime() - tick[0]) / 20.0;
					double speed = horizontal(zebra.position().subtract(from[0])) / seconds;
					helper.assertTrue(Math.abs(speed - 1.2) <= 0.35, "wander speed " + speed + " blocks/s");
				})
				.thenSucceed();
	}

	/** Hungry on grass it enters graze with walking allowed, holds it and releases it on its own. */
	@GameTest(maxTicks = 900)
	public void hungryGrazesOnGrassWithWalkingAllowedAndReleases(GameTestHelper helper) {
		placeFloor(helper, Blocks.GRASS_BLOCK);
		PlainsZebra zebra = spawn(helper);
		zebra.automatic("day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(is(zebra, "graze") && zebra.phase() == Phase.HOLD,
						"no graze hold: " + zebra.reason()))
				.thenExecute(() -> {
					helper.assertValueEqual(zebra.behaviour(), "graze", "behaviour");
					helper.assertTrue(zebra.mayMoveAt(1.2F), "graze does not allow the walk");
					helper.assertValueEqual(zebra.rig().gaitFor(1.2F).name(), "walk", "selected gait");
				})
				.thenWaitUntil(() -> helper.assertTrue(zebra.action() == null && !zebra.behaviour().equals("graze"),
						"graze did not end: " + zebra.action() + ", " + zebra.behaviour()))
				.thenExecute(() -> helper.assertTrue(Math.abs(zebra.getBbHeight() - PlainsZebra.SHAPE.height()) < 0.001,
						"height " + zebra.getBbHeight() + " after grazing"))
				.thenSucceed();
	}

	/** Stone alone cannot start grazing, even with hunger high. */
	@GameTest(maxTicks = 140)
	public void stoneAloneDoesNotStartGrazing(GameTestHelper helper) {
		placeFloor(helper, Blocks.STONE);
		PlainsZebra zebra = spawn(helper);
		zebra.automatic("day");
		helper.startSequence()
				.thenExecuteAfter(100, () -> {
					helper.assertFalse(is(zebra, "graze") || zebra.behaviour().equals("graze"),
							"grazed on stone: " + zebra.reason());
					helper.assertTrue(zebra.action() == null, "action on stone: " + zebra.action());
				})
				.thenSucceed();
	}

	/** Tired it rests, and after waking its standing shape is back. */
	@GameTest(maxTicks = 600)
	public void restsAndWakesStanding(GameTestHelper helper) {
		placeFloor(helper, Blocks.GRASS_BLOCK);
		PlainsZebra zebra = spawn(helper);
		zebra.automatic("night");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(is(zebra, "sleep") && zebra.phase() == Phase.HOLD,
						"no sleep hold: " + zebra.reason()))
				.thenExecute(() -> {
					helper.assertValueEqual(zebra.behaviour(), "sleep", "behaviour");
					helper.assertTrue(Math.abs(zebra.getBbHeight() - PlainsZebra.SHAPE.height()) < 0.001,
							"height " + zebra.getBbHeight() + " while resting");
					zebra.automatic("morning");
					zebra.release();
				})
				.thenWaitUntil(() -> helper.assertTrue(zebra.action() == null && !zebra.behaviour().equals("sleep"),
						"did not wake: " + zebra.action() + ", " + zebra.behaviour()))
				.thenExecute(() -> {
					helper.assertFalse(zebra.behaviour().equals("sleep"), "still resting");
					helper.assertTrue(Math.abs(zebra.getBbHeight() - PlainsZebra.SHAPE.height()) < 0.001,
							"height " + zebra.getBbHeight() + " after waking");
				})
				.thenSucceed();
	}

	/** The lab's own zebra scene runs to its last expectation and replays with a fresh zebra. */
	@GameTest(structure = PAD, maxTicks = 2000)
	public void labSceneShowsAndReplaysTheZebra(GameTestHelper helper) {
		Path folder = folder("zebra-routine");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		for (int left = review.view().scene().count(); left > 0
				&& !review.view().scene().id().equals("zebra-routine"); left--) {
			review.previous();
		}
		helper.assertValueEqual(review.view().scene().id(), "zebra-routine", "scene");
		PlainsZebra first = only(helper);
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

	private static PlainsZebra only(GameTestHelper helper) {
		BlockPos from = helper.absolutePos(BlockPos.ZERO);
		BlockPos to = helper.absolutePos(new BlockPos(24, 12, 24));
		AABB pad = new AABB(from.getX(), from.getY(), from.getZ(), to.getX() + 1, to.getY() + 1, to.getZ() + 1);
		List<PlainsZebra> zebras = helper.getLevel().getEntitiesOfClass(PlainsZebra.class, pad,
				z -> !z.isRemoved());
		helper.assertValueEqual(zebras.size(), 1, "zebra on the pad");
		return zebras.getFirst();
	}

	private static boolean is(PlainsZebra zebra, String action) {
		Clip clip = zebra.action();
		return clip != null && clip.name().equals(action);
	}

	private static PlainsZebra spawn(GameTestHelper helper) {
		PlainsZebra zebra = helper.spawnWithNoFreeWill(LabMod.PLAINS_ZEBRA, POS);
		zebra.stopMove();
		return zebra;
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
