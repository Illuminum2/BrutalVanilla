package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.WaterHuntDriver;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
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

	/** The crocodile's plan as tools/water_hunt_plan.py compiles it, with the bear's clips and a test's hold. */
	private static WaterHuntDriver.Plan plan(WaterHuntDriver.@Nullable Roll roll) {
		var diet = new HuntRoutine.Diet(1, 500, Map.of("shallows", 6.2F, "water", 6.2F), HuntRoutine.How.AMBUSH,
				List.of(), List.of(new HuntRoutine.Selector("kind", "hoofed")), false);
		var hunt = new HuntRoutine.Hunt("hunt", 0.6, 10, null, "crocodile", Set.of("ground", "shallows", "water"),
				List.of(diet), null, new HuntRoutine.Chase(new Gait("swim", 6.2F), 12), "attack", false,
				new GroundPlan.Duration(160, 160));
		return new WaterHuntDriver.Plan(new HuntRoutine(hunt,
				new GroundPlan.Action("eat_kill", "eat_ground", new GroundPlan.Duration(HOLD, HOLD))), roll, 0.4F);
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
