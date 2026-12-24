package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What a plan's {@code [profile.young]} says of the young's {@code defence} and {@code bold}: with none, or bold as one
 * that always runs, a young one never warns or strikes, and one whose defence is its group does so only with a
 * grown one by it. Rested and fed on stone, they do nothing by themselves.
 */
public final class YoungDefenceGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final Set<String> STANDS = Set.of("warn", "defend");
	/** Long enough for a warning, the wait after it and a charge. */
	private static final int WATCHED = 400;

	/** Hit as well, it still only watches: its plan has no flight, and here is no tree. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aLoneCubDoesNotStandItsGround(GameTestHelper helper) {
		floor(helper);
		Grazer cub = young(helper, Species.BEAR, 12.5);
		Mob wolf = wolf(helper);
		Set<String> did = watch(helper, cub);
		helper.runAfterDelay(WATCHED / 2, () -> bite(helper, wolf, cub));
		helper.runAfterDelay(WATCHED, () -> {
			neverStood(helper, cub, did);
			helper.assertTrue(did.contains("alert"), "did not see the wolf: " + did);
			helper.succeed();
		});
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aMotherDefendsHerCubWhichDoesNot(GameTestHelper helper) {
		floor(helper);
		Grazer mother = grown(helper, Species.BEAR, 10.5);
		Grazer cub = young(helper, Species.BEAR, 13.5);
		wolf(helper);
		Set<String> mothers = watch(helper, mother);
		Set<String> cubs = watch(helper, cub);
		helper.runAfterDelay(WATCHED, () -> helper.succeedWhen(() -> {
			helper.assertTrue(mothers.containsAll(STANDS), "the mother only did " + mothers);
			neverStood(helper, cub, cubs);
		}));
	}

	/** Its sow stands by it, and by its plan a hit alone would have a grown boar strike back. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48)
	public void aBittenPigletRunsWhileItsSowDefends(GameTestHelper helper) {
		floor(helper);
		Grazer sow = grown(helper, Species.WILD_BOAR, 10.5);
		Grazer piglet = young(helper, Species.WILD_BOAR, 13.5);
		piglet.setBornTo(sow);
		Set<String> sows = watch(helper, sow);
		Set<String> piglets = watch(helper, piglet);
		// By then it follows her, so she has young with her.
		helper.runAfterDelay(60, () -> bite(helper, wolf(helper), piglet));
		helper.runAfterDelay(260, () -> helper.succeedWhen(() -> {
			helper.assertTrue(piglets.contains("flee"), "the piglet did not run: " + piglets);
			neverStood(helper, piglet, piglets);
			helper.assertTrue(sows.contains("defend"), "the sow only did " + sows);
		}));
	}

	/** Alone she would run from a wolf at 11 blocks. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48)
	public void aSowStaysByHerPigletAndDefendsItOnceTheWolfIsNear(GameTestHelper helper) {
		floor(helper);
		Grazer sow = grown(helper, Species.WILD_BOAR, 12.5);
		Grazer piglet = young(helper, Species.WILD_BOAR, 13.5);
		piglet.setBornTo(sow);
		Mob wolf = wolf(helper);
		wolf.snapTo(helper.absoluteVec(new Vec3(12.5, 2, 0.5)));
		helper.startSequence()
				.thenIdle(60)
				.thenWaitUntil(() -> doesWith(helper, sow, "guard_young", wolf, 10))
				.thenIdle(20)
				.thenExecuteFor(20, () -> helper.assertTrue(sow.distanceTo(wolf) < piglet.distanceTo(wolf),
						"her piglet is nearer the wolf than she"))
				.thenWaitUntil(() -> doesWith(helper, sow, "defend", wolf, 6))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aMuskOxCalfStandsWithItsCow(GameTestHelper helper) {
		floor(helper);
		Grazer cow = grown(helper, Species.MUSK_OX, 9.5);
		cow.manual();
		Grazer calf = young(helper, Species.MUSK_OX, 12.5);
		wolf(helper);
		Set<String> did = watch(helper, calf);
		helper.succeedWhen(() -> helper.assertTrue(did.containsAll(STANDS), "the calf only did " + did));
	}

	/** Another calf is no group to stand with. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void muskOxCalvesAloneDoNotStand(GameTestHelper helper) {
		floor(helper);
		Grazer calf = young(helper, Species.MUSK_OX, 12.5);
		Grazer other = young(helper, Species.MUSK_OX, 9.5);
		wolf(helper);
		Set<String> did = watch(helper, calf);
		Set<String> others = watch(helper, other);
		helper.runAfterDelay(WATCHED, () -> {
			neverStood(helper, calf, did);
			neverStood(helper, other, others);
			helper.succeed();
		});
	}

	/** A swimmer ashore. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aWalrusCalfDoesNotWarn(GameTestHelper helper) {
		floor(helper);
		Grazer calf = young(helper, Species.WALRUS, 12.5);
		wolf(helper);
		Set<String> did = watch(helper, calf);
		helper.runAfterDelay(WATCHED, () -> {
			neverStood(helper, calf, did);
			helper.assertTrue(did.contains("alert"), "did not see the wolf: " + did);
			helper.succeed();
		});
	}

	/** Its plan says nothing of a cub's defence, so it has none; far from a den it does not run either. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBadgerCubDoesNotStandItsGround(GameTestHelper helper) {
		bittenAlone(helper, Species.BADGER, 5);
	}

	/** One in the crowns, whose mother is gone; a grown one strikes at what is that near. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aYoungSlothDoesNotStrikeBack(GameTestHelper helper) {
		bittenAlone(helper, Species.BROWN_THROATED_SLOTH, 1.5);
	}

	/** Its plan gives it the spray of the grown. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aSkunkKitWarnsAndSprays(GameTestHelper helper) {
		floor(helper);
		Grazer kit = young(helper, Species.STRIPED_SKUNK, 12.5);
		wolf(helper);
		Set<String> did = watch(helper, kit);
		helper.succeedWhen(() -> helper.assertTrue(did.containsAll(Set.of("warn", "spray")), "the kit only did " + did));
	}

	private static void bittenAlone(GameTestHelper helper, EntityType<Grazer> type, double blocks) {
		floor(helper);
		Grazer young = young(helper, type, 12.5);
		Mob wolf = wolf(helper);
		wolf.snapTo(young.position().add(0, 0, -blocks));
		Set<String> did = watch(helper, young);
		helper.runAfterDelay(WATCHED / 2, () -> bite(helper, wolf, young));
		helper.runAfterDelay(WATCHED, () -> {
			neverStood(helper, young, did);
			helper.succeed();
		});
	}

	private static void neverStood(GameTestHelper helper, Grazer young, Set<String> did) {
		helper.assertTrue(did.stream().noneMatch(STANDS::contains), "the young " + young.name() + " did " + did);
	}

	/** All it does from now on. */
	private static Set<String> watch(GameTestHelper helper, Grazer mob) {
		Set<String> did = new TreeSet<>();
		helper.onEachTick(() -> did.add(mob.behaviour()));
		return did;
	}

	private static void bite(GameTestHelper helper, Mob wolf, Grazer mob) {
		mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(wolf), 1);
	}

	/** Puts the wolf that far from the animal, wherever that has gone, and expects this of it. */
	private static void doesWith(GameTestHelper helper, Grazer mob, String behaviour, Mob wolf, double blocks) {
		wolf.snapTo(mob.position().add(0, 0, -blocks));
		helper.assertTrue(mob.behaviour().equals(behaviour), mob.behaviour() + ", " + mob.reason());
	}

	/** Stands still five blocks before them and cannot be hurt. */
	private static Mob wolf(GameTestHelper helper) {
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, 2, 8.5));
		wolf.setPermanentlyInvulnerable(true);
		return wolf;
	}

	private static Grazer grown(GameTestHelper helper, EntityType<Grazer> type, double x) {
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(x, 2, 13.5));
		mob.automatic("morning");
		return mob;
	}

	private static Grazer young(GameTestHelper helper, EntityType<Grazer> type, double x) {
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(x, 2, 13.5));
		mob.setForm(AnimatedMob.YOUNG);
		mob.automatic("morning");
		return mob;
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
	}
}
