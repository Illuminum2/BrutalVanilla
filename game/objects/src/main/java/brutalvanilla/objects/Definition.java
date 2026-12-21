package brutalvanilla.objects;

import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * A validated object definition (contract: architecture/interfaces/objects.md in AOA). Read one from JSON with
 * {@link DefinitionReader}.
 *
 * @param version the definition format version, independent of the library revision
 * @param id the ID requests name, such as {@code aoa:fir}
 * @param family {@code tree} or {@code boulder}
 * @param shape the family's shape, such as {@code conifer}
 * @param parameters the shape's parameters
 * @param materials the material role of each of the family's slots, defaults filled in
 * @param fallen a species' fallen tree, or null
 */
public record Definition(int version, String id, String family, String shape, ShapeParameters parameters,
		Map<String, String> materials, @Nullable FallenParameters fallen) {

	/** The weights of a broken tree's conditions for a species without a fallen form. */
	private static final Map<Condition, Double> CONDITIONS = Map.of(Condition.FRESH, 0.25, Condition.WEATHERED, 0.5,
			Condition.DECAYED, 0.25);

	public Definition {
		materials = Map.copyOf(materials);
	}

	/** The weight of each condition a dead tree of the species is found in. */
	Map<Condition, Double> conditions() {
		return fallen == null ? CONDITIONS : fallen.conditions();
	}

	/** The material role of {@code slot}, such as {@code wood} for {@code trunk}. */
	public String role(String slot) {
		String role = materials.get(slot);
		if (role == null) {
			throw new IllegalArgumentException(id + " has no material slot " + slot);
		}
		return role;
	}

	/** Whether it has a trunk that can break or be cut to a stump; a boulder and a shrub have none. */
	boolean hasTrunk() {
		return family.equals("tree") && !(parameters instanceof ShrubParameters);
	}
}
