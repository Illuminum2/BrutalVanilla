package brutalvanilla.kit;

/** Moves an animal's hunger and tiredness on by a tick, for every driver alike, and counts the sleep under way. */
final class NeedClock {
	private NeedRates rates = NeedRates.LAB;
	/** The sleep under way in ticks: its length and what it still had to go when last seen. 0 while awake. */
	private int length, left;

	void rates(NeedRates rates) {
		this.rates = rates;
	}

	double hungerPerTick() {
		return rates.hungerPerTick();
	}

	double hunger(double hunger) {
		return Math.min(1, hunger + rates.hungerPerTick());
	}

	/**
	 * Its tiredness a tick later. A sleep broken off takes off its share, once it is over: until then the sleeper is as
	 * tired as before, as its plan may let it sleep only while it is (#385).
	 *
	 * @param holdLeft ticks its sleep still has to go, while {@code asleep}
	 */
	double tired(double tired, boolean asleep, int holdLeft) {
		if (asleep) {
			if (holdLeft > left) {
				length = holdLeft;
			}
			left = holdLeft;
		} else if (length > 0) {
			tired *= left / (double) length;
			length = left = 0;
		}
		return Math.min(1, tired + rates.tiredPerTick());
	}
}
