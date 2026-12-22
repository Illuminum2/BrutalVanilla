package brutalvanilla.lab;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.gen.Rigs;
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
 * ahead, {@code approach|retreat <blocks>} walks the wolf to that distance (a wait), {@code hit} has it hit the animal,
 * {@code remove} takes it away, and {@code herdmate <blocks>} puts another of its own species that far ahead, which
 * stands still. {@code prey <mob>} puts one of the lab's mobs 8 blocks ahead, which stands still too.
 * {@code behaves <behaviour>} waits until the routine has chosen that behaviour, whether or not a clip plays for it.
 *
 * @param verb     the command, such as {@code start}
 * @param argument its argument, empty without one
 */
record Step(String verb, String argument) {
	/** The gaits the lab moves an animal at. */
	static final List<String> GAITS = List.of("walk", "trot", "run");
	static final double DEFAULT_BLOCKS = 8.0;
	/** The farthest a stand-in is placed or walked from the animal, in blocks. */
	static final double STAND_IN_RANGE = 24.0;
	private static final List<String> PHASES = Arrays.stream(Phase.values())
			.map(p -> p.name().toLowerCase(Locale.ROOT)).toList();
	private static final List<String> SEASONS = Arrays.stream(Season.values())
			.map(s -> s.name().toLowerCase(Locale.ROOT)).toList();

	/** Reads a step such as {@code "start sleep"}; throws {@link IllegalArgumentException} for one the lab cannot do. */
	static Step parse(String text, AnimRig rig) {
		List<String> actions = actions(rig);
		String[] words = text.strip().split("\\s+");
		if (words.length > 2) {
			throw new IllegalArgumentException("step '" + text + "' has more than one argument");
		}
		Step step = new Step(words[0], words.length == 2 ? words[1] : "");
		String argument = step.argument;
		boolean valid = switch (step.verb) {
			case "auto" -> List.of("day", "evening", "night", "tired", "morning", "idle", "dusk", "live").contains(argument);
			case "season" -> SEASONS.contains(argument);
			case "expect" -> actions.contains(argument) || argument.equals("awake") || argument.equals("calm");
			case "threat", "neighbour", "herdmate", "approach", "retreat" -> isNumber(argument)
					&& Double.parseDouble(argument) >= 1 && Double.parseDouble(argument) <= STAND_IN_RANGE;
			case "prey" -> Rigs.BY_MOB.containsKey(argument);
			case "hit", "remove" -> argument.isEmpty();
			case "walk", "trot", "run" -> (argument.isEmpty() || isNumber(argument))
					&& rig.clips().stream().anyMatch(c -> c.play() == Clip.Play.GAIT && c.name().equals(step.verb));
			case "hurry" -> argument.isEmpty() || isNumber(argument);
			case "behaves" -> argument.matches("[a-z][a-z0-9_]*");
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

	/** The names of a rig's actions. */
	static List<String> actions(AnimRig rig) {
		return rig.clips().stream().filter(c -> c.play() == Clip.Play.ACTION).map(Clip::name).toList();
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

	/** Whether the step fails the scene when its time runs out, rather than being given up. */
	boolean isCheck() {
		return verb.equals("expect") || verb.equals("behaves");
	}

	boolean isWait() {
		return verb.equals("wait") || isCheck() || verb.equals("approach") || verb.equals("retreat");
	}

	/** Server: does the step on the animal; a wait does nothing. */
	void apply(LabAnimal animal) {
		if (isWait()) {
			return;
		}
		switch (verb) {
			case "auto" -> animal.automatic(argument);
			case "season" -> animal.season(Season.valueOf(argument.toUpperCase(Locale.ROOT)));
			case "threat" -> StandIn.place(animal, EntityTypes.WOLF, Double.parseDouble(argument));
			case "neighbour" -> StandIn.place(animal, EntityTypes.SHEEP, Double.parseDouble(argument));
			case "herdmate" -> StandIn.herdmate(animal, Double.parseDouble(argument));
			case "prey" -> StandIn.prey(animal, argument, DEFAULT_BLOCKS);
			case "hit" -> {
				Mob threat = StandIn.threat(animal);
				if (threat == null) {
					throw new IllegalArgumentException("there is no threat to hit");
				}
				animal.hurtServer((ServerLevel) animal.level(), animal.damageSources().mobAttack(threat), 1.0F);
			}
			case "remove" -> {
				Mob threat = StandIn.threat(animal);
				if (threat != null) {
					threat.discard();
				}
			}
			default -> {
				manualStep(animal);
				return;
			}
		}
	}

	private void manualStep(LabAnimal animal) {
		animal.manual();
		switch (verb) {
			case "walk", "trot", "run" -> animal.moveAhead(verb,
					argument.isEmpty() ? DEFAULT_BLOCKS : Double.parseDouble(argument));
			case "start" -> animal.start(argument);
			case "play" -> animal.play(argument);
			case "release" -> animal.release();
			case "hurry" -> animal.hurry(argument.isEmpty() ? MobAnimation.DEFAULT_HURRY : Float.parseFloat(argument));
			case "cut" -> animal.cut();
			case "stand" -> {
				animal.stopMove();
				animal.cut();
			}
			default -> {
			}
		}
	}

	/** Server: whether a wait is over after this many ticks on it. */
	boolean over(LabAnimal animal, int ticks) {
		if (verb.equals("approach") || verb.equals("retreat")) {
			return StandIn.walk(animal, Double.parseDouble(argument));
		}
		if (verb.equals("behaves")) {
			return animal.behaviour().equals(argument);
		}
		if (verb.equals("expect")) {
			Clip action = animal.action();
			if (argument.equals("calm")) {
				return !List.of("alert", "warn", "defend", "flee").contains(animal.behaviour());
			}
			if (argument.equals("awake")) {
				return !animal.behaviour().equals("sleep") && (action == null || !action.name().equals("sleep"))
						&& Math.abs(animal.getBbHeight() - animal.shape().height()) < 0.001;
			}
			if (action == null || !action.name().equals(argument)) {
				return false;
			}
			float height = animal.shape().holdHeight(argument);
			return Float.isNaN(action.loopStart()) || animal.phase() == Phase.HOLD
					&& (Float.isNaN(height) || Math.abs(animal.getBbHeight() - height) < 0.001);
		}
		return PHASES.contains(argument)
				? animal.phase().name().toLowerCase(Locale.ROOT).equals(argument)
				: ticks >= Integer.parseInt(argument);
	}

	@Override
	public String toString() {
		return argument.isEmpty() ? verb : verb + " " + argument;
	}
}
