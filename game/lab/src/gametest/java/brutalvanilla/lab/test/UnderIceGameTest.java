package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A land animal under ice or rock swims to where it can breathe, a hole of 4 by 4, before its breath runs out. */
public final class UnderIceGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, FROM = 2, TO = 22, TOP = 6, HOLE = 5, HOLE_TO = 8;
	/** Ticks after which one that found no air has been hurt. */
	private static final int DROWNS = 500;

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theBeaverComesOutFromUnderIce(GameTestHelper helper) {
		breathes(helper, Species.EURASIAN_BEAVER, new Vec3(14.5, 3, 13.5), Blocks.ICE);
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theFrogComesOutFromUnderIce(GameTestHelper helper) {
		breathes(helper, Species.COMMON_FROG, new Vec3(12.5, 5, 7.5), Blocks.ICE);
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theCapybaraComesOutFromUnderRock(GameTestHelper helper) {
		breathes(helper, Species.CAPYBARA, new Vec3(7.5, 2, 15.5), Blocks.STONE);
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void thePolarBearComesOutFromUnderIce(GameTestHelper helper) {
		breathes(helper, Species.POLAR_BEAR, new Vec3(14.5, 1, 6.5), Blocks.ICE);
	}

	/** By day it stays in its water, and no walk would take it out. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theHippoComesOutFromUnderIce(GameTestHelper helper) {
		breathes(helper, Species.COMMON_HIPPOPOTAMUS, new Vec3(13.5, 1, 12.5), Blocks.ICE);
	}

	/** A wall that hangs down to the last block of water stands between it and the hole. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theCapybaraDivesUnderAWallToTheHole(GameTestHelper helper) {
		pool(helper, Blocks.STONE);
		for (int y = 3; y < TOP; y++) {
			for (int z = FROM; z <= TO; z++) {
				helper.setBlock(HOLE_TO + 2, y, z, Blocks.STONE);
			}
		}
		stays(helper, Species.CAPYBARA, new Vec3(13.5, 3, 7.5));
	}

	private static void breathes(GameTestHelper helper, EntityType<Grazer> species, Vec3 at, Block lid) {
		pool(helper, lid);
		stays(helper, species, at);
	}

	/** It starts with all of its breath, and has all of it again after the time it would have drowned in. */
	private static void stays(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		LabAnimal mob = helper.spawn(species, at);
		mob.automatic("morning");
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			if (mob.tickCount % 20 == 0) {
				trace.add(helper.relativeVec(mob.position()) + " " + mob.behaviour() + " " + mob.getAirSupply());
			}
			helper.assertTrue(mob.getHealth() >= mob.getMaxHealth(), "drowns: " + trace);
		});
		helper.succeedWhen(() -> helper.assertTrue(mob.tickCount > DROWNS && !mob.isEyeInFluid(FluidTags.WATER)
				&& mob.getAirSupply() == mob.getMaxAirSupply(), "air " + mob.getAirSupply() + ": " + trace));
	}

	/** Water {@link #TOP} - 1 deep under a lid level with the banks, with the hole near one corner. */
	private static void pool(GameTestHelper helper, Block lid) {
		for (int y = 0; y <= TOP; y++) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					boolean pool = y > 0 && x >= FROM && x <= TO && z >= FROM && z <= TO;
					boolean hole = x >= HOLE && x <= HOLE_TO && z >= HOLE && z <= HOLE_TO;
					helper.setBlock(x, y, z, !pool ? Blocks.DIRT : y == TOP && !hole ? lid : Blocks.WATER);
				}
			}
		}
	}
}
