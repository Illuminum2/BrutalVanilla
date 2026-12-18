package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.Set;

/**
 * The parameters of a stilt tree ({@code tree}, {@code stilt}). A placeholder that reads an empty object until the
 * shape is built; see the README, "Adding a shape".
 */
public record StiltParameters() implements ShapeParameters {

	static StiltParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of());
		return new StiltParameters();
	}
}
