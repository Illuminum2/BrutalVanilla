package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.HuntDriver;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Two hunters of a group on one prey (#450): both go for it, one lands the kill, and both eat from it. As in
 * {@link HuntGameTest} no species of the lab hunts, so they are bears with a pack hunter's plan built by hand.
 */
public final class GroupHuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int HOLD = 100;

	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void twoHuntersTakeOnePreyAndBothEatFromIt(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		var first = new Member(helper, new Vec3(6.5, 2.0, 10.5));
		var second = new Member(helper, new Vec3(6.5, 2.0, 15.5));
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(14.5, 2.0, 13.0));
		boolean[] together = {false};
		helper.onEachTick(() -> together[0] |= first.mob.getTarget() == pig && second.mob.getTarget() == pig);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + first.trace + second.trace))
				.thenExecute(() -> {
					helper.assertTrue(together[0], "never both on the pig");
					helper.assertTrue(pig.getLastHurtByMob() == first.mob || pig.getLastHurtByMob() == second.mob,
							"killed by something else");
				})
				.thenWaitUntil(() -> helper.assertTrue(first.ate && second.ate, "not both ate: " + first.ate + " "
						+ second.ate + first.trace + second.trace))
				.thenWaitUntil(() -> helper.assertTrue(first.hunger < 0.01 && second.hunger < 0.01
						&& !first.driver.active() && !second.driver.active(), "not fed: " + first.hunger + " "
						+ second.hunger))
				.thenSucceed();
	}

	private static HuntRoutine routine() {
		var diet = new HuntRoutine.Diet(1, 500, Map.of("ground", 7.9F), HuntRoutine.How.PURSUIT,
				List.of(new HuntRoutine.Selector("kind", "carnivore")), List.of(), false);
		return new HuntRoutine(new HuntRoutine.Hunt("hunt", 0.6, 16, null, "bear", Set.of("ground"), List.of(diet), null,
				new HuntRoutine.Chase(new Gait("run", 7.9F), 40), "attack", false, new GroundPlan.Duration(900, 900),
				true), new GroundPlan.Action("eat_kill", "eat_ground", new GroundPlan.Duration(HOLD, HOLD)));
	}

	private static HuntRoutine.@Nullable Profile profile(LivingEntity other) {
		return other.getType() == EntityTypes.PIG
				? new HuntRoutine.Profile("pig", null, 80, Set.of("mammal"), Set.of(), 4, Set.of()) : null;
	}

	/** A bear whose hunt the test ticks, at a hunger that only its meals change. */
	private static final class Member {
		final Grazer mob;
		final HuntDriver driver;
		final List<String> trace = new java.util.ArrayList<>();
		double hunger = 0.8;
		boolean ate;

		Member(GameTestHelper helper, Vec3 at) {
			mob = helper.spawnWithNoFreeWill(Species.BEAR, at);
			mob.manual();
			driver = new HuntDriver(routine(), mob, GroupHuntGameTest::profile, at.z > 12 ? 2 : 1);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					driver.mark(mark);
				}
			});
			helper.onEachTick(() -> {
				hunger = driver.tick(hunger);
				ate |= driver.behaviour().equals("eat_kill") && mob.action() != null
						&& mob.action().name().equals("eat_ground");
				String now = driver.behaviour() + " " + driver.phase() + ": " + driver.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}
	}
}
