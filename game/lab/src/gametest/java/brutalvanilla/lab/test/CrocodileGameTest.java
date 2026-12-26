package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.Carcass;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.WaterHuntDriver;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CrocodileSwim;
import brutalvanilla.lab.gen.PreyProfiles;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.phys.Vec3;

/**
 * The crocodile by its own plan (#450, #448): its only food is what it kills from the water. A zebra, held still by the
 * lab, stands at the water's edge on a shelf half a block deep against a wall; the crocodile floats in the pool, 5
 * blocks deep, 7 blocks off.
 *
 * <p>Every animal of the lab has the bison's 40 health and 6 attack damage. At the crocodile's attack of 1.6 s, seven
 * bites outlast its hunt of 3 to 8 s, so the zebra here is one already down to a single bite's health.
 */
public final class CrocodileGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	/** The pool's bottom layer of water and its surface layer; the middle 15 by 15 blocks of the pad. */
	private static final int BOTTOM = 1, TOP = 5, FROM = 5, TO = 19;
	static final Vec3 IN_POOL = new Vec3(TO - 7.5, TOP, 12.5);
	static final Vec3 AT_THE_EDGE = new Vec3(TO + 0.5, TOP + 0.5, 12.5);
	/** A zebra's health that the lab's one bite of 6 ends. */
	static final float ONE_BITE = 6.0F;
	/** Its alert's {@code threat_within} in blocks and {@code threat_gone} in ticks. */
	private static final int ALERT = 8, GONE = 10 * SECOND;

	/** Hungry: it swims at the zebra, kills it, rolls it in the water and eats until it is fed. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void itTakesAZebraAtTheEdgeRollsItAndEats(GameTestHelper helper) {
		pool(helper);
		LabAnimal zebra = helper.spawn(Species.PLAINS_ZEBRA, AT_THE_EDGE);
		zebra.manual();
		zebra.setHealth(ONE_BITE);
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, IN_POOL);
		crocodile.automatic("day");
		List<String> trace = trace(helper, crocodile);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!zebra.isAlive(),
						"not killed, health " + zebra.getHealth() + ": " + trace))
				.thenExecute(() -> {
					helper.assertTrue(zebra.getLastHurtByMob() == crocodile, "killed by something else");
					helper.assertTrue(said(trace, "hunt: hungry, plains_zebra in reach"), "did not hunt: " + trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(said(trace, "death_roll: rolls its kill"), "no roll: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(crocodile.isHeld() && crocodile.behaviour().equals("eat_kill")
						&& crocodile.action().name().equals("eat_ground"), "not eating: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(crocodile.needs().hunger() < 0.05
						&& !crocodile.behaviour().equals("eat_kill"), "not fed: " + crocodile.needs() + ", " + trace))
				.thenExecute(() -> helper.assertTrue(crocodile.isInWater(), "left the water: " + trace))
				.thenSucceed();
	}

	/** A zebra on the dry bank, a block from the water: it drifts up, bursts out over the edge, and takes its kill back in. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void itTakesAZebraFromTheBankIntoTheWater(GameTestHelper helper) {
		pool(helper);
		LabAnimal zebra = helper.spawn(Species.PLAINS_ZEBRA, new Vec3(FROM - 1.5, TOP + 1, 12.5));
		zebra.manual();
		zebra.setHealth(ONE_BITE);
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, IN_POOL);
		crocodile.automatic("day");
		List<String> trace = trace(helper, crocodile);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!zebra.isAlive(), "not killed: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(said(trace, "death_roll: rolls its kill"), "no roll: " + trace))
				.thenExecute(() -> helper.assertTrue(crocodile.isInWater(), "rolls on land: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(crocodile.behaviour().equals("eat_kill") && crocodile.isHeld(),
						"not eating: " + trace))
				.thenSucceed();
	}

	/** A player on the bank it only bites, for its plain attack damage each time, and nothing of the hunt stays with them. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void itBitesAPlayerAndHoldsNone(GameTestHelper helper) {
		pool(helper);
		ServerPlayer player = TemptGameTest.player(helper, 0, Items.AIR);
		// The server spares one whose client still loads.
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		player.setHealth(1000);
		Vec3 bank = helper.absoluteVec(new Vec3(FROM - 1.5, TOP + 1, 12.5));
		player.snapTo(bank);
		player.setOnGround(true);
		player.getAbilities().invulnerable = false;
		Biter biter = new Biter(helper, player);
		helper.onEachTick(() -> {
			helper.assertTrue(player.position().equals(bank), "moved to " + helper.relativeVec(player.position()));
			helper.assertTrue(Math.abs(1000 - biter.landed * biter.damage() - player.getHealth()) < 0.01,
					player.getHealth() + " after " + biter.landed + " bites of " + biter.damage());
		});
		int[] bites = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(biter.landed >= 2 && !biter.driver.active(),
						biter.landed + " bites, " + biter.driver.phase() + ": " + biter.driver.reason()
								+ ", " + helper.getLevel().getDifficulty()))
				.thenExecute(() -> {
					biter.hunger = 0;
					bites[0] = biter.landed;
				})
				.thenIdle(3 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(biter.landed == bites[0] && player.isAlive() && biter.mob.getTarget() == null,
							"goes on: " + biter.landed + " bites, target " + biter.mob.getTarget());
					player.setPos(bank.add(0, 2, 0));
					player.move(MoverType.SELF, new Vec3(-0.5, 0, 0));
					double moved = bank.x - player.getX();
					player.snapTo(bank);
					helper.assertTrue(Math.abs(moved - 0.5) < 0.01, "still slowed: moved " + moved);
					TemptGameTest.remove(helper, player);
				})
				.thenSucceed();
	}

	/** Prey that no longer has a profile when the jaws shut is bitten, not held, and given up. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void itHoldsNoPreyWithoutAProfile(GameTestHelper helper) {
		pool(helper);
		LabAnimal zebra = helper.spawn(Species.PLAINS_ZEBRA, new Vec3(FROM - 1.5, TOP + 1, 12.5));
		zebra.manual();
		Biter biter = new Biter(helper, zebra);
		biter.forgets = true;
		double[] from = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(biter.landed == 1, "no bite: " + biter.driver.reason()))
				.thenExecute(() -> from[0] = zebra.getX())
				.thenIdle(2 * SECOND)
				.thenExecute(() -> helper.assertTrue(!biter.driver.active() && zebra.isAlive() && zebra.getX() <= from[0] + 0.1,
						"held or hunted on: " + biter.driver.phase() + ", moved " + (zebra.getX() - from[0])))
				.thenSucceed();
	}

	/** A hungry crocodile in the pool, hunting by its own plan one animal the lab gives it no profile of: a zebra's. */
	private static final class Biter {
		final Grazer mob;
		final WaterHuntDriver driver;
		double hunger = 0.9;
		/** Bites that hurt. */
		int landed;
		/** From its first bite on the prey has no profile. */
		boolean forgets;
		private boolean forgot;

		Biter(GameTestHelper helper, LivingEntity prey) {
			mob = helper.spawnWithNoFreeWill(Species.CROCODILE, new Vec3(FROM + 2.5, TOP, 12.5));
			mob.manual();
			driver = new WaterHuntDriver(CrocodileSwim.WATER_HUNT, mob,
					other -> other == prey && !forgot ? PreyProfiles.of("plains_zebra", "main") : null, 1);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					forgot |= forgets;
					float before = prey.getHealth();
					driver.mark(mark);
					landed += prey.getHealth() < before ? 1 : 0;
				}
			});
			double afloat = helper.absoluteVec(IN_POOL).y - 0.5 * mob.getBbHeight();
			helper.onEachTick(() -> {
				if (!driver.active() && mob.isInWater()) {
					mob.setDeltaMovement(0, Math.clamp((afloat - mob.getY()) * 0.2, -0.1, 0.1), 0);
				}
				hunger = driver.tick(hunger);
			});
		}

		double damage() {
			return mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
		}
	}

	/** Its kill, washed back onto the bank once it has it in the water, it drags in no second time: it eats it there. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void itDragsItsKillInOnlyOnce(GameTestHelper helper) {
		pool(helper);
		LabAnimal zebra = helper.spawn(Species.PLAINS_ZEBRA, new Vec3(FROM - 1.5, TOP + 1, 12.5));
		zebra.manual();
		zebra.setHealth(ONE_BITE);
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, IN_POOL);
		crocodile.automatic("day");
		List<String> trace = trace(helper, crocodile);
		boolean[] washed = {false};
		helper.onEachTick(() -> {
			if (crocodile.reason().equals("has its kill in the water")) {
				washed[0] = true;
				Vec3 bank = helper.absoluteVec(new Vec3(FROM - 2.5, TOP + 1, 12.5));
				crocodile.setPos(bank);
				helper.getLevel().getEntitiesOfClass(Carcass.class, helper.getBounds()).forEach(c -> c.setPos(bank));
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(washed[0] && crocodile.behaviour().equals("eat_kill") && crocodile.isHeld(),
					"not eating: " + trace);
			helper.assertTrue(trace.stream().filter(t -> t.contains("drags its kill")).count() == 1,
					"more than once: " + trace);
		});
	}

	/** One that stands 4 blocks inland it only waits for, at the bank and in the water. */
	@GameTest(structure = PAD, maxTicks = 1300, padding = 32)
	public void itLiesInWaitForAZebraInland(GameTestHelper helper) {
		pool(helper);
		LabAnimal zebra = helper.spawn(Species.PLAINS_ZEBRA, new Vec3(FROM - 4, TOP + 1, 12.5));
		zebra.manual();
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, IN_POOL);
		crocodile.automatic("day");
		List<String> trace = trace(helper, crocodile);
		helper.onEachTick(() -> {
			helper.assertTrue(crocodile.tickCount < 10 || crocodile.isInWater(), "left the water: " + trace);
			helper.assertFalse(crocodile.behaviour().equals("hunt"), "hunted: " + trace);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(crocodile.reason().equals("lies in wait at the bank"), "no wait: " + trace))
				.thenIdle(10 * SECOND)
				.thenExecute(() -> helper.assertTrue(crocodile.distanceTo(zebra) < 7, "went off: " + trace))
				.thenSucceed();
	}

	/**
	 * Fed and with nothing to do it swims slowly and floats still in between: for half of the time in the mean of 60 seeds,
	 * from 23 s to 110 s of these 120.
	 */
	@GameTest(structure = PAD, maxTicks = 2500, padding = 32)
	public void itFloatsStillBetweenItsSwims(GameTestHelper helper) {
		pool(helper);
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, IN_POOL);
		crocodile.automatic("morning");
		Vec3[] last = {crocodile.position()};
		double[] swum = {0, 0};
		int[] still = {0};
		helper.onEachTick(() -> {
			crocodile.drives(0, 0, false);
			double step = crocodile.position().subtract(last[0]).horizontalDistance();
			last[0] = crocodile.position();
			swum[0] += step;
			swum[1] = Math.max(swum[1], step);
			still[0] += step < 0.005 ? 1 : 0;
		});
		helper.startSequence()
				.thenIdle(120 * SECOND)
				.thenExecute(() -> {
					String what = swum[0] + " blocks, at most " + swum[1] + " a tick, still " + still[0] + " ticks";
					helper.assertTrue(swum[0] > 1 && swum[0] < 60 && swum[1] < 0.1 && still[0] > 15 * SECOND, what);
				})
				.thenSucceed();
	}

	/** Fed, it leaves the zebra alone and goes on with its own routine. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void fedItLeavesTheZebra(GameTestHelper helper) {
		pool(helper);
		LabAnimal zebra = helper.spawn(Species.PLAINS_ZEBRA, AT_THE_EDGE);
		zebra.manual();
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, IN_POOL);
		crocodile.automatic("morning");
		List<String> trace = trace(helper, crocodile);
		helper.onEachTick(() -> helper.assertFalse(crocodile.behaviour().equals("hunt"), "hunted: " + trace));
		helper.startSequence()
				.thenIdle(10 * SECOND)
				.thenExecute(() -> helper.assertTrue(zebra.getHealth() == zebra.getMaxHealth(), "hurt: " + trace))
				.thenSucceed();
	}

	/**
	 * Asleep on its bank at night and hit: it stays up until the wolf was out of its alert's 8 blocks for the 10 s of
	 * its {@code threat_gone} (#385), and sleeps again after.
	 */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aHitKeepsItUpUntilTheThreatIsGone(GameTestHelper helper) {
		pool(helper);
		for (int x = 1; x < FROM - 1; x++) {
			for (int z = 11; z <= 13; z++) {
				helper.setBlock(x, TOP + 1, z, Blocks.CARPET.cyan());
			}
		}
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, new Vec3(FROM + 3.5, TOP, 12.5));
		crocodile.automatic("night");
		List<String> trace = trace(helper, crocodile);
		Mob[] wolf = {null};
		int[] near = {0};
		helper.onEachTick(() -> {
			if (wolf[0] == null) {
				return;
			}
			crocodile.drives(0, 1, false);
			if (wolf[0].isAlive()) {
				// It outlives what the crocodile answers the hit with.
				wolf[0].setHealth(wolf[0].getMaxHealth());
			}
			if (wolf[0].isAlive() && crocodile.distanceTo(wolf[0]) <= ALERT) {
				near[0] = crocodile.tickCount;
			}
			boolean lies = crocodile.reason().equals("rest time");
			helper.assertFalse(lies && crocodile.tickCount - near[0] < GONE,
					"lay down " + (crocodile.tickCount - near[0]) + " ticks after the wolf was near: " + trace);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(asleep(crocodile), "not asleep: " + trace))
				.thenExecute(() -> {
					Mob biter = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(2.5, TOP + 1, 15.5));
					crocodile.hurtServer(helper.getLevel(), crocodile.damageSources().mobAttack(biter), 1.0F);
					near[0] = crocodile.tickCount;
					wolf[0] = biter;
				})
				.thenWaitUntil(() -> helper.assertTrue(said(trace, "hit by wolf"), "slept through the hit: " + trace))
				.thenIdle(15 * SECOND)
				.thenExecute(() -> wolf[0].discard())
				.thenWaitUntil(() -> helper.assertTrue(asleep(crocodile), "does not sleep again: " + trace))
				.thenSucceed();
	}

	private static boolean asleep(LabAnimal mob) {
		return mob.isHeld() && mob.action() != null && mob.action().name().equals("sleep");
	}

	private static List<String> trace(GameTestHelper helper, LabAnimal mob) {
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = mob.behaviour() + ": " + mob.reason();
			if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
				trace.add(mob.tickCount + " " + now);
			}
		});
		return trace;
	}

	private static boolean said(List<String> trace, String what) {
		return trace.stream().anyMatch(t -> t.contains(what));
	}

	/** The pool, with its east column a shelf: half a block of water over a slab, and a wall of stone behind it. */
	static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= FROM && x <= TO && z >= FROM && z <= TO;
				for (int y = BOTTOM - 1; y <= TOP; y++) {
					boolean shelf = x == TO && y < TOP;
					helper.setBlock(x, y, z, pool && y >= BOTTOM && !shelf ? Blocks.WATER : Blocks.DIRT);
				}
				if (pool && x == TO) {
					helper.setBlock(x, TOP, z, Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
				}
			}
		}
		for (int z = FROM; z <= TO; z++) {
			helper.setBlock(TO + 1, TOP + 1, z, Blocks.STONE);
			helper.setBlock(TO + 1, TOP + 2, z, Blocks.STONE);
		}
	}
}
