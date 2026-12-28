package brutalvanilla.kit;

import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** The strikes of one hunt that met an armoured animal's closed ball, after some of which its hunter leaves it. */
final class ShutOut {
	/** shortcut: provisional, no plan or source has a number. */
	private static final int TRIES = 3;

	private int strikes;

	void reset() {
		strikes = 0;
	}

	/** Its strike lands on the target now. */
	void strikes(LivingEntity target) {
		strikes = shuts(target) ? strikes + 1 : 0;
	}

	/** Why it gives up, null while it goes on. */
	@Nullable String refuses() {
		return strikes >= TRIES ? "cannot bite into its closed armour" : null;
	}

	static boolean shuts(LivingEntity target) {
		return target instanceof AnimatedMob animal && animal.isShut();
	}
}
