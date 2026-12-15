package brutalvanilla.lab;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * A mob the lab shows: its compiled plan drives a solitary ground routine, and it can be driven by hand for the
 * animation review. Each species registers its generated play data and plan in a subclass.
 */
public abstract class LabMob extends AnimatedMob {
	private static final double MOVEMENT_SPEED = 0.2;
	private final GroundPlan plan;
	private final int playFormat;
	/** The gait of the lab's last move. */
	private String gait = "stand";
	private @Nullable GroundRoutine routine;
	private @Nullable Boolean night;

	protected LabMob(EntityType<? extends LabMob> type, Level level, AnimRig rig, BodyShape shape, GroundPlan plan,
			int playFormat) {
		super(type, level, rig, shape);
		this.plan = plan;
		this.playFormat = playFormat;
		if (!level.isClientSide()) {
			setExit(LabCommand.exit());
		}
		listen(new ActionListener() {
			@Override
			public void mark(Clip action, String mark) {
				LabMod.LOGGER.info("{} {}: mark {} of {}", getType().getDescriptionId(), getId(), mark, action.name());
				if (routine != null) {
					routine.mark(mark);
				}
			}

			@Override
			public void phase(Clip action, Phase from, Phase to, @Nullable End end) {
				LabMod.LOGGER.info("{} {}: {} {} -> {}{}", getType().getDescriptionId(), getId(), action.name(), from, to,
						end == null ? "" : " (" + end + ")");
			}
		});
	}

	/** The plan format of the species' generated play data. */
	public final int playFormat() {
		return playFormat;
	}

	/** Server: live time and drives, or controlled inputs for a scene. */
	public void automatic(String setting) {
		if (routine == null) {
			stopMove();
			cut();
			long seed = setting.equals("live") ? getUUID().getLeastSignificantBits() : 1;
			routine = new GroundRoutine(plan, this, seed);
		}
		night = setting.equals("live") ? null : setting.equals("night");
		switch (setting) {
			case "day" -> routine.drives(0.8, 0, false);
			case "tired" -> routine.drives(0, 0.9, false);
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
	public String gait() {
		if (routine != null) {
			return routine.gait();
		}
		return isMoving() ? gait : "stand";
	}

	/** The attributes of a lab mob, with the conversion from blocks a second that {@link AnimatedMob} uses. */
	protected static AttributeSupplier.Builder createAttributes(double health, double attack) {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, health)
				.add(Attributes.ATTACK_DAMAGE, attack)
				.add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED);
	}
}
