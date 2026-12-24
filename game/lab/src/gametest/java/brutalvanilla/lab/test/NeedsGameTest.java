package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.Needs;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** Hunger and tiredness over a save and load (#353). Runs with {@code ./gradlew :lab:runGameTest}. */
public final class NeedsGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final Vec3 ASIDE = new Vec3(5.5, 2.0, 5.5);

	/** Saved while grazing and asleep, two animals each keep their own drives exactly and choose the same again. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void eachKeepsItsNeedsAndNextChoice(GameTestHelper helper) {
		grass(helper);
		LabAnimal hungry = helper.spawnWithNoFreeWill(Species.DONKEY, CENTRE);
		hungry.automatic("day");
		// The horse's plan rests at any hour, so the live time after the load does not matter.
		LabAnimal tired = helper.spawnWithNoFreeWill(Species.HORSE, ASIDE);
		tired.automatic("tired");
		LabAnimal[] copies = new LabAnimal[2];
		String[] first = new String[2];
		helper.onEachTick(() -> {
			for (int i = 0; i < copies.length; i++) {
				if (copies[i] != null && first[i] == null && !copies[i].behaviour().equals("idle")
						&& !copies[i].behaviour().equals("manual")) {
					first[i] = copies[i].behaviour();
				}
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hungry.behaviour().equals("graze") && hungry.isHeld()
						&& tired.behaviour().equals("sleep") && tired.isHeld(),
						"chose " + hungry.behaviour() + " and " + tired.behaviour()))
				.thenExecute(() -> {
					copies[0] = reload(helper, hungry);
					copies[1] = reload(helper, tired);
				})
				.thenWaitUntil(() -> helper.assertTrue(first[0] != null && first[1] != null, "no choice yet"))
				.thenExecute(() -> {
					helper.assertTrue(first[0].equals("graze"), "the hungry donkey chose " + first[0]);
					helper.assertTrue(first[1].equals("sleep"), "the tired horse chose " + first[1]);
				})
				.thenSucceed();
	}

	/**
	 * Saved while answering a threat, it keeps its drives, senses the threat afresh after the load, and once that is
	 * gone takes up the routine its drives ask for (#355). The response itself is not saved.
	 */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void reloadedUnderThreatAnswersAgainThenRecovers(GameTestHelper helper) {
		grass(helper);
		LabAnimal ox = helper.spawnWithNoFreeWill(Species.MUSK_OX, CENTRE);
		ox.automatic("day");
		// Within the musk ox's alert and outside its warning.
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(0, 0, 11));
		LabAnimal[] copy = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ox.behaviour().equals("alert"), "chose " + ox.behaviour()))
				.thenExecute(() -> copy[0] = reload(helper, ox))
				.thenWaitUntil(() -> helper.assertTrue(copy[0].behaviour().equals("alert"),
						"after the load " + copy[0].behaviour() + ", " + copy[0].reason()))
				.thenExecute(wolf::discard)
				.thenWaitUntil(() -> helper.assertTrue(copy[0].behaviour().equals("graze"),
						"not back to grazing: " + copy[0].behaviour() + ", " + copy[0].reason()))
				.thenSucceed();
	}

	/**
	 * Saved in the middle of a flight, the donkey keeps its drives but not the flight: it senses the wolf afresh, and
	 * once that is gone grazes as its hunger asks (#355).
	 */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void reloadedInAFlightRecovers(GameTestHelper helper) {
		grass(helper);
		LabAnimal donkey = helper.spawnWithNoFreeWill(Species.DONKEY, CENTRE);
		donkey.automatic("day");
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(0, 0, 2));
		LabAnimal[] copy = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("flee") && donkey.gait().equals("run"),
						donkey.behaviour() + " at " + donkey.gait()))
				.thenExecute(() -> {
					double hunger = donkey.needs().hunger();
					copy[0] = reload(helper, donkey);
					helper.assertTrue(copy[0].needs().hunger() == hunger, "hunger " + copy[0].needs().hunger());
				})
				.thenWaitUntil(() -> helper.assertTrue(copy[0].behaviour().equals("flee")
						|| copy[0].behaviour().equals("alert"), "after the load " + copy[0].behaviour()))
				.thenExecute(wolf::discard)
				.thenWaitUntil(() -> helper.assertTrue(copy[0].behaviour().equals("graze"),
						"not back to grazing: " + copy[0].behaviour() + ", " + copy[0].reason()))
				.thenSucceed();
	}

	/** A day sleeper grazes, sleeps by day, wakes when night ends its rest time and grazes again (#379, #385). */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void daySleeperWakesAtNightfallAndGrazesAgain(GameTestHelper helper) {
		grass(helper);
		LabAnimal deer = helper.spawnWithNoFreeWill(Species.RED_DEER, CENTRE);
		deer.automatic("day");
		helper.startSequence()
				.thenWaitUntil(() -> expectHeld(helper, deer, "graze"))
				.thenExecute(() -> deer.automatic("tired"))
				.thenWaitUntil(() -> expectHeld(helper, deer, "sleep"))
				.thenExecute(() -> deer.automatic("night"))
				.thenWaitUntil(() -> expectAwake(helper, deer))
				.thenExecute(() -> deer.automatic("day"))
				.thenWaitUntil(() -> expectHeld(helper, deer, "graze"))
				.thenSucceed();
	}

	/**
	 * A sleeper at any hour is not woken by the morning; once its hold ends it gets up and grazes again (#379, #385).
	 * The plan's hold lasts 30 to 120 s, so the test ends it with a release.
	 */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void anyHourSleeperWakesWhenItsHoldEndsAndGrazesAgain(GameTestHelper helper) {
		grass(helper);
		LabAnimal zebra = helper.spawnWithNoFreeWill(Species.PLAINS_ZEBRA, CENTRE);
		zebra.automatic("day");
		helper.startSequence()
				.thenWaitUntil(() -> expectHeld(helper, zebra, "graze"))
				.thenExecute(() -> zebra.automatic("night"))
				.thenWaitUntil(() -> expectHeld(helper, zebra, "sleep"))
				.thenExecute(() -> zebra.automatic("morning"))
				.thenExecuteAfter(100, () -> expectHeld(helper, zebra, "sleep"))
				.thenExecute(zebra::release)
				.thenWaitUntil(() -> expectAwake(helper, zebra))
				.thenExecute(() -> zebra.automatic("day"))
				.thenWaitUntil(() -> expectHeld(helper, zebra, "graze"))
				.thenSucceed();
	}

	private static void expectHeld(GameTestHelper helper, LabAnimal animal, String behaviour) {
		helper.assertTrue(animal.behaviour().equals(behaviour) && animal.isHeld(),
				"not holding " + behaviour + ": " + animal.behaviour() + ", " + animal.reason());
	}

	private static void expectAwake(GameTestHelper helper, LabAnimal animal) {
		helper.assertTrue(!animal.behaviour().equals("sleep"), "still asleep: " + animal.reason());
	}

	/** A save without the drives, with one of them or with a broken one loads, and the routine draws its own. */
	@GameTest(structure = PAD, maxTicks = 40, padding = 32)
	public void oldSaveStartsWithFreshNeeds(GameTestHelper helper) {
		grass(helper);
		LabAnimal donkey = helper.spawnWithNoFreeWill(Species.DONKEY, CENTRE);
		donkey.automatic("day");
		CompoundTag tag = save(helper, donkey);
		donkey.discard();

		CompoundTag broken = tag.copy();
		broken.putDouble("Hunger", Double.NaN);
		helper.assertTrue(load(helper, donkey, broken).needs() == null, "took up a broken hunger");
		CompoundTag beyond = tag.copy();
		beyond.putDouble("Hunger", 7);
		beyond.putDouble("Tiredness", -1);
		expect(helper, new Needs(1, 0), load(helper, donkey, beyond));
		CompoundTag half = tag.copy();
		half.remove("Tiredness");
		helper.assertTrue(load(helper, donkey, half).needs() == null, "took up half the drives");

		CompoundTag old = half.copy();
		old.remove("Hunger");
		LabAnimal copy = load(helper, donkey, old);
		helper.assertTrue(copy.needs() == null, "an old save gave " + copy.needs());
		helper.getLevel().addFreshEntity(copy);
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					Needs needs = copy.needs();
					helper.assertTrue(needs != null && needs.hunger() >= 0 && needs.hunger() <= 1
							&& needs.tired() >= 0 && needs.tired() <= 1, "the old save's routine has " + needs);
				})
				.thenSucceed();
	}

	/** A stag's urge to fight is still there after a reload in the rut; in spring it is gone at once, as without one. */
	@GameTest(structure = PAD, maxTicks = 60, padding = 32)
	public void theRutsUrgeOutlastsAReload(GameTestHelper helper) {
		grass(helper);
		LabAnimal stag = helper.spawnWithNoFreeWill(Species.RED_DEER, CENTRE);
		stag.season(Season.AUTUMN);
		stag.automatic("idle");
		helper.assertTrue(stag.needs().urge() == 1, "urge " + stag.needs());
		CompoundTag tag = save(helper, stag);
		stag.discard();

		CompoundTag old = tag.copy();
		old.remove("Urge");
		expect(helper, new Needs(0, 0), load(helper, stag, old));
		CompoundTag broken = tag.copy();
		broken.putDouble("Urge", Double.NaN);
		expect(helper, new Needs(0, 0), load(helper, stag, broken));

		LabAnimal rutting = load(helper, stag, tag);
		LabAnimal resting = load(helper, stag, tag);
		rutting.season(Season.AUTUMN);
		resting.season(Season.SPRING);
		resting.setPos(helper.absoluteVec(ASIDE));
		// The two share the saved id, and the level takes one of each.
		resting.setUUID(UUID.randomUUID());
		helper.getLevel().addFreshEntity(rutting);
		helper.getLevel().addFreshEntity(resting);
		helper.startSequence()
				.thenExecuteAfter(25, () -> {
					helper.assertTrue(rutting.needs().urge() == 1, "in the rut " + rutting.needs());
					helper.assertTrue(resting.needs().urge() == 0, "in spring " + resting.needs());
				})
				.thenSucceed();
	}

	/** So is the sea turtle's urge to nest, which its swimmer routine keeps. */
	@GameTest(structure = PAD, maxTicks = 60, padding = 32)
	public void theTurtlesUrgeOutlastsAReload(GameTestHelper helper) {
		grass(helper);
		LabAnimal turtle = helper.spawnWithNoFreeWill(Species.GREEN_SEA_TURTLE, CENTRE);
		turtle.season(Season.SUMMER);
		turtle.automatic("idle");
		helper.assertTrue(turtle.needs().urge() == 1, "urge " + turtle.needs());
		CompoundTag tag = save(helper, turtle);
		turtle.discard();

		LabAnimal loaded = load(helper, turtle, tag);
		loaded.season(Season.SUMMER);
		helper.getLevel().addFreshEntity(loaded);
		helper.startSequence()
				.thenExecuteAfter(25, () -> helper.assertTrue(loaded.needs().urge() == 1, "after " + loaded.needs()))
				.thenSucceed();
	}

	/** A lab setting replaces loaded drives, and manual control forgets them; until either, they are saved on. */
	@GameTest(structure = PAD, maxTicks = 40, padding = 32)
	public void labResetsStillWin(GameTestHelper helper) {
		grass(helper);
		Bison bison = helper.spawnWithNoFreeWill(LabMod.BISON, CENTRE);
		bison.automatic("day");
		CompoundTag tag = save(helper, bison);
		bison.discard();

		LabAnimal waiting = load(helper, bison, tag);
		expect(helper, new Needs(0.8, 0), load(helper, bison, save(helper, waiting)));
		waiting.automatic("live");
		expect(helper, new Needs(0.8, 0), waiting);
		waiting.automatic("tired");
		expect(helper, new Needs(0, 0.9), waiting);

		LabAnimal reset = load(helper, bison, tag);
		reset.automatic("morning");
		expect(helper, new Needs(0, 0), reset);

		LabAnimal manual = load(helper, bison, tag);
		manual.manual();
		helper.assertTrue(manual.needs() == null, "manual control kept " + manual.needs());
		CompoundTag after = save(helper, manual);
		helper.assertFalse(after.contains("Hunger") || after.contains("Tiredness"), "manual control saved drives");
		helper.succeed();
	}

	/** Saves, removes and loads an animal into the world, with its drives compared before its first tick. */
	static LabAnimal reload(GameTestHelper helper, LabAnimal animal) {
		return reload(helper, animal, tag -> { });
	}

	/** The same with something of what was saved changed before the load. */
	static LabAnimal reload(GameTestHelper helper, LabAnimal animal, Consumer<CompoundTag> change) {
		Needs before = animal.needs();
		CompoundTag tag = save(helper, animal);
		change.accept(tag);
		animal.discard();
		LabAnimal copy = load(helper, animal, tag);
		expect(helper, before, copy);
		helper.getLevel().addFreshEntity(copy);
		return copy;
	}

	private static void expect(GameTestHelper helper, Needs needs, LabAnimal animal) {
		helper.assertTrue(needs.equals(animal.needs()), animal.name() + " has " + animal.needs() + ", not " + needs);
	}

	private static CompoundTag save(GameTestHelper helper, LabAnimal animal) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
				helper.getLevel().registryAccess());
		animal.saveWithoutId(output);
		return output.buildResult();
	}

	private static LabAnimal load(GameTestHelper helper, LabAnimal like, CompoundTag tag) {
		ServerLevel level = helper.getLevel();
		LabAnimal copy = (LabAnimal) like.getType().create(level, EntitySpawnReason.LOAD);
		copy.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
		return copy;
	}

	private static void grass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
			}
		}
	}
}
