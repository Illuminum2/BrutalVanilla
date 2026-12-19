package brutalvanilla.objects;

import java.util.Arrays;

/** A growing set of packed positions ({@link Geometry#key}) without boxing: lookups dominate building an object. */
final class PositionSet {
	private static final int FIRST_CAPACITY = 1024;
	/** Fibonacci hashing: spreads neighbouring positions over the table. */
	private static final long SPREAD = 0x9E3779B97F4A7C15L;

	/** Each slot holds a position, or -1 (no packed position is negative) while free. */
	private long[] slots = empty(FIRST_CAPACITY);
	private int size;

	/** Adds a position; false if it was there. */
	boolean add(long position) {
		int slot = slot(position);
		if (slots[slot] == position) {
			return false;
		}
		slots[slot] = position;
		size++;
		if (size * 2 > slots.length) {
			grow();
		}
		return true;
	}

	boolean contains(long position) {
		return slots[slot(position)] == position;
	}

	/** The slot that holds the position, or the free one where it belongs. */
	private int slot(long position) {
		int mask = slots.length - 1;
		int slot = (int) (position * SPREAD >>> 32) & mask;
		while (slots[slot] != position && slots[slot] != -1) {
			slot = slot + 1 & mask;
		}
		return slot;
	}

	private void grow() {
		long[] old = slots;
		slots = empty(old.length * 2);
		for (long position : old) {
			if (position != -1) {
				slots[slot(position)] = position;
			}
		}
	}

	private static long[] empty(int capacity) {
		long[] slots = new long[capacity];
		Arrays.fill(slots, -1);
		return slots;
	}
}
