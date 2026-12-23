package brutalvanilla.kit;

import brutalvanilla.anim.ActionState;
import brutalvanilla.anim.Clip;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One animal as a mount ({@code [owner] ride}, #385). The rider's client moves it, through the game's own hooks, which
 * {@link AnimatedMob} passes on to here; so both sides are told the plan as the animal is made
 * ({@link AnimatedMob#rides}).
 */
public final class Ride {
	/**
	 * A plan's {@code ride}.
	 *
	 * @param action its {@code jump} or {@code sprint} clip, played on the rider's jump key; null without one
	 * @param tamed  it is tamed by riding it ({@code tame.by = "ride"}): a wild one goes bareback, unsteered, and throws
	 * @param refuse the clip it throws a rider with, null without one
	 * @param chest  it takes a chest ({@code carry}, {@link Pack})
	 */
	public record Plan(int seats, boolean saddle, @Nullable String action, boolean tamed, @Nullable String refuse,
			boolean chest) {
	}

	/** As the game's horses: one tick in so many settles it, and of 100 what each throw adds to its patience. */
	private static final int SETTLES = 50, PATIENCE = 5;

	/** Shares of the clip at take-off and touchdown ({@link ChangeMode}), and what it covers between them. Provisional. */
	private static final double FORWARD = 6, UP = 0.45;
	/**
	 * The seat on the back's top as a share of the box's height, the head included: of a one-seater (horse, donkey) and of
	 * a two-seater, whose humped model holds its head high (dromedary). With two, blocks before and behind the middle,
	 * clear of the hump. Provisional: read off the models, which mark no seat.
	 */
	private static final double BACK = 0.97, BACK_OF_TWO = 0.77, FIRST_AHEAD = 0.65, SECOND_BEHIND = 0.5;
	/** Blocks behind the middle of a single rider, so its legs clear the neck and mane. */
	private static final double ONE_BEHIND = 0.15;
	/** As the game's horses: slower sideways and backwards. */
	private static final double SIDEWAYS = 0.5, BACKWARDS = 0.25;

	private final AnimatedMob mob;
	private final Plan plan;
	/** Of 100, how likely the next ride tames it. */
	int patience;

	Ride(AnimatedMob mob, Plan plan) {
		this.mob = mob;
		this.plan = plan;
	}

	/** Server. */
	private boolean wild() {
		return plan.tamed() && mob.ownerId() == null;
	}

	/**
	 * Server, every tick: a wild one with a player on it takes them as its owner or throws them. Only a tame one takes a
	 * saddle, so on both sides one that can be steered is tame.
	 */
	void tames() {
		if (!wild() || !(mob.getFirstPassenger() instanceof Player player) || mob.getRandom().nextInt(SETTLES) != 0) {
			return;
		}
		if (mob.getRandom().nextInt(100) < patience) {
			mob.setOwner(player);
			((ServerLevel) mob.level()).sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY(1), mob.getZ(), 7,
					mob.getBbWidth() / 2, 0.3, mob.getBbWidth() / 2, 0);
			return;
		}
		patience = Math.min(100, patience + PATIENCE);
		mob.ejectPassengers();
		if (plan.refuse() != null) {
			mob.cut();
			mob.play(plan.refuse());
		}
	}

	private boolean ready() {
		return !plan.saddle() || mob.getItemBySlot(EquipmentSlot.SADDLE).is(Items.SADDLE);
	}

	InteractionResult interact(Player player, InteractionHand hand) {
		if (!mob.isAlive() || mob.isYoung()) {
			return InteractionResult.PASS;
		}
		ItemStack held = player.getItemInHand(hand);
		boolean server = !mob.level().isClientSide();
		if (plan.saddle() && held.is(Items.SADDLE) && !ready()) {
			if (server) {
				if (wild()) {
					return InteractionResult.FAIL;
				}
				mob.setItemSlot(EquipmentSlot.SADDLE, held.consumeAndReturn(1, player));
				// It comes back whole when the animal dies, and a saddled one does not despawn.
				mob.setGuaranteedDrop(EquipmentSlot.SADDLE);
				mob.setPersistenceRequired();
			}
			return InteractionResult.SUCCESS;
		}
		if (held.isEmpty() && hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive() && accepts(player)) {
			if (server) {
				player.startRiding(mob);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	boolean accepts(Entity passenger) {
		return passenger instanceof Player && !mob.isYoung() && (ready() || plan.tamed()) && mob.getPassengers().size() < plan.seats()
				&& mob.getPassengers().stream().allMatch(Player.class::isInstance);
	}

	@Nullable Player rider() {
		return ready() && mob.getFirstPassenger() instanceof Player player ? player : null;
	}

	private float speed(Player rider) {
		return mob.gaitSpeed(rider.isSprinting() ? "run" : "walk");
	}

	/** Nothing while a clip holds its legs, as the dash's crouch and the way up from lying. */
	Vec3 input(Player rider) {
		if (!mob.mayMoveAt(speed(rider))) {
			return Vec3.ZERO;
		}
		return new Vec3(rider.xxa * SIDEWAYS, 0, rider.zza > 0 ? rider.zza : rider.zza * BACKWARDS);
	}

	/** The game speed under an input of 0.98, a full key as the client gives it, on flat ground. */
	float riddenSpeed(Player rider) {
		return (float) (speed(rider) / AnimatedMob.GROUND_SPEED);
	}

	void tick(Player rider) {
		mob.setYRot(rider.getYRot() % 360.0F);
		mob.setXRot(rider.getXRot() * 0.5F);
		mob.yRotO = mob.yBodyRot = mob.yHeadRot = mob.getYRot();
		if (mob.isInWater() && mob.getFluidHeight(FluidTags.WATER) > mob.getFluidJumpThreshold()) {
			// It swims with its rider on top, as the game's ridden mobs that float.
			mob.setDeltaMovement(mob.getDeltaMovement().add(0, 0.04, 0));
		}
		leap();
	}

	boolean canJump() {
		return plan.action() != null && ready() && mob.onGround() && mob.action() == null;
	}

	void jump() {
		if (canJump()) {
			mob.play(plan.action());
		}
	}

	/** Carries it forward while the body of its jump clip is in the air; the clip itself has no travel. */
	private void leap() {
		ActionState state = mob.actionState();
		Clip clip = state.clip();
		if (clip == null || !clip.name().equals(plan.action()) || !Double.isNaN(state.hurry())) {
			return;
		}
		double played = state.playTime(mob.level().getGameTime() / AnimatedMob.TICKS_PER_SECOND);
		double off = ChangeMode.TAKE_OFF * clip.length(), down = ChangeMode.TOUCH_DOWN * clip.length();
		if (played < off || played > down) {
			return;
		}
		double step = FORWARD / ((down - off) * AnimatedMob.TICKS_PER_SECOND);
		double yaw = mob.getYRot() * Mth.DEG_TO_RAD;
		mob.setDeltaMovement(-Math.sin(yaw) * step, mob.onGround() && played < off + 0.15 ? UP : mob.getDeltaMovement().y,
				Math.cos(yaw) * step);
	}

	/** Where a player sits: on its back, the first of two in front. */
	Vec3 seat(Entity passenger) {
		boolean one = plan.seats() == 1;
		double ahead = one ? -ONE_BEHIND : mob.getPassengers().indexOf(passenger) == 0 ? FIRST_AHEAD : -SECOND_BEHIND;
		return new Vec3(0, mob.getBbHeight() * (one ? BACK : BACK_OF_TWO), ahead).yRot(-mob.getYRot() * Mth.DEG_TO_RAD);
	}
}
