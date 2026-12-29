package brutalvanilla.kit;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * Whether a feed behaviour's declared source may be eaten where the animal stands (#377), from explicit
 * observations: it never looks at the world itself. The caller says which zone the animal is in and which food it
 * sees there; this decides from the plan's {@code [[diet]]} and the source's zones in {@code style/sources.toml}.
 *
 * <p>It replaces only the {@code grass} input of {@link GroundPlan#choose}: hunger thresholds and the priority of rest
 * stay there. For grass it answers as {@link GroundSite#food} does by default when the integration reports a grass
 * block under the feet as {@code new Observation("grass", "ground")}. It does not choose among several feeds, map
 * sources to blocks, spawn food, fish or weigh nutrition. Which blocks count as which source, and how a zone is read
 * from the world, are inputs the integration must supply.
 */
public final class GroundFood {
	/** A source of {@code style/sources.toml}: its name and the zones it is found in ({@code where}). */
	public record Source(String name, Set<String> where) {
		public Source {
			where = Set.copyOf(where);
		}
	}

	/** A source entry of the plan's {@code [[diet]]}; {@code where} narrows the source's zones, null keeps them. */
	public record Diet(String source, @Nullable Set<String> where) {
		public Diet {
			where = where == null ? null : Set.copyOf(where);
		}
	}

	/** Food of one source the integration observed in one zone, where the animal stands. */
	public record Observation(String source, String zone) {}

	/** The answer: whether it may feed here, and why, worded for the review's {@code reason}. */
	public record Decision(boolean eligible, String reason) {}

	private final Map<String, Diet> diet;

	/** {@code diet}: the plan's source entries; animal entries ({@code takes}) are not food here and are left out. */
	public GroundFood(List<Diet> diet) {
		this.diet = diet.stream().collect(Collectors.toUnmodifiableMap(Diet::source, d -> d));
	}

	/**
	 * Whether the animal, in {@code zone} and seeing {@code seen}, may feed on {@code requested}, the source its feed
	 * behaviour names. In order: the source must be in its diet, the zone among the source's zones as the diet
	 * narrows them, and food of that source observed in that zone.
	 *
	 * @throws IllegalArgumentException when the diet narrows the source to a zone it is never found in: invalid plan
	 *                                  data, which the checker should have refused
	 */
	public Decision decide(Source requested, String zone, List<Observation> seen) {
		String name = requested.name();
		Diet entry = diet.get(name);
		if (entry == null) {
			return new Decision(false, name + " not in its diet");
		}
		if (entry.where() != null && !requested.where().containsAll(entry.where())) {
			throw new IllegalArgumentException("diet " + name + " where " + sorted(entry.where())
					+ " outside the source's zones " + sorted(requested.where()));
		}
		if (!requested.where().contains(zone)) {
			return new Decision(false, name + " not in " + zone);
		}
		if (entry.where() != null && !entry.where().contains(zone)) {
			return new Decision(false, "its diet takes " + name + " only in " + String.join(", ", sorted(entry.where())));
		}
		boolean here = seen.stream().anyMatch(o -> o.source().equals(name) && o.zone().equals(zone));
		return new Decision(here, (here ? "" : "no ") + name + " here");
	}

	/** The zones it takes {@code requested} in: the source's, as the diet narrows them. */
	Set<String> zones(Source requested) {
		Diet entry = diet.get(requested.name());
		return entry == null || entry.where() == null ? requested.where() : entry.where();
	}

	private static TreeSet<String> sorted(Set<String> zones) {
		return new TreeSet<>(zones);
	}
}
