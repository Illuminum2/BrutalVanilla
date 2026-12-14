package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Loading the review questions: the lab's own file, and files that must fail at load. */
class QuestionTest {
	/** The lab's questions load, with hitbox and animation topics, setups as lab steps and yes / no by default. */
	@Test
	void labQuestionsLoad() {
		List<Question> questions = Question.load();
		assertTrue(questions.stream().filter(q -> q.topic().equals("hitbox")).count() >= 8, "hitbox questions");
		assertTrue(questions.stream().anyMatch(q -> q.topic().equals("animation")), "animation questions");
		Question sleep = questions.stream().filter(q -> q.id().equals("hitbox.sleep")).findFirst().orElseThrow();
		assertEquals(List.of(new Step("stand", ""), new Step("start", "sleep"), new Step("wait", "hold")),
				sleep.setup());
		assertEquals(List.of("yes", "no"), sleep.answers());
	}

	/** A question without setup has none; its own answers replace yes / no. */
	@Test
	void setupIsOptionalAndAnswersCanBeOwn() {
		Question q = parse("[{\"id\": \"a.b\", \"topic\": \"a\", \"text\": \"Which?\", \"answers\": [\"left\", \"right\"]}]")
				.getFirst();
		assertTrue(q.setup().isEmpty());
		assertEquals(List.of("left", "right"), q.answers());
	}

	/** Broken files fail at load, each with a message naming the problem. */
	@ParameterizedTest
	@ValueSource(strings = {
			"[{\"id\": \"a\", \"topic\": \"t\", \"text\": \"x\"",                                  // not JSON
			"{\"id\": \"a\", \"topic\": \"t\", \"text\": \"x\"}",                                  // not a list
			"[{\"id\": \"a\", \"topic\": \"t\", \"text\": \"x\", \"colour\": \"red\"}]",            // unknown field
			"[{\"id\": \"a\", \"topic\": \"t\"}]",                                                // no text
			"[{\"id\": \"A b\", \"topic\": \"t\", \"text\": \"x\"}]",                               // id not a word
			"[{\"id\": \"a\", \"topic\": \"t\", \"text\": \"x\"}, {\"id\": \"a\", \"topic\": \"t\", \"text\": \"y\"}]",
			"[{\"id\": \"a\", \"topic\": \"t\", \"text\": \"x\", \"setup\": [\"start fly\"]}]",     // unknown action
			"[{\"id\": \"a\", \"topic\": \"t\", \"text\": \"x\", \"setup\": [\"jump\"]}]",          // unknown step
			"[{\"id\": \"a\", \"topic\": \"t\", \"text\": \"x\", \"setup\": [\"wait later\"]}]",    // unknown wait
			"[{\"id\": \"a\", \"topic\": \"t\", \"text\": \"x\", \"answers\": [\"yes\", \"skip\"]}]",
			"[{\"id\": \"a\", \"topic\": \"t\", \"text\": \"x\", \"answers\": []}]"})
	void brokenFilesFail(String file) {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> parse(file));
		assertFalse(e.getMessage().isBlank());
	}

	private static List<Question> parse(String file) {
		return Question.parse(new StringReader(file), "test");
	}
}
