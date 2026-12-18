package brutalvanilla.objects;

/** Rainforest trees ({@code tree}, {@code rainforest}): a placeholder until the shape is built. */
final class RainforestGenerator {
	private RainforestGenerator() {
	}

	static GeneratedObject generate(Definition definition, RainforestParameters p, GenerationRequest request,
			double age) {
		throw new ObjectException(ObjectException.UNSUPPORTED_SHAPE, "shape not built yet: tree/rainforest",
				"definition");
	}
}
