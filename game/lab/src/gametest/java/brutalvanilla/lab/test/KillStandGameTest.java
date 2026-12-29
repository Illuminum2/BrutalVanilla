package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.Carcass;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A hunter eats with its mouth at the edge of its kill, whatever their sizes and from whichever side it came. */
public final class KillStandGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 MIDDLE = new Vec3(12.5, 2.0, 12.5);
	/** Blocks its mouth may be inside the edge of the carcass and off it. */
	private static final double INSIDE = 0.45, OFF = 0.4;

	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aTigerEatsAtTheEdgeOfADeer(GameTestHelper helper) {
		eatsAtTheEdge(helper, Species.TIGER, Species.RED_DEER, 0);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aTigerEatsAtTheEdgeOfADeerFromTheSide(GameTestHelper helper) {
		eatsAtTheEdge(helper, Species.TIGER, Species.RED_DEER, 90);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aTigerEatsAtTheEdgeOfASaiga(GameTestHelper helper) {
		eatsAtTheEdge(helper, Species.TIGER, Species.SAIGA_ANTELOPE, 180);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aLynxEatsAtTheEdgeOfARabbit(GameTestHelper helper) {
		eatsAtTheEdge(helper, Species.EURASIAN_LYNX, Species.EUROPEAN_RABBIT, 45);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aLynxEatsAtTheEdgeOfASaiga(GameTestHelper helper) {
		eatsAtTheEdge(helper, Species.EURASIAN_LYNX, Species.SAIGA_ANTELOPE, 270);
	}

	/** The prey stands still in the middle and dies of the first blow; the hunter comes from this side. */
	private static void eatsAtTheEdge(GameTestHelper helper, EntityType<Grazer> type, EntityType<Grazer> preyType, int angle) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		Grazer prey = helper.spawnWithNoFreeWill(preyType, MIDDLE);
		prey.manual();
		prey.setHealth(0.1F);
		Grazer hunter = helper.spawnWithNoFreeWill(type, MIDDLE.add(new Vec3(8, 0, 0).yRot((float) Math.toRadians(angle))));
		hunter.automatic("day");
		int[] ate = {0};
		String[] stood = {"never ate"};
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = hunter.behaviour() + ": " + hunter.reason();
			if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
				trace.add("%d %.1f %s".formatted(hunter.tickCount, hunter.distanceTo(prey), now));
			}
			if (prey.isAlive()) {
				hunter.drives(0.97, 0, false);
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(hunter.behaviour().equals("eat_kill") && hunter.action() != null && hunter.phase() == Phase.HOLD,
					stood[0] + ": " + trace);
			Carcass carcass = hunter.level().getEntitiesOfClass(Carcass.class, hunter.getBoundingBox().inflate(4)).getFirst();
			double off = off(hunter, hunter.shape().mouth(hunter.action().name()), carcass, prey);
			stood[0] = "its mouth %.2f off the edge of the carcass, %.2f from middle to middle"
					.formatted(off, hunter.position().distanceTo(carcass.position()));
			helper.assertTrue(off > -INSIDE && off < OFF, stood[0]);
			helper.assertTrue(++ate[0] >= 20, "eats for " + ate[0] + " ticks");
		});
	}

	/** Blocks from its mouth on to the edge of the whole carcass that it comes to first; less than none past that edge. */
	private static double off(AnimatedMob hunter, BodyShape.Mouth mouth, Carcass carcass, AnimatedMob prey) {
		float turn = (float) Math.toRadians(carcass.getYRot());
		Vec3 from = hunter.position().subtract(carcass.position()).yRot(turn);
		Vec3 ahead = hunter.heading().yRot(turn);
		for (double way = 0; way < 4; way += 0.01) {
			Vec3 at = from.add(ahead.scale(way));
			if (Math.abs(at.x) <= prey.getBbWidth() / 2 && Math.abs(at.z) <= prey.bodyLength() / 2) {
				return way - mouth.lowAhead();
			}
		}
		return Double.POSITIVE_INFINITY;
	}
}
