package brutalvanilla.lab;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * An animal of the lab: under manual control it does only what the lab asks, so a scene can isolate a single clip;
 * otherwise its plan's routine runs, on live time and drives or on a scene's controlled ones.
 */
public abstract class LabAnimal extends AnimatedMob {
	private final GroundPlan plan;
	/** The gait of the lab's last move. */
	private String gait = "stand";
	private @Nullable GroundRoutine routine;
	private @Nullable Boolean night;

	LabAnimal(EntityType<? extends LabAnimal> type, Level level, AnimRig rig, BodyShape shape, GroundPlan plan) {
		super(type, level, rig, shape);
		this.plan = plan;
		if (!level.isClientSide()) {
			setExit(LabCommand.exit());
		}
		listen(new ActionListener() {
			@Override
			public void mark(Clip action, String mark) {
				LabMod.LOGGER.info("{} {}: mark {} of {}", name(), getId(), mark, action.name());
				if (routine != null) {
					routine.mark(mark);
				}
			}

			@Override
			public void phase(Clip action, Phase from, Phase to, @Nullable End end) {
				LabMod.LOGGER.info("{} {}: {} {} -> {}{}", name(), getId(), action.name(), from, to,
						end == null ? "" : " (" + end + ")");
			}
		});
	}

	/** The mob's id, such as {@code musk_ox}. */
	public final String name() {
		return EntityType.getKey(getType()).getPath();
	}

	/** Server: live time and drives, or a scene's inputs ({@code night}: tired at night, {@code tired}: tired by day). */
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
			case "night", "tired" -> routine.drives(0, 0.9, false);
			case "morning" -> routine.drives(0, 0, false);
			case "idle" -> routine.drives(0, 0, true);
			case "live" -> {}
			default -> throw new IllegalArgumentException("Unknown setting " + setting);
		}
	}

	public void manual() {
		if (routine != null) {
			routine.stop();
			routine = null;
		}
	}

	@Override
	public void hear(String signal, Entity from) {
		if (routine != null) {
			routine.hear(signal, from);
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
}
