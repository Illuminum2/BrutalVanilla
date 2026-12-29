package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.GroundTime;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.AddaxPlan;
import brutalvanilla.lab.gen.AfricanBushElephantPlan;
import brutalvanilla.lab.gen.AlpineChamoisPlan;
import brutalvanilla.lab.gen.AlpineIbexPlan;
import brutalvanilla.lab.gen.AlpineMarmotPlan;
import brutalvanilla.lab.gen.BadgerPlan;
import brutalvanilla.lab.gen.BearPlan;
import brutalvanilla.lab.gen.BisonPlan;
import brutalvanilla.lab.gen.CapybaraPlan;
import brutalvanilla.lab.gen.CattlePlan;
import brutalvanilla.lab.gen.ChickenPlan;
import brutalvanilla.lab.gen.CommonFrogPlan;
import brutalvanilla.lab.gen.CommonHippopotamusPlan;
import brutalvanilla.lab.gen.CommonOstrichPlan;
import brutalvanilla.lab.gen.DomesticCatPlan;
import brutalvanilla.lab.gen.DomesticSheepPlan;
import brutalvanilla.lab.gen.DonkeyPlan;
import brutalvanilla.lab.gen.DromedaryPlan;
import brutalvanilla.lab.gen.EurasianLynxPlan;
import brutalvanilla.lab.gen.EuropeanHerringGullPlan;
import brutalvanilla.lab.gen.EuropeanRabbitPlan;
import brutalvanilla.lab.gen.FennecFoxPlan;
import brutalvanilla.lab.gen.GoblinPlan;
import brutalvanilla.lab.gen.GreyWolfPlan;
import brutalvanilla.lab.gen.HeronPlan;
import brutalvanilla.lab.gen.HorsePlan;
import brutalvanilla.lab.gen.LionPlan;
import brutalvanilla.lab.gen.MoosePlan;
import brutalvanilla.lab.gen.MuskOxPlan;
import brutalvanilla.lab.gen.OcelotPlan;
import brutalvanilla.lab.gen.ParrotPlan;
import brutalvanilla.lab.gen.PlainsZebraPlan;
import brutalvanilla.lab.gen.PolarBearPlan;
import brutalvanilla.lab.gen.RedDeerPlan;
import brutalvanilla.lab.gen.RedSquirrelPlan;
import brutalvanilla.lab.gen.ReindeerPlan;
import brutalvanilla.lab.gen.ReticulatedGiraffePlan;
import brutalvanilla.lab.gen.SabreToothedTigerPlan;
import brutalvanilla.lab.gen.SaigaAntelopePlan;
import brutalvanilla.lab.gen.SandCatPlan;
import brutalvanilla.lab.gen.SpottedHyenaPlan;
import brutalvanilla.lab.gen.StripedSkunkPlan;
import brutalvanilla.lab.gen.ThreeBandedArmadilloPlan;
import brutalvanilla.lab.gen.TigerPlan;
import brutalvanilla.lab.gen.WesternCapercailliePlan;
import brutalvanilla.lab.gen.WhiteRhinocerosPlan;
import brutalvanilla.lab.gen.WildBoarPlan;
import brutalvanilla.lab.gen.WoollyRhinocerosPlan;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The ground species eat, stroll, sleep and flee on a hillside among trees as they do on flat ground (#385). The
 * Eurasian beaver is left out: bitten, it was at times back at rest less than six blocks away. Its refuge is water,
 * which this hill has none of.
 */
public final class HillGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	/** The four stages one after the other, most of it the pauses between strolls. */
	private static final int MAX_TICKS = 4000;
	/** Blocks from one step of the hill to the next. */
	private static final int STEP = 3;
	private static final Vec3 START = new Vec3(13.5, surface(13) + 1, 12.5);
	/** The ground its food grows on, two steps above where it starts, and that of its rest place, two below. */
	private static final Block FOOD = Blocks.MOSS_BLOCK, PLACE = Blocks.PODZOL;

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void addax(GameTestHelper helper) {
		live(helper, Species.ADDAX, AddaxPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void africanBushElephant(GameTestHelper helper) {
		live(helper, Species.AFRICAN_BUSH_ELEPHANT, AfricanBushElephantPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void alpineChamois(GameTestHelper helper) {
		live(helper, Species.ALPINE_CHAMOIS, AlpineChamoisPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void alpineIbex(GameTestHelper helper) {
		live(helper, Species.ALPINE_IBEX, AlpineIbexPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void alpineMarmot(GameTestHelper helper) {
		live(helper, Species.ALPINE_MARMOT, AlpineMarmotPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void badger(GameTestHelper helper) {
		live(helper, Species.BADGER, BadgerPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void bear(GameTestHelper helper) {
		live(helper, Species.BEAR, BearPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void bison(GameTestHelper helper) {
		live(helper, LabMod.BISON, BisonPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void capybara(GameTestHelper helper) {
		live(helper, Species.CAPYBARA, CapybaraPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void cattle(GameTestHelper helper) {
		live(helper, Species.CATTLE, CattlePlan.PLAN);
	}

	/** Slow, it takes 40 seconds across the hill to its roost. */
	@GameTest(structure = PAD, maxTicks = MAX_TICKS + 1000, padding = 32)
	public void chicken(GameTestHelper helper) {
		live(helper, Species.CHICKEN, ChickenPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void commonFrog(GameTestHelper helper) {
		live(helper, Species.COMMON_FROG, CommonFrogPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void commonHippopotamus(GameTestHelper helper) {
		live(helper, Species.COMMON_HIPPOPOTAMUS, CommonHippopotamusPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void commonOstrich(GameTestHelper helper) {
		live(helper, Species.COMMON_OSTRICH, CommonOstrichPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void domesticCat(GameTestHelper helper) {
		live(helper, Species.DOMESTIC_CAT, DomesticCatPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void domesticSheep(GameTestHelper helper) {
		live(helper, Species.DOMESTIC_SHEEP, DomesticSheepPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void donkey(GameTestHelper helper) {
		live(helper, Species.DONKEY, DonkeyPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void dromedary(GameTestHelper helper) {
		live(helper, Species.DROMEDARY, DromedaryPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void eurasianLynx(GameTestHelper helper) {
		live(helper, Species.EURASIAN_LYNX, EurasianLynxPlan.PLAN);
	}

	/** It patrols first, and lands after it under the pad's ceiling, as under a glass roof. */
	@GameTest(structure = PAD, maxTicks = 2 * MAX_TICKS, padding = 32)
	public void europeanHerringGull(GameTestHelper helper) {
		live(helper, Species.EUROPEAN_HERRING_GULL, EuropeanHerringGullPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void europeanRabbit(GameTestHelper helper) {
		live(helper, Species.EUROPEAN_RABBIT, EuropeanRabbitPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void fennecFox(GameTestHelper helper) {
		live(helper, Species.FENNEC_FOX, FennecFoxPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void goblin(GameTestHelper helper) {
		live(helper, Species.GOBLIN, GoblinPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void greyWolf(GameTestHelper helper) {
		live(helper, Species.GREY_WOLF, GreyWolfPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void heron(GameTestHelper helper) {
		live(helper, Species.HERON, HeronPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void horse(GameTestHelper helper) {
		live(helper, Species.HORSE, HorsePlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void lion(GameTestHelper helper) {
		live(helper, Species.LION, LionPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void moose(GameTestHelper helper) {
		live(helper, Species.MOOSE, MoosePlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void muskOx(GameTestHelper helper) {
		live(helper, Species.MUSK_OX, MuskOxPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void ocelot(GameTestHelper helper) {
		live(helper, Species.OCELOT, OcelotPlan.PLAN);
	}

	/** It flies from tree to tree between its strolls, and its roost is a flight away. */
	@GameTest(structure = PAD, maxTicks = 2 * MAX_TICKS, padding = 32)
	public void parrot(GameTestHelper helper) {
		live(helper, Species.PARROT, ParrotPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void plainsZebra(GameTestHelper helper) {
		live(helper, Species.PLAINS_ZEBRA, PlainsZebraPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void polarBear(GameTestHelper helper) {
		live(helper, Species.POLAR_BEAR, PolarBearPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void redDeer(GameTestHelper helper) {
		live(helper, Species.RED_DEER, RedDeerPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void redSquirrel(GameTestHelper helper) {
		live(helper, Species.RED_SQUIRREL, RedSquirrelPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void reindeer(GameTestHelper helper) {
		live(helper, Species.REINDEER, ReindeerPlan.PLAN);
	}

	/** Under the open sky: the ceiling of the pad is too low for it at the top of the hill. */
	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32, skyAccess = true)
	public void reticulatedGiraffe(GameTestHelper helper) {
		live(helper, Species.RETICULATED_GIRAFFE, ReticulatedGiraffePlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void sabreToothedTiger(GameTestHelper helper) {
		live(helper, Species.SABRE_TOOTHED_TIGER, SabreToothedTigerPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void saigaAntelope(GameTestHelper helper) {
		live(helper, Species.SAIGA_ANTELOPE, SaigaAntelopePlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void sandCat(GameTestHelper helper) {
		live(helper, Species.SAND_CAT, SandCatPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void spottedHyena(GameTestHelper helper) {
		live(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void stripedSkunk(GameTestHelper helper) {
		live(helper, Species.STRIPED_SKUNK, StripedSkunkPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void threeBandedArmadillo(GameTestHelper helper) {
		live(helper, Species.THREE_BANDED_ARMADILLO, ThreeBandedArmadilloPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void tiger(GameTestHelper helper) {
		live(helper, Species.TIGER, TigerPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void westernCapercaillie(GameTestHelper helper) {
		live(helper, Species.WESTERN_CAPERCAILLIE, WesternCapercailliePlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void whiteRhinoceros(GameTestHelper helper) {
		live(helper, Species.WHITE_RHINOCEROS, WhiteRhinocerosPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void wildBoar(GameTestHelper helper) {
		live(helper, Species.WILD_BOAR, WildBoarPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = MAX_TICKS, padding = 32)
	public void woollyRhinoceros(GameTestHelper helper) {
		live(helper, Species.WOOLLY_RHINOCEROS, WoollyRhinocerosPlan.PLAN);
	}

	/**
	 * With two foods to look for and neither there, its search takes the longest: it strolls meanwhile, and stands for it
	 * no longer than a second.
	 */
	@GameTest(structure = PAD, maxTicks = 1700, padding = 32)
	public void aReindeerLooksForFoodOnItsFeet(GameTestHelper helper) {
		hill(helper);
		LabAnimal mob = helper.spawnWithNoFreeWill(Species.REINDEER, START);
		mob.manual();
		GroundRoutine routine = new GroundRoutine(ReindeerPlan.PLAN, mob, new Bare(), 1);
		routine.seasons(place -> GroundSeason.Season.WINTER);
		int[] looked = {0}, stood = {0}, longest = {0};
		Vec3[] last = {mob.position()};
		helper.onEachTick(() -> {
			if (mob.tickCount % 200 == 1) {
				routine.drives(0.9, 0, false);    // not each tick: it thinks at once then
			}
			routine.tick(6000);
			boolean looks = routine.reason().startsWith("hungry, looks for");
			looked[0] += looks ? 1 : 0;
			stood[0] = looks && mob.position().distanceTo(last[0]) < 0.005 ? stood[0] + 1 : 0;
			longest[0] = Math.max(longest[0], stood[0]);
			last[0] = mob.position();
		});
		helper.runAfterDelay(1600, () -> {
			System.out.printf("COST reindeer on a hill, no food: looked for %d ticks, stood %d at most%n", looked[0],
					longest[0]);
			helper.assertTrue(looked[0] > 60, "looked for food for " + looked[0] + " ticks only: " + routine.reason());
			helper.assertTrue(longest[0] <= 20, "stood " + longest[0] + " ticks looking for food");
			helper.succeed();
		});
	}

	/** Nothing to eat anywhere. */
	private record Bare() implements GroundSite {
		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return Set.of();
		}

		@Override
		public int strollHeight() {
			return 3;
		}

		@Override
		public int searchPause() {
			return 100;
		}
	}

	/** Its plan's food grows on {@link #FOOD}, grass everywhere; its rest place is on {@link #PLACE}. */
	private record Hill(GroundPlan plan) implements GroundSite {
		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return level.getBlockState(feet.below()).is(FOOD)
					? plan.feeds().stream().map(feed -> feed.source().name()).collect(Collectors.toSet())
					: GroundSite.super.food(level, feet);
		}

		@Override
		public GroundRestPlace.Observation place(Level level, BlockPos feet) {
			GroundRestPlace at = plan.rest().at();
			return at.place() != null && level.getBlockState(feet.below()).is(PLACE)
					? new GroundRestPlace.Observation(at.place(), at.zone()) : null;
		}

		@Override
		public int strollHeight() {
			return 3;
		}

		@Override
		public int searchPause() {
			return 100;
		}
	}

	private static int surface(int x) {
		return FLOOR_Y + x / STEP;
	}

	/** Grass rising a block every {@link #STEP}, four trunks, one with a low crown, and a hollow above the middle. */
	private static void hill(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean hollow = (x == 16 || x == 17) && Math.abs(z - 12) <= 2;
				int top = surface(x) - (hollow ? 1 : 0);
				for (int y = 0; y < top; y++) {
					helper.setBlock(x, y, z, Blocks.DIRT);
				}
				boolean food = Math.abs(x - 19) <= 1 && Math.abs(z - 6) <= 1;
				boolean place = Math.abs(x - 7) <= 1 && Math.abs(z - 18) <= 1;
				helper.setBlock(x, top, z, food ? FOOD : place ? PLACE : Blocks.GRASS_BLOCK);
			}
		}
		for (BlockPos foot : List.of(new BlockPos(9, 0, 7), new BlockPos(10, 0, 16), new BlockPos(16, 0, 8),
				new BlockPos(18, 0, 17))) {
			for (int y = 1; y <= 5; y++) {
				helper.setBlock(foot.atY(surface(foot.getX()) + y), Blocks.OAK_LOG);
			}
		}
		for (int x = 8; x <= 12; x++) {
			for (int z = 14; z <= 18; z++) {
				if (x != 10 || z != 16) {
					helper.setBlock(x, surface(10) + 3, z, Blocks.OAK_LEAVES);
				}
			}
		}
	}

	private static GroundRoutine routine(GameTestHelper helper, LabAnimal mob, GroundPlan plan, long[] time) {
		mob.manual();
		GroundRoutine routine = new GroundRoutine(plan, mob, new Hill(plan), 1);
		routine.drives(0, 0, false);
		helper.onEachTick(() -> routine.tick(time[0]));
		return routine;
	}

	/** It eats, strolls, sleeps at its place and answers a wolf that bites it, one after the other. */
	private static void live(GameTestHelper helper, EntityType<? extends LabAnimal> species, GroundPlan plan) {
		hill(helper);
		LabAnimal mob = helper.spawnWithNoFreeWill(species, START);
		long[] time = {GroundTime.DAY_TICKS / 4};
		GroundRoutine routine = routine(helper, mob, plan, time);
		Vec3[] from = {mob.position()};
		// Food it takes only in water is not on this hill, and what it takes now and then may be long in coming.
		List<GroundPlan.Feed> feeds = plan.feeds().stream()
				.filter(feed -> !feed.wades() && !feed.afloat() && feed.minutes() == 0).toList();
		helper.startSequence()
				.thenExecute(() -> {
					if (!feeds.isEmpty()) {
						time[0] = at(feeds.getFirst().when());
						routine.drives(0.9, 0, false);
					}
				})
				.thenWaitUntil(() -> helper.assertTrue(feeds.isEmpty() || feeds.stream()
						.anyMatch(feed -> feed.action().name().equals(routine.behaviour())), "does not eat: " + routine.reason()))
				.thenExecute(() -> {
					time[0] = at(plan.wander().when());
					routine.drives(0, 0, false);
					from[0] = mob.position();
				})
				.thenWaitUntil(() -> helper.assertTrue(mob.position().distanceTo(from[0]) > 4,
						"does not stroll: " + routine.reason()))
				.thenExecute(() -> {
					time[0] = at(plan.rest().time());
					routine.drives(0, 0.95, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(routine.behaviour().equals(plan.rest().action().name()),
						"does not sleep: " + routine.reason()))
				.thenExecute(() -> {
					Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF,
							helper.relativeVec(mob.position()).add(2, 1, 0));
					mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(wolf), 0.5F);
					from[0] = mob.position();
				})
				.thenWaitUntil(() -> helper.assertTrue(mob.position().distanceTo(from[0]) > 6
						|| plan.climb() != null && mob.getY() > from[0].y + 2 || standsUpTo(plan.threats(), routine),
						"does not answer the wolf: " + routine.reason()))
				.thenSucceed();
	}

	/** At its sleep time it goes to its burrow over the grass it is hungry for, and eats none of it on the way. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void itsBedComesBeforeTheFoodOnTheWay(GameTestHelper helper) {
		hill(helper);
		GroundPlan plan = AlpineMarmotPlan.PLAN;
		LabAnimal mob = helper.spawnWithNoFreeWill(Species.ALPINE_MARMOT, START);
		long[] time = {at(plan.rest().time())};
		GroundRoutine routine = routine(helper, mob, plan, time);
		routine.drives(0.9, 0.95, false);
		String eats = plan.feeds().getFirst().action().name();
		helper.onEachTick(() -> helper.assertFalse(routine.behaviour().equals(eats), "eats on its way to bed"));
		helper.succeedWhen(() -> helper.assertTrue(routine.behaviour().equals(plan.rest().action().name()),
				"does not sleep: " + routine.reason()));
	}

	/** It strikes back, or hides where it is or in its refuge. */
	private static boolean standsUpTo(GroundPlan.Threats threats, GroundRoutine routine) {
		return threats.defend() != null && routine.behaviour().equals(threats.defend().name())
				|| threats.hide() != null && routine.behaviour().equals(threats.hide().name())
				|| routine.reason().contains("hiding in");
	}

	/** A time of day in this gate, by day if that is. */
	private static long at(GroundTime.Gate gate) {
		return LongStream.of(6000, 18000, 12500, 500).filter(time -> gate.open(GroundTime.phase(time))).findFirst()
				.orElseThrow();
	}

	/**
	 * The path of an animal just below a step starts at the block its box's corner is in, and first leads to where it
	 * stands. A body exactly one or two blocks wide did not count as there, so it stayed for good.
	 */
	private static void leavesTheFootOfAStep(GameTestHelper helper, EntityType<? extends LabAnimal> species,
			GroundPlan plan, Vec3 foot) {
		hill(helper);
		LabAnimal mob = helper.spawnWithNoFreeWill(species, foot);
		GroundRoutine routine = routine(helper, mob, plan, new long[]{6000});
		Vec3 from = mob.position();
		helper.succeedWhen(() -> helper.assertTrue(mob.position().distanceTo(from) > 1,
				"still at the step: " + routine.reason()));
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void anElephantLeavesTheFootOfAStep(GameTestHelper helper) {
		leavesTheFootOfAStep(helper, Species.AFRICAN_BUSH_ELEPHANT, AfricanBushElephantPlan.PLAN, START);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void aBisonLeavesTheFootOfAStep(GameTestHelper helper) {
		leavesTheFootOfAStep(helper, LabMod.BISON, BisonPlan.PLAN, new Vec3(14, START.y, 12));
	}

	/** Its den is four blocks below it. It sets out at once, before a stroll could have led it down there. */
	@GameTest(structure = PAD, maxTicks = 60, padding = 32)
	public void aBadgerSeesItsDenDownTheSlope(GameTestHelper helper) {
		hill(helper);
		LabAnimal mob = helper.spawnWithNoFreeWill(Species.BADGER, new Vec3(18.5, surface(18) + 1, 20.5));
		GroundRoutine routine = routine(helper, mob, BadgerPlan.PLAN, new long[]{at(BadgerPlan.PLAN.rest().time())});
		routine.drives(0, 0.95, false);
		helper.succeedWhen(() -> helper.assertTrue(routine.reason().contains("going to its den"),
				"does not see its den: " + routine.reason()));
	}
}
