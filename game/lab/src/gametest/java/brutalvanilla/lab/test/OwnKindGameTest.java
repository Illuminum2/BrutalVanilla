package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * An animal whose kind is in the tag {@code brutalvanilla-kit:threats} fears the others in it, but not its own kind by
 * its being near or heavy; a hit by its own kind it answers once. The tests' tag holds some of the lab's predators, as a
 * game's does; the rest stay out, because other tests have them share food with animals that would flee them.
 */
public final class OwnKindGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** Longer than any plan's warning and {@code threat_stays} together. */
	private static final int WHILE = 400;
	private static final List<String> ANSWERS = List.of("alert", "warn", "defend", "flee", "attack");

	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aPackLivesTogether(GameTestHelper helper) {
		leaveEachOther(helper, "morning", new Animal(helper, Species.GOBLIN, 9.5, null),
				new Animal(helper, Species.GOBLIN, 12.5, null), new Animal(helper, Species.GOBLIN, 15.5, null));
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void tiredTigersSleepSideBySide(GameTestHelper helper) {
		List<Animal> tigers = Stream.of(9.5, 12.5).map(x -> new Animal(helper, Species.TIGER, x, null)).toList();
		tigers.forEach(tiger -> tiger.mob.drives(0, 1, false));
		helper.succeedWhen(() -> tigers.forEach(tiger -> helper.assertTrue(tiger.mob.action() != null
				&& tiger.mob.action().name().equals("sleep"), "awake: " + tiger.trace)));
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aCubStaysWithItsMother(GameTestHelper helper) {
		staysWithItsMother(helper, new Animal(helper, Species.TIGER, 12.5, null),
				new Animal(helper, Species.TIGER, 14.5, AnimatedMob.YOUNG));
	}

	/** Strangers of a kind that lives alone. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void twoTigersLeaveEachOther(GameTestHelper helper) {
		leaveEachOther(helper, "morning", new Animal(helper, Species.TIGER, 10.5, null),
				new Animal(helper, Species.TIGER, 14.5, null));
	}

	/** The swimmer's rule, on the bank. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void twoCrocodilesLeaveEachOther(GameTestHelper helper) {
		leaveEachOther(helper, "day", new Animal(helper, Species.CROCODILE, 10.5, null),
				new Animal(helper, Species.CROCODILE, 14.5, null));
	}

	/** The flier's rule. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void twoEaglesLeaveEachOther(GameTestHelper helper) {
		leaveEachOther(helper, "day", new Animal(helper, Species.GOLDEN_EAGLE, 10.5, null),
				new Animal(helper, Species.GOLDEN_EAGLE, 14.5, null));
	}

	/** The one hit strikes back once, the one it strikes lets it be, and the third takes no side. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 40)
	public void aHitInAPrideIsAnsweredOnce(GameTestHelper helper) {
		Animal careless = new Animal(helper, Species.LION, 9.5, null);
		Animal hit = new Animal(helper, Species.LION, 12.5, null);
		Animal third = new Animal(helper, Species.LION, 15.5, null);
		float[] health = new float[2];
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> {
					health[0] = careless.mob.getHealth();
					hit.hitBy(careless);
					health[1] = hit.mob.getHealth();
				})
				.thenWaitUntil(() -> helper.assertTrue(careless.mob.getHealth() < health[0], "no answer: " + hit.trace))
				.thenExecute(() -> health[0] = careless.mob.getHealth())
				.thenIdle(WHILE)
				.thenExecute(() -> {
					helper.assertTrue(careless.mob.getHealth() >= health[0] && hit.mob.getHealth() >= health[1],
							"they fight on: " + careless.trace + hit.trace);
					helper.assertFalse(careless.answers(), "answered the answer: " + careless.trace);
					helper.assertFalse(third.answers(), "took a side: " + third.trace);
				})
				.thenSucceed();
	}

	/** Hit in its sleep by another bear that stays, it lies down again beside it once its alert's time has run. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aBearSleepsAgainBesideTheOneThatHitIt(GameTestHelper helper) {
		Animal bear = new Animal(helper, Species.BEAR, 12.5, null);
		Grazer other = helper.spawnWithNoFreeWill(Species.BEAR, new Vec3(16.5, 2, 12.5));
		other.manual();
		bear.mob.automatic("night");
		helper.onEachTick(() -> bear.mob.drives(0, 1, false));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.sleeps(), "not asleep: " + bear.trace))
				.thenExecute(() -> bear.mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(other), 1))
				.thenWaitUntil(() -> helper.assertFalse(bear.sleeps(), "slept through a hit"))
				.thenWaitUntil(() -> helper.assertTrue(bear.sleeps(), "stays up: " + bear.trace))
				.thenSucceed();
	}

	/** Another kind of the tag is a threat as before, to a ground animal, a swimmer and a flier. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 40)
	public void theOthersOfTheTagAreStillFeared(GameTestHelper helper) {
		Animal tiger = new Animal(helper, Species.TIGER, 6.5, null);
		Animal crocodile = new Animal(helper, Species.CROCODILE, 17.5, null);
		Animal eagle = new Animal(helper, Species.GOLDEN_EAGLE, 12.5, null);
		Grazer sabre = helper.spawnWithNoFreeWill(Species.SABRE_TOOTHED_TIGER, new Vec3(12.5, 2, 16.5));
		sabre.manual();
		helper.succeedWhen(() -> Stream.of(tiger, crocodile, eagle).forEach(animal -> helper.assertTrue(animal.answers(),
				"does not mind the sabre-toothed tiger: " + animal.trace)));
	}

	private static void leaveEachOther(GameTestHelper helper, String time, Animal... animals) {
		for (Animal animal : animals) {
			animal.mob.automatic(time);
			animal.mob.drives(0, 0, false);
		}
		helper.runAfterDelay(WHILE, () -> {
			for (Animal animal : animals) {
				animal.isLeftAlone(helper);
			}
			helper.succeed();
		});
	}

	private static void staysWithItsMother(GameTestHelper helper, Animal mother, Animal cub) {
		helper.runAfterDelay(WHILE, () -> {
			mother.isLeftAlone(helper);
			cub.isLeftAlone(helper);
			helper.assertTrue(cub.mob.distanceTo(mother.mob) < 13, "at " + cub.mob.distanceTo(mother.mob) + ": " + cub.trace);
			helper.succeed();
		});
	}

	/** One that lives by its own plan, rested and fed. */
	private static final class Animal {
		final Grazer mob;
		final List<String> trace = new ArrayList<>();
		private boolean answered;

		Animal(GameTestHelper helper, EntityType<Grazer> type, double x, String form) {
			if (helper.getTick() == 0) {
				for (int gx = 0; gx < PAD_SIZE; gx++) {
					for (int gz = 0; gz < PAD_SIZE; gz++) {
						helper.setBlock(gx, 1, gz, Blocks.GRASS_BLOCK);
					}
				}
			}
			mob = helper.spawnWithNoFreeWill(type, new Vec3(x, 2, 12.5));
			if (form != null) {
				mob.setForm(form);
			}
			mob.automatic("morning");
			mob.drives(0, 0, false);
			helper.onEachTick(() -> {
				answered |= ANSWERS.contains(mob.behaviour());
				String now = mob.behaviour() + ": " + mob.reason();
				if (trace.isEmpty() || !trace.getLast().equals(now)) {
					trace.add(now);
				}
			});
		}

		boolean answers() {
			return answered;
		}

		boolean sleeps() {
			return mob.action() != null && mob.action().name().equals("sleep");
		}

		void hitBy(Animal other) {
			mob.hurtServer((ServerLevel) mob.level(), mob.damageSources().mobAttack(other.mob), 1);
		}

		void isLeftAlone(GameTestHelper helper) {
			helper.assertFalse(answers(), "answers its own kind: " + trace);
			helper.assertTrue(mob.getHealth() >= mob.getMaxHealth(), "hurt: " + trace);
		}
	}
}
