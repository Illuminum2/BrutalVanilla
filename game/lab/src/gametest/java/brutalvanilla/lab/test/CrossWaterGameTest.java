package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * An animal whose plan has {@code cross_water} swims a channel to the food on its far bank and walks out; one without
 * it stays on its side; one put in the middle of a pool swims to land (#375). The channel runs across the whole pad, so
 * there is no way round it. A hippo frightened on land runs for the water and stays in it ({@code back_to_water}).
 */
public final class CrossWaterGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The grass is the pad's block at this height, a stone under it; the channel is 6 wide and 2 deep, level with it. */
	private static final int GRASS_Y = 2;
	private static final int CHANNEL_FROM = 12, CHANNEL_TO = 17;
	private static final Block FRUIT = Blocks.CARPET.red();
	private static final Block BROWSE = Blocks.CARPET.green();

	/** The bear is hungry for fruit that lies across the channel: it swims there and eats it. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void bearSwimsAChannelToItsFruitAndEats(GameTestHelper helper) {
		Grazer bear = spawn(helper, Species.BEAR, 8.5, FRUIT);
		int[] swum = {0};
		String[] gaits = {""};
		helper.onEachTick(() -> {
			Vec3 at = helper.relativeVec(bear.position());
			if (bear.isInWater() && at.x > CHANNEL_FROM + 1 && at.x < CHANNEL_TO) {
				swum[0]++;
				gaits[0] = bear.gait() + "/" + bear.behaviour();
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.action() != null && bear.action().name().equals("eat_ground")
						&& bear.phase() == Phase.HOLD, "not eating after " + bear.tickCount + ": " + bear.reason()
						+ " at " + helper.relativeVec(bear.position())))
				.thenExecute(() -> {
					helper.assertTrue(helper.relativeVec(bear.position()).x > CHANNEL_TO + 1 && !bear.isInWater(),
							"ate on the wrong side: " + helper.relativeVec(bear.position()));
					helper.assertTrue(swum[0] > 20, "barely swam: " + swum[0] + " ticks");
					helper.assertTrue(gaits[0].equals("swim/cross"), "in the water it showed " + gaits[0]);
				})
				.thenSucceed();
	}

	/** In the middle of a pool with no walk, it swims to the nearest land instead of standing there. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void bearInTheMiddleOfAPoolGetsOut(GameTestHelper helper) {
		Grazer bear = spawn(helper, Species.BEAR, 2.5, Blocks.AIR);
		for (int x = 8; x <= 16; x++) {
			for (int z = 8; z <= 16; z++) {
				water(helper, x, z);
			}
		}
		Vec3 middle = helper.absoluteVec(new Vec3(12.5, GRASS_Y + 0.5, 12.5));
		bear.snapTo(middle.x, middle.y, middle.z);
		boolean[] swum = {false};
		helper.onEachTick(() -> swum[0] |= bear.isInWater() && bear.gait().equals("swim"));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!bear.isInWater() && bear.onGround(), "still in the water after "
						+ bear.tickCount + ": " + bear.reason() + " at " + helper.relativeVec(bear.position())))
				.thenExecute(() -> {
					helper.assertTrue(swum[0], "never swam");
					Vec3 at = helper.relativeVec(bear.position());
					helper.assertTrue(at.x < 9 || at.x > 16 || at.z < 9 || at.z > 16, "on the pool's floor: " + at);
				})
				.thenSucceed();
	}

	/** The only land it gets onto lies behind a wall in the water: it swims round that. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void bearGoesRoundTheWallBeforeTheLand(GameTestHelper helper) {
		goesRound(helper, Species.BEAR, new Vec3(9.5, GRASS_Y + 0.5, 12.5));
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void deerGoesRoundTheWallBeforeTheLand(GameTestHelper helper) {
		goesRound(helper, Species.RED_DEER, new Vec3(12.5, GRASS_Y + 0.5, 9.5));
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void sheepGoesRoundTheWallBeforeTheLand(GameTestHelper helper) {
		goesRound(helper, Species.DOMESTIC_SHEEP, new Vec3(13.5, GRASS_Y + 0.5, 15.5));
	}

	/** A walled pool with its one bank in the east, and a wall that leaves 4 blocks of water at each end before it. */
	private static void goesRound(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		Grazer mob = spawn(helper, species, 2.5, Blocks.AIR);
		for (int x = 1; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean bank = x > 20 && z >= 11 && z <= 13;
				boolean wall = !bank && (x == 1 || x > 20 || z < 2 || z > 22) || x == 16 && z >= 6 && z <= 18;
				if (!bank && !wall) {
					water(helper, x, z);
				}
				for (int y = GRASS_Y + 1; y <= GRASS_Y + 4; y++) {
					helper.setBlock(x, y, z, wall ? Blocks.STONE : Blocks.AIR);
				}
			}
		}
		Vec3 start = helper.absoluteVec(at);
		mob.snapTo(start.x, start.y, start.z);
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			if (mob.tickCount % 20 == 0) {
				trace.add(helper.relativeVec(mob.position()) + " " + mob.reason());
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(!mob.isInWater() && mob.onGround()
				&& helper.relativeVec(mob.position()).x > 20, "not on the bank: " + trace));
	}

	/** Animals whose plans never cross water get out of a pool too, instead of standing in it until they drown. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void animalsThatDoNotCrossWaterGetOutOfIt(GameTestHelper helper) {
		var animals = List.of(spawn(helper, Species.DOMESTIC_SHEEP, 2.5, Blocks.AIR),
				spawn(helper, Species.SAND_CAT, 2.5, Blocks.AIR), spawn(helper, Species.RED_DEER, 2.5, Blocks.AIR));
		for (int x = 8; x <= 16; x++) {
			for (int z = 8; z <= 16; z++) {
				water(helper, x, z);
			}
		}
		for (int i = 0; i < animals.size(); i++) {
			Vec3 at = helper.absoluteVec(new Vec3(12.5, GRASS_Y + 0.5, 10.5 + 2 * i));
			animals.get(i).snapTo(at.x, at.y, at.z);
		}
		helper.succeedWhen(() -> animals.forEach(animal -> {
			Vec3 at = helper.relativeVec(animal.position());
			helper.assertTrue(animal.tickCount > 40 && !animal.isInWater() && animal.onGround() && at.y > GRASS_Y,
					"still in the water: " + animal.name() + " " + animal.reason() + " at " + at);
		}));
	}

	/** The nearest land lies behind a wall too high to climb: it gets out at another bank. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aSheepBehindAWallGetsOutAtAnotherBank(GameTestHelper helper) {
		getsOutBeside(helper, 4, 20);
	}

	/** A trunk stands between it and the nearest bank: it gets out beside it. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aSheepBehindATrunkGetsOutBesideIt(GameTestHelper helper) {
		getsOutBeside(helper, 12, 12);
	}

	/** In a pool whose west bank is walled 3 high from {@code fromZ} to {@code toZ}, two blocks from that bank. */
	private static void getsOutBeside(GameTestHelper helper, int fromZ, int toZ) {
		Grazer sheep = spawn(helper, Species.DOMESTIC_SHEEP, 2.5, Blocks.AIR);
		for (int x = 8; x <= 17; x++) {
			for (int z = 6; z <= 18; z++) {
				water(helper, x, z);
			}
		}
		for (int z = fromZ; z <= toZ; z++) {
			for (int y = GRASS_Y - 1; y <= GRASS_Y + 3; y++) {
				helper.setBlock(8, y, z, Blocks.OAK_LOG);
			}
		}
		Vec3 at = helper.absoluteVec(new Vec3(10.5, GRASS_Y + 0.3, 12.5));
		sheep.snapTo(at.x, at.y, at.z);
		helper.succeedWhen(() -> helper.assertTrue(sheep.tickCount > 40 && !sheep.isInWater() && sheep.onGround(),
				"still in the water: " + sheep.reason() + " at " + helper.relativeVec(sheep.position())));
	}

	/** In a pool as a wolf comes to its bank, each swims out at another bank instead of floating where it is. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 48)
	public void aSheepInAPoolSwimsAwayFromAWolf(GameTestHelper helper) {
		swimsAway(helper, Species.DOMESTIC_SHEEP);
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 48)
	public void aRabbitInAPoolSwimsAwayFromAWolf(GameTestHelper helper) {
		swimsAway(helper, Species.EUROPEAN_RABBIT);
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 48)
	public void aGiraffeInAPoolSwimsAwayFromAWolf(GameTestHelper helper) {
		swimsAway(helper, Species.RETICULATED_GIRAFFE);
	}

	private static void swimsAway(GameTestHelper helper, EntityType<Grazer> type) {
		Grazer animal = spawn(helper, type, 2.5, Blocks.AIR);
		for (int x = 8; x <= 17; x++) {
			for (int z = 6; z <= 18; z++) {
				water(helper, x, z);
			}
		}
		Vec3 at = helper.absoluteVec(new Vec3(12.5, GRASS_Y + 0.3, 12.5));
		animal.snapTo(at.x, at.y, at.z);
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(5.5, GRASS_Y + 1, 12.5));
		boolean[] fled = {false};
		helper.onEachTick(() -> fled[0] |= animal.isInWater() && animal.behaviour().equals("flee"));
		helper.succeedWhen(() -> {
			Vec3 now = helper.relativeVec(animal.position());
			helper.assertTrue(fled[0] && !animal.isInWater() && animal.onGround(), "fled in the water: " + fled[0] + ", now "
					+ animal.behaviour() + ": " + animal.reason() + " at " + now);
			helper.assertTrue(now.x > 8, "out on the wolf's side: " + now);
		});
	}

	/** Two blocks wide on the bank of a stream, it goes on until its side is out of the water as well. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void anElephantOnTheBankStepsClearOfTheStream(GameTestHelper helper) {
		getsOutOfTheStream(helper, Species.AFRICAN_BUSH_ELEPHANT, new Vec3(13.5, 5, 7.514), null);
	}

	/** Where a way found anew in each block leads back to the last, it keeps to one instead of swimming to and fro. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aLynxInABendOfAStreamGetsOut(GameTestHelper helper) {
		getsOutOfTheStream(helper, Species.EURASIAN_LYNX, new Vec3(13.57, 4.362, 10.06), new Vec3(15.5, 5, 12.5));
	}

	/** Wider than the stream and stopped between its banks, it climbs out over them. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBearWedgedBetweenTheBanksGetsOut(GameTestHelper helper) {
		getsOutOfTheStream(helper, Species.BEAR, new Vec3(13.43, 6.23, 3.44), new Vec3(14.5, 7, 0.5));
	}

	/** A stream one block wide winds down steps over the whole pad; the animal starts in it at {@code from}, on a walk {@code to}. */
	private static void getsOutOfTheStream(GameTestHelper helper, EntityType<Grazer> type, Vec3 from,
			@Nullable Vec3 to) {
		Grazer animal = spawn(helper, type, 2.5, Blocks.AIR);
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				int top = 6 + (int) Math.round(1.4 * Math.sin(x / 2.6) + 1.4 * Math.cos(z / 3.1));
				boolean stream = x == 12 + Math.round(2 * Math.sin(z / 4.0)) && top <= 6;
				for (int y = 1; y <= top; y++) {
					helper.setBlock(x, y, z, y < top ? Blocks.DIRT : stream ? Blocks.WATER : Blocks.GRASS_BLOCK);
				}
			}
		}
		boolean[] wet = {false};
		helper.startSequence()
				.thenIdle(60)    // the water runs down first
				.thenExecute(() -> {
					Vec3 at = helper.absoluteVec(from);
					animal.snapTo(at.x, at.y, at.z);
					if (to != null) {
						Vec3 goal = helper.absoluteVec(to);
						helper.assertTrue(animal.getNavigation().moveTo(goal.x, goal.y, goal.z, 1), "no way");
					}
				})
				.thenWaitUntil(() -> {
					wet[0] |= animal.isInWater();
					helper.assertTrue(wet[0] && !animal.isInWater() && animal.onGround(), "was wet: " + wet[0] + ", now "
							+ animal.reason() + " at " + helper.relativeVec(animal.position()));
				})
				.thenSucceed();
	}

	/** 18 blocks from the only shore, farther than it looks all round, it swims there. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 32)
	public void bearFarOutSwimsToTheShore(GameTestHelper helper) {
		Grazer bear = farOut(helper);
		for (int x = 19; x <= 23; x++) {
			for (int z = 4; z <= 20; z++) {
				helper.setBlock(x, GRASS_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		landsBeyond(helper, bear, 18.5);
	}

	/** A small island between the bearings it looks along: it swims straight on until it is near enough to see it. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 32)
	public void bearFarOutSwimsOnUntilItFindsAnIsland(GameTestHelper helper) {
		Grazer bear = farOut(helper);
		for (int x = 20; x <= 22; x++) {
			for (int z = 16; z <= 18; z++) {
				helper.setBlock(x, GRASS_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		landsBeyond(helper, bear, 18.5);
	}

	/** Afloat at the west end of a pool 23 long and 17 wide, its rim too high to climb, looking east. */
	private static Grazer farOut(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				water(helper, x, z);
				if (x == 0 || x == 24 || z <= 3 || z >= 21) {
					// Over the whole pad, or it would take the pad's floor beyond the rim for land.
					for (int y = GRASS_Y - 1; y <= GRASS_Y + 4; y++) {
						helper.setBlock(x, y, z, Blocks.STONE);
					}
				}
			}
		}
		Grazer bear = helper.spawnWithNoFreeWill(Species.BEAR, new Vec3(1.8, GRASS_Y + 0.5, 12.5));
		Vec3 east = helper.absoluteVec(new Vec3(1, 0, 0)).subtract(helper.absoluteVec(Vec3.ZERO));
		bear.setYRot((float) Math.toDegrees(Math.atan2(east.z, east.x)) - 90);
		bear.automatic("day");
		return bear;
	}

	private static void landsBeyond(GameTestHelper helper, Grazer bear, double x) {
		helper.succeedWhen(() -> {
			Vec3 at = helper.relativeVec(bear.position());
			helper.assertTrue(!bear.isInWater() && bear.onGround() && at.x > x, "at " + at + ": " + bear.reason());
		});
	}

	/** A wolf in a pool paddles out in its trot (owner on #385) and shakes itself on dry ground. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void wolfSwimsOutOfAPoolAndShakes(GameTestHelper helper) {
		Grazer wolf = spawn(helper, Species.GREY_WOLF, 2.5, Blocks.AIR);
		for (int x = 8; x <= 16; x++) {
			for (int z = 8; z <= 16; z++) {
				water(helper, x, z);
			}
		}
		wolf.automatic("morning");
		Vec3 middle = helper.absoluteVec(new Vec3(12.5, GRASS_Y + 0.5, 12.5));
		wolf.snapTo(middle.x, middle.y, middle.z);
		boolean[] swum = {false};
		helper.onEachTick(() -> {
			swum[0] |= wolf.isInWater() && wolf.behaviour().equals("swim") && wolf.gait().equals("trot");
			helper.assertFalse(wolf.isInWater() && wolf.behaviour().equals("shake"), "shakes in the water");
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.behaviour().equals("shake"), "no shake after " + wolf.tickCount
						+ ": " + wolf.behaviour() + ", " + wolf.reason() + " at " + helper.relativeVec(wolf.position())))
				.thenExecute(() -> helper.assertTrue(swum[0], "never swam"))
				.thenSucceed();
	}

	/** Without cross_water the giraffe stays on its side of the channel, hungry for browse across it. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void giraffeDoesNotEnterTheChannel(GameTestHelper helper) {
		Grazer giraffe = spawn(helper, Species.RETICULATED_GIRAFFE, 8.5, BROWSE);
		helper.onEachTick(() -> {
			helper.assertFalse(giraffe.isInWater(), "entered the water at " + helper.relativeVec(giraffe.position())
					+ ": " + giraffe.reason());
			helper.assertTrue(helper.relativeVec(giraffe.position()).x < CHANNEL_FROM, "crossed: " + giraffe.reason());
		});
		helper.runAfterDelay(900, helper::succeed);
	}

	/**
	 * A wolf right beside the hippo frightens it past its {@code fear_above} of 0.7: on land it runs into the channel, not
	 * away from the wolf, and stays in the water there for at least its shortest {@code stay}, less a little.
	 */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void hippoFrightenedOnLandRunsIntoTheWater(GameTestHelper helper) {
		Grazer hippo = spawn(helper, Species.COMMON_HIPPOPOTAMUS, 8.5, Blocks.AIR);
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(6.5, GRASS_Y + 1, 12.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hiding(hippo, "back_to_water"), "not in the water after " + hippo.tickCount + ": "
						+ hippo.behaviour() + ", " + hippo.reason() + " at " + helper.relativeVec(hippo.position())))
				.thenExecuteFor(200, () -> {
					helper.assertTrue(hiding(hippo, "back_to_water"), "left the water: " + hippo.behaviour() + ", " + hippo.reason());
					// Afloat it bobs at the surface, so the game's isInWater flickers; its refuge holds by the water under it.
					Vec3 at = helper.relativeVec(hippo.position());
					helper.assertTrue(at.x > CHANNEL_FROM && at.x < CHANNEL_TO + 1, "out of the channel at " + at);
				})
				.thenSucceed();
	}

	/** By day in its pool, it climbs the bank to charge the wolf that stays there, instead of pushing against it (#385). */
	@GameTest(structure = PAD, maxTicks = 1300, padding = 48)
	public void aHippoInItsPoolChargesAWolfAshore(GameTestHelper helper) {
		Grazer hippo = spawn(helper, Species.COMMON_HIPPOPOTAMUS, 2.5, Blocks.AIR);
		for (int x = 8; x <= 17; x++) {
			for (int z = 6; z <= 18; z++) {
				water(helper, x, z);
			}
		}
		hippo.automatic("day");
		Vec3 at = helper.absoluteVec(new Vec3(12.5, GRASS_Y + 0.3, 12.5));
		hippo.snapTo(at.x, at.y, at.z);
		// From here the hippo is ashore before its fear passes 0.7, 4.8 blocks off, and sends it back.
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(1.5, GRASS_Y + 1, 12.5));
		wolf.setPermanentlyInvulnerable(true);
		Vec3 stays = wolf.position();
		helper.onEachTick(() -> wolf.snapTo(stays.x, stays.y, stays.z));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hippo.isInWater() && hippo.behaviour().equals("defend"),
						"no charge in the water: " + hippo.behaviour() + ", " + hippo.reason()))
				.thenWaitUntil(() -> helper.assertTrue(!hippo.isInWater() && hippo.onGround() && hippo.behaviour().equals("defend"),
						"does not charge ashore: " + hippo.behaviour() + ", " + hippo.reason() + " at "
								+ helper.relativeVec(hippo.position())))
				.thenSucceed();
	}

	/** One block of water is deeper than a frog stands: it leaps in and stays there (#385). */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void frogFleesIntoShallowWater(GameTestHelper helper) {
		Grazer frog = spawn(helper, Species.COMMON_FROG, 8.5, Blocks.AIR);
		for (int x = CHANNEL_FROM; x <= CHANNEL_TO; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, GRASS_Y - 1, z, Blocks.STONE);
			}
		}
		staysInTheWater(helper, frog, 4.5).thenSucceed();
	}

	/** The capybara gallops for the water and swims there. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void capybaraFleesIntoTheWater(GameTestHelper helper) {
		staysInTheWater(helper, spawn(helper, Species.CAPYBARA, 8.5, Blocks.AIR), 2.5).thenSucceed();
	}

	/** The beaver slaps its tail as it gets into the water, not before. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void beaverSlapsItsTailOnceItIsInTheWater(GameTestHelper helper) {
		Grazer beaver = spawn(helper, Species.EURASIAN_BEAVER, 8.5, Blocks.AIR);
		boolean[] slapped = {false};
		helper.onEachTick(() -> {
			if (beaver.action() != null && beaver.action().name().equals("tail_slap")) {
				helper.assertTrue(slapped[0] || hiding(beaver, "flee"), "slapped on land: " + beaver.reason());
				slapped[0] = true;
			}
		});
		staysInTheWater(helper, beaver, 2.5).thenExecute(() -> helper.assertTrue(slapped[0], "never slapped"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void beaverSwimsOutFromTheBankToHide(GameTestHelper helper) {
		hidesAwayFromTheBank(helper, Species.EURASIAN_BEAVER, "flee", 1.5);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void hippoSwimsOutFromTheBankToHide(GameTestHelper helper) {
		hidesAwayFromTheBank(helper, Species.COMMON_HIPPOPOTAMUS, "back_to_water", 5.5);
	}

	/** In water wide enough it hides with some three blocks of it on every side, not at the edge it came in by. */
	private static void hidesAwayFromTheBank(GameTestHelper helper, EntityType<Grazer> type, String flee, double wolf) {
		int bank = 10, end = PAD_SIZE - 1;
		Grazer animal = spawn(helper, type, 7.5, Blocks.AIR);
		for (int x = bank; x < end; x++) {
			for (int z = 1; z < PAD_SIZE - 1; z++) {
				water(helper, x, z);
			}
		}
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(wolf, GRASS_Y + 1, 12.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hiding(animal, flee), "not hiding: " + animal.behaviour() + ", "
						+ animal.reason() + " at " + helper.relativeVec(animal.position())))
				.thenExecuteFor(100, () -> {
					Vec3 at = helper.relativeVec(animal.position());
					helper.assertTrue(at.x > bank + 3 && at.x < end - 3 && at.z > 4 && at.z < end - 3,
							"hides by the bank, at " + at);
				})
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aCapybaraKeepsAwayInTheWater(GameTestHelper helper) {
		keepsAway(helper, Species.CAPYBARA, "flee", 4.5);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aBeaverKeepsAwayInTheWater(GameTestHelper helper) {
		keepsAway(helper, Species.EURASIAN_BEAVER, "flee", 4.5);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aHippoKeepsAwayInTheWater(GameTestHelper helper) {
		keepsAway(helper, Species.COMMON_HIPPOPOTAMUS, "back_to_water", 5.5);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aHippoPaddlesInANarrowLake(GameTestHelper helper) {
		keepsAway(helper, Species.COMMON_HIPPOPOTAMUS, "back_to_water", 5.5, 19);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aFrogKeepsAwayInTheWater(GameTestHelper helper) {
		keepsAway(helper, Species.COMMON_FROG, "flee", 6.5);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aFrogPaddlesInANarrowLake(GameTestHelper helper) {
		keepsAway(helper, Species.COMMON_FROG, "flee", 6.5, 19);
	}

	/** In a lake it swims on out of its hunter's reach, then watches it and paddles, never still for long. */
	private static void keepsAway(GameTestHelper helper, EntityType<Grazer> type, String flee, double wolf) {
		keepsAway(helper, type, flee, wolf, PAD_SIZE - 1);
	}

	/** In a lake as far as {@code end}. */
	private static void keepsAway(GameTestHelper helper, EntityType<Grazer> type, String flee, double wolf, int end) {
		int bank = 9, settles = 240, watched = 400, still = 160;
		Grazer animal = spawn(helper, type, 7.5, Blocks.AIR);
		for (int x = bank; x < end; x++) {
			for (int z = 1; z < PAD_SIZE - 1; z++) {
				water(helper, x, z);
			}
		}
		var hunter = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(wolf, GRASS_Y + 1, 12.5));
		int[] hid = {0, 0};
		double[] swum = {0, 0};
		Vec3[] last = {animal.position()};
		int[] rests = {0};
		helper.onEachTick(() -> {
			if (hiding(animal, flee) && ++hid[0] > settles && hid[0] <= settles + watched) {
				double step = animal.position().subtract(last[0]).horizontalDistance();
				swum[0] += step;
				rests[0] = step > 0.005 ? 0 : rests[0] + 1;
				helper.assertTrue(rests[0] <= still, "floats still in plain view: " + animal.reason());
				Vec3 to = hunter.position().subtract(animal.position());
				double off = Math.toDegrees(Math.atan2(to.z, to.x)) - 90 - animal.yBodyRot;
				hid[1] += Math.abs(Mth.wrapDegrees(off)) < 30 ? 1 : 0;
				swum[1] = animal.distanceTo(hunter);
			}
			last[0] = animal.position();
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(hid[0] > settles + watched, "hid " + hid[0] + ": " + animal.reason());
			helper.assertTrue(swum[0] > 0.5 && swum[1] > 8 && hid[1] > watched / 3, "swam " + swum[0]
					+ " blocks, watched " + hid[1] + " ticks, " + swum[1] + " from its hunter");
		});
	}

	/** With a wolf at {@code wolf} on its side it flees into the channel and stays there. */
	private static GameTestSequence staysInTheWater(GameTestHelper helper, Grazer animal, double wolf) {
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(wolf, GRASS_Y + 1, 12.5));
		return helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hiding(animal, "flee"), "not in the water after " + animal.tickCount
						+ ": " + animal.behaviour() + ", " + animal.reason() + " at " + helper.relativeVec(animal.position())))
				.thenExecuteFor(150, () -> {
					helper.assertTrue(hiding(animal, "flee"), "left the water: " + animal.behaviour() + ", " + animal.reason());
					Vec3 at = helper.relativeVec(animal.position());
					helper.assertTrue(at.x > CHANNEL_FROM && at.x < CHANNEL_TO + 1, "out of the channel at " + at);
				});
	}

	private static boolean hiding(Grazer animal, String flee) {
		return animal.behaviour().equals(flee) && animal.reason().contains("hiding in its water");
	}

	private static void water(GameTestHelper helper, int x, int z) {
		helper.setBlock(x, GRASS_Y, z, Blocks.WATER);
		helper.setBlock(x, GRASS_Y - 1, z, Blocks.WATER);
		helper.setBlock(x, GRASS_Y - 2, z, Blocks.STONE);
	}

	/** Grass over stone, the channel across it, the hungry animal at {@code x} and food in a patch beyond the channel. */
	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, double x, Block food) {
		for (int px = 0; px < PAD_SIZE; px++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(px, GRASS_Y - 1, z, Blocks.STONE);
				helper.setBlock(px, GRASS_Y, z, Blocks.GRASS_BLOCK);
				if (px >= CHANNEL_FROM && px <= CHANNEL_TO) {
					water(helper, px, z);
				}
			}
		}
		for (int px = 19; px <= 21; px++) {
			for (int z = 11; z <= 13; z++) {
				helper.setBlock(px, GRASS_Y + 1, z, food);
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(x, GRASS_Y + 1, 12.5));
		mob.automatic("day");
		return mob;
	}
}
