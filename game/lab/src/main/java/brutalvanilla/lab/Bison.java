package brutalvanilla.lab;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.lab.gen.BisonPlan;
import brutalvanilla.lab.gen.BisonPlay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The reference grazer. Starts under manual control so the animation review can isolate a single clip.
 */
public final class Bison extends AnimatedMob {
	private static final double MOVEMENT_SPEED = 0.2;
	/** The hit shape, from the card's size and hit parts and the actions' heights. */
	public static final BodyShape SHAPE = BodyShape.of(BisonPlay.SIZE, BisonPlay.HIT, BisonPlay.CLIPS);
	/** The gait of the lab's last move. */
	private String gait = "stand";
	private @Nullable GroundRoutine routine;
	private @Nullable Boolean night;

	public Bison(EntityType<? extends Bison> type, Level level) {
		super(type, level, BisonPlay.RIG, SHAPE);
		if (!level.isClientSide()) {
			setExit(LabCommand.exit());
		}
		listen(new ActionListener() {
			@Override
			public void mark(Clip action, String mark) {
				LabMod.LOGGER.info("Bison {}: mark {} of {}", getId(), mark, action.name());
				if (routine != null) {
					routine.mark(mark);
				}
			}

			@Override
			public void phase(Clip action, Phase from, Phase to, @Nullable End end) {
				LabMod.LOGGER.info("Bison {}: {} {} -> {}{}", getId(), action.name(), from, to,
						end == null ? "" : " (" + end + ")");
			}
		});
	}

	/** Server: live time and drives, or controlled inputs for a scene. */
	public void automatic(String setting) {
		if (routine == null) {
			stopMove();
			cut();
			long seed = setting.equals("live") ? getUUID().getLeastSignificantBits() : 1;
			routine = new GroundRoutine(BisonPlan.PLAN, this, seed);
		}
		night = setting.equals("live") ? null : setting.equals("night");
		switch (setting) {
			case "day" -> routine.drives(0.8, 0, false);
			case "night" -> routine.drives(0, 0.9, false);
			case "morning" -> routine.drives(0, 0, false);
			case "idle" -> routine.drives(0, 0, true);
			case "live" -> {}
			default -> throw new IllegalArgumentException("Unknown setting " + setting);
		}
	}

	@Override
	public void hear(String signal, Entity from) {
		if (routine != null) {
			routine.hear(signal, from);
		}
	}

	public void manual() {
		if (routine != null) {
			routine.stop();
			routine = null;
		}
	}

	public String behaviour() {
		return routine == null ? "manual" : routine.behaviour();
	}

	public String reason() {
		return routine == null ? "manual" : routine.reason();
	}

	@Override
	public void tick() {
		super.tick();
		if (routine != null) {
			routine.tick(night == null ? level().isDarkOutside() : night);
		}
	}

	/** Server: moves straight ahead at the gait's natural speed. */
	void moveAhead(String gait, double blocks) {
		this.gait = gait;
		move(position().add(heading().scale(blocks)), gaitSpeed(gait));
	}

	/** Server: the gait of the lab's move under way, {@code stand} with none. */
	String gait() {
		if (routine != null) {
			return routine.gait();
		}
		return isMoving() ? gait : "stand";
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.ATTACK_DAMAGE, 6.0)
				.add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED);
	}
}
