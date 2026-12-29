package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.Carcass;
import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.WaterHuntDriver;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiPredicate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A hunter that takes its prey from the water (#450, #448), the crocodile's way, run by a {@link WaterHuntDriver} of its
 * own: no lab species hunts from the water yet, so it has the bear's body with a crocodile-shaped plan, its one-shot
 * {@code attack} standing in for the death roll, and vanilla animals for prey. The pool is 3 deep, with a shelf one
 * block wide along its east side, half a block of water over a slab, where the prey stands against a wall, so the strikes cannot knock it
 * out of the hunter's reach and the kill is made from deep water. Between hunts the test keeps it afloat, as its
 * {@code SwimDriver} does in the game.
 *
 * <p>The orca and great white shark run their own plans, by their {@code SwimDriver}, in water 5 blocks deep with their
 * fish all over its floor and a grey seal that has sunk to it for prey. So do the pike, the otter and the grey seal, with
 * smaller prey held afloat: the lab's animals all have 40 health, so it is weakened to one strike.
 */
public final class WaterHuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final int FLOOR_Y = 1;
	private static final int POOL_FROM = 5, POOL_TO = 19, DEPTH = 3, SHELF_FROM = POOL_TO;
	private static final int HOLD = 100;
	private static final Vec3 IN_POOL = new Vec3(POOL_TO - 7.5, FLOOR_Y - 1.0, 12.5);
	private static final Vec3 ON_SHELF = new Vec3(POOL_TO + 0.5, FLOOR_Y + 0.5, 12.5);
	private static final int OPEN_BOTTOM = 1, OPEN_TOP = 5, DEEP_TOP = 11;
	private static final Vec3 ON_BANK = new Vec3(2.5, FLOOR_Y + 1.0, 12.5);
	private static final WaterHuntDriver.Roll ROLL = new WaterHuntDriver.Roll("death_roll", "attack", Set.of("water"));

	/** Hungry in the water: it swims at the pig on the shelf, kills it, rolls it once and eats it. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void itTakesPreyFromTheShallowsRollsItAndEats(GameTestHelper helper) {
		var hunter = new Hunter(helper, plan(ROLL), IN_POOL, 0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, ON_SHELF);
		hunter.killsAndEats(pig, 1);
	}

	/** Where its plan does not roll the kill, it eats it straight away. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void outsideItsRollZonesItEatsWithoutRolling(GameTestHelper helper) {
		var hunter = new Hunter(helper, plan(new WaterHuntDriver.Roll("death_roll", "attack", Set.of("deep"))), IN_POOL,
				0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, ON_SHELF);
		hunter.killsAndEats(pig, 0);
	}

	/** Broken off, it lets its target go; the other tests check that it is its prey for as long as it hunts. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void brokenOffItHasNoTarget(GameTestHelper helper) {
		var hunter = new Hunter(helper, plan(ROLL), IN_POOL, 0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, ON_SHELF);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.mob.getTarget() == pig, "no target: " + hunter.trace))
				.thenExecute(() -> {
					hunter.driver.stop("up for breath");
					helper.assertTrue(hunter.mob.getTarget() == null, "still after it");
				})
				.thenSucceed();
	}

	/** Fed it leaves its kill; hungry again it comes back for the one more meal its returns allow, and then no more. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void itComesBackToItsKill(GameTestHelper helper) {
		var hunter = new Hunter(helper, plan(null, 1), IN_POOL, 0.9);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, ON_SHELF);
		int[] meals = {0};
		boolean[] was = {false};
		helper.onEachTick(() -> {
			boolean now = hunter.eating();
			meals[0] += now && !was[0] ? 1 : 0;
			was[0] = now;
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive() && meals[0] == 1 && hunter.hunger < 0.01
						&& !hunter.driver.active(), "not away from its kill: " + hunter.trace))
				.thenExecute(() -> {
					var kill = hunter.driver.kill();
					helper.assertTrue(kill != null && !kill.hunterAtIt(), "no kill left for others to sense");
					hunter.hunger = 0.9;
				})
				.thenWaitUntil(() -> helper.assertTrue(meals[0] == 2 && hunter.hunger < 0.01 && !hunter.driver.active(),
						"did not eat again: " + hunter.trace))
				.thenExecute(() -> {
					helper.assertTrue(hunter.driver.kill() == null, "kept its kill beyond its returns");
					hunter.hunger = 0.9;
				})
				.thenIdle(5 * SECOND)
				.thenExecute(() -> helper.assertTrue(meals[0] == 2, "came back once too often: " + hunter.trace))
				.thenSucceed();
	}

	/** On the bank, with the pig in reach: it hunts only from the water. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void onLandItDoesNotHunt(GameTestHelper helper) {
		var hunter = new Hunter(helper, plan(ROLL), ON_BANK, 0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, ON_BANK.add(0, 0, 3));
		hunter.leaves("hunts only from the water", pig);
	}

	/** A pig on dry ground is not prey its diet takes, though it is in reach of the water. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void preyOnDryGroundIsLeft(GameTestHelper helper) {
		var hunter = new Hunter(helper, plan(ROLL), new Vec3(POOL_FROM + 1.5, FLOOR_Y - 1.0, 12.5), 0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, ON_BANK);
		hunter.leaves("leaves the pig in ground", pig);
	}

	/** A fed hunter leaves the pig alone. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aFedHunterLeavesPrey(GameTestHelper helper) {
		var hunter = new Hunter(helper, plan(ROLL), IN_POOL, 0.3);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, ON_SHELF);
		hunter.leaves("not hungry enough to hunt", pig);
	}

	@GameTest(structure = PAD, maxTicks = 4000, padding = 32)
	public void theOrcaHuntsRatherThanFishesAndEatsInBitesBreathingBetween(GameTestHelper helper) {
		huntsAndEats(helper, Species.ORCA, true);
	}

	@GameTest(structure = PAD, maxTicks = 4000, padding = 32)
	public void theSharkHuntsRatherThanFishesAndEatsDownThereWithoutDrowning(GameTestHelper helper) {
		huntsAndEats(helper, Species.GREAT_WHITE_SHARK, false);
	}

	/** Its last blow throws the seal onto the bank, a block and more from the water: the orca eats it from the edge. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theOrcaEatsAKillThrownAshoreFromTheWater(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		eatsFromTheEdge(helper, Species.ORCA, OPEN_TOP + 1);
	}

	/** The same in water one block deep, too shallow for the shark. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theSharkEatsAKillThrownIntoTheShallows(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		for (int x = POOL_TO + 1; x <= POOL_TO + 3; x++) {
			for (int z = 11; z <= 13; z++) {
				helper.setBlock(x, OPEN_TOP, z, Blocks.WATER);
			}
		}
		eatsFromTheEdge(helper, Species.GREAT_WHITE_SHARK, OPEN_TOP + 0.1);
	}

	/** The same half a block further in, past its strike: its last blow threw it there. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theSharkEatsAKillThrownPastItsStrike(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		for (int x = POOL_TO + 1; x <= POOL_TO + 3; x++) {
			for (int z = 11; z <= 13; z++) {
				helper.setBlock(x, OPEN_TOP, z, Blocks.WATER);
			}
		}
		eatsWhereItLies(helper, Species.GREAT_WHITE_SHARK, new Vec3(17.5, OPEN_BOTTOM, 12.5),
				new Vec3(POOL_TO + 2.65, OPEN_TOP + 0.1, 12.5));
	}

	/** Its kill lies along the pool's wall, which it touches some 2 blocks before: it swims on up to it, for nothing stops it. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theSharkSwimsAlongTheWallUpToItsKill(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		Vec3 body = new Vec3(17.5, OPEN_BOTTOM, POOL_FROM + 0.36);
		LabAnimal hunter = eatsWhereItLies(helper, Species.GREAT_WHITE_SHARK, new Vec3(11.5, OPEN_BOTTOM, POOL_FROM + 0.45), body);
		helper.onEachTick(() -> {
			if (hunter.action() != null && hunter.reason().equals("at the carcass")) {
				double off = hunter.position().distanceTo(helper.absoluteVec(body));
				helper.assertTrue(off <= hunter.bodyLength() / 2 + 0.1, "bites " + off + " blocks from its kill");
			}
		});
	}

	/** A seal it kills with one blow lies at this height a block and more beyond the pool's edge. */
	private static void eatsFromTheEdge(GameTestHelper helper, EntityType<Grazer> species, double y) {
		eatsWhereItLies(helper, species, new Vec3(17.5, OPEN_BOTTOM, 12.5), new Vec3(POOL_TO + 2.1, y, 12.5));
	}

	/** It kills a weak seal, held where it is, and eats it at the point where its body is put. Returns the hunter. */
	private static LabAnimal eatsWhereItLies(GameTestHelper helper, EntityType<Grazer> species, Vec3 prey, Vec3 body) {
		LabAnimal seal = helper.spawn(Species.GREY_SEAL, prey);
		LabAnimal hunter = helper.spawn(species, new Vec3(prey.x - 5, OPEN_TOP, prey.z));
		seal.setHealth(1);
		hunter.automatic("day");
		Vec3 lies = helper.absoluteVec(body), held = helper.absoluteVec(prey);
		var seen = new LinkedHashSet<String>();
		boolean[] laid = {false};
		helper.onEachTick(() -> {
			seen.add(hunter.behaviour() + ": " + hunter.reason());
			if (seal.isAlive()) {
				seal.snapTo(held.x, held.y, held.z);
			}
			laid[0] = laid[0] || Carcasses.layAt(seal, lies);
			helper.assertFalse(hunter.behaviour().equals("fish"), "left its kill and fishes: " + seen);
		});
		helper.succeedWhen(() -> helper.assertTrue(seen.contains("eat_kill: eating") && hunter.needs().hunger() < 0.1
				&& !hunter.behaviour().equals("eat_kill"), "hunger " + hunter.needs().hunger() + ": " + seen));
		return hunter;
	}

	/** Its kill lies behind a wall in the water: it swims round by the gap at its end. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theOrcaSwimsRoundAWallToItsKill(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		wall(helper);
		eatsWhereItLies(helper, Species.ORCA, new Vec3(12.5, OPEN_BOTTOM, 8.5), new Vec3(17.5, OPEN_BOTTOM, 8.5));
	}

	/** Its kill sank below where it floats: it goes down to it. */
	@GameTest(structure = PAD, maxTicks = 4000, padding = 32)
	public void theCrocodileGoesDownToItsSunkKill(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		eatsWhereItLies(helper, Species.CROCODILE, new Vec3(13.5, OPEN_TOP, 12.5), new Vec3(12.5, OPEN_TOP - 1.2, 12.5));
	}

	/** Its kill lies on the bank: it climbs out to it. */
	@GameTest(structure = PAD, maxTicks = 4000, padding = 32)
	public void theCrocodileClimbsOutToItsKill(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		eatsWhereItLies(helper, Species.CROCODILE, new Vec3(17.5, OPEN_TOP, 12.5), new Vec3(POOL_TO + 2.5, OPEN_TOP + 1, 12.5));
	}

	/** Eating on the bank when a wolf comes near: it runs from it into the water. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterFleesFromItsKillOnLand(GameTestHelper helper) {
		disturbedAtItsKill(helper, Species.EURASIAN_OTTER, Species.COMMON_FROG, false,
				(otter, wolf) -> otter.isInWater() && otter.behaviour().equals("flee"));
	}

	/** Bitten while it eats on the bank: it goes at the wolf, which stands out of its reach, and strikes it. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theCrocodileChargesFromItsKillOnLand(GameTestHelper helper) {
		disturbedAtItsKill(helper, Species.CROCODILE, Species.GREY_SEAL, true,
				(crocodile, wolf) -> wolf.getLastHurtByMob() == crocodile);
	}

	/** Its kill lies on the bank, and once it eats there a wolf 5 blocks along the shore comes; it answers within 8 s. */
	private static void disturbedAtItsKill(GameTestHelper helper, EntityType<Grazer> species, EntityType<Grazer> small,
			boolean bitten, BiPredicate<LabAnimal, Mob> answered) {
		openWater(helper, OPEN_TOP);
		LabAnimal prey = held(helper, small, new Vec3(17.5, OPEN_TOP, 12.5));
		LabAnimal hunter = helper.spawn(species, new Vec3(12.5, OPEN_TOP, 12.5));
		hunter.automatic("day");
		Vec3 lies = helper.absoluteVec(new Vec3(POOL_TO + 3.5, OPEN_TOP + 1, 12.5));
		var seen = new LinkedHashSet<String>();
		Mob[] wolf = {null};
		int[] came = {0};
		boolean[] laid = {false};
		helper.onEachTick(() -> {
			seen.add(hunter.behaviour() + ": " + hunter.reason());
			laid[0] = laid[0] || Carcasses.layAt(prey, lies);
			helper.assertTrue(wolf[0] == null || hunter.tickCount - came[0] <= 8 * SECOND, "does not get away or at it, at "
					+ helper.relativeVec(hunter.position()) + ": " + seen);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!hunter.isInWater() && hunter.behaviour().equals("eat_kill")
						&& (hunter.reason().equals("eating") || hunter.reason().equals("drags its kill into the water")),
						"not at its kill on the bank: " + seen))
				.thenExecute(() -> {
					wolf[0] = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(POOL_TO + 2.5, OPEN_TOP + 1, 17.5));
					came[0] = hunter.tickCount;
					if (bitten) {
						hunter.hurtServer(helper.getLevel(), hunter.damageSources().mobAttack(wolf[0]), 1.0F);
					}
				})
				.thenWaitUntil(() -> helper.assertTrue(answered.test(hunter, wolf[0]), "no answer: " + seen))
				.thenSucceed();
	}

	/** Lava on the shore before its kill, with a way round it: it walks round that. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterGoesRoundLavaToItsKill(GameTestHelper helper) {
		LabAnimal otter = killBeyondLava(helper, Species.EURASIAN_OTTER, Species.COMMON_FROG, 15);
		helper.succeedWhen(() -> helper.assertTrue(otter.reason().equals("eating") && !otter.isInWater(),
				"does not eat: " + told(helper, otter)));
	}

	/** With no way round it leaves its kill there. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theCrocodileLeavesAKillBeyondLava(GameTestHelper helper) {
		LabAnimal crocodile = killBeyondLava(helper, Species.CROCODILE, Species.GREY_SEAL, PAD_SIZE);
		boolean[] went = {false};
		helper.onEachTick(() -> went[0] |= crocodile.reason().equals("going to its kill") && !crocodile.isInWater());
		helper.succeedWhen(() -> helper.assertTrue(went[0] && !crocodile.behaviour().equals("eat_kill"),
				"does not leave it: " + told(helper, crocodile)));
	}

	/** It kills in the pool, and its kill comes to lie on the bank behind two blocks of lava. */
	private static LabAnimal killBeyondLava(GameTestHelper helper, EntityType<Grazer> species, EntityType<Grazer> small, int end) {
		openWater(helper, OPEN_TOP);
		for (int z = 0; z < end; z++) {
			helper.setBlock(POOL_TO + 2, OPEN_TOP, z, Blocks.LAVA);
			helper.setBlock(POOL_TO + 3, OPEN_TOP, z, Blocks.LAVA);
		}
		LabAnimal prey = held(helper, small, new Vec3(17.5, OPEN_TOP, 12.5));
		LabAnimal hunter = helper.spawn(species, new Vec3(12.5, OPEN_TOP, 12.5));
		hunter.automatic("day");
		Vec3 lies = helper.absoluteVec(new Vec3(POOL_TO + 4.5, OPEN_TOP + 1, 12.5));
		boolean[] laid = {false};
		helper.onEachTick(() -> {
			laid[0] = laid[0] || Carcasses.layAt(prey, lies);
			helper.assertTrue(!hunter.isInLava() && hunter.isAlive(), "in the lava: " + told(helper, hunter));
		});
		return hunter;
	}

	/** Across the pool up out of the water, but for the last 4 blocks. */
	private static void wall(GameTestHelper helper) {
		for (int z = POOL_FROM; z <= POOL_TO - 4; z++) {
			for (int y = OPEN_BOTTOM; y <= OPEN_TOP + 3; y++) {
				helper.setBlock(15, y, z, Blocks.STONE);
			}
		}
	}

	/** A seal that is off to the far side as soon as it gets near: its chase ends, and with prey near it does not fish. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theSharkGivesAHuntUpAtItsLimits(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		LabAnimal seal = helper.spawn(Species.GREY_SEAL, new Vec3(6.5, OPEN_BOTTOM, 12.5));
		LabAnimal shark = helper.spawn(Species.GREAT_WHITE_SHARK, new Vec3(17.5, OPEN_TOP, 12.5));
		shark.automatic("day");
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> {
			seen.add(shark.behaviour() + ": " + shark.reason());
			if (shark.distanceTo(seal) < 7) {
				Vec3 far = helper.absoluteVec(new Vec3(shark.getX() - helper.absoluteVec(new Vec3(12.5, 0, 0)).x > 0
						? 6.5 : 18.5, OPEN_BOTTOM, 12.5));
				seal.snapTo(far.x, far.y, far.z);
			}
		});
		helper.succeedWhen(() -> {
			// Its reason for giving up shows only while the hunt owns it: after it, it is beside its prey again.
			helper.assertTrue(seen.stream().anyMatch(s -> s.startsWith("hunt:")) && !shark.behaviour().equals("hunt")
					&& shark.reason().startsWith("prey near, does not fish"), "goes on: " + seen);
			helper.assertTrue(shark.getTarget() == null, "still after " + shark.getTarget());
			helper.assertTrue(seal.getHealth() == seal.getMaxHealth() && seen.stream().noneMatch(s -> s.startsWith("fish")),
					"caught it or fished: " + seen);
		});
	}

	/**
	 * 11 blocks down, with a breath that lasts for the kill and the start of the meal only, so it comes up and returns.
	 * The seal is a weakened one: a whole one takes 7 strikes, one more than that breath leaves.
	 */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOrcaEatsDeepDownOverSeveralBreaths(GameTestHelper helper) {
		openWater(helper, DEEP_TOP);
		LabAnimal seal = helper.spawn(Species.GREY_SEAL, new Vec3(16.5, OPEN_BOTTOM, 12.5));
		LabAnimal orca = helper.spawn(Species.ORCA, new Vec3(8.5, OPEN_BOTTOM, 12.5));
		orca.automatic("day");
		shortOfBreath(orca);
		var seen = new LinkedHashSet<String>();
		seal.setHealth(12);
		// Held on the floor: left to itself its body may come up, and the meal with it.
		Vec3 floor = seal.position();
		helper.onEachTick(() -> {
			if (!seal.isRemoved()) {
				seal.snapTo(floor.x, floor.y, floor.z);
			}
		});
		// Dives with a bite in them: a breath ends one.
		int[] dives = new int[1];
		boolean[] breathed = {true};
		helper.onEachTick(() -> {
			seen.add(orca.behaviour() + ": " + orca.reason());
			if (orca.behaviour().equals("surface")) {
				breathed[0] = true;
			} else if (breathed[0] && (orca.reason().equals("at the carcass") || orca.reason().equals("eating"))) {
				breathed[0] = false;
				dives[0]++;
			}
			helper.assertTrue(orca.getHealth() == orca.getMaxHealth(), "was hurt: " + seen);
		});
		helper.succeedWhen(() -> helper.assertTrue(seal.getLastHurtByMob() == orca && dives[0] >= 2,
				dives[0] + " dives at its kill: " + seen));
	}

	/** Hungry, with a frog 6 blocks off: it glides up, lurks, strikes once and swallows it, with no meal at a kill. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void thePikeLurksStrikesAndSwallows(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		LabAnimal pike = helper.spawn(Species.NORTHERN_PIKE, new Vec3(8.5, OPEN_TOP, 12.5));
		LabAnimal frog = held(helper, Species.COMMON_FROG, new Vec3(14.5, OPEN_TOP, 12.5));
		pike.automatic("day");
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> {
			seen.add(pike.behaviour() + ": " + pike.reason());
			helper.assertFalse(pike.behaviour().equals("eat_kill"), "eats at a carcass: " + seen);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(!frog.isAlive() && frog.getLastHurtByMob() == pike, "not killed: " + seen);
			helper.assertTrue(seen.contains("hunt: lurks"), "did not lurk: " + seen);
			helper.assertTrue(pike.needs().hunger() < 0.1, "not fed: " + pike.needs().hunger() + " " + seen);
		});
	}

	/** A frog that is 4 blocks off once the pike lurks: it does not swim after it, and gives it up when its wait ends. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 32)
	public void thePikeGivesUpPreyThatKeepsAway(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		LabAnimal pike = helper.spawn(Species.NORTHERN_PIKE, new Vec3(8.5, OPEN_TOP, 12.5));
		LabAnimal frog = helper.spawnWithNoFreeWill(Species.COMMON_FROG, new Vec3(13.5, OPEN_TOP, 12.5));
		pike.automatic("day");
		var seen = new LinkedHashSet<String>();
		Vec3[] at = {frog.position()};
		boolean[] lurked = {false};
		helper.onEachTick(() -> {
			seen.add(pike.behaviour() + ": " + pike.reason());
			if (!lurked[0] && pike.reason().equals("lurks")) {
				lurked[0] = true;
				at[0] = pike.position().add(4, 0, 0);
			}
			frog.snapTo(at[0].x, at[0].y, at[0].z);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(lurked[0] && !pike.behaviour().equals("hunt"), "goes on: " + seen);
			helper.assertTrue(frog.getHealth() == frog.getMaxHealth() && !seen.contains("hunt: strikes"),
					"struck: " + seen);
		});
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterCatchesAFrogAndEatsIt(GameTestHelper helper) {
		catchesAndEats(helper, Species.EURASIAN_OTTER, Species.COMMON_FROG);
	}

	/** At its bank a peckish hyena, which is the heavier, takes its catch, and it goes back to the water. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterLosesItsCatchToAHyena(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		helper.setBlock(new BlockPos(POOL_TO + 2, OPEN_TOP + 1, 12), Blocks.CARPET.cyan());
		LabAnimal otter = helper.spawn(Species.EURASIAN_OTTER, new Vec3(8.5, OPEN_TOP, 12.5));
		held(helper, Species.COMMON_FROG, new Vec3(14.5, OPEN_TOP, 12.5));
		otter.automatic("day");
		var seen = new LinkedHashSet<String>();
		// It comes at the meal: the otter would not hunt with a hyena, a threat to it, on its bank.
		LabAnimal[] hyena = {null};
		helper.onEachTick(() -> {
			seen.add("otter " + otter.behaviour() + ": " + otter.reason());
			if (hyena[0] != null) {
				seen.add("hyena " + hyena[0].behaviour() + ": " + hyena[0].reason());
			} else if (otter.behaviour().equals("eat_kill") && otter.reason().equals("eating")) {
				hyena[0] = helper.spawn(Species.SPOTTED_HYENA, new Vec3(POOL_TO + 3.5, OPEN_TOP + 1, 3.5));
				hyena[0].automatic("evening");
				// Hungry enough for a carcass, not for a hunt of its own: it would else go for the otter.
				hyena[0].drives(0.45, 0, false);
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(seen.stream().anyMatch(s -> s.startsWith("otter") && s.contains("gave way to the spotted_hyena")),
					"did not give way: " + seen);
			helper.assertTrue(seen.contains("hyena idle: finished eating"), "the hyena does not eat: " + seen);
			helper.assertTrue(otter.isAlive() && otter.isInWater(), "not back in the water: " + seen);
		});
	}

	/** With a bank near, it swims there with its kill, climbs out and eats there. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterCarriesItsCatchToTheBank(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		carriesToTheBank(helper, 12);
	}

	/** The same with a wall in the water between it and the bank. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterCarriesItsCatchRoundAWall(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		wall(helper);
		carriesToTheBank(helper, 8);
	}

	/** The nearest bank lies behind a wall three blocks above the water, which it cannot climb: it takes the next one. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterCarriesItsCatchToALowerBank(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		highBank(helper);
		carriesToTheBank(helper, 12, 19);
	}

	/** With that bank alone it soon gives it up, and eats its catch in the water. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterEatsBelowABankItCannotClimb(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		highBank(helper);
		LabAnimal otter = helper.spawn(Species.EURASIAN_OTTER, new Vec3(8.5, OPEN_TOP, 12.5));
		held(helper, Species.COMMON_FROG, new Vec3(13.5, OPEN_TOP, 12.5));
		otter.automatic("day");
		int[] carried = {0};
		helper.onEachTick(() -> carried[0] += otter.behaviour().equals("carry") ? 1 : 0);
		helper.succeedWhen(() -> {
			helper.assertTrue(otter.needs().hunger() < 0.1, "not fed: " + otter.needs().hunger() + " " + otter.reason());
			helper.assertTrue(carried[0] > 20 && carried[0] < 300, "carried it for " + carried[0] + " ticks");
		});
	}

	/** Lava between the shore and the bank, with a way round it: it carries its catch round that. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterCarriesItsCatchRoundLava(GameTestHelper helper) {
		LabAnimal otter = carriesPastLava(helper, 15);
		helper.succeedWhen(() -> helper.assertTrue(otter.needs().hunger() < 0.1 && !otter.isInWater()
				&& helper.relativeVec(otter.position()).x > POOL_TO + 3, "not fed at the bank: " + told(helper, otter)));
	}

	/** With no way round it eats its catch elsewhere. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterLeavesABankBeyondLava(GameTestHelper helper) {
		LabAnimal otter = carriesPastLava(helper, PAD_SIZE);
		helper.succeedWhen(() -> helper.assertTrue(otter.needs().hunger() < 0.1, "not fed: " + told(helper, otter)));
	}

	private static LabAnimal carriesPastLava(GameTestHelper helper, int end) {
		openWater(helper, OPEN_TOP);
		for (int z = 0; z < end; z++) {
			helper.setBlock(POOL_TO + 2, OPEN_TOP, z, Blocks.LAVA);
		}
		helper.setBlock(new BlockPos(POOL_TO + 4, OPEN_TOP + 1, 12), Blocks.CARPET.cyan());
		LabAnimal otter = helper.spawn(Species.EURASIAN_OTTER, new Vec3(8.5, OPEN_TOP, 12.5));
		held(helper, Species.COMMON_FROG, new Vec3(13.5, OPEN_TOP, 12.5));
		otter.automatic("day");
		helper.onEachTick(() -> helper.assertTrue(!otter.isInLava() && otter.isAlive(), "in the lava: " + told(helper, otter)));
		return otter;
	}

	private static String told(GameTestHelper helper, LabAnimal otter) {
		return otter.behaviour() + ", " + otter.reason() + " at " + helper.relativeVec(otter.position()) + ", hunger " + otter.needs().hunger();
	}

	private static void highBank(GameTestHelper helper) {
		for (int x = POOL_TO + 1; x < PAD_SIZE; x++) {
			for (int z = 8; z <= 16; z++) {
				for (int y = 1; y <= (x == POOL_TO + 1 ? 3 : 1); y++) {
					helper.setBlock(x, OPEN_TOP + y, z, Blocks.DIRT);
				}
			}
		}
		helper.setBlock(POOL_TO + 2, OPEN_TOP + 2, 12, Blocks.CARPET.cyan());
	}

	private static void carriesToTheBank(GameTestHelper helper, int z) {
		carriesToTheBank(helper, z, z);
	}

	private static void carriesToTheBank(GameTestHelper helper, int z, int bankZ) {
		BlockPos bank = new BlockPos(POOL_TO + 2, OPEN_TOP + 1, bankZ);
		helper.setBlock(bank, Blocks.CARPET.cyan());
		LabAnimal otter = helper.spawn(Species.EURASIAN_OTTER, new Vec3(8.5, OPEN_TOP, z + 0.5));
		LabAnimal frog = held(helper, Species.COMMON_FROG, new Vec3(13.5, OPEN_TOP, z + 0.5));
		otter.automatic("day");
		var seen = new LinkedHashSet<String>();
		boolean[] ate = {false};
		helper.onEachTick(() -> {
			seen.add(otter.behaviour() + ": " + otter.reason());
			// The tick the carry starts or ends, the name and the value may differ by one.
			if (otter.reason().equals("carrying its kill to the bank") && otter.carried() == Species.COMMON_FROG) {
				seen.add("drawn");
			}
			if (otter.behaviour().equals("eat_kill") && otter.action() != null && otter.reason().equals("eating")) {
				ate[0] = true;
				helper.assertTrue(otter.carried() == null, "eats it and still draws it in its mouth");
				double off = otter.position().distanceTo(helper.absoluteVec(Vec3.atBottomCenterOf(bank)));
				helper.assertTrue(!otter.isInWater() && off <= 1.6, "eats " + off + " blocks from the bank: " + seen);
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(!frog.isAlive() && seen.contains("carry: carrying its kill to the bank")
					&& seen.contains("drawn"), "not carried: " + seen);
			helper.assertTrue(ate[0] && otter.needs().hunger() < 0.1 && !otter.behaviour().equals("eat_kill"),
					"not fed: " + otter.needs().hunger() + " " + seen);
		});
	}

	/** Another frog splashes all the while: the otter goes on with its hunt and its meal. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theOtterHuntsAndEatsWhileAFrogSplashes(GameTestHelper helper) {
		openWater(helper, OPEN_TOP);
		LabAnimal otter = helper.spawn(Species.EURASIAN_OTTER, new Vec3(8.5, OPEN_TOP, 12.5));
		LabAnimal frog = held(helper, Species.COMMON_FROG, new Vec3(13.5, OPEN_TOP, 12.5));
		LabAnimal other = held(helper, Species.COMMON_FROG, new Vec3(8.5, OPEN_TOP, 18.5));
		otter.automatic("day");
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> {
			if (helper.getTick() % 20 == 0) {
				otter.hear("noise", other);
			}
			seen.add(otter.behaviour() + ": " + otter.reason());
			helper.assertFalse(otter.behaviour().equals("lookout"), "broke off: " + seen);
		});
		helper.succeedWhen(() -> helper.assertTrue(!(frog.isAlive() && other.isAlive()) && otter.needs().hunger() < 0.1,
				"not fed: " + otter.needs().hunger() + " " + seen));
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void theGreySealCatchesAPlatypusAndEatsIt(GameTestHelper helper) {
		catchesAndEats(helper, Species.GREY_SEAL, Species.PLATYPUS);
	}

	private static void catchesAndEats(GameTestHelper helper, EntityType<Grazer> species, EntityType<Grazer> small) {
		openWater(helper, OPEN_TOP);
		LabAnimal hunter = helper.spawn(species, new Vec3(8.5, OPEN_TOP, 12.5));
		LabAnimal prey = held(helper, small, new Vec3(14.5, OPEN_TOP, 12.5));
		hunter.automatic("day");
		var seen = new LinkedHashSet<String>();
		boolean[] ate = {false};
		helper.onEachTick(() -> {
			seen.add(hunter.behaviour() + ": " + hunter.reason());
			ate[0] |= hunter.behaviour().equals("eat_kill") && hunter.action() != null
					&& hunter.action().name().equals("eat_ground");
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(!prey.isAlive() && prey.getLastHurtByMob() == hunter, "not killed: " + seen);
			helper.assertTrue(ate[0] && hunter.needs().hunger() < 0.1 && !hunter.behaviour().equals("eat_kill"),
					"not fed: " + hunter.needs().hunger() + " " + seen);
		});
	}

	/** Weakened prey that stays where it is put while it lives. */
	private static LabAnimal held(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		LabAnimal prey = helper.spawnWithNoFreeWill(species, at);
		prey.setHealth(4);
		Vec3 put = prey.position();
		helper.onEachTick(() -> {
			if (prey.isAlive()) {
				prey.snapTo(put.x, put.y, put.z);
			}
		});
		return prey;
	}

	/** 12 seconds before it has to come up: a whole breath of an orca's lasts for a kill and all of its meal. */
	private static void shortOfBreath(LabAnimal hunter) {
		hunter.setAirSupply(hunter.getMaxAirSupply() / 5 + 12 * 20);
	}

	private static void huntsAndEats(GameTestHelper helper, EntityType<Grazer> species, boolean breathes) {
		openWater(helper, OPEN_TOP);
		// A rim round the pool: a blow near the surface could throw the seal ashore, out of the hunter's reach.
		for (int i = POOL_FROM - 1; i <= POOL_TO + 1; i++) {
			for (int y = OPEN_TOP + 1; y <= OPEN_TOP + 3; y++) {
				helper.setBlock(i, y, POOL_FROM - 1, Blocks.DIRT);
				helper.setBlock(i, y, POOL_TO + 1, Blocks.DIRT);
				helper.setBlock(POOL_FROM - 1, y, i, Blocks.DIRT);
				helper.setBlock(POOL_TO + 1, y, i, Blocks.DIRT);
			}
		}
		LabAnimal seal = helper.spawn(Species.GREY_SEAL, new Vec3(16.5, OPEN_BOTTOM, 12.5));
		LabAnimal hunter = helper.spawn(species, new Vec3(8.5, OPEN_TOP, 12.5));
		hunter.automatic("day");
		if (breathes) {
			shortOfBreath(hunter);
		}
		var seen = new LinkedHashSet<String>();
		var bites = new TreeSet<Double>();
		Vec3[] fell = new Vec3[1];
		// The orca's is held on the floor: its body may come up, and a meal at the surface needs no breath.
		Vec3 floor = seal.position();
		helper.onEachTick(() -> {
			if (breathes && !seal.isRemoved()) {
				seal.snapTo(floor.x, floor.y, floor.z);
			}
			seen.add(hunter.behaviour() + ": " + hunter.reason());
			// Its body is knocked on for a moment: the kill is where it comes to lie.
			if (Carcasses.of(seal) instanceof Carcass carcass) {
				fell[0] = carcass.position();
			}
			if (fell[0] == null) {
				helper.assertFalse(hunter.behaviour().equals("fish"), "fishes beside its prey: " + seen);
			} else if (hunter.action() != null && (hunter.reason().equals("at the carcass") || hunter.reason().equals("eating"))
					// Not its finish, which plays out as the meal's first ticks begin.
					&& bites.add(hunter.actionState().start())) {
				double off = hunter.position().distanceTo(fell[0]);
				helper.assertTrue(off <= Math.max(2, hunter.bodyLength() / 2 + 0.1), "bites " + off + " blocks from its kill: " + seen);
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(fell[0] != null && seal.getLastHurtByMob() == hunter, "not killed: " + seen);
			helper.assertTrue(bites.size() >= 5 && hunter.needs().hunger() < 0.1
					&& !hunter.behaviour().equals("eat_kill") && !hunter.behaviour().equals("surface"),
					bites.size() + " bites, hunger " + hunter.needs().hunger() + ": " + seen);
			helper.assertTrue(!breathes || seen.stream().anyMatch(s -> s.startsWith("surface")), "never breathed: " + seen);
			helper.assertTrue(hunter.getHealth() == hunter.getMaxHealth(), "was hurt: " + seen);
		});
	}

	/** A pool up to {@code top} over the middle 15 by 15 blocks, with fish all over its floor. */
	private static void openWater(GameTestHelper helper, int top) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
				helper.setBlock(x, OPEN_BOTTOM - 1, z, pool ? Blocks.WOOL.lightBlue() : Blocks.DIRT);
				for (int y = OPEN_BOTTOM; y <= top; y++) {
					helper.setBlock(x, y, z, pool ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
	}

	/** The crocodile's plan as tools/water_hunt_plan.py compiles it, with the bear's clips and a test's hold. */
	private static WaterHuntDriver.Plan plan(WaterHuntDriver.@Nullable Roll roll) {
		return plan(roll, 0);
	}

	private static WaterHuntDriver.Plan plan(WaterHuntDriver.@Nullable Roll roll, int returns) {
		var diet = new HuntRoutine.Diet(1, 500, Map.of("shallows", 6.2F, "water", 6.2F), HuntRoutine.How.AMBUSH,
				List.of(), List.of(new HuntRoutine.Selector("kind", "hoofed")), false);
		var hunt = new HuntRoutine.Hunt("hunt", 0.6, 10, null, "crocodile", Set.of("ground", "shallows", "water"),
				List.of(diet), null, new HuntRoutine.Chase(new Gait("swim", 6.2F), 12), "attack", false,
				new GroundPlan.Duration(160, 160));
		return new WaterHuntDriver.Plan(new HuntRoutine(hunt,
				new GroundPlan.Action("eat_kill", "eat_ground", new GroundPlan.Duration(HOLD, HOLD)), null, returns), roll, 0.4F);
	}

	/** A bear in or by the pool whose water hunt the test ticks itself, at a hunger that only its meals change. */
	private static final class Hunter {
		final GameTestHelper helper;
		final Grazer mob;
		final WaterHuntDriver driver;
		final Set<HuntRoutine.Phase> phases = EnumSet.noneOf(HuntRoutine.Phase.class);
		final List<String> trace = new ArrayList<>();
		double hunger;

		Hunter(GameTestHelper helper, WaterHuntDriver.Plan plan, Vec3 at, double hunger) {
			this.helper = helper;
			this.hunger = hunger;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
					int bottom = x >= SHELF_FROM ? FLOOR_Y : FLOOR_Y - DEPTH + 1;
					for (int y = FLOOR_Y; y > FLOOR_Y - DEPTH; y--) {
						helper.setBlock(x, y, z, pool && y >= bottom ? Blocks.WATER : Blocks.DIRT);
					}
					helper.setBlock(x, FLOOR_Y - DEPTH, z, Blocks.DIRT);
					if (pool && x >= SHELF_FROM) {
						helper.setBlock(x, FLOOR_Y, z,
								Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
					}
					if (!pool) {
						helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
					}
				}
			}
			for (int z = POOL_FROM; z <= POOL_TO; z++) {
				helper.setBlock(POOL_TO + 1, FLOOR_Y + 1, z, Blocks.STONE);
				helper.setBlock(POOL_TO + 1, FLOOR_Y + 2, z, Blocks.STONE);
			}
			mob = helper.spawnWithNoFreeWill(Species.BEAR, at);
			mob.manual();
			driver = new WaterHuntDriver(plan, mob, Hunter::profile, 1);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					driver.mark(mark);
				}
			});
			double afloat = helper.absoluteVec(new Vec3(0, FLOOR_Y + 1, 0)).y - 0.5 * mob.getBbHeight();
			helper.onEachTick(() -> {
				if (!driver.active() && mob.isInWater()) {
					mob.setDeltaMovement(0, Math.clamp((afloat - mob.getY()) * 0.2, -0.1, 0.1), 0);
				}
				this.hunger = driver.tick(this.hunger);
				if (driver.phase() != null) {
					phases.add(driver.phase());
				}
				String now = driver.behaviour() + " " + driver.phase() + " " + driver.zone() + ": " + driver.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		/** The masses are the test's own; the kit knows no vanilla animal's. */
		static HuntRoutine.@Nullable Profile profile(LivingEntity other) {
			String name = EntityType.getKey(other.getType()).getPath();
			return name.equals("pig")
					? new HuntRoutine.Profile(name, null, 80, Set.of("mammal", "hoofed"), Set.of(), 4, Set.of()) : null;
		}

		boolean said(String reason) {
			return trace.stream().anyMatch(t -> t.contains(reason));
		}

		boolean eating() {
			return driver.behaviour().equals("eat_kill") && mob.action() != null && mob.action().name().equals("eat_ground");
		}

		/** Killed by it with a chase and a finish, rolled this many times, then eaten within reach of where it fell. */
		void killsAndEats(LivingEntity prey, int rolls) {
			helper.onEachTick(() -> {
				if (prey.isAlive() || driver.phase() == null) {
					helper.assertTrue(mob.getTarget() == (driver.phase() == null ? null : prey),
							"its target is " + mob.getTarget() + ": " + trace);
				}
				if (eating() && driver.kill() != null) {
					var at = new Vec3(driver.kill().x(), driver.kill().y(), driver.kill().z());
					double off = mob.position().distanceTo(at);
					helper.assertTrue(off <= 1.6, "eats " + off + " blocks from its kill: " + trace);
				}
			});
			helper.startSequence()
					.thenWaitUntil(() -> helper.assertTrue(!prey.isAlive(), "not killed: " + trace))
					.thenExecute(() -> {
						helper.assertTrue(phases.containsAll(Set.of(HuntRoutine.Phase.CHASE, HuntRoutine.Phase.FINISH)),
								"went through " + phases + ": " + trace);
						helper.assertTrue(prey.getLastHurtByMob() == mob, "killed by something else");
						helper.assertTrue(hunger > 0.7, "fed before it ate");
					})
					.thenWaitUntil(() -> helper.assertTrue(eating() && hunger < 0.6, "not eating: " + trace))
					.thenWaitUntil(() -> helper.assertTrue(hunger < 0.01 && !driver.active() && mob.action() == null,
							"not fed: " + trace))
					.thenExecute(() -> helper.assertTrue(trace.stream().filter(t -> t.contains("rolls its kill")).count()
							== rolls, "rolled other than " + rolls + " times: " + trace))
					.thenSucceed();
		}

		void leaves(String why, LivingEntity prey) {
			helper.onEachTick(() -> helper.assertTrue(!driver.active() && mob.action() == null, "hunted: " + trace));
			helper.startSequence()
					.thenWaitUntil(() -> helper.assertTrue(said(why), "no reason: " + trace))
					.thenIdle(5 * SECOND)
					.thenExecute(() -> helper.assertTrue(prey.isAlive() && prey.getHealth() == prey.getMaxHealth(),
							"hurt"))
					.thenSucceed();
		}
	}
}
