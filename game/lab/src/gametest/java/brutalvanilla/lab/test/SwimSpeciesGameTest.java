package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.TreeSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Swimmers by their own plans (#448) in water 5 blocks deep: diving to food, fishing in bites or by a strike,
 * watching, warning, charging and fleeing a threat, fleeing with a group, pastimes, calls, crossing water.
 */
public final class SwimSpeciesGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** A tall, empty structure, and how high the water stands in it. */
	private static final String DEEP_SHAFT = "brutalvanilla-lab-test:deep_shaft";
	private static final int DEPTH = 26;
	/** The pool's bottom layer of water and its surface layer; the middle 15 by 15 blocks of the pad. */
	private static final int BOTTOM = 1, TOP = 5, FROM = 5, TO = 19;
	private static final Vec3 AFLOAT = new Vec3(12.5, TOP, 12.5);

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void theSealDropsIntoTheWater(GameTestHelper helper) {
		pool(helper);
		goesBackIn(helper, Species.GREY_SEAL);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void theCrocodileDropsIntoTheWater(GameTestHelper helper) {
		pool(helper);
		goesBackIn(helper, Species.CROCODILE);
	}

	/** Two blocks wide: no block of it has water all round. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void theSealDropsIntoAStream(GameTestHelper helper) {
		pool(helper);
		for (int x = FROM; x < TO - 1; x++) {
			for (int z = FROM; z <= TO; z++) {
				for (int y = BOTTOM; y <= TOP; y++) {
					helper.setBlock(x, y, z, Blocks.DIRT);
				}
			}
		}
		goesBackIn(helper, Species.GREY_SEAL);
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theSealWalksRoundAWall(GameTestHelper helper) {
		pool(helper);
		wall(helper);
		goesBackIn(helper, Species.GREY_SEAL);
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theOtterFleesRoundAWall(GameTestHelper helper) {
		pool(helper);
		wall(helper);
		LabAnimal otter = helper.spawn(Species.EURASIAN_OTTER, new Vec3(TO + 3.5, TOP + 1, 12.5));
		otter.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(TO + 4.5, TOP + 1, 16.5));
		var seen = new TreeSet<String>();
		helper.succeedWhen(() -> {
			seen.add(otter.behaviour() + ": " + otter.reason());
			helper.assertTrue(otter.isInWater() && seen.stream().anyMatch(s -> s.startsWith("flee: ")),
					"did not get to the water at " + helper.relativeVec(otter.position()) + ": " + seen + ", wolf at "
							+ helper.relativeVec(wolf.position()));
		});
	}

	/** Two high and eleven long on the shore, between the pool and what spawns {@code TO + 3.5}. */
	private static void wall(GameTestHelper helper) {
		for (int z = 7; z <= 17; z++) {
			for (int y = TOP + 1; y <= TOP + 2; y++) {
				helper.setBlock(TO + 2, y, z, Blocks.STONE);
			}
		}
	}

	/** On the shore, no wider than a block: it does not stop on the brink with half its body on the shore. */
	private static void goesBackIn(GameTestHelper helper, EntityType<Grazer> species) {
		LabAnimal swimmer = helper.spawn(species, new Vec3(TO + 3.5, TOP + 1, 12.5));
		swimmer.automatic("morning");
		var seen = new TreeSet<String>();
		helper.succeedWhen(() -> {
			seen.add(swimmer.behaviour() + ": " + swimmer.reason());
			helper.assertTrue(swimmer.isInWater() && seen.stream().anyMatch(s -> s.startsWith("back to the water")),
					"not back in the water at " + helper.relativeVec(swimmer.position()) + ": " + seen);
		});
	}

	/** 5 blocks down, where only the block above the wool counts as its food. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theTurtleDivesToSeagrass(GameTestHelper helper) {
		pool(helper);
		helper.setBlock(15, BOTTOM - 1, 15, Blocks.WOOL.lime());
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, AFLOAT);
		turtle.automatic("day");
		var seen = new TreeSet<String>();
		helper.startSequence()
				.thenWaitUntil(() -> {
					seen.add(turtle.behaviour() + ": " + turtle.reason());
					helper.assertTrue(turtle.isHeld() && turtle.behaviour().equals("feed")
							&& helper.getLevel().getBlockState(turtle.blockPosition().below()).is(Blocks.WOOL.lime()),
							"does not feed on the floor: " + seen);
				})
				.thenExecute(() -> helper.assertTrue(turtle.getHealth() == turtle.getMaxHealth(), "was hurt: " + seen))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOrcaFishesInBites(GameTestHelper helper) {
		fishesInBites(helper, Species.ORCA);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theGreatWhiteSharkFishesInBites(GameTestHelper helper) {
		fishesInBites(helper, Species.GREAT_WHITE_SHARK);
	}

	/** Among its fish it hangs still and waits, then strikes once and is fed. */
	@GameTest(structure = PAD, maxTicks = 2000, padding = 32)
	public void thePikeWaitsAndStrikes(GameTestHelper helper) {
		pool(helper);
		fish(helper);
		LabAnimal pike = helper.spawn(Species.NORTHERN_PIKE, new Vec3(9.5, TOP, 9.5));
		pike.automatic("day");
		var clips = new ArrayList<String>();
		helper.onEachTick(() -> {
			String clip = pike.action() == null ? "none" : pike.action().name();
			if (clips.isEmpty() || !clips.getLast().equals(clip)) {
				clips.add(clip);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(pike.isHeld() && pike.action().name().equals("lurk")
						&& Marks.SITE.food(helper.getLevel(), pike.blockPosition()).contains("water_catch"),
						"does not wait among its fish: " + pike.behaviour() + ", " + pike.reason()))
				.thenWaitUntil(() -> helper.assertTrue(clips.getLast().equals("attack"), "does not strike: " + clips))
				.thenExecute(() -> {
					helper.assertTrue(clips.stream().filter("lurk"::equals).count() == 1, "waited again first: " + clips);
					helper.assertTrue(pike.needs().hunger() < 0.3, "still hungry: " + pike.needs());
				})
				.thenSucceed();
	}

	/** With gills it keeps its back under the water as it is drawn, whatever it does, and does not drown. */
	@GameTest(structure = PAD, maxTicks = 1300, padding = 32)
	public void theSharkStaysUnder(GameTestHelper helper) {
		staysUnder(helper, Species.GREAT_WHITE_SHARK);
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 32)
	public void thePikeStaysUnder(GameTestHelper helper) {
		staysUnder(helper, Species.NORTHERN_PIKE);
	}

	private static void staysUnder(GameTestHelper helper, EntityType<Grazer> species) {
		pool(helper);
		fish(helper);
		LabAnimal fish = helper.spawn(species, new Vec3(9.5, BOTTOM + 1, 9.5));
		fish.automatic("day");
		double drawn = helper.absoluteVec(new Vec3(0, TOP + 8 / 9.0, 0)).y;
		var seen = new TreeSet<String>();
		boolean[] fed = {false};
		helper.onEachTick(() -> {
			seen.add(fish.behaviour());
			fed[0] |= fish.action() != null;
			helper.assertTrue(fish.getY() + fish.getBbHeight() < drawn, "its back is out of the water: " + fish.behaviour());
		});
		helper.runAtTickTime(1200, () -> {
			helper.assertTrue(fish.getHealth() == fish.getMaxHealth(), "was hurt: " + seen);
			helper.assertTrue(fed[0], "did not feed: " + seen);
			helper.succeed();
		});
	}

	/** Its plan has no alert: nothing until the wolf is within its flee's 6 blocks, then off through the water. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void thePikeFlees(GameTestHelper helper) {
		pool(helper);
		LabAnimal pike = helper.spawn(Species.NORTHERN_PIKE, new Vec3(12.5, TOP, 17.5));
		pike.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, TOP + 1, TO + 1.5));
		var seen = new TreeSet<String>();
		helper.succeedWhen(() -> {
			seen.add(pike.behaviour() + ": " + pike.reason());
			helper.assertTrue(seen.stream().anyMatch(s -> s.startsWith("flee: ")) && pike.distanceTo(wolf) > 8,
					"did not get away: " + seen);
			helper.assertTrue(pike.isInWater(), "left the water: " + seen);
		});
	}

	/** Idle on land it walks about its bank and later goes back to the water by itself. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theOtterWalksItsBank(GameTestHelper helper) {
		pool(helper);
		helper.setBlock(new BlockPos(12, TOP + 1, TO + 2), Blocks.CARPET.cyan());
		LabAnimal otter = helper.spawn(Species.EURASIAN_OTTER, new Vec3(12.5, TOP + 1, TO + 3.5));
		otter.automatic("morning");
		Vec3 start = otter.position();
		var seen = new TreeSet<String>();
		double[] walked = {0};
		helper.onEachTick(() -> {
			seen.add(otter.behaviour() + ": " + otter.reason());
			if (otter.behaviour().equals("walk_bank")) {
				helper.assertTrue(!otter.isInWater(), "walks its bank in the water: " + seen);
				walked[0] = Math.max(walked[0], otter.position().distanceTo(start));
			} else if (walked[0] <= 1.5 && otter.isInWater()) {
				// It goes back as often as it walks: ashore again and stopped, or it would only go on with its way back.
				otter.snapTo(start.x, start.y, start.z);
				otter.stopMove();
				// Hungry, as it is after 18 s, it no longer walks its bank but looks for food in the water.
				otter.drives(0, 0, false);
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(walked[0] > 1.5, "did not walk about: " + walked[0] + " " + seen);
			helper.assertTrue(otter.isInWater() && otter.behaviour().equals("wander"), "not back in the water: " + seen);
		});
	}

	/** Low on breath it comes up, blows once and has all its breath back. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theOrcaBreathes(GameTestHelper helper) {
		pool(helper);
		LabAnimal orca = helper.spawn(Species.ORCA, new Vec3(12.5, BOTTOM, 12.5));
		orca.automatic("morning");
		orca.setAirSupply(orca.getMaxAirSupply() / 10);
		var breaths = new TreeSet<Double>();
		helper.onEachTick(() -> {
			if (orca.action() != null && orca.action().name().equals("surface")) {
				breaths.add(orca.actionState().start());
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(orca.getAirSupply() == orca.getMaxAirSupply() && orca.action() == null && !breaths.isEmpty(),
					"no breath: " + orca.getAirSupply() + ", " + orca.behaviour() + ", " + orca.reason());
			helper.assertTrue(breaths.size() == 1, breaths.size() + " breaths");
			helper.assertTrue(orca.getHealth() == orca.getMaxHealth(), "was hurt");
		});
	}

	/** Its breath takes a while to come back: having blown it swims on slowly at the surface instead of hanging there. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theOrcaSwimsOnAsItBreathes(GameTestHelper helper) {
		pool(helper);
		LabAnimal orca = helper.spawn(Species.ORCA, new Vec3(12.5, BOTTOM, 12.5));
		orca.automatic("morning");
		orca.setAirSupply(orca.getMaxAirSupply() / 10);
		Vec3[] at = {orca.position()};
		int[] still = {0};
		helper.onEachTick(() -> {
			if (orca.action() != null || at[0].distanceTo(orca.position()) > 0.5) {
				at[0] = orca.position();
				still[0] = 0;
			}
			helper.assertTrue(++still[0] <= 60, "hangs still at " + helper.relativeVec(orca.position()) + ", "
					+ orca.behaviour() + ": " + orca.reason());
		});
		helper.succeedWhen(() -> helper.assertTrue(orca.getAirSupply() == orca.getMaxAirSupply(),
				"air " + orca.getAirSupply()));
	}

	/** It looks at a wolf on the shore with its head out of the water, then loses interest though the wolf stays. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theOrcaSpyhops(GameTestHelper helper) {
		pool(helper);
		LabAnimal orca = helper.spawn(Species.ORCA, AFLOAT);
		orca.automatic("morning");
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, TOP + 1, TO + 1.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(orca.isHeld() && orca.action().name().equals("spyhop"),
						"does not spyhop: " + orca.behaviour() + ", " + orca.reason()))
				.thenWaitUntil(() -> helper.assertTrue(orca.action() == null && !orca.behaviour().equals("spyhop"),
						"does not stop: " + orca.behaviour() + ", " + orca.reason()))
				.thenExecuteFor(100, () -> helper.assertFalse(orca.behaviour().equals("spyhop"), "looks again at once"))
				.thenSucceed();
	}

	/** Its bite has no loop to hold: it plays it again and again among its fish until it is no longer hungry. */
	private static void fishesInBites(GameTestHelper helper, EntityType<Grazer> species) {
		pool(helper);
		fish(helper);
		LabAnimal hunter = helper.spawn(species, new Vec3(9.5, TOP, 9.5));
		hunter.automatic("day");
		var seen = new TreeSet<String>();
		var bites = new TreeSet<Double>();
		helper.onEachTick(() -> {
			if (hunter.action() != null && bites.add(hunter.actionState().start())) {
				helper.assertTrue(hunter.action().name().equals("attack") && Marks.SITE.food(helper.getLevel(),
						hunter.blockPosition()).contains("water_catch"), "bites away from its fish: " + seen);
			}
			seen.add(hunter.behaviour() + ": " + hunter.reason());
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(bites.size() >= 3, bites.size() + " bites: " + seen);
			helper.assertTrue(hunter.action() == null && hunter.needs().hunger() < 0.3, "still hungry: " + hunter.needs() + seen);
			helper.assertTrue(hunter.getHealth() == hunter.getMaxHealth(), "was hurt: " + seen);
		});
	}

	/** Its own plan's alert at 12 blocks and flee at 10. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theTurtleFleesAWolfOnTheShore(GameTestHelper helper) {
		pool(helper);
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, AFLOAT);
		turtle.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, TOP + 1, TO + 1.5));
		double from = turtle.distanceTo(wolf);
		var seen = new TreeSet<String>();
		helper.startSequence()
				.thenWaitUntil(() -> {
					seen.add(turtle.behaviour() + ": " + turtle.reason());
					helper.assertTrue(turtle.behaviour().equals("flee") && turtle.distanceTo(wolf) > from + 2,
							"did not get away: " + seen);
				})
				.thenSucceed();
	}

	/** A wolf within one seal's flee distance only: the other, beyond its own, flees because it sees the first one flee. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aSealFleesWithItsGroup(GameTestHelper helper) {
		pool(helper);
		LabAnimal near = helper.spawn(Species.GREY_SEAL, new Vec3(9.5, TOP, 15.5));
		LabAnimal far = helper.spawn(Species.GREY_SEAL, new Vec3(12.5, TOP, 7.5));
		near.automatic("morning");
		far.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, TOP + 1, TO + 1.5));
		var seen = new TreeSet<String>();
		boolean[] own = {false};
		helper.onEachTick(() -> own[0] |= far.distanceTo(wolf) <= 10 && !far.behaviour().equals("flee"));
		helper.startSequence()
				.thenWaitUntil(() -> {
					seen.add("near " + near.behaviour() + ": " + near.reason());
					seen.add("far " + far.behaviour() + ": " + far.reason());
					helper.assertTrue(far.behaviour().equals("flee"), "does not flee: " + seen);
				})
				.thenExecute(() -> {
					helper.assertFalse(own[0], "came within its own flee distance first: " + seen);
					helper.assertTrue(far.reason().contains("member fleeing"), "fled something else: " + seen);
				})
				.thenSucceed();
	}

	/** By day and not hungry it hauls out onto its bank and lies there. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theSealBasksOnItsBank(GameTestHelper helper) {
		pool(helper);
		for (int x = 11; x <= 14; x++) {
			for (int z = TO + 1; z <= TO + 3; z++) {
				helper.setBlock(x, TOP + 1, z, Blocks.CARPET.cyan());
			}
		}
		LabAnimal seal = helper.spawn(Species.GREY_SEAL, AFLOAT);
		seal.automatic("idle");
		var seen = new TreeSet<String>();
		helper.succeedWhen(() -> {
			seen.add(seal.behaviour() + ": " + seal.reason());
			helper.assertTrue(seal.isHeld() && seal.action().name().equals("bask"), "does not bask: " + seen);
			helper.assertTrue(!seal.isInWater() && Marks.SITE.place(helper.getLevel(), seal.blockPosition()) != null,
					"basks off its bank, at " + helper.relativePos(seal.blockPosition()));
		});
	}

	/** Its meal over, it comes up from the floor and chews afloat. */
	@GameTest(structure = PAD, maxTicks = 2000, padding = 32)
	public void thePlatypusChewsAtTheSurface(GameTestHelper helper) {
		pool(helper);
		helper.setBlock(13, BOTTOM - 1, 13, Blocks.WOOL.black());
		LabAnimal platypus = helper.spawn(Species.PLATYPUS, AFLOAT);
		platypus.automatic("day");
		var seen = new TreeSet<String>();
		boolean[] fed = {false};
		helper.succeedWhen(() -> {
			seen.add(platypus.behaviour() + ": " + platypus.reason());
			fed[0] |= platypus.isHeld() && platypus.action().name().equals("graze");
			helper.assertTrue(platypus.isHeld() && platypus.action().name().equals("float"), "does not chew: " + seen);
			helper.assertTrue(fed[0], "chews before any meal: " + seen);
			helper.assertTrue(helper.getLevel().getFluidState(platypus.blockPosition().above()).isEmpty(),
					"chews under water, at " + helper.relativePos(platypus.blockPosition()));
		});
	}

	/** Its burrow is elsewhere: it goes to the bank only to dig there, then back into the water. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void thePlatypusDigsAtTheBank(GameTestHelper helper) {
		pool(helper);
		for (int z = 10; z <= 14; z++) {
			helper.setBlock(2, TOP + 1, z, Blocks.CARPET.cyan());
			helper.setBlock(3, TOP + 1, z, Blocks.CARPET.cyan());
		}
		LabAnimal platypus = helper.spawn(Species.PLATYPUS, AFLOAT);
		platypus.automatic("idle");
		var seen = new TreeSet<String>();
		helper.onEachTick(() -> seen.add(platypus.behaviour() + ": " + platypus.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(platypus.isHeld() && platypus.action().name().equals("dig"),
						"does not dig: " + seen))
				.thenExecute(() -> helper.assertTrue("bank".equals(Marks.SITE.place(helper.getLevel(),
						platypus.blockPosition()).place()), "digs off the bank, at " + helper.relativePos(platypus.blockPosition())))
				.thenWaitUntil(() -> helper.assertTrue(platypus.isInWater(), "stays on land: " + seen))
				.thenSucceed();
	}

	/** In her season a female's urge takes her ashore at night, before her sleep: she digs once and goes back to it. */
	@GameTest(structure = PAD, maxTicks = 4800, padding = 32)
	public void theTurtleNestsAtTheBeach(GameTestHelper helper) {
		LabAnimal turtle = nester(helper, Season.SUMMER, "night");
		var seen = new TreeSet<String>();
		var digs = new TreeSet<Double>();
		double[] fastest = {0};
		int[] ashore = {0};
		Vec3[] last = {turtle.position()};
		helper.onEachTick(() -> {
			seen.add(turtle.behaviour() + ": " + turtle.reason());
			if (turtle.action() != null && turtle.action().name().equals("dig")) {
				digs.add(turtle.actionState().start());
			}
			// Once the push that took it over the edge is gone.
			ashore[0] = turtle.onGround() && !turtle.isInWater() ? ashore[0] + 1 : 0;
			if (ashore[0] > 10) {
				fastest[0] = Math.max(fastest[0], turtle.position().subtract(last[0]).horizontalDistance());
			}
			last[0] = turtle.position();
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(turtle.isHeld() && turtle.action().name().equals("dig"),
						"does not dig: " + seen))
				.thenExecute(() -> helper.assertTrue("bank".equals(Marks.SITE.place(helper.getLevel(),
						turtle.blockPosition()).place()), "digs off the beach, at " + helper.relativePos(turtle.blockPosition())))
				.thenWaitUntil(() -> helper.assertTrue(turtle.isInWater() && turtle.isHeld()
						&& turtle.action().name().equals("sleep"), "does not go back to sleep: " + seen))
				.thenExecute(() -> {
					helper.assertTrue(digs.size() == 1, digs.size() + " digs");
					// Its plan walks at 0.17 blocks a second; it swims ten times as fast.
					helper.assertTrue(fastest[0] < 0.05, "goes over land at " + fastest[0] * 20 + " blocks a second");
				})
				.thenSucceed();
	}

	/** Her urge finds the beach too where she is deep down as it comes up. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theTurtleNestsFromTheBottom(GameTestHelper helper) {
		LabAnimal turtle = nester(helper, Season.SUMMER, "night");
		turtle.setPos(helper.absoluteVec(new Vec3(12.5, BOTTOM, 12.5)));
		var seen = new TreeSet<String>();
		helper.onEachTick(() -> seen.add(turtle.behaviour() + ": " + turtle.reason()));
		helper.succeedWhen(() -> helper.assertTrue(turtle.isHeld() && turtle.action().name().equals("dig"),
				"does not dig: " + seen));
	}

	@GameTest(structure = PAD, maxTicks = 5000, padding = 32)
	public void theTurtleSleepsOnTheFloorFromTheSurface(GameTestHelper helper) {
		pool(helper);
		sleepsOnTheFloor(helper, AFLOAT, BOTTOM, "night");
	}

	@GameTest(structure = PAD, maxTicks = 5000, padding = 32)
	public void theTurtleSleepsOnTheFloorFromTheBottom(GameTestHelper helper) {
		pool(helper);
		sleepsOnTheFloor(helper, new Vec3(12.5, BOTTOM, 12.5), BOTTOM, "night");
	}

	/** Deeper than the water it roams. */
	@GameTest(structure = DEEP_SHAFT, maxTicks = 5000, padding = 32)
	public void theTurtleSleepsOnADeepFloor(GameTestHelper helper) {
		int floor = DEPTH - 12;
		shaft(helper, floor);
		sleepsOnTheFloor(helper, new Vec3(5.5, DEPTH - 1, 5.5), floor + 1, "night");
	}

	@GameTest(structure = PAD, maxTicks = 5000, padding = 32)
	public void theTurtleSleepsOnTheFloorByDay(GameTestHelper helper) {
		pool(helper);
		sleepsOnTheFloor(helper, new Vec3(12.5, BOTTOM + 2, 12.5), BOTTOM, "tired");
	}

	/** On the floor whenever it sleeps, up in time to breathe, and at night down to sleep again. */
	private static void sleepsOnTheFloor(GameTestHelper helper, Vec3 from, int bottom, String setting) {
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, from);
		turtle.automatic(setting);
		double floor = helper.absoluteVec(new Vec3(0, bottom, 0)).y;
		var seen = new TreeSet<String>();
		helper.onEachTick(() -> {
			seen.add(turtle.behaviour() + ": " + turtle.reason());
			if (turtle.isHeld() && turtle.action().name().equals("sleep")) {
				helper.assertTrue(turtle.getY() < floor + 0.3, "sleeps " + (turtle.getY() - floor) + " above the floor");
			}
			helper.assertTrue(turtle.getHealth() == turtle.getMaxHealth(), "drowns: " + seen);
		});
		var sequence = helper.startSequence().thenWaitUntil(() -> asleep(helper, turtle, seen));
		if (setting.equals("night")) {
			sequence.thenWaitUntil(() -> helper.assertTrue(turtle.behaviour().equals("surface"), "does not come up: " + seen))
					.thenWaitUntil(() -> helper.assertTrue(turtle.getAirSupply() == turtle.getMaxAirSupply(),
							"does not breathe: " + seen))
					.thenWaitUntil(() -> asleep(helper, turtle, seen));
		}
		sequence.thenSucceed();
	}

	private static void asleep(GameTestHelper helper, LabAnimal mob, TreeSet<String> seen) {
		helper.assertTrue(mob.isHeld() && mob.action().name().equals("sleep"), "does not sleep: " + seen);
	}

	/** Hit while she digs, she flees into the water and comes back for it: her urge is not gone. */
	@GameTest(structure = PAD, maxTicks = 4800, padding = 32)
	public void theTurtleComesBackToNest(GameTestHelper helper) {
		Mob[] wolf = {null};
		LabAnimal turtle = nester(helper, Season.SUMMER, "night");
		var seen = new TreeSet<String>();
		helper.onEachTick(() -> seen.add(turtle.behaviour() + ": " + turtle.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(turtle.isHeld() && turtle.action().name().equals("dig"),
						"does not dig: " + seen))
				.thenExecute(() -> {
					wolf[0] = wolf(helper, new Vec3(1.5, TOP + 1, 8.5), 1);
					turtle.hurtServer(helper.getLevel(), turtle.damageSources().mobAttack(wolf[0]), 1);
				})
				.thenWaitUntil(() -> helper.assertTrue(turtle.isInWater() && turtle.behaviour().equals("flee"),
						"does not flee: " + seen))
				.thenExecute(() -> wolf[0].discard())
				.thenWaitUntil(() -> helper.assertTrue(turtle.isHeld() && turtle.action().name().equals("dig"),
						"does not come back: " + seen))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theTurtleDoesNotNestInWinter(GameTestHelper helper) {
		staysInTheWater(helper, nester(helper, Season.WINTER, "night"));
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theTurtleDoesNotNestByDay(GameTestHelper helper) {
		staysInTheWater(helper, nester(helper, Season.SUMMER, "tired"));
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theMaleTurtleDoesNotNest(GameTestHelper helper) {
		LabAnimal male = nester(helper, Season.SUMMER, "night");
		male.setForm("male");
		helper.runAfterDelay(100, () -> helper.assertTrue(male.needs().urge() == 0, "urge " + male.needs().urge()));
		staysInTheWater(helper, male);
	}

	/** A turtle beside a beach with a full urge. */
	private static LabAnimal nester(GameTestHelper helper, Season season, String setting) {
		pool(helper);
		for (int z = 10; z <= 14; z++) {
			helper.setBlock(2, TOP + 1, z, Blocks.CARPET.cyan());
			helper.setBlock(3, TOP + 1, z, Blocks.CARPET.cyan());
		}
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, AFLOAT);
		turtle.season(season);
		turtle.automatic(setting);
		turtle.drives(0, 0.9, true);
		return turtle;
	}

	private static void staysInTheWater(GameTestHelper helper, LabAnimal turtle) {
		helper.startSequence()
				.thenIdle(5)
				.thenExecuteFor(600, () -> helper.assertTrue(turtle.isInWater() && !turtle.behaviour().contains("nest"),
						turtle.behaviour() + ": " + turtle.reason()))
				.thenSucceed();
	}

	/** It scratches only out of the water: as it gets up from its sleep, once, before it heads back. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theWalrusScratchesOnLand(GameTestHelper helper) {
		pool(helper);
		LabAnimal walrus = helper.spawn(Species.WALRUS, AFLOAT);
		walrus.automatic("tired");
		var seen = new TreeSet<String>();
		var scratches = new TreeSet<Double>();
		helper.onEachTick(() -> {
			seen.add(walrus.behaviour() + ": " + walrus.reason());
			if (walrus.action() != null && walrus.action().name().equals("scratch")) {
				scratches.add(walrus.actionState().start());
				helper.assertFalse(walrus.isInWater(), "scratches in the water: " + seen);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(walrus.isHeld() && walrus.action().name().equals("sleep"),
						"does not sleep: " + seen))
				.thenExecute(() -> walrus.automatic("idle"))
				.thenWaitUntil(() -> helper.assertTrue(!scratches.isEmpty(), "does not scratch: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(walrus.isInWater(), "stays on land: " + seen))
				.thenExecuteFor(100, () -> helper.assertTrue(scratches.size() == 1, scratches.size() + " scratches"))
				.thenSucceed();
	}

	/** Due once, it comes up and breaches once: the clip has no loop to hold. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theOrcaBreachesOnce(GameTestHelper helper) {
		pool(helper);
		LabAnimal orca = helper.spawn(Species.ORCA, new Vec3(12.5, BOTTOM, 12.5));
		orca.automatic("idle");
		var breaches = new TreeSet<Double>();
		helper.onEachTick(() -> {
			if (orca.action() != null && orca.action().name().equals("breach") && breaches.add(orca.actionState().start())) {
				helper.assertTrue(helper.relativePos(orca.blockPosition()).getY() >= BOTTOM + 2, "breaches from the floor");
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!breaches.isEmpty() && orca.action() == null,
						"no breach: " + orca.behaviour() + ", " + orca.reason()))
				.thenExecuteFor(100, () -> helper.assertTrue(breaches.size() == 1, breaches.size() + " breaches"))
				.thenSucceed();
	}

	/** It shows its warning, waits while the wolf stays, then rushes it and bites. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void theSharkWarnsThenBitesAWolfThatStays(GameTestHelper helper) {
		pool(helper);
		LabAnimal shark = helper.spawn(Species.GREAT_WHITE_SHARK, new Vec3(12.5, TOP, 8.5));
		shark.automatic("morning");
		Mob wolf = wolf(helper, new Vec3(12.5, TOP, 14.5), 1);
		warnsThenStrikes(helper, shark, wolf);
	}

	/** At five times its size the wolf outweighs the shark's 1100 kg. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void theSharkLeavesSomethingHeavier(GameTestHelper helper) {
		pool(helper);
		LabAnimal shark = helper.spawn(Species.GREAT_WHITE_SHARK, new Vec3(12.5, TOP, 9.5));
		shark.automatic("morning");
		wolf(helper, new Vec3(12.5, TOP, 17.5), 5);
		helper.succeedWhen(() -> helper.assertTrue(shark.behaviour().equals("flee"),
				shark.behaviour() + ", " + shark.reason()));
	}

	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void theWalrusWarnsThenStabsAWolfThatStays(GameTestHelper helper) {
		pool(helper);
		LabAnimal walrus = helper.spawn(Species.WALRUS, new Vec3(8.5, TOP + 1, 22.5));
		walrus.automatic("morning");
		Mob wolf = wolf(helper, new Vec3(13.5, TOP + 1, 22.5), 1);
		warnsThenStrikes(helper, walrus, wolf);
	}

	/** Hit, and with no young to stand by, it makes for the water instead. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aHitWalrusWithoutYoungFlees(GameTestHelper helper) {
		pool(helper);
		LabAnimal walrus = helper.spawn(Species.WALRUS, new Vec3(8.5, TOP + 1, 22.5));
		walrus.automatic("morning");
		Mob wolf = wolf(helper, new Vec3(13.5, TOP + 1, 22.5), 1);
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> walrus.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(wolf), 1))
				.thenWaitUntil(() -> helper.assertTrue(walrus.behaviour().equals("flee"),
						walrus.behaviour() + ", " + walrus.reason()))
				.thenWaitUntil(() -> helper.assertTrue(walrus.isInWater(), "is not in the water: " + walrus.reason()))
				.thenSucceed();
	}

	/** The haul-out stampedes: one alarmed walrus sends another, which senses no threat, into the water. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void anAlarmSendsTheWalrusIntoTheWater(GameTestHelper helper) {
		pool(helper);
		LabAnimal walrus = helper.spawn(Species.WALRUS, new Vec3(8.5, TOP + 1, 22.5));
		LabAnimal other = helper.spawn(Species.WALRUS, new Vec3(13.5, TOP + 1, 22.5));
		walrus.automatic("morning");
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> walrus.hear("alarm", other))
				.thenWaitUntil(() -> helper.assertTrue(walrus.behaviour().equals("flee"),
						walrus.behaviour() + ", " + walrus.reason()))
				.thenWaitUntil(() -> helper.assertTrue(walrus.isInWater(), "is not in the water: " + walrus.reason()))
				.thenSucceed();
	}

	/** Its tail slap now and then is a noise: a rhino on the shore hears it (#590), its own pod does not mind. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOrcaSlapsItsTail(GameTestHelper helper) {
		pool(helper);
		LabAnimal orca = helper.spawn(Species.ORCA, AFLOAT);
		LabAnimal mate = helper.spawn(Species.ORCA, new Vec3(8.5, TOP, 8.5));
		LabAnimal rhino = helper.spawn(Species.WHITE_RHINOCEROS, new Vec3(12.5, TOP + 1, 22.5));
		orca.automatic("idle");
		mate.automatic("morning");
		rhino.automatic("morning");
		var seen = new TreeSet<String>();
		var heard = new boolean[1];
		helper.onEachTick(() -> {
			seen.add(orca.behaviour() + ": " + orca.reason() + " / " + rhino.behaviour() + ": " + rhino.reason());
			heard[0] |= rhino.reason().contains("noise");
			helper.assertFalse(mate.behaviour().equals("flee"), "the pod flees: " + mate.reason());
		});
		helper.succeedWhen(() -> helper.assertTrue(heard[0], "the rhino hears no slap: " + seen));
	}

	/** Threatened by another bull it bellows; that bull answers the bellow, and is not answered back. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void theWalrusBellowsAtAThreat(GameTestHelper helper) {
		pool(helper);
		LabAnimal walrus = helper.spawn(Species.WALRUS, new Vec3(8.5, TOP + 1, 22.5));
		LabAnimal other = helper.spawn(Species.WALRUS, new Vec3(13.5, TOP + 1, 22.5));
		walrus.automatic("morning");
		other.automatic("morning");
		var roars = new TreeSet<Double>();
		var answers = new TreeSet<Double>();
		helper.onEachTick(() -> {
			roars(walrus, roars);
			roars(other, answers);
		});
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> walrus.hear("threat", other))
				.thenWaitUntil(() -> helper.assertTrue(!roars.isEmpty() && !answers.isEmpty(),
						walrus.reason() + " / " + other.reason()))
				.thenExecuteFor(300, () -> helper.assertTrue(roars.size() == 1 && answers.size() == 1,
						roars.size() + " and " + answers.size() + " bellows"))
				.thenSucceed();
	}

	/** Its warning is heard: a bull that senses no wolf bellows at another's, once the wolf comes nearer than its alert. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theWalrusBellowsAtAnothersWarning(GameTestHelper helper) {
		pool(helper);
		LabAnimal warner = helper.spawn(Species.WALRUS, new Vec3(12.5, TOP + 1, 22.5));
		warner.automatic("morning");
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(1.5, TOP + 1, 13.5));
		var stays = new Vec3[] {wolf.position()};
		helper.onEachTick(() -> wolf.snapTo(stays[0].x, stays[0].y, stays[0].z));
		var bull = new LabAnimal[1];
		var roars = new TreeSet<Double>();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(warner.behaviour().equals("alert"),
						warner.behaviour() + ", " + warner.reason()))
				// It comes after the alarm, which sends all that hear it into the water.
				.thenExecute(() -> {
					bull[0] = helper.spawn(Species.WALRUS, new Vec3(21.5, TOP + 1, 22.5));
					bull[0].automatic("morning");
				})
				.thenExecuteFor(40, () -> helper.assertTrue(!bull[0].behaviour().equals("bellow"),
						"bellows before the warning: " + bull[0].reason()))
				.thenExecute(() -> stays[0] = helper.absoluteVec(new Vec3(4, TOP + 1, 20.5)))
				.thenWaitUntil(() -> {
					roars(bull[0], roars);
					helper.assertFalse(roars.isEmpty(), warner.behaviour() + ": " + warner.reason() + " / "
							+ bull[0].behaviour() + ": " + bull[0].reason());
				})
				.thenSucceed();
	}

	/** In its rut a bull with the urge bellows by itself, and not again at once. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theWalrusBellowsInItsRut(GameTestHelper helper) {
		pool(helper);
		LabAnimal bull = helper.spawn(Species.WALRUS, AFLOAT);
		bull.season(Season.WINTER);
		bull.automatic("idle");
		var roars = new TreeSet<Double>();
		helper.onEachTick(() -> roars(bull, roars));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(roars.isEmpty(), bull.behaviour() + ": " + bull.reason()))
				.thenExecuteFor(400, () -> helper.assertTrue(roars.size() == 1, roars.size() + " bellows"))
				.thenSucceed();
	}

	/** Neither a bull out of the rut nor a cow in it bellows by itself. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void noWalrusBellowsByItselfOtherwise(GameTestHelper helper) {
		pool(helper);
		LabAnimal bull = helper.spawn(Species.WALRUS, new Vec3(8.5, TOP, 12.5));
		bull.season(Season.SPRING);
		LabAnimal cow = helper.spawn(Species.WALRUS, new Vec3(16.5, TOP, 12.5));
		cow.setForm("female");
		cow.season(Season.WINTER);
		bull.automatic("idle");
		cow.automatic("idle");
		var roars = new TreeSet<Double>();
		helper.onEachTick(() -> {
			roars(bull, roars);
			roars(cow, roars);
		});
		helper.startSequence()
				.thenExecuteFor(500, () -> helper.assertTrue(roars.isEmpty(), bull.reason() + " / " + cow.reason()))
				.thenSucceed();
	}

	/** Its call is the bull's. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aCowWalrusDoesNotBellow(GameTestHelper helper) {
		pool(helper);
		LabAnimal cow = helper.spawn(Species.WALRUS, new Vec3(8.5, TOP + 1, 22.5));
		LabAnimal bull = helper.spawn(Species.WALRUS, new Vec3(13.5, TOP + 1, 22.5));
		cow.setForm("female");
		cow.automatic("morning");
		var roars = new TreeSet<Double>();
		helper.onEachTick(() -> roars(cow, roars));
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> {
					cow.hear("threat", bull);
					cow.hear("courting", bull);
				})
				.thenExecuteFor(200, () -> helper.assertTrue(roars.isEmpty(), "bellows: " + cow.reason()))
				.thenSucceed();
	}

	/** Its {@code cross_water}: it walks into a channel after a wolf beyond it, swims, climbs out and strikes. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theWalrusSwimsAChannelToAThreat(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				for (int y = BOTTOM - 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, x >= 11 && x <= 13 && y >= TOP - 2 ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
		LabAnimal walrus = helper.spawn(Species.WALRUS, new Vec3(8.5, TOP + 1, 12.5));
		walrus.automatic("morning");
		Mob wolf = wolf(helper, new Vec3(16.5, TOP + 1, 12.5), 1);
		var seen = new TreeSet<String>();
		var swam = new boolean[1];
		helper.onEachTick(() -> {
			seen.add(walrus.behaviour() + ": " + walrus.reason() + (walrus.isInWater() ? " in water" : ""));
			swam[0] |= walrus.isInWater() && walrus.behaviour().equals("defend");
		});
		helper.succeedWhen(() -> helper.assertTrue(swam[0] && wolf.getHealth() < wolf.getMaxHealth(),
				"did not cross: " + swam[0] + " " + seen));
	}

	/** On land it walks after a colony member it sees further off than its follow_colony's 12 blocks. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theWalrusWalksAfterItsColony(GameTestHelper helper) {
		pool(helper);
		LabAnimal walrus = helper.spawn(Species.WALRUS, new Vec3(5.5, TOP + 1, 22.5));
		LabAnimal mate = helper.spawn(Species.WALRUS, new Vec3(19.5, TOP + 1, 22.5));
		walrus.automatic("morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(walrus.behaviour().equals("follow_colony"),
						walrus.behaviour() + ", " + walrus.reason()))
				.thenWaitUntil(() -> helper.assertTrue(walrus.distanceTo(mate) <= 12.5 && !walrus.isInWater(),
						"at " + walrus.distanceTo(mate) + ": " + walrus.reason()))
				.thenSucceed();
	}

	private static void roars(LabAnimal walrus, TreeSet<Double> into) {
		if (walrus.action() != null && walrus.action().name().equals("roar")) {
			into.add(walrus.actionState().start());
		}
	}

	private static void warnsThenStrikes(GameTestHelper helper, LabAnimal animal, Mob wolf) {
		var seen = new TreeSet<String>();
		helper.onEachTick(() -> seen.add(animal.behaviour() + ": " + animal.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(animal.isHeld() && animal.action().name().equals("warn"),
						"does not warn: " + seen))
				.thenExecute(() -> helper.assertTrue(wolf.getHealth() == wolf.getMaxHealth(), "struck first: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(animal.action() != null && animal.action().name().equals("attack"),
						"does not strike: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(wolf.getHealth() < wolf.getMaxHealth(), "did not hit: " + seen))
				.thenSucceed();
	}

	/** Wider than a block, it needs more than the water at the very edge to get back in. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theTurtleGetsBackIntoTheWater(GameTestHelper helper) {
		pool(helper);
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, new Vec3(12.5, TOP + 1, 21.5));
		turtle.automatic("morning");
		helper.succeedWhen(() -> helper.assertTrue(turtle.isInWater() && turtle.behaviour().equals("wander"),
				"at " + helper.relativePos(turtle.blockPosition()) + ": " + turtle.behaviour() + ", " + turtle.reason()));
	}

	/** One that stays where it is, whatever the water or a blow does. */
	private static Mob wolf(GameTestHelper helper, Vec3 at, double scale) {
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, at);
		wolf.getAttribute(Attributes.SCALE).setBaseValue(scale);
		wolf.refreshDimensions(); // else its box, which its weight goes by, follows only at its next tick
		Vec3 stays = wolf.position();
		helper.onEachTick(() -> wolf.snapTo(stays.x, stays.y, stays.z));
		return wolf;
	}

	/** Its fish: all the water in the pool's far corner. */
	private static void fish(GameTestHelper helper) {
		for (int x = 13; x <= TO; x++) {
			for (int z = 13; z <= TO; z++) {
				helper.setBlock(x, BOTTOM - 1, z, Blocks.WOOL.lightBlue());
			}
		}
	}

	/** A shaft of water 25 blocks deep, and breath hardly longer than the way up it: it turns up at once. */
	@GameTest(structure = DEEP_SHAFT, maxTicks = 1000, padding = 32)
	public void theOrcaComesUpFromDeepInTime(GameTestHelper helper) {
		comesUpFromDeep(helper, Species.ORCA);
	}

	@GameTest(structure = DEEP_SHAFT, maxTicks = 1000, padding = 32)
	public void theWalrusComesUpFromDeepInTime(GameTestHelper helper) {
		comesUpFromDeep(helper, Species.WALRUS);
	}

	/** Put far below the water of its plan, it swims up into it and stays there. */
	@GameTest(structure = DEEP_SHAFT, maxTicks = 900, padding = 32)
	public void thePikeSwimsUpFromTheDeep(GameTestHelper helper) {
		swimsUpFromDeep(helper, 12, 0);
	}

	@GameTest(structure = DEEP_SHAFT, maxTicks = 900, padding = 32)
	public void thePikeSwimsUpFromTheBottom(GameTestHelper helper) {
		swimsUpFromDeep(helper, 24, 0);
	}

	@GameTest(structure = DEEP_SHAFT, maxTicks = 900, padding = 32)
	public void theHungryPikeSwimsUpFromJustBelow(GameTestHelper helper) {
		swimsUpFromDeep(helper, 9, 0.9);
	}

	private static void swimsUpFromDeep(GameTestHelper helper, int depth, double hunger) {
		shaft(helper, 0);
		LabAnimal pike = helper.spawn(Species.NORTHERN_PIKE, new Vec3(5.5, DEPTH + 1 - depth, 5.5));
		pike.automatic("morning");
		pike.drives(hunger, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(DEPTH + 1 - helper.relativeVec(pike.position()).y <= 8, "still at "
						+ helper.relativeVec(pike.position()) + ", " + pike.behaviour() + ": " + pike.reason()))
				.thenIdle(20)
				.thenExecuteFor(300, () -> helper.assertTrue(DEPTH + 1 - helper.relativeVec(pike.position()).y <= 8.5,
						"back down at " + helper.relativeVec(pike.position()) + ", " + pike.behaviour() + ": " + pike.reason()))
				.thenSucceed();
	}

	/** Glass round water up to {@link #DEPTH}, on a floor at this height. */
	private static void shaft(GameTestHelper helper, int floor) {
		for (int x = 0; x <= 10; x++) {
			for (int z = 0; z <= 10; z++) {
				boolean wall = x == 0 || x == 10 || z == 0 || z == 10;
				for (int y = 0; y <= DEPTH; y++) {
					helper.setBlock(x, y, z, wall || y <= floor ? Blocks.GLASS : Blocks.WATER);
				}
			}
		}
	}

	private static void comesUpFromDeep(GameTestHelper helper, EntityType<Grazer> species) {
		shaft(helper, 0);
		LabAnimal mob = helper.spawn(species, new Vec3(5.5, DEPTH + 1 - 25, 5.5));
		mob.automatic("morning");
		mob.setAirSupply(270);
		helper.onEachTick(() -> helper.assertTrue(mob.getHealth() >= mob.getMaxHealth(),
				"drowns at " + helper.relativeVec(mob.position()) + ", " + mob.behaviour() + ": " + mob.reason()));
		helper.startSequence()
				.thenExecuteAfter(20, () -> helper.assertTrue(mob.behaviour().equals("surface"),
						"does not turn up: " + mob.behaviour() + ": " + mob.reason()))
				.thenWaitUntil(() -> helper.assertTrue(mob.getAirSupply() == mob.getMaxAirSupply(),
						"air " + mob.getAirSupply() + " at " + helper.relativeVec(mob.position())))
				.thenSucceed();
	}

	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= FROM && x <= TO && z >= FROM && z <= TO;
				for (int y = BOTTOM - 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, pool && y >= BOTTOM ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
	}
}
