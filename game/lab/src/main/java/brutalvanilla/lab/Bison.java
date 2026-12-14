package brutalvanilla.lab;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.lab.gen.BisonPlay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The bison as a test subject for the game kit: its generated play data and nothing else. It has no goals and no
 * behaviour; the {@code /lab} command and the tests drive it. The marks and phase changes of its actions are logged.
 */
public final class Bison extends AnimatedMob {
	private static final double MOVEMENT_SPEED = 0.2;
	/** The hit shape, from the card's size and hit parts and the actions' heights. */
	public static final BodyShape SHAPE = BodyShape.of(BisonPlay.SIZE, BisonPlay.HIT, BisonPlay.CLIPS);
	/** The gait of the lab's last move. */
	private String gait = "stand";

	public Bison(EntityType<? extends Bison> type, Level level) {
		super(type, level, BisonPlay.RIG, SHAPE);
		if (!level.isClientSide()) {
			setExit(LabCommand.exit());
		}
		listen(new ActionListener() {
			@Override
			public void mark(Clip action, String mark) {
				LabMod.LOGGER.info("Bison {}: mark {} of {}", getId(), mark, action.name());
			}

			@Override
			public void phase(Clip action, Phase from, Phase to, @Nullable End end) {
				LabMod.LOGGER.info("Bison {}: {} {} -> {}{}", getId(), action.name(), from, to,
						end == null ? "" : " (" + end + ")");
			}
		});
	}

	/** Server: moves straight ahead at the gait's natural speed. */
	void moveAhead(String gait, double blocks) {
		this.gait = gait;
		move(position().add(heading().scale(blocks)), gaitSpeed(gait));
	}

	/** Server: the gait of the lab's move under way, {@code stand} with none. */
	String gait() {
		return isMoving() ? gait : "stand";
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED);
	}
}
