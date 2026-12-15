package brutalvanilla.lab;

import brutalvanilla.kit.BodyShape;
import brutalvanilla.lab.gen.BisonPlan;
import brutalvanilla.lab.gen.BisonPlay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The reference grazer. Starts under manual control so the animation review can isolate a single clip.
 */
public final class Bison extends LabMob {
	/** The hit shape, from the card's size and hit parts and the actions' heights. */
	public static final BodyShape SHAPE = BodyShape.of(BisonPlay.SIZE, BisonPlay.HIT, BisonPlay.CLIPS);

	public Bison(EntityType<? extends Bison> type, Level level) {
		super(type, level, BisonPlay.RIG, SHAPE, BisonPlan.PLAN, BisonPlay.FORMAT);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return LabMob.createAttributes(40.0, 6.0);
	}
}
