package brutalvanilla.kit;

import java.util.function.BooleanSupplier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * A hunter's hit on its prey, still vanilla's melee hit, for a game whose animals call it from their
 * {@link AnimatedMob#doHurtTarget}. It takes a {@link #share} of the prey's full health and lames what survives it: by
 * its mass alone a lion would need five hits on a zebra that outruns it. The hit of a full stoop on prey that is not too
 * heavy for it ({@link AnimatedMob#strikesDown}) takes all of it. A player takes no more than the ordinary hit.
 */
public final class Bite {
	private static final Identifier ID = Identifier.fromNamespaceAndPath("brutalvanilla-kit", "bite");
	/** What a bite takes of prey up to so many times the hunter's mass, and of prey from so many times on. */
	private static final double SHARE = 0.5, LEAST = 0.1;
	/** A wolf on a stag is 4.75 times, on a moose 11 times. */
	private static final double LIGHT = 5, HEAVY = 10;
	private static final int LAME_TICKS = 100;

	private Bite() {
	}

	/** The share of its prey's full health that a hunter's bite takes: less, the heavier the prey is for it. */
	public static double share(double hunterMass, double preyMass) {
		double part = Math.clamp(Math.log(preyMass / hunterMass / LIGHT) / Math.log(HEAVY / LIGHT), 0, 1);
		return SHARE * Math.pow(LEAST / SHARE, part);
	}

	/** Lands {@code hit}, the hunter's ordinary attack, as a bite; true if it hurt. */
	public static boolean land(AnimatedMob hunter, LivingEntity prey, BooleanSupplier hit) {
		if (prey instanceof Player) {
			return hit.getAsBoolean();
		}
		AttributeInstance damage = hunter.getAttribute(Attributes.ATTACK_DAMAGE);
		double share = hunter.strikesDown() ? 1
				: share(GroundRoutine.mass(hunter), GroundRoutine.mass(prey));
		double more = Math.max(0, share * prey.getMaxHealth() - damage.getValue());
		damage.addTransientModifier(new AttributeModifier(ID, more, AttributeModifier.Operation.ADD_VALUE));
		boolean hurt = hit.getAsBoolean();
		damage.removeModifier(ID);
		if (hurt && prey.isAlive()) {
			prey.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, LAME_TICKS, 0, false, false), hunter);
		}
		return hurt;
	}
}
