package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Running tires an animal, by its plan's way of life, and rest gives the strength back. */
public final class EnduranceGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20;
	/** Blocks they run one way before they turn round. */
	private static final double LEG = 80;
	private static final float SPRINT = 5.6F;

	/** Each runs as fast as it can: a sprinter is spent long before its prey, and the prey before what runs it down. */
	@GameTest(structure = PAD, maxTicks = 4200, padding = 64, skyAccess = true)
	public void aSprinterTiresFirstAndTheOneThatRunsPreyDownLast(GameTestHelper helper) {
		Walls.open(helper);
		Map<EntityType<Grazer>, Float> tops = Map.of(Species.LION, 8.5F, Species.PLAINS_ZEBRA, 9.0F,
				Species.SPOTTED_HYENA, 9.0F, Species.RED_DEER, 8.2F);
		List<Runner> runners = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			tops.forEach((type, top) -> runners.add(new Runner(helper, type, top, -30 + 8 * runners.size())));
		}
		helper.startSequence()
				.thenExecuteFor(4 * SECOND, () -> runners.forEach(Runner::run))
				.thenExecute(() -> runners.forEach(r -> helper.assertTrue(r.best() > 0.93 * r.top, "slow when rested: " + r)))
				.thenExecuteFor(32 * SECOND, () -> runners.forEach(Runner::run))
				.thenExecute(() -> {
					double lion = most(runners, Species.LION), zebra = least(runners, Species.PLAINS_ZEBRA);
					helper.assertTrue(lion < 5.8, "a lion still runs: " + runners);
					helper.assertTrue(zebra > lion + 0.5 && most(runners, Species.PLAINS_ZEBRA) < 8, "a zebra: " + runners);
					helper.assertTrue(least(runners, Species.SPOTTED_HYENA) > most(runners, Species.PLAINS_ZEBRA),
							"a hyena is no faster by now: " + runners);
					helper.assertTrue(least(runners, Species.RED_DEER) > SPRINT, "a player outruns a deer: " + runners);
				})
				.thenExecute(() -> runners.forEach(r -> r.mob.stopMove()))
				.thenIdle(150 * SECOND)
				.thenExecuteFor(4 * SECOND, () -> runners.forEach(Runner::run))
				.thenExecute(() -> runners.forEach(r -> helper.assertTrue(r.best() > 0.93 * r.top, "still tired: " + r)))
				.thenSucceed();
	}

	private static double most(List<Runner> runners, EntityType<Grazer> type) {
		return runners.stream().filter(r -> r.mob.getType() == type).mapToDouble(Runner::best).max().orElseThrow();
	}

	private static double least(List<Runner> runners, EntityType<Grazer> type) {
		return runners.stream().filter(r -> r.mob.getType() == type).mapToDouble(Runner::best).min().orElseThrow();
	}

	/** One that runs to and fro on its own track beside the pad. */
	private static final class Runner {
		final Grazer mob;
		final float top;
		private final Vec3 start;
		private final double[] paces = new double[2 * SECOND];
		private boolean back;
		private Vec3 last;

		Runner(GameTestHelper helper, EntityType<Grazer> type, float top, double aside) {
			this.top = top;
			mob = helper.spawnWithNoFreeWill(type, new Vec3(12.5, 3, 12.5));
			mob.manual();
			Vec3 at = helper.absoluteVec(new Vec3(aside, 2, -30));
			start = new Vec3(at.x, helper.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, (int) at.x, (int) at.z), at.z);
			mob.snapTo(start);
			last = start;
		}

		void run() {
			double gone = mob.getZ() - start.z;
			if (!mob.isMoving() || (back ? gone < 4 : gone > LEG - 4)) {
				back = gone > LEG / 2;
				mob.move(start.add(0, 0, back ? 0 : LEG), top);
			}
			paces[mob.tickCount % paces.length] = Math.hypot(mob.getX() - last.x, mob.getZ() - last.z) * SECOND;
			last = mob.position();
		}

		/** The fastest it went in the last two seconds, as it slows down where it turns. */
		double best() {
			return java.util.Arrays.stream(paces).max().orElseThrow();
		}

		@Override
		public String toString() {
			return String.format(java.util.Locale.ROOT, "%s %.1f of %.1f", mob.name(), best(), top);
		}
	}
}
