package brutalvanilla.lab.test;

import brutalvanilla.kit.HerdEscape.Flight;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A group's escape from a wolf that hunts them (#385): vanilla's grey wolf with its own mind, sent after one of them.
 * The pad is fenced, as a flight goes further than it is wide.
 */
public final class HerdEscapeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	/** The plans' {@code follow_group}: a member further than this from all others goes back to them. */
	private static final double FOLLOW = 12;
	/** Provisional: how long after the first of the herd the last may set off, and how long a run is watched, in ticks. */
	private static final int TOGETHER = 100;
	private static final int RUN = 60;

	/** Each soon flees and gets further from where the wolf came from, and once it is gone each has its group near again. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 64)
	public void aHerdFleesAHuntingWolfTogether(GameTestHelper helper) {
		floor(helper);
		List<Grazer> herd = new ArrayList<>();
		for (double[] at : new double[][] {{10.5, 10.5}, {12.5, 10.5}, {10.5, 12.5}, {12.5, 12.5}, {14.5, 14.5}}) {
			herd.add(animal(helper, Species.PLAINS_ZEBRA, at[0], at[1]));
		}
		Wolf wolf = wolf(helper, 4.5, 4.5);
		wolf.setTarget(herd.getFirst());
		Vec3 came = wolf.position();
		// Per zebra: the tick its flight started, how far from the wolf's start it was then, and the furthest it got
		// while it ran. Not its heading: it picks any spot in the half away, so it may well set off sideways.
		long[] started = new long[herd.size()];
		double[] from = new double[herd.size()];
		double[] furthest = new double[herd.size()];
		helper.onEachTick(() -> {
			for (int i = 0; i < herd.size(); i++) {
				Grazer zebra = herd.get(i);
				double off = zebra.position().subtract(came).horizontalDistance();
				if (started[i] == 0 && zebra.flight() != null) {
					started[i] = helper.getTick();
					from[i] = off;
				}
				if (started[i] != 0 && helper.getTick() - started[i] <= RUN) {
					furthest[i] = Math.max(furthest[i], off);
				}
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> {
					for (int i = 0; i < started.length; i++) {
						helper.assertTrue(started[i] != 0 && helper.getTick() - started[i] > RUN,
								"zebra " + i + " has not fled: " + herd.get(i).reason());
					}
				})
				.thenExecute(() -> {
					long first = Arrays.stream(started).min().orElseThrow();
					for (int i = 0; i < started.length; i++) {
						helper.assertTrue(started[i] - first <= TOGETHER,
								"zebra " + i + " started " + (started[i] - first) + " ticks after the first");
						helper.assertTrue(furthest[i] > from[i] + 1,
								"zebra " + i + " got no further off: " + from[i] + " to " + furthest[i]);
					}
				})
				.thenExecute(() -> {
					helper.assertTrue(wolf.position().distanceTo(came) > 3, "the wolf never hunted");
					wolf.discard();
				})
				.thenWaitUntil(() -> {
					for (Grazer zebra : herd) {
						helper.assertTrue(zebra.isAlive() && !flees(zebra), "still fleeing: " + zebra.reason());
						double nearest = herd.stream().filter(other -> other != zebra)
								.mapToDouble(zebra::distanceTo).min().orElseThrow();
						helper.assertTrue(nearest <= FOLLOW, "alone, " + nearest + " off: " + zebra.reason());
					}
				})
				.thenSucceed();
	}

	/**
	 * Behind a wall it sees neither the wolf nor its flock: a neighbour's alarm alone sends it off (the sheep's own
	 * {@code reactions.alarm}).
	 */
	@GameTest(structure = PAD, maxTicks = 600, padding = 64)
	public void aSheepOutOfSightFleesOnTheAlarm(GameTestHelper helper) {
		floor(helper);
		for (int z = 0; z < PAD_SIZE; z++) {
			for (int y = FLOOR_Y + 1; y <= 6; y++) {
				helper.setBlock(14, y, z, Blocks.STONE);
			}
		}
		List<Grazer> seeing = new ArrayList<>();
		for (double[] at : new double[][] {{9.5, 10.5}, {10.5, 12.5}, {9.5, 14.5}}) {
			seeing.add(animal(helper, Species.DOMESTIC_SHEEP, at[0], at[1]));
		}
		Grazer hidden = animal(helper, Species.DOMESTIC_SHEEP, 17.5, 12.5);
		Wolf wolf = wolf(helper, 3.5, 12.5);
		wolf.setTarget(seeing.getFirst());
		double start = hidden.distanceTo(wolf);
		boolean[] heard = {false};
		helper.onEachTick(() -> {
			if (!heard[0] && flees(hidden)) {
				heard[0] = true;
				helper.assertFalse(hidden.hasLineOfSight(wolf), "it saw the wolf");
				for (Grazer other : seeing) {
					helper.assertFalse(hidden.hasLineOfSight(other), "it saw a sheep");
				}
				helper.assertTrue(hidden.flight() != null && hidden.flight().flight() == Flight.GROUP,
						"not the group's flight: " + hidden.reason());
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(heard[0], "not fleeing: " + hidden.behaviour() + ", " + hidden.reason()))
				.thenWaitUntil(() -> helper.assertTrue(hidden.getX() > helper.absoluteVec(new Vec3(19, 0, 0)).x
						|| hidden.distanceTo(wolf) > start + 1, "at " + hidden.distanceTo(wolf)))
				.thenSucceed();
	}

	private static boolean flees(Grazer animal) {
		return animal.behaviour().equals("flee");
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.STONE);
				if (x == 0 || z == 0 || x == PAD_SIZE - 1 || z == PAD_SIZE - 1) {
					for (int y = FLOOR_Y + 1; y <= 4; y++) {
						helper.setBlock(x, y, z, Blocks.STONE);
					}
				}
			}
		}
	}

	private static Grazer animal(GameTestHelper helper, EntityType<Grazer> type, double x, double z) {
		Grazer animal = helper.spawnWithNoFreeWill(type, new Vec3(x, FLOOR_Y + 1, z));
		animal.automatic("morning");
		return animal;
	}

	private static Wolf wolf(GameTestHelper helper, double x, double z) {
		return helper.spawn(EntityTypes.WOLF, new Vec3(x, FLOOR_Y + 1, z));
	}
}
