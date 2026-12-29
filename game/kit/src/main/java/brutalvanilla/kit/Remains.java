package brutalvanilla.kit;

import brutalvanilla.kit.PredatorFeedDriver.Seen;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one hunter's hold on the {@link Carcass} of its kill. The kill itself stays the driver's {@link Seen}: this
 * says where it lies while its body falls or is pushed, and shows on the body what the hunter does with the kill. A kill
 * whose carcass is gone, or never was, stays where the driver has it.
 */
final class Remains {
	private static final int SECOND = 20;
	/** Blocks round a saved kill in which its carcass is looked for, and round prey a mate killed. */
	private static final double FIND = 4;
	/** Provisional: blocks from its kill beyond which a hunter that left it no longer keeps it. */
	private static final double KEEPS = 64;

	private final AnimatedMob mob;
	/** The carcass, or the body of a player, which stays the game's. */
	private @Nullable Entity body;
	private int nextFind;

	Remains(AnimatedMob mob) {
		this.mob = mob;
	}

	/**
	 * Holds on to prey that it or one of its group has just killed, and returns what lies there; null when something else
	 * ended that prey.
	 */
	@Nullable Entity take(LivingEntity prey) {
		if (prey instanceof Player) {
			return prey.isAlive() || prey.isRemoved() ? null : take((Entity) prey);
		}
		Carcass carcass = Carcass.near(mob.level(), prey.position(), FIND, c -> c.was(prey));
		return carcass == null ? null : take((Entity) carcass);
	}

	/** Holds on to the nearest carcass within these blocks that passes and is the kill of others of its species; null with none. */
	@Nullable Entity shares(double within, Predicate<Carcass> which) {
		Carcass carcass = Carcass.near(mob.level(), mob.position(), within, c -> c.isKillOf(mob.getType()) && which.test(c));
		return carcass == null ? null : take((Entity) carcass);
	}

	/** Whether its hunter is of this species. */
	boolean isOf(EntityType<?> species) {
		return mob.getType() == species;
	}

	/** The carcass of another's kill it came to. */
	void drawnTo(int id) {
		forget();
		if (mob.level().getEntity(id) instanceof Carcass carcass) {
			take(carcass);
		}
	}

	private Entity take(Entity taken) {
		body = taken;
		if (taken instanceof Carcass carcass) {
			carcass.keep(this);
		}
		return taken;
	}

	/** What lies at its kill, looked for there once a second while it has none; null with none. */
	@Nullable Entity lying(Vec3 kill) {
		if (body != null && body.isRemoved()) {
			body = null;
		}
		if (body == null && mob.tickCount >= nextFind) {
			nextFind = mob.tickCount + SECOND;
			Carcass found = Carcass.near(mob.level(), kill, FIND, c -> c.holder() == null);
			if (found != null) {
				take(found);
			}
		}
		return body;
	}

	/**
	 * Its kill where it lies now, read each tick it is at it.
	 *
	 * @param eating whether a meal is under way, which goes by the id the kill has
	 */
	Seen lying(Seen kill, boolean eating, Function<Entity, String> zone) {
		Entity lies = lying(at(kill));
		int id = lies == null || eating ? kill.id() : lies.getId();
		if (lies == null || held() || id == kill.id() && lies.position().equals(at(kill))) {
			return kill;
		}
		return new Seen(id, lies.getX(), lies.getY(), lies.getZ(), zone.apply(lies), kill.own(), kill.hunterAtIt());
	}

	private static Vec3 at(Seen kill) {
		return new Vec3(kill.x(), kill.y(), kill.z());
	}

	/** Whether its body is thrown up and has not landed. */
	boolean inAir() {
		return body != null && !body.onGround() && !body.isInWater() && !(body instanceof Carcass carcass && carcass.rests());
	}

	/** One tick of a meal, one of the {@code returns + 1} this kill is good for, of which it has eaten {@code meals}. */
	void eat(int meals, int returns, int ticksLeft) {
		if (body instanceof Carcass carcass) {
			carcass.eatenTo(Math.max(0, returns - meals) / (returns + 1.0), ticksLeft);
		}
	}

	/** It takes its kill along under its feet as it skids. */
	void drag() {
		if (body instanceof Carcass carcass) {
			carcass.dragTo(mob.position().add(mob.getDeltaMovement()));
		}
	}

	/** It has it in its jaws now. */
	void hold() {
		if (body instanceof Carcass carcass) {
			carcass.hold(mob);
		}
	}

	/** It lets go of what it has in its jaws. */
	void letGo() {
		if (held()) {
			((Carcass) body).letGo();
		}
	}

	private boolean held() {
		return body instanceof Carcass carcass && carcass.holder() == mob;
	}

	/** It has eaten the last of it. */
	void eatenUp() {
		if (body instanceof Carcass carcass) {
			carcass.finish();
		}
		forget();
	}

	/** It leaves it for good. */
	void forget() {
		letGo();
		body = null;
	}

	/** Whether it is at this carcass or may come back to it. */
	boolean keeps(Carcass carcass) {
		return body == carcass && mob.isAlive() && !mob.isRemoved() && mob.distanceTo(carcass) <= KEEPS;
	}
}
