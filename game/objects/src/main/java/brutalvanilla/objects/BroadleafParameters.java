package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.Set;

/**
 * The parameters of a broadleaf tree ({@code tree}, {@code broadleaf}). A placeholder that reads an empty object until the
 * shape is built; see the README, "Adding a shape".
 */
public record BroadleafParameters() implements ShapeParameters {

	static BroadleafParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of());
		return new BroadleafParameters();
	}
}
