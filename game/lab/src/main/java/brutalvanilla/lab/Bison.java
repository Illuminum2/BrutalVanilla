package brutalvanilla.lab;

import brutalvanilla.kit.BodyShape;
import brutalvanilla.lab.gen.BisonPlan;
import brutalvanilla.lab.gen.BisonPlay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** The reference grazer. Starts under manual control, so the kit's tests can work one clip at a time. */
public final class Bison extends LabAnimal {
	private static final double MOVEMENT_SPEED = 0.2;
	/** The hit shape, from the card's size and hit parts and the actions' heights. */
	public static final BodyShape SHAPE = BodyShape.of(BisonPlay.SIZE, BisonPlay.HIT, BisonPlay.CLIPS);

	public Bison(EntityType<? extends Bison> type, Level level) {
		super(type, level, BisonPlay.RIG, SHAPE, LabRoutines.ground(BisonPlan.PLAN));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.ATTACK_DAMAGE, 6.0)
				.add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED);
	}
}
