package brutalvanilla.kit;

import brutalvanilla.flight.FlightPose;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Client: how one animal is drawn turned to the {@link Surface} that carries it. From one surface to the next, and from
 * and to its feet, it eases from the way it was just drawn; the first time it is seen it is there already. At the
 * corner of a trunk and a branch or round a branch's end it goes round the edge at the speed it climbs. Out over an edge
 * its underside slides along it, from its chest to its hips, and its legs reach for the bark on either side ({@link Grip}).
 */
public final class BodyTurn {
	/**
	 * One frame's turn.
	 *
	 * @param rotation from a body that heads to -z with its back up
	 * @param offset   blocks from its feet to the middle of the ground under it
	 * @param share    0 on its feet, 1 on a surface
	 * @param front    radians its front legs reach further ahead than their clip has them
	 * @param hind     radians its hind legs reach further back
	 */
	public record Turn(Quaternionf rotation, Vec3 offset, float share, float front, float hind) {
		Turn(Quaternionf rotation, Vec3 offset, float share) {
			this(rotation, offset, share, 0, 0);
		}

		/** A direction in the world as the body has it. */
		public Vec3 inBody(Vec3 direction) {
			Vector3f turned = rotation.conjugate(new Quaternionf()).transform(direction.toVector3f());
			return new Vec3(turned);
		}
	}

	/** Which surface it lies on: a face of a block, as a step to the next trunk is a new one. */
	private record Place(@Nullable Surface surface, int border) {
	}

	/** An edge of the blocks it turns about: into the angle between two faces, or out over their end. */
	private record Corner(Surface before, Vec3 edge, double length, @Nullable Grip over) {
		/** The turn as far as {@code done}, with the target's ground as far past the edge as it may already be. */
		Turn at(Surface after, Vec3 ground, Vec3 feet, double done) {
			Vec3 in = before.heading().getUnitVec3(), on = after.heading().getUnitVec3();
			double past = Math.max(length / 2, ground.subtract(edge).dot(on));
			double angle = done * Math.PI / 2;
			Vec3 along = on.scale(past * Math.sin(angle)).subtract(in.scale(length / 2 * Math.cos(angle)));
			float front = 0, hind = 0;
			if (over != null) {
				double ahead = Mth.lerp(done, length / 2, -past);
				Grip.Over now = over.over(ahead, length / 2);
				angle = now.turned();
				// Its ahead is `in` turned to `on`, its up the way back from `on` turned to `in`.
				along = in.scale(-ahead * Math.cos(angle) - now.sunk() * Math.sin(angle))
						.add(on.scale(-ahead * Math.sin(angle) + now.sunk() * Math.cos(angle)));
				front = (float) now.front();
				hind = (float) now.hind();
			}
			Quaternionf rotation = before.turn().slerp(after.turn(), (float) (angle / (Math.PI / 2)));
			// Along the edge it is where its feet are.
			Direction.Axis edgeways = Direction.Axis.values()[3 - before.towards().getAxis().ordinal()
					- after.towards().getAxis().ordinal()];
			Vec3 middle = edge.add(along).with(edgeways, ground.get(edgeways));
			return new Turn(rotation, middle.subtract(feet), 1, front, hind);
		}
	}

	/** Ticks of the shortest and the longest turn, and of the longest round a corner. Provisional, by eye. */
	private static final int SHORTEST = 6, LONGEST = 20, CORNER = 60;
	/** The share of a corner in which it eases into it. Provisional, by eye. */
	private static final float INTO_CORNER = 0.3F;
	/** Ticks a carried young one takes between its parent's back and belly, and how far out it goes round, in blocks. Provisional. */
	private static final int ROUND = 40;
	private static final double FLANK = 0.25;
	private final AnimatedMob mob;
	private @Nullable Place place;
	private Turn from = new Turn(new Quaternionf(), Vec3.ZERO, 0);
	private int age;
	private int ticks;
	private @Nullable Corner corner;
	/** It was still turning, or on its feet, as the corner began, so it eases into it. */
	private boolean eases;
	/** Carried: ticks of {@link #ROUND} it is from its parent's back to its belly; below 0 before its first. */
	private int onBelly = -1;

	public BodyTurn(AnimatedMob mob) {
		this.mob = mob;
	}

	/** Every tick, after it moved. */
	public void tick() {
		if (mob.getVehicle() instanceof AnimatedMob parent) {
			boolean belly = CarriedYoung.onBelly(parent);
			onBelly = onBelly < 0 ? belly ? ROUND : 0 : Mth.clamp(onBelly + (belly ? 1 : -1), 0, ROUND);
		} else {
			onBelly = -1;
		}
		Surface surface = mob.surface();
		Place now = new Place(surface, surface == null ? 0 : Mth.floor(mob.position().get(surface.towards().getAxis())));
		age++;
		if (now.equals(place) || corner != null && age < ticks && Objects.equals(surface, place.surface)) {
			// Its feet pass through other blocks on their way round a corner.
			place = now;
			return;
		}
		if (place == null) {
			ticks = 0;
		} else {
			eases = place.surface == null || age < ticks;
			from = at(place.surface, mob.getPosition(0), mob.yBodyRotO, 0);
			ticks = ticks(mob, place.surface, surface, mob.climbSpeed());
			corner = place.surface != null && surface != null && isCorner(place.surface, surface)
					? corner(place.surface, surface) : null;
		}
		place = now;
		age = 0;
	}

	/** Client: blocks its drawn body goes on along the bark in this tick, NaN while it does not go round a corner. */
	float cornering() {
		return corner == null || age >= ticks ? Float.NaN : mob.bodyLength() / ticks;
	}

	/**
	 * Ticks of the turn between two surfaces: the way it climbs while its body swings round is about its own length.
	 *
	 * @param speed blocks per second it climbs at
	 */
	static int ticks(AnimatedMob mob, @Nullable Surface before, @Nullable Surface after, float speed) {
		boolean corner = before != null && after != null && isCorner(before, after);
		return Mth.clamp(Math.round(mob.bodyLength() / speed * (float) AnimatedMob.TICKS_PER_SECOND),
				SHORTEST, corner ? CORNER : LONGEST);
	}

	/** Whether it goes straight on from one face to the other, over their common edge. */
	private static boolean isCorner(Surface before, Surface after) {
		return outer(before, after) || before.heading() == after.towards() && after.heading() == before.out();
	}

	private static boolean outer(Surface before, Surface after) {
		return before.heading() == after.out() && after.heading() == before.towards();
	}

	/**
	 * The corner before the front of its body, which is at the edge as the turn begins. It is past an outer one where a
	 * wall is lower or a top narrower than its body is long: the edge is where the last block ends that holds it.
	 */
	private Corner corner(Surface before, Surface after) {
		Vec3 ground = before.ground(mob.getPosition(0), mob.bodyLength(), mob.getBbWidth());
		Direction.Axis axis = before.heading().getAxis();
		Vec3 ahead = before.heading().getUnitVec3();
		double edge = Math.round(ground.add(ahead.scale(mob.bodyLength() / 2)).get(axis));
		boolean outer = outer(before, after);
		if (outer) {
			Vec3 into = before.towards().getUnitVec3().subtract(ahead).scale(0.5);
			for (int back = 0; back <= mob.bodyLength(); back++) {
				Vec3 at = ground.with(axis, edge).subtract(ahead.scale(back));
				if (TreeClimb.carries(mob.level(), BlockPos.containing(at.add(into)))) {
					return new Corner(before, at, mob.bodyLength(), grip());
				}
			}
		}
		return new Corner(before, ground.with(axis, edge), mob.bodyLength(), outer ? grip() : null);
	}

	private Grip grip() {
		return Objects.requireNonNull(mob.shape().grip(), () -> mob.getType() + " climbs but its shape has no grip")
				.scaled(mob.bodyScale());
	}

	/** This frame's turn; null on its own feet. */
	public @Nullable Turn at(float partialTick) {
		if (mob.getVehicle() instanceof AnimatedMob parent) {
			return onBack(parent, partialTick);
		}
		FlightPose flight = mob.flightPose(partialTick);
		if (flight != null) {
			return inFlight(flight);
		}
		if (place == null || place.surface == null && age >= ticks) {
			return null;
		}
		return at(place.surface, mob.getPosition(partialTick), Mth.rotLerp(partialTick, mob.yBodyRotO, mob.yBodyRot),
				partialTick);
	}

	private Turn at(@Nullable Surface surface, Vec3 feet, float yaw, float partialTick) {
		Turn to = surface == null
				? new Turn(new Quaternionf().rotationY((180.0F - yaw) * Mth.DEG_TO_RAD), Vec3.ZERO, 0)
				: new Turn(surface.turn(), surface.ground(feet, mob.bodyLength(), mob.getBbWidth()).subtract(feet), 1);
		float done = ticks == 0 ? 1 : Math.min(1, (age + partialTick) / ticks);
		if (done == 1) {
			return to;
		}
		if (corner != null && surface != null) {
			Turn round = corner.at(surface, feet.add(to.offset), feet, done);
			return eases ? between(from, round, Math.min(1, done / INTO_CORNER)) : round;
		}
		return between(from, to, done);
	}

	private static Turn between(Turn from, Turn to, float done) {
		float eased = Mth.smoothstep(done);
		return new Turn(from.rotation.slerp(to.rotation, eased, new Quaternionf()), from.offset.lerp(to.offset, eased),
				Mth.lerp(eased, from.share, to.share), Mth.lerp(eased, from.front, to.front), Mth.lerp(eased, from.hind, to.hind));
	}

	/** Along its flight, about the middle of its body; on its feet again it straightens up. */
	private Turn inFlight(FlightPose flight) {
		Quaternionf rotation = new Quaternionf().rotationY((float) (Math.PI - flight.heading()))
				.rotateX((float) (flight.pitch() * flight.share()))
				.rotateZ((float) (-flight.bank() * flight.share()));
		Vector3f middle = new Vector3f(0, mob.getBbHeight() / 2, 0);
		Vector3f turned = rotation.transform(new Vector3f(middle));
		return new Turn(rotation, new Vec3(middle.sub(turned)), 0);
	}

	/**
	 * One carried lies on its parent's back however that is turned, as high over its ground as its seat is on its feet.
	 * As that hangs, it goes round its flank onto the belly and lies there upright, under the branch.
	 */
	private @Nullable Turn onBack(AnimatedMob parent, float partialTick) {
		Turn turn = parent.bodyTurn().at(partialTick);
		if (turn == null) {
			return null;
		}
		Vec3 seat = mob.getPosition(partialTick).subtract(parent.getPosition(partialTick));
		boolean belly = CarriedYoung.onBelly(parent);
		float step = onBelly < 0 ? 0 : belly ? partialTick : -partialTick;
		float round = Mth.smoothstep(Mth.clamp((Math.max(onBelly, 0) + step) / ROUND, 0, 1));
		double young = mob.getBbHeight(), height = parent.getBbHeight();
		double below = Mth.lerp(round, CarriedYoung.back(height, young), 1 - CarriedYoung.belly(height, young));
		Vector3f there = turn.rotation.transform(new Vector3f((float) (FLANK * Math.sin(round * Math.PI)), (float) below, 0));
		return new Turn(turn.rotation.rotateZ(round * Mth.PI, new Quaternionf()),
				turn.offset.add(new Vec3(there)).subtract(seat), turn.share);
	}
}
