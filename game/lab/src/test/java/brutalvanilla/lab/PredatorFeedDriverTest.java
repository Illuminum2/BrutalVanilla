package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import brutalvanilla.kit.PredatorFeed;
import brutalvanilla.kit.PredatorFeed.CarrionFeed;
import brutalvanilla.kit.PredatorFeedDriver;
import brutalvanilla.kit.PredatorFeedDriver.Phase;
import brutalvanilla.kit.PredatorFeedDriver.Seen;
import brutalvanilla.kit.PredatorFeedDriver.Step;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Going to a carcass and eating it (#475), from supplied observations: the lab's carrion mark (#478) is not needed.
 * The vulture and hyena are the merged plans of {@link PredatorFeedTest}.
 */
class PredatorFeedDriverTest {
	static final int HOLD = 10;
	static final PredatorFeed VULTURE = new PredatorFeed(new CarrionFeed("feed", 0.3, 96.0, Set.of("ground")), null);
	static final PredatorFeed HYENA = new PredatorFeed(
			new CarrionFeed("scavenge", 0.3, 32.0, Set.of("ground", "shallows")), "eat_kill");

	static Seen carcass(int id, double x) {
		return new Seen(id, x, 64, 0, "ground", false, false);
	}

	static PredatorFeedDriver vulture() {
		return new PredatorFeedDriver(VULTURE, behaviour -> HOLD);
	}

	@Test
	void walksFromTwentyBlocksAndEatsOnlyAtTheFood() {
		var driver = vulture();
		var food = carcass(7, 20);
		double x = 0;
		Step step = driver.tick(x, 64, 0, 0.8, List.of(food));
		assertEquals(Phase.GOING, step.phase());
		assertEquals("feed", step.behaviour());
		assertSame(food, step.target());
		// One block a tick, as the caller's walk would move it.
		while (20 - x > PredatorFeed.AT_FOOD) {
			step = driver.tick(x, 64, 0, 0.8, List.of(food));
			assertEquals(Phase.GOING, step.phase(), "at " + (20 - x) + " blocks");
			x += 1;
		}
		step = driver.tick(x, 64, 0, 0.8, List.of(food));
		assertEquals(Phase.EATING, step.phase());
		assertEquals(0.8, step.hunger());
	}

	@Test
	void eatingStartsAtExactlyAtFood() {
		var going = vulture();
		assertEquals(Phase.GOING, going.tick(20 - 1.6, 64, 0, 0.8, List.of(carcass(1, 20))).phase());
		assertEquals(Phase.EATING, vulture().tick(20 - 1.5, 64, 0, 0.8, List.of(carcass(1, 20))).phase());
	}

	@Test
	void aCarcassThatDisappearsOnTheWayEndsTheFeed() {
		var driver = vulture();
		driver.tick(0, 64, 0, 0.8, List.of(carcass(1, 20)));
		// Another carcass is no stand-in for the one it went for.
		Step step = driver.tick(1, 64, 0, 0.8, List.of(carcass(2, 30)));
		assertEquals(Phase.IDLE, step.phase());
		assertEquals("carcass gone", step.reason());
		assertEquals(0.8, step.hunger());
	}

	@Test
	void aMealCutShortKeepsTheRestOfItsHunger() {
		var driver = vulture();
		var food = List.of(carcass(1, 1));
		double hunger = driver.tick(0, 64, 0, 0.8, food).hunger();
		for (int i = 0; i < 4; i++) {
			hunger = driver.tick(0, 64, 0, hunger, food).hunger();
		}
		assertEquals(0.8 * 6 / HOLD, hunger, 1e-9);
		Step step = driver.tick(0, 64, 0, hunger, List.of());
		assertEquals(Phase.IDLE, step.phase());
		assertEquals(0.8 * 6 / HOLD, step.hunger(), 1e-9);
	}

	@Test
	void pushedOffTheFoodItWalksBackKeepingWhatItAte() {
		var driver = vulture();
		var food = List.of(new Seen(1, 0, 64, 0, "ground", false, false));
		double hunger = driver.tick(0, 64, 0, 0.8, food).hunger();
		for (int i = 0; i < 4; i++) {
			hunger = driver.tick(0, 64, 0, hunger, food).hunger();
		}
		// Owner's reproduction on #483: moved to 5 blocks, ten more ticks never finish the meal.
		for (int i = 0; i < HOLD; i++) {
			Step step = driver.tick(5, 64, 0, hunger, food);
			assertEquals(Phase.GOING, step.phase());
			assertEquals(0.8 * 6 / HOLD, step.hunger(), 1e-9);
			hunger = step.hunger();
		}
		// Just beyond the boundary it still walks; at it, it eats again from the hunger it kept.
		assertEquals(Phase.GOING, driver.tick(1.6, 64, 0, hunger, food).phase());
		Step step = driver.tick(1.5, 64, 0, hunger, food);
		assertEquals(Phase.EATING, step.phase());
		assertEquals(hunger, step.hunger());
	}

	@Test
	void aWholeMealEndsAtZeroHungerAndIsNotStartedAgain() {
		var driver = vulture();
		var food = List.of(carcass(1, 1));
		Step step = driver.tick(0, 64, 0, 0.8, food);
		for (int i = 0; i < HOLD; i++) {
			step = driver.tick(0, 64, 0, step.hunger(), food);
		}
		assertEquals(Phase.IDLE, step.phase());
		assertEquals("finished eating", step.reason());
		assertEquals(0, step.hunger());
		step = driver.tick(0, 64, 0, step.hunger(), food);
		assertEquals(Phase.IDLE, step.phase());
		assertEquals("not hungry enough for carrion", step.reason());
	}

	@Test
	void stopKeepsHungerAndForgetsTheTarget() {
		var driver = vulture();
		var food = List.of(carcass(1, 1));
		double hunger = driver.tick(0, 64, 0, 0.8, food).hunger();
		hunger = driver.tick(0, 64, 0, hunger, food).hunger();
		driver.stop();
		assertEquals(Phase.IDLE, driver.phase());
		// It decides afresh, and the meal starts over from the hunger it kept.
		Step step = driver.tick(0, 64, 0, hunger, food);
		assertEquals(Phase.EATING, step.phase());
		assertEquals(hunger, step.hunger());
	}

	@Test
	void anOwnKillUsesItsEatKillHold() {
		var driver = new PredatorFeedDriver(HYENA, behaviour -> behaviour.equals("eat_kill") ? 2 : HOLD);
		var kill = List.of(new Seen(3, 1, 64, 0, "ground", true, true));
		Step step = driver.tick(0, 64, 0, 0.1, kill);
		assertEquals(Phase.EATING, step.phase());
		assertEquals("eat_kill", step.behaviour());
		driver.tick(0, 64, 0, step.hunger(), kill);
		assertEquals(0, driver.tick(0, 64, 0, 0.05, kill).hunger());
	}

	@Test
	void nothingToEatSaysWhy() {
		Step step = vulture().tick(0, 64, 0, 0.8, List.of(carcass(1, 200)));
		assertEquals(Phase.IDLE, step.phase());
		assertNull(step.target());
		assertEquals("no carrion within 96.0 blocks", step.reason());
	}
}
