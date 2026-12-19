package brutalvanilla.objects;

/**
 * A definition or request the library cannot use, as a structured error: a stable {@code code}, a message for people
 * and the {@code path} of the offending JSON field (such as {@code parameters.boughs.reach[1]}, empty for the whole
 * input).
 */
public final class ObjectException extends RuntimeException {
	/** A request line or definition file is not JSON. */
	public static final String MALFORMED_JSON = "malformed_json";
	/** The definition is invalid. */
	public static final String INVALID_DEFINITION = "invalid_definition";
	/** The definition's family and shape have no generator. */
	public static final String UNSUPPORTED_SHAPE = "unsupported_shape";
	/** A request names a definition that is not loaded. */
	public static final String UNKNOWN_DEFINITION = "unknown_definition";
	/** The request is invalid (a missing or mistyped field, an unknown field, a form the definition lacks). */
	public static final String INVALID_REQUEST = "invalid_request";
	/** The seed is not a signed 64-bit integer. */
	public static final String INVALID_SEED = "invalid_seed";
	/** The age is missing, outside [0, 1] or given where it does not apply. */
	public static final String INVALID_AGE = "invalid_age";
	/** The environment has a key or value the shape does not know. */
	public static final String INVALID_ENVIRONMENT = "invalid_environment";

	private final String code;
	private final String path;

	public ObjectException(String code, String message, String path) {
		super(message);
		this.code = code;
		this.path = path;
	}

	public String code() {
		return code;
	}

	public String path() {
		return path;
	}

	/** This error with its path inside the field {@code prefix}. */
	public ObjectException within(String prefix) {
		ObjectException moved = new ObjectException(code, getMessage(), Fields.at(prefix, path));
		moved.setStackTrace(getStackTrace());
		return moved;
	}
}
