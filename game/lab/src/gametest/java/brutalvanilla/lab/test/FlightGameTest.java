package brutalvanilla.lab.test;

import brutalvanilla.kit.FlightDriver;
import brutalvanilla.kit.FlightRoutine;
import brutalvanilla.kit.FlightRoutine.Where;
import brutalvanilla.kit.FlitDriver;
import brutalvanilla.kit.FlitRoutine;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.kit.Wings;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.GriffonVultureFlight;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A flier's tick (#449) drives {@link FlightRoutine}: it soars in circles by day, comes down to a carcass and eats,
 * flies to its ledge at dusk and before a night's rest, rests where it starts if that is its ledge, and starts over
 * after the rest. The parrot's body and clips, with a routine built here in the shape the compiler is to emit for a
 * soaring bird such as the griffon vulture: {@code soar}, a carrion feed, {@code fly_to_ledge} tired or at dusk, and a
 * rest at the ledge tired or at night. The soar is 14 blocks up instead of the vulture's 40, to keep the test short;
 * the sky is open above these tests, so the circle clears the pad's walls.
 */
public final class FlightGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	/** An environment of its own, which runs its test while no others do. */
	private static final String APART = "brutalvanilla-lab-test:apart";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final int SECOND = 20;
	private static final long DAWN = 0, DAY = 6000, DUSK = 12500, NIGHT = 18000;
	/** The ledge: the top of a stone pillar 3 blocks high; the bird stands in the block above it. */
	private static final BlockPos LEDGE = new BlockPos(18, FLOOR_Y + 4, 12);
	private static final Vec3 ON_LEDGE = Vec3.atBottomCenterOf(LEDGE);
	private static final Vec3 ON_GROUND = new Vec3(6.5, FLOOR_Y + 1.0, 12.5);
	private static final Vec3 ON_WOLF = new Vec3(12.5, FLOOR_Y + 1.0, 12.5);
	/** Seven layers: it holds an animal up three quarters of a block. */
	private static final BlockState DEEP_SNOW = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 7);
	private static final double SOAR_HEIGHT = 14;
	/** A recovery in small: a hit wakes it, until no threat within 12 for 5 s. */
	private static final GroundPlan.Recovery RECOVERY = new GroundPlan.Recovery(12, 5 * SECOND);
	/** Blocks round the pad kept loaded: more than its circle reaches past the pad. */
	private static final int AROUND = 24;
	private static final int POOL_DEEP = 3;
	/** In the shape {@code tools/flight_plan.py} writes a soaring plan's {@code PLAN}. */
	private static final FlightDriver.Plan PLAN = new FlightDriver.Plan(
			new FlightRoutine(
					new FlightRoutine.Soar("soar", SOAR_HEIGHT, new GroundPlan.Duration(30 * SECOND, 30 * SECOND), 0.2),
					new FlightRoutine.Feed(action("eat_held", 60), 0.3, 48),
					new FlightRoutine.FlyTo("fly_to_ledge", "ledge", 0.5),
					new FlightRoutine.Rest(action("sleep", 200), 0.6, true)),
			new FlightDriver.Times(Gate.is(Phase.DAY), Gate.is(Phase.NIGHT), Gate.is(Phase.DUSK)),
			new FlightDriver.Gait("fly", 6), new FlightDriver.Gait("fly", 6), 1);

	/** Fed and rested at the bottom of a pool: it swims to its bank, stays there and does not drown. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void comesUpOutOfDeepWater(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0, 0, DAWN);
		pool(helper, POOL_DEEP);
		neverDrowns(helper, flier);
		staysOut(helper, flier);
	}

	/** Its ledge walled in behind a pool and a high wall: having given it up, it does not come down in the pool to drown. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 48, skyAccess = true)
	public void doesNotComeDownInAPoolShortOfItsLedge(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0, 0, DUSK);
		wallInLedge(helper);
		pool(helper, 20);
		neverDrowns(helper, flier);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.trace.stream().anyMatch(t -> t.contains("gave up")),
						"never gave up: " + flier.trace))
				.thenIdle(30 * SECOND)
				.thenSucceed();
	}

	/** Hungry, a carcass at the bottom of a pool: it leaves that alone and does not drown. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 48, skyAccess = true)
	public void leavesACarcassInDeepWaterAlone(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_LEDGE, 0.8, 0, DAY);
		pool(helper, POOL_DEEP);
		flier.carcass = helper.absoluteVec(ON_GROUND);
		neverDrowns(helper, flier);
		helper.startSequence()
				.thenExecuteFor(60 * SECOND, () -> helper.assertFalse(flier.mob.isInWater(), "in the pool: " + flier.trace))
				.thenSucceed();
	}

	/** Its rest place is the air right above a pool, as for one that started out there: it stays out of the water. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 48, skyAccess = true)
	public void doesNotRestOnDeepWater(GameTestHelper helper) {
		Flier flier = new Flier(helper, PLAN, ON_LEDGE, 0, 0, DUSK, new BlockPos(6, FLOOR_Y + POOL_DEEP + 1, 12), 0);
		pool(helper, POOL_DEEP);
		helper.startSequence()
				.thenExecuteFor(60 * SECOND, () -> helper.assertFalse(flier.mob.isInWater(), "in the pool: " + flier.trace))
				.thenSucceed();
	}

	/** Tired by night, its rest place in a pool: it sleeps on dry ground, wherever it started. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void aVultureWhoseRestPlaceIsUnderWaterSleepsWhereItStands(GameTestHelper helper) {
		sleepsAshore(helper, ON_LEDGE, false);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void aVultureSleepsWhereItGotOutOfThePool(GameTestHelper helper) {
		sleepsAshore(helper, ON_GROUND, false);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void aVultureThatStartsOverAPoolComesDownAndSleepsAshore(GameTestHelper helper) {
		sleepsAshore(helper, ON_GROUND.add(0, POOL_DEEP + 6, 0), true);
	}

	private static void sleepsAshore(GameTestHelper helper, Vec3 at, boolean aloft) {
		Flier flier = new Flier(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, at, 0, 1, NIGHT,
				new BlockPos(6, FLOOR_Y + POOL_DEEP + 1, 12), 0);
		pool(helper, POOL_DEEP);
		flier.mob.setNoGravity(aloft);
		neverDrowns(helper, flier);
		helper.succeedWhen(() -> helper.assertTrue(flier.sleeps() && !flier.mob.isInWater(), "awake: " + flier.trace));
	}

	/** Its rest place is the bottom of the pool it starts in, too deep for its head by an inch. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 48, skyAccess = true)
	public void aVultureSwimsOutOfAPoolJustOverItsHead(GameTestHelper helper) {
		swimsOut(helper, ON_GROUND, 1, DAY, 0, false);
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 48, skyAccess = true)
	public void aVultureSwimsOutFromTheMiddleOfAPool(GameTestHelper helper) {
		swimsOut(helper, ON_GROUND, POOL_DEEP, DAY, 0, false);
	}

	/** By night it would sleep where it stands. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 48, skyAccess = true)
	public void aTiredVultureSwimsOutFromTheCornerOfAPool(GameTestHelper helper) {
		swimsOut(helper, ON_GROUND.add(-4, 0, -11), 2, NIGHT, 0, false);
	}

	/** At a carcass on the bottom it would eat. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 48, skyAccess = true)
	public void aVultureLeavesTheCarcassItDrownsAt(GameTestHelper helper) {
		swimsOut(helper, ON_GROUND, 1, DAY, 0.9, false);
	}

	/** Its wings carry it under water, as after a glide that ended there. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 48, skyAccess = true)
	public void aVultureOnTheWingUnderWaterSwimsOut(GameTestHelper helper) {
		swimsOut(helper, ON_GROUND, POOL_DEEP, DAY, 0, true);
	}

	/** @param aloft whether it starts on its wings under water, not on the bottom */
	private static void swimsOut(GameTestHelper helper, Vec3 at, int deep, long dayTime, double hunger, boolean aloft) {
		Flier flier = new Flier(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, at, hunger, 0, dayTime,
				BlockPos.containing(at), 0);
		pool(helper, 20, deep);
		flier.mob.setNoGravity(aloft);
		if (hunger > 0) {
			flier.carcass = helper.absoluteVec(at);
		}
		neverDrowns(helper, flier);
		staysOut(helper, flier);
	}

	/** It gets out of the water, and does not go back into it. */
	private static void staysOut(GameTestHelper helper, Flier flier) {
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.mob.tickCount > SECOND && !flier.mob.isInWater(),
						"still in the pool: " + flier.trace))
				.thenIdle(5 * SECOND)
				.thenExecuteFor(30 * SECOND, () -> helper.assertFalse(flier.mob.isInWater(), "back in the pool: " + flier.trace))
				.thenSucceed();
	}

	/** No bank it gets up: it takes off from the water and gets away over the walls. */
	@GameTest(structure = PAD, maxTicks = 1800, padding = 48, skyAccess = true)
	public void aVultureTakesOffFromAPoolItCannotClimbOutOf(GameTestHelper helper) {
		Flier flier = new Flier(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, ON_GROUND, 0, 0, DAY, LEDGE, 0);
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean wall = x == 0 || z == 0 || x == PAD_SIZE - 1 || z == PAD_SIZE - 1;
				for (int y = 1; y <= (wall ? POOL_DEEP + 4 : POOL_DEEP); y++) {
					helper.setBlock(x, FLOOR_Y + y, z, wall ? Blocks.STONE : Blocks.WATER);
				}
			}
		}
		neverDrowns(helper, flier);
		int over = helper.absolutePos(new BlockPos(0, FLOOR_Y + POOL_DEEP + 8, 0)).getY();
		helper.succeedWhen(() -> helper.assertTrue(flier.mob.getY() > over, "still in there: " + flier.trace));
	}

	/** Hungry on its ledge, a carcass in water that is just over its head. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 48, skyAccess = true)
	public void aVultureLeavesACarcassJustUnderWaterAlone(GameTestHelper helper) {
		leavesCarcass(helper, 1);
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 48, skyAccess = true)
	public void aVultureLeavesACarcassAtTheBottomOfAPoolAlone(GameTestHelper helper) {
		leavesCarcass(helper, 2);
	}

	private static void leavesCarcass(GameTestHelper helper, int deep) {
		Flier flier = new Flier(helper, Species.GRIFFON_VULTURE, GriffonVultureFlight.PLAN, ON_LEDGE, 0.8, 0, DAY, LEDGE, 0);
		pool(helper, deep, deep);
		flier.carcass = helper.absoluteVec(ON_GROUND);
		helper.startSequence()
				.thenExecuteFor(60 * SECOND, () -> helper.assertFalse(flier.mob.isInWater(), "in the pool: " + flier.trace))
				.thenSucceed();
	}

	/** A pool from the pad's one side to a wall {@code height} blocks high before the ledge's pillar. */
	private static void pool(GameTestHelper helper, int height) {
		pool(helper, height, POOL_DEEP);
	}

	private static void pool(GameTestHelper helper, int height, int deep) {
		for (int x = 1; x <= 12; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean water = x > 1 && x < 12 && z > 0 && z < PAD_SIZE - 1;
				for (int y = 1; y <= (x == 12 ? height : deep); y++) {
					helper.setBlock(x, FLOOR_Y + y, z, water ? Blocks.WATER : Blocks.STONE);
				}
			}
		}
	}

	private static void neverDrowns(GameTestHelper helper, Flier flier) {
		helper.onEachTick(() -> helper.assertTrue(flier.mob.isAlive() && flier.mob.getAirSupply() > 0,
				"drowns: " + flier.trace));
	}

	/** Hungry on the ground, a carcass far off behind a wall: it flies there. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 48, skyAccess = true)
	public void fliesToAFarCarcassBehindAWall(GameTestHelper helper) {
		eatsBehindAWall(helper, 14);
	}

	/** One near enough to walk to: stopped by the wall, it takes off instead of standing there. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 48, skyAccess = true)
	public void fliesToANearCarcassItCannotWalkTo(GameTestHelper helper) {
		eatsBehindAWall(helper, 3);
	}

	/** Another stands on the carcass: it walks up to the corner beside that and eats there, and does not take off. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 48, skyAccess = true)
	public void staysDownBesideASharedCarcass(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0.8, 0, DAY);
		Vec3 carcass = ON_GROUND.add(2, 0, 2);
		flier.carcass = helper.absoluteVec(carcass);
		helper.spawnWithNoFreeWill(Species.PARROT, carcass).manual();
		helper.onEachTick(() -> helper.assertTrue(flier.driver.where() != Where.AIR, "took off: " + flier.trace));
		helper.succeedWhen(() -> helper.assertTrue(flier.mob.action() != null
				&& flier.mob.action().name().equals("eat_held"), "not eating, " + flier.mob.position().distanceTo(flier.carcass)
				+ " off: " + flier.trace));
	}

	private static void eatsBehindAWall(GameTestHelper helper, int away) {
		Flier flier = new Flier(helper, ON_GROUND, 0.8, 0, DAY);
		flier.carcass = helper.absoluteVec(ON_GROUND.add(away, 0, 3));
		for (int x = 0; x < PAD_SIZE; x++) {
			helper.setBlock(x, FLOOR_Y + 1, 14, Blocks.STONE);
			helper.setBlock(x, FLOOR_Y + 2, 14, Blocks.STONE);
		}
		helper.succeedWhen(() -> helper.assertTrue(flier.mob.action() != null
				&& flier.mob.action().name().equals("eat_held"), "not eating, " + flier.mob.position().distanceTo(flier.carcass)
				+ " off: " + flier.trace));
	}

	/** Hungry by day with no carcass: it takes off and goes round in circles about its soar's height up, near where it started. */
	// Its climb takes up to 20 s, a wide circle 40 s, and it may glide over to another patch of rising air in between. Each
	// soar of 30 s has its middle where the last one ended, but no farther than two common circles from its ledge.
	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void soarsInCirclesByDay(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0.5, 0, DAY);
		Vec3 centre = flier.mob.position();
		// how far it has turned, and the least and the most of it: a circle the other way does not undo one flown
		double[] turned = {0, 0, 0};
		float[] last = {flier.mob.getYRot()};
		boolean[] up = {false};
		helper.onEachTick(() -> {
			Vec3 at = flier.mob.position();
			double out = Math.hypot(at.x - centre.x, at.z - centre.z);
			helper.assertTrue(out < 8 * flier.mob.wings().soarRadius(), "strayed " + out + ": " + flier.trace);
			float turn = Mth.wrapDegrees(flier.mob.getYRot() - last[0]);
			last[0] = flier.mob.getYRot();
			// Once up it counts at every height: off the raised pad it soars over lower ground.
			up[0] |= at.y - centre.y > SOAR_HEIGHT / 2;
			if (up[0]) {
				turned[0] += turn;
				turned[1] = Math.min(turned[1], turned[0]);
				turned[2] = Math.max(turned[2], turned[0]);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(turned[2] - turned[1] > 360,
						"not once round a circle (" + (turned[2] - turned[1]) + " degrees): " + flier.trace))
				.thenExecute(() -> {
					helper.assertTrue(flier.driver.where() == Where.AIR, "not in the air: " + flier.trace);
					helper.assertTrue(flier.driver.behaviour().equals("soar"), "chose " + flier.trace);
				})
				.thenSucceed();
	}

	/** Soaring far from its ledge it comes back over the country round it. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void soarsBackToItsRange(GameTestHelper helper) {
		FlightRoutine routine = PLAN.routine();
		FlightDriver.Plan longSoar = new FlightDriver.Plan(new FlightRoutine(
				new FlightRoutine.Soar("soar", SOAR_HEIGHT, new GroundPlan.Duration(150 * SECOND, 150 * SECOND), 0.2),
				routine.feed(), routine.flyTo(), routine.rest()), PLAN.times(), PLAN.soar(), PLAN.fly(), PLAN.walk());
		// It soars up to 3.2 common circles from the middle, so without coming back it stays 4.8 off.
		Flier flier = new Flier(helper, longSoar, ON_GROUND, 0.5, 0, DAY, 8);
		double radius = flier.mob.wings().soarRadius();
		helper.succeedWhen(() -> {
			double off = Vec3.atBottomCenterOf(flier.home).subtract(flier.mob.position()).horizontalDistance();
			helper.assertTrue(off < 4 * radius, off / radius + " circles from its ledge: " + flier.trace);
		});
	}

	/** Into a corner of the ticking chunks, at which neither side is the better one: over the edge it would hang still. */
	@GameTest(structure = PAD, environment = APART, maxTicks = 700, padding = 48, skyAccess = true)
	public void eaglesTurnBackFromACornerOfTheTickingChunks(GameTestHelper helper) {
		BlockPos.MutableBlockPos edge = helper.absolutePos(new BlockPos(12, 0, 12)).mutable();
		for (Direction way : new Direction[] {Direction.EAST, Direction.SOUTH}) {
			while (helper.getLevel().isPositionEntityTicking(edge.relative(way))) {
				edge.move(way);
			}
		}
		holds(helper, edge);
		RandomSource random = helper.getLevel().getRandom();
		List<LabAnimal> eagles = new ArrayList<>();
		int[] tick = {0};
		helper.onEachTick(() -> {
			if (tick[0]++ % (5 * SECOND) == 0) {
				eagles.forEach(LabAnimal::discard);
				eagles.clear();
				for (int i = 0; i < 16; i++) {
					// Each at a height of its own, so that none is in another's way.
					LabAnimal eagle = helper.spawnWithNoFreeWill(Species.GOLDEN_EAGLE, new Vec3(12, 20 + 5 * i, 12));
					double off = 14 + 6 * random.nextDouble();
					eagle.snapTo(edge.getX() - off, eagle.getY(), edge.getZ() - off, -55 + 20 * random.nextFloat(), 0);
					eagle.automatic("day");
					eagle.setNoGravity(true);
					eagle.setDeltaMovement(Vec3.directionFromRotation(0, eagle.getYRot()).scale(0.45));
					eagles.add(eagle);
				}
			}
			for (LabAnimal eagle : eagles) {
				helper.assertTrue(helper.getLevel().isPositionEntityTicking(eagle.blockPosition()),
						"over the edge: " + eagle.position() + " moving " + eagle.getDeltaMovement());
			}
		});
		helper.runAfterDelay(30 * SECOND, helper::succeed);
	}

	/** The edge of the ticking chunks stays where it is when other tests' chunks come and go. */
	private static void holds(GameTestHelper helper, BlockPos edge) {
		for (int x = edge.getX() - 64 >> 4; x <= edge.getX() >> 4; x++) {
			for (int z = edge.getZ() - 64 >> 4; z <= edge.getZ() + 64 >> 4; z++) {
				if (helper.getLevel().isPositionEntityTicking(new BlockPos(x << 4, edge.getY(), z << 4))) {
					helper.getLevel().setChunkForced(x, z, true);
				}
			}
		}
	}

	/**
	 * Its ledge lies behind it, and the edge of the ticking chunks on the side on which it would turn back the shorter way:
	 * it goes round the other way, and does not fly on along the edge, off from its ledge.
	 */
	@GameTest(structure = PAD, environment = APART, maxTicks = 300, padding = 48, skyAccess = true)
	public void vulturesTurnBackToTheirLedgeBesideTheTickingEdge(GameTestHelper helper) {
		BlockPos.MutableBlockPos edge = helper.absolutePos(new BlockPos(12, 0, 12)).mutable();
		while (helper.getLevel().isPositionEntityTicking(edge.relative(Direction.EAST))) {
			edge.move(Direction.EAST);
		}
		holds(helper, edge);
		RandomSource random = helper.getLevel().getRandom();
		List<LabAnimal> vultures = new ArrayList<>();
		List<Vec3> ledges = new ArrayList<>();
		for (int i = 0; i < 16; i++) {
			// Each at a height of its own, so that none is in another's way.
			LabAnimal vulture = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE, new Vec3(12, 20 + 5 * i, 12));
			vulture.manual();
			vulture.snapTo(edge.getX() - 8 - 8 * random.nextDouble(), vulture.getY(), vulture.getZ(),
					-1 - 5 * random.nextFloat(), 0);
			vulture.setNoGravity(true);
			vulture.setDeltaMovement(Vec3.directionFromRotation(0, vulture.getYRot()).scale(0.44));
			vultures.add(vulture);
			ledges.add(vulture.position().add(0, -9, -38));
		}
		helper.onEachTick(() -> {
			for (int i = 0; i < vultures.size(); i++) {
				vultures.get(i).wings().land(ledges.get(i), 8.5, Wings.CALM);
			}
		});
		helper.runAfterDelay(12 * SECOND, () -> {
			List<Long> off = new ArrayList<>();
			for (int i = 0; i < vultures.size(); i++) {
				off.add(Math.round(ledges.get(i).subtract(vultures.get(i).position()).horizontalDistance()));
			}
			helper.assertTrue(off.stream().allMatch(blocks -> blocks < 38), "not on their way back, blocks off their ledges: " + off);
			helper.succeed();
		});
	}

	/**
	 * A wall higher than its soar beside its circle: it gets up over it and circles, and is not held at the wall. Where to
	 * it drifts meanwhile is left to its roaming.
	 */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void soarsOverAWallInItsWay(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0.5, 0, DAY);
		BlockPos start = BlockPos.containing(ON_GROUND);
		for (BlockPos pos : BlockPos.betweenClosed(start.offset(10, 0, -5), start.offset(10, (int) SOAR_HEIGHT + 6, 5))) {
			helper.setBlock(pos, Blocks.STONE);
		}
		Vec3 centre = flier.mob.position();
		float[] heading = {flier.mob.getYRot(), 0};
		double[] highest = {0};
		helper.onEachTick(() -> {
			highest[0] = Math.max(highest[0], flier.mob.getY() - centre.y);
			heading[1] += Mth.wrapDegrees(flier.mob.getYRot() - heading[0]);
			heading[0] = flier.mob.getYRot();
		});
		helper.succeedWhen(() -> helper.assertTrue(flier.driver.behaviour().equals("soar")
				&& highest[0] > SOAR_HEIGHT - 2 && Math.abs(heading[1]) > 270,
				"got up " + highest[0] + ", turned " + heading[1] + ": " + flier.trace));
	}

	/** On the ground under a tree's crown, which stops it on its way straight up: it flies out from under it and circles. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void soarsOutFromUnderACrown(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0.5, 0, DAY);
		crown(helper);
		neverInABlock(helper, flier);
		double ground = flier.mob.getY();
		helper.succeedWhen(() -> helper.assertTrue(flier.driver.behaviour().equals("soar")
				&& flier.mob.getY() - ground > SOAR_HEIGHT - 2, "still " + (flier.mob.getY() - ground) + " up: " + flier.trace));
	}

	/** The same at dusk, on its way to its ledge. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void fliesToItsLedgeFromUnderACrown(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0, 0, DUSK);
		crown(helper);
		neverInABlock(helper, flier);
		helper.succeedWhen(() -> {
			helper.assertTrue(flier.driver.where() == Where.LEDGE, "not at its ledge: " + flier.trace);
			helper.assertTrue(flier.trace.stream().noneMatch(t -> t.contains("gave up")), "gave it up first: " + flier.trace);
		});
	}

	/** A crown five wide, two blocks over where the bird starts, on a trunk beside it. */
	private static void crown(GameTestHelper helper) {
		BlockPos start = BlockPos.containing(ON_GROUND);
		for (BlockPos pos : BlockPos.betweenClosed(start.offset(-2, 2, -2), start.offset(2, 3, 2))) {
			helper.setBlock(pos, Blocks.OAK_LOG);
		}
		for (int y = 0; y < 2; y++) {
			helper.setBlock(start.offset(1, y, 0), Blocks.OAK_LOG);
		}
	}

	/** Soaring when a carcass appears and hunger rises: it comes down to it, lands there and eats until fed. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void comesDownToACarcassAndEats(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0.5, 0, DAY);
		Vec3 carcass = helper.absoluteVec(new Vec3(4.5, FLOOR_Y + 1.0, 18.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.mob.getY() > helper.absoluteVec(ON_GROUND).y
						+ SOAR_HEIGHT - 2, "did not climb: " + flier.trace))
				.thenExecute(() -> {
					flier.carcass = carcass;
					flier.driver.drives(0.8, 0);
				})
				.thenWaitUntil(() -> helper.assertTrue(flier.mob.action() != null
						&& flier.mob.action().name().equals("eat_held"), "not eating: " + flier.trace))
				.thenExecute(() -> {
					helper.assertTrue(flier.driver.where() == Where.GROUND, "eats in the air: " + flier.trace);
					helper.assertTrue(flier.mob.position().distanceTo(carcass) <= FlightRoutine.AT_FOOD,
							"eats away from the carcass: " + flier.trace);
					helper.assertTrue(flier.trace.stream().anyMatch(t -> t.contains("landed by the carcass")),
							"did not fly down to it: " + flier.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.needs().hunger() < 0.3, "still hungry: "
						+ flier.trace))
				.thenSucceed();
	}

	/** A carcass is as near as it lies across, however high over it the bird soars. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 48, skyAccess = true)
	public void comesDownToACarcassFartherBelowThanItSees(GameTestHelper helper) {
		double height = 32, sees = 20;
		FlightRoutine routine = PLAN.routine();
		var plan = new FlightDriver.Plan(new FlightRoutine(
				new FlightRoutine.Soar("soar", height, new GroundPlan.Duration(30 * SECOND, 30 * SECOND), 0.2),
				new FlightRoutine.Feed(action("eat_held", 60), 0.3, sees), routine.flyTo(), routine.rest()),
				PLAN.times(), PLAN.soar(), PLAN.fly(), PLAN.walk());
		Flier flier = new Flier(helper, plan, ON_GROUND, 0.5, 0, DAY);
		double up = helper.absoluteVec(ON_GROUND).y + sees;
		Walls.open(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.mob.getY() > up, "did not climb: " + flier.trace))
				.thenExecute(() -> flier.carcass = helper.absoluteVec(new Vec3(4.5, FLOOR_Y + 1.0, 18.5)))
				.thenWaitUntil(() -> helper.assertTrue(flier.mob.action() != null
						&& flier.mob.action().name().equals("eat_held"), "not eating: " + flier.trace))
				.thenSucceed();
	}

	/**
	 * Flying down to one carcass when it goes and another is now the nearest: it turns to the new one, lands there and
	 * eats it, never landing at the first.
	 */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void turnsToTheNearestCarcassWhenItsOwnGoes(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0.5, 0, DAY);
		Vec3 first = helper.absoluteVec(new Vec3(4.5, FLOOR_Y + 1.0, 18.5));
		Vec3 second = helper.absoluteVec(new Vec3(20.5, FLOOR_Y + 1.0, 4.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.mob.getY() > helper.absoluteVec(ON_GROUND).y
						+ SOAR_HEIGHT - 2, "did not climb: " + flier.trace))
				.thenExecute(() -> {
					flier.carcass = first;
					flier.driver.drives(0.8, 0);
				})
				.thenIdle(SECOND)
				.thenExecute(() -> {
					helper.assertTrue(flier.driver.where() == Where.AIR && flier.trace.getLast().contains("carcass"),
							"not on its way to the first carcass: " + flier.trace);
					flier.carcass = second;
				})
				.thenWaitUntil(() -> helper.assertTrue(flier.mob.action() != null
						&& flier.mob.action().name().equals("eat_held"), "not eating: " + flier.trace))
				.thenExecute(() -> {
					helper.assertTrue(flier.landedAt != null && flier.landedAt.distanceTo(second)
							<= FlightRoutine.AT_FOOD, "landed at " + flier.landedAt + ", not by the carcass now there: "
							+ flier.trace);
					helper.assertTrue(flier.mob.position().distanceTo(second) <= FlightRoutine.AT_FOOD,
							"eats away from the carcass: " + flier.trace);
					helper.assertTrue(flier.trace.stream().anyMatch(t -> t.contains("to the nearest carcass")),
							"did not turn: " + flier.trace);
				})
				.thenSucceed();
	}

	/**
	 * A carcass under a tree's crown, seen from the low ground beside it only, and another on a plateau, seen from over
	 * the crown only: it does not turn between the two for good, but keeps to one and eats.
	 */
	@GameTest(structure = PAD, maxTicks = 900, padding = 48, skyAccess = true)
	public void doesNotHoverBetweenTwoCarcasses(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(18, FLOOR_Y, 0, PAD_SIZE - 1, FLOOR_Y + 2, PAD_SIZE - 1)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		for (BlockPos pos : BlockPos.betweenClosed(6, FLOOR_Y + 4, 10, 10, FLOOR_Y + 5, 14)) {
			helper.setBlock(pos, Blocks.OAK_LOG);
		}
		helper.setBlock(8, FLOOR_Y + 1, 12, Blocks.CARPET.pink());
		helper.setBlock(21, FLOOR_Y + 3, 12, Blocks.CARPET.pink());
		Grazer vulture = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE, new Vec3(13.5, FLOOR_Y + 9, 12.5));
		vulture.setNoGravity(true);
		vulture.automatic("day");
		helper.succeedWhen(() -> helper.assertTrue(vulture.action() != null
				&& vulture.action().name().equals("eat_ground"), "does not eat, at " + helper.relativeVec(vulture.position())
				+ ": " + vulture.behaviour() + ": " + vulture.reason()));
	}

	/**
	 * Leaving its ledge for a carcass behind a wall as high as it flies: it clears the
	 * wall and comes down to eat, never inside a block.
	 */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void climbsOverAWallInItsWay(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_LEDGE, 0.8, 0, DAY);
		Vec3 carcass = helper.absoluteVec(ON_GROUND);
		flier.carcass = carcass;
		for (int z = 8; z <= 16; z++) {
			for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 4; y++) {
				helper.setBlock(12, y, z, Blocks.STONE);
			}
		}
		neverInABlock(helper, flier);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.mob.action() != null
						&& flier.mob.action().name().equals("eat_held"), "not eating: " + flier.trace))
				.thenExecute(() -> {
					helper.assertTrue(flier.landedAt != null && flier.landedAt.distanceTo(carcass)
							<= FlightRoutine.AT_FOOD, "landed at " + flier.landedAt + ": " + flier.trace);
				})
				.thenSucceed();
	}

	/**
	 * Coming down to a carcass walled in under a roof: it gives the carcass up, at the latest from the ground outside,
	 * says why, and soars again; it does not try that carcass again at once.
	 */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void givesUpACarcassUnderARoof(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0.5, 0, DAY);
		Vec3 carcass = helper.absoluteVec(new Vec3(4.5, FLOOR_Y + 1.0, 18.5));
		for (int x = 1; x <= 8; x++) {
			for (int z = 15; z <= 22; z++) {
				boolean wall = x == 1 || x == 8 || z == 15 || z == 22;
				for (int y = FLOOR_Y + (wall ? 1 : 6); y <= FLOOR_Y + 6; y++) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
		neverInABlock(helper, flier);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.mob.getY() > helper.absoluteVec(ON_GROUND).y
						+ SOAR_HEIGHT - 2, "did not climb: " + flier.trace))
				.thenExecute(() -> {
					flier.carcass = carcass;
					flier.driver.drives(0.8, 0);
				})
				.thenWaitUntil(() -> helper.assertTrue(flier.trace.stream().anyMatch(t -> t.contains("gave up")),
						"never gave up: " + flier.trace))
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.behaviour().equals("soar")
						&& flier.driver.where() == Where.AIR, "does not soar again: " + flier.trace))
				.thenIdle(3 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(flier.driver.behaviour().equals("soar"), "went back for it: " + flier.trace);
				})
				.thenSucceed();
	}

	/**
	 * At dusk with its ledge walled in under a roof: it gives the ledge up, comes down where it is and stays down instead of trying again at once.
	 */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void comesDownWhereItIsWhenItsLedgeIsRoofedOver(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0, 0, DUSK);
		wallInLedge(helper);
		neverInABlock(helper, flier);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.trace.stream().anyMatch(t -> t.contains("gave up"))
						&& flier.driver.where() == Where.GROUND, "not down after giving up: " + flier.trace))
				.thenIdle(3 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(flier.driver.where() == Where.GROUND, "took off again: " + flier.trace);
					helper.assertTrue(flier.driver.reason().contains("out of reach"), "why: " + flier.trace);
				})
				.thenSucceed();
	}

	private static void wallInLedge(GameTestHelper helper) {
		for (int x = LEDGE.getX() - 1; x <= LEDGE.getX() + 1; x++) {
			for (int z = LEDGE.getZ() - 1; z <= LEDGE.getZ() + 1; z++) {
				boolean wall = x != LEDGE.getX() || z != LEDGE.getZ();
				for (int y = LEDGE.getY() + (wall ? 0 : 2); y <= LEDGE.getY() + 5; y++) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
	}

	/** On the ground at dusk, neither hungry nor tired: its {@code fly_to}'s own start takes it up to its ledge. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void fliesToItsLedgeAtDusk(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0, 0, DUSK);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.where() == Where.LEDGE,
						"not at its ledge: " + flier.trace))
				.thenExecute(() -> helper.assertTrue(flier.trace.stream().anyMatch(t -> t.contains("fly_to_ledge")),
						"did not fly there: " + flier.trace))
				.thenIdle(SECOND)
				.thenExecute(() -> helper.assertTrue(flier.driver.where() == Where.LEDGE, "left its ledge: "
						+ flier.trace))
				.thenSucceed();
	}

	/** Its ledge lies under deep snow, which holds it up above the ledge's own height: it lands on the snow. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void landsOnItsLedgeUnderDeepSnow(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0, 0, DUSK);
		helper.setBlock(LEDGE, DEEP_SNOW);
		helper.succeedWhen(() -> helper.assertTrue(flier.driver.where() == Where.LEDGE, "not at its ledge, "
				+ flier.mob.position().y + ": " + flier.trace));
	}

	/**
	 * Soaring by day, rested, with a {@code fly_to} that also starts {@code now_and_then} (the golden eagle's, here
	 * every 6 s on average instead of every 5 minutes): it flies to its ledge between soars, untired and before dusk,
	 * and soars again from there while hungry.
	 */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void fliesToItsLedgeNowAndThen(GameTestHelper helper) {
		FlightDriver.Plan plan = new FlightDriver.Plan(new FlightRoutine(PLAN.routine().soar(), PLAN.routine().feed(),
				new FlightRoutine.FlyTo("fly_to_perch", "ledge", 0.5, 0.1), PLAN.routine().rest()),
				new FlightDriver.Times(Gate.is(Phase.DAY), Gate.is(Phase.NIGHT), Gate.ANY.not()), PLAN.soar(),
				PLAN.fly(), PLAN.walk());
		Flier flier = new Flier(helper, plan, ON_GROUND, 0.5, 0, DAY);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.where() == Where.LEDGE,
						"not at its ledge: " + flier.trace))
				.thenExecute(() -> {
					helper.assertTrue(flier.trace.stream().anyMatch(t -> t.contains("fly_to_perch")
							&& t.contains("now and then: time for its ledge")),
							"did not fly there now and then: " + flier.trace);
					helper.assertTrue(flier.driver.needs().tired() < 0.5, "tired: " + flier.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.behaviour().equals("soar")
						&& flier.driver.where() == Where.AIR, "did not soar again: " + flier.trace))
				.thenSucceed();
	}

	/** On the ground at night: it flies to its ledge first and rests only there. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void fliesToItsLedgeBeforeItRests(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_GROUND, 0, 0, NIGHT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.behaviour().equals("sleep"),
						"chose " + flier.trace))
				.thenExecute(() -> {
					helper.assertTrue(flier.driver.where() == Where.LEDGE, "rests off its ledge: " + flier.trace);
					helper.assertTrue(flier.trace.stream().anyMatch(t -> t.contains("fly_to_ledge")),
							"did not fly there: " + flier.trace);
				})
				.thenSucceed();
	}

	/** At its ledge at night: it rests there and never takes off. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void restsWhereItStartsAtItsLedge(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_LEDGE, 0, 0, NIGHT);
		helper.onEachTick(() -> helper.assertTrue(flier.driver.where() == Where.LEDGE,
				"left its ledge: " + flier.trace));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.behaviour().equals("sleep"),
						"chose " + flier.trace))
				.thenIdle(3 * SECOND)
				.thenExecute(() -> helper.assertTrue(flier.trace.stream().noneMatch(t -> t.contains("fly_to_ledge")),
						"flew: " + flier.trace))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void staysHomeWhenBarelyTired(GameTestHelper helper) {
		staysHomeUntilRested(helper, ON_LEDGE, 0.51);
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void staysHomeWhenAlmostSleepy(GameTestHelper helper) {
		staysHomeUntilRested(helper, ON_LEDGE, 0.59);
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void staysHomeOnceItFlewThere(GameTestHelper helper) {
		staysHomeUntilRested(helper, ON_GROUND, 0.55);
	}

	/** Hungry by day and tired enough to be sent home, not yet to sleep: it stays there, sleeps, and soars once rested. */
	private static void staysHomeUntilRested(GameTestHelper helper, Vec3 at, double tired) {
		Flier flier = new Flier(helper, at, 1, tired, DAY);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.where() == Where.LEDGE, "not home: " + flier.trace))
				.thenExecuteFor(20 * SECOND, () -> {
					flier.driver.drives(1, tired);
					helper.assertTrue(flier.driver.where() == Where.LEDGE, "left its ledge: " + flier.trace);
				})
				.thenExecute(() -> flier.driver.drives(1, 0.65))
				.thenWaitUntil(() -> helper.assertTrue(flier.sleeps(), "does not sleep: " + flier.trace))
				.thenExecute(() -> flier.driver.drives(1, 0))
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.behaviour().equals("soar")
						&& flier.driver.where() == Where.AIR, "did not soar again: " + flier.trace))
				.thenSucceed();
	}

	/** Resting at its ledge when the day comes and it is hungry: it leaves the rest, takes off and soars again. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void startsOverAfterItsRest(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_LEDGE, 0, 0.9, NIGHT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.behaviour().equals("sleep"),
						"chose " + flier.trace))
				.thenIdle(2 * SECOND)
				.thenExecute(() -> {
					flier.dayTime = DAY;
					flier.driver.drives(0.5, 0);
				})
				.thenWaitUntil(() -> helper.assertTrue(flier.driver.behaviour().equals("soar")
						&& flier.driver.where() == Where.AIR, "did not soar again: " + flier.trace))
				.thenSucceed();
	}

	/** Asleep on its ledge at night and bitten: the raptors have no alert, so it wakes and may sleep again at once. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void aHitWakesAFlierWithNoAlert(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_LEDGE, 0, 0, NIGHT);
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.sleeps() && flier.mob.isHeld(), "not asleep: " + flier.trace))
				.thenExecute(() -> wolf[0] = bitten(helper, flier.mob))
				.thenWaitUntil(() -> helper.assertTrue(flier.trace.stream().anyMatch(t -> t.contains("woken: hit by wolf")),
						"slept through the hit: " + flier.trace))
				.thenWaitUntil(() -> helper.assertTrue(flier.sleeps() && flier.trace.getLast().contains("night, at its"),
						"does not sleep again: " + flier.trace))
				.thenExecute(() -> helper.assertTrue(wolf[0].isAlive(), "the wolf left"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 48, skyAccess = true)
	public void aFliersBrokenSleepTakesOffItsShare(GameTestHelper helper) {
		Flier flier = new Flier(helper, ON_LEDGE, 0, 0.9, NIGHT);
		BrokenSleep.takesOffItsShare(helper, () -> flier.sleeps() && flier.mob.isHeld(),
				PLAN.routine().rest().action().hold().maxTicks(), () -> bitten(helper, flier.mob),
				() -> flier.driver.needs().tired());
	}

	/** With an alert to recover by, it stays awake beside its attacker, and rests only once the attacker is gone. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 48, skyAccess = true)
	public void aHitKeepsAFlierAwakeUntilItsAttackerIsGone(GameTestHelper helper) {
		FlightRoutine routine = PLAN.routine();
		FlightRoutine.Rest rest = routine.rest();
		FlightDriver.Plan plan = new FlightDriver.Plan(new FlightRoutine(routine.soar(), routine.feed(), routine.flyTo(),
				new FlightRoutine.Rest(rest.action(), rest.tiredAbove(), rest.orNight(), true, RECOVERY)), PLAN.times(),
				PLAN.soar(), PLAN.fly(), PLAN.walk());
		Flier flier = new Flier(helper, plan, ON_LEDGE, 0, 0.9, NIGHT);
		// Knocked off its ledge it would be behind the pillar, out of sight of its attacker.
		flier.mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		Mob[] wolf = {null};
		int[] leftAt = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flier.sleeps() && flier.mob.isHeld(), "not asleep: " + flier.trace))
				.thenExecute(() -> wolf[0] = bitten(helper, flier.mob))
				.thenWaitUntil(() -> helper.assertFalse(flier.sleeps(), "slept through the hit: " + flier.trace))
				.thenExecuteFor(3 * RECOVERY.goneTicks(), () -> helper.assertFalse(flier.sleeps(),
						"lay down beside the wolf: " + flier.trace))
				.thenExecute(() -> {
					helper.assertTrue(flier.trace.stream().anyMatch(t -> t.contains("woken: hit by wolf")),
							"does not say why it woke: " + flier.trace);
					helper.assertTrue(flier.driver.reason().contains("a hit woke it"), "why awake: " + flier.trace);
					wolf[0].discard();
					leftAt[0] = flier.mob.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(flier.sleeps(), "does not sleep again: " + flier.trace))
				.thenExecute(() -> helper.assertTrue(flier.mob.tickCount - leftAt[0] >= RECOVERY.goneTicks() - SECOND / 2,
						"slept too soon after the wolf left: " + flier.trace))
				.thenSucceed();
	}

	/** A wolf some blocks west of the ledge, in sight of it and of the roost, bites the mob and stays. */
	private static Mob bitten(GameTestHelper helper, Grazer mob) {
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, ON_WOLF);
		mob.hurtServer(helper.getLevel(), mob.damageSources().mobAttack(wolf), 1.0F);
		return wolf;
	}

	/** Fails the test on the first tick its body overlaps a block. */
	private static void neverInABlock(GameTestHelper helper, Flier flier) {
		helper.onEachTick(() -> helper.assertTrue(helper.getLevel().noCollision(flier.mob,
				flier.mob.getBoundingBox().deflate(1.0E-3)), "inside a block at " + flier.mob.position() + ": "
				+ flier.trace));
	}

	private static GroundPlan.Action action(String clip, int holdTicks) {
		return new GroundPlan.Action(clip, clip, new GroundPlan.Duration(holdTicks, holdTicks));
	}

	/** Its circle reaches past the pad, where the test's own chunks end and entities stop ticking. */
	private static void tickAround(GameTestHelper helper, int around) {
		BlockPos low = helper.absolutePos(new BlockPos(-around, 0, -around));
		BlockPos high = helper.absolutePos(new BlockPos(PAD_SIZE + around, 0, PAD_SIZE + around));
		int lowX = Math.min(low.getX(), high.getX()) >> 4, highX = Math.max(low.getX(), high.getX()) >> 4;
		int lowZ = Math.min(low.getZ(), high.getZ()) >> 4, highZ = Math.max(low.getZ(), high.getZ()) >> 4;
		for (int cx = lowX; cx <= highX; cx++) {
			for (int cz = lowZ; cz <= highZ; cz++) {
				helper.getLevel().setChunkForced(cx, cz, true);
			}
		}
	}

	/** A bird, mostly a parrot, whose flier tick the test runs itself, at a time of day the test may change. */
	private static final class Flier {
		final Grazer mob;
		final FlightDriver driver;
		final BlockPos home;
		/** Each change of what it does and why, with its tick, for the failure messages. */
		final List<String> trace = new ArrayList<>();
		long dayTime;
		/** The carcass in reach, in world coordinates; null with none. */
		@Nullable Vec3 carcass;
		/** Where it last came down from the air; null until it has. */
		@Nullable Vec3 landedAt;

		boolean sleeps() {
			return mob.action() != null && mob.action().name().equals("sleep");
		}

		Flier(GameTestHelper helper, Vec3 at, double hunger, double tired, long dayTime) {
			this(helper, PLAN, at, hunger, tired, dayTime);
		}

		Flier(GameTestHelper helper, FlightDriver.Plan plan, Vec3 at, double hunger, double tired, long dayTime) {
			this(helper, plan, at, hunger, tired, dayTime, 0);
		}

		/** @param off how many of its common circles its rest place lies off the pad's ledge */
		Flier(GameTestHelper helper, FlightDriver.Plan plan, Vec3 at, double hunger, double tired, long dayTime,
				double off) {
			this(helper, plan, at, hunger, tired, dayTime, LEDGE, off);
		}

		private Flier(GameTestHelper helper, FlightDriver.Plan plan, Vec3 at, double hunger, double tired, long dayTime,
				BlockPos rest, double off) {
			this(helper, Species.PARROT, plan, at, hunger, tired, dayTime, rest, off);
		}

		private Flier(GameTestHelper helper, EntityType<Grazer> species, FlightDriver.Plan plan, Vec3 at, double hunger,
				double tired, long dayTime, BlockPos rest, double off) {
			this.dayTime = dayTime;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
				}
			}
			for (int y = FLOOR_Y + 1; y < LEDGE.getY(); y++) {
				helper.setBlock(LEDGE.getX(), y, LEDGE.getZ(), Blocks.STONE);
			}
			mob = helper.spawnWithNoFreeWill(species, at);
			mob.manual();
			double blocks = off * mob.wings().soarRadius();
			tickAround(helper, AROUND + (int) blocks);
			home = helper.absolutePos(rest).offset((int) blocks, 0, 0);
			FlightDriver.Carrion carrion = (level, from, within) ->
					carcass != null && Math.hypot(carcass.x - from.x, carcass.z - from.z) <= within ? carcass : null;
			driver = new FlightDriver(plan, mob, home, carrion, 1);
			driver.drives(hunger, tired);
			helper.onEachTick(() -> {
				boolean wasAloft = driver.where() == Where.AIR;
				driver.tick(this.dayTime);
				if (wasAloft && driver.where() != Where.AIR) {
					landedAt = mob.position();
				}
				String now = driver.behaviour() + " " + driver.where() + ": " + driver.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}
	}

	/** The bat's roost: the block it hangs in, open to all sides under a lone stone ceiling. */
	private static final BlockPos ROOST = new BlockPos(12, FLOOR_Y + 4, 12);
	/**
	 * In the shape {@code tools/flit_plan.py} writes the common pipistrelle's: idle flits, {@code hawk_insects} for
	 * hunger, a roost tired or by day, and up again from the ground. The parrot's sleep stands in for the roost clip;
	 * the range and times are shorter, to keep the tests short and over the pad.
	 */
	static final FlitDriver.Plan BAT = new FlitDriver.Plan(
			new FlitRoutine(new FlitRoutine.Flit("wander", 8),
					new FlitRoutine.Hawk("hawk_insects", 0.3, new GroundPlan.Duration(8 * SECOND, 8 * SECOND)),
					new FlitRoutine.Rest(action("roost", 100), 0.6, "roost"),
					new FlitRoutine.Airborne("get_airborne", 0.02, 3, 5)),
			Gate.is(Phase.DAY), new FlightDriver.Gait("fly", 5.2F));

	/** By night, neither hungry nor tired, from the ground: it gets airborne and flits about without landing. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32, skyAccess = true)
	public void aBatGetsUpAndFlitsAbout(GameTestHelper helper) {
		Bat bat = new Bat(helper, ON_GROUND, 0, 0, NIGHT);
		Set<Long> places = new HashSet<>();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.driver.behaviour().equals("get_airborne"),
						"did not get up: " + bat.trace))
				.thenWaitUntil(() -> helper.assertTrue(bat.driver.behaviour().equals("wander"),
						"does not flit: " + bat.trace))
				.thenExecuteFor(10 * SECOND, () -> {
					helper.assertTrue(bat.driver.where() == FlitRoutine.Where.AIR && !bat.mob.onGround(),
							"came down: " + bat.trace);
					places.add(bat.mob.blockPosition().asLong());
				})
				.thenExecute(() -> helper.assertTrue(places.size() > 15, "hardly moved: " + places.size() + " blocks"))
				.thenSucceed();
	}

	/** Hungry in the air: it hawks insects, its hunger falls while it flies, and it flits again when fed. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32, skyAccess = true)
	public void aBatHawksInsectsUntilFed(GameTestHelper helper) {
		Bat bat = new Bat(helper, ON_GROUND, 0.9, 0, NIGHT);
		double[] start = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.driver.behaviour().equals("hawk_insects"),
						"does not hawk: " + bat.trace))
				.thenExecute(() -> start[0] = bat.driver.needs().hunger())
				.thenIdle(4 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(bat.driver.where() == FlitRoutine.Where.AIR, "not in the air: " + bat.trace);
					double now = bat.driver.needs().hunger();
					helper.assertTrue(now < 0.7 * start[0] && now > 0.3 * start[0],
							"hunger does not fall as it feeds: " + start[0] + " to " + now);
				})
				.thenWaitUntil(() -> helper.assertTrue(bat.driver.behaviour().equals("wander"),
						"goes on hawking: " + bat.trace))
				.thenExecute(() -> helper.assertTrue(bat.driver.needs().hunger() < 0.1, "still hungry: "
						+ bat.driver.needs()))
				.thenSucceed();
	}

	/** By day it hangs under the ceiling at its roost, longer than one hold; hungry at night it lets go and hawks. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aBatThatStartsLowDrawsUpToItsCeiling(GameTestHelper helper) {
		drawsUp(helper, ROOST.above(), Blocks.STONE.defaultBlockState(), 1);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aBatDrawsUpIntoALeafCrown(GameTestHelper helper) {
		drawsUp(helper, ROOST.above(), Blocks.OAK_LEAVES.defaultBlockState()
				.setValue(LeavesBlock.PERSISTENT, true), 1);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aBatDrawsUpToACeilingHalfABlockHigher(GameTestHelper helper) {
		drawsUp(helper, ROOST.above(), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP),
				1.5);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aBatDrawsUpToACeilingHalfABlockLower(GameTestHelper helper) {
		drawsUp(helper, ROOST, Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), 0.5);
	}

	/** A bat starting at the bottom of its roost's block, under {@code ceiling} this far above, hangs from it. */
	private static void drawsUp(GameTestHelper helper, BlockPos at, BlockState ceiling, double above) {
		Bat bat = new Bat(helper, new Vec3(12.5, ROOST.getY(), 12.5), 0.9, 0, DAY);
		helper.setBlock(ROOST.above(), Blocks.AIR);
		helper.setBlock(at, ceiling);
		double top = helper.absolutePos(ROOST).getY() + above;
		double[] last = {bat.mob.getY()};
		helper.onEachTick(() -> {
			helper.assertTrue(Math.abs(bat.mob.getY() - last[0]) < 0.1, "jumped: " + bat.trace);
			last[0] = bat.mob.getY();
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(Math.abs(bat.mob.getY() + bat.mob.getBbHeight() - top) < 0.01,
						"does not hang at its ceiling: " + bat.mob.position() + " " + bat.trace))
				.thenExecuteFor(5 * SECOND, () -> helper.assertTrue(
						bat.driver.where() == FlitRoutine.Where.ROOST
								&& Math.abs(bat.mob.getY() + bat.mob.getBbHeight() - top) < 0.01,
						"left its ceiling: " + bat.mob.position() + " " + bat.trace))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1500, padding = 32, skyAccess = true)
	public void aBatHangsAtItsRoostByDay(GameTestHelper helper) {
		Bat bat = new Bat(helper, ON_GROUND, 0.9, 0, DAY);
		double top = helper.absolutePos(ROOST).getY() + 1;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.driver.behaviour().equals("roost") && bat.mob.isHeld(),
						"does not roost: " + bat.trace))
				.thenExecuteFor(15 * SECOND, () -> {
					helper.assertTrue(bat.driver.where() == FlitRoutine.Where.ROOST
							&& bat.mob.blockPosition().equals(helper.absolutePos(ROOST)), "left its roost: " + bat.trace);
					helper.assertTrue(Math.abs(bat.mob.getY() + bat.mob.getBbHeight() - top) < 0.15,
							"does not hang at the ceiling: " + bat.mob.position());
				})
				.thenExecute(() -> {
					bat.dayTime = NIGHT;
					bat.driver.drives(0.9, 0);
				})
				.thenWaitUntil(() -> helper.assertTrue(bat.driver.behaviour().equals("hawk_insects")
						&& bat.driver.where() == FlitRoutine.Where.AIR, "did not let go: " + bat.trace))
				.thenSucceed();
	}

	/** On the wing straight above its roost's ceiling: it goes round the ceiling and hangs under it. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32, skyAccess = true)
	public void aBatGetsToItsRoostFromAbove(GameTestHelper helper) {
		hangsFrom(helper, new Vec3(12.5, ROOST.getY() + 4, 12.5));
	}

	/** On the wing beside its roost, level with the ceiling. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32, skyAccess = true)
	public void aBatGetsToItsRoostFromTheSide(GameTestHelper helper) {
		hangsFrom(helper, new Vec3(16.5, ROOST.getY() + 1, 12.5));
	}

	/** Under a wide roof, three blocks out each way, from above it: round the edge and under. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32, skyAccess = true)
	public void aBatGetsRoundAWideRoof(GameTestHelper helper) {
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				helper.setBlock(ROOST.offset(x, 1, z), Blocks.STONE);
			}
		}
		hangsFrom(helper, new Vec3(12.5, ROOST.getY() + 4, 12.5));
	}

	/** Takes a bat on the wing to {@code from} as its day begins: it ends hanging at its roost, never inside a block. */
	private static void hangsFrom(GameTestHelper helper, Vec3 from) {
		Bat bat = new Bat(helper, ON_GROUND, 0, 0, NIGHT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.driver.behaviour().equals("wander"), "not up: " + bat.trace))
				.thenExecute(() -> {
					Vec3 at = helper.absoluteVec(from);
					bat.mob.teleportTo(at.x, at.y, at.z);
					bat.dayTime = DAY;
					bat.driver.drives(0, 0);
					helper.onEachTick(() -> helper.assertTrue(helper.getLevel().noCollision(bat.mob,
							bat.mob.getBoundingBox().deflate(1.0E-3)), "inside a block: " + bat.trace));
				})
				.thenWaitUntil(() -> helper.assertTrue(bat.sleeps() && bat.driver.where() == FlitRoutine.Where.ROOST
						&& bat.mob.blockPosition().equals(helper.absolutePos(ROOST)), "does not hang: " + bat.trace))
				.thenSucceed();
	}

	/** Its roost walled in: it gives it up, says so and stays on the wing. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32, skyAccess = true)
	public void aBatGivesUpARoostItCannotGetTo(GameTestHelper helper) {
		Bat bat = new Bat(helper, ON_GROUND, 0, 0, DAY);
		for (BlockPos side : List.of(ROOST.north(), ROOST.south(), ROOST.east(), ROOST.west(), ROOST.below())) {
			helper.setBlock(side, Blocks.STONE);
		}
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.trace.stream().anyMatch(t -> t.contains("to its roost")),
						"did not try its roost: " + bat.trace))
				.thenWaitUntil(() -> helper.assertTrue(bat.driver.behaviour().equals("wander")
						&& bat.driver.reason().contains("out of reach"), "did not give up: " + bat.trace))
				.thenExecute(() -> helper.assertTrue(bat.driver.where() == FlitRoutine.Where.AIR, "not in the air"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32, skyAccess = true)
	public void aBatsBrokenSleepTakesOffItsShare(GameTestHelper helper) {
		Bat bat = new Bat(helper, Vec3.atBottomCenterOf(ROOST), 0, 0.9, DAY);
		BrokenSleep.takesOffItsShare(helper, () -> bat.sleeps() && bat.mob.isHeld(),
				BAT.routine().rest().action().hold().maxTicks(), () -> bitten(helper, bat.mob), () -> bat.driver.needs().tired());
	}

	/** At its roost by day and bitten: it lets go, stays on the wing beside its attacker, and hangs there again once it is gone. */
	@GameTest(structure = PAD, maxTicks = 1800, padding = 32, skyAccess = true)
	public void aHitKeepsABatOnTheWingUntilItsAttackerIsGone(GameTestHelper helper) {
		FlitRoutine routine = BAT.routine();
		FlitRoutine.Rest rest = routine.rest();
		FlitDriver.Plan plan = new FlitDriver.Plan(new FlitRoutine(routine.flit(), routine.hawk(),
				new FlitRoutine.Rest(rest.action(), rest.tiredAbove(), rest.at(), false, RECOVERY), routine.airborne()),
				BAT.rest(), BAT.fly());
		Bat bat = new Bat(helper, plan, Vec3.atBottomCenterOf(ROOST), 0, 0.9, DAY);
		Mob[] wolf = {null};
		int[] leftAt = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.sleeps() && bat.mob.isHeld(), "does not roost: " + bat.trace))
				.thenExecute(() -> wolf[0] = bitten(helper, bat.mob))
				.thenWaitUntil(() -> helper.assertTrue(bat.driver.where() == FlitRoutine.Where.AIR && !bat.sleeps(),
						"slept through the hit: " + bat.trace))
				.thenExecuteFor(3 * RECOVERY.goneTicks(), () -> helper.assertTrue(
						bat.driver.where() == FlitRoutine.Where.AIR && !bat.driver.behaviour().startsWith("to its")
								&& !bat.sleeps(), "went back to rest beside the wolf: " + bat.trace))
				.thenExecute(() -> {
					helper.assertTrue(bat.trace.stream().anyMatch(t -> t.contains("woken: hit by wolf")),
							"does not say why it woke: " + bat.trace);
					helper.assertTrue(bat.driver.reason().contains("a hit woke it"), "why awake: " + bat.trace);
					wolf[0].discard();
					leftAt[0] = bat.mob.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(bat.sleeps() && bat.driver.where() == FlitRoutine.Where.ROOST,
						"does not hang again: " + bat.trace))
				.thenExecute(() -> helper.assertTrue(bat.mob.tickCount - leftAt[0] >= RECOVERY.goneTicks() - SECOND / 2,
						"roosted too soon after the wolf left: " + bat.trace))
				.thenSucceed();
	}

	/** A parrot whose bat tick the test runs itself, at a time of day the test may change. */
	private static final class Bat {
		final Grazer mob;
		final FlitDriver driver;
		/** Each change of what it does and why, with its tick, for the failure messages. */
		final List<String> trace = new ArrayList<>();
		long dayTime;

		boolean sleeps() {
			return mob.action() != null && mob.action().name().equals("roost");
		}

		Bat(GameTestHelper helper, Vec3 at, double hunger, double tired, long dayTime) {
			this(helper, BAT, at, hunger, tired, dayTime);
		}

		Bat(GameTestHelper helper, FlitDriver.Plan plan, Vec3 at, double hunger, double tired, long dayTime) {
			this.dayTime = dayTime;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
				}
			}
			helper.setBlock(ROOST.above(), Blocks.STONE);
			mob = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, at);
			mob.manual();
			driver = new FlitDriver(plan, mob, helper.absolutePos(ROOST), 1);
			driver.drives(hunger, tired);
			helper.onEachTick(() -> {
				driver.tick(this.dayTime);
				String now = driver.behaviour() + " " + driver.where() + ": " + driver.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}
	}
}
