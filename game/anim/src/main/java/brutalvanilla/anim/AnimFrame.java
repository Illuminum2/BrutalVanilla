package brutalvanilla.anim;

import java.util.Arrays;

/**
 * One frame's output of the {@link AnimPlayer}: a list of (clip, part, time, weight, scale weight) entries, each one
 * weighted {@code KeyframeAnimation.apply} of that clip's keys on that part (its scale keys with the scale weight,
 * the rest with the weight), the frame's {@link #free} share of each part, and the {@link #driven} share for the
 * pose the model drives itself (head look, an ear lock). Fixed capacity and reused every frame, so building it
 * allocates nothing; entries beyond the capacity are dropped.
 */
public final class AnimFrame {
	private final int[] clips;
	private final int[] parts;
	private final long[] millis;
	private final float[] weights;
	private final float[] scaleWeights;
	private final float[] free = new float[AnimRig.MAX_PARTS];
	private final float[] driven = new float[AnimRig.MAX_PARTS];
	private int size;

	public AnimFrame(int capacity) {
		clips = new int[capacity];
		parts = new int[capacity];
		millis = new long[capacity];
		weights = new float[capacity];
		scaleWeights = new float[capacity];
	}

	void clear() {
		size = 0;
		Arrays.fill(free, 1.0F);
		Arrays.fill(driven, 1.0F);
	}

	/** Adds an entry with one weight for all its keys. */
	void add(int clip, int part, float seconds, float weight) {
		add(clip, part, seconds, weight, weight);
	}

	/** Adds an entry unless both its weights are 0 or less, or the frame is full. */
	void add(int clip, int part, float seconds, float weight, float scaleWeight) {
		if (weight <= 0 && scaleWeight <= 0 || size == clips.length) {
			return;
		}
		clips[size] = clip;
		parts[size] = part;
		millis[size] = (long) (seconds * 1000.0F);
		weights[size] = Math.clamp(weight, 0.0F, 1.0F);
		scaleWeights[size] = Math.clamp(scaleWeight, 0.0F, 1.0F);
		size++;
	}

	void setFree(int part, float value) {
		free[part] = value;
	}

	void setDriven(int part, float value) {
		driven[part] = value;
	}

	/** Makes this frame a copy of {@code other} (as far as it fits). */
	void copyFrom(AnimFrame other) {
		size = Math.min(other.size, clips.length);
		System.arraycopy(other.clips, 0, clips, 0, size);
		System.arraycopy(other.parts, 0, parts, 0, size);
		System.arraycopy(other.millis, 0, millis, 0, size);
		System.arraycopy(other.weights, 0, weights, 0, size);
		System.arraycopy(other.scaleWeights, 0, scaleWeights, 0, size);
		System.arraycopy(other.free, 0, free, 0, free.length);
		System.arraycopy(other.driven, 0, driven, 0, driven.length);
	}

	/** Entries this frame holds at most. */
	public int capacity() {
		return clips.length;
	}

	/** Number of entries, one {@code apply} call each. */
	public int size() {
		return size;
	}

	public int clip(int i) {
		return clips[i];
	}

	public int part(int i) {
		return parts[i];
	}

	public long millis(int i) {
		return millis[i];
	}

	public float weight(int i) {
		return weights[i];
	}

	/** Weight of entry {@code i}'s scale keys: an adder's follow its anchor alone. */
	public float scaleWeight(int i) {
		return scaleWeights[i];
	}

	/**
	 * Share of a part left to what claims nothing: {@code (1 - C) * (1 - A)} of the carrier's and the actions'
	 * claims. The model scales its own pose of the part (head look, an ear lock) by it. 1 for a part no clip names.
	 */
	public float free(int part) {
		return part < 0 ? 1.0F : free[part];
	}

	/**
	 * Share of a part left to what the game drives (head look, an ear lock): {@link #free} through an ease of
	 * {@link AnimPlayer#DRIVEN_EASE}, faded out after death. 1 for a part no clip names.
	 */
	public float driven(int part) {
		return part < 0 ? 1.0F : driven[part];
	}

	/** Summed weight of a clip's entries on a part, 0 if it has none. */
	public float weight(int clip, int part) {
		float sum = 0;
		for (int i = 0; i < size; i++) {
			if (clips[i] == clip && parts[i] == part) {
				sum += weights[i];
			}
		}
		return sum;
	}

	/** Largest weight of a clip's entries on any part, 0 if it has none. */
	public float weightOf(int clip) {
		float max = 0;
		for (int i = 0; i < size; i++) {
			if (clips[i] == clip) {
				max = Math.max(max, weights[i]);
			}
		}
		return max;
	}

	/** Time in ms of a clip's first entry, -1 if it has none. */
	public long millisOf(int clip) {
		for (int i = 0; i < size; i++) {
			if (clips[i] == clip) {
				return millis[i];
			}
		}
		return -1;
	}
}
