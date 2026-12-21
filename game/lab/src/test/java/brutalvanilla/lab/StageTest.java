package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Reading stage pieces: defaults for what is left out, and parameters out of range or unknown refused. */
class StageTest {
	@Test
	void leftOutParametersTakeTheirDefaults() {
		Stage.Piece pool = piece("{\"piece\": \"pool\", \"depth\": 2}");
		assertEquals(new Stage.Piece("pool", Map.of("size", 5.0, "depth", 2.0)), pool);
	}

	@Test
	void carrionIsOneCarcassByDefault() {
		assertEquals(new Stage.Piece("carrion", Map.of("size", 1.0, "distance", 4.0)),
				piece("{\"piece\": \"carrion\", \"distance\": 4}"));
	}

	@Test
	void roofHeightGoesInHalfBlocks() {
		assertEquals(1.5, piece("{\"piece\": \"roof\", \"height\": 1.5}").values().get("height"));
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"{\"piece\": \"lava\"}",                     // unknown piece
			"{\"size\": 3}",                             // no piece
			"{\"piece\": \"pool\", \"depth\": 3}",       // deeper than the pad
			"{\"piece\": \"pool\", \"size\": 2.5}",      // not whole blocks
			"{\"piece\": \"roof\", \"height\": 1.25}",   // not half blocks
			"{\"piece\": \"wall\", \"width\": 3}",       // unknown parameter
			"{\"piece\": \"trees\", \"count\": \"two\"}", // not a number
			"{\"piece\": \"ledge\", \"distance\": 9}",   // off the pad
			"{\"piece\": \"carcass\"}",                  // not the carrion mark
	})
	void badPiecesFail(String json) {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> piece(json));
		assertTrue(e.getMessage().startsWith("test"), e.getMessage());
	}

	private static Stage.Piece piece(String json) {
		return Stage.piece(JsonParser.parseString(json), "test");
	}
}
