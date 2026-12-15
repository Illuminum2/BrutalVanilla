package brutalvanilla.lab;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.MobAnimation.Phase;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;

/**
 * One step of a scene's setup, in the words of {@code /lab}: {@code walk|trot|run [blocks]}, {@code start|play
 * <action>}, {@code release}, {@code hurry [budget]}, {@code cut}; {@code stand} (ends the move and cuts the action);
 * and {@code wait <ticks>} or {@code wait <phase>} (until the action reaches {@code in}, {@code hold}, {@code out},
 * {@code hurried} or {@code none}). An {@code auto} step sets the animal's starting conditions. An {@code expect}
 * step checks the resulting action without asking the animal to play it ({@code awake}: standing; {@code calm}: no
 * threat response). Stand-ins ({@link StandIn}): {@code threat|neighbour <blocks>} puts a wolf or a sheep that far
 * ahead, {@code approach|retreat <blocks>} walks the wolf to that distance (a wait), {@code hit} has it hit the lab
 * mob, {@code remove} takes it away.
 *
 * <p>The actions and gaits a scene may name are its mob's ({@link LabSpecies}).
 *
 * @param verb     the command, such as {@code start}
 * @param argument its argument, empty without one
 */
record Step(String verb, String argument) {
	/** The gaits {@code /lab} can be asked for; a species must have the one its scene names. */
	static final List<String> GAITS = List.of("walk", "trot", "run");
	static final double DEFAULT_BLOCKS = 8.0;
	/** The farthest a stand-in is placed or walked from the lab mob, in blocks. */
	static final double STAND_IN_RANGE = 24.0;
	private static final List<String> PHASES = Arrays.stream(Phase.values())
			.map(p -> p.name().toLowerCase(Locale.ROOT)).toList();

	/** Reads a step such as {@code "start sleep"} for the bison; throws for one the lab cannot do. */
	static Step parse(String text) {
		return parse(text, LabSpecies.BISON);
	}

	/** Reads a step such as {@code "start sleep"} for {@code species}; throws for one the lab cannot do. */
	static Step parse(String text, LabSpecies species) {
		String[] words = text.strip().split("\\s+");
		if (words.length > 2) {
			throw new IllegalArgumentException("step '" + text + "' has more than one argument");
		}
		Step step = new Step(words[0], words.length == 2 ? words[1] : "");
		String argument = step.argument;
		List<String> actions = species.actions();
		boolean valid = switch (step.verb) {
			case "auto" -> List.of("day", "tired", "night", "morning", "idle", "live").contains(argument);
			case "expect" -> actions.contains(argument) || argument.equals("awake") || argument.equals("calm");
			case "threat", "neighbour", "approach", "retreat" -> isNumber(argument)
					&& Double.parseDouble(argument) >= 1 && Double.parseDouble(argument) <= STAND_IN_RANGE;
			case "hit", "remove" -> argument.isEmpty();
			case "hurry" -> argument.isEmpty() || isNumber(argument);
			case "walk", "trot", "run" -> species.hasGait(step.verb) && (argument.isEmpty() || isNumber(argument));
			case "start", "play" -> actions.contains(argument);
			case "release", "cut", "stand" -> argument.isEmpty();
			case "wait" -> PHASES.contains(argument) || isTicks(argument);
			default -> false;
		};
		if (!valid) {
			throw new IllegalArgumentException("step '" + text + "' is not a lab step (actions: " + actions
					+ ", phases: " + PHASES + ")");
		}
		return step;
	}

	private static boolean isTicks(String text) {
		try {
			return text.matches("[1-9][0-9]{0,9}") && Integer.parseInt(text) > 0;
		} catch (NumberFormatException e) {
			return false;
		}
	}

	private static boolean isNumber(String text) {
		try {
			double value = Double.parseDouble(text);
			return value >= 0 && value <= Float.MAX_VALUE;
		} catch (NumberFormatException e) {
			return false;
		}
	}

	boolean isWait() {
		return verb.equals("wait") || verb.equals("expect") || verb.equals("approach") || verb.equals("retreat");
	}

	/** Server: does the step on the lab mob; a wait does nothing. */
	void apply(LabMob mob) {
		if (isWait()) {
			return;
		}
		switch (verb) {
			case "auto" -> mob.automatic(argument);
			case "threat" -> StandIn.place(mob, EntityTypes.WOLF, Double.parseDouble(argument));
			case "neighbour" -> StandIn.place(mob, EntityTypes.SHEEP, Double.parseDouble(argument));
			case "hit" -> {
				Mob threat = StandIn.threat(mob);
				if (threat == null) {
					throw new IllegalArgumentException("there is no threat to hit");
				}
				mob.hurtServer((ServerLevel) mob.level(), mob.damageSources().mobAttack(threat), 1.0F);
			}
			case "remove" -> {
				Mob threat = StandIn.threat(mob);
				if (threat != null) {
					threat.discard();
				}
			}
			default -> {
				manualStep(mob);
				return;
			}
		}
	}

	private void manualStep(LabMob mob) {
		mob.manual();
		switch (verb) {
			case "walk", "trot", "run" -> mob.moveAhead(verb,
					argument.isEmpty() ? DEFAULT_BLOCKS : Double.parseDouble(argument));
			case "start" -> mob.start(argument);
			case "play" -> mob.play(argument);
			case "release" -> mob.release();
			case "hurry" -> mob.hurry(argument.isEmpty() ? MobAnimation.DEFAULT_HURRY : Float.parseFloat(argument));
			case "cut" -> mob.cut();
			case "stand" -> {
				mob.stopMove();
				mob.cut();
			}
			default -> {
			}
		}
	}

	/** Server: whether a wait is over after this many ticks on it. */
	boolean over(LabMob mob, int ticks) {
		if (verb.equals("approach") || verb.equals("retreat")) {
			return StandIn.walk(mob, Double.parseDouble(argument));
		}
		if (verb.equals("expect")) {
			Clip action = mob.action();
			if (argument.equals("calm")) {
				return !List.of("alert", "warn", "defend").contains(mob.behaviour());
			}
			if (argument.equals("awake")) {
				return !mob.behaviour().equals("sleep") && (action == null || !action.name().equals("sleep"))
						&& Math.abs(mob.getBbHeight() - mob.shape().height()) < 0.001;
			}
			return action != null && action.name().equals(argument)
					&& (Float.isNaN(action.loopStart()) || mob.phase() == Phase.HOLD);
		}
		return PHASES.contains(argument)
				? mob.phase().name().toLowerCase(Locale.ROOT).equals(argument)
				: ticks >= Integer.parseInt(argument);
	}

	@Override
	public String toString() {
		return argument.isEmpty() ? verb : verb + " " + argument;
	}
}
