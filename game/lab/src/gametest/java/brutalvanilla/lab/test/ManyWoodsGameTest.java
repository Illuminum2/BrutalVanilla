package brutalvanilla.lab.test;

import brutalvanilla.kit.Wings;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Three birds, from a parrot to an eagle, each fly from place to place in one wood, another in each run of a test: with
 * {@code REPEAT=48} this is the study of many woods, and each bird prints a line that starts with {@code WOODS}.
 */
public final class ManyWoodsGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20, FLOOR_Y = 1;
	/** The wood's square, and the blocks of its rim that hold no goal. */
	private static final int FROM = -18, TO = 42, RIM = 4;
	private static final int FLIES = 90 * SECOND;
	/** Blocks from goal to goal at least, those within which it is there, and the ticks after which it gives one up. */
	private static final double FAR = 25, THERE = 2.5;
	private static final int GIVES_UP = 30 * SECOND;
	/** Blocks per second below which it halts. */
	private static final double HALTS = 1.5;
	/** Ticks for which nothing may hold it. */
	private static final int HELD = 2 * SECOND;
	private static final AtomicInteger THIN = new AtomicInteger(), DENSE = new AtomicInteger();

	@GameTest(structure = PAD, maxTicks = FLIES + 100, padding = 56, skyAccess = true)
	public void birdsFlyThroughAThinWood(GameTestHelper helper) {
		fly(helper, 5, THIN.getAndIncrement());
	}

	@GameTest(structure = PAD, maxTicks = FLIES + 100, padding = 56, skyAccess = true)
	public void birdsFlyThroughADenseWood(GameTestHelper helper) {
		fly(helper, 10, DENSE.getAndIncrement());
	}

	private static void fly(GameTestHelper helper, int trees, int seed) {
		RandomSource random = RandomSource.create(seed * 31L + trees);
		wood(helper, trees, random);
		List<BlockPos> places = under(helper);
		List<Trip> trips = new ArrayList<>();
		for (EntityType<? extends LabAnimal> species : List.of(Species.PARROT, Species.EUROPEAN_HERRING_GULL,
				Species.GOLDEN_EAGLE)) {
			trips.add(new Trip(helper, species, places, random));
		}
		helper.onEachTick(() -> trips.forEach(Trip::tick));
		helper.runAfterDelay(FLIES, () -> {
			trips.forEach(trip -> System.out.println("WOODS " + trees + " " + seed + " " + trip));
			trips.forEach(Trip::check);
			helper.succeed();
		});
	}

	/** Oaks, birches and spruces anywhere, so many to a chunk's square: the game's forests have about 10. */
	private static void wood(GameTestHelper helper, int trees, RandomSource random) {
		Walls.open(helper);
		ServerLevel level = helper.getLevel();
		BlockPos one = helper.absolutePos(new BlockPos(FROM, 0, FROM)), other = helper.absolutePos(new BlockPos(TO, 0, TO));
		for (int x = Math.min(one.getX(), other.getX()) - 16 >> 4; x <= Math.max(one.getX(), other.getX()) + 16 >> 4; x++) {
			for (int z = Math.min(one.getZ(), other.getZ()) - 16 >> 4; z <= Math.max(one.getZ(), other.getZ()) + 16 >> 4; z++) {
				level.setChunkForced(x, z, true);
			}
		}
		for (BlockPos pos : BlockPos.betweenClosed(FROM - 4, FLOOR_Y, FROM - 4, TO + 4, FLOOR_Y, TO + 4)) {
			helper.setBlock(pos, Blocks.GRASS_BLOCK);
		}
		List<TreeGrower> kinds = List.of(TreeGrower.OAK, TreeGrower.BIRCH, TreeGrower.SPRUCE);
		for (int i = 0; i < trees * (TO - FROM) * (TO - FROM) / 256; i++) {
			BlockPos root = new BlockPos(random.nextIntBetweenInclusive(FROM, TO), FLOOR_Y + 1,
					random.nextIntBetweenInclusive(FROM, TO));
			if (helper.getBlockState(root).isAir()) {
				kinds.get(random.nextInt(kinds.size())).growTree(level, level.getChunkSource().getGenerator(),
						helper.absolutePos(root), Blocks.OAK_SAPLING.defaultBlockState(), random);
			}
		}
	}

	/** The places under the crowns with a free block about them that hang together, the most there are. */
	private static List<BlockPos> under(GameTestHelper helper) {
		Set<BlockPos> free = new HashSet<>();
		for (BlockPos pos : BlockPos.betweenClosed(FROM + RIM, FLOOR_Y + 2, FROM + RIM, TO - RIM, FLOOR_Y + 5, TO - RIM)) {
			if (BlockPos.betweenClosedStream(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))
					.allMatch(at -> helper.getBlockState(at).isAir())) {
				free.add(pos.immutable());
			}
		}
		List<BlockPos> most = List.of();
		while (!free.isEmpty()) {
			BlockPos any = free.iterator().next();
			free.remove(any);
			List<BlockPos> together = new ArrayList<>(List.of(any));
			for (int i = 0; i < together.size(); i++) {
				for (Direction way : Direction.values()) {
					BlockPos next = together.get(i).relative(way);
					if (free.remove(next)) {
						together.add(next);
					}
				}
			}
			most = together.size() > most.size() ? together : most;
		}
		return most;
	}

	private static final class Trip {
		private final GameTestHelper helper;
		private final RandomSource random;
		private final List<BlockPos> places;
		private final LabAnimal bird;
		private Vec3 goal, begun;
		private int since, ticks, rests;
		private int reached, missed, trunks, leaves, others, touching, longest, halts, halted, over;
		/** Seconds to the goals it reached, and those the straight way there would have taken. */
		private double took, straight;

		Trip(GameTestHelper helper, EntityType<? extends LabAnimal> species, List<BlockPos> places,
				RandomSource random) {
			this.places = places;
			this.helper = helper;
			this.random = random;
			begun = Vec3.atBottomCenterOf(places.get(random.nextInt(places.size())));
			bird = helper.spawnWithNoFreeWill(species, begun);
			bird.manual();
			bird.setNoGravity(true);
			next();
			Vec3 way = goal.subtract(begun).normalize();
			bird.setDeltaMovement(way.scale(bird.wings().cruise() / SECOND));
			bird.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
		}

		/** On the ground in the wood, or on whatever stands highest somewhere: mostly a crown. */
		private Vec3 place() {
			BlockPos at = places.get(random.nextInt(places.size())).atY(FLOOR_Y + 1);
			if (random.nextBoolean()) {
				at = at.offset(random.nextInt(9) - 4, 30, random.nextInt(9) - 4);
				while (helper.getBlockState(at.below()).isAir()) {
					at = at.below();
				}
			}
			return Vec3.atBottomCenterOf(at);
		}

		private void next() {
			goal = place();
			for (int i = 0; i < 100 && goal.subtract(begun).horizontalDistance() < FAR; i++) {
				goal = place();
			}
			since = ticks;
		}

		void tick() {
			Vec3 at = helper.relativeVec(bird.position());
			ticks++;
			if (rests > 0) {
				rests--;
				since = ticks;
				return;
			}
			Wings.Landing landing = bird.wings().land(helper.absoluteVec(goal), bird.wings().cruise(), Wings.CALM);
			if (landing != Wings.Landing.FLYING || ticks - since > GIVES_UP) {
				boolean there = landing == Wings.Landing.LANDED && at.distanceTo(goal) < THERE;
				if (there) {
					reached++;
					took += (ticks - since) / (double) SECOND;
					straight += goal.distanceTo(begun) / bird.wings().cruise();
				} else {
					missed++;
				}
				begun = at;
				next();
				rests = landing == Wings.Landing.LANDED ? SECOND : 0;
				touching = 0;
				return;
			}
			boolean lands = at.distanceTo(goal) < THERE || at.distanceTo(begun) < THERE;
			boolean touches = (bird.horizontalCollision || bird.verticalCollision) && !lands;
			if (touches && touching == 0) {
				touched();
			}
			touching = touches ? touching + 1 : 0;
			longest = Math.max(longest, touching);
			halted = bird.getDeltaMovement().length() * SECOND < HALTS && !lands ? halted + 1 : 0;
			halts += halted == SECOND / 2 ? 1 : 0;
			over += at.y > FLOOR_Y + 8 ? 1 : 0;
		}

		private void touched() {
			List<BlockState> about = helper.getLevel().getBlockStates(bird.getBoundingBox().inflate(0.05)).toList();
			if (about.stream().anyMatch(state -> state.is(BlockTags.LOGS))) {
				trunks++;
			} else if (about.stream().anyMatch(state -> state.is(BlockTags.LEAVES))) {
				leaves++;
			} else {
				others++;
			}
		}

		void check() {
			helper.assertTrue(reached > 0 && longest < HELD, "through the wood: " + this);
		}

		@Override
		public String toString() {
			return String.format(Locale.ROOT, "%s %d %d %d %d %d %d %d %.1f %.1f %d", bird.getType().toShortString(), reached,
					missed, trunks, leaves, others, longest, halts, took, straight, over);
		}
	}
}
