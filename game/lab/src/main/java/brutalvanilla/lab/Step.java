package brutalvanilla.lab;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * One step of a scene's setup, in the words of {@code /lab}: {@code walk|trot|run [blocks]}, {@code start|play
 * <action>}, {@code release}, {@code hurry [budget]}, {@code cut}; {@code stand} (ends the move and cuts the action);
 * and {@code wait <ticks>} or {@code wait <phase>} (until the action reaches {@code in}, {@code hold}, {@code out},
 * {@code hurried} or {@code none}). An {@code auto} step sets the animal's starting conditions. An {@code expect}
 * step checks the resulting action without asking the animal to play it.
 *
 * @param verb     the command, such as {@code start}
 * @param argument its argument, empty without one
 */
record Step(String verb, String argument) {
	/** The gaits the lab moves the bison at. */
	static final List<String> GAITS = List.of("walk", "trot", "run");
	/** The bison's actions, by name. */
	static final List<String> ACTIONS = BisonPlay.RIG.clips().stream()
			.filter(c -> c.play() == Clip.Play.ACTION).map(Clip::name).toList();
	static final double DEFAULT_BLOCKS = 8.0;
	private static final List<String> PHASES = Arrays.stream(Phase.values())
			.map(p -> p.name().toLowerCase(Locale.ROOT)).toList();

	/** Reads a step such as {@code "start sleep"}; throws {@link IllegalArgumentException} for one the lab cannot do. */
	static Step parse(String text) {
		String[] words = text.strip().split("\\s+");
		if (words.length > 2) {
			throw new IllegalArgumentException("step '" + text + "' has more than one argument");
		}
		Step step = new Step(words[0], words.length == 2 ? words[1] : "");
		String argument = step.argument;
		boolean valid = switch (step.verb) {
			case "auto" -> List.of("day", "night", "morning", "idle", "live").contains(argument);
			case "expect" -> ACTIONS.contains(argument) || argument.equals("awake");
			case "walk", "trot", "run", "hurry" -> argument.isEmpty() || isNumber(argument);
			case "start", "play" -> ACTIONS.contains(argument);
			case "release", "cut", "stand" -> argument.isEmpty();
			case "wait" -> PHASES.contains(argument) || isTicks(argument);
			default -> false;
		};
		if (!valid) {
			throw new IllegalArgumentException("step '" + text + "' is not a lab step (actions: " + ACTIONS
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
		return verb.equals("wait") || verb.equals("expect");
	}

	/** Server: does the step on the bison; a wait does nothing. */
	void apply(Bison bison) {
		if (isWait()) {
			return;
		}
		if (verb.equals("auto")) {
			bison.automatic(argument);
			return;
		}
		bison.manual();
		switch (verb) {
			case "walk", "trot", "run" -> bison.moveAhead(verb,
					argument.isEmpty() ? DEFAULT_BLOCKS : Double.parseDouble(argument));
			case "start" -> bison.start(argument);
			case "play" -> bison.play(argument);
			case "release" -> bison.release();
			case "hurry" -> bison.hurry(argument.isEmpty() ? MobAnimation.DEFAULT_HURRY : Float.parseFloat(argument));
			case "cut" -> bison.cut();
			case "stand" -> {
				bison.stopMove();
				bison.cut();
			}
			default -> {
			}
		}
	}

	/** Server: whether a wait is over after this many ticks on it. */
	boolean over(Bison bison, int ticks) {
		if (verb.equals("expect")) {
			Clip action = bison.action();
			if (argument.equals("awake")) {
				return !bison.behaviour().equals("sleep") && (action == null || !action.name().equals("sleep"))
						&& Math.abs(bison.getBbHeight() - Bison.SHAPE.height()) < 0.001;
			}
			return action != null && action.name().equals(argument)
					&& (Float.isNaN(action.loopStart()) || bison.phase() == Phase.HOLD);
		}
		return PHASES.contains(argument)
				? bison.phase().name().toLowerCase(Locale.ROOT).equals(argument)
				: ticks >= Integer.parseInt(argument);
	}

	@Override
	public String toString() {
		return argument.isEmpty() ? verb : verb + " " + argument;
	}
}
