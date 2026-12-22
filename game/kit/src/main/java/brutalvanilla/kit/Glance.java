package brutalvanilla.kit;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * A swimmer's or flier's look at a noise that starts no alert ({@code look}, style/signals.toml), as the ground
 * routine's: its head turns to who made it for a moment, and it goes on with what it does (#385).
 */
final class Glance {
	/** As the ground routine's, provisional. */
	private static final int TICKS = 2 * 20;
	private final AnimatedMob mob;
	private @Nullable Entity at;
	private int until;

	Glance(AnimatedMob mob) {
		this.mob = mob;
	}

	/** @param prey whether its hunt takes the sender */
	void hear(String signal, Entity from, boolean prey) {
		if (from != mob && from instanceof LivingEntity sender && SignalDelivery.unalerted(signal, false,
				from.getType() == mob.getType(), sender.typeHolder().is(GroundRoutine.THREATS), prey)
				.equals(SignalDelivery.LOOK)) {
			at = from;
			until = mob.tickCount + TICKS;
		}
	}

	/** Whether its head is turned to a noise, so its way does not set it. */
	boolean on() {
		return at != null && at.isAlive() && mob.tickCount < until;
	}

	/** Every tick: the look control forgets its target after a tick or two. */
	void tick() {
		if (on()) {
			mob.getLookControl().setLookAt(at);
		}
	}

	/** A threat or a hunt has its head. */
	void stop() {
		at = null;
	}
}
