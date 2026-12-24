package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Recovery;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * A hit on a resting animal that has no {@link GroundRoutine} (#448): it wakes it, and keeps it from resting again until
 * no threat was sensed for its plan's {@link Recovery}, by the ground routine's rule (the owner on #385). Its attacker
 * counts as a threat, whatever it is, unless of its own kind. It may do anything else meanwhile. An animal that
 * {@link #watch}es keeps from resting the same way while it is awake and senses a threat, hit or not (the sloth's alert,
 * #385).
 * shortcut: the ground routine still has its own copy of this rule; it can take this one once its file is free.
 */
final class HitRecovery {
	private static final int SECOND = 20;
	private final AnimatedMob mob;
	private final @Nullable Recovery plan;
	/** Null for one no food in a player's hand draws. */
	@Nullable Tempt tempt;
	/** Set for a swimmer: a hunter that could take it counts by its hunt alone, as on the ground. */
	boolean huntersByDeed;
	/** Hits before this tick do not wake it: when it lay down, or the hit after the one that woke it. */
	private int from;
	private boolean recovering;
	/** Whether a hit started the wait, not a threat it sensed awake. */
	private boolean hit;
	private @Nullable LivingEntity attacker;
	private int sinceThreat;

	/** @param plan its alert's distance and {@code threat_gone}; with none a hit only wakes it */
	HitRecovery(AnimatedMob mob, @Nullable Recovery plan) {
		this.mob = mob;
		this.plan = plan;
	}

	void liesDown() {
		from = mob.tickCount;
	}

	/** While it rests: what woke it, once for each hit since it lay down, else null. */
	@Nullable String woken() {
		LivingEntity by = mob.getLastHurtByMob();
		int at = mob.getLastHurtByMobTimestamp();
		if (by == null || at < from) {
			return null;
		}
		from = at + 1;
		if (plan != null) {
			recovering = true;
			hit = true;
			attacker = GroundRoutine.keepsUp(mob);
			sinceThreat = 0;
		}
		return "woken: hit by " + EntityType.getKey(by.getType()).getPath();
	}

	/** Every tick: counts the time since it last sensed a threat, and ends the recovery after its {@code threat_gone}. */
	void tick() {
		if (!recovering) {
			return;
		}
		sinceThreat++;
		if (mob.thinks() && (senses(attacker) || threatNear())) {
			sinceThreat = 0;
		}
		if (plan.over(sinceThreat)) {
			recovering = false;
			attacker = null;
		}
	}

	/**
	 * One look while awake: a threat it senses within its alert's distance keeps it from resting until none was sensed for
	 * its {@code threat_gone}, as after a hit. It does nothing else about it.
	 */
	void watch() {
		if (plan == null || recovering || !threatNear()) {
			return;
		}
		recovering = true;
		hit = false;
		sinceThreat = 0;
	}

	/** Why it may not rest now, null where it may. */
	@Nullable String noRest() {
		return !recovering ? null
				: (hit ? "a hit woke it" : "a threat near") + ", until no threat for " + plan.goneTicks() / SECOND + " s";
	}

	private boolean threatNear() {
		return mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(plan.within()),
				this::isThreat).stream().anyMatch(this::senses);
	}

	private boolean senses(@Nullable LivingEntity other) {
		return other != null && other.isAlive() && mob.distanceTo(other) <= plan.within() && mob.hasLineOfSight(other);
	}

	/**
	 * What a swimmer or flier fears: a player who can be hurt, another type in the tag, or a hunter that charges. With
	 * {@link #huntersByDeed}, a hunter that could take it is not feared for its type.
	 */
	boolean isThreat(LivingEntity other) {
		return other != mob && (GroundRoutine.charges(other, mob) || (other instanceof Player player
				? !player.isCreative() && !player.isSpectator() && (tempt == null || !tempt.offers(player)) : GroundRoutine.fears(mob, other) && !(huntersByDeed && GroundRoutine.hunts(other, mob))));
	}
}
