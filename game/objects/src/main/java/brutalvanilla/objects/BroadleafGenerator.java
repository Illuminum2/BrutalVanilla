package brutalvanilla.objects;

/** Broadleaf trees ({@code tree}, {@code broadleaf}): a placeholder until the shape is built. */
final class BroadleafGenerator {
	private BroadleafGenerator() {
	}

	static GeneratedObject generate(Definition definition, BroadleafParameters p, GenerationRequest request,
			double age) {
		throw new ObjectException(ObjectException.UNSUPPORTED_SHAPE, "shape not built yet: tree/broadleaf",
				"definition");
	}
}
