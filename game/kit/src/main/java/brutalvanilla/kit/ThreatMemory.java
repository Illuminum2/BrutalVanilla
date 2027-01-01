package brutalvanilla.kit;

import brutalvanilla.terrain.Escape.Threat;
import java.util.LinkedHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The observations shared by escape on foot and in a tree. Only visible targets enter this book.
 * A short memory survives losing sight round a trunk. Never ask an old observation for a live pose.
 */
final class ThreatMemory {
	// Two opposite threats plus their recent replacements. The main sighting is stored last.
	private static final int CAPACITY = 4;
	static final int REMEMBER = 80;
	private static final int DIRECTION = 10;
	private final LinkedHashMap<LivingEntity, Sighting> observations = new LinkedHashMap<>();

	record Sighting(Vec3 feet, Vec3 eye, Threat motion, boolean climbing, long when) {
		Threat forecast(long now) {
			// A stale heading must not keep pushing the planner's prediction through a wall.
			return now - when <= DIRECTION ? motion
					: new Threat(feet.x, feet.y, feet.z, 0, 0, motion.tall(), motion.gait());
		}
	}

	void saw(LivingEntity other, long now, boolean climbs) {
		Sighting before = observations.remove(other);
		Vec3 feet = other.position();
		Threat body = EscapeRun.threat(other);
		long elapsed = before == null ? 0 : now - before.when;
		Vec3 velocity = elapsed > 0 && elapsed <= DIRECTION
				? feet.subtract(before.feet).scale(20.0 / elapsed) : Vec3.ZERO;
		// Reject teleports instead of predicting a run across the whole arena.
		if (velocity.horizontalDistance() > 20) {
			velocity = Vec3.ZERO;
		}
		var motion = new Threat(feet.x, feet.y, feet.z, velocity.x, velocity.z, body.tall(), body.gait());
		if (observations.size() == CAPACITY) {
			observations.pollFirstEntry();
		}
		observations.put(other, new Sighting(feet, other.getEyePosition(), motion, climbs, now));
	}

	@Nullable Sighting of(LivingEntity other) {
		return observations.get(other);
	}

	/** A new leisurely route must not take a jumper back towards the danger it just escaped. */
	boolean approaches(Vec3 from, Vec3 to) {
		for (Sighting sight : observations.values()) {
			double next = sight.feet.distanceToSqr(to);
			if (next <= GroundClimb.NEAR * GroundClimb.NEAR && next < sight.feet.distanceToSqr(from)) {
				return true;
			}
		}
		return false;
	}

	void expire(long now, int remember) {
		while (!observations.isEmpty() && now - observations.firstEntry().getValue().when > remember) {
			observations.pollFirstEntry();
		}
	}

	void clear() {
		observations.clear();
	}
}
