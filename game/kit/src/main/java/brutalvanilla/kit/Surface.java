package brutalvanilla.kit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * What carries an animal that holds on to something else than a floor: the face it is on and the way it heads along it.
 * It holds for any face of a block: {@link TreeClimb} uses the sides of trunks and leaves and the underside of branches.
 *
 * @param towards from the animal to the block it holds on to
 * @param heading where its head points, at right angles to {@code towards}
 */
public record Surface(Direction towards, Direction heading) {
	static final Codec<Surface> CODEC = RecordCodecBuilder.create(fields -> fields.group(
			Direction.CODEC.fieldOf("towards").forGetter(Surface::towards),
			Direction.CODEC.fieldOf("heading").forGetter(Surface::heading)).apply(fields, Surface::new));
	private static final int DIRECTIONS = Direction.values().length;

	/** For the network: 0 for none, on a floor or in the air. */
	static byte pack(@Nullable Surface surface) {
		return surface == null ? 0
				: (byte) (1 + surface.towards.get3DDataValue() * DIRECTIONS + surface.heading.get3DDataValue());
	}

	static @Nullable Surface unpack(byte packed) {
		return packed == 0 ? null : new Surface(Direction.from3DDataValue((packed - 1) / DIRECTIONS),
				Direction.from3DDataValue((packed - 1) % DIRECTIONS));
	}

	/** The way its back points, out from the face. */
	Direction out() {
		return towards.getOpposite();
	}

	/** How a body that heads to -z with its back up, as models do, is turned to lie on this face. */
	Quaternionf turn() {
		Vec3 up = out().getUnitVec3(), back = heading.getOpposite().getUnitVec3(), right = up.cross(back);
		return new Quaternionf().setFromNormalized(new Matrix3f(right.toVector3f(), up.toVector3f(), back.toVector3f()));
	}

	/**
	 * The middle of the body's ground on this face, for a mob with its feet here: on the block's border whatever the
	 * box's width, and on a wall as high as its hindmost or foremost end needs to stay above the feet.
	 *
	 * @param length the body's length
	 * @param width  the body's width
	 */
	Vec3 ground(Vec3 feet, double length, double width) {
		Direction.Axis axis = towards.getAxis();
		double border = Math.floor(feet.get(axis)) + (towards.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
		double height = axis.isVertical() ? 0 : (heading.getAxis().isVertical() ? length : width) / 2;
		return feet.add(0, height, 0).with(axis, border);
	}
}
