package brutalvanilla.lab;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimalRoutine;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.Bite;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.GroundProgress;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.Needs;
import brutalvanilla.kit.Strength;
import brutalvanilla.lab.gen.Childhoods;
import brutalvanilla.lab.gen.PreyProfiles;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * An animal of the lab: under manual control it does only what the lab asks, so a scene can isolate a single clip;
 * otherwise its plan's routine runs, on live time and drives or on a scene's controlled ones.
 */
public abstract class LabAnimal extends AnimatedMob {
	/** The middle of the day and of the night, as {@code /time set noon} and {@code midnight} give them. */
	public static final long DAY = 6000, NIGHT = 18000;
	/** Between night and day ({@code GroundTime}), and between sunset and night: when the lion roars. */
	public static final long DAWN = 500, DUSK = 12500;
	private static final String TAG_AGE = "Age";
	private final LabRoutine.Factory factory;
	/** The gait of the lab's last move. */
	private String gait = "stand";
	private @Nullable AnimalRoutine routine;
	/** A scene's fixed time of day in ticks; null on the level's own clock. */
	private @Nullable Long dayTime;
	/** The season a scene set, null without one. */
	private @Nullable Season season;
	/** Loaded drives waiting for the routine to start. */
	private @Nullable Needs saved;
	/** A young one's age in ticks of live time. */
	private int age;
	/** Whether it lives as in a game, see {@link #asInGame}. */
	private boolean inGame;

	LabAnimal(EntityType<? extends LabAnimal> type, Level level, AnimRig rig, BodyShape shape,
			LabRoutine.Factory factory) {
		super(type, level, rig, shape);
		this.factory = factory;
		if (!level.isClientSide()) {
			setExit(LabCommand.exit());
		}
		listen(new ActionListener() {
			@Override
			public void mark(Clip action, String mark) {
				LabMod.LOGGER.info("{} {}: mark {} of {}", name(), getId(), mark, action.name());
				if (routine != null) {
					routine.mark(action, mark);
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

	/**
	 * Server: live time and drives, or a scene's inputs ({@code evening}: hungry at night, {@code night}: tired at night,
	 * {@code tired}: tired by day, {@code dusk} and {@code dawn}: rested with a pastime or call due then). Every other
	 * scene's input sets the middle of the day.
	 */
	public void automatic(String setting) {
		automatic(setting, setting.equals("live") ? getUUID().getLeastSignificantBits() : 1);
	}

	/** The same with what its routine draws its chances from: every scene's animal else does the same at the same time. */
	public void automatic(String setting, long seed) {
		if (routine == null) {
			stopMove();
			cut();
			routine = factory.create(this, seed);
			if (saved != null) {
				routine.restore(saved);
				saved = null;
			}
		}
		dayTime = setting.equals("live") ? null : setting.equals("night") || setting.equals("evening") ? NIGHT
				: setting.equals("dusk") ? DUSK : setting.equals("dawn") ? DAWN : DAY;
		switch (setting) {
			case "day", "evening" -> routine.drives(0.8, 0, false);
			case "night", "tired" -> routine.drives(0, 0.9, false);
			case "morning" -> routine.drives(0, 0, false);
			case "idle", "dusk", "dawn" -> routine.drives(0, 0, true);
			case "live" -> {}
			default -> throw new IllegalArgumentException("Unknown setting " + setting);
		}
	}

	/** Server: the season its routine is told, wherever it stands. */
	public void season(Season season) {
		this.season = season;
	}

	/** Server: sets its routine's drives, as a scene does; only once it is automatic. */
	public void drives(double hunger, double tired, boolean pastimeDue) {
		Objects.requireNonNull(routine).drives(hunger, tired, pastimeDue);
	}

	/** The season its routine is told at this place: the scene's, or on live time the calendar's; else unknown. */
	@Nullable Season season(BlockPos place) {
		return season == null && dayTime == null ? GroundSeason.at(level().getDefaultClockTime(), place.getZ()) : season;
	}

	/** Manual control forgets the drives, so the next routine starts afresh. */
	public void manual() {
		saved = null;
		if (routine != null) {
			routine.stop();
			routine = null;
		}
	}

	/**
	 * Server, before its first tick: gives it the health, the attack and the bite of a game that goes by {@link Strength}
	 * and {@link Bite}, and on land lets it stroll up and down slopes.
	 */
	public void asInGame() {
		double kilograms = Objects.requireNonNull(kilograms());
		getAttribute(Attributes.MAX_HEALTH).setBaseValue(Strength.health(kilograms));
		getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Strength.attack(kilograms));
		setHealth(getMaxHealth());
		inGame = true;
	}

	boolean isInGame() {
		return inGame;
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		return inGame && target == getTarget() ? Bite.land(this, getTarget(), () -> super.doHurtTarget(level, target))
				: super.doHurtTarget(level, target);
	}

	/** Its plan's, for the form it has. */
	@Override
	public @Nullable Double kilograms() {
		HuntRoutine.Profile profile = PreyProfiles.of(name(), form());
		return profile == null ? null : profile.mass();
	}

	@Override
	protected boolean sureFooted() {
		HuntRoutine.Profile profile = PreyProfiles.of(name(), form());
		return profile != null && profile.refuges().contains("cliff");
	}

	@Override
	protected Set<String> defences() {
		HuntRoutine.Profile profile = PreyProfiles.of(name(), form());
		return profile == null ? Set.of() : profile.defences();
	}

	@Override
	public void hear(String signal, Entity from) {
		if (routine != null) {
			routine.hear(signal, from);
		}
	}

	/** The ground trial's most recent server tick. Null for manual or comparison animals. */
	public @Nullable GroundProgress progress() {
		return routine instanceof GroundRoutine ground ? ground.progress() : null;
	}

	public String behaviour() {
		return routine == null ? "manual" : routine.behaviour();
	}

	/** Whether no response to a threat runs. */
	boolean calm() {
		return routine == null || !routine.respondsToThreat();
	}

	public String reason() {
		return routine == null ? "manual" : routine.reason();
	}

	/** Server: the routine's drives, or the loaded ones it will start with; null with neither. */
	public @Nullable Needs needs() {
		return routine == null ? saved : routine.needs();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		Needs needs = needs();
		if (needs != null) {
			needs.save(output);
		}
		if (isYoung()) {
			output.putInt(TAG_AGE, age);
		}
	}

	@Override
	protected AnimalRoutine.@Nullable Factory savedPoseFactory() {
		return factory instanceof LabRoutines.Ground ground ? ground.lab() : null;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		age = input.getIntOr(TAG_AGE, 0);
		Needs needs = Needs.load(input);
		if (routine == null) {
			saved = needs;
		} else if (needs != null) {
			routine.restore(needs);
		}
	}

	/** Its routine ends with it. */
	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (routine != null) {
			routine.stop();
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (routine != null && isAlive()) {
			if (dayTime == null && isYoung()) {
				age();
			}
			routine.tick(dayTime == null ? level().getDefaultClockTime() : dayTime);
		}
	}

	/** One tick older; once its childhood is over it looks every second whether it has room to grow up. */
	private void age() {
		if (age < Childhoods.TICKS.get(name())) {
			age++;
		} else if (tickCount % 20 == 0) {
			growUp();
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
