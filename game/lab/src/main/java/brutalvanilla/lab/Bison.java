package brutalvanilla.lab;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.gen.BisonPlay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * The bison as a test subject for the game kit: its generated play data and nothing else. It has no goals and no
 * behaviour; the {@code /lab} command and the tests drive it. The marks its actions pass are logged.
 */
public final class Bison extends AnimatedMob {
	private static final double MOVEMENT_SPEED = 0.2;

	public Bison(EntityType<? extends Bison> type, Level level) {
		super(type, level, BisonPlay.RIG);
		onMark((action, mark) -> LabMod.LOGGER.info("Bison {}: mark {} of {}", getId(), mark, action.name()));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED);
	}
}
