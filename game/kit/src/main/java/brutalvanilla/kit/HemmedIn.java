package brutalvanilla.kit;

import java.util.function.BooleanSupplier;
import net.minecraft.world.phys.Vec3;

/**
 * Whether a bird is hemmed in: it flies about in one small place, as under closed crowns or in a cave, with no way out of
 * it that is as wide as its wings. It comes down then, and stays on its feet until there is room again.
 */
final class HemmedIn {
	/** Seconds after which it is hemmed in if it got no farther than this share of what it flies in them (estimates). */
	private static final int FLIES_ABOUT = 10;
	private static final double GETS_ON = 1 / 3.0;
	/** Blocks it walks off before it tries its wings again (estimate). */
	private static final double WALKS_OFF = 16;
	/** Ticks after which it tries its wings again wherever it is (estimate), and those between two looks for a way out. */
	private static final int TRIES_AGAIN = 120 * Wings.SECOND, LOOKS = 10;

	private final AnimatedMob mob;
	private Vec3 from = Vec3.ZERO;
	private int since, flew, looked;
	private boolean in;

	HemmedIn(AnimatedMob mob) {
		this.mob = mob;
	}

	/** At its leap, or where it gets on. */
	void anew() {
		from = mob.position();
		since = mob.tickCount;
		in = false;
	}

	/**
	 * Each tick on the wing.
	 *
	 * @param cruise blocks per second it flies at
	 * @param out    whether a way leads out from here, asked now and then only
	 */
	void flies(double cruise, BooleanSupplier out) {
		flew = mob.tickCount;
		if (in) {
			from = mob.position();
			if (looks() && out.getAsBoolean()) {
				anew();
			}
		} else if (!from.closerThan(mob.position(), GETS_ON * cruise * FLIES_ABOUT)) {
			anew();
		} else if (flew - since >= FLIES_ABOUT * Wings.SECOND && looks()) {
			in = !out.getAsBoolean();
		}
	}

	/** On its feet: until it finds a way out, has walked off or has waited long enough. */
	void stands(BooleanSupplier out) {
		in &= from.closerThan(mob.position(), WALKS_OFF) && mob.tickCount - flew < TRIES_AGAIN
				&& !(looks() && out.getAsBoolean());
	}

	boolean is() {
		return in;
	}

	/** Where it came down as it did not get out. */
	Vec3 where() {
		return from;
	}

	private boolean looks() {
		if (mob.tickCount - looked < LOOKS) {
			return false;
		}
		looked = mob.tickCount;
		return true;
	}
}
