package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.Set;

/**
 * The parameters of a shrub tree ({@code tree}, {@code shrub}). A placeholder that reads an empty object until the
 * shape is built; see the README, "Adding a shape".
 */
public record ShrubParameters() implements ShapeParameters {

	static ShrubParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of());
		return new ShrubParameters();
	}
}
