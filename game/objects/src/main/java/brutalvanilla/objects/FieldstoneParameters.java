package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The parameters of a fieldstone ({@code boulder}, {@code fieldstone}); see the README for each field.
 *
 * @param size the length of the longest side in blocks; small stones are the more common
 * @param outlines the weight of each outline
 * @param sunk the share of the height below ground
 * @param roughness how far the surface wanders from the outline, as a fraction of its radius
 * @param vein the share of the blocks in patches of the second stone
 * @param inclusion the share of the blocks in patches of the third stone, 0 for none
 */
public record FieldstoneParameters(Range size, Map<Outline, Double> outlines, Range sunk, double roughness, Range vein,
		Range inclusion) implements ShapeParameters {
	/** What a stone looks like from the side. */
	public enum Outline {
		/** As wide as high, without corners. */
		ROUNDED,
		/** Long, flat and tilted. */
		SLAB,
		/** Rising from a low edge to a high one. */
		WEDGE,
		/** Rounded, with a gap from the top down to the ground. */
		SPLIT
	}

	public FieldstoneParameters {
		outlines = Map.copyOf(outlines);
	}

	static FieldstoneParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("size", "outlines", "sunk", "roughness", "vein", "inclusion"));
		String outlinesPath = Fields.at(path, "outlines");
		JsonObject given = f.object(f.required(json, "outlines", path), outlinesPath);
		Map<Outline, Double> outlines = new EnumMap<>(Outline.class);
		for (Outline outline : Outline.values()) {
			String name = outline.name().toLowerCase(Locale.ROOT);
			if (given.has(name)) {
				outlines.put(outline, f.number(given.get(name), Fields.at(outlinesPath, name), 0, 1000));
			}
		}
		f.only(given, outlinesPath, Set.of("rounded", "slab", "wedge", "split"));
		if (outlines.values().stream().mapToDouble(Double::doubleValue).sum() <= 0) {
			throw f.error(outlinesPath, "at least one outline needs a weight above 0");
		}
		return new FieldstoneParameters(f.range(f.required(json, "size", path), Fields.at(path, "size"), 1, 16),
				outlines, f.range(f.required(json, "sunk", path), Fields.at(path, "sunk"), 0, 0.6),
				f.number(f.required(json, "roughness", path), Fields.at(path, "roughness"), 0, 0.5),
				f.range(f.required(json, "vein", path), Fields.at(path, "vein"), 0, 0.5),
				f.range(f.required(json, "inclusion", path), Fields.at(path, "inclusion"), 0, 0.4));
	}
}
