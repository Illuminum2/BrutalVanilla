package brutalvanilla.lab;

import brutalvanilla.kit.BodyShape;
import brutalvanilla.lab.gen.DomesticSheepPlan;
import brutalvanilla.lab.gen.DomesticSheepPlay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The sheep, the second mob on the shared solitary ground routine: its plan supplies the wander, grass feed and rest
 * templates and the lab supplies the generated play data and shape.
 */
public final class DomesticSheep extends LabMob {
	/** The hit shape, from the card's size and hit parts and the actions' heights. */
	public static final BodyShape SHAPE = BodyShape.of(DomesticSheepPlay.SIZE, DomesticSheepPlay.HIT,
			DomesticSheepPlay.CLIPS);

	public DomesticSheep(EntityType<? extends DomesticSheep> type, Level level) {
		super(type, level, DomesticSheepPlay.RIG, SHAPE, DomesticSheepPlan.PLAN, DomesticSheepPlay.FORMAT);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return LabMob.createAttributes(16.0, 2.0);
	}
}
