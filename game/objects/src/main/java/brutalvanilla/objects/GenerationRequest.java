package brutalvanilla.objects;

import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * The inputs of one object: the same inputs give the same blocks in the game and in review.
 *
 * @param definition the definition's ID, such as {@code aoa:fir}
 * @param seed the seed
 * @param age a tree's age in [0, 1]. A standing tree needs one; a fallen tree, stump or broken trunk takes the age the
 *        tree had reached, or null to draw a mature or old one; null for other objects
 * @param environment environmental inputs; empty for the open form
 * @param form the definition's shape or its fallen tree, stump or broken trunk
 * @param condition the condition of a fallen tree, stump or broken trunk; null to draw it from the species' weights
 */
public record GenerationRequest(String definition, long seed, @Nullable Double age, Map<String, String> environment,
		Form form, @Nullable Condition condition) {

	public GenerationRequest {
		environment = Map.copyOf(environment);
	}

	/** A request for a definition's own shape in an empty environment. */
	public static GenerationRequest of(String definition, long seed, @Nullable Double age) {
		return new GenerationRequest(definition, seed, age, Map.of(), Form.STANDING, null);
	}
}
