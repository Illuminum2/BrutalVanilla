package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A soaring bird's watch ({@code PerchWatch}): on open land with a crag it sits on the crag, looks round, hunts from
 * there, and hungry it takes turns at it with soaring.
 */
public final class WatchGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	/** An environment of its own: a hungry vulture is drawn to the carcass of any test within 96 blocks. */
	private static final String APART = "brutalvanilla-lab-test:apart_watch";
	private static final int SECOND = 20;
	private static final int AROUND = 64;
	/** Ticks the land round it has to load. */
	private static final int LOADS = 40;
	private static final int FLOOR_Y = 1;
	private static final BlockPos CRAG = new BlockPos(12, FLOOR_Y, 12);
	private static final int HIGH = 16;

	/** Fed it flies to the crag and stays; hungry it sees the marmot from there and stoops at it. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 64, skyAccess = true)
	public void anEagleStoopsFromItsPerch(GameTestHelper helper) {
		Sitting sitting = new Sitting(helper, Species.GOLDEN_EAGLE, 0.1);
		Grazer[] marmot = {null};
		int[] took = {0};
		helper.startSequence().thenIdle(LOADS).thenExecute(sitting::comes)
				.thenWaitUntil(() -> helper.assertTrue(sitting.onCrag(), "not on the crag: " + sitting))
				.thenExecuteFor(20 * SECOND, () -> helper.assertTrue(sitting.onCrag(), "leaves it: " + sitting))
				.thenExecute(() -> {
					helper.assertTrue(sitting.heads.size() > 3, "looks one way: " + sitting.heads);
					marmot[0] = helper.spawnWithNoFreeWill(Species.ALPINE_MARMOT, new Vec3(32.5, FLOOR_Y + 1.0, 26.5));
					marmot[0].manual();
					marmot[0].setHealth(4);
					sitting.bird.drives(0.8, 0, false);
					took[0] = sitting.bird.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(!marmot[0].isAlive(), "not killed: " + sitting))
				.thenExecute(() -> System.out.println("PERCH stooped and killed after "
						+ (sitting.bird.tickCount - took[0]) + " ticks: " + sitting))
				.thenSucceed();
	}

	/** Ten minutes hungry with nothing to eat: it soars, and it sits for a good part of the time. */
	@GameTest(structure = PAD, maxTicks = 13000, padding = 64, skyAccess = true)
	public void aHungryEagleTakesTurnsAtItsPerch(GameTestHelper helper) {
		takesTurns(helper, Species.GOLDEN_EAGLE, 300);
	}

	@GameTest(structure = PAD, environment = APART, maxTicks = 13000, padding = 64, skyAccess = true)
	public void aHungryVultureTakesTurnsAtItsPerch(GameTestHelper helper) {
		takesTurns(helper, Species.GRIFFON_VULTURE, 200);
	}

	private static void takesTurns(GameTestHelper helper, EntityType<Grazer> species, int sits) {
		Sitting sitting = new Sitting(helper, species, 0.4);
		helper.startSequence().thenIdle(LOADS).thenExecute(sitting::comes)
				.thenExecuteFor(600 * SECOND, () -> {
					// Each time it chooses anew, so not on every tick.
					if (sitting.bird.tickCount % (10 * SECOND) == 0) {
						sitting.bird.drives(0.4, 0, false);
					}
				})
				.thenExecute(() -> {
					helper.assertTrue(sitting.sat > sits * SECOND, "hardly sits: " + sitting);
					helper.assertTrue(sitting.trace.stream().anyMatch(s -> s.contains("landed")), "never lands: " + sitting);
					helper.assertTrue(sitting.flown > 60 * SECOND, "hardly soars: " + sitting);
				})
				.thenSucceed();
	}

	/** A bird on its routine by day at the foot of a crag, alone. */
	private static final class Sitting {
		private final GameTestHelper helper;
		private final EntityType<Grazer> species;
		private final double hunger;
		Grazer bird;
		final List<Integer> heads = new ArrayList<>();
		final List<String> trace = new ArrayList<>();
		private final Vec3 crag;
		int sat;
		int flown;

		Sitting(GameTestHelper helper, EntityType<Grazer> species, double hunger) {
			this.helper = helper;
			this.species = species;
			this.hunger = hunger;
			Walls.open(helper);
			BlockPos low = helper.absolutePos(new BlockPos(-AROUND, 0, -AROUND));
			BlockPos high = helper.absolutePos(new BlockPos(AROUND + 25, 0, AROUND + 25));
			for (int x = Math.min(low.getX(), high.getX()) >> 4; x <= Math.max(low.getX(), high.getX()) >> 4; x++) {
				for (int z = Math.min(low.getZ(), high.getZ()) >> 4; z <= Math.max(low.getZ(), high.getZ()) >> 4; z++) {
					helper.getLevel().setChunkForced(x, z, true);
				}
			}
			// Wide, as the edge of a small floor is a cliff.
			int floor = helper.absolutePos(CRAG).getY();
			for (BlockPos pos : BlockPos.betweenClosed(low.atY(floor), high.atY(floor))) {
				helper.getLevel().setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
			for (int up = 1; up <= HIGH; up++) {
				int wide = (HIGH - up) / 4;
				for (int x = -wide; x <= wide; x++) {
					for (int z = -wide; z <= wide; z++) {
						helper.setBlock(CRAG.offset(x, up, z), Blocks.STONE);
					}
				}
			}
			crag = helper.absoluteVec(Vec3.atBottomCenterOf(CRAG.above(HIGH + 1)));
		}

		/** Once the land round it is loaded. */
		void comes() {
			bird = helper.spawnWithNoFreeWill(species, new Vec3(2.5, FLOOR_Y + 1.0, 2.5));
			bird.automatic("day");
			bird.drives(hunger, 0, false);
			helper.onEachTick(() -> {
				if (bird.isNoGravity()) {
					flown++;
				} else if (bird.tickCount > LOADS) {
					// On a perch or on its ledge, which is where it began.
					sat++;
					int head = Math.round((bird.getYHeadRot() - bird.yBodyRot) / 10);
					if (!heads.contains(head)) {
						heads.add(head);
					}
				}
				String now = bird.behaviour() + ": " + bird.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(bird.tickCount + " " + now);
				}
			});
		}

		boolean onCrag() {
			return !bird.isNoGravity() && bird.position().distanceTo(crag) < 3;
		}

		@Override
		public String toString() {
			return bird.position().subtract(crag) + " off the crag, sat " + sat / SECOND + " s, flew " + flown / SECOND + " s: "
					+ trace;
		}
	}
}
