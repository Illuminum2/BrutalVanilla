package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.HuntRoutine.Chase;
import brutalvanilla.kit.HuntRoutine.Diet;
import brutalvanilla.kit.HuntRoutine.How;
import brutalvanilla.kit.HuntRoutine.Hunt;
import brutalvanilla.kit.HuntRoutine.Now;
import brutalvanilla.kit.HuntRoutine.Phase;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Profile;
import brutalvanilla.kit.HuntRoutine.Progress;
import brutalvanilla.kit.HuntRoutine.Selector;
import brutalvanilla.kit.HuntRoutine.Stalk;
import brutalvanilla.lab.gen.PreyProfiles;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** What a lone ground hunter hunts and how a hunt goes on (#450), with plans as merged. No world. */
class HuntRoutineTest {
	// What tools/hunt_plan.py writes for mobs/eurasian_lynx, mobs/grey_wolf and mobs/goblin.
	static final HuntRoutine LYNX = new HuntRoutine(new Hunt("hunt", 0.6, 24, null, "eurasian_lynx", Set.of("ground"),
			List.of(new Diet(1, 60, Map.of("ground", 8.5F), How.AMBUSH, List.of(new Selector("kind", "carnivore")),
					List.of(new Selector("kind", "hoofed")), false)),
			new Stalk(new Gait("stalk", 0.3F), "pounce", 4), new Chase(new Gait("run", 8.5F), 30), "attack", false,
			new Duration(1200, 1800)), new Action("eat_kill", "eat_ground", new Duration(600, 1800)));
	static final HuntRoutine WOLF = new HuntRoutine(new Hunt("hunt", 0.6, 32, null, "grey_wolf", Set.of("ground"),
			List.of(new Diet(1, 500, Map.of("ground", 8.5F, "shallows", 8.5F), How.PURSUIT,
					List.of(new Selector("kind", "carnivore")), List.of(new Selector("kind", "hoofed")), false)),
			null, new Chase(new Gait("run", 8.5F), 200), "attack", true, new Duration(600, 1800)),
			new Action("eat_kill", "eat_ground", new Duration(600, 1800)));
	static final HuntRoutine GOBLIN = new HuntRoutine(new Hunt("hunt", 0.6, 32, 10.0, "goblin", Set.of("ground"),
			List.of(new Diet(0.5, 30, Map.of("ground", 5.8F), How.PURSUIT, List.of(), List.of(), false)),
			null, new Chase(new Gait("run", 5.8F), 200), "attack", false, new Duration(600, 1800)),
			new Action("eat_kill", "eat_held", new Duration(400, 1200)));

	static final Profile HARE = profile("hare", 4, 8, "rodent");
	static final Profile DEER = profile("roe_deer", 25, 8, "hoofed");

	static Profile profile(String mob, double mass, float speed, String... kinds) {
		return new Profile(mob, "herd_grazer", mass, Set.of(kinds), Set.of(), speed, Set.of());
	}

	static Prey prey(int id, Profile profile, double distance) {
		return new Prey(id, profile, "ground", distance);
	}

	static HuntRoutine.Decision choose(HuntRoutine hunter, double hunger, Prey... sensed) {
		return hunter.choose(new Now(hunger, Double.POSITIVE_INFINITY, List.of(sensed)));
	}

	/** A marked place shelters only the animals whose plans use one: a chicken its roost, a bear its den. */
	@Test
	void aPlaceCountsOnlyForAnAnimalThatUsesIt() {
		assertEquals(Set.of("perch"), PreyProfiles.of("chicken", "young").places());
		assertEquals(Set.of("burrow"), PreyProfiles.of("bear", "young").places());
		assertEquals(Set.of(), PreyProfiles.of("plains_zebra", "main").places());
	}

	@Test
	void onlyAHungryHunterHunts() {
		assertNull(choose(LYNX, 0.6, prey(1, HARE, 5)).prey());
		assertEquals("not hungry enough to hunt", choose(LYNX, 0.6, prey(1, HARE, 5)).reason());
		assertEquals(1, choose(LYNX, 0.61, prey(1, HARE, 5)).prey().id());
	}

	@Test
	void itTakesPreferredPreyFirstThenTheNearest() {
		assertEquals(2, choose(LYNX, 0.9, prey(1, HARE, 5), prey(2, DEER, 20), prey(3, DEER, 22)).prey().id());
		assertEquals(1, choose(LYNX, 0.9, prey(1, HARE, 5), prey(2, DEER, 24.1)).prey().id());
	}

	@Test
	void whatItsDietDoesNotAllowIsLeft() {
		for (Prey left : List.of(
				prey(1, profile("vole", 0.9, 1, "rodent"), 5),
				prey(1, profile("elk", 61, 1, "hoofed"), 5),
				prey(1, profile("fox", 6, 1, "mammal", "carnivore"), 5),
				new Prey(1, HARE, "water", 5),
				// More than twice its speed: gone before the pounce lands.
				prey(1, profile("swift", 4, 17.1F), 5))) {
			var decision = choose(LYNX, 0.9, left);
			assertNull(decision.prey(), left.toString());
			assertNotNull(LYNX.refuses(left), left.toString());
			assertTrue(decision.reason().contains(left.profile().mob()), decision.reason());
		}
		assertNull(LYNX.refuses(prey(1, profile("mark", 1, 17), 5)));
	}

	/** A pack mate is no prey it leaves: the reason names the nearest other animal, or none. */
	@Test
	void itsOwnSpeciesIsLeftUnnamed() {
		Prey mate = prey(1, profile("eurasian_lynx", 2, 1), 5);
		assertNotNull(LYNX.refuses(mate));
		assertEquals("no prey within 24.0 blocks", choose(LYNX, 0.9, mate).reason());
		assertTrue(choose(LYNX, 0.9, mate, prey(2, profile("elk", 61, 1, "hoofed"), 9)).reason().contains("elk"));
	}

	/** At a tenth of the mass a tenth of the diet's limits count, and never prey heavier than the young one itself. */
	@Test
	void aYoungOneHuntsWhatFitsItsOwnWeight() {
		HuntRoutine cub = LYNX.weighs(20).forYoung(2);
		assertNull(cub.refuses(prey(1, profile("vole", 0.9, 1, "rodent"), 5)));
		assertNull(cub.refuses(prey(1, profile("leveret", 2, 1, "rodent"), 5)));
		assertNotNull(cub.refuses(prey(1, profile("hen", 2.1, 1, "bird"), 5)));
		assertNotNull(cub.refuses(prey(1, HARE, 5)));
		assertNotNull(cub.refuses(prey(1, DEER, 5)));
		assertNull(LYNX.weighs(20).refuses(prey(1, DEER, 5)));
	}

	@Test
	void aPursuerNeedsTheSpeedAndMoreForPreyWithARefuge() {
		var burrower = new Profile("marmot", "burrower", 5, Set.of("rodent"), Set.of(), 5.6F, Set.of("burrow"));
		var bird = new Profile("grouse", "flier", 4, Set.of("bird"), Set.of(), 1, Set.of("air"));
		assertNull(WOLF.refuses(prey(1, profile("deer", 90, 8.5F), 5)));
		assertNotNull(WOLF.refuses(prey(1, profile("deer", 90, 8.6F), 5)));
		assertNull(WOLF.refuses(prey(1, burrower, 5)));    // 8.5 is at least 1.5 times 5.6
		assertNotNull(GOBLIN.refuses(prey(1, burrower, 5)));
		var climber = new Profile("ibex", "herd_grazer", 90, Set.of("hoofed"), Set.of(), 8.5F, Set.of("cliff"));
		assertNull(WOLF.refuses(prey(1, climber, 5)));     // steep rock is walked: the ground decides
		assertNotNull(WOLF.refuses(prey(1, bird, 5)));
		assertNull(LYNX.refuses(prey(1, bird, 5)));    // an ambush is over before it flies
	}

	/** {@code not group_beyond 10}: the goblin hunts only with its pack near; alone it leaves the same prey. */
	@Test
	void thePackGateHolds() {
		var hare = List.of(prey(1, profile("hare", 4, 5), 5));
		assertNotNull(GOBLIN.choose(new Now(0.9, 10, hare)).prey());
		var alone = GOBLIN.choose(new Now(0.9, 10.1, hare));
		assertNull(alone.prey());
		assertEquals("its pack is not within 10.0 blocks", alone.reason());
	}

	static Progress at(Phase phase, double distance) {
		return new Progress(phase, true, false, false, null, distance, distance <= 2, false, 0, 100, 1200);
	}

	@Test
	void aStalkGoesOnToThePounceAChaseAndTheKill() {
		assertEquals(Phase.STALK, LYNX.first());
		assertEquals(Phase.STALK, LYNX.next(at(Phase.STALK, 4.1)).phase());
		assertEquals(Phase.POUNCE, LYNX.next(at(Phase.STALK, 4)).phase());
		assertEquals(Phase.CHASE, LYNX.next(at(Phase.POUNCE, 3)).phase());
		assertEquals(Phase.FINISH, LYNX.next(at(Phase.POUNCE, 2)).phase());
		assertEquals(Phase.CHASE, LYNX.next(at(Phase.CHASE, 3)).phase());
		assertEquals(Phase.FINISH, LYNX.next(at(Phase.CHASE, 2)).phase());
		// The strike did not kill it.
		assertEquals(Phase.CHASE, LYNX.next(at(Phase.FINISH, 3)).phase());
		assertEquals(Phase.FINISH, LYNX.next(at(Phase.FINISH, 2)).phase());
	}

	@Test
	void aPursuitStartsWithTheChase() {
		assertEquals(Phase.CHASE, WOLF.first());
	}

	@Test
	void aClipUnderWayPlaysOut() {
		var pouncing = new Progress(Phase.POUNCE, true, false, false, null, 1, true, true, 0, 1300, 1200);
		assertEquals(Phase.POUNCE, LYNX.next(pouncing).phase());
	}

	@Test
	void itsKillEndsTheHuntEvenInTheStrike() {
		var killed = new Progress(Phase.FINISH, false, true, false, null, 1, true, true, 0, 1300, 1200);
		assertEquals(Phase.KILLED, LYNX.next(killed).phase());
	}

	/** Seen from further than it strikes (4 blocks), nearer than its prey sees other threats, and never by a lowered head. */
	@Test
	void aStalkerIsSeenOnlyFromNear() {
		for (double alert : new double[] {16, 24, 32, 40}) {
			double seen = HuntRoutine.stalkSeen(alert, false);
			assertTrue(seen > 4 && seen < alert / 2, alert + ": " + seen);
			assertEquals(0, HuntRoutine.stalkSeen(alert, true));
		}
	}

	/** Spotted near, it strikes or runs at its prey; from farther {@code ends.spotted} ends the stalk. A chase goes on. */
	@Test
	void aStalkEndsOnceSpottedWhenItsPlanSaysSo() {
		var h = LYNX.hunt();
		var shy = new HuntRoutine(new Hunt(h.behaviour(), h.hungerAbove(), h.within(), h.packWithin(), h.mob(), h.zones(),
				h.diet(), new Stalk(h.stalk().approach(), h.stalk().strike(), h.stalk().strikeWithin(), true), h.chase(),
				h.finish(), h.finishOnTheRun(), h.time()), LYNX.eatKill());
		var next = shy.next(spotted(Phase.STALK, 9));
		assertEquals(Phase.GIVEN_UP, next.phase());
		assertEquals("spotted by the hare", next.reason());
		assertEquals(Phase.CHASE, shy.next(spotted(Phase.STALK, 7)).phase());
		assertEquals(Phase.POUNCE, shy.next(spotted(Phase.STALK, 3)).phase());
		assertEquals(Phase.CHASE, shy.next(spotted(Phase.CHASE, 3)).phase());
		assertEquals(Phase.CHASE, shy.next(spotted(Phase.POUNCE, 3)).phase());
		assertEquals(Phase.STALK, shy.next(at(Phase.STALK, 9)).phase());
		assertEquals(Phase.STALK, LYNX.next(spotted(Phase.STALK, 9)).phase());
	}

	static Prey defended(int id, double mass, double appeal, double distance, String... kinds) {
		return prey(id, new Profile("prey" + id, "herd_grazer", mass, Set.of(kinds), Set.of(), 5, Set.of(), appeal, Set.of()),
				distance);
	}

	/** docs/behaviour/design.md, step 4. From 0.6 the thirds end at 0.733 and 0.867. */
	@Test
	void lessAppealingPreyTakesMoreHunger() {
		record Case(double appeal, HuntRoutine.Grade grade, double least) {}
		for (Case c : List.of(new Case(0.4, HuntRoutine.Grade.YES, 0.6), new Case(0.39, HuntRoutine.Grade.LOW, 0.6 + 0.4 / 3),
				new Case(0.15, HuntRoutine.Grade.LOW, 0.6 + 0.4 / 3), new Case(0.14, HuntRoutine.Grade.HUNGRY_ONLY, 0.6 + 0.8 / 3))) {
			Prey prey = defended(1, 10, c.appeal(), 5);
			assertEquals(c.grade(), LYNX.grade(prey), c.toString());
			assertNull(choose(LYNX, c.least() - 0.01, prey).prey(), c.toString());
			assertEquals(1, choose(LYNX, c.least() + 0.01, prey).prey().id(), c.toString());
			// Its diet allows it all the same: a hunt under way, or a mate's, goes on.
			assertNull(LYNX.refuses(prey));
		}
		assertEquals("not hungry enough for the prey1 (appeal low)", choose(LYNX, 0.7, defended(1, 10, 0.3, 5)).reason());
	}

	@Test
	void aPairsAppealCountsMassPreferenceAndAShortEscape() {
		HuntRoutine lynx = LYNX.weighs(22);
		assertEquals(HuntRoutine.Grade.YES, lynx.grade(defended(1, 22, 0.6, 5)));
		assertEquals(HuntRoutine.Grade.LOW, lynx.grade(defended(1, 22.1, 0.6, 5)));
		assertEquals(HuntRoutine.Grade.YES, lynx.grade(defended(1, 22.1, 0.6, 5, "hoofed")));    // 0.6 x 0.5 x 1.5
		var hopper = prey(1, new Profile("chicken", "flier", 2, Set.of("bird"), Set.of(), 3, Set.of(), 1, Set.of("air")), 5);
		assertEquals(HuntRoutine.Grade.YES, lynx.grade(hopper));    // an ambush is over before it
		assertEquals(HuntRoutine.Grade.LOW, WOLF.grade(hopper));
	}

	/** The easy prey further off comes before the defended one near it; what its diet prefers comes before both. */
	@Test
	void ofWhatItIsHungryForItTakesTheBetterGrade() {
		Prey armoured = defended(1, 10, 0.2, 3);
		Prey easy = defended(2, 10, 1, 20);
		Prey preferred = defended(3, 10, 0.2, 22, "hoofed");
		assertEquals(2, choose(LYNX, 0.95, armoured, easy).prey().id());
		assertEquals(3, choose(LYNX, 0.95, armoured, easy, preferred).prey().id());
		assertEquals(2, choose(LYNX, 0.65, armoured, easy, preferred).prey().id());
	}

	static Progress spotted(Phase phase, double distance) {
		return new Progress(phase, true, false, false, null, distance, distance <= 2, false, 0, 100, 1200, "hare");
	}

	@Test
	void itGivesUpAndSaysWhy() {
		record Case(String reason, Progress progress) {}
		for (Case c : List.of(
				new Case("prey gone", new Progress(Phase.STALK, false, false, false, null, 9, false, false, 0, 1, 1200)),
				new Case("no path to its prey", new Progress(Phase.STALK, true, false, true, null, 9, false, false, 0, 1, 1200)),
				new Case("chased 30.0 blocks", new Progress(Phase.CHASE, true, false, false, null, 9, false, false, 30.1, 1, 1200)),
				new Case("hunted for 60 s", new Progress(Phase.STALK, true, false, false, null, 9, false, false, 0, 1200, 1200)),
				new Case("hare in water", new Progress(Phase.CHASE, true, false, false, "hare in water", 9, false, false, 0, 1, 1200)))) {
			var decision = LYNX.next(c.progress());
			assertEquals(Phase.GIVEN_UP, decision.phase(), c.reason());
			assertEquals(c.reason(), decision.reason());
		}
	}

	/** {@code give_way_or_answer}: by mass, bold and defence. */
	@Test
	void theLighterGivesWayUnlessItIsAsBoldAndArmed() {
		Profile ox = warned(300, 0.8, "horns", "group");
		assertTrue(warned(200, 0.7, "claws").givesWayTo(ox));
		assertFalse(warned(200, 0.8, "claws").givesWayTo(ox));
		assertTrue(warned(200, 0.9, "group").givesWayTo(ox), "a group alone is no weapon");
		assertTrue(warned(200, 0.9).givesWayTo(ox));
		assertFalse(warned(301, 0).givesWayTo(ox));
	}

	private static Profile warned(double mass, double bold, String... defences) {
		return new Profile("x", "stalker", mass, Set.of(), Set.of(defences), 5, Set.of(), 1, Set.of(), bold, Set.of());
	}
}
