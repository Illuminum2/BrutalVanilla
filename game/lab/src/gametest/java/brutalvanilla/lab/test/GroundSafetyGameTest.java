package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundMovement;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundProbes;
import brutalvanilla.kit.GroundProgress;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.RedSquirrelPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Use actual server sight, navigation, support and ordinary save data. */
public final class GroundSafetyGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final Vec3 CENTRE = new Vec3(12.5, 2, 12.5);

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x <= 24; x++) {
			for (int z = 0; z <= 24; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	private static GroundRoutine routine(LabAnimal mob) {
		mob.manual();
		GroundPlan real = RedSquirrelPlan.PLAN;
		var walk = real.wander().withMovement(new GroundMovement(null));
		var plan = new GroundPlan(walk, real.feeds(), real.rest(), null, real.threats(), null).with(real.climb());
		var routine = new GroundRoutine(plan, mob, GroundSite.GRASS, 1);
		routine.drives(0.1, 0.1, false);
		return routine;
	}

	@GameTest(structure = PAD, maxTicks = 160, padding = 32)
	public void unseenBlowHasNoDirection(GameTestHelper helper) {
		floor(helper);
		for (int z = 0; z <= 24; z++) {
			for (int y = 2; y <= 5; y++) {
				helper.setBlock(14, y, z, Blocks.STONE);
			}
		}
		var actor = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, CENTRE);
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(5, 0, 0));
		GroundRoutine routine = routine(actor);
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick == 6) {
				helper.assertTrue(actor.hurtServer(helper.getLevel(), actor.damageSources().mobAttack(wolf), 0.25F),
						"the attack did not land");
			}
			if (tick == 40) {
				for (int z = 0; z <= 24; z++) {
					for (int y = 2; y <= 5; y++) {
						helper.setBlock(14, y, z, Blocks.AIR);
					}
				}
			}
			routine.tick(LabAnimal.DAY);
			if (tick < 40 && routine.progress() != null) {
				helper.assertTrue(actor.flight() == null && actor.earTargetId() != wolf.getId(),
						"found a hidden danger " + routine.progress());
			}
			if (tick >= 40 && actor.flight() != null) {
				helper.succeed();
			}
		});
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 32)
	public void refusesUnloadedColumns(GameTestHelper helper) {
		var animal = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, CENTRE);
		var routine = routine(animal);
		BlockPos at = animal.blockPosition().offset(8192, 0, 8192);
		var chunks = helper.getLevel().getChunkSource();
		helper.assertTrue(chunks.getChunkNow(at.getX() >> 4, at.getZ() >> 4) == null, "far column already loaded");
		if (routine.progress() != null) {
			helper.assertTrue(GroundProbes.refuses(animal, RedSquirrelPlan.PLAN.feed(), at), "accepted unloaded terrain");
		}
		helper.runAtTickTime(10, () -> {
			helper.assertTrue(chunks.getChunkNow(at.getX() >> 4, at.getZ() >> 4) == null, "loaded terrain to search it");
			helper.succeed();
		});
	}

	@GameTest(structure = PAD, maxTicks = 80, padding = 32)
	public void reloadOnBarkUsesTheYoungBodyBeforeTheFirstTick(GameTestHelper helper) {
		floor(helper);
		for (int y = 2; y <= 8; y++) {
			helper.setBlock(13, y, 12, Blocks.OAK_LOG);
		}
		var kit = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, CENTRE);
		kit.setForm(LabAnimal.YOUNG);
		kit.asInGame();
		kit.automatic("live");
		helper.runAtTickTime(5, () -> {
			float width = kit.getBbWidth();
			float health = kit.getHealth();
			// Its side touches the trunk. An adult eye probe would overlap the log by 0.0015 blocks.
			kit.snapTo(helper.absoluteVec(new Vec3(13 - width / 2, 5.175, 12.5)));
			kit.setDeltaMovement(Vec3.ZERO);
			kit.setNoGravity(true);
			helper.assertTrue(width < 0.4 && !kit.isInWall(), "invalid young body before saving, width " + width);
			var copy = NeedsGameTest.reload(helper, kit);
			copy.automatic("live");
			helper.assertTrue(copy.getHealth() == health && copy.isYoung(), "changed health or form during load");
			boolean active = copy.progress() != null;
			if (active) {
				helper.assertTrue(width == copy.getBbWidth() && !copy.isInWall(), "wrong body on load, width " + copy.getBbWidth());
			}
			helper.runAtTickTime(8, () -> {
				if (active) {
					helper.assertTrue(copy.getHealth() == health, "hurt by the trunk after loading");
				}
				helper.succeed();
			});
		});
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void reloadPreservesHungerAndRechecksTheMeal(GameTestHelper helper) {
		floor(helper);
		var animal = helper.spawnWithNoFreeWill(Species.AFRICAN_BUSH_ELEPHANT, CENTRE);
		animal.automatic("day");
		LabAnimal[] loaded = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(animal.isHeld() && animal.behaviour().equals("graze"), animal.reason()))
				.thenExecute(() -> {
					double before = animal.needs().hunger();
					loaded[0] = NeedsGameTest.reload(helper, animal);
					helper.assertTrue(loaded[0].needs().hunger() == before && loaded[0].isHeld(), "lost its saved pose or hunger");
					// The pose is saved. Its old permission to eat is not.
					for (int x = 0; x <= 24; x++) {
						for (int z = 0; z <= 24; z++) {
							helper.setBlock(x, 1, z, Blocks.DIRT);
						}
					}
					loaded[0].automatic("live");
					var fresh = loaded[0].progress();
					helper.assertTrue(fresh == null || fresh.outcome() == GroundProgress.Outcome.NONE, "restored a transient result");
				})
				.thenExecuteAfter(20, () -> {
					helper.assertTrue(!loaded[0].isHeld() && loaded[0].needs().hunger() > 0.3, "credited a missing bite");
					floor(helper);
				})
				.thenWaitUntil(() -> helper.assertTrue(loaded[0].isHeld() && loaded[0].behaviour().equals("graze"),
						"no fresh meal after reload"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 460, padding = 32)
	public void trappedSleeperWaitsForRoomToWarn(GameTestHelper helper) {
		trapped(helper, false);
	}

	@GameTest(structure = PAD, maxTicks = 460, padding = 32)
	public void trappedSleeperReloadsWithoutPlayingAnAction(GameTestHelper helper) {
		trapped(helper, true);
	}

	private static void trapped(GameTestHelper helper, boolean reload) {
		floor(helper);
		var first = helper.spawnWithNoFreeWill(Species.AFRICAN_BUSH_ELEPHANT, CENTRE);
		first.asInGame();
		first.automatic("night", 193079);
		helper.onEachTick(new Runnable() {
			LabAnimal animal = first;
			float health;
			long slept = -1;
			boolean woke;
			boolean waited;

			@Override
			public void run() {
				long tick = helper.getTick();
				if (slept == -1) {
					if (animal.isHeld() && animal.getBbHeight() < 2) {
						slept = tick;
						health = animal.getHealth();
						helper.assertFalse(NeedsGameTest.save(helper, animal).contains("LowRest"), "duplicated the held pose");
					}
					return;
				}
				long elapsed = tick - slept;
				if (elapsed == 15 || elapsed == 160) {
					for (int x = 9; x <= 15; x++) {
						for (int z = 9; z <= 15; z++) {
							helper.setBlock(x, 4, z, elapsed == 15 ? Blocks.STONE : Blocks.AIR);
						}
					}
				}
				if (elapsed == 30) {
					helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(0, 0, 4));
				}
				if (elapsed <= 30) {
					return;
				}
				var action = animal.action();
				var now = animal.progress();
				woke |= !animal.isHeld();
				if (reload && (elapsed == 110 || elapsed == 130)) {
					checkProof(helper, animal, now != null);
					if (now != null) {
						float low = animal.getBbHeight();
						animal = NeedsGameTest.reload(helper, animal);
						helper.assertTrue(animal.action() == null && !animal.isInWall() && animal.getBbHeight() == low,
								"restored an action or the wrong body");
						animal.automatic("live", 193079);
					}
				}
				if (elapsed < 160) {
					if (now != null) {
						helper.assertTrue(animal.getHealth() == health && !animal.isInWall(), "hurt by the roof");
						helper.assertTrue(action == null || action.name().equals("sleep"), "rose into the roof " + now);
						waited |= now.phase() == GroundProgress.Phase.RECOVERY && now.outcome() == GroundProgress.Outcome.BLOCKED;
					}
				} else if (now == null) {
					helper.assertTrue(woke, "did not wake to the wolf");
					helper.succeed();
				} else if (action != null && action.name().equals("warn") && animal.getBbHeight() > 2) {
					helper.assertTrue(woke && waited, "no blocked recovery before standing " + now);
					helper.assertFalse(NeedsGameTest.save(helper, animal).contains("LowRest"), "saved a stale pose");
					helper.succeed();
				}
			}
		});
	}

	private static void checkProof(GameTestHelper helper, LabAnimal animal, boolean active) {
		CompoundTag saved = NeedsGameTest.save(helper, animal);
		helper.assertTrue(saved.contains("LowRest") == active, "wrong saved pose");
		saved.remove("HeldAction");
		if (!active) {
			// A save made under the trial can still be opened with the switch off.
			var proof = new CompoundTag();
			proof.putString("Type", EntityType.getKey(animal.getType()).toString());
			proof.putString("Form", animal.form());
			proof.putString("Clip", "sleep");
			proof.putFloat("Height", animal.shape().holdHeight("sleep"));
			proof.putFloat("Standing", animal.shape().height());
			saved.put("LowRest", proof);
			helper.assertTrue(NeedsGameTest.load(helper, animal, saved).getBbHeight() > 2, "read the trial pose with the switch off");
		}
		for (String key : new String[] {"absent", "bad", "Type", "Form", "Clip", "Height", "Standing"}) {
			var altered = saved.copy();
			var proof = altered.getCompoundOrEmpty("LowRest");
			switch (key) {
				case "absent" -> altered.remove("LowRest");
				case "bad" -> altered.putString("LowRest", "sleep");
				case "Height", "Standing" -> proof.putFloat(key, 0.1F);
				default -> proof.putString(key, "strike");
			}
			var copy = NeedsGameTest.load(helper, animal, altered);
			helper.assertTrue(copy.getBbHeight() > 2 && copy.action() == null, "accepted invalid " + key);
		}
	}
}
