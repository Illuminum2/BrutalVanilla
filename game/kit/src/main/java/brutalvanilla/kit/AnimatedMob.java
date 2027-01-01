package brutalvanilla.kit;

import brutalvanilla.anim.ActionState;
import brutalvanilla.anim.AnimPlayer;
import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.anim.Odometer;
import brutalvanilla.flight.FlightGaits;
import brutalvanilla.flight.FlightPose;
import brutalvanilla.flight.FlightSignal;
import brutalvanilla.flight.FlightView;
import brutalvanilla.terrain.Downhill;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

/**
 * A mob played by the animation player ({@link AnimPlayer}) from its play data ({@link AnimRig}). The server side is
 * {@link MobAnimation}; the client side is the player, the odometer its gaits are played by and the eased ear lock,
 * read by the kit's renderer.
 *
 * <p>The action reaches clients as synched values, together its {@link ActionState}: which clip (its index in the rig
 * plus one, 0 for none), the game ticks it started, was released ({@code -1} while held) and was hurried ({@code -1}
 * if not), the hurry's budget in seconds, and the tick of the last cut ({@code -1} for never). Synched data reaches a
 * client that starts tracking mid-action, and changes made in one tick arrive in one packet. Game time rather than the
 * entity's tick count, because a client's tick count of an entity starts when it starts tracking it. The client plays
 * the action as a function of these values and the time, so it needs no events. The ear lock's target (an entity id,
 * -1 for none) is synched too, and so is how actions are left ({@link ActionState.Exit}, a variant to compare, as its
 * ordinal), so server and clients time and pose an exit alike.
 *
 * <p>Speeds: on flat ground a mob moved by its move control covers {@link #GROUND_SPEED} * s^2 blocks per second for
 * s = speed modifier * movement speed (26.3's {@code LivingEntity.travelInAir}: acceleration 0.98 s^2 per tick,
 * ground friction 0.6 * 0.91), so {@link #speedModifier} inverts that.
 *
 * <p>Shape: the mob's {@link BodyShape}. Its box is lowered to an action's height when the action's hold starts (the
 * {@link Phase#HOLD} phase) and stood up again when the hold ends, as a synched fraction of the standing height, so the
 * box changes only on phase events. Standing up waits until the standing box is free of blocks, so a mob never stands
 * up into one; until then it keeps the low box. An action that gives hit parts their own places (a head lowered to
 * graze) moves them when its hold starts and back when it ends, synched as that action. The hit parts of a long body
 * ({@link #hitParts}) are placed anew only when the box, the body's facing or that action changed since they were
 * last asked for.
 *
 * <p>Saved: a held action with a loop section; on load it starts as already held, in its loop section, so the mob is
 * synched in it from its first tick and does not play the way in again.
 */
public abstract class AnimatedMob extends PathfinderMob implements MobAnimation, PlayerRideableJumping {
	/** What its feet leave the ground with, in blocks a tick, to get up two blocks. */
	private static final float HOP = 0.6F;
	/** Blocks per tick on an axis below which {@code LivingEntity.aiStep} drops a movement. */
	private static final double DROPPED = 0.003;
	/** Blocks one with wings falls before it beats them: more than a step down or the end of a hop. */
	private static final double FLUTTERS_FROM = 1.5;
	/** The share of its fall that its wings leave each tick, that of the game's chicken: about 2.3 blocks per second. */
	private static final double FLUTTER = 0.6;
	/** Ticks from one time a mob thinks to the next. */
	static final int THINK = 10;
	/** Blocks a hurt animal is heard (style/signals.toml). */
	private static final double DISTRESS_RANGE = 16;
	/** Blocks a splash, a take-off or a fleeing member is heard (style/signals.toml, noise). */
	static final double NOISE_RANGE = 8;
	/** Blocks per tick up to which it goes into water without a splash to hear: provisional, above any walk or trot. */
	private static final double QUIET_ENTRY = 0.2;
	private static final String TAKE_OFF = "take_off";
	/** The word of a plan's {@code defence} for a hide, carapace or shell. */
	private static final String ARMOUR = "armour";
	private static final Identifier ARMOUR_ID = Identifier.fromNamespaceAndPath("brutalvanilla-kit", ARMOUR);
	/** Armour points of an armoured animal: the game's for armadillo scutes on a wolf, and for a closed shulker. */
	private static final double HIDE = 11, SHUT = 20;
	private static final EntityDataAccessor<String> DATA_FORM =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<String> DATA_CARRIED =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Byte> DATA_ACTION =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Long> DATA_ACTION_START =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Long> DATA_ACTION_RELEASE =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Long> DATA_ACTION_HURRY =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Float> DATA_ACTION_BUDGET =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Long> DATA_ACTION_CUT =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Byte> DATA_ACTION_EXIT =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Integer> DATA_EAR_TARGET =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.INT);
	/** The box's height as a fraction of the standing height: 1 standing, lower while an action with a height holds. */
	private static final EntityDataAccessor<Float> DATA_HEIGHT_SCALE =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.FLOAT);
	/** The action holding that gives hit parts their own places, as its index + 1; 0 for none. */
	private static final EntityDataAccessor<Byte> DATA_PARTS_ACTION =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.BYTE);
	/** The last gesture asked for, as its index + 1 (0 for none), and the game tick it was asked for. */
	private static final EntityDataAccessor<Byte> DATA_GESTURE =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Long> DATA_GESTURE_START =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.LONG);
	/** Absolute value is {@link AnimRig#indexOf} + 1, zero for none. Negative for a distance-driven stride. */
	private static final EntityDataAccessor<Byte> DATA_HELD_GAIT =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.BYTE);
	/** The wool's {@link DyeColor} as its id + 1; 0 for none, the coat as painted. */
	private static final EntityDataAccessor<Byte> DATA_DYE =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.BYTE);
	/** Beside the {@link Surface} in its byte: it climbs at its fastest. */
	private static final byte IN_HASTE = 64;
	/** The bit of it for one that keeps its body {@link #setAlong along} a branch. */
	private static final byte ALONG = (byte) 128;
	/** What carries it off the ground, a {@link Surface#pack packed} surface. */
	private static final EntityDataAccessor<Byte> DATA_SURFACE =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.BYTE);
	/** How it flies, a {@link FlightSignal}. */
	private static final EntityDataAccessor<Long> DATA_FLIGHT =
			SynchedEntityData.defineId(AnimatedMob.class, EntityDataSerializers.LONG);
	/**
	 * Blocks a strike goes into the side it meets, least room between two bodies for one to strike the other without
	 * pushing against it, and how far above or below it still meets one.
	 */
	private static final double BITE = 0.1, ROOM = 0.25, STRIKE_HEIGHT = 1;
	/** Degrees to each side of its head within which it watches. Provisional. */
	private static final float WATCHED = 60;
	/** A release, hurry or cut tick that has not happened. */
	private static final long NEVER = -1;
	private static final int NO_TARGET = -1;
	/** Blocks at which a thing is drawn per block of its size, as in {@link net.minecraft.world.entity.Entity}. */
	private static final double SEEN = 64;
	public static final double TICKS_PER_SECOND = 20.0;
	/** Blocks per second per squared speed on flat ground: 20 * 0.98 / (1 - 0.6 * 0.91). */
	public static final double GROUND_SPEED = 20.0 * 0.98 / (1.0 - 0.6 * 0.91);
	/** An animal that falls further than this unhurt need not brake before any slope. */
	private static final int DEEP_FALL = 8;
	/** What the air leaves of a speed forward in a tick. */
	private static final double AIR_KEEPS = 0.91;
	/** Closer than this, a move has arrived. */
	static final double ARRIVED = 0.2;
	private static final String TAG_HELD_ACTION = "HeldAction";
	private static final String TAG_LOW_REST = "LowRest";
	private static final String TAG_FORM = "Form", TAG_BORN_TO = "BornTo";
	private static final String TAG_OWNER = "Owner", TAG_SITTING = "Sitting", TAG_PATIENCE = "Patience";
	private static final String TAG_DYE = "Dye";
	private static final String TAG_SURFACE = "Surface";
	/** The names of the forms every mob has ({@code form_is}); a card may have others. */
	public static final String MAIN = "main", YOUNG = "young";
	/** Blocks within which a young one that follows this mob counts for {@link #withYoung}. Provisional: no plan has one. */
	private static final double YOUNG_NEAR = 32;
	/** Blocks a path may be long, of the game's 16: hunts, herds and wandering look 32 far, and a way round is longer. */
	private static final float PATH_LENGTH = 48;

	private final AnimRig rig;
	private final BodyShape shape;
	/** Null for one that is no mount. */
	private @Nullable Ride ride;
	/** Null for one that carries no chest. */
	private @Nullable Pack pack;
	private boolean dyeable;
	/** The action that closes its armour round it; null for one that cannot close. */
	private @Nullable String closing;
	/** The hit parts as last placed, and the box and body facing they were placed for. */
	private List<AABB> hitParts = List.of();
	private @Nullable AABB partsBox;
	private float partsYaw;
	private byte partsSurface;
	private byte partsAction;
	private @Nullable AnimPlayer animPlayer;
	/** The rigs with its gaits in the water and off the ground ({@link #movesBy}); null where it has none of its own. */
	private @Nullable AnimRig waterRig;
	private @Nullable AnimRig airRig;
	/** Server: what moves it in a tree, null for one that does not climb. */
	@Nullable TreeClimb treeClimb;
	/** Installed only while an opted-in ground routine controls this animal. */
	@Nullable GroundActions groundActions;
	/** The actual hold that lowered this body, retained only until it has room to stand. */
	private @Nullable String loweredFor;
	/** Server; null for an animal that does not tire on the ground. */
	private final @Nullable Exertion exertion;
	/** Server. */
	private final SlopePace slope = new SlopePace();
	private final Odometer odometer = new Odometer();
	private final BodyTurn bodyTurn = new BodyTurn(this);
	/** Server, made on its first flight; null for one that has not flown. */
	private @Nullable Wings wings;
	/** Client: how a flier is drawn in the air, made with its player; null for an animal without wings. */
	private @Nullable FlightView flightView;
	private @Nullable FlightGaits flightGaits;
	private float earLockWeight;
	private float earYaw;
	private double lastFrame = Double.NaN;
	private float headUp;
	private double headUpFrame = Double.NaN;
	private @Nullable AnimatedMob parent;
	private @Nullable UUID bornTo;
	private @Nullable UUID ownerId;
	private boolean sitting;

	/** The action asked for while another plays; it starts once that one has played out. */
	private @Nullable Request waiting;
	/** Game tick the last action left by a hurry (or {@link #NEVER}): the waiting one starts on a later tick. */
	private long hurriedTick = NEVER;
	/** Clip time of the current action at the last server tick, for its marks; NaN before its first. */
	private float markTime = Float.NaN;
	private @Nullable ActionListener listener;
	/** The phase last reported to the listener. */
	private Phase reportedPhase = Phase.NONE;
	private HerdEscape.@Nullable Seen flight;
	private @Nullable Supplier<GroundPastimes.Doing> doing;
	private @Nullable Predicate<Entity> wary;
	/** The age at which it takes in that a hunter ran or sprang at it; 0 while none did. */
	private int startsAt;
	private @Nullable Predicate<LivingEntity> stalking;
	private @Nullable Predicate<LivingEntity> unseenBy;
	private @Nullable BooleanSupplier headDown;
	private @Nullable HeadTurns turns;
	private boolean looksRound;
	private @Nullable Predicate<LivingEntity> charging;
	private @Nullable Predicate<LivingEntity> calm;
	private @Nullable BooleanSupplier atMeal;
	private @Nullable Predicate<LivingEntity> prey;
	private @Nullable Set<String> takesIn;
	private @Nullable RutDriver rut;
	private FoodSignal.@Nullable Holder food;
	/** Whom it left its last kill to, and which one that was. */
	private @Nullable GaveWay gaveWay;

	private record GaveWay(AnimatedMob to, int kill) {}

	private final Harm harm = new Harm(this);
	private @Nullable Vec3 moveTarget;
	private float moveSpeed;
	/** A move that has not arrived by this game tick (twice its time, plus a second) is given up. */
	private long moveUntil;

	protected AnimatedMob(EntityType<? extends AnimatedMob> type, Level level, AnimRig rig, BodyShape shape) {
		super(type, level);
		this.rig = rig;
		this.shape = shape;
		exertion = shape.endurance() == null ? null : new Exertion(shape.endurance());
		// The entity took its first breath before it had a shape.
		setAirSupply(getMaxAirSupply());
		getNavigation().setRequiredPathLength(PATH_LENGTH);
		if (!is(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS)) {
			// The game leads paths over powder snow, where an animal sinks in and freezes (#385).
			setPathfindingMalus(PathType.ON_TOP_OF_POWDER_SNOW, -1);
		}
		if (!fireImmune()) {
			// As the game's own animals: else fire, a campfire or magma is a long way to a path, but a way.
			setPathfindingMalus(PathType.FIRE, -1);
			setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 16);
		}
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new AimNavigation(this, level);
	}

	/** The mob's clips and their play data. */
	public final AnimRig rig() {
		return rig;
	}

	/**
	 * Gives a mob with more than one way of moving the rigs of the others' gaits, null for one it does not have.
	 *
	 * @param waterRig its swimming gaits
	 * @param airRig   its gaits without gravity: flying ones, or climbing ones on a trunk
	 */
	public void movesBy(@Nullable AnimRig waterRig, @Nullable AnimRig airRig) {
		this.waterRig = waterRig;
		this.airRig = airRig;
	}

	/** Makes it a mount, null for one that is none. Both sides, as it is made: the rider's client moves it. */
	public void rides(Ride.@Nullable Plan plan) {
		ride = plan == null ? null : new Ride(this, plan);
		pack = plan == null || !plan.chest() ? null : new Pack(this);
	}

	/** Whether a player can dye it ({@code [owner] dye}). Both sides, as it is made. */
	public void dyeable(boolean dyeable) {
		this.dyeable = dyeable;
	}

	/** The colour its wool is dyed, null for the coat as painted. */
	public @Nullable DyeColor dyeColor() {
		int id = entityData.get(DATA_DYE);
		return id == 0 ? null : DyeColor.byId(id - 1);
	}

	/** Server: dyes its wool, whether or not a player could; null takes the dye off. */
	public void setDyeColor(@Nullable DyeColor color) {
		entityData.set(DATA_DYE, (byte) (color == null ? 0 : color.getId() + 1));
	}

	/** As vanilla's sheep takes a dye. */
	private InteractionResult dye(Player player, ItemStack held) {
		DyeColor color = held.get(DataComponents.DYE);
		if (!dyeable || color == null || !isAlive() || color == dyeColor()) {
			return InteractionResult.PASS;
		}
		level().playSound(player, this, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
		if (!level().isClientSide()) {
			setDyeColor(color);
			held.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		InteractionResult result = dye(player, player.getItemInHand(hand));
		if (result == InteractionResult.PASS && pack != null) {
			result = pack.interact(player, hand);
		}
		if (result == InteractionResult.PASS && ride != null) {
			result = ride.interact(player, hand);
		}
		return result == InteractionResult.PASS ? super.mobInteract(player, hand) : result;
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return ride != null && passenger instanceof Player ? ride.accepts(passenger) : super.canAddPassenger(passenger);
	}

	/** The player who steers it now, null with none. */
	@Override
	public @Nullable LivingEntity getControllingPassenger() {
		Player rider = ride == null ? null : ride.rider();
		return rider != null ? rider : super.getControllingPassenger();
	}

	@Override
	protected Vec3 getRiddenInput(Player rider, Vec3 input) {
		return ride == null ? input : ride.input(rider);
	}

	@Override
	protected float getRiddenSpeed(Player rider) {
		return ride == null ? super.getRiddenSpeed(rider) : ride.riddenSpeed(rider);
	}

	@Override
	protected void tickRidden(Player rider, Vec3 input) {
		super.tickRidden(rider, input);
		if (ride != null) {
			ride.tick(rider);
		}
	}

	@Override
	public boolean canSprint() {
		return ride != null;
	}

	@Override
	public boolean canJump() {
		return ride != null && ride.canJump();
	}

	/** The client's part of a jump; the action it plays is the server's ({@link #handleStartJump}). */
	@Override
	public void onPlayerJump(int strength) {
	}

	@Override
	public void handleStartJump(int strength) {
		if (ride != null) {
			ride.jump();
		}
	}

	@Override
	public void handleStopJump() {
	}

	/** Both sides: the rig with the gaits it moves in where it is now, off the ground, in the water or on land. */
	public AnimRig movingRig() {
		if (airRig != null && isNoGravity()) {
			return airRig;
		}
		return waterRig != null && isInWater() ? waterRig : rig;
	}

	/** Server: its flight, by the wings of its shape. */
	public final Wings wings() {
		if (wings == null) {
			if (shape.wings() == null) {
				throw new IllegalStateException(getType() + " has no wings: its plan has no [profile.wings]");
			}
			wings = new Wings(this, shape.wings());
		}
		return wings;
	}

	final void flightSignal(long signal) {
		entityData.set(DATA_FLIGHT, signal);
	}

	/** Client: how it is drawn in flight this frame; null for one on its feet or without wings. */
	public final @Nullable FlightPose flightPose(float partialTick) {
		return flightView != null && flightView.active() ? flightView.at(partialTick) : null;
	}

	/** Both sides: what it holds on to with its paws, null on a floor, in water or in the air. */
	public final @Nullable Surface surface() {
		return Surface.unpack((byte) (entityData.get(DATA_SURFACE) & ~(IN_HASTE | ALONG)));
	}

	/** @param speed blocks per second it climbs at, its ease or its fastest */
	final void setSurface(@Nullable Surface surface, float speed) {
		byte haste = surface != null && speed > offGround(0) ? IN_HASTE : 0;
		entityData.set(DATA_SURFACE, (byte) (Surface.pack(surface) | haste));
	}

	/** Whether it stands along a narrow branch: its body keeps to its yaw, and only its head turns, as far as it can. */
	final void setAlong(boolean along) {
		byte packed = entityData.get(DATA_SURFACE);
		entityData.set(DATA_SURFACE, (byte) (along ? packed | ALONG : packed & ~ALONG));
	}

	/**
	 * Nobody pushes one off what it holds on to, as nobody pushes one off a ladder: two on the same branch pass. Nor does
	 * one in flight, on its wings or led along, lose its speed to another beside it.
	 */
	@Override
	public boolean isPushable() {
		return super.isPushable() && surface() == null && (wings == null || !wings.aloft() && !isNoGravity());
	}

	/** The others that crowd it do not shove it into what harms it, nor off a cliff, nor past the ledge it falls towards. */
	@Override
	public void push(double x, double y, double z) {
		if (y != 0 || level().isClientSide()) {
			super.push(x, y, z);
			return;
		}
		if (staysSafe(x, z)) {
			super.push(x, 0, z);
			return;
		}
		// Else what of it goes along the edge.
		double sideways = staysSafe(x, 0) ? x : 0, along = sideways == 0 && staysSafe(0, z) ? z : 0;
		super.push(sideways, 0, along);
	}

	/** Whether a shove leaves it out of harm, and lets it still come to rest unhurt where it slides or falls just now. */
	private boolean staysSafe(double x, double z) {
		return !harm.lies(x, z) && (!mindsFalls() || Downhill.rests(WorldTerrain.of((ServerLevel) level()),
				mover(position(), getDeltaMovement().add(x, 0, z), 0)));
	}

	/** Whether it comes to rest unhurt after this step, with the pace it has besides. */
	final boolean restsAfter(Vec3 step) {
		return !mindsFalls() || Downhill.rests(WorldTerrain.of((ServerLevel) level()),
				mover(position().add(step), getDeltaMovement(), 0));
	}

	/** Whether it is on its way through the air to that place. */
	final boolean landsAt(Vec3 at) {
		return wings != null && wings.landsAt(at);
	}

	/** Client: how it is drawn turned to its {@link #surface}. */
	public final BodyTurn bodyTurn() {
		return bodyTurn;
	}

	/**
	 * Whether it has this player in sight. A game may let {@link #hasLineOfSight} and {@link #distanceTo} say how much of a
	 * danger a player is to it; what it wants of its owner, or of one with its food, goes by this and {@link #blocksTo}.
	 */
	final boolean sees(Player player) {
		return super.hasLineOfSight(player);
	}

	/**
	 * Whether a ground movement or defence trial may treat this player as a threat. A host that discounts a player in
	 * {@link #hasLineOfSight} can give the same answer here without tracing a second ray.
	 * The defence itself excludes creative and spectator players.
	 */
	public boolean mayDefendAgainst(Player player) {
		return true;
	}

	/** How far off this player is. */
	final double blocksTo(Player player) {
		return position().distanceTo(player.position());
	}

	/** Its scale against its kind's full grown standing size. */
	float bodyScale() {
		return getBbWidth() / shape.side();
	}

	/** Where its mouth is while this feeding action holds, at its size; null for one that is not measured. */
	final BodyShape.@Nullable Mouth mouth(String action) {
		BodyShape.Mouth mouth = shape.mouth(action);
		return mouth == null ? null : mouth.scaled(bodyScale());
	}

	/** Blocks from its hindmost to its foremost end, without the tail as on the card. */
	public final float bodyLength() {
		return shape.length() * bodyScale();
	}

	/**
	 * Centre to centre, how near the other must be for this animal's strike to meet its side: as far as its jaws, horns or
	 * paws go forward, and the other's own body between its middle and the side it turns to this one. The strike goes
	 * level, and still meets what is up to {@link #STRIKE_HEIGHT} above or below.
	 */
	final double reach(Entity other) {
		return reach(other, shape.strike());
	}

	/** The same for its strike behind it, with its hindquarters to the other. */
	final double reachBehind(Entity other) {
		return reach(other, shape.kick());
	}

	private double reach(Entity other, float strike) {
		return Math.hypot(levelReach(other, strike), Math.min(STRIKE_HEIGHT, Math.abs(getY() - other.getY())));
	}

	final double levelReach(Entity other, float strike) {
		double level = strike * bodyScale() + extent(other, position().subtract(other.position())) - BITE;
		return Math.max(level, (getBbWidth() + other.getBbWidth()) / 2 + ROOM);
	}

	/** Blocks from the middle of a body to its outside in this direction. */
	private static double extent(Entity body, Vec3 towards) {
		return body instanceof AnimatedMob animal ? extent(animal.bodyLength(), animal.getBbWidth(), animal.yBodyRot, towards)
				: body.getBbWidth() / 2;
	}

	/** The same for a body so long and wide that lies or stands with this yaw. */
	static double extent(double length, double width, float yaw, Vec3 towards) {
		double angle = Mth.atan2(-towards.x, towards.z) - Math.toRadians(yaw);
		return Math.min(length / 2 / Math.abs(Math.cos(angle)), width / 2 / Math.abs(Math.sin(angle)));
	}

	/** Both sides: blocks per second it climbs at now, at its fastest or at its ease. */
	final float climbSpeed() {
		return (entityData.get(DATA_SURFACE) & IN_HASTE) == 0 ? offGround(0) : topClimbSpeed();
	}

	/** Blocks per second it moves off the ground at its fastest, as from danger. */
	final float topClimbSpeed() {
		return offGround(Float.MAX_VALUE);
	}

	private float offGround(float speed) {
		AnimRig moving = airRig == null ? rig : airRig;
		Clip gait = moving.gaitFor(speed);
		return gait == null ? 1.0F : moving.gaitSpeed(gait);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_ACTION, (byte) 0);
		entityData.define(DATA_ACTION_START, 0L);
		entityData.define(DATA_ACTION_RELEASE, NEVER);
		entityData.define(DATA_ACTION_HURRY, NEVER);
		entityData.define(DATA_ACTION_BUDGET, 0.0F);
		entityData.define(DATA_ACTION_CUT, NEVER);
		entityData.define(DATA_ACTION_EXIT, (byte) ActionState.Exit.AUTHORED.ordinal());
		entityData.define(DATA_EAR_TARGET, NO_TARGET);
		entityData.define(DATA_HEIGHT_SCALE, 1.0F);
		entityData.define(DATA_PARTS_ACTION, (byte) 0);
		entityData.define(DATA_GESTURE, (byte) 0);
		entityData.define(DATA_GESTURE_START, 0L);
		entityData.define(DATA_CARRIED, "");
		entityData.define(DATA_HELD_GAIT, (byte) 0);
		entityData.define(DATA_DYE, (byte) 0);
		entityData.define(DATA_SURFACE, (byte) 0);
		entityData.define(DATA_FLIGHT, FlightSignal.NONE);
		entityData.define(DATA_FORM, MAIN);
	}

	/** Whether this is one of its ticks to think in; those of a herd that came together are spread by id. */
	boolean thinks() {
		return (tickCount + getId()) % THINK == 0;
	}

	/** Present only while a trial is checking the routine's own charge. */
	@Nullable DefenceGuard defenceGuard;
	private @Nullable LivingEntity tracedThreat;

	/** While tracing, record just the next physics step for this threat. */
	void traceDefence(@Nullable LivingEntity threat) {
		tracedThreat = threat;
	}

	@Override
	public void tick() {
		super.tick();
		long now = level().getGameTime();
		if (level().isClientSide()) {
			bodyTurn.tick();
			long flown = entityData.get(DATA_FLIGHT);
			if (surface() != null || flown != FlightSignal.NONE) {
				// Drawn by its surface or its flight: its own facing is ready for when it is on its feet again.
				yBodyRot = yBodyRotO = getYRot();
			}
			if (shape.wings() != null) {
				if (flightView == null) {
					flightView = new FlightView(shape.wings());
				}
				flightView.tick(flown, yBodyRot * Mth.DEG_TO_RAD);
			}
			animPlayer().tick(now / TICKS_PER_SECOND, actionState());
			Clip gesture = lastGesture();
			if (gesture != null) {
				animPlayer().gesture(gesture, entityData.get(DATA_GESTURE_START) / TICKS_PER_SECOND);
			}
			return;
		}
		if (tracedThreat != null) {
			DefenceTrace.log(this, tracedThreat, "physics", "moveControl", "actual", moveTarget == null ? 0 : moveSpeed / 20.0,
					"clipTravel=" + (action() != null && action().travel() != null));
			tracedThreat = null;
		}
		if (tickCount > gaitHeldUntil && heldGait() != null) {
			entityData.set(DATA_HELD_GAIT, (byte) 0);
		}
		Clip action = action();
		if (action != null) {
			travel(action, now);
			marks(action, now);
			reportPhase(action, null);
			if (now / TICKS_PER_SECOND >= actionState().endsAt()) {
				hurriedTick = entityData.get(DATA_ACTION_HURRY);
				clearAction();
				reportPhase(action, hurriedTick == NEVER ? End.PLAYED_OUT : End.HURRIED);
			}
		}
		gestureMarks(now);
		wearArmour();
		if (reportedPhase != Phase.HOLD) {
			standUp();
		}
		Request next = waiting;
		if (action() == null && next != null && now > hurriedTick) {
			waiting = null;
			begin(next);
		}
	}

	/** Server: the age until which it holds its gait's pose. */
	private int gaitHeldUntil;

	/** Server: it keeps to this gait and stays in its pose where it stops; lets go unless asked again each tick. */
	void holdGait(Clip gait) {
		entityData.set(DATA_HELD_GAIT, (byte) (rig.indexOf(gait) + 1));
		gaitHeldUntil = tickCount + 1;
	}

	/** A selected gait while advancing. Even a timed gallop must follow actual progress through a turn or a stop. */
	void stride(@Nullable Clip gait) {
		entityData.set(DATA_HELD_GAIT, gait == null ? (byte) 0 : (byte) -(rig.indexOf(gait) + 1));
		gaitHeldUntil = tickCount + 1;
	}

	/** Both sides: its explicitly selected gait, null for selection by speed. */
	public @Nullable Clip heldGait() {
		int id = Math.abs((int) entityData.get(DATA_HELD_GAIT));
		return id == 0 ? null : rig.clips().get(id - 1);
	}

	/** Its movement before the game drops what is left of a slow one; null outside {@link #aiStep}. */
	private @Nullable Vec3 carried;
	/** The carcass in its jaws, null for none; on a client the last one it had, see {@link #inJaws}. */
	@Nullable Carcass jaws;
	/** Whether it beats its wings against a fall, see {@link #flutterDown}. */
	private boolean fluttering;
	/** Set while it lands the hit of a full stoop, see {@link #strikesDown()}. */
	boolean strikesDown;
	/** Client: the entity its carried catch is drawn as, never added to the level; kept here so it goes with the hunter. */
	public @Nullable LivingEntity standIn;

	@Override
	public void aiStep() {
		carried = getDeltaMovement();
		super.aiStep();
		carried = null;
		if (!level().isClientSide() && runs()) {
			double along = Math.hypot(getX() - xo, getZ() - zo);
			slope.tick(this, along, getY() - yo);
			if (exertion != null) {
				exertion.tick(this, along * TICKS_PER_SECOND / slope.factor());
			}
		}
	}

	/** Whether what it does counts for its strength to run: on its own feet, not in the water, the air or a tree, nor ridden. */
	private boolean runs() {
		return !isInWater() && !isNoGravity() && !isPassenger() && getControllingPassenger() == null;
	}

	/** Ground speed at this effort compared with level ground, including the last step just climbed. */
	final double slopeFactor() {
		return slope.factor();
	}

	/**
	 * However fast it is asked to go, a tired animal runs no faster than it still can, any slower up a slope, and none
	 * down one faster than it lands unhurt.
	 */
	@Override
	public void setSpeed(float speed) {
		if (runs()) {
			double most = exertion == null ? speed
					: Math.min(speed, speedModifier(exertion.top()) * getAttributeValue(Attributes.MOVEMENT_SPEED));
			super.setSpeed((float) landing(most * Math.sqrt(slope.factor())));
		} else {
			super.setSpeed(speed);
		}
	}

	/**
	 * That speed of the move control, or the most of it at which it comes to rest unhurt on the ground before and below it
	 * ({@link Downhill}). One with wings flutters down from anywhere.
	 */
	private double landing(double speed) {
		return speed > 0 && level() instanceof ServerLevel here && mindsFalls()
				? speed * Math.sqrt(Downhill.share(WorldTerrain.of(here), mover(position(), getDeltaMovement(), speed))) : speed;
	}

	/** Whether a fall may hurt it: it has no wings and is on its own feet. */
	private boolean mindsFalls() {
		return runs() && shape.wings() == null && getAttributeValue(Attributes.SAFE_FALL_DISTANCE) <= DEEP_FALL;
	}

	private Downhill.Mover mover(Vec3 at, Vec3 velocity, double speed) {
		Vec3 way = Vec3.directionFromRotation(0, getYRot());
		int fall = Math.max((int) getAttributeValue(Attributes.SAFE_FALL_DISTANCE), drop());
		return new Downhill.Mover(at.x, at.y, at.z, velocity.x, velocity.y, velocity.z, way.x, way.z,
				GROUND_SPEED * speed * speed / TICKS_PER_SECOND, getBbWidth() / 2, onGround(), fallDistance, fall, drop() > 0);
	}

	/**
	 * The game sets a movement below 0.003 blocks per tick on an axis to 0 before each step, so a gait below about 0.25
	 * blocks per second never builds up from rest and covers less than half its speed. A mob on its way keeps it.
	 */
	@Override
	public void travel(Vec3 input) {
		Vec3 before = carried;
		if (before != null && onGround() && !level().isClientSide() && (isMoving() || !getNavigation().isDone())) {
			Vec3 now = getDeltaMovement();
			setDeltaMovement(now.x == 0 && Math.abs(before.x) < DROPPED ? before.x : now.x, now.y,
					now.z == 0 && Math.abs(before.z) < DROPPED ? before.z : now.z);
		}
		if (shape.wings() != null && !level().isClientSide()) {
			flutterDown();
		}
		super.travel(input);
	}

	/**
	 * One with wings that falls beats them, as the game's own chicken does: it comes down slowly and unhurt. In flight
	 * gravity is off and {@link Wings} moves it.
	 */
	private void flutterDown() {
		Vec3 now = getDeltaMovement();
		boolean falls = isAlive() && !onGround() && !isInWater() && !isNoGravity() && !isPassenger() && now.y < 0;
		if (falls && (fluttering || fallDistance > FLUTTERS_FROM)) {
			fluttering = true;
			setDeltaMovement(now.x, now.y * FLUTTER, now.z);
			resetFallDistance();
			flightSignal(FlightSignal.fluttering(getYRot() * Mth.DEG_TO_RAD));
		} else if (fluttering) {
			fluttering = false;
			if (!isNoGravity()) {
				flightSignal(FlightSignal.NONE);
			}
		}
	}

	/** Server, before the move control: carries out the move, hurrying out an action that does not allow its gait. */
	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (ride != null) {
			ride.tames();
		}
		if (harm.leaves()) {
			return;
		}
		Vec3 target = moveTarget;
		if (defenceGuard != null && !defenceGuard.permits(target)) {
			stopMove();
			getNavigation().stop();
			getMoveControl().setWait();
			target = null;
		}
		if (tracedThreat != null) {
			DefenceTrace.log(this, tracedThreat, "navigation", "moveControl", "requested", target == null ? 0 : moveSpeed / 20.0,
					"goal=" + target);
		}
		if (target == null) {
			return;
		}
		if (Math.hypot(target.x - getX(), target.z - getZ()) < ARRIVED || level.getGameTime() > moveUntil
				|| groundActions != null && !groundActions.advance(target)) {
			stopMove();
			getMoveControl().setWait();
		} else if (mayMoveAt(moveSpeed)) {
			getMoveControl().setWantedPosition(target.x, getY(), target.z, speedModifier(moveSpeed));
		} else {
			hurry(DEFAULT_HURRY);
		}
	}

	/**
	 * Server: the action's forward travel, spread evenly over the ticks of its window; none once hurried or leaving
	 * directly (its pose no longer plays).
	 */
	private void travel(Clip action, long now) {
		Clip.Travel travel = action.travel();
		if (travel == null || entityData.get(DATA_ACTION_HURRY) != NEVER || actionState().direct()) {
			return;
		}
		int from = ticks(travel.from());
		int to = ticks(travel.to());
		long elapsed = now - entityData.get(DATA_ACTION_START);
		if (elapsed > from && elapsed <= to) {
			move(MoverType.SELF, heading().scale(travel.forward() / (to - from)));
		}
	}

	/**
	 * Server: tells the listener of each mark the clip time passed since the last tick: on the way in, round the loop
	 * section, and after a release; none once hurried or leaving directly.
	 */
	private void marks(Clip action, long now) {
		ActionState state = actionState();
		if (action.marks().isEmpty() || !Double.isNaN(state.hurry()) || state.direct()) {
			return;
		}
		float before = markTime;
		float after = state.playTime(now / TICKS_PER_SECOND);
		markTime = after;
		ActionListener listener = this.listener;
		if (listener == null) {
			return;
		}
		for (Map.Entry<String, Float> mark : action.marks().entrySet()) {
			if (passed(action, before, after, mark.getValue())) {
				listener.mark(action, mark.getKey());
			}
		}
	}

	/** Whether clip time went past {@code mark} from {@code before} (NaN: the action's first tick) to {@code after}. */
	private static boolean passed(Clip action, float before, float after, float mark) {
		if (Float.isNaN(before)) {
			return mark <= after;
		}
		if (after >= before) {
			return mark > before && mark <= after;
		}
		// Round the loop section: from before to its end, then from its start to after.
		return mark > before && mark <= action.loopEnd() || mark >= action.loopStart() && mark <= after;
	}

	/**
	 * Client: feeds the odometer the gaits are played by; vanilla's walk animation is updated as before. Round a corner its
	 * body goes another way than its feet, and its legs keep to that.
	 */
	@Override
	protected void updateWalkAnimation(float distance) {
		super.updateWalkAnimation(distance);
		float cornering = bodyTurn.cornering();
		odometer.step(Float.isNaN(cornering) ? distance : cornering);
	}

	/**
	 * Client: a mob that rides or is dead does not walk. One without gravity climbs or flies, and one that swims rises and
	 * dives, so their height counts too.
	 */
	@Override
	public void calculateEntityAnimation(boolean useY) {
		super.calculateEntityAnimation(useY || isNoGravity() || waterRig != null && isInWater());
		if (isPassenger() || !isAlive()) {
			odometer.step(0.0F);
		}
	}

	/**
	 * Both sides: no vanilla body turn while an action with an empty {@code with} plays (a lying body stays put). The
	 * server's own turns, such as to the prey it strikes at, reach the client in the yaw alone, so there the body follows it.
	 */
	@Override
	protected void tickHeadTurn(float yBodyRotT) {
		Clip action = action();
		if ((entityData.get(DATA_SURFACE) & ALONG) != 0) {
			yBodyRot = getYRot();
			yHeadRot = Mth.rotateIfNecessary(yHeadRot, yBodyRot, getMaxHeadYRot());
		} else if (action == null || !action.with().isEmpty()) {
			super.tickHeadTurn(yBodyRotT);
		} else if (level().isClientSide() && getYRot() != yRotO) {
			yBodyRot = getYRot();
		}
	}

	public static int ticks(float seconds) {
		return Math.round(seconds * (float) TICKS_PER_SECOND);
	}

	// --- Actions (server) -------------------------------------------------------------------------------------

	/** An action asked for, and whether it is released at its start (played once through). */
	private record Request(Clip action, boolean release) {
	}

	@Override
	public void start(String action) {
		request(new Request(rig.clip(action), false));
	}

	@Override
	public void play(String action) {
		request(new Request(rig.clip(action), true));
	}

	/**
	 * With none playing it starts now. The action already held goes on unchanged (released, if played). Otherwise
	 * the one playing is hurried out (a hurry already given stands) and this one waits, replacing any waiting one; it
	 * then starts on a later tick than the hurry, so every client sees the hurry before the new action.
	 */
	private void request(Request request) {
		if (request.action().play() != Clip.Play.ACTION) {
			throw new IllegalArgumentException(request.action().name() + " is a " + request.action().play()
					+ ", not an action");
		}
		Clip current = action();
		if (current == null && level().getGameTime() > hurriedTick) {
			waiting = null;
			begin(request);
		} else if (current == request.action() && isHeld()) {
			waiting = null;
			if (request.release()) {
				release();
			}
		} else {
			hurry(DEFAULT_HURRY);
			waiting = request;
		}
	}

	/**
	 * Starts what was asked for now. A move at a gait the action does not allow ends: the mob does not move during it
	 * (the move would otherwise hurry it out at once).
	 */
	private void begin(Request request) {
		startAt(request.action(), level().getGameTime());
		if (request.action().name().equals(TAKE_OFF)) {
			noise();	// the clatter of its wings
		}
		if (request.release()) {
			entityData.set(DATA_ACTION_RELEASE, level().getGameTime());
		}
		reportPhase(request.action(), null);
		if (moveTarget != null && !mayMoveAt(moveSpeed)) {
			stopMove();
			getMoveControl().setWait();
		}
	}

	/** Starts the action held as if it had started at {@code tick} (earlier for one already going on). */
	private void startAt(Clip action, long tick) {
		entityData.set(DATA_ACTION, (byte) (rig.indexOf(action) + 1));
		entityData.set(DATA_ACTION_START, tick);
		entityData.set(DATA_ACTION_RELEASE, NEVER);
		entityData.set(DATA_ACTION_HURRY, NEVER);
		markTime = Float.NaN;
	}

	/** Plays an action from a time in it on, with what comes before left out, in place of the one going on. */
	void playFrom(String action, float seconds) {
		if (action() != null) {
			cut();
		}
		startAt(rig.clip(action), level().getGameTime() - ticks(seconds));
		markTime = seconds;
		entityData.set(DATA_ACTION_RELEASE, entityData.get(DATA_ACTION_START));
		reportPhase(rig.clip(action), null);
	}

	@Override
	public void gesture(String name) {
		Clip clip = rig.clip(name);
		if (clip.play() != Clip.Play.GESTURE) {
			throw new IllegalArgumentException(name + " is a " + clip.play() + ", not a gesture");
		}
		entityData.set(DATA_GESTURE, (byte) (rig.indexOf(clip) + 1));
		entityData.set(DATA_GESTURE_START, level().getGameTime());
	}

	/** The last gesture asked for, whether or not it is still playing; null for none. */
	public @Nullable Clip lastGesture() {
		int index = Byte.toUnsignedInt(entityData.get(DATA_GESTURE));
		return index == 0 ? null : rig.clips().get(index - 1);
	}

	/** The game tick the last gesture was asked for. */
	public long gestureStarted() {
		return entityData.get(DATA_GESTURE_START);
	}

	/** Server: tells the listener of the last gesture's marks, each on the tick its time is reached. */
	private void gestureMarks(long now) {
		Clip gesture = lastGesture();
		ActionListener listener = this.listener;
		if (gesture == null || listener == null || !isAlive()) {
			return;
		}
		long elapsed = now - entityData.get(DATA_GESTURE_START);
		for (Map.Entry<String, Float> mark : gesture.marks().entrySet()) {
			if (elapsed == Math.max(1, ticks(mark.getValue()))) {
				listener.mark(gesture, mark.getKey());
			}
		}
	}

	@Override
	public boolean hasWaiting() {
		return waiting != null;
	}

	@Override
	public void release() {
		Clip action = action();
		if (action != null && isHeld()) {
			entityData.set(DATA_ACTION_RELEASE, level().getGameTime());
			reportPhase(action, null);
		}
	}

	@Override
	public void hurry(float budget) {
		Clip action = action();
		if (action != null && mayHurry()) {
			entityData.set(DATA_ACTION_BUDGET, budget);
			entityData.set(DATA_ACTION_HURRY, level().getGameTime());
			reportPhase(action, null);
		}
	}

	@Override
	public void cut() {
		Clip action = action();
		entityData.set(DATA_ACTION_CUT, level().getGameTime());
		waiting = null;
		clearAction();
		if (action != null) {
			reportPhase(action, End.CUT);
		}
	}

	@Override
	public void listen(@Nullable ActionListener listener) {
		this.listener = listener;
	}

	/** Server: tells the listener of a change of phase since the last report; {@code end} for a change to none. */
	private void reportPhase(Clip action, @Nullable End end) {
		Phase from = reportedPhase;
		Phase to = phase();
		if (to == from) {
			return;
		}
		reportedPhase = to;
		shapeFor(action, to);
		ActionListener listener = this.listener;
		if (listener != null) {
			listener.phase(action, from, to, to == Phase.NONE ? end : null);
		}
	}

	@Override
	public Phase phase() {
		ActionState state = actionState();
		Clip action = state.clip();
		if (action == null) {
			return Phase.NONE;
		}
		if (!Double.isNaN(state.hurry())) {
			return Phase.HURRIED;
		}
		if (!Double.isNaN(state.release())) {
			return Phase.OUT;
		}
		float wayIn = action.hasLoop() ? action.loopStart() : action.length();
		return state.playTime(now()) < wayIn ? Phase.IN : Phase.HOLD;
	}

	@Override
	public float secondsLeftIfReleased() {
		ActionState state = actionState();
		if (state.clip() == null) {
			return 0.0F;
		}
		double now = now();
		if (state.held()) {
			state = state.withRelease(now);
		}
		return (float) Math.max(0, state.endsAt() - now);
	}

	@Override
	public float secondsLeftIfHurried(float budget) {
		ActionState state = actionState();
		if (state.clip() == null) {
			return 0.0F;
		}
		double now = now();
		if (Double.isNaN(state.hurry())) {
			state = state.withHurry(now, budget);
		}
		return (float) Math.max(0, state.endsAt() - now);
	}

	@Override
	public boolean mayHurry() {
		return action() != null && entityData.get(DATA_ACTION_HURRY) == NEVER;
	}

	/** Seconds of game time now. */
	private double now() {
		return level().getGameTime() / TICKS_PER_SECOND;
	}

	private void clearAction() {
		entityData.set(DATA_ACTION, (byte) 0);
		entityData.set(DATA_ACTION_RELEASE, NEVER);
		entityData.set(DATA_ACTION_HURRY, NEVER);
	}

	// --- Moves (server) ---------------------------------------------------------------------------------------

	/** Whether it has run until it can only hold its slower pace. */
	boolean spent() {
		return exertion != null && exertion.spent();
	}

	/**
	 * Speed modifier for the move control or navigation that makes the mob cover {@code blocksPerSecond}; 0 for one whose
	 * attribute holds it in place.
	 */
	public double speedModifier(float blocksPerSecond) {
		double base = getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
		return base == 0 ? 0 : Math.sqrt(blocksPerSecond / GROUND_SPEED) / base;
	}

	@Override
	public float gaitSpeed(String gait) {
		return rig.gaitSpeed(rig.clip(gait));
	}

	@Override
	public boolean mayMoveAt(float blocksPerSecond) {
		Clip action = action();
		Clip gait = rig.gaitFor(blocksPerSecond);
		return action == null || gait != null && action.with().contains(gait.name());
	}

	@Override
	public void move(Vec3 target, float blocksPerSecond) {
		getNavigation().stop();
		moveTarget = target;
		moveSpeed = blocksPerSecond;
		moveUntil = level().getGameTime() + 2L * ticks((float) (target.distanceTo(position()) / blocksPerSecond))
				+ (long) TICKS_PER_SECOND;
	}

	@Override
	public void stopMove() {
		moveTarget = null;
	}

	@Override
	public boolean isMoving() {
		return moveTarget != null;
	}

	/** Unit vector the mob faces, horizontal. */
	public Vec3 heading() {
		float yaw = getYRot() * Mth.DEG_TO_RAD;
		return new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
	}

	/**
	 * Every hit by another species is heard around it, whatever its plan says (style/signals.toml, distress). One by its own
	 * kind that only strikes back is not answered again, or two of a group would fight until one is dead.
	 */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (isShut() && isBite(source)) {
			playSound(SoundEvents.SHIELD_BLOCK.value());
			return false;
		}
		if (onItsWings() && source.is(DamageTypes.SWEET_BERRY_BUSH)) {
			return false;
		}
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && source.getEntity() instanceof LivingEntity by && by.getType() != getType()) {
			level.getEntitiesOfClass(AnimatedMob.class, getBoundingBox().inflate(DISTRESS_RANGE),
					o -> o != this && o.isAlive() && distanceTo(o) <= DISTRESS_RANGE)
					.forEach(o -> o.hear(GroundRoutine.DISTRESS, this));
		} else if (hurt && source.getEntity() instanceof AnimatedMob kin && kin.getLastHurtByMob() == this) {
			setLastHurtByMob(null);
		}
		return hurt;
	}

	/** A berry bush does not catch it in flight, which looks only for blocks that stop a body, as it does not the game's bee. */
	@Override
	public void makeStuckInBlock(BlockState state, Vec3 slowed) {
		if (!onItsWings() || !state.is(Blocks.SWEET_BERRY_BUSH)) {
			super.makeStuckInBlock(state, slowed);
		}
	}

	private boolean onItsWings() {
		return shape.wings() != null && isNoGravity();
	}

	/** Whether an animal strikes it with its own body. */
	private static boolean isBite(DamageSource source) {
		return source.isDirect() && (source.getEntity() instanceof AnimatedMob || source.getEntity() instanceof Animal);
	}

	/** Server: this action, while it holds, closes its armour round it, if its plan gives it any. */
	final void closesBy(String action) {
		closing = action;
	}

	/** Server: whether its armour is closed round it, so that no animal's strike gets in. */
	final boolean isShut() {
		Clip action = action();
		return action != null && action.name().equals(closing) && phase() == Phase.HOLD && defences().contains(ARMOUR);
	}

	/** The game's armour attribute follows its plan, its form and whether it is closed. */
	private void wearArmour() {
		double points = isShut() ? SHUT : defences().contains(ARMOUR) ? HIDE : 0;
		AttributeInstance armour = getAttribute(Attributes.ARMOR);
		AttributeModifier worn = armour.getModifier(ARMOUR_ID);
		if (points != (worn == null ? 0 : worn.amount())) {
			armour.addOrUpdateTransientModifier(new AttributeModifier(ARMOUR_ID, points, AttributeModifier.Operation.ADD_VALUE));
		}
	}

	/** It stops where it is, and its action is cut: no mark of it lands any more (design.md). */
	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (!level().isClientSide()) {
			stopMove();
			getNavigation().stop();
			cut();
		}
	}

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		if (pack != null) {
			pack.drop(level);
		}
	}

	/** Into the water at a run, or falling in, it is heard; a mob that wades in is not. */
	@Override
	protected void doWaterSplashEffect() {
		super.doWaterSplashEffect();
		if (getKnownSpeed().length() > QUIET_ENTRY) {
			noise();
		}
	}

	/** Server: sends {@code noise} to every animal around it, whatever its plan says (style/signals.toml). */
	private void noise() {
		if (!level().isClientSide()) {
			level().getEntitiesOfClass(AnimatedMob.class, getBoundingBox().inflate(NOISE_RANGE),
					o -> o != this && o.isAlive() && distanceTo(o) <= NOISE_RANGE)
					.forEach(o -> o.hear(GroundRoutine.NOISE, this));
		}
	}

	/** Server: a signal from a neighbour, such as an alarm; a mob with a routine passes it on to it. */
	public void hear(String signal, Entity from) {
	}

	/** Server: what its group sees it do now, null for one without a ground routine. */
	GroundPastimes.@Nullable Doing doing() {
		return doing == null ? null : doing.get();
	}

	/** Server: its side of a rut fight, null for one whose routine has none. */
	@Nullable RutDriver rut() {
		return rut;
	}

	void rut(@Nullable RutDriver rut) {
		this.rut = rut;
	}

	/** Server: its kill as others find it ({@link FoodSignal}), null without one. */
	PredatorFeedDriver.@Nullable Seen kill() {
		return food == null ? null : food.kill();
	}

	/** Server: its kill in the water as swimmers find it, null without one. */
	PredatorFeedDriver.@Nullable Seen sunkKill() {
		return food == null ? null : food.sunkKill();
	}

	/** Server: whether the food signal brings it to the kill {@code holder} is at. */
	boolean comesTo(AnimatedMob holder) {
		return food != null && food.comesTo(holder);
	}

	/** Server: whether it goes to this carcass or eats there. */
	boolean goesFor(int carcass) {
		return food != null && food.goesFor(carcass);
	}

	/** Server: leaves its kill to a heavier one. */
	void giveWay(AnimatedMob to) {
		if (food != null) {
			PredatorFeedDriver.Seen left = food.kill();
			food.giveWay(to);
			gaveWay = left == null ? null : new GaveWay(to, left.id());
		}
	}

	/** Server: whether {@code taker} goes for a kill this one left to it, or eats there. */
	boolean gaveWayTo(AnimatedMob taker) {
		return gaveWay != null && gaveWay.to == taker && taker.goesFor(gaveWay.kill);
	}

	void showKill(FoodSignal.Holder food) {
		this.food = food;
	}

	/** Read live, so of two that choose in one tick the second sees what the first took. */
	void showDoing(Supplier<GroundPastimes.Doing> doing) {
		this.doing = doing;
	}

	/** Server: whether {@code hunter} is spotted: it looks at it or runs from it, or an alarm it heard is about it. */
	public boolean hasSpotted(Entity hunter) {
		return wary != null && wary.test(hunter);
	}

	void showWary(Predicate<Entity> wary) {
		this.wary = wary;
	}

	/** Server: whether it stalks, unseen so far, and could take {@code other}. */
	boolean stalks(LivingEntity other) {
		return stalking != null && stalking.test(other);
	}

	/** Server: whether it runs or springs at prey, in the open, and could take {@code other} too. */
	boolean charges(LivingEntity other) {
		return charging != null && charging.test(other);
	}

	/**
	 * Server: told by a hunter in the tick it leaps at this animal or breaks from its stalk into a run. It looks round once
	 * it has taken that in ({@link Reaction}), and not before; whether it sees that hunter goes by its own senses as ever.
	 */
	public void rushedBy(AnimatedMob hunter) {
		rushed(hunter, headUp());
	}

	/** Server: {@link #rushedBy} for a burst out of the water, which takes as long to make out as with the head down. */
	void rushedFromWater(AnimatedMob hunter) {
		rushed(hunter, false);
	}

	private void rushed(AnimatedMob hunter, boolean ready) {
		if (startsAt == 0 && !hunter.stalks(this)) {
			startsAt = tickCount + Reaction.ticks(GroundRoutine.mass(this), ready, getRandom().nextDouble());
		}
	}

	/** Server: whether something has rushed at it that it has yet to take in. */
	boolean startled() {
		return tickCount < startsAt;
	}

	/** Server: whether it has just taken in that something rushed at it; true once for each time. */
	boolean takeRushed() {
		boolean now = startsAt != 0 && !startled();
		if (now) {
			startsAt = 0;
		}
		return now;
	}

	/** Server: whether it is a hunter up and about that does not hunt now, nor eat, and could take {@code other} some time. */
	boolean mayHunt(LivingEntity other) {
		return calm != null && upAndAbout() && calm.test(other);
	}

	/** Server: whether it is a hunter that could take {@code other}, whatever it does now. */
	boolean preysOn(LivingEntity other) {
		return prey != null && prey.test(other);
	}

	/**
	 * Server: false for a hunter that takes nothing where {@code other} is nor right beside there, as an orca's prey is
	 * never on land, and that does not hunt it either. One that does not hunt by a drive of the kit may.
	 */
	boolean mayGetAt(LivingEntity other) {
		return getTarget() == other || mayGetAt(other.position());
	}

	/** Server: whether it takes prey there or right beside there. One that does not hunt by a drive of the kit may. */
	boolean mayGetAt(Vec3 at) {
		return takesIn == null || Wading.beside(this, at, takesIn);
	}

	/** Server: whether it is a hunter that takes prey in this zone, as an otter does in the water. */
	boolean takesIn(String zone) {
		return takesIn != null && takesIn.contains(zone);
	}

	/** Server: whether it is a hunter that takes nothing on land, as an orca. */
	boolean staysOffLand() {
		return takesIn != null && !takesIn.contains(GroundSite.GROUND);
	}

	/** @param takesIn the zones it takes prey in, null for anywhere */
	void showHunt(Predicate<LivingEntity> stalking, Predicate<LivingEntity> charging, Predicate<LivingEntity> calm,
			Predicate<LivingEntity> prey, @Nullable Set<String> takesIn) {
		this.stalking = stalking;
		this.charging = charging;
		this.calm = calm;
		this.prey = prey;
		this.takesIn = takesIn;
	}

	/** Server: whether {@code other} does not notice its stalk: it holds still, or creeps where {@code other} does not look. */
	boolean unseenBy(LivingEntity other) {
		return unseenBy != null && unseenBy.test(other);
	}

	void showFreeze(Predicate<LivingEntity> unseenBy) {
		this.unseenBy = unseenBy;
	}

	/**
	 * Server: whether it has its head up and would see a hunter creep. False for one that never spots a stalk, and for one
	 * shut up in its armour.
	 */
	public boolean headUp() {
		return (looksRound || upAndAbout() && !turns.down()) && !isShut();
	}

	/** @param looksRound whether it has lifted its head from its sleep to look round, or does what that look had it wake for */
	void showLooksRound(boolean looksRound) {
		this.looksRound = looksRound;
	}

	/** Whether it is one that spots stalkers, so that {@link #headUp} says when. */
	boolean keepsLookout() {
		return headDown != null;
	}

	/** Server: whether it neither eats nor sleeps, as far as it says. */
	private boolean upAndAbout() {
		return headDown != null && !headDown.getAsBoolean();
	}

	/** Server: whether it eats or sleeps; false for one that never says. */
	boolean eatsOrSleeps() {
		return headDown != null && headDown.getAsBoolean();
	}

	/** @param headDown while it eats or sleeps; {@code turns}: while it does neither */
	void showHead(BooleanSupplier headDown, HeadTurns turns) {
		this.headDown = headDown;
		this.turns = turns;
	}

	/** Server: whether it is at a meal, or about to begin one, for which it stands where it is on purpose. */
	boolean eatsWhereItStands() {
		return atMeal != null && atMeal.getAsBoolean();
	}

	void showMeal(BooleanSupplier atMeal) {
		this.atMeal = atMeal;
	}

	/** Whether its head is turned to the other, as close as it turns before a display. */
	boolean looksAt(Entity other) {
		return headOff(other) <= 20;
	}

	/** Whether it could notice a stalker now: it stands with its head up and turned to the stalker's side. */
	public boolean watches(Entity other) {
		return headTowards(other, WATCHED) && !isMoving() && getNavigation().isDone();
	}

	/** Whether its head is up and turned to within so many degrees of the other, standing or on its way. */
	boolean headTowards(Entity other, double within) {
		return headUp() && headOff(other) <= within;
	}

	/** Degrees between where its head points and the other. */
	private float headOff(Entity other) {
		float want = (float) (Mth.atan2(other.getZ() - getZ(), other.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		return Math.abs(Mth.wrapDegrees(want - getYHeadRot()));
	}

	/** Server: what its group sees of its flight ({@link HerdEscape}), null while it does not flee. Not saved. */
	public HerdEscape.@Nullable Seen flight() {
		return flight;
	}

	void showFlight(HerdEscape.@Nullable Seen flight) {
		this.flight = flight;
	}

	/** Fleeing, a tied animal is not sent back to its lead's holder each tick, which would keep it on the spot. */
	@Override
	public boolean isPanicking() {
		return flight != null || super.isPanicking();
	}

	@Override
	public void earTarget(@Nullable Entity target) {
		int id = target == null ? NO_TARGET : target.getId();
		if (entityData.get(DATA_EAR_TARGET) != id) {
			entityData.set(DATA_EAR_TARGET, id);
		}
	}

	// --- Synched state (both sides) ---------------------------------------------------------------------------

	@Override
	public @Nullable Clip action() {
		int id = entityData.get(DATA_ACTION);
		return id == 0 ? null : rig.clips().get(id - 1);
	}

	/** The current action and how it is leaving, times in seconds of game time (synched). */
	public ActionState actionState() {
		return new ActionState(action(), seconds(entityData.get(DATA_ACTION_START)),
				seconds(entityData.get(DATA_ACTION_RELEASE)), seconds(entityData.get(DATA_ACTION_HURRY)),
				entityData.get(DATA_ACTION_BUDGET), seconds(entityData.get(DATA_ACTION_CUT)), exit());
	}

	/** How this mob's actions are left (synched); applies to the current action from now on. */
	public ActionState.Exit exit() {
		return ActionState.Exit.values()[entityData.get(DATA_ACTION_EXIT)];
	}

	/** Server: sets how this mob's actions are left, a variant to compare ({@code AUTHORED} by default). */
	public void setExit(ActionState.Exit exit) {
		entityData.set(DATA_ACTION_EXIT, (byte) exit.ordinal());
	}

	private static double seconds(long tick) {
		return tick == NEVER ? Double.NaN : tick / TICKS_PER_SECOND;
	}

	@Override
	public boolean isHeld() {
		return actionState().held();
	}

	/** Id of the entity the ears are locked onto, -1 for none (synched). */
	public int earTargetId() {
		return entityData.get(DATA_EAR_TARGET);
	}

	// --- Client bookkeeping -----------------------------------------------------------------------------------

	/**
	 * Client: this mob's animation player, made on first use, moving in the gaits of where the mob is
	 * ({@link #movingRig}).
	 */
	public AnimPlayer animPlayer() {
		if (animPlayer == null) {
			animPlayer = new AnimPlayer(rig, getUUID().getLeastSignificantBits());
		}
		if (flightView != null && flightView.active()) {
			if (flightGaits == null) {
				flightGaits = new FlightGaits(airRig);
			}
			animPlayer.moveBy(flightGaits);
		} else {
			AnimRig moves = movingRig();
			animPlayer.moveBy(moves, moves == waterRig && !onGround());
		}
		animPlayer.holdGait(heldGait(), entityData.get(DATA_HELD_GAIT) < 0);
		return animPlayer;
	}

	/** Client, each frame before its player's update: its gaits in the air by how it flies. */
	public void showFlight(float partialTick) {
		FlightPose pose = flightPose(partialTick);
		if (pose != null) {
			animPlayer();
			flightGaits.show(pose);
		}
	}

	/** Client: blocks walked, for the gaits' distance clocks. */
	public double walkedDistance(float partialTick) {
		return odometer.distance(partialTick);
	}

	/** Client: smoothed speed in blocks per second. */
	public float walkSpeed(float partialTick) {
		return odometer.speed(partialTick) * (float) TICKS_PER_SECOND;
	}

	/**
	 * Client, once per frame: moves the ear lock on to {@code now} seconds. Its weight rises to 1 while the ears have
	 * a target and falls to 0 without one, over {@code fade} seconds; their yaw eases towards {@code targetYaw}
	 * (degrees from the body's heading, NaN without a target: kept, so ears whose lock ends turn back from where they
	 * point) over about the same time.
	 */
	public void updateEarLock(double now, float fade, float targetYaw) {
		float dt = Double.isNaN(lastFrame) ? Float.POSITIVE_INFINITY : (float) Math.max(0, now - lastFrame);
		lastFrame = now;
		float step = dt / fade;
		earLockWeight = Mth.clamp(earLockWeight + (earTargetId() == NO_TARGET ? -step : step), 0.0F, 1.0F);
		if (!Float.isNaN(targetYaw)) {
			earYaw += Mth.wrapDegrees(targetYaw - earYaw) * Math.min(1.0F, step);
		}
	}

	/**
	 * Client: how far its head is up to keep the nose out of the water, 0 to 1, eased over {@code fade} seconds: up while
	 * it floats at the surface, not under water or with its feet on the ground.
	 *
	 * @param now a continuous clock in seconds
	 */
	public float headUp(double now, float fade) {
		float step = Double.isNaN(headUpFrame) ? 1.0F : (float) Math.max(0, now - headUpFrame) / fade;
		headUpFrame = now;
		headUp = Mth.clamp(headUp + (isInWater() && !onGround() && !isUnderWater() ? step : -step), 0.0F, 1.0F);
		return headUp;
	}

	/** Client: the ear lock's weight, 0 to 1, from the last {@link #updateEarLock}. */
	public float earLockWeight() {
		return earLockWeight;
	}

	/** Client: the ear lock's eased yaw in degrees from the body's heading, from the last {@link #updateEarLock}. */
	public float earYaw() {
		return earYaw;
	}

	// --- Form -------------------------------------------------------------------------------------------------

	/** Both sides: which form of its card it is: {@link #MAIN}, {@link #YOUNG} or another of the card's. */
	public final String form() {
		return entityData.get(DATA_FORM);
	}

	/**
	 * Server: set before its routine starts, which gives the young their size. Every change of form comes through here,
	 * also growing up and loading, so a game overrides it for what else goes by the form, as an animal's strength.
	 */
	public void setForm(String form) {
		entityData.set(DATA_FORM, form);
	}

	public final boolean isYoung() {
		return form().equals(YOUNG);
	}

	/** Server: a young one gets this share of the grown one's size. */
	final void sizeYoung(double scale) {
		if (isYoung()) {
			getAttribute(Attributes.SCALE).setBaseValue(scale);
		}
	}

	/** Server: the form a young one grows into; a game that tells the sexes apart names its sex's. */
	protected String grownForm() {
		return MAIN;
	}

	/**
	 * Server: a young one becomes its {@link #grownForm} at its full size. Beside a wall or under a ceiling it moves over
	 * by as much as it gains, as the game's own growing bodies do. It keeps its drives and no longer follows its parent.
	 * False where the grown body has no room: whoever counts its age tries again later.
	 */
	public final boolean growUp() {
		EntityDimensions grown = super.getDefaultDimensions(getPose());
		AABB box = getBoundingBox();
		Vec3 centre = box.getCenter();
		double wider = Math.max(0, grown.width() - box.getXsize()) + 1.0E-6;
		double taller = Math.max(0, grown.height() - box.getYsize()) + 1.0E-6;
		Optional<Vec3> room = level().findFreePosition(this, Shapes.create(AABB.ofSize(centre, wider, taller, wider)),
				centre, grown.width(), grown.height(), grown.width());
		if (room.isEmpty()) {
			return false;
		}
		setForm(grownForm());
		parent = null;
		bornTo = null;
		getAttribute(Attributes.SCALE).setBaseValue(1);
		refreshDimensions();
		setPos(room.get().add(0, -grown.height() / 2, 0));
		return true;
	}

	/** Server: its mass in kilograms by its plan, null where that is not known: others then judge it by its box. */
	public @Nullable Double kilograms() {
		return null;
	}

	/** Server: whether it can climb a trunk and on into its crown. */
	final boolean climbsTrees() {
		return treeClimb != null && !treeClimb.low();
	}

	/** Higher where its way leads up two blocks at once, as only one of the cliffs is sent. */
	@Override
	protected float getJumpPower() {
		float jump = super.getJumpPower();
		return getNavigation() instanceof AimNavigation way && way.hops() ? Math.max(HOP, jump) : jump;
	}

	/**
	 * Server: whether it is at home on cliffs by its plan (its zone {@code cliff}): a slope hardly slows it, and it hops up
	 * two blocks.
	 */
	protected boolean sureFooted() {
		return false;
	}

	/** Blocks it drops in its run unhurt and at its pace by its plan ({@link Endurance#drop}), 0 for most. */
	private int drop() {
		return shape.endurance() == null ? 0 : shape.endurance().drop();
	}

	/**
	 * Its paths and runs lead down no deeper with a prey as its target: vanilla would trade health for it. A bird that
	 * walks as it has no room to fly gets off a tree or a ledge that way too, as it flutters down unhurt.
	 */
	@Override
	public int getMaxFallDistance() {
		return wings != null && !wings.aloft() && wings.isHemmedIn() ? AirSpace.FLUTTERS_DOWN
				: getComfortableFallDistance(0);
	}

	@Override
	protected int calculateFallDamage(double fallDistance, float damageModifier) {
		double deeper = Math.max(0, drop() - getAttributeValue(Attributes.SAFE_FALL_DISTANCE));
		return super.calculateFallDamage(fallDistance - deeper, damageModifier);
	}

	/** One that bounds down slopes keeps the pace it left a step at to the next; any other loses some of it to the air. */
	@Override
	protected float getFlyingSpeed() {
		return drop() > 0 && getDeltaMovement().y < 0 && runs()
				? (float) ((1 - AIR_KEEPS) * GROUND_SPEED / TICKS_PER_SECOND * getSpeed()) : super.getFlyingSpeed();
	}

	/** Server: how its plan says it defends itself in the form it has ({@code defence}); empty where that is not known. */
	protected Set<String> defences() {
		return Set.of();
	}

	/**
	 * Server: whether the hit it lands now, in {@link #doHurtTarget}, is that of a full stoop on an animal
	 * that is not too heavy for it. A game whose hits take a share of the prey's health can let that one kill.
	 */
	public final boolean strikesDown() {
		return strikesDown;
	}

	/**
	 * Server: names the parent of a young one, at its birth. It keeps to that one, wherever others are nearer, and is
	 * saved with it. With that one dead, or out of its sight range, it follows the nearest grown one
	 * of the form its plan names, else of any, as one never told does.
	 */
	public final void setBornTo(AnimatedMob parent) {
		bornTo = parent.getUUID();
	}

	/** Server: the parent named at its birth, null with none alive within these blocks. */
	final @Nullable AnimatedMob ownParent(double within) {
		return bornTo != null && level() instanceof ServerLevel server
				&& server.getEntity(bornTo) instanceof AnimatedMob own && own.isAlive() && distanceTo(own) <= within ? own : null;
	}

	/** Server: its owner from now on, saved with it; null sets it free. A new owner gets it standing. */
	public final void setOwner(@Nullable Player owner) {
		ownerId = owner == null ? null : owner.getUUID();
		sitting = false;
		if (owner != null) {
			setPersistenceRequired();
		}
	}

	/** Server: the player who owns it, online or not; null for a wild one. */
	public final @Nullable UUID ownerId() {
		return ownerId;
	}

	/** Server: tells it to sit or to stand up, saved with it. One without an owner takes no orders. */
	public final void setSitting(boolean sit) {
		sitting = sit && ownerId != null;
	}

	/** Server: whether it has been told to sit, whether or not it could yet. */
	public final boolean isSitting() {
		return sitting;
	}

	/** Server: the grown one this young one follows, null with none. */
	public final @Nullable AnimatedMob parent() {
		return parent;
	}

	final void parent(@Nullable AnimatedMob parent) {
		this.parent = parent;
	}

	/** No animal steers another it rides on: a carried young one leaves its parent its own will. */
	@Override
	public boolean canControlVehicle() {
		return false;
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		if (ride != null && passenger instanceof Player) {
			return ride.seat(passenger);
		}
		return passenger instanceof AnimatedMob young ? CarriedYoung.seat(this, dimensions.height(), young.getBbHeight())
				: super.getPassengerAttachmentPoint(passenger, dimensions, scale);
	}

	// --- On its owner's shoulder ({@link Owned}) --------------------------------------------------------------

	private boolean onShoulder() {
		return getVehicle() instanceof Player;
	}

	@Override
	public Vec3 getVehicleAttachmentPoint(Entity vehicle) {
		return vehicle instanceof Player owner ? Owned.seat(this, owner) : super.getVehicleAttachmentPoint(vehicle);
	}

	/** However it gets off, also as its owner leaves or changes dimension. */
	@Override
	public void stopRiding() {
		Player owner = getVehicle() instanceof Player player ? player : null;
		super.stopRiding();
		if (owner != null && !level().isClientSide()) {
			// The game's own place is on top of their head, which a low ceiling takes up.
			setPos(owner.position());
			Owned.tell(owner);
		}
	}

	/** Else its owner could be left with a parrot in their crosshair, and it would suffocate along a wall. */
	@Override
	public boolean isPickable() {
		return !onShoulder() && super.isPickable();
	}

	/** Its wearer's sweeping blow takes all around its target, the shoulder included. */
	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return onShoulder() && source.getEntity() == getVehicle() || super.isInvulnerableTo(level, source);
	}

	@Override
	public boolean isInWall() {
		return !onShoulder() && super.isInWall();
	}

	/** Client: as the game's own, its wearer does not see it in first person. */
	@Override
	public boolean shouldRender(double x, double y, double z) {
		return !(getVehicle() instanceof Player owner && owner.isLocalPlayer()
				&& owner.getEyePosition().distanceToSqr(x, y, z) < 1) && super.shouldRender(x, y, z);
	}

	/** Client: as the game's own, which goes by the size of the body's box; a flier is seen as far as its wings are wide. */
	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		double seen = shape.wings() == null ? 0 : shape.wings().span() * SEEN * getViewScale();
		return distance < seen * seen || super.shouldRenderAtSqrDistance(distance);
	}

	/** A passenger is left out of its chunk's save and a player has no chunk to be in, so it saves itself. */
	@Override
	public boolean shouldBeSaved() {
		return onShoulder() ? getRemovalReason() == null || getRemovalReason().shouldSave() : super.shouldBeSaved();
	}

	@Override
	public boolean save(ValueOutput output) {
		return onShoulder() ? saveAsPassenger(output) : super.save(output);
	}

	/** Server: whether young follow this mob now or ride on it ({@code with_young}). */
	public final boolean withYoung() {
		return !young().isEmpty();
	}

	/** Server: the young that follow this mob now or ride on it, and its own that have not come to follow anyone yet. */
	final List<AnimatedMob> young() {
		return level().getEntitiesOfClass(AnimatedMob.class, getBoundingBox().inflate(YOUNG_NEAR),
				o -> o.isAlive() && o.isYoung() && isParentOf(o));
	}

	/** Server: whether {@code other} follows this mob as its parent, or is its own and follows no one yet. */
	final boolean isParentOf(AnimatedMob other) {
		return other.parent == null ? getUUID().equals(other.bornTo) : other.parent == this;
	}

	// --- Its carried kill -------------------------------------------------------------------------------------

	/** The carcass it has in its jaws, null for none. */
	public @Nullable Carcass inJaws() {
		return jaws != null && !jaws.isRemoved() && jaws.holder() == this ? jaws : null;
	}

	/** Server: draws {@code type} in its mouth, a catch that never was an entity; null puts it down. */
	public void carryCatch(@Nullable EntityType<?> type) {
		entityData.set(DATA_CARRIED, type == null ? "" : EntityType.getKey(type).toString());
	}

	/** What the kill or catch in its mouth was, null while it carries none. */
	public @Nullable EntityType<?> carried() {
		Carcass kill = inJaws();
		if (kill != null) {
			return kill.preyType();
		}
		String id = entityData.get(DATA_CARRIED);
		return id.isEmpty() ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).orElse(null);
	}

	// --- Save -------------------------------------------------------------------------------------------------

	/**
	 * Server: the factory that owns this form's plan. Return the factory from {@link AnimalRoutines#ground}
	 * unchanged to preserve a low body that has woken but still cannot stand. No routine starts during loading.
	 */
	protected AnimalRoutine.@Nullable Factory savedPoseFactory() {
		return null;
	}

	private void saveLowRest(ValueOutput output) {
		if (!GroundMovement.TRIAL || loweredFor == null || !lowered()
				|| !loweredFor.equals(AnimalRoutines.restClip(this, savedPoseFactory()))) {
			return;
		}
		var saved = output.child(TAG_LOW_REST);
		saved.putString("Type", EntityType.getKey(getType()).toString());
		saved.putString("Form", form());
		saved.putString("Clip", loweredFor);
		saved.putFloat("Standing", shape.height());
		saved.putFloat("Height", shape.holdHeight(loweredFor));
	}

	private void restoreLowRest(ValueInput saved) {
		String name = AnimalRoutines.restClip(this, savedPoseFactory());
		if (name == null || !name.equals(saved.getStringOr("Clip", ""))
				|| !form().equals(saved.getStringOr("Form", ""))
				|| !EntityType.getKey(getType()).toString().equals(saved.getStringOr("Type", ""))) {
			return;
		}
		float low = shape.holdHeight(name);
		if (!(low > 0 && low < shape.height()) || shape.height() != saved.getFloatOr("Standing", -1)
				|| low != saved.getFloatOr("Height", -1)
				|| rig.clips().stream().noneMatch(c -> c.name().equals(name) && c.play() == Clip.Play.ACTION && c.hasLoop())) {
			return;
		}
		// Restore dimensions alone. The regular standing check runs again on the first tick.
		loweredFor = name;
		entityData.set(DATA_HEIGHT_SCALE, low / shape.height());
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		Clip action = action();
		if (action != null && action.hasLoop() && isHeld()) {
			output.putString(TAG_HELD_ACTION, action.name());
		} else {
			saveLowRest(output);
		}
		if (!form().equals(MAIN)) {
			output.putString(TAG_FORM, form());
		}
		if (bornTo != null) {
			output.store(TAG_BORN_TO, UUIDUtil.CODEC, bornTo);
		}
		if (ownerId != null) {
			output.store(TAG_OWNER, UUIDUtil.CODEC, ownerId);
			output.putBoolean(TAG_SITTING, sitting);
		}
		if (ride != null) {
			output.putInt(TAG_PATIENCE, ride.patience);
		}
		if (pack != null) {
			pack.save(output);
		}
		DyeColor dye = dyeColor();
		if (dye != null) {
			output.store(TAG_DYE, DyeColor.CODEC, dye);
		}
		output.storeNullable(TAG_SURFACE, Surface.CODEC, surface());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setForm(input.getString(TAG_FORM).orElse(MAIN));
		bornTo = input.read(TAG_BORN_TO, UUIDUtil.CODEC).orElse(null);
		ownerId = input.read(TAG_OWNER, UUIDUtil.CODEC).orElse(null);
		sitting = input.getBooleanOr(TAG_SITTING, false);
		if (ride != null) {
			ride.patience = input.getIntOr(TAG_PATIENCE, 0);
		}
		if (pack != null) {
			pack.load(input);
		}
		setDyeColor(input.read(TAG_DYE, DyeColor.CODEC).orElse(null));
		setSurface(input.read(TAG_SURFACE, Surface.CODEC).orElse(null), 0);
		var held = input.getString(TAG_HELD_ACTION);
		held.ifPresent(name -> {
			Clip action = rig.clips().stream().filter(c -> c.name().equals(name)).findFirst().orElse(null);
			if (action != null && action.play() == Clip.Play.ACTION && action.hasLoop()) {
				startAt(action, level().getGameTime() - ticks(action.loopStart()));
				reportedPhase = phase();
				shapeFor(action, reportedPhase);
			}
		});
		if (GroundMovement.TRIAL && held.isEmpty()) {
			input.child(TAG_LOW_REST).ifPresent(this::restoreLowRest);
		}
	}

	// --- Shape ------------------------------------------------------------------------------------------------

	/** The mob's hit shape. */
	public final BodyShape shape() {
		return shape;
	}

	/** Its kind's own breath; the game's until the constructor has given it a shape. */
	@Override
	public int getMaxAirSupply() {
		return shape == null ? super.getMaxAirSupply() : shape.breath();
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		EntityDimensions standing = super.getDefaultDimensions(pose);
		float scale = entityData.get(DATA_HEIGHT_SCALE);
		return scale == 1.0F ? standing : standing.scale(1.0F, scale);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_HEIGHT_SCALE.equals(accessor)) {
			refreshDimensions();
		}
	}

	/**
	 * Server: lowers the box while an action with a height holds, and stands it up in any other phase; gives the hit
	 * parts the places the action has for them while it holds, and their own in any other phase.
	 */
	private void shapeFor(Clip action, Phase phase) {
		boolean moves = phase == Phase.HOLD && shape.movesParts(action.name());
		entityData.set(DATA_PARTS_ACTION, (byte) (moves ? rig.indexOf(action) + 1 : 0));
		float hold = phase == Phase.HOLD ? shape.holdHeight(action.name()) : Float.NaN;
		if (Float.isNaN(hold)) {
			standUp();
		} else {
			loweredFor = hold < shape.height() ? action.name() : null;
			entityData.set(DATA_HEIGHT_SCALE, hold / shape.height());
		}
	}

	/** Server: back to the standing height if the standing box is free of blocks; otherwise it stays low for now. */
	private void standUp() {
		if (!lowered()) {
			return;
		}
		AABB standing = super.getDefaultDimensions(getPose()).scale(getScale()).makeBoundingBox(position());
		if (level().noCollision(this, standing)) {
			loweredFor = null;
			entityData.set(DATA_HEIGHT_SCALE, 1.0F);
		}
	}

	/** A low hold may have ended before there is room for the standing body. */
	boolean lowered() {
		return entityData.get(DATA_HEIGHT_SCALE) != 1.0F;
	}

	/**
	 * The hit-only parts of the shape (none for a short body), placed along the body's facing at the box's scale and
	 * height, where the action holding has them ({@link BodyShape#place}); on a {@link #surface} along that. Placed anew
	 * only when the box, the body's facing, that action or the surface changed since the last call.
	 */
	public final List<AABB> hitParts() {
		if (!shape.hasParts()) {
			return List.of();
		}
		AABB box = getBoundingBox();
		byte action = entityData.get(DATA_PARTS_ACTION);
		byte packed = entityData.get(DATA_SURFACE);
		if (box != partsBox || yBodyRot != partsYaw || action != partsAction || packed != partsSurface) {
			Surface surface = surface();
			hitParts = surface != null
					? shape.place(surface, surface.ground(position(), bodyLength(), getBbWidth()), bodyScale())
					: shape.place((box.minX + box.maxX) / 2.0, box.minY, (box.minZ + box.maxZ) / 2.0, yBodyRot,
							box.getXsize() / shape.side(), box.getYsize(),
							action == 0 ? null : rig.clips().get(action - 1).name());
			partsSurface = packed;
			partsBox = box;
			partsYaw = yBodyRot;
			partsAction = action;
		}
		return hitParts;
	}
}
