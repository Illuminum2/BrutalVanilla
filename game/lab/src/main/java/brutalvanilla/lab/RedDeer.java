package brutalvanilla.lab;

import brutalvanilla.kit.BodyShape;
import brutalvanilla.lab.gen.RedDeerPlan;
import brutalvanilla.lab.gen.RedDeerPlay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The red deer, the fourth mob on the shared solitary ground routine: its plan supplies the wander, grass feed and
 * daytime rest templates and the lab supplies the generated play data and shape.
 */
public final class RedDeer extends LabMob {
	/** The hit shape, from the card's size and hit parts and the actions' heights. */
	public static final BodyShape SHAPE = BodyShape.of(RedDeerPlay.SIZE, RedDeerPlay.HIT, RedDeerPlay.CLIPS);

	public RedDeer(EntityType<? extends RedDeer> type, Level level) {
		super(type, level, RedDeerPlay.RIG, SHAPE, RedDeerPlan.PLAN, RedDeerPlay.FORMAT);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return LabMob.createAttributes(20.0, 2.0);
	}
}
