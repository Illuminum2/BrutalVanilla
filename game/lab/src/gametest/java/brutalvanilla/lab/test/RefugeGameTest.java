package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.BadgerPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A flight to a refuge (#385): a wolf that stands still 8 blocks from the animal, inside its {@code threat_within} of
 * 12, and marked places beyond it and near the wolf. The floor is stone, so nothing but a flight moves the animal. They
 * run with {@code ./gradlew :lab:runGameTest}.
 */
public final class RefugeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 WOLF = new Vec3(1.5, 2.0, 12.5);
	private static final Vec3 ANIMAL = new Vec3(9.5, 2.0, 12.5);
	/** Nearer to the animal than {@link #REFUGE}, but nearer still to the wolf. */
	private static final BlockPos BESIDE_THE_WOLF = new BlockPos(4, 2, 12);
	private static final BlockPos REFUGE = new BlockPos(17, 2, 12);
	/** The shortest {@code stay} of the marmot's plan, less a second. */
	private static final int STAYS = 180;
	/** Ticks in which the badger has thought, and so looked for a den, at least twice. */
	private static final int MISSED = 20;

	/** A site with a pause between searches, and no place until its den is set. */
	private static final class LateDen implements GroundSite {
		private static final int PAUSE = 200;
		private @Nullable BlockPos den;

		@Override
		public int searchPause() {
			return PAUSE;
		}

		@Override
		public GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
			return feet.equals(den) ? new GroundRestPlace.Observation("den", "burrow") : null;
		}
	}

	/** It takes the burrow the wolf does not reach first, stays in it for its time and then only watches. */
	@GameTest(structure = PAD, maxTicks = 1700, padding = 64)
	public void hidesInItsBurrowForItsTime(GameTestHelper helper) {
		Grazer marmot = animal(helper, Species.ALPINE_MARMOT);
		mark(helper, BESIDE_THE_WOLF, Blocks.CARPET.brown());
		mark(helper, REFUGE, Blocks.CARPET.brown());
		wolf(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hides(marmot), "not hiding: " + marmot.reason()))
				.thenExecuteFor(STAYS, () -> {
					helper.assertTrue(hides(marmot), "came out: " + marmot.reason());
					helper.assertTrue(marmot.blockPosition().equals(helper.absolutePos(REFUGE)), "at " + marmot.position());
					helper.assertTrue(marmot.flight() == null, "its group still sees it flee");
				})
				.thenWaitUntil(() -> helper.assertTrue(marmot.behaviour().equals("alert"), marmot.behaviour()))
				.thenSucceed();
	}

	/** With no burrow in reach it runs away as before. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 64)
	public void runsAwayWithoutARefuge(GameTestHelper helper) {
		Grazer marmot = animal(helper, Species.ALPINE_MARMOT);
		mark(helper, BESIDE_THE_WOLF, Blocks.CARPET.brown());
		Mob wolf = wolf(helper);
		helper.succeedWhen(() -> {
			helper.assertTrue(marmot.behaviour().equals("flee"), marmot.behaviour());
			helper.assertTrue(marmot.distanceTo(wolf) > 12, "only " + marmot.distanceTo(wolf) + " off");
		});
	}

	/** Hit where it hides, it does not stay there or come straight back: it runs. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 64)
	public void aHitDrivesItOut(GameTestHelper helper) {
		Grazer marmot = animal(helper, Species.ALPINE_MARMOT);
		mark(helper, REFUGE, Blocks.CARPET.brown());
		Mob wolf = wolf(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hides(marmot), "not hiding: " + marmot.reason()))
				.thenIdle(20)
				.thenExecute(() -> marmot.hurtServer(helper.getLevel(), marmot.damageSources().mobAttack(wolf), 1.0F))
				.thenWaitUntil(() -> helper.assertTrue(marmot.behaviour().equals("flee") && !hides(marmot)
						&& !marmot.blockPosition().equals(helper.absolutePos(REFUGE)), "stayed: " + marmot.reason()))
				.thenSucceed();
	}

	/** The chamois starts with its leap, then hides on any place in the cliff zone, here a ledge. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 64)
	public void leapsFirstThenHidesOnTheRock(GameTestHelper helper) {
		Grazer chamois = animal(helper, Species.ALPINE_CHAMOIS);
		mark(helper, REFUGE, Blocks.CARPET.gray());
		wolf(helper);
		boolean[] leapt = {false};
		helper.onEachTick(() -> leapt[0] |= chamois.action() != null && chamois.action().name().equals("leap"));
		helper.succeedWhen(() -> {
			helper.assertTrue(hides(chamois), "not hiding: " + chamois.behaviour() + ", " + chamois.reason());
			helper.assertTrue(leapt[0], "never leapt");
		});
	}

	/** Its leap carries it away from the wolf: when the clip ends it is some blocks on and runs, not where it stood. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void theLeapThatStartsItsFlightCarriesItOff(GameTestHelper helper) {
		Grazer chamois = animal(helper, Species.ALPINE_CHAMOIS);
		Mob wolf = wolf(helper);
		double[] at = {Double.NaN, Double.NaN};    // its distance from the wolf as the leap starts and as it ends
		helper.onEachTick(() -> {
			boolean leaps = chamois.action() != null && chamois.action().name().equals("leap");
			if (leaps && Double.isNaN(at[0])) {
				at[0] = chamois.distanceTo(wolf);
			} else if (!leaps && !Double.isNaN(at[0]) && Double.isNaN(at[1])) {
				at[1] = chamois.distanceTo(wolf);
				helper.assertTrue(at[1] - at[0] > 2, "leapt from " + at[0] + " to only " + at[1] + " blocks off");
			}
		});
		helper.succeedWhen(() -> {
			helper.assertFalse(Double.isNaN(at[1]), "no leap over: " + chamois.reason());
			helper.assertTrue(chamois.distanceTo(wolf) > at[1] + 1, "stands after its leap: " + chamois.reason());
		});
	}

	/** A wolf outweighs the badger: with its den near it goes there, although the wolf is still too far off to warn. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 64)
	public void theBadgerGoesToADenThatIsNear(GameTestHelper helper) {
		Grazer badger = animal(helper, Species.BADGER);
		mark(helper, REFUGE, Blocks.CARPET.white());
		wolf(helper);
		helper.succeedWhen(() -> helper.assertTrue(hides(badger), badger.behaviour() + ", " + badger.reason()));
	}

	/** With none it holds its ground: it warns the wolf that comes near, then goes for it. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 64)
	public void theBadgerHoldsItsGroundWithoutADen(GameTestHelper helper) {
		Grazer badger = animal(helper, Species.BADGER);
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, ANIMAL.subtract(5, 0, 0));
		helper.onEachTick(() -> helper.assertFalse(badger.behaviour().equals("flee"), "fled: " + badger.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(badger.behaviour().equals("warn"), badger.behaviour()))
				.thenWaitUntil(() -> helper.assertTrue(badger.behaviour().equals("defend"), badger.behaviour()))
				.thenSucceed();
	}

	/** A search that found no den is over for the site's pause: one that appears meanwhile is not seen before. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 64)
	public void aMissedDenIsNotLookedForAgainAtOnce(GameTestHelper helper) {
		LateDen site = new LateDen();
		GroundRoutine badger = byItsPlan(helper, spawnBadger(helper), site);
		wolf(helper);
		helper.startSequence()
				.thenIdle(MISSED)
				.thenExecute(() -> site.den = helper.absolutePos(REFUGE))
				.thenExecuteFor(LateDen.PAUSE - 2 * MISSED, () -> helper.assertFalse(badger.behaviour().equals("flee"),
						"looked again: " + badger.reason()))
				.thenWaitUntil(() -> helper.assertTrue(badger.behaviour().equals("flee"), badger.behaviour()))
				.thenSucceed();
	}

	/** Some blocks on it looks again, whatever is left of the pause. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aMissedDenIsLookedForAgainFromElsewhere(GameTestHelper helper) {
		LateDen site = new LateDen();
		Grazer badger = spawnBadger(helper);
		GroundRoutine routine = byItsPlan(helper, badger, site);
		wolf(helper);
		helper.startSequence()
				.thenIdle(MISSED)
				.thenExecute(() -> {
					helper.assertFalse(routine.behaviour().equals("flee"), "fled without a den");
					site.den = helper.absolutePos(REFUGE);
					Vec3 aside = helper.absoluteVec(ANIMAL.add(0, 0, 6));
					badger.teleportTo(aside.x, aside.y, aside.z);
				})
				.thenIdle(MISSED)
				.thenExecute(() -> helper.assertTrue(routine.behaviour().equals("flee"), routine.behaviour()))
				.thenSucceed();
	}

	/** The armadillo runs to cover within 6 blocks of it. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 64)
	public void theArmadilloRunsToCoverThatIsNear(GameTestHelper helper) {
		Grazer armadillo = animal(helper, Species.THREE_BANDED_ARMADILLO);
		mark(helper, new BlockPos(13, 2, 12), Blocks.CARPET.blue());
		wolf(helper);
		helper.succeedWhen(() -> helper.assertTrue(hides(armadillo), armadillo.behaviour() + ", " + armadillo.reason()));
	}

	/** Cover farther off than that is too far: it rolls up where it stands. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 64)
	public void theArmadilloRollsUpWhenCoverIsTooFar(GameTestHelper helper) {
		Grazer armadillo = animal(helper, Species.THREE_BANDED_ARMADILLO);
		mark(helper, REFUGE, Blocks.CARPET.blue());
		wolf(helper);
		helper.onEachTick(() -> helper.assertFalse(armadillo.behaviour().equals("flee"), "ran: " + armadillo.reason()));
		helper.succeedWhen(() -> helper.assertTrue(armadillo.behaviour().equals("roll_up") && armadillo.action() != null
				&& armadillo.action().name().equals("roll_up"), armadillo.behaviour() + ", " + armadillo.reason()));
	}

	private static boolean hides(Grazer animal) {
		return animal.behaviour().equals("flee") && animal.reason().contains("hiding in its");
	}

	private static void mark(GameTestHelper helper, BlockPos at, Block mark) {
		helper.setBlock(at, mark);
	}

	private static Grazer animal(GameTestHelper helper, EntityType<Grazer> type) {
		floor(helper);
		Grazer animal = helper.spawnWithNoFreeWill(type, ANIMAL);
		animal.automatic("morning");
		return animal;
	}

	private static Grazer spawnBadger(GameTestHelper helper) {
		floor(helper);
		return helper.spawnWithNoFreeWill(Species.BADGER, ANIMAL);
	}

	/** Runs the badger by its plan in this site. */
	private static GroundRoutine byItsPlan(GameTestHelper helper, Grazer badger, GroundSite site) {
		badger.manual();
		GroundRoutine routine = new GroundRoutine(BadgerPlan.PLAN, badger, site, 1);
		routine.drives(0, 0, false);
		helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		return routine;
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
	}

	private static Mob wolf(GameTestHelper helper) {
		return helper.spawnWithNoFreeWill(EntityTypes.WOLF, WOLF);
	}
}
