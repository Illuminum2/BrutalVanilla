package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Standing trees that tests sweep: every age step and the last age before it, so a stage's start has both sides. */
final class Trees {
	static final List<Map<String, String>> STANDS = List.of(Map.of(), Map.of(TreeGenerator.STAND, "sheltered_stand"));
	/** The bundled species' stages all start at a multiple of 1 / 20. */
	private static final int AGE_STEPS = 20;

	private Trees() {
	}

	static List<GenerationRequest> standing(String definition, Map<String, String> environment, List<Long> seeds) {
		List<GenerationRequest> requests = new ArrayList<>();
		for (long seed : seeds) {
			for (int step = 0; step <= AGE_STEPS; step++) {
				double age = (double) step / AGE_STEPS;
				if (step > 0) {
					requests.add(standing(definition, seed, Math.nextDown(age), environment));
				}
				requests.add(standing(definition, seed, age, environment));
			}
		}
		return requests;
	}

	private static GenerationRequest standing(String definition, long seed, double age,
			Map<String, String> environment) {
		return new GenerationRequest(definition, seed, age, environment, Form.STANDING, null);
	}
}
