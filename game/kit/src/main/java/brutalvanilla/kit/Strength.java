package brutalvanilla.kit;

/**
 * An animal's health and attack by its mass, for a game that gives its animals no figures of their own: fitted to
 * vanilla's animals, so that they grow with the body.
 */
public final class Strength {
	private Strength() {
	}

	/** Its full health: a rabbit of 2 kg gets 5, a wolf of 40 kg 15, a bear of 250 kg 27 and an elephant 78. */
	public static double health(double kilograms) {
		return Math.max(2, Math.round(4.3 * Math.cbrt(kilograms)));
	}

	/** What its ordinary hit takes: the wolf's 4, the bear's 6 and the elephant's 14. */
	public static double attack(double kilograms) {
		return Math.max(1, Math.round(4 * Math.pow(kilograms / 40, 0.25)));
	}
}
