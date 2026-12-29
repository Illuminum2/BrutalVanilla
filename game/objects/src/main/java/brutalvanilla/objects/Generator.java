package brutalvanilla.objects;

import java.util.Optional;

/**
 * Generates objects: the same definition and request give the same local geometry in the game, in review and in
 * tests. The game calls it in memory; only review and tests serialize the result.
 */
public final class Generator {
	/** The generation revision: raised whenever the same inputs give different geometry. */
	public static final int REVISION = 5;

	private final Definitions definitions;

	public Generator(Definitions definitions) {
		this.definitions = definitions;
	}

	/** The object of {@code request}; invalid input is an {@link ObjectException} with the request field's path. */
	public GeneratedObject generate(GenerationRequest request) {
		Definition definition = definitions.get(request.definition());
		if (request.form() == Form.FALLEN) {
			FallenParameters fallen = definition.fallen();
			if (fallen == null) {
				throw new ObjectException(ObjectException.INVALID_REQUEST, definition.id() + " has no fallen form",
						"form");
			}
			requireEmptyEnvironment(request, "a fallen tree");
			return FallenTreeGenerator.generate(definition, fallen, former(definition, request), request);
		}
		if (request.form() == Form.STUMP || request.form() == Form.BROKEN) {
			if (!definition.hasTrunk()) {
				throw new ObjectException(ObjectException.INVALID_REQUEST, definition.id() + " has no "
						+ request.form().id() + " form", "form");
			}
			requireEmptyEnvironment(request, "a broken tree");
			return BrokenTreeGenerator.generate(definition, former(definition, request), request);
		}
		requireNoCondition(request);
		return standing(definition, request);
	}

	/**
	 * The proportions {@link #generate} would build {@code request} from, without building it; invalid input is the
	 * same {@link ObjectException}. Empty for what only the built object tells: a fallen tree, stump or broken trunk,
	 * and a boulder.
	 */
	public Optional<TreeProportions> proportions(GenerationRequest request) {
		Definition definition = definitions.get(request.definition());
		if (request.form() != Form.STANDING) {
			return Optional.empty();
		}
		requireNoCondition(request);
		return switch (definition.parameters()) {
			case ConiferParameters conifer -> Optional.of(ConiferProportions.of(conifer, request,
					requireAge(request)));
			case BroadleafParameters broadleaf -> Optional.of(new BroadleafProportions(broadleaf, request,
					requireAge(request)));
			case RainforestParameters rainforest -> Optional.of(new RainforestProportions(rainforest, request,
					requireAge(request)));
			case StiltParameters stilt -> Optional.of(new StiltProportions(stilt, request, requireAge(request)));
			case BottleParameters bottle -> Optional.of(new BottleProportions(bottle, request, requireAge(request)));
			case UmbrellaParameters umbrella -> Optional.of(new UmbrellaProportions(umbrella, request,
					requireAge(request)));
			case ShrubParameters shrub -> Optional.of(new ShrubProportions(shrub, request, requireAge(request)));
			case BoulderParameters boulder -> Optional.empty();
			case FieldstoneParameters fieldstone -> Optional.empty();
		};
	}

	/** The standing tree that the dead form {@code request} asks for is cut out of. */
	private static FormerTree former(Definition definition, GenerationRequest request) {
		if (request.age() != null) {
			requireAge(request);
		}
		return new FormerTree(definition, standing(definition, FormerTree.standing(request)));
	}

	/** The definition's own shape. */
	private static GeneratedObject standing(Definition definition, GenerationRequest request) {
		return switch (definition.parameters()) {
			case ConiferParameters conifer -> TreeGenerator.generate(definition, conifer, request, requireAge(request));
			case BroadleafParameters broadleaf -> BroadleafGenerator.generate(definition, broadleaf, request,
					requireAge(request));
			case RainforestParameters rainforest -> RainforestGenerator.generate(definition, rainforest, request,
					requireAge(request));
			case StiltParameters stilt -> StiltGenerator.generate(definition, stilt, request, requireAge(request));
			case BottleParameters bottle -> BottleGenerator.generate(definition, bottle, request, requireAge(request));
			case UmbrellaParameters umbrella -> UmbrellaGenerator.generate(definition, umbrella, request,
					requireAge(request));
			case ShrubParameters shrub -> ShrubGenerator.generate(definition, shrub, request, requireAge(request));
			case BoulderParameters boulder -> {
				requireNoAge(request, "a boulder");
				requireEmptyEnvironment(request, "a boulder");
				yield BoulderGenerator.generate(definition, boulder, request);
			}
			case FieldstoneParameters fieldstone -> {
				requireNoAge(request, "a boulder");
				requireEmptyEnvironment(request, "a boulder");
				yield FieldstoneGenerator.generate(definition, fieldstone, request);
			}
		};
	}

	private static void requireNoCondition(GenerationRequest request) {
		if (request.condition() != null) {
			throw new ObjectException(ObjectException.INVALID_REQUEST, "the standing form has no condition",
					"condition");
		}
	}

	private static double requireAge(GenerationRequest request) {
		Double age = request.age();
		if (age == null) {
			throw new ObjectException(ObjectException.INVALID_AGE, "a standing tree needs an age in [0, 1]", "age");
		}
		if (!(age >= 0 && age <= 1)) {
			throw new ObjectException(ObjectException.INVALID_AGE, "age must be in [0, 1], got " + age, "age");
		}
		return age;
	}

	private static void requireNoAge(GenerationRequest request, String what) {
		if (request.age() != null) {
			throw new ObjectException(ObjectException.INVALID_AGE, what + " has no age", "age");
		}
	}

	private static void requireEmptyEnvironment(GenerationRequest request, String what) {
		request.environment().keySet().stream().sorted().findFirst().ifPresent(key -> {
			throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, what + " reads no environment",
					Fields.at("environment", key));
		});
	}
}
