package brutalvanilla.kit;

import brutalvanilla.terrain.Terrain;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The terrain of a level, read from the game's own chunks and height maps. One for all animals of a level, on the server
 * thread: it remembers which chunks it found for the rest of the tick, so that reading a block costs no look for its
 * chunk, and nothing else. Chunks are never loaded for it.
 */
public final class WorldTerrain implements Terrain {
	/** Chunks it remembers on each side, a power of two. */
	private static final int SIDE = 16;
	/** Blocks a plant is at least high and wide to hide a small animal in it. Estimates. */
	private static final double PLANT_HIGH = 0.8, PLANT_WIDE = 0.9;
	/** No chunk lies so far out. */
	private static final long NONE = Long.MIN_VALUE;
	private static final Map<ServerLevel, WorldTerrain> LEVELS = new WeakHashMap<>();

	private final WeakReference<ServerLevel> levelRef;
	private final int minY;
	private final int sections;
	private final long[] keys = new long[SIDE * SIDE];
	private final @Nullable LevelChunk[] chunks = new LevelChunk[SIDE * SIDE];
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	/** What each kind of block is, as far as that does not hang on its place. */
	private final Map<BlockState, Stuff> stuffs = new Reference2ObjectOpenHashMap<>();
	/** Whether each kind of plant hides what is in it. */
	private final Map<BlockState, Boolean> plants = new Reference2ObjectOpenHashMap<>();
	private int tick = -1;

	private WorldTerrain(ServerLevel level) {
		levelRef = new WeakReference<>(level);
		minY = level.getMinY();
		sections = level.getSectionsCount();
	}

	public static WorldTerrain of(ServerLevel level) {
		return LEVELS.computeIfAbsent(level, WorldTerrain::new);
	}

	@Override
	public Stuff at(int x, int y, int z) {
		int section = y - minY >> 4;
		if (section < 0) {
			return Stuff.SOLID;
		}
		LevelChunk chunk = chunk(x >> 4, z >> 4);
		if (chunk == null) {
			return Stuff.SOLID;
		}
		if (section >= sections) {
			return Stuff.OPEN;
		}
		LevelChunkSection blocks = chunk.getSection(section);
		return blocks.hasOnlyAir() ? Stuff.OPEN : stuff(chunk, blocks.getBlockState(x & 15, y & 15, z & 15), x, y, z);
	}

	private Stuff stuff(LevelChunk chunk, BlockState state, int x, int y, int z) {
		if (state.isAir()) {
			return Stuff.OPEN;
		}
		Stuff known = stuffs.get(state);
		if (known == null) {
			known = look(chunk, state, pos.set(x, y, z));
			if (!state.getBlock().hasDynamicShape()) {
				stuffs.put(state, known);
			}
		}
		return known;
	}

	private static Stuff look(LevelChunk chunk, BlockState state, BlockPos at) {
		FluidState fluid = state.getFluidState();
		if (fluid.is(FluidTags.LAVA) || state.is(BlockTags.FIRE) || state.is(Blocks.CACTUS) || state.is(Blocks.MAGMA_BLOCK)
				|| state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.POWDER_SNOW)) {
			return Stuff.HARM;
		}
		if (!state.getCollisionShape(chunk, at).isEmpty()) {
			return Stuff.SOLID;
		}
		return fluid.isEmpty() ? Stuff.OPEN : Stuff.WATER;
	}

	@Override
	public boolean hides(int x, int y, int z) {
		BlockState state = state(x, y, z);
		if (state == null || state.isAir()) {
			return false;
		}
		Boolean known = plants.get(state);
		if (known == null) {
			known = plant(chunk(x >> 4, z >> 4), state, pos.set(x, y, z));
			plants.put(state, known);
		}
		return known;
	}

	/** It lets a body in, does not hurt it, and fills nearly all of its block: tall grass, a bush, no single flower. */
	private static boolean plant(LevelChunk chunk, BlockState state, BlockPos at) {
		if (!state.getFluidState().isEmpty() || look(chunk, state, at) != Stuff.OPEN) {
			return false;
		}
		VoxelShape shape = state.getShape(chunk, at);
		return !shape.isEmpty() && shape.max(Direction.Axis.Y) >= PLANT_HIGH
				&& shape.max(Direction.Axis.X) - shape.min(Direction.Axis.X) >= PLANT_WIDE
				&& shape.max(Direction.Axis.Z) - shape.min(Direction.Axis.Z) >= PLANT_WIDE;
	}

	@Override
	public boolean fence(int x, int y, int z) {
		BlockState state = state(x, y, z);
		return state != null && !state.isAir()
				&& state.getCollisionShape(chunk(x >> 4, z >> 4), pos.set(x, y, z)).max(Direction.Axis.Y) > 1;
	}

	/** The block there, null where nothing is loaded. */
	private @Nullable BlockState state(int x, int y, int z) {
		int section = y - minY >> 4;
		LevelChunk chunk = section < 0 || section >= sections ? null : chunk(x >> 4, z >> 4);
		return chunk == null ? null : chunk.getSection(section).getBlockState(x & 15, y & 15, z & 15);
	}

	@Override
	public int top(int x, int z) {
		return height(Heightmap.Types.MOTION_BLOCKING, x, z);
	}

	@Override
	public int ground(int x, int z) {
		return height(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
	}

	private int height(Heightmap.Types type, int x, int z) {
		LevelChunk chunk = chunk(x >> 4, z >> 4);
		// The game's own gives the highest block that is taken.
		return chunk == null ? Integer.MAX_VALUE : chunk.getHeight(type, x & 15, z & 15) + 1;
	}

	private @Nullable LevelChunk chunk(int x, int z) {
		ServerLevel level = levelRef.get();
		int now = level.getServer().getTickCount();
		if (tick != now) {
			tick = now;
			Arrays.fill(keys, NONE);
			Arrays.fill(chunks, null);
		}
		int slot = (x & SIDE - 1) * SIDE + (z & SIDE - 1);
		long key = (long) x << 32 | z & 0xFFFFFFFFL;
		if (keys[slot] != key) {
			keys[slot] = key;
			chunks[slot] = level.getChunkSource().getChunkNow(x, z);
		}
		return chunks[slot];
	}
}
