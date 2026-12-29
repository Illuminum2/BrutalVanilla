package brutalvanilla.kit;

import brutalvanilla.terrain.Terrain;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What there is round a flying animal: ground, crowns and roofs, free ways, and where the world stands still. */
final class AirSpace {
	/** Blocks round a goal that may be its own: the crown or the rock it lies on. */
	static final double NEAR = 3;
	/** Blocks it stays short of the chunks whose animals stand still. */
	static final double SHORT_OF = 4;
	/** Blocks across to the open sky that count as a way out (estimate). */
	private static final double OUT = 16;
	/** Blocks round it in which it looks for lower ground, those down that are a mere step, and the most (estimates). */
	private static final int AROUND = 16;
	private static final double STEP = 1.5;
	static final int FLUTTERS_DOWN = 16;
	/** Blocks down it looks for the ground under a roof. */
	private static final double DOWN = 32;

	private final AnimatedMob mob;

	AirSpace(AnimatedMob mob) {
		this.mob = mob;
	}

	/** Whether animals move there: past the edge of the ticking chunks it would hang still in the air. */
	boolean ticks(double x, double z) {
		return ((ServerLevel) mob.level()).isPositionEntityTicking(BlockPos.containing(x, mob.getY(), z));
	}

	/** Whether it can fly straight to that column: it turns off short of the ticking edge. */
	boolean reaches(double x, double z) {
		double way = Math.max(1, Math.hypot(x - mob.getX(), z - mob.getZ()));
		return ticks(x + (x - mob.getX()) / way * SHORT_OF, z + (z - mob.getZ()) / way * SHORT_OF);
	}

	/** The top of the highest ground, water, tree or roof of a column. */
	int height(double x, double z) {
		return mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
	}

	/** The same without leaves. */
	int ground(double x, double z) {
		return mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
	}

	/** Blocks of free air under it. */
	double below() {
		double under = mob.getY() - height(mob.getX(), mob.getZ());
		if (under > -0.5) {
			return under;
		}
		Vec3 feet = mob.position().add(0, 0.1, 0);
		HitResult hit = mob.level().clip(new ClipContext(feet, feet.add(0, -16, 0), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.ANY, mob));
		return feet.y - hit.getLocation().y;
	}

	boolean overWater() {
		BlockPos ground = BlockPos.containing(mob.getX(), height(mob.getX(), mob.getZ()) - 0.5, mob.getZ());
		return !mob.level().getFluidState(ground).isEmpty();
	}

	/** Whether it is under a roof or a crown, where the ground's height says nothing. */
	boolean covered() {
		return covered(mob.getX(), mob.getZ());
	}

	/** Whether a column has something in it that is higher than it is itself. */
	boolean covered(double x, double z) {
		return height(x, z) > mob.getEyeY();
	}

	/** Whether something over a goal keeps it from being reached from above. */
	boolean roofed(Vec3 to) {
		int roof = height(to.x, to.z);
		return roof > to.y + 1 && roof > mob.getY();
	}

	/** Whether its body, feet and head, has a free way from one place to another. */
	boolean seen(Vec3 from, Vec3 to) {
		return clear(from.add(0, 0.1, 0), to.add(0, 0.1, 0))
				&& clear(from.add(0, mob.getBbHeight(), 0), to.add(0, mob.getBbHeight(), 0));
	}

	boolean clear(Vec3 from, Vec3 to) {
		return mob.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob))
				.getType() == HitResult.Type.MISS;
	}

	/**
	 * Whether there is only air and water in a box, by one cheap look at each of its blocks. Where not, the shapes there
	 * may still leave room. It sees no boats.
	 */
	boolean isEmpty(AABB box) {
		WorldTerrain terrain = WorldTerrain.of((ServerLevel) mob.level());
		int low = Mth.floor(box.minY);
		for (int x = Mth.floor(box.minX); x < box.maxX; x++) {
			for (int z = Mth.floor(box.minZ); z < box.maxZ; z++) {
				for (int y = low; y < box.maxY; y++) {
					Terrain.Stuff stuff = terrain.at(x, y, z);
					if (stuff != Terrain.Stuff.OPEN && stuff != Terrain.Stuff.WATER) {
						return false;
					}
				}
				if (terrain.fence(x, low - 1, z)) {
					return false;
				}
			}
		}
		return true;
	}

	/** A place, or the top of the snow or slab that lies in its block. */
	Vec3 onTop(Vec3 place) {
		BlockPos in = BlockPos.containing(place);
		double top = mob.level().getBlockState(in).getCollisionShape(mob.level(), in).max(Direction.Axis.Y);
		return new Vec3(place.x, Math.max(place.y, in.getY() + top), place.z);
	}

	/** The highest ground, tree or roof a circle of that radius from here can lie over. */
	double highestAround(double radius) {
		double top = height(mob.getX(), mob.getZ());
		for (int i = 0; i < 16; i++) {
			double way = (i % 2 + 1) * radius;
			double side = i * Math.PI / 8;
			top = Math.max(top, height(mob.getX() + way * Math.cos(side), mob.getZ() + way * Math.sin(side)));
		}
		return top;
	}

	/** Whether a circle of that radius leads through here with nothing on it that is higher than {@code top}. */
	boolean isCircleOpen(double radius, double top) {
		// Every half a block, so that no wall slips through between two points.
		int points = (int) Math.ceil(4 * Math.PI * radius);
		for (int i = 0; i < 16; i++) {
			double centre = i * Math.PI / 8;
			double x = mob.getX() + radius * Math.cos(centre), z = mob.getZ() + radius * Math.sin(centre);
			if (IntStream.range(0, points).mapToDouble(j -> 2 * Math.PI * j / points)
					.allMatch(side -> height(x + radius * Math.cos(side), z + radius * Math.sin(side)) <= top)) {
				return true;
			}
		}
		return false;
	}

	/** Blocks ahead that it comes down at from its height on a glide. */
	double landsAhead() {
		return Math.clamp(4 * below(), 6, 24);
	}

	/**
	 * Where it could stand unharmed on dry ground in a column, null if it could not.
	 *
	 * @param under on the first ground below its height, not on the column's top
	 */
	@Nullable Vec3 groundAt(double x, double z, boolean under) {
		BlockPos ground = under ? floor(x, z) : BlockPos.containing(x, height(x, z) - 0.5, z);
		Vec3 spot = Vec3.atBottomCenterOf(ground).add(0, mob.level().getBlockState(ground)
				.getCollisionShape(mob.level(), ground).max(Direction.Axis.Y), 0);
		AABB body = mob.getDimensions(mob.getPose()).makeBoundingBox(spot);
		return mob.level().getFluidState(ground).isEmpty() && Double.isFinite(spot.y)
				&& mob.level().noCollision(mob, body.move(0, 0.1, 0)) && !Harm.at(mob, body) ? spot : null;
	}

	/** Dry ground round it that lies more than a step below it, the nearest columns first. */
	Stream<BlockPos> groundBelow() {
		var around = BlockPos.withinBoxByManhattanDistance(mob.blockPosition(), AROUND, 0, AROUND);
		return StreamSupport.stream(around.spliterator(), false)
				.filter(pos -> mob.level().hasChunkAt(pos))
				.map(pos -> groundAt(pos.getX() + 0.5, pos.getZ() + 0.5, true))
				.filter(spot -> spot != null && mob.getY() - spot.y > STEP && mob.getY() - spot.y <= FLUTTERS_DOWN)
				.map(BlockPos::containing);
	}

	/**
	 * Whether a way as wide as its wings leads out under the open sky from here, on some heading, at a slope it climbs.
	 *
	 * @param slope blocks up per block across
	 */
	boolean leadsOut(double slope, double span) {
		for (int i = 0; i < 8; i++) {
			double heading = i * Math.PI / 4, ahead = Math.cos(heading), aside = Math.sin(heading);
			Vec3 way = new Vec3(-aside * OUT, slope * OUT, ahead * OUT);
			Vec3 to = mob.position().add(way);
			Vec3 wing = new Vec3(ahead * span / 2, 0, aside * span / 2);
			if (height(to.x, to.z) <= to.y && seen(mob.position().add(wing), to.add(wing))
					&& seen(mob.position().subtract(wing), to.subtract(wing))) {
				return true;
			}
		}
		return false;
	}

	/** The first block under its height in a column: what it lands on under a roof. */
	private BlockPos floor(double x, double z) {
		Vec3 from = new Vec3(x, mob.getY(), z);
		return mob.level().clip(new ClipContext(from, from.add(0, -DOWN, 0), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.ANY, mob)).getBlockPos();
	}

	/** The heading from it to a place, radians; the way it faces for one right above or below it. */
	double headingTo(Vec3 to) {
		double x = to.x - mob.getX(), z = to.z - mob.getZ();
		return x * x + z * z < 1 ? mob.getYRot() * Mth.DEG_TO_RAD : Math.atan2(-x, z);
	}

	/** How far to the right of a heading a place lies from it, in radians; left is negative. */
	double off(Vec3 to, double heading) {
		return Math.IEEEremainder(headingTo(to) - heading, 2 * Math.PI);
	}

	/** The turns to try one after another, 0 to 7: none, then eighths to either side. */
	static double turn(int i) {
		return (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * Math.PI / 4;
	}
}
