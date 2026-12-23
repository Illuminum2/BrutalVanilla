package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class ShoreHuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int TOP = 3, FROM = -14, TO = 38, MID = 12;
	private static final int END = 2400;

	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocCapybara0(GameTestHelper h) { run(h, Species.CROCODILE, Species.CAPYBARA, 40, 14, 25, false, 0); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocCapybara1(GameTestHelper h) { run(h, Species.CROCODILE, Species.CAPYBARA, 40, 14, 25, false, 1); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocCapybara2(GameTestHelper h) { run(h, Species.CROCODILE, Species.CAPYBARA, 40, 14, 25, false, 2); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocCapybara3(GameTestHelper h) { run(h, Species.CROCODILE, Species.CAPYBARA, 40, 14, 25, false, 3); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocCapybara4(GameTestHelper h) { run(h, Species.CROCODILE, Species.CAPYBARA, 40, 14, 25, false, 4); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocCapybara5(GameTestHelper h) { run(h, Species.CROCODILE, Species.CAPYBARA, 40, 14, 25, false, 5); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocCapybara6(GameTestHelper h) { run(h, Species.CROCODILE, Species.CAPYBARA, 40, 14, 25, false, 6); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocCapybara7(GameTestHelper h) { run(h, Species.CROCODILE, Species.CAPYBARA, 40, 14, 25, false, 7); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocOtter0(GameTestHelper h) { run(h, Species.CROCODILE, Species.EURASIAN_OTTER, 40, 14, 12, false, 0); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocOtter1(GameTestHelper h) { run(h, Species.CROCODILE, Species.EURASIAN_OTTER, 40, 14, 12, false, 1); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocOtter2(GameTestHelper h) { run(h, Species.CROCODILE, Species.EURASIAN_OTTER, 40, 14, 12, false, 2); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocOtter3(GameTestHelper h) { run(h, Species.CROCODILE, Species.EURASIAN_OTTER, 40, 14, 12, false, 3); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocOtter4(GameTestHelper h) { run(h, Species.CROCODILE, Species.EURASIAN_OTTER, 40, 14, 12, false, 4); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocOtter5(GameTestHelper h) { run(h, Species.CROCODILE, Species.EURASIAN_OTTER, 40, 14, 12, false, 5); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocOtter6(GameTestHelper h) { run(h, Species.CROCODILE, Species.EURASIAN_OTTER, 40, 14, 12, false, 6); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocOtter7(GameTestHelper h) { run(h, Species.CROCODILE, Species.EURASIAN_OTTER, 40, 14, 12, false, 7); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocSaiga0(GameTestHelper h) { run(h, Species.CROCODILE, Species.SAIGA_ANTELOPE, 40, 14, 25, false, 0); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocSaiga1(GameTestHelper h) { run(h, Species.CROCODILE, Species.SAIGA_ANTELOPE, 40, 14, 25, false, 1); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocSaiga2(GameTestHelper h) { run(h, Species.CROCODILE, Species.SAIGA_ANTELOPE, 40, 14, 25, false, 2); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocSaiga3(GameTestHelper h) { run(h, Species.CROCODILE, Species.SAIGA_ANTELOPE, 40, 14, 25, false, 3); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocSaiga4(GameTestHelper h) { run(h, Species.CROCODILE, Species.SAIGA_ANTELOPE, 40, 14, 25, false, 4); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocSaiga5(GameTestHelper h) { run(h, Species.CROCODILE, Species.SAIGA_ANTELOPE, 40, 14, 25, false, 5); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocSaiga6(GameTestHelper h) { run(h, Species.CROCODILE, Species.SAIGA_ANTELOPE, 40, 14, 25, false, 6); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void crocSaiga7(GameTestHelper h) { run(h, Species.CROCODILE, Species.SAIGA_ANTELOPE, 40, 14, 25, false, 7); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void orca0(GameTestHelper h) { run(h, Species.ORCA, Species.GREY_SEAL, 60, 14, 30, false, 0); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void orca1(GameTestHelper h) { run(h, Species.ORCA, Species.GREY_SEAL, 60, 14, 30, false, 1); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void orca2(GameTestHelper h) { run(h, Species.ORCA, Species.GREY_SEAL, 60, 14, 30, false, 2); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void orca3(GameTestHelper h) { run(h, Species.ORCA, Species.GREY_SEAL, 60, 14, 30, false, 3); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void orca4(GameTestHelper h) { run(h, Species.ORCA, Species.GREY_SEAL, 60, 14, 30, false, 4); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void orca5(GameTestHelper h) { run(h, Species.ORCA, Species.GREY_SEAL, 60, 14, 30, false, 5); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void orca6(GameTestHelper h) { run(h, Species.ORCA, Species.GREY_SEAL, 60, 14, 30, false, 6); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void orca7(GameTestHelper h) { run(h, Species.ORCA, Species.GREY_SEAL, 60, 14, 30, false, 7); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void shark0(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Species.GREY_SEAL, 50, 14, 30, false, 0); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void shark1(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Species.GREY_SEAL, 50, 14, 30, false, 1); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void shark2(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Species.GREY_SEAL, 50, 14, 30, false, 2); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void shark3(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Species.GREY_SEAL, 50, 14, 30, false, 3); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void shark4(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Species.GREY_SEAL, 50, 14, 30, false, 4); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void shark5(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Species.GREY_SEAL, 50, 14, 30, false, 5); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void shark6(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Species.GREY_SEAL, 50, 14, 30, false, 6); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void shark7(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Species.GREY_SEAL, 50, 14, 30, false, 7); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void seal0(GameTestHelper h) { run(h, Species.GREY_SEAL, Species.PLATYPUS, 30, 6, 8, false, 0); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void seal1(GameTestHelper h) { run(h, Species.GREY_SEAL, Species.PLATYPUS, 30, 6, 8, false, 1); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void seal2(GameTestHelper h) { run(h, Species.GREY_SEAL, Species.PLATYPUS, 30, 6, 8, false, 2); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void seal3(GameTestHelper h) { run(h, Species.GREY_SEAL, Species.PLATYPUS, 30, 6, 8, false, 3); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void seal4(GameTestHelper h) { run(h, Species.GREY_SEAL, Species.PLATYPUS, 30, 6, 8, false, 4); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void seal5(GameTestHelper h) { run(h, Species.GREY_SEAL, Species.PLATYPUS, 30, 6, 8, false, 5); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void seal6(GameTestHelper h) { run(h, Species.GREY_SEAL, Species.PLATYPUS, 30, 6, 8, false, 6); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void seal7(GameTestHelper h) { run(h, Species.GREY_SEAL, Species.PLATYPUS, 30, 6, 8, false, 7); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void pike0(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, Species.COMMON_FROG, 8, 4, 4, false, 0); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void pike1(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, Species.COMMON_FROG, 8, 4, 4, false, 1); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void pike2(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, Species.COMMON_FROG, 8, 4, 4, false, 2); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void pike3(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, Species.COMMON_FROG, 8, 4, 4, false, 3); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void pike4(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, Species.COMMON_FROG, 8, 4, 4, false, 4); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void pike5(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, Species.COMMON_FROG, 8, 4, 4, false, 5); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void pike6(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, Species.COMMON_FROG, 8, 4, 4, false, 6); }
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40, skyAccess = true) public void pike7(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, Species.COMMON_FROG, 8, 4, 4, false, 7); }


	/** Distance from the shore, negative in the lake. */
	private static double off(int x, int z, int seed) {
		double a = Math.atan2(z - MID, x - MID);
		return Math.hypot(x - MID, z - MID) - 13 - 2 * Math.sin(3 * a + seed) - 1.2 * Math.sin(7 * a + 2 * seed);
	}

	/** The top solid layer of this column; a stream leads out to the west. */
	private static int ground(int x, int z, int seed) {
		double d = off(x, z, seed), a = Math.atan2(z - MID, x - MID);
		if (x < MID && x > FROM + 1 && Math.abs(z - MID - 3 * Math.sin(x * 0.3)) < 1.5) {
			return Math.min(TOP - 1, d < 0 ? TOP - 1 - (int) (-d / 2) : TOP - 1);
		}
		if (Math.abs(x - 7) <= 1 && Math.abs(z - 15) <= 1) {
			return TOP + 1;
		}
		boolean east = Math.abs(a) < 0.8, north = a < -0.8 && a > -2.4;
		if (d < 0) {
			return TOP - Math.min(7, east ? 4 + (int) (-d) : 1 + (int) (-d * 0.6));
		}
		return TOP + (east ? 2 : north ? Math.min(3, 1 + (int) (d / 3)) : (int) Math.min(1, d / 6));
	}

	private static void set(GameTestHelper helper, int x, int y, int z, Block block) {
		helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, y, z)), block.defaultBlockState(), 18);
	}

	private static void run(GameTestHelper helper, EntityType<Grazer> type, EntityType<Grazer> hunted, double health, double damage, double preyHealth, boolean lands, int seed) {
		for (int x = FROM; x <= TO; x++) {
			for (int z = FROM; z <= TO; z++) {
				int top = ground(x, z, seed);
				boolean edge = x == FROM || z == FROM || x == TO || z == TO;
				for (int y = -6; y <= TOP + 8; y++) {
					set(helper, x, y, z, edge ? Blocks.BARRIER : y <= top ? y == top && top >= TOP ? Blocks.GRASS_BLOCK : Blocks.DIRT
							: y <= TOP ? Blocks.WATER : Blocks.AIR);
				}
				double d = off(x, z, seed);
				if (!edge && top >= TOP && d > 0.5 && d < 5 && Math.floorMod(x * 7 + z * 13, 17) == 0) {
					for (int y = 1; y <= 4; y++) {
						set(helper, x, top + y, z, Blocks.OAK_LOG);
					}
				} else if (top >= TOP && d > 1 && d < 6 && Math.floorMod(x * 5 + z * 11, 23) == 0) {
					set(helper, x, top + 1, z, Math.floorMod(x + z, 3) == 0 ? Blocks.CARPET.cyan() : Math.floorMod(x + z, 3) == 1
							? Blocks.CARPET.white() : Blocks.CARPET.brown());
				} else if (d < -1 && top < TOP && Math.floorMod(x * 5 + z * 3, 19) == 0) {
					set(helper, x, top, z, Blocks.SAND);
				}
			}
		}
		for (int x = FROM - 8; x <= TO + 8; x += 8) {
			for (int z = FROM - 8; z <= TO + 8; z += 8) {
				BlockPos at = helper.absolutePos(new BlockPos(x, 2, z));
				helper.getLevel().setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
			}
		}
		Grazer hunter = animal(helper, type, new Vec3(MID + 0.5, TOP - 2, MID + 0.5), health, damage);
		hunter.automatic("day");
		List<Grazer> prey = new ArrayList<>();
		String who = type.toShortString() + "/" + hunted.toShortString() + " " + seed;
		String[] was = {"", ""};
		int[] n = new int[5];
		double[] ate = {0};
		Vec3[] dead = {Vec3.ZERO};
		int[] since = {0};
		boolean[] wet = {true};
		Vec3[] still = {Vec3.ZERO};
		long[] stillFrom = {0};
		Map<String, Integer> time = new TreeMap<>();
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick > END || !hunter.isAlive()) {
				return;
			}
			for (Grazer p : prey) {
				if (!p.isRemoved() && !p.isAlive()) {
					if (p.deathTime <= 1) {
						n[0]++;
						LabMod.LOGGER.info("HUNT {} t{} dead {} by {} at {} hunter {}", who, tick, p.name(), p.getLastHurtByMob() == hunter ? "it"
								: p.getLastDamageSource() == null ? "?" : p.getLastDamageSource().getMsgId(), at(helper, p.position()), at(helper, hunter.position()));
					}
					dead[0] = p.position();
				}
			}
			prey.removeIf(p -> p.isRemoved());
			if (tick % 100 == 1 && prey.size() < 3) {
				double a = helper.getLevel().getRandom().nextDouble() * 2 * Math.PI;
				double r = lands ? 17 : 8;
				int x = (int) (MID + r * Math.cos(a)), z = (int) (MID + r * Math.sin(a));
				Grazer p = animal(helper, hunted, new Vec3(x + 0.5, lands ? TOP + 5 : TOP - 1, z + 0.5), preyHealth, 1);
				p.automatic("morning");
				prey.add(p);
			}
			String now = hunter.behaviour();
			boolean busy = now.equals("hunt") || now.equals("eat_kill") || now.equals("death_roll") || now.equals("carry") || now.equals("surface");
			// Hungry again as soon as it is done, so that one run holds several hunts.
			if (tick % 400 == 0 && !busy && hunter.needs().hunger() < 0.5) {
				hunter.automatic("day");
			}
			time.merge(now, 1, Integer::sum);
			if (now.equals("carry") && tick % 20 == 0) {
				LabMod.LOGGER.info("HUNT {} t{} CARRY at {} {} v {} hit {} ground {} moving {} nav {}", who, tick, at(helper, hunter.position()), hunter.isInWater() ? "water" : "land",
						hunter.getDeltaMovement(), hunter.horizontalCollision, hunter.onGround(), hunter.isMoving(), !hunter.getNavigation().isDone());
			}
			if (now.equals("carry") && !was[0].equals("carry")) {
				BlockPos near = brutalvanilla.kit.KillCarry.nearest(hunter.blockPosition(), 16, 2, pos -> helper.getLevel().getBlockState(pos).is(Blocks.CARPET.cyan()));
				LabMod.LOGGER.info("HUNT {} t{} BANK {}", who, tick, near == null ? null : at(helper, Vec3.atBottomCenterOf(near)));
			}
			if (hunter.isInWater() != wet[0]) {
				wet[0] = hunter.isInWater();
			}
			time.merge(wet[0] ? "(water)" : "(land)", 1, Integer::sum);
			if (hunter.position().distanceTo(still[0]) > 1 || !now.equals(was[0])) {
				if (tick - stillFrom[0] > 200 && (was[0].equals("hunt") || was[0].equals("carry") || was[0].equals("eat_kill") && !was[1].equals("eating"))) {
					LabMod.LOGGER.info("HUNT {} t{} STILL {}s {}: {} at {}", who, tick, (tick - stillFrom[0]) / 20, was[0], was[1], at(helper, still[0]));
				}
				still[0] = hunter.position();
				stillFrom[0] = tick;
			}
			if (!now.equals(was[0])) {
				if (was[0].equals("eat_kill")) {
					double d = hunter.position().distanceTo(dead[0]);
					boolean bit = hunter.needs().hunger() < ate[0] - 0.01;
					n[bit ? 1 : 2]++;
					LabMod.LOGGER.info("HUNT {} t{} {} after {}s hunger {} to {} last '{}' now {}: {} hunter {} kill {} dist {} dy {} ground {}", who, tick,
							bit ? "ATE" : "NOBITE", (tick - since[0]) / 20, ate[0], hunter.needs().hunger(), was[1], now, hunter.reason(), at(helper, hunter.position()),
							at(helper, dead[0]), d, dead[0].y - hunter.getY(), helper.getLevel().getFluidState(BlockPos.containing(dead[0])).isEmpty());
				}
				if (now.equals("eat_kill")) {
					ate[0] = hunter.needs().hunger();
					since[0] = (int) tick;
				}
				if (was[0].equals("hunt") && !now.equals("eat_kill")) {
					LabMod.LOGGER.info("HUNT {} t{} GAVEUP last '{}' now {}: {}", who, tick, was[1], now, hunter.reason());
					n[3]++;
				}
			}
			was[0] = now;
			was[1] = hunter.reason();
		});
		helper.runAfterDelay(END + 20, () -> {
			LabMod.LOGGER.info("HUNT {} SUM alive {} health {} dead prey {} ate {} nobite {} gaveup {} time {}", who, hunter.isAlive(), hunter.getHealth(), n[0], n[1], n[2], n[3], time);
			helper.succeed();
		});
	}

	private static String at(GameTestHelper helper, Vec3 pos) {
		Vec3 r = helper.relativeVec(pos);
		return String.format("%.1f %.1f %.1f", r.x, r.y, r.z);
	}

	private static Grazer animal(GameTestHelper helper, EntityType<Grazer> type, Vec3 at, double health, double damage) {
		Grazer mob = helper.spawnWithNoFreeWill(type, at);
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
		mob.setHealth(mob.getMaxHealth());
		return mob;
	}
}
