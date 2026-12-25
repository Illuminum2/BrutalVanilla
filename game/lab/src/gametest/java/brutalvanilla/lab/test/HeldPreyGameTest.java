package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * A sabre-toothed tiger on its own plan comes at a musk ox from behind. Once its leap hit and it holds the ox, a blow by
 * the ox does not make it let go; one by another, or one that leaves it badly hurt, does. The oxen do nothing
 * by themselves, so that every blow is the test's, and no blow knocks the cat off: that would end its grip as well.
 */
public final class HeldPreyGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20;
	private static final int LONGEST = 60 * SECOND;
	/** Ticks after the leap in which it is watched: well within the 5 s of its grip. */
	private static final int HELD = 2 * SECOND, LETS_GO = SECOND / 2;
	/** Ticks after the leap in which the blow comes: that knocked the two apart, and it is at the ox again. */
	private static final int ANSWERS = SECOND / 2;
	private static final float MANY = 400, BLOW = 1, BADLY = 0.2F;

	@GameTest(structure = PAD, maxTicks = LONGEST, padding = 48)
	public void holdsOnUnderItsPreysBlow(GameTestHelper helper) {
		var scene = new Scene(helper, s -> strikes(s.cat, s.ox));
		helper.succeedWhen(() -> {
			helper.assertTrue(scene.since > HELD, "not held yet: " + scene.trace);
			helper.assertTrue(scene.left < 0, "let go after " + scene.left + ": " + scene.trace);
		});
	}

	@GameTest(structure = PAD, maxTicks = LONGEST, padding = 48)
	public void letsGoWhenAnotherStrikesIt(GameTestHelper helper) {
		letsGo(helper, new Scene(helper, s -> strikes(s.cat, s.other)));
	}

	@GameTest(structure = PAD, maxTicks = LONGEST, padding = 48)
	public void letsGoOnceBadlyHurt(GameTestHelper helper) {
		letsGo(helper, new Scene(helper, s -> {
			s.cat.setHealth(BADLY * s.cat.getMaxHealth());
			strikes(s.cat, s.ox);
		}));
	}

	private static void letsGo(GameTestHelper helper, Scene scene) {
		helper.succeedWhen(() -> {
			helper.assertTrue(scene.left >= 0, "holds on: " + scene.trace);
			if (scene.left > LETS_GO) {
				helper.fail("let go only after " + scene.left + ": " + scene.trace);
			}
		});
	}

	private static void strikes(Grazer cat, LivingEntity by) {
		cat.hurtServer((ServerLevel) cat.level(), cat.damageSources().mobAttack(by), BLOW);
	}

	private static final class Scene {
		private final Grazer cat;
		private final Grazer ox;
		private final Grazer other;
		private final Consumer<Scene> blow;
		private final List<String> trace = new ArrayList<>();
		private String last = "";
		/** Ticks since the blow, and how many of them its hunt went on; -1 before. */
		private int since = -1;
		private int left = -1;
		private int landed;

		Scene(GameTestHelper helper, Consumer<Scene> blow) {
			this.blow = blow;
			Walls.open(helper);
			ox = still(helper, Species.MUSK_OX, new Vec3(12.5, 2, 12.5));
			other = still(helper, Species.MUSK_OX, new Vec3(12.5, 2, 22.5));
			cat = spawn(helper, Species.SABRE_TOOTHED_TIGER, new Vec3(12.5, 2, 4.5));
			cat.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
			cat.automatic("day");
			cat.drives(0.95, 0, false);
			helper.onEachTick(this::tick);
		}

		private void tick() {
			String now = cat.behaviour() + ": " + cat.reason();
			if (!now.equals(last)) {
				trace.add(cat.tickCount + " " + now);
				last = now;
			}
			if (since >= 0) {
				since++;
				if (left < 0 && !cat.behaviour().equals("hunt")) {
					left = since;
				}
			} else if (ox.getLastHurtByMob() == cat && cat.behaviour().equals("hunt") && ++landed == ANSWERS) {
				since = 0;
				blow.accept(this);
			}
		}

		/** It looks along z, away from the cat. */
		private static Grazer still(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
			Grazer ox = spawn(helper, type, at);
			ox.manual();
			ox.setYRot(0);
			ox.setYHeadRot(0);
			ox.setYBodyRot(0);
			return ox;
		}

		private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
			Grazer mob = helper.spawnWithNoFreeWill(type, at);
			CombatStats.apply(mob);
			mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(MANY);
			mob.setHealth(MANY);
			return mob;
		}
	}
}
