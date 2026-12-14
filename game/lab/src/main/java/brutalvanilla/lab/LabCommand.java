package brutalvanilla.lab;

import brutalvanilla.anim.ActionState;
import brutalvanilla.kit.MobAnimation;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * {@code /lab}: drives every bison within {@value #RANGE} blocks, the smallest driver of the kit's server interface.
 * {@code walk|trot|run [blocks]} moves it straight ahead at the gait's natural speed; {@code start|play <action>},
 * {@code release}, {@code hurry [budget]} and {@code cut} work its action. {@code exit authored|direct_hurry|direct_all}
 * sets how actions are left ({@link ActionState.Exit}), for these bison and every bison made later in this session.
 * {@code review}, {@code answer}, {@code note} and {@code feedback} ask a tester questions about the nearest bison and
 * record the answers ({@link Review}, {@link Feedback}).
 */
final class LabCommand {
	private static final double RANGE = 32.0;
	private static final double DEFAULT_BLOCKS = 8.0;
	/** How many "no" answers {@code /lab feedback} lists, the latest. */
	private static final int LISTED_NOES = 10;
	private static final List<String> EXITS = Arrays.stream(ActionState.Exit.values())
			.map(e -> e.name().toLowerCase(Locale.ROOT)).toList();
	/** How the actions of bison made from now on are left; kept until the game closes. */
	private static ActionState.Exit exit = ActionState.Exit.AUTHORED;
	/** The question each tester answered last, by name, for {@code /lab note}. */
	private static final Map<String, Question> LAST_ANSWERED = new HashMap<>();

	private LabCommand() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher, List<Question> questions) {
		var lab = Commands.literal("lab");
		for (String gait : Step.GAITS) {
			lab.then(Commands.literal(gait)
					.executes(c -> move(c, gait, DEFAULT_BLOCKS))
					.then(Commands.argument("blocks", FloatArgumentType.floatArg(0.5F))
							.executes(c -> move(c, gait, FloatArgumentType.getFloat(c, "blocks")))));
		}
		lab.then(Commands.literal("start").then(action().executes(c -> each(c, b -> b.start(action(c))))));
		lab.then(Commands.literal("play").then(action().executes(c -> each(c, b -> b.play(action(c))))));
		lab.then(Commands.literal("release").executes(c -> each(c, MobAnimation::release)));
		lab.then(Commands.literal("hurry")
				.executes(c -> each(c, b -> b.hurry(MobAnimation.DEFAULT_HURRY)))
				.then(Commands.argument("budget", FloatArgumentType.floatArg(0.0F))
						.executes(c -> each(c, b -> b.hurry(FloatArgumentType.getFloat(c, "budget"))))));
		lab.then(Commands.literal("cut").executes(c -> each(c, MobAnimation::cut)));
		lab.then(Commands.literal("exit").then(Commands.argument("mode", StringArgumentType.word())
				.suggests((c, builder) -> SharedSuggestionProvider.suggest(EXITS, builder))
				.executes(LabCommand::exit)));
		registerReview(lab, questions);
		dispatcher.register(lab);
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> action() {
		return Commands.argument("action", StringArgumentType.word())
				.suggests((c, builder) -> SharedSuggestionProvider.suggest(Step.ACTIONS, builder));
	}

	private static String action(CommandContext<CommandSourceStack> context) {
		return StringArgumentType.getString(context, "action");
	}

	/** How the actions of a bison made now are left. */
	static ActionState.Exit exit() {
		return exit;
	}

	private static int exit(CommandContext<CommandSourceStack> context) {
		String mode = StringArgumentType.getString(context, "mode");
		if (!EXITS.contains(mode)) {
			context.getSource().sendFailure(Component.literal("exit must be one of " + EXITS + ", was " + mode));
			return 0;
		}
		exit = ActionState.Exit.valueOf(mode.toUpperCase(Locale.ROOT));
		context.getSource().sendSuccess(() -> Component.literal("exit " + mode), false);
		return each(context, b -> b.setExit(exit));
	}

	private static int move(CommandContext<CommandSourceStack> context, String gait, double blocks) {
		return each(context, b -> b.moveAhead(gait, blocks));
	}

	private static int each(CommandContext<CommandSourceStack> context, Consumer<Bison> command) {
		CommandSourceStack source = context.getSource();
		List<Bison> bison = source.getLevel().getEntitiesOfClass(Bison.class,
				AABB.ofSize(source.getPosition(), 2 * RANGE, 2 * RANGE, 2 * RANGE));
		try {
			bison.forEach(command);
		} catch (IllegalArgumentException e) {
			source.sendFailure(Component.literal(e.getMessage()));
			return 0;
		}
		source.sendSuccess(() -> Component.literal(bison.size() + " bison, phases "
				+ bison.stream().map(Bison::phase).toList()), false);
		return bison.size();
	}

	// --- Review -----------------------------------------------------------------------------------------------

	/**
	 * {@code review [topic]} asks the questions (of a topic) about the nearest bison, {@code review stop} ends the
	 * round; {@code answer <question> <answer> [note]} records an answer, {@code note <text>} a note to the question
	 * answered last; {@code feedback} sums up the answers recorded.
	 */
	private static void registerReview(LiteralArgumentBuilder<CommandSourceStack> lab, List<Question> questions) {
		Map<String, Question> byId = new LinkedHashMap<>();
		questions.forEach(q -> byId.put(q.id(), q));
		List<String> topics = questions.stream().map(Question::topic).distinct().toList();
		lab.then(Commands.literal("review")
				.executes(c -> review(c, questions))
				.then(Commands.literal("stop").executes(LabCommand::stopReview))
				.then(Commands.argument("topic", StringArgumentType.word())
						.suggests((c, builder) -> SharedSuggestionProvider.suggest(topics, builder))
						.executes(c -> {
							String topic = StringArgumentType.getString(c, "topic");
							List<Question> asked = questions.stream().filter(q -> q.topic().equals(topic)).toList();
							if (asked.isEmpty()) {
								c.getSource().sendFailure(Component.literal("No questions on " + topic
										+ "; topics are " + topics));
								return 0;
							}
							return review(c, asked);
						})));
		lab.then(Commands.literal("answer").then(Commands.argument("question", StringArgumentType.word())
				.suggests((c, builder) -> SharedSuggestionProvider.suggest(byId.keySet(), builder))
				.then(Commands.argument("answer", StringArgumentType.word())
						.suggests((c, builder) -> {
							Question q = byId.get(StringArgumentType.getString(c, "question"));
							return q == null ? builder.buildFuture() : SharedSuggestionProvider.suggest(
									Stream.concat(q.answers().stream(), Stream.of(Question.SKIP)), builder);
						})
						.executes(c -> answer(c, byId, null))
						.then(Commands.argument("note", StringArgumentType.greedyString())
								.executes(c -> answer(c, byId, StringArgumentType.getString(c, "note")))))));
		lab.then(Commands.literal("note").then(Commands.argument("note", StringArgumentType.greedyString())
				.executes(LabCommand::note)));
		lab.then(Commands.literal("feedback").executes(LabCommand::feedback));
	}

	private static int review(CommandContext<CommandSourceStack> context, List<Question> questions) {
		Bison bison = nearest(context.getSource());
		if (bison == null) {
			return 0;
		}
		Review.start(context.getSource(), bison, questions);
		return questions.size();
	}

	private static int stopReview(CommandContext<CommandSourceStack> context) {
		Review round = Review.of(context.getSource().getTextName());
		if (round == null) {
			context.getSource().sendFailure(Component.literal("No review round is running"));
			return 0;
		}
		round.stop();
		return 1;
	}

	private static int answer(CommandContext<CommandSourceStack> context, Map<String, Question> byId,
			@Nullable String note) {
		CommandSourceStack source = context.getSource();
		String id = StringArgumentType.getString(context, "question");
		String answer = StringArgumentType.getString(context, "answer");
		Question question = byId.get(id);
		if (question == null) {
			source.sendFailure(Component.literal("No question " + id));
			return 0;
		}
		if (!answer.equals(Question.SKIP) && !question.answers().contains(answer)) {
			source.sendFailure(Component.literal(id + " takes " + question.answers() + " or " + Question.SKIP
					+ ", not " + answer));
			return 0;
		}
		Review round = Review.of(source.getTextName());
		if (!record(source, round == null ? nearest(source) : round.bison(), question, answer, note)) {
			return 0;
		}
		if (round != null) {
			round.answered(question, answer);
		}
		return 1;
	}

	private static int note(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		Question question = LAST_ANSWERED.get(source.getTextName());
		if (question == null) {
			source.sendFailure(Component.literal("Answer a question first; the note goes to the last one answered"));
			return 0;
		}
		Review round = Review.of(source.getTextName());
		return record(source, round == null ? nearest(source) : round.bison(), question, Feedback.NOTE,
				StringArgumentType.getString(context, "note")) ? 1 : 0;
	}

	/** Appends the answer to the bison's file; false, with the reason told, if that failed. */
	private static boolean record(CommandSourceStack source, @Nullable Bison bison, Question question, String answer,
			@Nullable String note) {
		if (bison == null) {
			return false;
		}
		try {
			Feedback.append(bison, question, answer, note, source.getTextName());
		} catch (IOException e) {
			source.sendFailure(Component.literal("Could not write the feedback file: " + e.getMessage()));
			return false;
		}
		LAST_ANSWERED.put(source.getTextName(), question);
		source.sendSuccess(() -> Component.literal("Recorded " + answer + " to " + question.id()
				+ (note == null ? "" : " with a note")), false);
		return true;
	}

	private static int feedback(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		if (nearest(source) == null) {
			return 0;
		}
		List<JsonObject> records;
		try {
			records = Feedback.read();
		} catch (IOException | RuntimeException e) {
			source.sendFailure(Component.literal("Could not read the feedback file: " + e.getMessage()));
			return 0;
		}
		Map<String, Long> counts = records.stream().collect(Collectors.groupingBy(
				r -> r.get("answer").getAsString(), TreeMap::new, Collectors.counting()));
		List<JsonObject> noes = records.stream().filter(r -> r.get("answer").getAsString().equals("no")).toList();
		source.sendSystemMessage(Component.literal(records.size() + " records in "
				+ Feedback.file().toAbsolutePath() + ": " + counts));
		for (JsonObject no : noes.subList(Math.max(0, noes.size() - LISTED_NOES), noes.size())) {
			JsonElement note = no.get("note");
			source.sendSystemMessage(Component.literal("no: " + no.get("question").getAsString()
					+ (note == null || note.isJsonNull() ? "" : " - " + note.getAsString())));
		}
		return records.size();
	}

	/** The bison nearest the source within {@value #RANGE} blocks; null, with the reason told, with none. */
	private static @Nullable Bison nearest(CommandSourceStack source) {
		Vec3 at = source.getPosition();
		Bison bison = source.getLevel().getEntitiesOfClass(Bison.class, AABB.ofSize(at, 2 * RANGE, 2 * RANGE,
				2 * RANGE)).stream().min(Comparator.comparingDouble(b -> b.distanceToSqr(at))).orElse(null);
		if (bison == null) {
			source.sendFailure(Component.literal("No bison within " + (int) RANGE + " blocks"));
		}
		return bison;
	}
}
