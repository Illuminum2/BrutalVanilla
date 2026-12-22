package brutalvanilla.lab.test;

import brutalvanilla.anim.ActionState;
import brutalvanilla.anim.AnimFrame;
import brutalvanilla.anim.Clip;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What an animal's player shows it moving in, on land, in the water and off the ground (#385). */
public final class MovingGaitGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final Vec3 LAND = new Vec3(4.5, 3, 12.5), WATER = new Vec3(15.5, 2, 12.5);

	@GameTest(structure = PAD, padding = 32)
	public void swimmersSwimInTheWaterAndWalkOnLand(GameTestHelper helper) {
		changes(helper, Species.CROCODILE, 6.2F, "run", "swim");
	}

	/** By a {@code cross_water}, not a swimmer's routine. */
	@GameTest(structure = PAD, padding = 32)
	public void aGroundAnimalSwimsInTheWater(GameTestHelper helper) {
		changes(helper, Species.TIGER, 1.7F, "walk", "swim");
	}

	/** It is still a walker by its own rig in water: its plan gives it no swim. */
	@GameTest(structure = PAD, padding = 32)
	public void oneWithoutASwimKeepsItsGroundGaits(GameTestHelper helper) {
		changes(helper, Species.GREY_WOLF, 1.0F, "walk", "walk");
	}

	@GameTest(structure = PAD, padding = 32)
	public void birdsFlyOffTheGround(GameTestHelper helper) {
		aloft(helper, Species.GOLDEN_EAGLE, 7.0F, "fly");
		aloft(helper, Species.GOLDEN_EAGLE, 8.2F, "glide");
		aloft(helper, Species.PARROT, 9, "fly");
		aloft(helper, Species.COMMON_PIPISTRELLE, 6, "fly");
		helper.succeed();
	}

	@GameTest(structure = PAD, padding = 32)
	public void aSquirrelClimbsOffTheGround(GameTestHelper helper) {
		aloft(helper, Species.RED_SQUIRREL, 1, "climb");
		helper.succeed();
	}

	/** Low on breath it comes straight up: its swim plays although it does not get anywhere across. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void theOrcaSwimsStraightUp(GameTestHelper helper) {
		for (int x = 5; x <= 19; x++) {
			for (int z = 5; z <= 19; z++) {
				for (int y = 1; y <= 5; y++) {
					helper.setBlock(x, y, z, Blocks.WATER);
				}
			}
		}
		LabAnimal orca = helper.spawn(Species.ORCA, new Vec3(12.5, 1, 12.5));
		orca.automatic("morning");
		orca.setAirSupply(orca.getMaxAirSupply() / 10);
		double[] rose = {0};
		float[] speed = {0};
		helper.onEachTick(() -> {
			// The client's call, each tick: the server plays no gait.
			orca.calculateEntityAnimation(false);
			Vec3 step = orca.position().subtract(orca.oldPosition());
			if (orca.reason().equals("low on breath") && step.y > 0.05 && step.horizontalDistance() < 0.01) {
				rose[0] += step.y;
				speed[0] = Math.max(speed[0], orca.walkSpeed(1));
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(rose[0] > 1, "did not come straight up: " + rose[0] + ", " + orca.reason());
			helper.assertTrue(speed[0] > 1, "came up stiff, at a gait speed of " + speed[0]);
		});
	}

	private static void changes(GameTestHelper helper, EntityType<Grazer> type, float speed, String onLand,
			String inWater) {
		for (int x = 11; x <= 20; x++) {
			for (int z = 8; z <= 17; z++) {
				for (int y = 1; y <= 2; y++) {
					helper.setBlock(x, y, z, Blocks.WATER);
				}
			}
		}
		LabAnimal animal = helper.spawn(type, LAND);
		animal.manual();
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					helper.assertTrue(!animal.isInWater(), "spawned in water");
					shows(helper, animal, speed, onLand);
					animal.snapTo(helper.absoluteVec(WATER));
				})
				.thenExecuteAfter(5, () -> {
					helper.assertTrue(animal.isInWater(), "not in water");
					shows(helper, animal, speed, inWater);
					animal.snapTo(helper.absoluteVec(LAND));
				})
				.thenExecuteAfter(5, () -> shows(helper, animal, speed, onLand))
				.thenSucceed();
	}

	private static void aloft(GameTestHelper helper, EntityType<Grazer> type, float speed, String gait) {
		LabAnimal animal = helper.spawn(type, LAND);
		animal.manual();
		helper.assertTrue(!shown(animal, speed).equals(gait), animal.getType() + " moves in its " + gait + " on the ground");
		animal.setNoGravity(true);
		shows(helper, animal, speed, gait);
		animal.discard();
	}

	private static void shows(GameTestHelper helper, LabAnimal animal, float speed, String gait) {
		String shown = shown(animal, speed);
		helper.assertTrue(shown.equals(gait), animal.getType() + " moves in its " + shown + ", not its " + gait);
	}

	/** The clip its player gives full weight at this speed, by the calls its renderer makes. */
	private static String shown(LabAnimal animal, float speed) {
		AnimFrame frame = new AnimFrame(256);
		double now = animal.tickCount;
		animal.animPlayer().update(now, true, ActionState.NONE, now * speed, speed, 0, frame);
		animal.animPlayer().update(now + 0.5, true, ActionState.NONE, (now + 0.5) * speed, speed, 0, frame);
		return animal.rig().clips().stream()
				.filter(c -> c.play() == Clip.Play.GAIT && frame.weightOf(animal.rig().indexOf(c)) == 1)
				.map(Clip::name).findFirst().orElse("nothing");
	}
}
