package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.Set;

/**
 * The parameters of a rainforest tree ({@code tree}, {@code rainforest}). A placeholder that reads an empty object until the
 * shape is built; see the README, "Adding a shape".
 */
public record RainforestParameters() implements ShapeParameters {

	static RainforestParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of());
		return new RainforestParameters();
	}
}
