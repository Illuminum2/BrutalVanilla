package brutalvanilla.objects;

/** Stilt trees ({@code tree}, {@code stilt}): a placeholder until the shape is built. */
final class StiltGenerator {
	private StiltGenerator() {
	}

	static GeneratedObject generate(Definition definition, StiltParameters p, GenerationRequest request,
			double age) {
		throw new ObjectException(ObjectException.UNSUPPORTED_SHAPE, "shape not built yet: tree/stilt",
				"definition");
	}
}
