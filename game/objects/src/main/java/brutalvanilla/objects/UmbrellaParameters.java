package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.Set;

/**
 * The parameters of a umbrella tree ({@code tree}, {@code umbrella}). A placeholder that reads an empty object until the
 * shape is built; see the README, "Adding a shape".
 */
public record UmbrellaParameters() implements ShapeParameters {

	static UmbrellaParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of());
		return new UmbrellaParameters();
	}
}
