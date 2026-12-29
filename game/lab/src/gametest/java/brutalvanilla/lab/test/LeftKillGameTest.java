package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.Carcass;
import brutalvanilla.kit.FlightDriver;
import brutalvanilla.kit.FlightRoutine;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.GreyWolfPlan;
import brutalvanilla.lab.gen.GriffonVultureFlight;
import brutalvanilla.lab.gen.PreyProfiles;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A hungry griffon vulture and a wolf's kill (#385, #449, #450), each by its own generated plan: it is no carcass while
 * the wolf is at it, and one once the wolf, which may return to it, has left.
 */
public final class LeftKillGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, SECOND = 20;
	/** Farther than a vulture sees a carcass, or it goes for the kill of the test beside. */
	private static final int PADDING = 100;
	/** Blocks round the pad kept loaded: more than its circle reaches past the pad. */
	private static final int AROUND = 40;
	private static final Vec3 WOLF = new Vec3(4.5, 2.0, 12.5), PREY = new Vec3(8.5, 2.0, 12.5);
	/** Where the wolf goes when it has eaten: so far that the vulture's way down does not come near it and it flees. */
	private static final Vec3 AWAY = new Vec3(52.5, 2.0, -24.5);
	private static final BlockPos LEDGE = new BlockPos(20, 5, 20);

	@GameTest(structure = PAD, maxTicks = 4000, padding = PADDING, skyAccess = true)
	public void aVultureComesDownOnceTheWolfHasLeftItsKill(GameTestHelper helper) {
		var scene = new Scene();
		scene.fed(helper, GriffonVultureFlight.PLAN)
				.thenWaitUntil(() -> helper.assertTrue(scene.eats(), "not eating: " + scene.trace))
				.thenExecute(() -> helper.assertTrue(scene.vulture.position().distanceTo(scene.kill) <= FlightRoutine.AT_FOOD,
						"eats away from the kill at " + scene.kill + ": " + scene.vulture.position() + scene.trace))
				.thenWaitUntil(() -> helper.assertTrue(scene.flier.needs().hunger() < 0.05, "not fed: " + scene.trace))
				.thenSucceed();
	}

	/**
	 * The hunter gone for good, the body it leaves lies for any meat eater: the vulture comes down to it from its ledge
	 * and the meat gets less as it eats.
	 */
	@GameTest(structure = PAD, maxTicks = 4000, padding = PADDING, skyAccess = true)
	public void aVultureEatsABodyWhoseHunterIsGone(GameTestHelper helper) {
		eatsABodyNobodyKeeps(helper, 1, LEDGE);
	}

	@GameTest(structure = PAD, maxTicks = 4000, padding = PADDING, skyAccess = true)
	public void aVultureHighUpEatsABodyWhoseHunterIsGone(GameTestHelper helper) {
		eatsABodyNobodyKeeps(helper, 2, new BlockPos(2, 30, 2));
	}

	@GameTest(structure = PAD, maxTicks = 4000, padding = PADDING, skyAccess = true)
	public void aVultureOnTheGroundEatsABodyWhoseHunterIsGone(GameTestHelper helper) {
		eatsABodyNobodyKeeps(helper, 3, new BlockPos(22, 2, 2));
	}

	private static void eatsABodyNobodyKeeps(GameTestHelper helper, int seed, BlockPos start) {
		var scene = new Scene();
		scene.seed = seed;
		scene.start = start;
		double[] meat = new double[1];
		scene.fed(helper, GriffonVultureFlight.PLAN)
				.thenExecute(() -> {
					meat[0] = Carcasses.left(helper, scene.kill);
					scene.wolf.discard();
				})
				.thenWaitUntil(() -> helper.assertTrue(scene.eats(), "not eating: " + scene.trace))
				.thenExecute(() -> helper.assertTrue(scene.vulture.position().distanceTo(scene.kill) <= FlightRoutine.AT_FOOD,
						"eats away from the body at " + scene.kill + ": " + scene.vulture.position() + scene.trace))
				.thenWaitUntil(() -> helper.assertTrue(Carcasses.left(helper, scene.kill) < meat[0],
						"the meat does not get less: " + scene.trace))
				.thenSucceed();
	}

	/** The same bird with a diet that takes no carrion on the ground goes on soaring. */
	@GameTest(structure = PAD, maxTicks = 4000, padding = PADDING, skyAccess = true)
	public void aKillOutsideItsDietsZonesIsNoCarcass(GameTestHelper helper) {
		FlightDriver.Plan plan = GriffonVultureFlight.PLAN;
		FlightRoutine own = plan.routine();
		var feed = new FlightRoutine.Feed(own.feed().action(), own.feed().hungerAbove(), own.feed().carcassWithin(),
				Set.of("water"));
		var scene = new Scene();
		scene.fed(helper, new FlightDriver.Plan(new FlightRoutine(own.soar(), feed, own.flyTo(), own.rest()), plan.times(),
				plan.soar(), plan.fly(), plan.walk(), plan.threats(), plan.pastime()))
				.thenExecuteFor(10 * SECOND, () -> helper.assertTrue(scene.flier.behaviour().equals("soar"),
						"does not soar on: " + scene.trace))
				.thenSucceed();
	}

	/** One test's animals; the two tests run at the same time on one instance of this class. */
	private static final class Scene {
		private final List<String> trace = new ArrayList<>();
		private final Map<String, String> last = new HashMap<>();
		private Grazer wolf, vulture;
		private GroundRoutine hunter;
		private FlightDriver flier;
		private boolean hunts = true, flies;
		/** Where the sheep fell, which is the kill. */
		private @Nullable Vec3 kill;
		private int seed = 1;
		private BlockPos start = LEDGE;

		boolean eats() {
			return flier.behaviour().equals("feed") && vulture.action() != null
					&& vulture.phase() == MobAnimation.Phase.HOLD;
		}

		/** The wolf kills and eats, with the hungry vulture above it; then it is fed and away, and the kill lies there. */
		GameTestSequence fed(GameTestHelper helper, FlightDriver.Plan plan) {
			Walls.open(helper);
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			for (int y = 2; y < LEDGE.getY(); y++) {
				helper.setBlock(LEDGE.getX(), y, LEDGE.getZ(), Blocks.STONE);
			}
			BlockPos a = helper.absolutePos(new BlockPos(-AROUND, 0, -AROUND));
			BlockPos b = helper.absolutePos(new BlockPos(PAD_SIZE + AROUND, 0, PAD_SIZE + AROUND));
			for (int cx = Math.min(a.getX(), b.getX()) >> 4; cx <= Math.max(a.getX(), b.getX()) >> 4; cx++) {
				for (int cz = Math.min(a.getZ(), b.getZ()) >> 4; cz <= Math.max(a.getZ(), b.getZ()) >> 4; cz++) {
					helper.getLevel().setChunkForced(cx, cz, true);
				}
			}
			Grazer sheep = helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, PREY);
			sheep.manual();
			sheep.setHealth(1);
			wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, WOLF);
			wolf.manual();
			hunter = new GroundRoutine(GreyWolfPlan.PLAN, wolf, GroundSite.GRASS,
					other -> other instanceof LabAnimal animal ? PreyProfiles.BY_MOB.get(animal.name()) : null, 1);
			wolf.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					hunter.mark(mark);
				}
			});
			hunter.drives(0.9, 0, false);
			vulture = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE, Vec3.atBottomCenterOf(start));
			vulture.manual();
			flier = new FlightDriver(plan, vulture, helper.absolutePos(LEDGE), (level, from, within) -> Marks.SITE
					.carcasses(level, from, within).stream().map(seen -> new Vec3(seen.x(), seen.y(), seen.z())).findFirst()
					.orElse(null), other -> null, Marks.SITE, seed);
			helper.onEachTick(() -> {
				if (hunts) {
					hunter.tick(LabAnimal.DAY);
					note("wolf " + hunter.behaviour() + ": " + hunter.reason());
				}
				if (Carcasses.of(sheep) instanceof Carcass carcass) {
					kill = carcass.position();
				}
				if (flies) {
					flier.tick(LabAnimal.DAY);
					note("vulture " + flier.behaviour() + " " + flier.where() + ": " + flier.reason());
					helper.assertFalse(hunter.behaviour().equals("eat_kill") && flier.behaviour().equals("feed"), "came with the wolf at it: " + trace);
				}
			});
			return helper.startSequence()
					.thenWaitUntil(() -> helper.assertTrue(hunter.behaviour().equals("eat_kill") && wolf.action() != null,
							"the wolf does not eat: " + trace))
					.thenExecute(() -> {
						flier.drives(0.8, 0);
						flies = true;
					})
					.thenIdle(3 * SECOND)
					.thenExecute(() -> helper.assertTrue(flier.behaviour().equals("soar"), "does not soar: " + trace))
					.thenWaitUntil(() -> helper.assertTrue(!hunter.behaviour().equals("eat_kill")
							&& hunter.needs().hunger() < 0.05, "the wolf is not fed: " + trace))
					.thenExecute(() -> {
						hunts = false;
						wolf.stopMove();
						wolf.getNavigation().stop();
						helper.setBlock(BlockPos.containing(AWAY).below(), Blocks.STONE);
						Vec3 away = helper.absoluteVec(AWAY);
						wolf.teleportTo(away.x, away.y, away.z);
						flier.drives(0.8, 0);
					});
		}

		private void note(String now) {
			String who = now.substring(0, now.indexOf(' '));
			if (!now.equals(last.put(who, now))) {
				trace.add(wolf.tickCount + " " + now);
			}
		}
	}
}
