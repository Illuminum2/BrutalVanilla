package brutalvanilla.lab;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The stage a scene plays on: a square pad of flat grass, {@value #HALF} blocks each way from its centre, with
 * {@value #DEPTH} layers of dirt under the grass and {@value #HEIGHT} blocks of air above it, plus the scene's pieces.
 * Building a stage first clears the pad, so nothing of the scene before stays. The bison stands on the centre and
 * faces east (+x); the pieces are placed around it.
 *
 * <p>The pieces and their parameters, each a number with a default and a range (in blocks):
 * <ul>
 * <li>{@code pool}: water around the bison, {@code size} wide and {@code depth} deep, its surface level with the grass;
 * <li>{@code roof}: a square of slabs over the bison, {@code size} wide, its underside {@code height} above the grass
 *     (in half blocks);
 * <li>{@code wall}: stone bricks across the bison's way, {@code distance} ahead, {@code length} long and
 *     {@code height} high;
 * <li>{@code trees}: {@code count} placeholder oaks at the pad's corners;
 * <li>{@code oak}: one of these, its trunk {@code distance} ahead, so at 1 beside an animal that climbs;
 * <li>{@code slope}: a hill ahead of the bison, from two blocks ahead, rising {@code rise} over {@code length};
 * <li>{@code browse}, {@code fruit}, {@code roots}, {@code insects}, {@code seeds}, {@code ledge},
 *     {@code cover}, {@code burrow}, {@code den}, {@code roost}, {@code bank}, {@code tree}: a square
 *     of {@link Marks} on the grass, {@code size} wide, its middle {@code distance} ahead, that stands for this food or
 *     place. A {@code roost} lies on logs, one block above the grass;
 * <li>{@code seagrass}, {@code water_catch}, {@code shellfish}, {@code water_plants}: such a square on the floor of a
 *     {@code pool} named before it, in wool, for animals that feed in water ({@link Marks#FLOORS}); nothing where there is no water. {@code insects} on a pool
 *     lie on its floor too;
 * <li>{@code carrion}: a square of carcasses, one per carpet, {@code size} wide (one by default), its middle
 *     {@code distance} ahead (#478).
 * </ul>
 */
final class Stage {
	/** Blocks from the centre to the pad's edge. */
	static final int HALF = 12;
	/** Blocks of air above the grass. */
	static final int HEIGHT = 10;
	/** Layers of dirt under the grass. */
	static final int DEPTH = 2;
	private static final int TREE_SPOT = 8;
	private static final int[][] TREE_SPOTS = {{TREE_SPOT, TREE_SPOT}, {-TREE_SPOT, TREE_SPOT},
			{TREE_SPOT, -TREE_SPOT}, {-TREE_SPOT, -TREE_SPOT}};
	/** The pieces {@link Marks} has a block for; named here, as scenes are also read without the game. */
	private static final List<String> MARKS = List.of("browse", "fruit", "roots", "insects", "seeds", "ledge", "cover",
			"burrow", "den", "roost", "bank", "tree", "carrion", "seagrass", "water_catch", "shellfish",
			"water_plants");
	private static final Map<String, Map<String, Param>> PIECES = pieces();
	private static final int TRUNK = 4;
	private static final int SLOPE_WIDTH = 7;
	private static final int FLAGS = Block.UPDATE_CLIENTS;

	private Stage() {
	}

	/** A parameter of a piece: its value without one, its range, and the step its values go in. */
	private record Param(double fallback, double min, double max, double step) {
	}

	/** A piece of the stage with all its parameters. */
	record Piece(String name, Map<String, Double> values) {
		int get(String param) {
			return (int) Math.floor(values.get(param));
		}
	}

	private static Map<String, Map<String, Param>> pieces() {
		Map<String, Map<String, Param>> pieces = new LinkedHashMap<>();
		pieces.put("pool", params("size", new Param(5, 1, 21, 1), "depth", new Param(1, 1, DEPTH, 1)));
		pieces.put("roof", params("height", new Param(2, 1, HEIGHT - 2, 0.5), "size", new Param(5, 1, 21, 1)));
		pieces.put("wall", params("distance", new Param(4, 2, HALF - 1, 1), "length", new Param(7, 1, 21, 1),
				"height", new Param(2, 1, 6, 1)));
		pieces.put("trees", params("count", new Param(4, 1, TREE_SPOTS.length, 1)));
		pieces.put("oak", params("distance", new Param(1, 1, TREE_SPOT, 1)));
		pieces.put("slope", params("rise", new Param(2, 1, 6, 1), "length", new Param(6, 2, HALF - 3, 1)));
		for (String mark : MARKS) {
			pieces.put(mark, params("size", new Param(mark.equals("carrion") ? 1 : 5, 1, 9, 1), "distance",
					new Param(0, 0, 8, 1)));
		}
		return pieces;
	}

	private static Map<String, Param> params(Object... namesAndParams) {
		Map<String, Param> params = new LinkedHashMap<>();
		for (int i = 0; i < namesAndParams.length; i += 2) {
			params.put((String) namesAndParams[i], (Param) namesAndParams[i + 1]);
		}
		return params;
	}

	/** Reads a piece such as {@code {"piece": "pool", "depth": 2}}; throws for one the stage cannot build. */
	static Piece piece(JsonElement element, String at) {
		if (!element.isJsonObject() || !element.getAsJsonObject().has("piece")) {
			throw new IllegalArgumentException(at + ": must be an object with a piece, one of " + PIECES.keySet());
		}
		String name = Json.text(element.getAsJsonObject(), "piece", at);
		Map<String, Param> params = PIECES.get(name);
		if (params == null) {
			throw new IllegalArgumentException(at + ": no piece " + name + "; pieces are " + PIECES.keySet());
		}
		at += " (" + name + ")";
		Set<String> fields = new HashSet<>(params.keySet());
		fields.add("piece");
		JsonObject object = Json.object(element, at, fields);
		Map<String, Double> values = new LinkedHashMap<>();
		for (Map.Entry<String, Param> entry : params.entrySet()) {
			Param param = entry.getValue();
			double value = Json.number(object, entry.getKey(), at, param.fallback);
			if (value < param.min || value > param.max || Math.abs(value / param.step - Math.rint(value / param.step))
					> 1e-9) {
				throw new IllegalArgumentException(at + ": " + entry.getKey() + " must be from " + param.min + " to "
						+ param.max + " in steps of " + param.step + ", was " + value);
			}
			values.put(entry.getKey(), value);
		}
		return new Piece(name, Map.copyOf(values));
	}

	/** The pad around the centre, from the deepest dirt to the top of the air. */
	static AABB bounds(BlockPos centre) {
		return new AABB(centre.getX() - HALF, centre.getY() - DEPTH, centre.getZ() - HALF, centre.getX() + HALF + 1,
				centre.getY() + HEIGHT + 1, centre.getZ() + HALF + 1);
	}

	/** Where an animal stands at the centre: on top of what is built up there from the grass, a mark or a roost. */
	static double floor(ServerLevel level, BlockPos centre) {
		BlockPos free = centre.above();
		while (!level.getBlockState(free).getCollisionShape(level, free).isEmpty()) {
			free = free.above();
		}
		VoxelShape under = level.getBlockState(free.below()).getCollisionShape(level, free.below());
		return under.isEmpty() ? free.getY() : free.getY() - 1 + under.max(Direction.Axis.Y);
	}

	/** Server: clears the pad around the grass block at {@code centre} and builds the pieces on it. */
	static void build(ServerLevel level, BlockPos centre, List<Piece> pieces) {
		for (int x = -HALF; x <= HALF; x++) {
			for (int z = -HALF; z <= HALF; z++) {
				for (int y = -DEPTH; y <= HEIGHT; y++) {
					BlockState state = y < 0 ? Blocks.DIRT.defaultBlockState()
							: y == 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
					set(level, centre, x, y, z, state);
				}
			}
		}
		for (Piece piece : pieces) {
			switch (piece.name) {
				case "pool" -> square(piece.get("size"), (x, z) -> {
					for (int y = 0; y > -piece.get("depth"); y--) {
						set(level, centre, x, y, z, Blocks.WATER.defaultBlockState());
					}
				});
				case "roof" -> {
					double height = piece.values.get("height");
					boolean half = height != Math.floor(height);
					BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState()
							.setValue(SlabBlock.TYPE, half ? SlabType.TOP : SlabType.BOTTOM);
					square(piece.get("size"), (x, z) -> set(level, centre, x, 1 + piece.get("height"), z, slab));
				}
				case "wall" -> {
					int length = piece.get("length");
					for (int z = -length / 2; z < length - length / 2; z++) {
						for (int y = 1; y <= piece.get("height"); y++) {
							set(level, centre, piece.get("distance"), y, z, Blocks.STONE_BRICKS.defaultBlockState());
						}
					}
				}
				case "trees" -> {
					for (int i = 0; i < piece.get("count"); i++) {
						tree(level, centre, TREE_SPOTS[i][0], TREE_SPOTS[i][1]);
					}
				}
				case "oak" -> tree(level, centre, piece.get("distance"), 0);
				case "slope" -> {
					int length = piece.get("length");
					for (int step = 1; step <= length; step++) {
						int top = (int) Math.ceil(piece.get("rise") * step / (double) length);
						for (int z = -SLOPE_WIDTH / 2; z <= SLOPE_WIDTH / 2; z++) {
							for (int y = 0; y <= top; y++) {
								set(level, centre, 1 + step, y, z, y == top ? Blocks.GRASS_BLOCK.defaultBlockState()
										: Blocks.DIRT.defaultBlockState());
							}
						}
					}
				}
				default -> {
					int up = piece.name.equals("roost") ? 1 : 0;
					square(piece.get("size"), (x, z) -> {
						int ahead = piece.get("distance") + x;
						if (Marks.FLOORS.containsKey(piece.name)
								&& level.getFluidState(centre.offset(ahead, 0, z)).is(FluidTags.WATER)) {
							int floor = -1;
							while (level.getFluidState(centre.offset(ahead, floor, z)).is(FluidTags.WATER)) {
								floor--;
							}
							set(level, centre, ahead, floor, z, Marks.FLOORS.get(piece.name).defaultBlockState());
							return;
						}
						if (!Marks.BLOCKS.containsKey(piece.name)) {
							return;
						}
						if (up > 0) {
							set(level, centre, ahead, up, z, Blocks.OAK_LOG.defaultBlockState());
						}
						set(level, centre, ahead, 1 + up, z, Marks.BLOCKS.get(piece.name).defaultBlockState());
					});
				}
			}
		}
	}

	private interface Column {
		void at(int x, int z);
	}

	private static void square(int size, Column column) {
		for (int x = -size / 2; x < size - size / 2; x++) {
			for (int z = -size / 2; z < size - size / 2; z++) {
				column.at(x, z);
			}
		}
	}

	/** A small oak: a trunk and a rounded crown of leaves that never decay. */
	private static void tree(ServerLevel level, BlockPos centre, int x, int z) {
		BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		for (int y = TRUNK - 1; y <= TRUNK + 2; y++) {
			int radius = y < TRUNK + 1 ? 2 : 1;
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (Math.abs(dx) + Math.abs(dz) < 2 * radius) {
						set(level, centre, x + dx, y, z + dz, leaves);
					}
				}
			}
		}
		for (int y = 1; y <= TRUNK; y++) {
			set(level, centre, x, y, z, Blocks.OAK_LOG.defaultBlockState());
		}
	}

	private static void set(ServerLevel level, BlockPos centre, int x, int y, int z, BlockState state) {
		level.setBlock(centre.offset(x, y, z), state, FLAGS);
	}
}
