package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Loading scene files: the lab's own, a minimal one, and broken ones that must fail at load. */
class SceneTest {
	/** The lab's scenes load: setups as lab steps, the roof scene with its stage, cameras where given. */
	@Test
	void labScenesLoad() {
		List<Scene> scenes = Scene.defaults();
		assertTrue(scenes.size() >= 10, "scenes");
		Scene asleep = byId(scenes, "asleep");
		assertEquals(List.of(new Step("stand", ""), new Step("start", "sleep"), new Step("wait", "hold")),
				asleep.setup());
		assertEquals(Scene.Camera.SIDE, asleep.camera());
		assertEquals("roof", byId(scenes, "stand-up").stage().getFirst().name());
		assertEquals(Scene.Camera.FRONT, parse("[{\"id\": \"a\", \"title\": \"A\", \"what\": \"x\", \"camera\": \"front\","
				+ " \"questions\": [{\"id\": \"q\", \"text\": \"?\"}]}]").getFirst().camera());
	}

	@ParameterizedTest
	@ValueSource(strings = {"auto", "auto sleep", "season", "season mast", "expect", "expect sleepy", "wait 2147483648", "walk Infinity", "hurry 1e40",
			"threat", "threat 0.5", "approach 25", "hit wolf", "remove 1", "expect calmly", "behaves", "behaves Graze"})
	void rejectsInvalidSteps(String step) {
		assertThrows(IllegalArgumentException.class, () -> Step.parse(step, LabMobs.rig("bison")));
	}

	/** Stage, setup and camera are optional: none, none and the side. */
	@Test
	void minimalSceneHasDefaults() {
		Scene scene = parse("[{\"id\": \"a\", \"title\": \"A\", \"what\": \"x\","
				+ " \"questions\": [{\"id\": \"q\", \"text\": \"Fine?\"}]}]").getFirst();
		assertTrue(scene.stage().isEmpty());
		assertTrue(scene.setup().isEmpty());
		assertEquals(Scene.Camera.SIDE, scene.camera());
		assertEquals(List.of(new Scene.Question("q", "Fine?")), scene.questions());
	}

	/** A scene may name another mob of the lab; its steps are checked against that mob's clips. */
	@Test
	void sceneNamesItsMob() {
		String scene = "[{\"id\": \"a\", \"title\": \"A\", \"what\": \"x\", \"mob\": \"%s\", \"setup\": [\"start %s\"],"
				+ " \"questions\": [{\"id\": \"q\", \"text\": \"?\"}]}]";
		assertEquals("musk_ox", parse(scene.formatted("musk_ox", "warn")).getFirst().mob());
		assertThrows(IllegalArgumentException.class, () -> parse(scene.formatted("musk_ox", "wallow")));
		assertThrows(IllegalArgumentException.class, () -> parse(scene.formatted("unicorn", "sleep")));
	}

	/** Broken files fail at load, each with a message naming the problem. */
	@ParameterizedTest
	@ValueSource(strings = {
			"[{\"id\": \"a\"",                                                                       // not JSON
			"[]",                                                                                    // no scene
			"{\"id\": \"a\"}",                                                                       // not a list
			"[{\"id\": \"a\", \"what\": \"x\", \"questions\": [{\"id\": \"q\", \"text\": \"?\"}]}]",       // no title
			"[{\"id\": \"A b\", \"title\": \"A\", \"what\": \"x\", \"questions\": [{\"id\": \"q\", \"text\": \"?\"}]}]",
			"[{\"id\": \"a\", \"title\": \"A\", \"what\": \"x\", \"questions\": []}]",                  // no question
			"[{\"id\": \"a\", \"title\": \"A\", \"what\": \"x\", \"questions\": [{\"id\": \"q\", \"text\": \"?\"},"
					+ " {\"id\": \"q\", \"text\": \"?\"}]}]",                                       // question twice
			"[{\"id\": \"a\", \"title\": \"A\", \"what\": \"x\", \"questions\": [{\"id\": \"q\", \"text\": \"?\"}]},"
					+ " {\"id\": \"a\", \"title\": \"A\", \"what\": \"x\", \"questions\": [{\"id\": \"q\", \"text\": \"?\"}]}]",
			"[{\"id\": \"a\", \"title\": \"A\", \"what\": \"x\", \"setup\": [\"fly\"],"
					+ " \"questions\": [{\"id\": \"q\", \"text\": \"?\"}]}]",                       // unknown step
			"[{\"id\": \"a\", \"title\": \"A\", \"what\": \"x\", \"camera\": \"below\","
					+ " \"questions\": [{\"id\": \"q\", \"text\": \"?\"}]}]",                       // unknown camera
			"[{\"id\": \"a\", \"title\": \"A\", \"what\": \"x\", \"colour\": \"red\","
					+ " \"questions\": [{\"id\": \"q\", \"text\": \"?\"}]}]",                       // unknown field
			"[{\"id\": \"a\", \"title\": \"A\", \"what\": \"x\", \"stage\": [{\"piece\": \"lava\"}],"
					+ " \"questions\": [{\"id\": \"q\", \"text\": \"?\"}]}]",                       // unknown piece
	})
	void brokenFilesFail(String json) {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> parse(json));
		assertTrue(e.getMessage().startsWith("test"), e.getMessage());
	}

	private static List<Scene> parse(String json) {
		return Scene.parse(new StringReader(json), "test");
	}

	private static Scene byId(List<Scene> scenes, String id) {
		return scenes.stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow();
	}
}
