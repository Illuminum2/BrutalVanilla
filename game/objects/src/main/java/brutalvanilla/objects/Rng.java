package brutalvanilla.objects;

/**
 * Deterministic random numbers, the same on every JVM: SplitMix64 streams keyed by the seed, a stream name and
 * whole numbers (such as a tier and a bough). A keyed stream does not depend on what other streams drew, so a
 * bough's draws stay the same when the tree grows or loses a neighbour.
 */
public final class Rng {
	private static final long GAMMA = 0x9E3779B97F4A7C15L;

	private long state;

	private Rng(long state) {
		this.state = state;
	}

	/** The stream {@code name} of {@code seed}, refined by {@code keys}. */
	public static Rng of(long seed, String name, long... keys) {
		long state = mix(seed ^ hash(name));
		for (long key : keys) {
			state = mix((state + GAMMA) ^ mix(key + GAMMA));
		}
		return new Rng(state);
	}

	public long nextLong() {
		state += GAMMA;
		return mix(state);
	}

	/** A number in [0, 1). */
	public double nextDouble() {
		return (nextLong() >>> 11) * 0x1.0p-53;
	}

	/** A whole number in [{@code min}, {@code max}]. */
	public int range(int min, int max) {
		return min + (int) Long.remainderUnsigned(nextLong(), max - min + 1L);
	}

	public int range(IntRange range) {
		return range(range.min(), range.max());
	}

	/** A number in [{@code min}, {@code max}). */
	public double range(double min, double max) {
		return min + nextDouble() * (max - min);
	}

	public double range(Range range) {
		return range(range.min(), range.max());
	}

	public boolean chance(double probability) {
		return nextDouble() < probability;
	}

	private static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	/** FNV-1a over the name's UTF-16 units: fixed, unlike {@link String#hashCode} mixing in other runtimes. */
	private static long hash(String name) {
		long hash = 0xCBF29CE484222325L;
		for (int i = 0; i < name.length(); i++) {
			hash = (hash ^ name.charAt(i)) * 0x100000001B3L;
		}
		return hash;
	}
}
