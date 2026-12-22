package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Recovery;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * A hit on a resting animal that has no {@link GroundRoutine} (#448): it wakes it, and keeps it from resting again until
 * no threat was sensed for its plan's {@link Recovery}, by the ground routine's rule (the owner on #385). Its attacker
 * counts as a threat, whatever it is. It may do anything else meanwhile.
 * shortcut: the ground routine still has its own copy of this rule; it can take this one once its file is free.
 */
final class HitRecovery {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	private final AnimatedMob mob;
	private final @Nullable Recovery plan;
	/** Hits before this tick do not wake it: when it lay down, or the hit after the one that woke it. */
	private int from;
	private boolean recovering;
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
			attacker = by;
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
		if (mob.tickCount % THINK == 0 && (senses(attacker) || mob.level().getEntitiesOfClass(LivingEntity.class,
				mob.getBoundingBox().inflate(plan.within()), this::isThreat).stream().anyMatch(this::senses))) {
			sinceThreat = 0;
		}
		if (plan.over(sinceThreat)) {
			recovering = false;
			attacker = null;
		}
	}

	/** Why it may not rest now, null where it may. */
	@Nullable String noRest() {
		return recovering ? "a hit woke it, until no threat for " + plan.goneTicks() / SECOND + " s" : null;
	}

	private boolean senses(@Nullable LivingEntity other) {
		return other != null && other.isAlive() && mob.distanceTo(other) <= plan.within() && mob.hasLineOfSight(other);
	}

	/** What a swimmer or flier fears: a player who can be hurt, a type in the ground routine's tag, or a hunter that charges. */
	boolean isThreat(LivingEntity other) {
		return other != mob && (GroundRoutine.charges(other, mob) || (other instanceof Player player
				? !player.isCreative() && !player.isSpectator() : other.typeHolder().is(GroundRoutine.THREATS)));
	}
}
