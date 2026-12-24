package brutalvanilla.flight;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.anim.GaitSource;
import java.util.Arrays;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Weighs a flier's gaits and trims from its {@link FlightPose}. The gaits are full poses or loops from the same rest,
 * found by their names, and their weights sum to 1:
 * <ul>
 * <li>{@code glide}, wings held; {@code fly}, wings beating: the one against the other gives the depth of the beat;
 * <li>{@code brake}, wings and tail thrown open and beating against the way it flies, by the flare;
 * <li>{@code dive}, wings folded, by the tuck.
 * </ul>
 * One loop of {@code fly} and of {@code brake} is one beat, and both share its phase. A bird without one of the others
 * plays {@code fly} for it. The trims are offsets laid on top, each weighed by one value ({@link #TRIMS}); a bird has
 * those it needs.
 */
public final class FlightGaits implements GaitSource {
	private static final String GLIDE = "glide", FLY = "fly", BRAKE = "brake", DIVE = "dive";

	/** A trim's clip and what weighs it, 0 to 1. */
	private record Trim(String clip, ToDoubleFunction<FlightPose> weight) {}

	/** Turning at this rate, a turn's trim is at its full weight. */
	private static final double FULL_TURN = Math.toRadians(80);
	/** Leaning this far to one side as it stalls, it drops that wing alone. */
	private static final double LEANING = Math.toRadians(8);

	private static final List<Trim> TRIMS = List.of(
			new Trim("trim_turn_right", pose -> pose.turnRate() / FULL_TURN),
			new Trim("trim_turn_left", pose -> -pose.turnRate() / FULL_TURN),
			new Trim("trim_stall_right", pose -> pose.stall() * rightShare(pose)),
			new Trim("trim_stall_left", pose -> pose.stall() * (1 - rightShare(pose))),
			new Trim("trim_strain", FlightPose::strain),
			new Trim("trim_flare", FlightPose::flare),
			new Trim("trim_push", FlightPose::push));

	private final AnimRig rig;
	private final int glide;
	private final int fly;
	private final int brake;
	private final int dive;
	/** Per trim its clip, -1 where the bird has none. */
	private final int[] trims;
	private final float[] weights;
	private double beatPhase;
	private double now;

	/** @param rig a rig with a {@code fly} */
	public FlightGaits(AnimRig rig) {
		this.rig = rig;
		fly = rig.indexOf(rig.clip(FLY));
		glide = gait(GLIDE);
		brake = gait(BRAKE);
		dive = gait(DIVE);
		trims = TRIMS.stream().mapToInt(trim -> find(trim.clip, -1)).toArray();
		weights = new float[rig.clips().size()];
	}

	private int gait(String name) {
		return find(name, fly);
	}

	private int find(String name, int without) {
		for (int c = 0; c < rig.clips().size(); c++) {
			if (rig.clips().get(c).name().equals(name)) {
				return c;
			}
		}
		return without;
	}

	/** Takes up how the bird holds itself in the next frame. */
	public void show(FlightPose pose) {
		beatPhase = pose.beatPhase();
		Arrays.fill(weights, 0);
		double left = 1 - pose.tuck();
		weights[dive] += (float) pose.tuck();
		weights[brake] += (float) (left * pose.flare());
		left *= 1 - pose.flare();
		weights[fly] += (float) (left * pose.beatDepth());
		weights[glide] += (float) (left * (1 - pose.beatDepth()));
		for (int t = 0; t < trims.length; t++) {
			if (trims[t] >= 0) {
				weights[trims[t]] = (float) Math.clamp(TRIMS.get(t).weight.applyAsDouble(pose), 0, 1);
			}
		}
	}

	private static double rightShare(FlightPose pose) {
		return Math.clamp(0.5 + pose.bank() / (2 * LEANING), 0, 1);
	}

	@Override
	public void advance(double now, float dt, double distance, float speed) {
		this.now = now;
	}

	@Override
	public float weight(int clip) {
		return weights[clip];
	}

	@Override
	public float time(int clip) {
		Clip gait = rig.clips().get(clip);
		return (float) (clip == fly || clip == brake ? beatPhase * gait.length() : now % gait.length());
	}
}
