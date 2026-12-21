package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.objects.TreeProportions.Clump;
import brutalvanilla.objects.TreeProportions.Column;
import java.io.File;
import java.lang.reflect.Constructor;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** A tree's proportions, asked for on their own, are those of the object generated from the same request. */
class TreeProportionsTest {
	private static final List<String> CONIFERS = List.of("aoa:fir", "aoa:white_spruce", "aoa:spruce",
			"aoa:black_spruce", "aoa:balsam_fir", "aoa:larch", "aoa:sitka_spruce", "aoa:western_hemlock",
			"aoa:douglas_fir", "aoa:siberian_larch");
	private static final List<String> STILTS = List.of("aoa:mangrove", "aoa:mangrove_apple");
	private static final String ACACIA = "aoa:acacia";
	private static final List<String> BROADLEAVES = List.of("aoa:aspen", "aoa:english_oak", "aoa:poplar",
			"aoa:silver_birch", "aoa:southern_magnolia", "aoa:swamp_oak", "aoa:white_oak",
			"aoa:japanese_mountain_cherry", "aoa:darwin_woollybutt");
	private static final List<String> SPECIES = Stream.of(CONIFERS, List.of("aoa:kapok", "aoa:baobab", "aoa:cacao", "aoa:gambel_oak", ACACIA),
			STILTS, BROADLEAVES).flatMap(List::stream).toList();
	private static final List<Long> SEEDS = List.of(482917362L, -7L, 1L, 2L, 3L, 20L);

	@Test
	void heightCrownBaseAndFootAreTheObjects() {
		for (String species : SPECIES) {
			for (GenerationRequest request : requests(species)) {
				TreeProportions tree = Examples.BUNDLED.proportions(request).orElseThrow();
				GeneratedObject object = Examples.BUNDLED.generate(request);
				assertEquals(foot(object), tree.foot(), () -> "foot, " + request);
				// A stilt tree's lowest limb may start inside the trunk; pads hang under an acacia's disc.
				int limbSlack = STILTS.contains(species) ? 1 : species.equals(ACACIA) ? 2 : 0;
				assertEquals(crownBase(object), tree.crownBase(), limbSlack, () -> "crown base, " + request);
				int slack = CONIFERS.contains(species) ? 0 : 2;
				assertEquals(object.measures().get("height"), tree.height(), slack, () -> "height, " + request);
			}
		}
	}

	/** Every clump has its leaves, no leaf lies far from all of them, and the crown spreads as far as they do. */
	@Test
	void theLeavesGrowAroundTheClumps() {
		for (String species : SPECIES) {
			// A broadleaf's one envelope joins its clumps and reaches out between them.
			double between = BROADLEAVES.contains(species) ? 3.5 : 2;
			for (GenerationRequest request : requests(species)) {
				List<Clump> crown = Examples.BUNDLED.proportions(request).orElseThrow().crown();
				GeneratedObject object = Examples.BUNDLED.generate(request);
				List<Block> leaves = object.tree().foliage().stream().map(object.blocks()::get).toList();
				for (Clump clump : crown) {
					assertTrue(leaves.stream().anyMatch(leaf -> Math.hypot(beside(leaf, clump), leaf.y() - clump.y())
							< clump.radius() + 2), () -> clump + " has no leaves, " + request);
				}
				if (!crown.isEmpty()) {
					assertTrue(leaves.stream().allMatch(leaf -> crown.stream().anyMatch(clump -> beside(leaf, clump)
							<= clump.radius() + between)), () -> "a leaf lies outside the crown, " + request);
					double spread = leaves.stream().mapToDouble(leaf -> Math.hypot(leaf.x(), leaf.z())).max()
							.orElseThrow();
					assertEquals(crown.stream().mapToDouble(clump -> Math.hypot(clump.x(), clump.z())
							+ clump.radius()).max().orElseThrow(), spread, 1.5, () -> "spread, " + request);
				}
			}
		}
	}

	/** A tier's clump is at its height and as wide as its longest bough, to the block that bough ends in. */
	@Test
	void aConifersCrownIsItsTiers() {
		for (String species : CONIFERS) {
			for (GenerationRequest request : requests(species)) {
				List<Clump> crown = Examples.BUNDLED.proportions(request).orElseThrow().crown();
				GeneratedObject object = Examples.BUNDLED.generate(request);
				Map<Integer, Double> reaches = tierReaches(object);
				assertEquals(reaches.keySet(), crown.stream().map(clump -> (int) clump.y()).collect(Collectors.toSet()),
						() -> "tiers, " + request);
				for (Clump clump : crown) {
					double reach = reaches.get((int) clump.y());
					assertTrue(reach <= Math.max(1, clump.radius()) && reach > clump.radius() - 1,
							() -> "a tier reaches " + reach + " for " + clump + ", " + request);
				}
			}
		}
	}

	/** The proportions are worked out on their own: none of the classes a built object is made of is even loaded. */
	@Test
	void askingBuildsNothing() throws Exception {
		Set<String> building = Set.of("Geometry", "Block", "Branch", "TreeStructure", "Attachment", "GeneratedObject");
		assertEquals(Set.of(), loadedBy(AskProportions.class, building));
		assertEquals(building, loadedBy(Generate.class, building), "the generator does load them");
	}

	@Test
	void theInputErrorsAreTheGenerators() {
		for (String species : SPECIES) {
			for (GenerationRequest request : List.of(GenerationRequest.of(species, 1, null),
					GenerationRequest.of(species, 1, 1.5),
					new GenerationRequest(species, 1, 1.0, Map.of("stand", "nowhere"), Form.STANDING, null),
					new GenerationRequest(species, 1, 1.0, Map.of("soil", "wet"), Form.STANDING, null))) {
				ObjectException expected = assertThrows(ObjectException.class,
						() -> Examples.BUNDLED.generate(request));
				ObjectException actual = assertThrows(ObjectException.class,
						() -> Examples.BUNDLED.proportions(request));
				assertEquals(expected.getMessage(), actual.getMessage());
			}
		}
	}

	@Test
	void whatOnlyTheBuiltObjectTellsHasNone() {
		for (Form form : List.of(Form.FALLEN, Form.STUMP, Form.BROKEN)) {
			GenerationRequest request = new GenerationRequest("aoa:fir", 1, null, Map.of(), form, null);
			assertEquals(Optional.empty(), Examples.BUNDLED.proportions(request));
		}
		assertEquals(Optional.empty(), Examples.BUNDLED.proportions(GenerationRequest.of("aoa:mixed_boulder", 1,
				null)));
	}

	/** Asks every species for everything its proportions give. */
	static final class AskProportions implements Runnable {
		@Override
		public void run() {
			Generator generator = new Generator(Definitions.bundled());
			for (String species : SPECIES) {
				TreeProportions tree = generator.proportions(GenerationRequest.of(species, 1, 1.0)).orElseThrow();
				if (tree.height() <= tree.crownBase() || tree.crown().isEmpty() || tree.foot().isEmpty()) {
					throw new IllegalStateException(species + " has no proportions");
				}
			}
		}
	}

	static final class Generate implements Runnable {
		@Override
		public void run() {
			new Generator(Definitions.bundled()).generate(GenerationRequest.of("aoa:fir", 1, 1.0));
		}
	}

	/** Which of the library's classes are loaded when a task runs in a class loader of its own. */
	private static Set<String> loadedBy(Class<? extends Runnable> task, Set<String> classes) throws Exception {
		String library = Generator.class.getPackageName() + ".";
		Set<String> loaded = new HashSet<>();
		List<URL> path = new ArrayList<>();
		for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
			path.add(Path.of(entry).toUri().toURL());
		}
		try (URLClassLoader own = new URLClassLoader(path.toArray(URL[]::new), ClassLoader.getPlatformClassLoader()) {
			@Override
			protected Class<?> findClass(String name) throws ClassNotFoundException {
				if (name.startsWith(library)) {
					loaded.add(name.substring(library.length()));
				}
				return super.findClass(name);
			}
		}) {
			Constructor<?> constructor = own.loadClass(task.getName()).getDeclaredConstructor();
			constructor.setAccessible(true);
			((Runnable) constructor.newInstance()).run();
		}
		loaded.retainAll(classes);
		return loaded;
	}

	private static List<GenerationRequest> requests(String species) {
		return Trees.STANDS.stream().flatMap(stand -> Trees.standing(species, stand, SEEDS).stream()).toList();
	}

	/** The crown base a shape measures, or else the lowest limb's first block; without limbs, the trunk's top. */
	private static int crownBase(GeneratedObject object) {
		for (String measure : List.of("clearance", "crown_base")) {
			if (object.measures().containsKey(measure)) {
				return object.measures().get(measure);
			}
		}
		Set<Integer> foliage = new HashSet<>(object.tree().foliage());
		int trunkTop = 0;
		int lowest = Integer.MAX_VALUE;
		for (Branch branch : object.tree().branches()) {
			IntSummaryStatistics wood = branch.blocks().stream().filter(index -> !foliage.contains(index))
					.mapToInt(index -> object.blocks().get(index).y()).summaryStatistics();
			if (branch.id().equals(TreeGenerator.TRUNK)) {
				trunkTop = wood.getMax();
			} else if (!branch.id().startsWith("r")) {
				lowest = Math.min(lowest, wood.getMin());
			}
		}
		return Math.min(lowest, trunkTop);
	}

	private static double beside(Block leaf, Clump clump) {
		return Math.hypot(leaf.x() - clump.x(), leaf.z() - clump.z());
	}

	/** How far from the trunk's middle each tier's boughs reach in the layer they leave the trunk at. */
	private static Map<Integer, Double> tierReaches(GeneratedObject object) {
		Map<String, List<Block>> tiers = new HashMap<>();
		for (Branch branch : object.tree().branches()) {
			if (branch.id().startsWith("b")) {
				tiers.computeIfAbsent(branch.id().split("\\.")[0], id -> new ArrayList<>())
						.addAll(branch.blocks().stream().map(object.blocks()::get).toList());
			}
		}
		Map<Integer, Double> reaches = new HashMap<>();
		for (List<Block> blocks : tiers.values()) {
			if (!blocks.isEmpty()) {
				// A bough starts beside the trunk; its tip may lift and its edge hang.
				int y = blocks.stream().filter(block -> Math.abs(block.x()) + Math.abs(block.z()) == 1)
						.mapToInt(Block::y).max().orElseThrow();
				reaches.put(y, blocks.stream().filter(block -> block.y() == y)
						.mapToDouble(block -> Math.hypot(block.x(), block.z())).max().orElseThrow());
			}
		}
		return reaches;
	}

	/** The columns of the wood in the object's lowest layer. */
	private static Set<Column> foot(GeneratedObject object) {
		Set<Integer> foliage = new HashSet<>(object.tree().foliage());
		Set<Column> foot = new HashSet<>();
		for (int i = 0; i < object.blocks().size(); i++) {
			Block block = object.blocks().get(i);
			if (block.y() == 0 && !foliage.contains(i)) {
				foot.add(new Column(block.x(), block.z()));
			}
		}
		return foot;
	}
}
