package brutalvanilla.kit;

import brutalvanilla.terrain.Footway;
import brutalvanilla.terrain.Footway.Feet;
import brutalvanilla.terrain.Footway.Gait;
import brutalvanilla.terrain.Terrain;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A path straight over the ground as it lies, for the game's own navigation to walk, without its search: it has a node
 * where the ground rises or falls and now and then between, there where a block's middle lies nearest to the line, so that
 * the animal runs that line and not from block to block, nor against the trunks beside it.
 */
final class RunWay {
	/** Blocks between two nodes on level ground at most, and half of them at least. */
	private static final int APART = 6;

	/** Blocks an animal that is at home on cliffs hops up. */
	private static final int HOP = 2;

	private RunWay() {
	}

	/** How an animal goes on foot: up one block, one of the cliffs {@link #HOP}, down what its paths take it down. */
	static Gait gait(Mob mob) {
		int up = mob instanceof AnimatedMob animal && animal.sureFooted() ? HOP : 1;
		return new Gait(Math.max(up, Mth.floor(mob.maxUpStep())), Math.min(3, mob.getMaxFallDistance()),
				Math.max(1, Mth.ceil(mob.getBbHeight() - 0.05)));
	}

	/** The way to these columns, null where the ground does not carry it there straight on or its body runs against something. */
	static @Nullable Path over(Terrain terrain, Mob mob, Gait gait, double toX, double toZ) {
		Vec3 from = mob.position();
		// The game sends a body to a point half its whole blocks of width from the corner of a node.
		double half = (int) (mob.getBbWidth() + 1) * 0.5;
		double far = Math.hypot(toX - from.x, toZ - from.z);
		int steps = Math.max(1, Mth.ceil(far));
		List<Node> nodes = new ArrayList<>();
		double atX = from.x, atZ = from.z;
		int y = Mth.floor(from.y + 0.01);
		Node passed = null, nearest = null;
		double off = 1;
		for (int i = 1; i <= steps; i++) {
			double part = (double) i / steps;
			int x = Mth.floor(Mth.lerp(part, from.x, toX) - half + 0.5), z = Mth.floor(Mth.lerp(part, from.z, toZ) - half + 0.5);
			Footway way = Footway.follow(terrain, atX, y, atZ, x + half, z + half, gait);
			boolean level = way.arrives() && way.climbs() == 0 && way.drops() == 0;
			if (!level && passed != null) {
				// Up to the last block on the level first, then over the step.
				nodes.add(passed);
				atX = passed.x + half;
				atZ = passed.z + half;
				nearest = null;
				way = Footway.follow(terrain, atX, y, atZ, x + half, z + half, gait);
			}
			if (!way.arrives()) {
				return null;
			}
			Node node = new Node(x, way.y(), z);
			node.type = PathType.WALKABLE;
			if (!level || i == steps) {
				nodes.add(node);
				atX = x + half;
				atZ = z + half;
				y = way.y();
				passed = null;
				nearest = null;
				continue;
			}
			passed = node;
			double gone = Math.hypot(x + half - atX, z + half - atZ);
			double aside = Math.abs((toX - from.x) * (z + half - from.z) - (toZ - from.z) * (x + half - from.x)) / far;
			if (gone >= APART / 2 && (nearest == null || aside < off)) {
				nearest = node;
				off = aside;
			}
			if (gone >= APART) {
				nodes.add(nearest);
				atX = nearest.x + half;
				atZ = nearest.z + half;
				passed = nearest == node ? null : node;
				nearest = null;
			}
		}
		// Its nodes lie up to most of a block off the line, so its sides are looked at from node to node.
		Feet at = new Feet(from.x, from.y, from.z);
		for (Node node : nodes) {
			if (!Footway.wideEnough(terrain, at, node.x + half, node.z + half, mob.getBbWidth(), gait)) {
				return null;
			}
			at = new Feet(node.x + half, node.y, node.z + half);
		}
		Node last = nodes.getLast();
		return new Path(nodes, new BlockPos(last.x, last.y, last.z), true);
	}
}
