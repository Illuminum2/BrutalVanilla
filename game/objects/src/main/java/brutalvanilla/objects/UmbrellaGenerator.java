package brutalvanilla.objects;

/** Umbrella trees ({@code tree}, {@code umbrella}): a placeholder until the shape is built. */
final class UmbrellaGenerator {
	private UmbrellaGenerator() {
	}

	static GeneratedObject generate(Definition definition, UmbrellaParameters p, GenerationRequest request,
			double age) {
		throw new ObjectException(ObjectException.UNSUPPORTED_SHAPE, "shape not built yet: tree/umbrella",
				"definition");
	}
}
