package brutalvanilla.anim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/**
 * The clips of one kind of mob and the model parts they name, numbered for the {@link AnimPlayer}: clips in the
 * order given, parts in order of first mention. {@link AnimFrame} entries refer to both by index, so the client bakes
 * its keyframes in the same order. Immutable; one per entity type.
 */
public final class AnimRig {
	/** Parts are kept as bits of a {@code long}. */
	public static final int MAX_PARTS = Long.SIZE;
	/** Clip lengths are compared within this, in seconds; the generator writes four decimals. */
	private static final float LENGTH_TOLERANCE = 1.0E-4F;

	private final List<Clip> clips;
	private final List<String> parts;
	private final int[][] clipParts;
	private final long[] claimMasks;
	private final int[] anchors;
	private final int[] gaits;
	private final int[] gestures;
	private final int[] ambients;

	private final Map<String, Float> targets;

	private AnimRig(List<Clip> clips, Map<String, Float> targets) {
		this.targets = Map.copyOf(targets);
		this.clips = List.copyOf(clips);
		parts = partsOf(clips);
		if (parts.size() > MAX_PARTS) {
			throw new IllegalArgumentException("a rig has at most " + MAX_PARTS + " parts, this one " + parts.size());
		}

		clipParts = new int[clips.size()][];
		claimMasks = new long[clips.size()];
		anchors = new int[clips.size()];
		List<Integer> gaitList = new ArrayList<>();
		List<Integer> gestureList = new ArrayList<>();
		List<Integer> ambientList = new ArrayList<>();
		for (int c = 0; c < clips.size(); c++) {
			Clip clip = clips.get(c);
			clipParts[c] = clip.parts().stream().mapToInt(parts::indexOf).sorted().toArray();
			claimMasks[c] = mask(clip.claims());
			anchors[c] = clip.anchor() == null ? -1 : parts.indexOf(clip.anchor());
			switch (clip.play()) {
				case GAIT -> {
					if (targets.isEmpty() || targets.containsKey(clip.name())) {
						gaitList.add(c);
					}
				}
				case GESTURE -> gestureList.add(c);
				case AMBIENT -> ambientList.add(c);
				case ACTION, TRIM -> {
				}
			}
		}

		gaitList.sort(Comparator.comparingDouble(c -> gaitSpeed(clips.get(c))));
		gaits = gaitList.stream().mapToInt(Integer::intValue).toArray();
		gestures = gestureList.stream().mapToInt(Integer::intValue).toArray();
		ambients = ambientList.stream().mapToInt(Integer::intValue).toArray();
	}

	/** A rig of these clips, with distinct names. */
	public static AnimRig of(List<Clip> clips) {
		if (clips.stream().map(Clip::name).distinct().count() != clips.size()) {
			throw new IllegalArgumentException("clip names must be distinct");
		}
		return new AnimRig(clips, Map.of());
	}

	/** Limit selection to one movement mode while retaining every keyframe index. */
	public AnimRig forGaits(Map<String, Float> speeds) {
		return new AnimRig(clips, speeds);
	}

	public float gaitSpeed(Clip clip) {
		return Float.isNaN(clip.stride()) ? targets.getOrDefault(clip.name(), 1.0F) : clip.naturalSpeed();
	}

	/** All clips, in index order. */
	public List<Clip> clips() {
		return clips;
	}

	/** All parts the clips name, in index order. */
	public List<String> parts() {
		return parts;
	}

	/** The clip of that name. */
	public Clip clip(String name) {
		for (Clip clip : clips) {
			if (clip.name().equals(name)) {
				return clip;
			}
		}
		throw new IllegalArgumentException("no clip " + name + " in this rig");
	}

	/** Index of a clip of this rig. */
	public int indexOf(Clip clip) {
		int index = clips.indexOf(clip);
		if (index < 0) {
			throw new IllegalArgumentException("clip " + clip.name() + " is not part of this rig");
		}
		return index;
	}

	/** Index of a part, -1 if no clip names it. */
	public int part(String name) {
		return parts.indexOf(name);
	}

	/** Whether the part at this index is one of a pair, as a leg, foot or fin is and a body or tail is not. */
	boolean paired(int part) {
		String name = parts.get(part);
		return name.endsWith("_left") || name.endsWith("_right");
	}

	/**
	 * The gait for a speed in blocks per second without hysteresis: the band boundary between two gaits is the
	 * geometric mean of their natural speeds. Null for a rig without gaits.
	 */
	public @Nullable Clip gaitFor(float speed) {
		return gaits.length == 0 ? null : clips.get(gaits[gaitBand(speed)]);
	}

	/** Position in {@link #gaits()} of the gait for a speed, without hysteresis. */
	int gaitBand(float speed) {
		int g = 0;
		while (g + 1 < gaits.length && speed > meanSpeed(g)) {
			g++;
		}
		return g;
	}

	/** Geometric mean of the natural speeds of gait {@code g} and the next one: their band boundary. */
	float meanSpeed(int g) {
		return (float) Math.sqrt(gaitSpeed(clips.get(gaits[g])) * gaitSpeed(clips.get(gaits[g + 1])));
	}

	/** Bit mask of the named parts that this rig knows; unknown parts are left out. */
	public long mask(Set<String> names) {
		long mask = 0;
		for (String name : names) {
			int p = part(name);
			if (p >= 0) {
				mask |= 1L << p;
			}
		}
		return mask;
	}

	/**
	 * Checks a clip's keyframes against its play data when the model is baked: the keyframes have the clip's length
	 * and key exactly its parts, and every part it names is in the model. So a clip changed in Blockbench without
	 * its play data fails at bake, not in play.
	 *
	 * @param clip the play data
	 * @param keyframeLength the keyframes' length in seconds
	 * @param keyed the parts the keyframes key
	 * @param model whether the model has a part of that name
	 */
	public static void checkKeyframes(Clip clip, float keyframeLength, Set<String> keyed, Predicate<String> model) {
		if (Math.abs(keyframeLength - clip.length()) > LENGTH_TOLERANCE) {
			throw new IllegalArgumentException("clip " + clip.name() + " is " + clip.length()
					+ " s in its play data but its keyframes are " + keyframeLength + " s");
		}
		if (!keyed.equals(clip.parts())) {
			throw new IllegalArgumentException("clip " + clip.name() + " has parts " + clip.parts()
					+ " in its play data but its keyframes key " + keyed);
		}
		for (Set<String> names : List.of(clip.parts(), clip.claims())) {
			for (String part : names) {
				if (!model.test(part)) {
					throw new IllegalArgumentException("clip " + clip.name() + " names missing part " + part);
				}
			}
		}
	}

	int[] clipParts(int clip) {
		return clipParts[clip];
	}

	long claimMask(int clip) {
		return claimMasks[clip];
	}

	int anchor(int clip) {
		return anchors[clip];
	}

	/** Gait clip indices, slowest first. */
	int[] gaits() {
		return gaits;
	}

	int[] gestures() {
		return gestures;
	}

	int[] ambients() {
		return ambients;
	}

	/** Every part the clips key or claim, in the order they first appear. */
	private static List<String> partsOf(List<Clip> clips) {
		Set<String> names = new LinkedHashSet<>();
		for (Clip clip : clips) {
			names.addAll(clip.parts());
			names.addAll(clip.claims());
		}
		return List.copyOf(names);
	}
}
