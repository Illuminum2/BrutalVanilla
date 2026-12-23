package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Herd regrouping (#327) with two cattle: the follower runs its routine, rested and fed, and the herdmate stands
 * still under manual control. The floor is stone, so the follower has no grass to wander to and only regrouping
 * moves it. The cattle plan: {@code follow_herd} starts beyond 12 blocks ({@code group_beyond}), stops within 12
 * ({@code keep_within}) and sees 24 ({@code senses.sight = "fair"}). They run with
 * {@code ./gradlew :lab:runGameTest}.
 */
public final class CattleHerdGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int FLOOR = 34;
	private static final int FLOOR_Y = 1;
	private static final double Y = 2.0;
	private static final double Z = 12.5;
	private static final double FOLLOWER_X = 2.5;
	private static final String FOLLOW = "follow_herd";
	private static final double KEEP_WITHIN = 12;
	/** Blocks, more than a cow drops down or climbs. */
	private static final int ROCK = 6;

	/** 18 blocks apart, beyond 12 and not so far that it hurries: it walks to the herdmate, then goes back to its routine. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void regroupsWhenLeftBehind(GameTestHelper helper) {
		Grazer follower = follower(helper);
		Grazer mate = mate(helper, 18);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(follower.behaviour().equals(FOLLOW),
						"not following: " + follower.behaviour() + ", " + follower.reason()))
				.thenExecuteAfter(20, () -> helper.assertTrue(follower.gait().equals("walk"),
						"follows in " + follower.gait()))
				.thenWaitUntil(() -> helper.assertFalse(follower.behaviour().equals(FOLLOW),
						"still following at " + follower.distanceTo(mate)))
				.thenExecute(() -> helper.assertTrue(follower.distanceTo(mate) <= KEEP_WITHIN + 0.5,
						"stopped at " + follower.distanceTo(mate)))
				.thenSucceed();
	}

	/**
	 * Each on a rock of its own, 20 blocks apart and in sight: it walks to the edge, gives up for a while and gets to
	 * the grass on the other side of its rock, and later tries again.
	 */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void givesUpAGroupItCannotReach(GameTestHelper helper) {
		Grazer follower = follower(helper);
		Grazer mate = mate(helper, 20);
		for (Grazer cow : List.of(follower, mate)) {
			rock(helper, (int) helper.relativeVec(cow.position()).x);
			cow.snapTo(cow.getX(), cow.getY() + ROCK, cow.getZ());
		}
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = follower.behaviour() + ": " + follower.reason();
			if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
				trace.add(follower.tickCount + " " + now);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(follower.behaviour().equals(FOLLOW), "not following: " + trace))
				.thenExecute(() -> {
					for (int z = (int) Z - 2; z <= (int) Z + 2; z++) {
						helper.setBlock((int) FOLLOWER_X - 2, FLOOR_Y + ROCK, z, Blocks.GRASS_BLOCK);
					}
					follower.drives(1, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(follower.needs().hunger() < 0.5, "not fed: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(follower.behaviour().equals(FOLLOW), "does not try again: " + trace))
				.thenSucceed();
	}

	/** 10 blocks apart, within 12 already: it never starts to follow. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 40)
	public void staysPutWithinTheBoundary(GameTestHelper helper) {
		Grazer follower = follower(helper);
		mate(helper, 10);
		neverFollows(helper, follower);
	}

	/** 30 blocks apart, beyond its sight of 24: alone as far as it knows, it does not go looking. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 40)
	public void aloneBeyondSightDoesNotFollow(GameTestHelper helper) {
		Grazer follower = follower(helper);
		mate(helper, 30);
		neverFollows(helper, follower);
	}

	/** A sheep 20 blocks away is no herdmate: a lone cow does not follow an unrelated neighbour. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 40)
	public void doesNotFollowAnotherSpecies(GameTestHelper helper) {
		Grazer follower = follower(helper);
		Mob sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, new Vec3(FOLLOWER_X + 20, Y, Z));
		helper.assertTrue(sheep.isAlive(), "no sheep");
		neverFollows(helper, follower);
	}

	private static void neverFollows(GameTestHelper helper, Grazer follower) {
		helper.onEachTick(() -> helper.assertFalse(follower.behaviour().equals(FOLLOW),
				"followed: " + follower.reason()));
		helper.runAfterDelay(200, helper::succeed);
	}

	private static Grazer follower(GameTestHelper helper) {
		for (int x = 0; x < FLOOR; x++) {
			for (int z = 0; z < 25; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.STONE);
			}
		}
		Grazer cow = helper.spawnWithNoFreeWill(Species.CATTLE, new Vec3(FOLLOWER_X, Y, Z));
		cow.automatic("morning");
		return cow;
	}

	/** A rock 5 by 5 round this x, {@link #ROCK} high. */
	private static void rock(GameTestHelper helper, int x) {
		for (BlockPos pos : BlockPos.betweenClosed(x - 2, FLOOR_Y + 1, (int) Z - 2, x + 2, FLOOR_Y + ROCK, (int) Z + 2)) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	private static Grazer mate(GameTestHelper helper, double blocks) {
		Grazer mate = helper.spawnWithNoFreeWill(Species.CATTLE, new Vec3(FOLLOWER_X + blocks, Y, Z));
		mate.manual();
		return mate;
	}
}
