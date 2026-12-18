package brutalvanilla.objects;

/** Shrub trees ({@code tree}, {@code shrub}): a placeholder until the shape is built. */
final class ShrubGenerator {
	private ShrubGenerator() {
	}

	static GeneratedObject generate(Definition definition, ShrubParameters p, GenerationRequest request,
			double age) {
		throw new ObjectException(ObjectException.UNSUPPORTED_SHAPE, "shape not built yet: tree/shrub",
				"definition");
	}
}
