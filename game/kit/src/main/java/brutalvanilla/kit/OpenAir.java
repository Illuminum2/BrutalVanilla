package brutalvanilla.kit;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, a flier's way out from under what is over it, a tree's crown or a ledge of rock (#449). Such an animal
 * climbs straight up; stopped from above it first flies level to the nearest place with open air over it, and climbs
 * there. It goes in one straight line and is no pathfinder: with no such place in {@code REACH} it stays below.
 */
final class OpenAir {
	/** Provisional: blocks it looks round itself, and blocks of open air it wants above such a place. */
	private static final int REACH = 8, ABOVE = 8;
	/** Provisional: ticks until it looks again after it found none, and at most on its way to one. */
	private static final int WAIT = 40;
	/** Blocks between two looks along its way, and from the place that count as there. */
	private static final double STEP = 0.2, THERE = 0.05;
	/** The blocks round it, nearest first. */
	private static final List<BlockPos> ROUND = IntStream.rangeClosed(-REACH, REACH).boxed()
			.flatMap(x -> IntStream.rangeClosed(-REACH, REACH).mapToObj(z -> new BlockPos(x, 0, z)))
			.filter(pos -> pos.getX() * pos.getX() + pos.getZ() * pos.getZ() <= REACH * REACH)
			.sorted(Comparator.comparingInt(pos -> pos.getX() * pos.getX() + pos.getZ() * pos.getZ())).toList();

	private final AnimatedMob mob;
	private @Nullable Vec3 place;
	/** The tick its way there ends at the latest, or it may look again. */
	private int until;

	OpenAir(AnimatedMob mob) {
		this.mob = mob;
	}

	/** This tick's step: {@code wanted}, or the way out while something stops that from above. */
	Vec3 step(Vec3 wanted, double speed) {
		if (wanted.y <= 0) {
			place = null;
			return wanted;
		}
		if (place == null) {
			if (!mob.verticalCollision || mob.verticalCollisionBelow || mob.tickCount < until) {
				return wanted;
			}
			place = find();
			until = mob.tickCount + WAIT;
			if (place == null) {
				return wanted;
			}
		}
		double x = place.x - mob.getX(), z = place.z - mob.getZ(), left = Math.hypot(x, z);
		if (left <= THERE || mob.tickCount >= until) {
			place = null;
			until = 0;
			return wanted;
		}
		double scale = Math.min(left, speed) / left;
		return new Vec3(x * scale, 0, z * scale);
	}

	private @Nullable Vec3 find() {
		BlockPos at = mob.blockPosition();
		AABB body = mob.getBoundingBox();
		for (BlockPos round : ROUND) {
			Vec3 way = Vec3.atBottomCenterOf(at.offset(round)).subtract(mob.position()).multiply(1, 0, 1);
			if (mob.level().noCollision(mob, body.move(way).expandTowards(0, ABOVE, 0)) && clear(body, way)) {
				return mob.position().add(way);
			}
		}
		return null;
	}

	private boolean clear(AABB body, Vec3 way) {
		int steps = (int) Math.ceil(way.length() / STEP);
		for (int i = 1; i < steps; i++) {
			if (!mob.level().noCollision(mob, body.move(way.scale((double) i / steps)))) {
				return false;
			}
		}
		return true;
	}
}
