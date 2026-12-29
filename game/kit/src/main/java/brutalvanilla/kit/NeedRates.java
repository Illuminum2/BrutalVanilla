package brutalvanilla.kit;

/** How fast an animal gets hungry and tired: the ticks each takes from nothing to full. */
public record NeedRates(int hungerTicks, int tiredTicks) {
	/** The lab's, provisional: a minute to work up an appetite, half a day to tire. */
	public static final NeedRates LAB = new NeedRates(60 * 20, 600 * 20);

	public NeedRates {
		if (hungerTicks <= 0 || tiredTicks <= 0) {
			throw new IllegalArgumentException("need rates: " + hungerTicks + " and " + tiredTicks + " ticks, expected above 0");
		}
	}

	double hungerPerTick() {
		return 1.0 / hungerTicks;
	}

	double tiredPerTick() {
		return 1.0 / tiredTicks;
	}
}
