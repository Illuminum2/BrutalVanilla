package brutalvanilla.lab;

import brutalvanilla.kit.BodyShape;
import brutalvanilla.lab.gen.PlainsZebraPlan;
import brutalvanilla.lab.gen.PlainsZebraPlay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The plains zebra, the third mob on the shared solitary ground routine: its plan supplies the wander, grass feed
 * and day-or-night rest templates and the lab supplies the generated play data and shape.
 */
public final class PlainsZebra extends LabMob {
	/** The hit shape, from the card's size and hit parts and the actions' heights. */
	public static final BodyShape SHAPE = BodyShape.of(PlainsZebraPlay.SIZE, PlainsZebraPlay.HIT, PlainsZebraPlay.CLIPS);

	public PlainsZebra(EntityType<? extends PlainsZebra> type, Level level) {
		super(type, level, PlainsZebraPlay.RIG, SHAPE, PlainsZebraPlan.PLAN, PlainsZebraPlay.FORMAT);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return LabMob.createAttributes(20.0, 2.0);
	}
}
