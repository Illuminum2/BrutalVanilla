package brutalvanilla.kit;

import brutalvanilla.flight.Perches;
import brutalvanilla.flight.Perches.Perch;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A soaring bird's turn on a high perch with a view ({@link FlightRoutine.Watch}): where it sits, how long, and that it
 * looks about there. It looks for a place once in a turn, from where it is then, and sits at its rest place where
 * nothing round it stands out.
 */
final class PerchWatch {
	private static final int SECOND = 20;
	/** Blocks from its place that count as on it. */
	private static final double ON = 1;
	/** Ticks it looks one way. Estimate. */
	private static final GroundPlan.Duration LOOKS = new GroundPlan.Duration(2 * SECOND, 6 * SECOND);
	/** How far it turns its head off straight ahead, and lowers it, in degrees at most. */
	private static final float TURNS = 80, LOWERS = 30;

	private final FlightRoutine.Watch plan;
	private final AnimatedMob mob;
	private final Random random;
	/** Where it sits or flies to in this turn, null before it has looked for one. */
	private @Nullable Vec3 place;
	/** Ticks left of its turn, counted while it is down. */
	private int left;
	private int looks;
	private Vec3 way = Vec3.ZERO;

	PerchWatch(FlightRoutine.Watch plan, AnimatedMob mob, Random random) {
		this.plan = plan;
		this.mob = mob;
		this.random = random;
	}

	/** Whether it is its turn: it sits even when it is hungry. */
	boolean due() {
		return left > 0;
	}

	/** Its turn begins, after a while of soaring. */
	void begin() {
		left = plan.hold().sample(random);
		place = null;
	}

	/** Something else takes it off its place. */
	void leave() {
		place = null;
	}

	/** It has come down here, and stays. */
	void settle(Vec3 here) {
		place = here;
		if (!due()) {
			left = plan.hold().sample(random);
		}
	}

	@Nullable Vec3 place() {
		return place;
	}

	/** Whether it stands on its place. */
	boolean there() {
		return place != null && !mob.wings().flying() && Math.hypot(place.x - mob.getX(), place.z - mob.getZ()) <= ON
				&& Math.abs(place.y - mob.getY()) <= ON;
	}

	/** Looks for a place if it has none in this turn, none that it avoids; {@code home} where it finds none. */
	void look(Vec3 home, Predicate<Vec3> avoided) {
		if (place != null) {
			return;
		}
		Perch perch = new Perches(WorldTerrain.of((ServerLevel) mob.level()), mob.wings().span())
				.find(mob.getBlockX(), mob.getBlockZ(), plan.within(), !mob.wings().flying(), p -> !avoided.test(at(p)));
		Vec3 at = perch == null ? home : at(perch);
		settle(mob.wings().reaches(at.x, at.z) ? at : home);
	}

	private static Vec3 at(Perch perch) {
		return new Vec3(perch.x() + 0.5, perch.top(), perch.z() + 0.5);
	}

	/** Every tick. @param headFree whether nothing else has its head */
	void tick(boolean headFree) {
		if (left > 0 && !mob.wings().flying()) {
			left--;
		}
		if (!headFree || !there()) {
			return;
		}
		if (--looks <= 0) {
			looks = LOOKS.sample(random);
			way = Vec3.directionFromRotation(LOWERS * random.nextFloat(),
					mob.yBodyRot + Mth.lerp(random.nextFloat(), -TURNS, TURNS));
		}
		// The look control forgets its target after a tick or two.
		mob.getLookControl().setLookAt(mob.getEyePosition().add(way.scale(16)));
	}
}
