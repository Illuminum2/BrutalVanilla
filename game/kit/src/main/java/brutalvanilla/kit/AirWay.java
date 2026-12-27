package brutalvanilla.kit;

import brutalvanilla.terrain.Terrain;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Looks for a way through the free air of a cave or a building, round any bends: from a block to another one in there, or
 * to the nearest under the open sky. A search spreads block by block, a share of it each tick, and reads each block once. It
 * ends at its cap, and after a miss the next one waits, longer each time. A body up to a block across fits its ways.
 */
final class AirWay {
	/** Blocks a search reads of the world in one tick, and in all. Provisional. */
	private static final int A_TICK = 1000, MOST = 20_000;
	/** Ticks from a miss to the next search, twice as many after each further one, up to the longest (estimates). */
	private static final int WAITS = 60 * Wings.SECOND, WAITS_LONGEST = 8 * WAITS;
	/** How many places it remembers of a room with no way out. */
	private static final int PLACES = 64;
	/** For a block a search has read, what is no direction it was reached in. */
	private static final byte SHUT = -1, START = -2;
	private static final Direction[] SIDES = Direction.values();

	private final AnimatedMob mob;
	private Long2ByteOpenHashMap read = new Long2ByteOpenHashMap();
	private LongArrayFIFOQueue next = new LongArrayFIFOQueue();
	/** The block the search under way is to reach, null for any under the open sky; and the first of those it came to. */
	private @Nullable BlockPos goal;
	private @Nullable BlockPos sky;
	private final List<Vec3> found = new ArrayList<>();
	/** Places all about the room its last search read. */
	private final List<Vec3> places = new ArrayList<>();
	private int waits = WAITS, until;

	AirWay(AnimatedMob mob) {
		this.mob = mob;
	}

	/** Whether its last search missed so shortly ago that it does not look again yet. */
	boolean waits() {
		return mob.tickCount < until;
	}

	/** Begins a search, broken off or not the last one. */
	void begin(BlockPos from, @Nullable BlockPos goal) {
		read = new Long2ByteOpenHashMap();
		next = new LongArrayFIFOQueue();
		read.put(from.asLong(), START);
		next.enqueue(from.asLong());
		this.goal = goal;
		sky = null;
		found.clear();
	}

	/** One tick's share of the search: true with a way, false with none, null while it goes on. */
	@Nullable Boolean goOn() {
		int share = read.size() + A_TICK;
		while (!next.isEmpty() && read.size() < MOST) {
			if (read.size() >= share) {
				return null;
			}
			BlockPos at = BlockPos.of(next.dequeueLong());
			if (at.equals(goal) || goal == null && isOpen(at)) {
				return reached(at);
			}
			if (isOpen(at)) {
				// Out there is no end to it.
				sky = sky == null ? at : sky;
			} else {
				spread(at);
			}
		}
		if (sky != null) {
			return reached(sky);
		}
		miss();
		return false;
	}

	private void spread(BlockPos at) {
		WorldTerrain terrain = WorldTerrain.of((ServerLevel) mob.level());
		for (Direction side : SIDES) {
			BlockPos to = at.relative(side);
			if (read.containsKey(to.asLong())) {
				continue;
			}
			boolean free = terrain.at(to.getX(), to.getY(), to.getZ()) == Terrain.Stuff.OPEN;
			read.put(to.asLong(), free ? (byte) side.ordinal() : SHUT);
			if (free) {
				next.enqueue(to.asLong());
			}
		}
	}

	private boolean isOpen(BlockPos at) {
		return mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) <= at.getY();
	}

	private boolean reached(BlockPos end) {
		BlockPos at = end;
		found.add(middle(at));
		for (byte side = read.get(at.asLong()); side != START; side = read.get(at.asLong())) {
			at = at.relative(SIDES[side].getOpposite());
			found.add(middle(at));
		}
		remember();
		return true;
	}

	/** It found no way, or could not fly the one it found. */
	void miss() {
		found.clear();
		if (!read.isEmpty()) {
			remember();
		}
		until = mob.tickCount + waits;
		waits = Math.min(2 * waits, WAITS_LONGEST);
	}

	/** It flew the way to its end: after the next miss it waits as after a first one. */
	void flown() {
		waits = WAITS;
	}

	/** The search is over: of all it read it keeps some places. */
	private void remember() {
		places.clear();
		long[] free = read.keySet().longStream().filter(at -> read.get(at) != SHUT).toArray();
		for (int i = 0; i < free.length; i += Math.max(1, free.length / PLACES)) {
			places.add(middle(BlockPos.of(free[i])));
		}
		read = new Long2ByteOpenHashMap();
		next = new LongArrayFIFOQueue();
	}

	/** Where its body goes in the middle of a block. */
	private Vec3 middle(BlockPos at) {
		return Vec3.atBottomCenterOf(at).add(0, (1 - mob.getBbHeight()) / 2, 0);
	}

	/** The way its search found, block by block, from its end back to where it began. */
	List<Vec3> way() {
		return List.copyOf(found);
	}

	/** A place in the room its last search read, null if it knows none. */
	@Nullable Vec3 somewhere(Random random) {
		return places.isEmpty() ? null : places.get(random.nextInt(places.size()));
	}
}
