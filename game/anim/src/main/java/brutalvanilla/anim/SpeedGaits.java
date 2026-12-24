package brutalvanilla.anim;

import java.util.Arrays;

/**
 * Gaits by speed, for walking and swimming. One gait is chosen by speed bands with hysteresis
 * ({@link AnimPlayer#GAIT_HYSTERESIS}); every gait has its own share, moving towards 1 for the chosen one and 0 for the
 * others over {@link AnimPlayer#GAIT_FADE}. The shares are normalised to the moving weight, which rises with speed and is
 * full from {@link AnimPlayer#MOVING_FULL} of the slowest gait's speed. Timed gaits follow the clock; strided gaits share
 * a phase advanced by distance over the mean of the playing gaits' strides, so crossfading legs stay in step.
 */
final class SpeedGaits implements GaitSource {
	private final AnimRig rig;
	/** The rig whose gaits it moves in now: {@link #rig}, or that of another way of moving. */
	private AnimRig mode;
	/** Position in the {@link #mode}'s {@link AnimRig#gaits()} of the chosen gait; -1 before its first frame. */
	private int gait = -1;
	/** Per clip, a gait's share before normalising (0 to 1). */
	private final float[] shares;
	/** Per clip, a gait's weight this frame at full speed, and at the speed it has. */
	private final float[] fullWeights, weights;
	/** Shared phase of the strided gaits, 0 to 1. */
	private double phase;
	private double lastDistance = Double.NaN;
	private double now;

	SpeedGaits(AnimRig rig) {
		this.rig = rig;
		mode = rig;
		shares = new float[rig.clips().size()];
		fullWeights = new float[rig.clips().size()];
		weights = new float[rig.clips().size()];
	}

	/** From the next frame the gaits of {@code mode} take over, as one gait from another. */
	void moveBy(AnimRig mode) {
		if (mode == this.mode) {
			return;
		}
		if (!mode.clips().equals(rig.clips())) {
			throw new IllegalArgumentException("a way of moving has the clips of its rig");
		}
		this.mode = mode;
		gait = -1;
	}

	@Override
	public void advance(double now, float dt, double distance, float speed) {
		this.now = now;
		if (mode.gaits().length == 0) {
			Arrays.fill(fullWeights, 0);
			Arrays.fill(weights, 0);
			return;
		}
		chooseGait(speed);
		int chosen = mode.gaits()[gait];

		float sum = 0;
		float strides = 0;
		float distanceShare = 0;
		for (int c = 0; c < shares.length; c++) {
			float target = c == chosen ? 1.0F : 0.0F;
			shares[c] = dt / AnimPlayer.GAIT_FADE >= 1 ? target : shares[c]
					+ Math.clamp(target - shares[c], -dt / AnimPlayer.GAIT_FADE, dt / AnimPlayer.GAIT_FADE);
			sum += shares[c];
			float stride = rig.clips().get(c).stride();
			if (!Float.isNaN(stride)) {
				strides += shares[c] * stride;
				distanceShare += shares[c];
			}
		}

		float stride = distanceShare > 0 ? strides / distanceShare : 1;
		phase = Double.isNaN(lastDistance) ? distance / stride : phase + (distance - lastDistance) / stride;
		phase -= Math.floor(phase);
		lastDistance = distance;

		float moving = Math.clamp(speed / (AnimPlayer.MOVING_FULL * naturalSpeed(0)), 0.0F, 1.0F);
		for (int c = 0; c < shares.length; c++) {
			fullWeights[c] = shares[c] / sum;
			weights[c] = moving * shares[c] / sum;
		}
	}

	/** Weight of a gait whatever the speed. */
	float fullWeight(int clip) {
		return fullWeights[clip];
	}

	@Override
	public float weight(int clip) {
		return weights[clip];
	}

	@Override
	public float time(int clip) {
		Clip gait = rig.clips().get(clip);
		return (float) (Float.isNaN(gait.stride()) ? now % gait.length() : phase * gait.length());
	}

	/** The gait for this speed: its band on the first frame, then shifting with the hysteresis. */
	private void chooseGait(float speed) {
		int gaits = mode.gaits().length;
		if (gait < 0) {
			gait = mode.gaitBand(speed);
		} else {
			while (gait + 1 < gaits && speed > mode.meanSpeed(gait) * AnimPlayer.GAIT_HYSTERESIS) {
				gait++;
			}
			while (gait > 0 && speed < mode.meanSpeed(gait - 1) / AnimPlayer.GAIT_HYSTERESIS) {
				gait--;
			}
		}
	}

	private float naturalSpeed(int g) {
		return mode.gaitSpeed(mode.clips().get(mode.gaits()[g]));
	}
}
