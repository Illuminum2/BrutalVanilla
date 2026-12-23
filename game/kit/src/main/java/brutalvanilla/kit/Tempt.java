package brutalvanilla.kit;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Its following of a player who holds its food ({@code [owner] tempt}, #385), as vanilla's TemptGoal. */
final class Tempt {
	/** Vanilla's default tempt range; the blocks short of the player at which it stops are provisional. */
	private static final double RANGE = 10, STOP = 2.5;
	private final AnimatedMob mob;
	private final List<String> items;
	private @Nullable Player player;

	Tempt(AnimatedMob mob, List<String> items) {
		this.mob = mob;
		this.items = items;
	}

	/** Whether this player, however far off, holds its food and has not just hit it. */
	boolean offers(Player other) {
		return other.isAlive() && !other.isSpectator() && other != mob.getLastHurtByMob()
				&& (food(other.getMainHandItem()) || food(other.getOffhandItem()));
	}

	private boolean food(ItemStack stack) {
		return !stack.isEmpty() && items.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
	}

	/** Every tick it may follow: looks for whom when it thinks, and true while there is one. */
	boolean look(Predicate<Player> offers) {
		if (mob.thinks()) {
			Player nearest = null;
			for (Player other : mob.level().players()) {
				if (mob.distanceTo(other) <= (nearest == null ? RANGE : mob.distanceTo(nearest)) && offers.test(other)
						&& mob.hasLineOfSight(other)) {
					nearest = other;
				}
			}
			if (nearest == null && player != null) {
				mob.getNavigation().stop();
			}
			player = nearest;
		}
		return player != null;
	}

	/** Every tick it is free to move: its eyes on the player, walking up to them at this speed. */
	void follow(float speed) {
		// The look control forgets its target after a tick or two.
		mob.getLookControl().setLookAt(player);
		if (near()) {
			mob.getNavigation().stop();
		} else if (mob.thinks()) {
			mob.getNavigation().moveTo(player, mob.speedModifier(speed));
		}
	}

	/** Whether it is as close as it comes. */
	boolean near() {
		return mob.distanceTo(player) <= STOP;
	}

	@Nullable Player player() {
		return player;
	}

	boolean on() {
		return player != null;
	}

	/** Something else has the animal. */
	void drop() {
		player = null;
	}
}
