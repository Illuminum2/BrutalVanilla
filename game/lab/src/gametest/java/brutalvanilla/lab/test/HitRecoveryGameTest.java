package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CattlePlan;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Woken by a hit, an animal does not lie down again until no threat was sensed for its plan's own
 * {@code alert.ends.threat_gone}; the attacker counts as one, whatever it is. It may still feed and walk (the owner on
 * #385). The cattle's plan, whose threat responses are deferred, with the recovery its alert gives: within 12 blocks,
 * gone for 10 s. Before the rule it lay down again about 1.7 s after the hit, beside its attacker.
 */
public final class HitRecoveryGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final int SECOND = 20;
	private static final GroundPlan.Recovery RECOVERY = new GroundPlan.Recovery(12, 10 * SECOND);
	private static final GroundPlan PLAN = recovering(CattlePlan.PLAN, RECOVERY);

	/** The attacker stays beside it: it is up for as long as it stays, and lies down 10 s after it left. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 32)
	public void staysUpWhileItsAttackerIsNear(GameTestHelper helper) {
		Cow cow = new Cow(helper, PLAN);
		int[] at = {0, 0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.sleeps() && cow.mob.phase() == Phase.HOLD, "not asleep"))
				.thenExecute(() -> {
					cow.bite();
					at[0] = cow.mob.tickCount;
				})
				// Six times as long as it took to lie down again before the rule.
				.thenIdle(10 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(cow.trace.stream().anyMatch(line -> line.contains("woken: hit by wolf")),
							"not woken: " + cow.trace);
					helper.assertTrue(cow.sleptAfter(at[0]) < 0, "lay down beside the wolf: " + cow.trace);
					helper.assertTrue(cow.routine.needs().tired() > CattlePlan.PLAN.rest().tiredAbove(),
							"not tired any more: " + cow.routine.needs());
					cow.wolf.discard();
					at[1] = cow.mob.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.sleptAfter(at[1]) >= 0, "awake: " + cow.trace))
				.thenExecute(() -> {
					int after = cow.sleptAfter(at[1]) - at[1];
					helper.assertTrue(after >= RECOVERY.goneTicks(),
							"lay down " + after + " ticks after the wolf left: " + cow.trace);
				})
				.thenSucceed();
	}

	/** Kept from rest, a hungry animal eats beside its attacker. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void mayFeedWhileItRecovers(GameTestHelper helper) {
		Cow cow = new Cow(helper, PLAN);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.sleeps() && cow.mob.phase() == Phase.HOLD, "not asleep"))
				.thenExecute(() -> {
					cow.bite();
					cow.routine.drives(1, 1, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.behaviour().equals("graze"),
						"chose " + cow.routine.behaviour() + ": " + cow.routine.reason()))
				.thenExecute(() -> helper.assertTrue(cow.wolf.isAlive(), "the wolf left"))
				.thenSucceed();
	}

	/** A plan without an alert has nothing to recover by, as the bear today: it lies down again beside its attacker. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void withoutARecoveryItLiesDownAgain(GameTestHelper helper) {
		Cow cow = new Cow(helper, recovering(CattlePlan.PLAN, null));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.sleeps() && cow.mob.phase() == Phase.HOLD, "not asleep"))
				.thenExecute(cow::bite)
				.thenWaitUntil(() -> helper.assertFalse(cow.sleeps(), "still in its sleep clip"))
				.thenWaitUntil(() -> helper.assertTrue(cow.sleeps(), "awake: " + cow.routine.reason()))
				.thenExecute(() -> helper.assertTrue(cow.wolf.isAlive(), "the wolf left"))
				.thenSucceed();
	}

	/** Wandering near home only, so that it never leaves the wolf's 12 blocks and every test sees it sensed. */
	private static GroundPlan recovering(GroundPlan plan, GroundPlan.@Nullable Recovery recovery) {
		var wander = plan.wander();
		return new GroundPlan(new GroundPlan.Wander(wander.name(), wander.gait(), wander.speed(), 4), plan.feeds(),
				plan.rest(), null, plan.threats(), null, recovery);
	}

	/** A cow at night, tired out and not hungry, whose routine the test runs itself. */
	private static final class Cow {
		final GameTestHelper helper;
		final Grazer mob;
		final GroundRoutine routine;
		LivingEntity wolf;
		/** Each change of what it does and why, with its tick, for the failure messages. */
		final List<String> trace = new ArrayList<>();

		Cow(GameTestHelper helper, GroundPlan plan) {
			this.helper = helper;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(Species.CATTLE, CENTRE);
			mob.manual();
			routine = new GroundRoutine(plan, mob, GroundSite.GRASS, 1);
			routine.drives(0, 1, false);
			helper.onEachTick(() -> {
				routine.tick(LabAnimal.NIGHT);
				String now = routine.behaviour() + ": " + routine.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		boolean sleeps() {
			return mob.action() != null && mob.action().name().equals("sleep");
		}

		/** A wolf two blocks off bites it and stays there. */
		void bite() {
			Mob attacker = helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(0, 0, 2));
			mob.hurtServer(helper.getLevel(), mob.damageSources().mobAttack(attacker), 1.0F);
			wolf = attacker;
		}

		/** The tick it first chose to sleep after {@code tick}, -1 if it did not. */
		int sleptAfter(int tick) {
			for (String line : trace) {
				int space = line.indexOf(' ');
				if (Integer.parseInt(line.substring(0, space)) > tick && line.startsWith("sleep:", space + 1)) {
					return Integer.parseInt(line.substring(0, space));
				}
			}
			return -1;
		}
	}
}
