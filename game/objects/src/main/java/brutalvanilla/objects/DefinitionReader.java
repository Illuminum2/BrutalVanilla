package brutalvanilla.objects;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Set;
import java.util.regex.Pattern;

/** Reads and validates a definition from JSON; errors carry the path of the offending field. */
public final class DefinitionReader {
	/** The definition format version this library reads. */
	public static final int VERSION = 1;

	private static final Fields FIELDS = new Fields(ObjectException.INVALID_DEFINITION);
	private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
	private static final Set<String> KEYS = Set.of("version", "id", "family", "shape", "parameters", "materials",
			"fallen");

	private DefinitionReader() {
	}

	/** The definition in {@code json}; {@code path} prefixes error paths (empty for a definition file). */
	public static Definition read(JsonElement json, String path) {
		JsonObject object = FIELDS.object(json, path);
		FIELDS.only(object, path, KEYS);
		String versionPath = Fields.at(path, "version");
		int version = FIELDS.integer(FIELDS.required(object, "version", path), versionPath, 0, Integer.MAX_VALUE);
		if (version != VERSION) {
			throw FIELDS.error(versionPath, "unsupported definition version " + version + "; this library reads "
					+ VERSION);
		}
		String idPath = Fields.at(path, "id");
		String id = FIELDS.string(FIELDS.required(object, "id", path), idPath);
		if (!ID.matcher(id).matches()) {
			throw FIELDS.error(idPath, "an ID is namespace:name in lower case, got " + id);
		}
		String family = FIELDS.string(FIELDS.required(object, "family", path), Fields.at(path, "family"));
		String shape = FIELDS.string(FIELDS.required(object, "shape", path), Fields.at(path, "shape"));
		String parametersPath = Fields.at(path, "parameters");
		JsonObject parameters = FIELDS.object(FIELDS.required(object, "parameters", path), parametersPath);
		ShapeParameters shapeParameters = switch (family + "/" + shape) {
			case "tree/conifer" -> ConiferParameters.read(FIELDS, parameters, parametersPath);
			case "tree/broadleaf" -> BroadleafParameters.read(FIELDS, parameters, parametersPath);
			case "tree/rainforest" -> RainforestParameters.read(FIELDS, parameters, parametersPath);
			case "tree/stilt" -> StiltParameters.read(FIELDS, parameters, parametersPath);
			case "tree/umbrella" -> UmbrellaParameters.read(FIELDS, parameters, parametersPath);
			case "tree/bottle" -> BottleParameters.read(FIELDS, parameters, parametersPath);
			case "tree/shrub" -> ShrubParameters.read(FIELDS, parameters, parametersPath);
			case "boulder/rounded" -> BoulderParameters.read(FIELDS, parameters, parametersPath);
			case "boulder/fieldstone" -> FieldstoneParameters.read(FIELDS, parameters, parametersPath);
			default -> throw new ObjectException(ObjectException.UNSUPPORTED_SHAPE, "no generator for family "
					+ family + " and shape " + shape + "; supported: tree/conifer, tree/broadleaf, tree/rainforest, "
					+ "tree/stilt, tree/umbrella, tree/bottle, tree/shrub, boulder/rounded, boulder/fieldstone",
					Fields.at(path, "shape"));
		};
		String materialsPath = Fields.at(path, "materials");
		JsonObject materials = object.has("materials") ? FIELDS.object(object.get("materials"), materialsPath) : null;
		FallenParameters fallen = null;
		if (object.has("fallen")) {
			String fallenPath = Fields.at(path, "fallen");
			if (!family.equals("tree")) {
				throw FIELDS.error(fallenPath, "only a tree species has a fallen form");
			}
			fallen = FallenParameters.read(FIELDS, FIELDS.object(object.get("fallen"), fallenPath), fallenPath);
		}
		return new Definition(version, id, family, shape, shapeParameters,
				Roles.resolve(FIELDS, family, materials, materialsPath), fallen);
	}
}
