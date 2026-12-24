package brutalvanilla.kit;

import brutalvanilla.flight.FlightPose;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Client: how one animal is drawn turned to the {@link Surface} that carries it. From one surface to the next, and from
 * and to its feet, it eases from the way it was just drawn; the first time it is seen it is there already.
 */
public final class BodyTurn {
	/**
	 * One frame's turn.
	 *
	 * @param rotation from a body that heads to -z with its back up
	 * @param offset   blocks from its feet to the middle of the ground under it
	 * @param share    0 on its feet, 1 on a surface
	 */
	public record Turn(Quaternionf rotation, Vec3 offset, float share) {
		/** A direction in the world as the body has it. */
		public Vec3 inBody(Vec3 direction) {
			Vector3f turned = rotation.conjugate(new Quaternionf()).transform(direction.toVector3f());
			return new Vec3(turned);
		}
	}

	/** Which surface it lies on: a face of a block, as a step to the next trunk is a new one. */
	private record Place(@Nullable Surface surface, int border) {
	}

	/** Ticks of the shortest and the longest turn. Provisional, by eye. */
	private static final int SHORTEST = 6, LONGEST = 20;
	private final AnimatedMob mob;
	private @Nullable Place place;
	private Turn from = new Turn(new Quaternionf(), Vec3.ZERO, 0);
	private int age;
	private int ticks;

	BodyTurn(AnimatedMob mob) {
		this.mob = mob;
	}

	/** Every tick, after it moved. */
	void tick() {
		Surface surface = mob.surface();
		Place now = new Place(surface, surface == null ? 0 : Mth.floor(mob.position().get(surface.towards().getAxis())));
		age++;
		if (now.equals(place)) {
			return;
		}
		if (place == null) {
			ticks = 0;
		} else {
			from = at(place.surface, mob.getPosition(0), mob.yBodyRotO, 0);
			// The way it climbs while its body swings round is about its own length.
			ticks = Mth.clamp(Math.round(mob.bodyLength() / mob.climbSpeed() * (float) AnimatedMob.TICKS_PER_SECOND),
					SHORTEST, LONGEST);
		}
		place = now;
		age = 0;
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
		float eased = Mth.smoothstep(done);
		return new Turn(from.rotation.slerp(to.rotation, eased, new Quaternionf()), from.offset.lerp(to.offset, eased),
				Mth.lerp(eased, from.share, to.share));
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

	/** One carried lies on its parent's back however that is turned, as high over its ground as its seat is on its feet. */
	private @Nullable Turn onBack(AnimatedMob parent, float partialTick) {
		Turn turn = parent.bodyTurn().at(partialTick);
		if (turn == null) {
			return null;
		}
		Vec3 seat = mob.getPosition(partialTick).subtract(parent.getPosition(partialTick));
		Vector3f back = turn.rotation.transform(new Vector3f(0, (float) seat.y, 0));
		return new Turn(turn.rotation, turn.offset.add(new Vec3(back)).subtract(seat), turn.share);
	}
}
