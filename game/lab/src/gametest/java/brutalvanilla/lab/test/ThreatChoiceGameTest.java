package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Plans with a flee beside a warn or defend, with two flees, a charge that is bluffed, and plans without an alert (#385). */
public final class ThreatChoiceGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 EDGE = new Vec3(12.5, 2.0, 19.5);

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void aRhinoWarnsAWolf(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Species.WHITE_RHINOCEROS);
		wolf(helper, 8, 1);
		helper.succeedWhen(() -> becomes(helper, rhino, "warn"));
	}

	/** At five times its size the wolf outweighs the rhino's 2000 kg. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void aRhinoRunsFromSomethingHeavier(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Species.WHITE_RHINOCEROS);
		wolf(helper, 8, 5);
		helper.succeedWhen(() -> becomes(helper, rhino, "flee"));
	}

	/** Half its charges stop short: at a wolf that stays, it both bluffs and strikes. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aRhinoBluffsSomeCharges(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Species.WHITE_RHINOCEROS);
		Mob wolf = wolf(helper, 9, 1);
		Vec3 at = wolf.position();
		boolean[] seen = {false, false};
		helper.onEachTick(() -> {
			wolf.snapTo(at.x, at.y, at.z);
			seen[0] |= rhino.reason().startsWith("bluffed");
			seen[1] |= rhino.action() != null && rhino.action().name().equals("attack");
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(seen[0], "never bluffed: " + rhino.reason());
			helper.assertTrue(seen[1], "never struck: " + rhino.reason());
		});
	}

	/** The woolly rhinoceros hooks in its charge: still at a gallop as the strike starts, it hits as it gets there and stops. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aWoollyRhinoStrikesOnTheRun(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Species.WOOLLY_RHINOCEROS);
		Mob wolf = wolf(helper, 9, 1);
		wolf.setPermanentlyInvulnerable(false);
		Vec3 at = wolf.position();
		float[] health = {wolf.getHealth()};
		double[] ran = {0};
		Vec3 start = rhino.position();
		Vec3[] last = {start};
		int[] strike = {0};
		helper.onEachTick(() -> {
			wolf.snapTo(at.x, at.y, at.z);
			if (rhino.reason().startsWith("bluffed")) {
				rhino.snapTo(start.x, start.y, start.z);	// back for a full run at it
			}
			boolean strikes = rhino.action() != null && rhino.action().name().equals("attack");
			strike[0] = strikes ? strike[0] + 1 : 0;
			ran[0] = strikes ? ran[0] + rhino.position().distanceTo(last[0]) : ran[0];
			last[0] = rhino.position();
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(strike[0] > 0, "never struck: " + rhino.reason()))
				.thenWaitUntil(() -> helper.assertTrue(strike[0] == 0, "still strikes"))
				.thenExecute(() -> {
					helper.assertTrue(wolf.getHealth() < health[0], "missed, at " + rhino.distanceTo(wolf));
					helper.assertTrue(ran[0] > 3, "ran " + ran[0] + " blocks in its strike");
					double sides = (rhino.getBbWidth() + wolf.getBbWidth()) / 2;
					helper.assertTrue(rhino.distanceTo(wolf) > sides, "ran into it, to " + rhino.distanceTo(wolf));
				})
				.thenSucceed();
	}

	/** Warned off by nothing, the ostrich waits, then kicks the wolf that stays. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void anOstrichWarnsThenKicksAWolfThatStays(GameTestHelper helper) {
		Grazer ostrich = spawn(helper, Species.COMMON_OSTRICH);
		wolf(helper, 5, 1);
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, ostrich, "warn"))
				.thenWaitUntil(() -> {
					helper.assertFalse(ostrich.behaviour().equals("flee"), "fled: " + ostrich.reason());
					becomes(helper, ostrich, "kick");
				})
				.thenSucceed();
	}

	/** Between trunks too close for it to pass, it sees the wolf that ignores its warning: it charges round the row and strikes. */
	@GameTest(structure = PAD, maxTicks = 1800, padding = 32)
	public void aRhinoChargesRoundARowOfTrunks(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Species.WHITE_RHINOCEROS);
		for (int x = 7; x <= 17; x += 2) {
			for (int y = 2; y <= 4; y++) {
				helper.setBlock(x, y, 16, Blocks.STONE);
			}
		}
		Mob wolf = wolf(helper, 6, 1);
		Vec3 at = wolf.position();
		helper.onEachTick(() -> wolf.snapTo(at.x, at.y, at.z));
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, rhino, "defend"))
				.thenWaitUntil(() -> helper.assertTrue(rhino.action() != null && rhino.action().name().equals("attack"),
						"does not strike: " + rhino.behaviour() + ", " + rhino.reason() + ", " + rhino.gait() + " at "
								+ helper.relativeVec(rhino.position())))
				.thenSucceed();
	}

	/**
	 * The hippo runs for the water once a threat is near enough to frighten it, but not from one it has just charged
	 * itself. A hit from that one still drives it off.
	 */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aHippoStandsItsGroundAfterItsBite(GameTestHelper helper) {
		Grazer hippo = spawn(helper, Species.COMMON_HIPPOPOTAMUS);
		hippo.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		Mob wolf = wolf(helper, 6, 1);
		Vec3 at = wolf.position();
		boolean[] hit = {false};
		helper.onEachTick(() -> {
			wolf.snapTo(at.x, at.y, at.z);
			helper.assertTrue(hit[0] || !hippo.behaviour().equals("back_to_water"), "ran unhurt: " + hippo.reason());
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hippo.action() != null && hippo.action().name().equals("attack"),
						"does not bite: " + hippo.behaviour() + ", " + hippo.reason()))
				.thenIdle(600)
				.thenExecute(() -> {
					hit[0] = true;
					hippo.hurtServer(helper.getLevel(), hippo.damageSources().mobAttack(wolf), 1.0F);
				})
				.thenWaitUntil(() -> becomes(helper, hippo, "back_to_water"))
				.thenSucceed();
	}

	/** Bitten from beside it, the horse rears and kicks once, then runs. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aHorseBitesBackThenRuns(GameTestHelper helper) {
		Grazer horse = spawn(helper, Species.HORSE);
		Mob wolf = wolf(helper, 1.5, 1);
		// The bite would knock it far enough off to bluff instead.
		horse.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		horse.hurtServer(helper.getLevel(), horse.damageSources().mobAttack(wolf), 1.0F);
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, horse, "buck"))
				.thenWaitUntil(() -> helper.assertTrue(horse.action() != null && horse.action().name().equals("rear"),
						"did not rear: " + horse.reason()))
				.thenWaitUntil(() -> becomes(helper, horse, "flee"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aHorseKicksAWolfBehindIt(GameTestHelper helper) {
		kicksWithItsHindLegs(helper, 1.5, false);
	}

	/** Its kick goes out behind, so it turns its hindquarters to the wolf first, no faster than any other turn. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aHorseTurnsRoundToKickAWolfBeforeIt(GameTestHelper helper) {
		kicksWithItsHindLegs(helper, -1.5, false);
	}

	/** Pressed against a wall it goes at the wolf by a path, which ends a block short: it goes on to where its kick lands. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aCorneredHorseComesCloseEnoughToKick(GameTestHelper helper) {
		kicksWithItsHindLegs(helper, -1.75, true);
	}

	/** Bitten by a wolf that stays where it is, {@code behind} blocks behind it. */
	private static void kicksWithItsHindLegs(GameTestHelper helper, double behind, boolean pressed) {
		Grazer horse = spawn(helper, Species.HORSE);
		// Off the middle of its block, so that the wolf stands in the next one, and too little for the path to lead it there.
		double back = pressed ? 0.3 : 0;
		horse.snapTo(horse.getX() + (pressed ? 0.15 : 0), horse.getY(), horse.getZ() - back);
		for (int z = -2; z <= 3 && pressed; z++) {
			helper.setBlock(BlockPos.containing(EDGE.add(1, 0, z)), Blocks.STONE);
		}
		Mob wolf = wolf(helper, behind + back, 1);
		wolf.setPermanentlyInvulnerable(false);
		Vec3 at = wolf.position();
		float health = wolf.getHealth();
		horse.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		horse.setYRot(0);
		horse.setYBodyRot(0);
		horse.setYHeadRot(0);
		horse.hurtServer(helper.getLevel(), horse.damageSources().mobAttack(wolf), 1.0F);
		float[] last = {0};
		helper.onEachTick(() -> {
			if (pressed) {
				horse.push(0.05, 0, 0);
			}
			wolf.snapTo(at.x, at.y, at.z);
			float turned = Mth.degreesDifferenceAbs(last[0], horse.yBodyRot);
			last[0] = horse.yBodyRot;
			helper.assertTrue(!horse.behaviour().equals("buck") || turned < 16, "snapped round by " + turned);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(horse.action() != null && horse.action().name().equals("rear"),
						"did not rear: " + horse.reason()))
				.thenExecute(() -> {
					Vec3 to = at.subtract(horse.position()).normalize();
					double ahead = to.dot(Vec3.directionFromRotation(0, horse.yBodyRot));
					helper.assertTrue(ahead < -0.9, "its hindquarters are not turned to the wolf: " + ahead);
				})
				.thenWaitUntil(() -> helper.assertTrue(horse.action() == null, "still kicks"))
				.thenExecute(() -> helper.assertTrue(wolf.getHealth() < health, "missed, at " + horse.distanceTo(wolf)))
				.thenSucceed();
	}

	/** Its plan has it charge what hit it, and that holds while it runs from the wolf's nearness too. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48)
	public void aBoarBittenAsItRunsTurnsAndStrikes(GameTestHelper helper) {
		Grazer boar = spawn(helper, Species.WILD_BOAR);
		Mob wolf = wolf(helper, 10, 1);
		wolf.setPermanentlyInvulnerable(false);
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, boar, "flee"))
				.thenExecuteAfter(10, () -> biteFromBehind(helper, wolf, boar))
				.thenWaitUntil(() -> becomes(helper, boar, "defend"))
				.thenWaitUntil(() -> {
					boolean struck = wolf.getHealth() < wolf.getMaxHealth();
					if (!struck && !boar.behaviour().equals("defend")) {
						helper.fail("turned away before its strike: " + boar.behaviour() + ", " + boar.reason());
					}
					helper.assertTrue(struck, "has not struck yet");
				})
				.thenSucceed();
	}

	/** Its flight weighs as much as its defence, and then its plan has it run. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48)
	public void aLoneGreyWolfBittenAsItRunsKeepsRunning(GameTestHelper helper) {
		Grazer lone = spawn(helper, Species.GREY_WOLF);
		Mob other = wolf(helper, 10, 1);
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, lone, "flee"))
				.thenExecuteAfter(10, () -> biteFromBehind(helper, other, lone))
				.thenExecuteFor(60, () -> becomes(helper, lone, "flee"))
				.thenSucceed();
	}

	/** It trots off from a wolf 10 blocks away, and gallops once the wolf is at its heels. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void cattleTrotOffAndGallopWhenPressed(GameTestHelper helper) {
		Grazer cattle = spawn(helper, Species.CATTLE);
		Mob wolf = wolf(helper, 10, 1);
		helper.startSequence()
				.thenWaitUntil(() -> {
					becomes(helper, cattle, "flee");
					helper.assertTrue(cattle.gait().equals("trot"), "gait " + cattle.gait());
				})
				.thenExecute(() -> wolf.snapTo(cattle.getX(), cattle.getY(), cattle.getZ() - 3))
				.thenWaitUntil(() -> {
					becomes(helper, cattle, "panic");
					helper.assertTrue(cattle.gait().equals("run"), "gait " + cattle.gait());
				})
				.thenSucceed();
	}

	/** A plan without an alert: a far wolf does not concern the lynx, a near one it runs from, and then its day goes on. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aLynxRunsWithoutWatchingFirst(GameTestHelper helper) {
		Grazer lynx = spawn(helper, Species.EURASIAN_LYNX);
		Mob wolf = wolf(helper, 14, 1);
		helper.onEachTick(() -> helper.assertFalse(lynx.behaviour().equals("alert"), "watches: " + lynx.reason()));
		helper.startSequence()
				.thenExecuteFor(40, () -> helper.assertFalse(lynx.behaviour().equals("flee"), "fled: " + lynx.reason()))
				.thenExecute(() -> wolf.snapTo(lynx.getX(), lynx.getY(), lynx.getZ() - 8))
				.thenWaitUntil(() -> becomes(helper, lynx, "flee"))
				.thenExecute(wolf::discard)
				.thenWaitUntil(() -> helper.assertFalse(lynx.behaviour().equals("flee"), "still runs: " + lynx.reason()))
				.thenSucceed();
	}

	/** Without an alert too it keeps facing the wolf it warned, and charges when that stays. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aLionRoarsFacesAWolfThenCharges(GameTestHelper helper) {
		roarsThenCharges(helper, Species.LION);
	}

	/** Its roar has no hold loop: the warning is over once it has played out. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aTigerRoarsFacesAWolfThenCharges(GameTestHelper helper) {
		roarsThenCharges(helper, Species.TIGER);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aGoblinWithItsPackWarnsThenCharges(GameTestHelper helper) {
		helper.spawnWithNoFreeWill(Species.GOBLIN, EDGE.add(4, 0, 0)).manual();
		roarsThenCharges(helper, Species.GOBLIN);
	}

	/**
	 * What bit one of its pack may be no threat by itself, as cattle or a hunter that is not hunting. After its strike the goblin, which has
	 * no alert, stays on it while that is near, and goes back to its life once it has gone.
	 */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aGoblinStaysOnWhatBitItsPackAfterItsStrike(GameTestHelper helper) {
		staysAfterItsStrike(helper, 3);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aGoblinStaysOnABiterAFewBlocksOffAfterItsStrike(GameTestHelper helper) {
		staysAfterItsStrike(helper, 5);
	}

	/** One that comes no nearer and is beyond its warning holds it no longer than an alert would. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aGoblinGetsUsedToAWolfThatDrewBack(GameTestHelper helper) {
		helper.spawnWithNoFreeWill(Species.GOBLIN, EDGE.add(4, 0, 0)).manual();
		Grazer goblin = spawn(helper, Species.GOBLIN);
		Mob wolf = wolf(helper, 6, 1);
		Vec3[] at = {wolf.position()};
		helper.onEachTick(() -> wolf.snapTo(at[0].x, at[0].y, at[0].z));
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, goblin, "warn"))
				.thenExecute(() -> at[0] = goblin.position().add(0, 0, -18))
				.thenWaitUntil(() -> helper.assertTrue(goblin.reason().equals("facing the wolf still"),
						goblin.behaviour() + ", " + goblin.reason()))
				.thenExecuteFor(60, () -> becomes(helper, goblin, "warn"))
				.thenWaitUntil(() -> helper.assertFalse(goblin.behaviour().equals("warn"), "still on it: " + goblin.reason()))
				.thenExecuteFor(100, () -> helper.assertFalse(goblin.behaviour().equals("warn"), goblin.reason()))
				.thenSucceed();
	}

	private static void staysAfterItsStrike(GameTestHelper helper, double blocks) {
		Grazer pack = helper.spawnWithNoFreeWill(Species.GOBLIN, EDGE.add(4, 0, 0));
		pack.manual();
		Grazer goblin = spawn(helper, Species.GOBLIN);
		goblin.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		Grazer biter = helper.spawnWithNoFreeWill(Species.CATTLE, EDGE.add(0, 0, -blocks));
		biter.manual();
		biter.setPermanentlyInvulnerable(true);
		Vec3 at = biter.position();
		helper.onEachTick(() -> biter.snapTo(at.x, at.y, at.z));
		helper.startSequence()
				.thenExecuteAfter(5, () -> pack.hurtServer(helper.getLevel(), pack.damageSources().mobAttack(biter), 1.0F))
				.thenWaitUntil(() -> helper.assertTrue(goblin.action() != null && goblin.action().name().equals("attack"),
						"does not strike: " + goblin.behaviour() + ", " + goblin.reason()))
				.thenExecuteFor(100, () -> helper.assertTrue(
						goblin.behaviour().equals("defend") || goblin.behaviour().equals("alert")
								|| goblin.behaviour().equals("warn"),
						"turned away: " + goblin.behaviour() + ", " + goblin.reason()))
				.thenExecute(biter::discard)
				.thenWaitUntil(() -> helper.assertFalse(goblin.behaviour().equals("alert")
						|| goblin.behaviour().equals("defend"), "still on it: " + goblin.reason()))
				.thenSucceed();
	}

	/** Alone it sneaks towards the wolf, and runs once it is within 10 blocks. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aLoneGoblinSkulksThenRuns(GameTestHelper helper) {
		Grazer goblin = spawn(helper, Species.GOBLIN);
		wolf(helper, 11.5, 1);
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, goblin, "skulk"))
				.thenWaitUntil(() -> becomes(helper, goblin, "flee"))
				.thenSucceed();
	}

	/** It neither runs from a lone wolf nor fights it, yet it does not lie down again beside what woke it (#385). */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aWokenHyenaStaysUpBesideAWolf(GameTestHelper helper) {
		Grazer hyena = spawn(helper, Species.SPOTTED_HYENA);
		hyena.automatic("tired");
		int[] lieDowns = countLieDowns(helper, hyena);
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sleeps(hyena), "not asleep: " + hyena.reason()))
				.thenExecute(() -> wolf[0] = wolf(helper, 3, 1))
				.thenWaitUntil(() -> helper.assertFalse(sleeps(hyena), "sleeps on: " + hyena.reason()))
				.thenExecuteFor(300, () -> helper.assertTrue(lieDowns[0] == 1,
						"lay down again beside the wolf: " + lieDowns[0] + " lie-downs, " + hyena.reason()))
				.thenExecute(() -> wolf[0].discard())
				.thenWaitUntil(() -> helper.assertTrue(sleeps(hyena), "still up: " + hyena.reason()))
				.thenSucceed();
	}

	/** Once it charges the wolf is gone, and until its fear has faded it does not lie down to be woken again. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aLionStaysUpAfterItsDefence(GameTestHelper helper) {
		Grazer lion = spawn(helper, Species.LION);
		lion.automatic("tired");
		int[] lieDowns = countLieDowns(helper, lion);
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sleeps(lion), "not asleep: " + lion.reason()))
				.thenExecute(() -> wolf[0] = wolf(helper, 3, 1))
				.thenWaitUntil(() -> becomes(helper, lion, "defend"))
				.thenExecute(() -> wolf[0].discard())
				.thenExecuteFor(400, () -> helper.assertTrue(lieDowns[0] <= 2,
						"woken again and again: " + lieDowns[0] + " lie-downs, " + lion.reason()))
				.thenWaitUntil(() -> helper.assertTrue(sleeps(lion), "still up: " + lion.reason()))
				.thenSucceed();
	}

	/** How often it has lain down so far, kept up each tick. */
	private static int[] countLieDowns(GameTestHelper helper, Grazer mob) {
		int[] lieDowns = {0};
		boolean[] lay = {false};
		helper.onEachTick(() -> {
			boolean sleeps = sleeps(mob);
			if (sleeps && !lay[0]) {
				lieDowns[0]++;
			}
			lay[0] = sleeps;
		});
		return lieDowns;
	}

	private static boolean sleeps(Grazer mob) {
		return mob.action() != null && mob.action().name().equals("sleep");
	}

	private static void roarsThenCharges(GameTestHelper helper, EntityType<Grazer> type) {
		Grazer lion = spawn(helper, type);
		wolf(helper, 6, 1);
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, lion, "warn"))
				.thenWaitUntil(() -> helper.assertTrue(lion.reason().equals("facing the wolf after its warning"),
						"does not face it: " + lion.behaviour() + ", " + lion.reason()))
				.thenWaitUntil(() -> {
					helper.assertTrue(lion.behaviour().equals("warn") || lion.behaviour().equals("defend"),
							"turned away: " + lion.behaviour() + ", " + lion.reason());
					becomes(helper, lion, "defend");
				})
				.thenSucceed();
	}

	/** Alone it runs from a threat; with one of its pack near it stays, and bites back when hit. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aGreyWolfWithItsPackBitesBack(GameTestHelper helper) {
		Grazer grey = spawn(helper, Species.GREY_WOLF);
		helper.spawnWithNoFreeWill(Species.GREY_WOLF, EDGE.add(4, 0, 0)).manual();
		Mob wolf = wolf(helper, 6, 1);
		helper.startSequence()
				.thenExecuteFor(40, () -> helper.assertFalse(grey.behaviour().equals("flee"), "fled: " + grey.reason()))
				.thenExecute(() -> grey.hurtServer(helper.getLevel(), grey.damageSources().mobAttack(wolf), 1.0F))
				.thenWaitUntil(() -> becomes(helper, grey, "defend"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void aLoneGreyWolfRuns(GameTestHelper helper) {
		Grazer grey = spawn(helper, Species.GREY_WOLF);
		wolf(helper, 8, 1);
		helper.succeedWhen(() -> becomes(helper, grey, "flee"));
	}

	/** A cow is no threat to them, so only the hurt member's distress brings the other. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aPackDefendsAHurtMember(GameTestHelper helper) {
		defendsAHurtMember(helper, Species.GREY_WOLF);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aClanOfHyenasDefendsAHurtMember(GameTestHelper helper) {
		defendsAHurtMember(helper, Species.SPOTTED_HYENA);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aPrideDefendsAHurtMember(GameTestHelper helper) {
		defendsAHurtMember(helper, Species.LION);
	}

	private static void defendsAHurtMember(GameTestHelper helper, EntityType<Grazer> type) {
		Grazer other = spawn(helper, type);
		Grazer hurt = helper.spawnWithNoFreeWill(type, EDGE.add(4, 0, 0));
		hurt.manual();
		Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, EDGE.add(4, 0, -6));
		helper.startSequence()
				.thenExecuteFor(40, () -> helper.assertFalse(other.behaviour().equals("defend"), other.reason()))
				.thenExecute(() -> hurt.hurtServer(helper.getLevel(), hurt.damageSources().mobAttack(cow), 1.0F))
				.thenWaitUntil(() -> {
					becomes(helper, other, "defend");
					helper.assertTrue(other.reason().equals("one of its group was hurt by cow"), other.reason());
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.getHealth() < cow.getMaxHealth(), "never struck the cow"))
				.thenSucceed();
	}

	/** Another species' distress is none of its business. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void aWolfLeavesAHurtSheepAlone(GameTestHelper helper) {
		Grazer grey = spawn(helper, Species.GREY_WOLF);
		Grazer sheep = helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, EDGE.add(4, 0, 0));
		sheep.manual();
		Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, EDGE.add(4, 0, -6));
		sheep.hurtServer(helper.getLevel(), sheep.damageSources().mobAttack(cow), 1.0F);
		helper.onEachTick(() -> helper.assertFalse(grey.behaviour().equals("defend"), grey.reason()));
		helper.runAfterDelay(100, helper::succeed);
	}

	private static void biteFromBehind(GameTestHelper helper, Mob wolf, Grazer mob) {
		wolf.snapTo(mob.position().add(0, 0, -2));
		mob.hurtServer(helper.getLevel(), mob.damageSources().mobAttack(wolf), 1.0F);
	}

	private static void becomes(GameTestHelper helper, Grazer mob, String behaviour) {
		helper.assertTrue(mob.behaviour().equals(behaviour),
				"not " + behaviour + ": " + mob.behaviour() + ", " + mob.reason());
	}

	/** Rested and fed on stone, so it does nothing by itself. */
	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(type, EDGE);
		mob.automatic("morning");
		return mob;
	}

	/** Stands still, cannot be hurt, and is {@code scale} times its size. */
	private static Mob wolf(GameTestHelper helper, double blocks, double scale) {
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, EDGE.add(0, 0, -blocks));
		wolf.setPermanentlyInvulnerable(true);
		wolf.getAttribute(Attributes.SCALE).setBaseValue(scale);
		wolf.refreshDimensions(); // else its box, which its weight goes by, follows only at its next tick
		return wolf;
	}
}
