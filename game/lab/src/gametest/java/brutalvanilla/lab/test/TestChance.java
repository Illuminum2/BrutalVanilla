package brutalvanilla.lab.test;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.IntSupplier;
import net.minecraft.resources.Identifier;

/**
 * The chance a GameTest's code meets while it spawns its animals: the seeds of their own {@code random}, and their ids,
 * by whose remainder they think and look for ways on one tick or another. Both go by the test's name, so it runs the same
 * whichever tests run beside it; each repeat of {@code -PgtRepeat} gets others.
 */
public final class TestChance {
	/** Every period the kit and vanilla count an entity's id by divides it. */
	private static final int IDS = 100;
	private static final Map<Identifier, Integer> RUNS = new HashMap<>();
	/** Of the test whose code runs on this thread, null outside one. */
	private static final ThreadLocal<TestChance> RUNNING = new ThreadLocal<>();

	private final Random seeds;
	private int nextId;

	public TestChance(Identifier test) {
		seeds = new Random(31L * test.toString().hashCode() + RUNS.merge(test, 1, Integer::sum));
		nextId = seeds.nextInt(IDS);
	}

	public static TestChance running() {
		return RUNNING.get();
	}

	public void run(Runnable test) {
		RUNNING.set(this);
		try {
			test.run();
		} finally {
			RUNNING.remove();
		}
	}

	public long seed() {
		return seeds.nextLong();
	}

	/** The first of the server's free ids with the remainder that is this test's next. */
	public int id(IntSupplier free) {
		int id = free.getAsInt();
		while (id % IDS != nextId) {
			id = free.getAsInt();
		}
		nextId = (nextId + 1) % IDS;
		return id;
	}
}
