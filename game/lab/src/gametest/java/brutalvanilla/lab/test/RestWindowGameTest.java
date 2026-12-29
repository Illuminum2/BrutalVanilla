package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.ParrotPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * While its plan's sleep time lasts, a hungry animal sleeps on between bouts although its food is right there (the
 * owner's decision on #385). The parrot's plan, whose rest starts tired or at night; here it may rest anywhere, so that
 * it stands on its food, and sleeps in short bouts, so that one test sees several.
 */
public final class RestWindowGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final GroundPlan PLAN = shortBouts(ParrotPlan.PLAN);
	private static final GroundSite FOOD_EVERYWHERE = new GroundSite() {
		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return Set.of(PLAN.feed().source().name());
		}
	};

	/** Two whole bouts of sleep at full hunger without a bite between them; by day the same food feeds it. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void sleepsAgainBeforeItEatsAtNight(GameTestHelper helper) {
		Bird bird = new Bird(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bird.bouts.size() >= 3, "chose " + bird.bouts))
				.thenExecute(() -> {
					helper.assertTrue(bird.bouts.stream().allMatch(PLAN.rest().action().name()::equals),
							"chose " + bird.bouts);
					helper.assertTrue(bird.routine.needs().hunger() == 1, "not hungry: " + bird.routine.needs());
					bird.night = false;
				})
				.thenWaitUntil(() -> helper.assertTrue(bird.bouts.getLast().equals(PLAN.feed().action().name()),
						"by day chose " + bird.bouts))
				.thenSucceed();
	}

	/** The sleep time protects it from hunger only: a hit still gets it up. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aHitStillWakesIt(GameTestHelper helper) {
		Bird bird = new Bird(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bird.mob.action() != null && bird.mob.phase() == Phase.HOLD,
						"not asleep: " + bird.routine.reason()))
				.thenExecute(() -> {
					Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(0, 0, 2));
					bird.mob.hurtServer(helper.getLevel(), bird.mob.damageSources().mobAttack(wolf), 1.0F);
				})
				// Its threat responses run: they wake it on their next think, and it watches the wolf.
				.thenExecuteAfter(12, () -> helper.assertTrue(
						bird.routine.behaviour().equals(PLAN.threats().alert().name()),
						"sleeps on: " + bird.routine.reason()))
				.thenSucceed();
	}

	private static GroundPlan shortBouts(GroundPlan plan) {
		var rest = plan.rest();
		var sleep = new GroundPlan.Action(rest.action().name(), rest.action().clip(), new GroundPlan.Duration(20, 20));
		return new GroundPlan(plan.wander(), plan.feeds(), new GroundPlan.Rest(sleep, rest.tiredAbove(), rest.time(),
				rest.either(), rest.hurry(), rest.wakeAbove(), GroundRestPlace.ANYWHERE), null, plan.threats(), null);
	}

	/** A parrot at night, as hungry as can be and not tired, whose routine the test runs itself. */
	private static final class Bird {
		final Grazer mob;
		final GroundRoutine routine;
		/** Each sleep or meal as it reaches its hold; one may follow the other without a tick between them. */
		final List<String> bouts = new ArrayList<>();
		boolean night = true;

		Bird(GameTestHelper helper) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(Species.PARROT, CENTRE);
			mob.manual();
			routine = new GroundRoutine(PLAN, mob, FOOD_EVERYWHERE, 1);
			routine.drives(1, 0, false);
			boolean[] held = {false};
			helper.onEachTick(() -> {
				routine.tick(night ? LabAnimal.NIGHT : LabAnimal.DAY);
				boolean holds = mob.action() != null && mob.phase() == Phase.HOLD;
				if (holds && !held[0]) {
					bouts.add(routine.behaviour());
				}
				held[0] = holds;
			});
		}
	}
}
