package brutalvanilla.lab;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

/**
 * A review round: one tester going through questions on one bison. Each question's setup runs (its waits over the
 * following ticks), then the question is asked in chat with clickable answers; an answer to it moves to the next.
 * One round per tester, by name.
 */
final class Review {
	/** A wait in a setup gives up after 30 s, and the question is asked anyway. */
	private static final int WAIT_LIMIT = 600;
	private static final Map<String, Review> ROUNDS = new HashMap<>();

	private final CommandSourceStack tester;
	private final Bison bison;
	private final List<Question> questions;
	private int index;
	private int step;
	private int stepTicks;
	private boolean asked;
	private int answered;

	private Review(CommandSourceStack tester, Bison bison, List<Question> questions) {
		this.tester = tester;
		this.bison = bison;
		this.questions = questions;
	}

	/** Starts a round for the tester, ending one already running, and sets up the first question. */
	static void start(CommandSourceStack tester, Bison bison, List<Question> questions) {
		if (ROUNDS.remove(tester.getTextName()) != null) {
			tester.sendSystemMessage(Component.literal("Your earlier review round has ended."));
		}
		Review round = new Review(tester, bison, questions);
		ROUNDS.put(tester.getTextName(), round);
		tester.sendSystemMessage(Component.literal("Review round: " + questions.size() + " questions on bison "
				+ bison.getId() + ". Stop with /lab review stop."));
		round.advance();
	}

	/** The tester's round, null with none. */
	static @Nullable Review of(String tester) {
		return ROUNDS.get(tester);
	}

	/** Server, each tick: carries the setups on and ends the rounds whose bison is gone. */
	static void tick() {
		ROUNDS.values().removeIf(round -> {
			if (round.bison.isRemoved()) {
				round.tester.sendSystemMessage(Component.literal("Review round ended: the bison is gone."));
				return true;
			}
			round.advance();
			return false;
		});
	}

	Bison bison() {
		return bison;
	}

	/** An answer was recorded: if it is to the question asked, the round moves on (or ends after the last). */
	void answered(Question question, String answer) {
		if (!asked || question != questions.get(index)) {
			return;
		}
		if (!answer.equals(Question.SKIP)) {
			answered++;
		}
		index++;
		step = 0;
		stepTicks = 0;
		asked = false;
		if (index == questions.size()) {
			stop();
		} else {
			advance();
		}
	}

	/** Ends the round with its count and the place of the file. */
	void stop() {
		ROUNDS.remove(tester.getTextName(), this);
		tester.sendSystemMessage(Component.literal("Review round over: " + answered + " of " + questions.size()
				+ " questions answered. Answers are in " + Feedback.file().toAbsolutePath()));
	}

	/** Runs the current question's setup as far as its waits allow, and asks it once the setup is through. */
	private void advance() {
		if (asked) {
			return;
		}
		Question question = questions.get(index);
		while (step < question.setup().size()) {
			Step next = question.setup().get(step);
			if (next.isWait() && !next.over(bison, stepTicks)) {
				if (++stepTicks < WAIT_LIMIT) {
					return;
				}
				tester.sendSystemMessage(Component.literal("Setup gave up on '" + next + "'; asking anyway.")
						.withStyle(ChatFormatting.RED));
			}
			next.apply(bison);
			step++;
			stepTicks = 0;
		}
		asked = true;
		ask(question);
	}

	private void ask(Question question) {
		MutableComponent answers = Component.empty();
		for (String answer : question.answers()) {
			answers.append(button(answer, "/lab answer " + question.id() + " " + answer, false)).append(" ");
		}
		answers.append(button(Question.SKIP, "/lab answer " + question.id() + " " + Question.SKIP, false))
				.append("  ")
				.append(button("add a note", "/lab answer " + question.id() + " ", true));
		tester.sendSystemMessage(Component.literal("Question " + (index + 1) + "/" + questions.size() + " ("
				+ question.topic() + "): ").withStyle(ChatFormatting.GOLD).append(Component.literal(question.text())
				.withStyle(ChatFormatting.WHITE)));
		tester.sendSystemMessage(answers);
		tester.sendSystemMessage(Component.literal("To add a note, click 'add a note' and type the answer and the note"
				+ " after it, or after answering type /lab note <text>.").withStyle(ChatFormatting.GRAY));
	}

	/** A clickable answer: runs the command, or with {@code suggest} puts it in the chat line to finish. */
	private static Component button(String label, String command, boolean suggest) {
		ClickEvent click = suggest ? new ClickEvent.SuggestCommand(command) : new ClickEvent.RunCommand(command);
		return Component.literal("[" + label + "]").withStyle(style -> style.withColor(ChatFormatting.AQUA)
				.withClickEvent(click).withHoverEvent(new HoverEvent.ShowText(Component.literal(command))));
	}
}
