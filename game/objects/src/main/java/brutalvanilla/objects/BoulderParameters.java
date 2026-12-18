package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.Set;

/**
 * The parameters of a rounded boulder ({@code boulder}, {@code rounded}); see the README for each field.
 *
 * @param radius the horizontal semi-axes in blocks, each drawn from this range
 * @param squash the vertical semi-axis as a fraction of the larger horizontal one
 * @param roughness how far the surface wanders from the ellipsoid, as a fraction of its radius
 * @param fractured whether a flat broken face and a crack cut the mass
 * @param veinWidth the vein's thickness in blocks, 0 for none
 * @param inclusions the chance a block of the mass is an inclusion
 */
public record BoulderParameters(Range radius, Range squash, double roughness, boolean fractured, int veinWidth,
		double inclusions) implements ShapeParameters {

	static BoulderParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("radius", "squash", "roughness", "fractured", "vein_width", "inclusions"));
		return new BoulderParameters(
				f.range(f.required(json, "radius", path), Fields.at(path, "radius"), 0.5, 16),
				f.range(f.required(json, "squash", path), Fields.at(path, "squash"), 0.2, 2),
				f.number(f.required(json, "roughness", path), Fields.at(path, "roughness"), 0, 0.5),
				f.bool(f.required(json, "fractured", path), Fields.at(path, "fractured")),
				f.integer(f.required(json, "vein_width", path), Fields.at(path, "vein_width"), 0, 4),
				f.number(f.required(json, "inclusions", path), Fields.at(path, "inclusions"), 0, 1));
	}
}
