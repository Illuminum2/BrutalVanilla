package brutalvanilla.lab.test;

import brutalvanilla.kit.HerdEscape.Flight;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A herd's flight (#381, #385) with two red deer and a wolf that stands still in a corner of the pad. The wolf is 8.5
 * blocks from the near deer, inside the plan's {@code threat_within} of 12, and 24.8 from the far one, beyond the 24 its
 * alert senses a threat in, so only the near deer's flight can start the far one's. The floor is stone, so nothing but a
 * flight moves them. All of it lies within the pad, as animals beyond it may not tick. They run with
 * {@code ./gradlew :lab:runGameTest}.
 */
public final class HerdFlightGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 WOLF = new Vec3(1.5, 2.0, 1.5);
	private static final Vec3 NEAR = new Vec3(7.5, 2.0, 7.5);
	private static final Vec3 FAR = new Vec3(18.5, 2.0, 19.5);
	/** A wall across the pad between the two deer. */
	private static final int WALL_X = 14;
	private static final int WALL_TOP = 6;
	/** More than the 8 blocks a run is heard from the wall, wherever the deer behind it runs. */
	private static final Vec3 OUT_OF_HEARING = new Vec3(23.5, 2.0, 19.5);
	/** Blocks of floor round the pad, for a herd to run to. */
	private static final int AROUND = 32;
	/** Blocks of ground below that floor: a point to run to is looked for up and down, and is none in the air. */
	private static final int DEEP = 7;

	/** It joins the flight away from the wolf it never sensed, and once that is over both stay calm. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 64)
	public void joinsAMembersFlightAndCalmsDown(GameTestHelper helper) {
		Grazer near = deer(helper, NEAR);
		Grazer far = deer(helper, FAR);
		Mob wolf = wolf(helper);
		double start = far.distanceTo(wolf);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flees(far), "not fleeing: " + far.behaviour() + ", " + far.reason()))
				.thenWaitUntil(() -> helper.assertTrue(far.flight() != null, "not running"))
				.thenExecute(() -> {
					helper.assertTrue(near.flight() != null && near.flight().flight() == Flight.DIRECT, "near deer");
					helper.assertTrue(far.flight().flight() == Flight.GROUP, "shows its flight as its own");
					helper.assertTrue(far.reason().startsWith("member fleeing"), far.reason());
				})
				.thenWaitUntil(() -> helper.assertTrue(far.distanceTo(wolf) > start + 1, "at " + far.distanceTo(wolf)))
				.thenExecute(wolf::discard)
				.thenWaitUntil(() -> helper.assertFalse(flees(near) || flees(far), "still fleeing"))
				.thenExecuteFor(300, () -> helper.assertFalse(flees(near) || flees(far), "they set each other off again"))
				.thenSucceed();
	}

	/** Two that came in the same tick and see the same wolf do not think, and so do not flee, in the same tick. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 64)
	public void aHerdDoesNotThinkInOneTick(GameTestHelper helper) {
		List<Grazer> herd = List.of(deer(helper, NEAR), deer(helper, NEAR.add(2, 0, 0)));
		wolf(helper);
		Map<Grazer, Long> fled = new HashMap<>();
		helper.onEachTick(() -> herd.stream().filter(HerdFlightGameTest::flees)
				.forEach(deer -> fled.putIfAbsent(deer, helper.getTick())));
		helper.succeedWhen(() -> {
			helper.assertTrue(fled.size() == herd.size(), fled.size() + " fled");
			helper.assertTrue(Set.copyOf(fled.values()).size() == herd.size(), "all fled in one tick");
		});
	}

	/** Six deer round one spot run the same way from the wolf, none off to a side. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aHerdRunsOneWay(GameTestHelper helper) {
		oneWay(helper, 0);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift0(GameTestHelper helper) {
		oneWay(helper, 0);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift1(GameTestHelper helper) {
		oneWay(helper, 1);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift2(GameTestHelper helper) {
		oneWay(helper, 2);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift3(GameTestHelper helper) {
		oneWay(helper, 3);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift4(GameTestHelper helper) {
		oneWay(helper, 4);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift5(GameTestHelper helper) {
		oneWay(helper, 5);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift6(GameTestHelper helper) {
		oneWay(helper, 6);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift7(GameTestHelper helper) {
		oneWay(helper, 7);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift8(GameTestHelper helper) {
		oneWay(helper, 8);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift9(GameTestHelper helper) {
		oneWay(helper, 9);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift10(GameTestHelper helper) {
		oneWay(helper, 10);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift11(GameTestHelper helper) {
		oneWay(helper, 11);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift12(GameTestHelper helper) {
		oneWay(helper, 12);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift13(GameTestHelper helper) {
		oneWay(helper, 13);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift14(GameTestHelper helper) {
		oneWay(helper, 14);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift15(GameTestHelper helper) {
		oneWay(helper, 15);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift16(GameTestHelper helper) {
		oneWay(helper, 16);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift17(GameTestHelper helper) {
		oneWay(helper, 17);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift18(GameTestHelper helper) {
		oneWay(helper, 18);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void herdShift19(GameTestHelper helper) {
		oneWay(helper, 19);
	}

	private static void oneWay(GameTestHelper helper, int shift) {
		openField(helper);
		// The next ids start at a multiple of 20 and this shift, so each test has its own ticks to think in.
		for (int k = 0; k < 40; k++) {
			Mob filler = helper.spawnWithNoFreeWill(EntityTypes.WOLF, NEAR.add(20, 0, 10));
			filler.discard();
			if (Math.floorMod(filler.getId() + 1, 20) == shift) {
				break;
			}
		}
		List<Grazer> herd = Stream.of(NEAR, NEAR.add(3, 0, 0), NEAR.add(0, 0, 3), NEAR.add(3, 0, 3), NEAR.add(6, 0, 2),
				NEAR.add(2, 0, 6)).map(at -> deer(helper, at)).toList();
		Mob wolf = wolf(helper);
		Vec3 middle = herd.stream().map(Grazer::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / herd.size());
		Vec3 way = middle.subtract(wolf.position()).horizontal().normalize();
		Set<Grazer> ran = new HashSet<>();
		helper.onEachTick(() -> {
			for (Grazer deer : herd) {
				if (flees(deer) && deer.getNavigation().getTargetPos() != null && ran.add(deer)) {
					Vec3 to = Vec3.atBottomCenterOf(deer.getNavigation().getTargetPos()).subtract(deer.position()).horizontal();
					double sideways = to.subtract(way.scale(to.dot(way))).length();
					helper.assertTrue(to.dot(way) > 0 && sideways <= 0.6 * to.dot(way) + 1, "shift " + shift + " runs off to a side: " + to + " from " + helper.relativeVec(deer.position()));
				}
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(ran.size() == herd.size(), ran.size() + " ran"));
	}

	/** Behind the wall it hears the near deer run past close by, and runs too. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 64)
	public void hearsAHiddenMemberRunCloseBy(GameTestHelper helper) {
		Grazer near = deer(helper, new Vec3(12.5, 2.0, 7.5));
		Grazer hidden = deer(helper, new Vec3(15.5, 2.0, 7.5));
		wall(helper);
		// Close enough that the near deer senses it wherever it strolls first.
		wolf(helper, new Vec3(6.5, 2.0, 4.5));
		helper.succeedWhen(() -> {
			helper.assertTrue(flees(near) || flees(hidden), "nobody flees");
			helper.assertTrue(flees(hidden) && hidden.reason().startsWith("member fleeing"), hidden.reason());
		});
	}

	/** Behind a wall the near deer's flight is not seen: its alarm alone makes the far one watch, not run. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 64)
	public void aHiddenMembersFlightStartsNothing(GameTestHelper helper) {
		Grazer near = deer(helper, NEAR);
		Grazer far = deer(helper, OUT_OF_HEARING);
		wall(helper);
		wolf(helper);
		boolean[] fled = {false};
		helper.onEachTick(() -> {
			fled[0] |= flees(near);
			helper.assertFalse(flees(far), "fled: " + far.reason());
		});
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(fled[0], "the near deer never fled, so nothing was tested");
			helper.succeed();
		});
	}

	/** A fleeing zebra is no member of the deer's group. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 64)
	public void anotherSpeciesFlightStartsNothing(GameTestHelper helper) {
		Grazer zebra = animal(helper, Species.PLAINS_ZEBRA, NEAR);
		Grazer far = deer(helper, FAR);
		wolf(helper);
		boolean[] fled = {false};
		helper.onEachTick(() -> {
			fled[0] |= flees(zebra);
			// Once the zebra has led it to sense the wolf itself, its flight is its own.
			helper.assertFalse(far.flight() != null && far.flight().flight() == Flight.GROUP, "joined: " + far.reason());
		});
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(fled[0], "the zebra never fled, so nothing was tested");
			helper.succeed();
		});
	}

	/** Hit while it runs with the group, it flees its attacker instead: its own danger comes first. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 64)
	public void itsOwnDangerReplacesTheGroups(GameTestHelper helper) {
		deer(helper, NEAR);
		Grazer far = deer(helper, FAR);
		Mob wolf = wolf(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(far.flight() != null && far.flight().flight() == Flight.GROUP,
						"not fleeing with the group: " + far.reason()))
				.thenExecute(() -> far.hurtServer(helper.getLevel(), far.damageSources().mobAttack(wolf), 1.0F))
				.thenWaitUntil(() -> helper.assertTrue(far.flight() != null && far.flight().flight() == Flight.DIRECT
						&& far.reason().startsWith("hit by wolf"), "still with the group: " + far.reason()))
				.thenSucceed();
	}

	/**
	 * The sheep's own reaction (#385): the near one only watches the wolf, and its alarm sends the far one, which senses
	 * none, off at once.
	 */
	@GameTest(structure = PAD, maxTicks = 400, padding = 64)
	public void anAlarmSetsTheFlockOffWithoutLooking(GameTestHelper helper) {
		Grazer far = animal(helper, Species.DOMESTIC_SHEEP, FAR);
		Grazer watcher = animal(helper, Species.DOMESTIC_SHEEP, new Vec3(11.5, 2.0, 11.5));
		Mob wolf = wolf(helper);
		double start = far.distanceTo(wolf);
		helper.onEachTick(() -> {
			helper.assertFalse(far.flight() == null && far.behaviour().equals("alert"), "looked first: " + far.reason());
			helper.assertFalse(flees(watcher), "the watcher fled: " + watcher.reason());
			if (far.distanceTo(wolf) > start + 1) {
				helper.assertTrue(far.flight() != null && far.flight().flight() == Flight.GROUP, "not by the alarm");
				helper.succeed();
			}
		});
	}

	/** The rabbit runs from anybody's alarm, as its flee says; the sheep only from its flock's. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 64)
	public void onlyTheRabbitRunsFromAnotherSpeciesAlarm(GameTestHelper helper) {
		Grazer rabbit = animal(helper, Species.EUROPEAN_RABBIT, FAR);
		Grazer sheep = animal(helper, Species.DOMESTIC_SHEEP, NEAR);
		Grazer deer = deer(helper, new Vec3(12.5, 2.0, 12.5));
		helper.startSequence().thenIdle(20)
				.thenExecute(() -> {
					rabbit.hear("alarm", deer);
					sheep.hear("alarm", deer);
				})
				.thenWaitUntil(() -> helper.assertTrue(flees(rabbit), rabbit.behaviour() + ": " + rabbit.reason()))
				.thenExecuteFor(10, () -> helper.assertFalse(flees(sheep), sheep.reason()))
				.thenWaitUntil(() -> helper.assertTrue(sheep.behaviour().equals("alert"), sheep.behaviour()))
				.thenSucceed();
	}

	/** A hurt zebra sends its herd off at once; the deer beside them only watches. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aHurtMemberAlarmsThoseAroundIt(GameTestHelper helper) {
		Grazer hurt = animal(helper, Species.PLAINS_ZEBRA, new Vec3(12.5, 2.0, 12.5));
		Grazer herd = animal(helper, Species.PLAINS_ZEBRA, FAR);
		Grazer deer = deer(helper, new Vec3(18.5, 2.0, 12.5));
		Mob wolf = wolf(helper);
		helper.startSequence()
				.thenExecute(() -> {
					hurt.setLastHurtByMob(wolf);
					herd.hear("distress", hurt);
					deer.hear("distress", hurt);
					hurt.discard();
					wolf.discard();
				})
				.thenWaitUntil(() -> helper.assertTrue(flees(herd) && herd.reason().equals("a neighbour was hurt, runs at once"),
						herd.behaviour() + ": " + herd.reason()))
				.thenWaitUntil(() -> helper.assertTrue(deer.behaviour().equals("alert")
						&& deer.reason().equals("a neighbour was hurt"), deer.behaviour() + ": " + deer.reason()))
				.thenSucceed();
	}

	/** The deer's own reaction is to the noise of what can take it, the rhino's to any. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 64)
	public void theDeerMindsOnlyTheNoiseOfAThreat(GameTestHelper helper) {
		Grazer deer = deer(helper, FAR);
		Grazer rhino = animal(helper, Species.WHITE_RHINOCEROS, NEAR);
		Grazer sheep = animal(helper, Species.DOMESTIC_SHEEP, new Vec3(12.5, 2.0, 12.5));
		helper.startSequence()
				.thenExecute(() -> {
					deer.hear("noise", sheep);
					rhino.hear("noise", sheep);
				})
				.thenWaitUntil(() -> helper.assertTrue(rhino.behaviour().equals("alert"), rhino.behaviour()))
				.thenExecuteFor(10, () -> helper.assertFalse(deer.reason().equals("a noise nearby"), "minds a sheep"))
				.thenExecute(() -> {
					rhino.discard();
					sheep.discard();
					deer.hear("noise", wolf(helper));
				})
				.thenWaitUntil(() -> helper.assertTrue(deer.reason().equals("a noise nearby"), deer.reason()))
				.thenSucceed();
	}

	/** Ground far round the pad, without the barriers a test stands in, which would pen the herd. */
	private static void openField(GameTestHelper helper) {
		for (int x = -AROUND; x < PAD_SIZE + AROUND; x++) {
			for (int z = -AROUND; z < PAD_SIZE + AROUND; z++) {
				for (int y = FLOOR_Y - DEEP; y <= FLOOR_Y; y++) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
		for (int side = 0; side < PAD_SIZE; side++) {
			for (int y = FLOOR_Y + 1; y <= WALL_TOP; y++) {
				for (int edge : new int[] {-1, PAD_SIZE}) {
					helper.setBlock(side, y, edge, Blocks.AIR);
					helper.setBlock(edge, y, side, Blocks.AIR);
				}
			}
		}
	}

	private static void wall(GameTestHelper helper) {
		for (int z = 0; z < PAD_SIZE; z++) {
			for (int y = FLOOR_Y + 1; y <= WALL_TOP; y++) {
				helper.setBlock(WALL_X, y, z, Blocks.STONE);
			}
		}
	}

	private static boolean flees(Grazer animal) {
		return animal.behaviour().equals("flee");
	}

	private static Grazer deer(GameTestHelper helper, Vec3 at) {
		return animal(helper, Species.RED_DEER, at);
	}

	private static Grazer animal(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.STONE);
			}
		}
		Grazer animal = helper.spawnWithNoFreeWill(type, at);
		animal.automatic("morning");
		return animal;
	}

	private static Mob wolf(GameTestHelper helper) {
		return wolf(helper, WOLF);
	}

	private static Mob wolf(GameTestHelper helper, Vec3 at) {
		return helper.spawnWithNoFreeWill(EntityTypes.WOLF, at);
	}
}
