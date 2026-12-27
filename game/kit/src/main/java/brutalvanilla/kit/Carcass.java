package brutalvanilla.kit;

import brutalvanilla.kit.PredatorFeedDriver.Seen;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SteppedInterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What is seen of a hunter's kill: the prey on its side where it fell, drawn by its own renderer with all it showed
 * (form, size, wool), smaller the more of it is eaten. It takes the place of the prey the tick that dies, so the game's
 * red fall and puff never show. Whose kill it is, who shares it and how long a meal takes stay with the hunters'
 * drivers, through {@link Remains}; without its carcass a kill is a place as before.
 *
 * <p>A carcass lies while somebody keeps it, which it asks once a second: the hunters whose kill it is, else the animals
 * near that go for it ({@link FoodSignal.Holder#goesFor}). Eaten up, or left for {@link #ABANDONED}, it shrinks away.
 *
 * <p>In a hunter's jaws ({@link #hold}) that hunter's renderer draws it, so the way there sends nothing; the carcass
 * itself follows once a second. In water it sinks for its first second, as the game's dead do, and then hangs there, so
 * a hunter finds it no deeper than its prey died.
 */
public final class Carcass extends Entity {
	private static final int SECOND = 20;
	/** Ticks a fresh one takes to fall onto its side, as the game's dead, and an eaten one to shrink away. */
	public static final int FALL = 10, VANISH = SECOND;
	/** Provisional: ticks one lies that nobody keeps, and ticks one animal that comes to such a one takes to eat it up. */
	public static final int ABANDONED = 60 * SECOND, EATEN_BY_COMER = 60 * SECOND;
	/** Its size, as a share of its prey's, just before the last of it is eaten. */
	private static final float SMALLEST = 0.4F;
	/** The steps its size is sent in. */
	private static final int STEPS = 32;
	/** Blocks around it an animal that goes for it keeps it. */
	private static final double KEEPERS = 8;
	private static final double GRAVITY = 0.08, AIR_DRAG = 0.98, GROUND_DRAG = 0.6 * 0.91;
	private static final double WATER_DRAG = 0.8, WATER_GRAVITY = 0.005;
	private static final int NO_HOLDER = 0;
	/** Degrees it is turned to the hunter that has it in its jaws. */
	private static final float ACROSS = 90;
	/** Share of the way to where it is dragged that it comes nearer in a tick. */
	private static final double FOLLOWS = 0.5;
	/** Blocks it is taken back towards its holder at a time where it has no room to be set down. */
	private static final double BACK = 0.25;

	private static final StreamCodec<RegistryFriendlyByteBuf, EntityType<?>> TYPE_CODEC =
			ByteBufCodecs.registry(Registries.ENTITY_TYPE);
	private static final int LOOK_END = 255;

	/** The prey as clients draw it: its type and every synched value it had that is not the default. */
	private record Body(EntityType<?> type, List<SynchedEntityData.DataValue<?>> look) {
		static final StreamCodec<RegistryFriendlyByteBuf, Body> CODEC = StreamCodec.of((out, body) -> {
			TYPE_CODEC.encode(out, body.type);
			body.look.forEach(value -> value.write(out));
			out.writeByte(LOOK_END);
		}, in -> {
			EntityType<?> type = TYPE_CODEC.decode(in);
			List<SynchedEntityData.DataValue<?>> look = new ArrayList<>();
			for (int id = in.readUnsignedByte(); id != LOOK_END; id = in.readUnsignedByte()) {
				if (look.size() >= LOOK_END) {
					throw new DecoderException("more synched values than an entity can have");
				}
				look.add(SynchedEntityData.DataValue.read(in, id));
			}
			return new Body(type, List.copyOf(look));
		});

		static Body of(LivingEntity prey) {
			List<SynchedEntityData.DataValue<?>> look = prey.getEntityData().getNonDefaultValues();
			return new Body(prey.getType(), look == null ? List.of() : look);
		}
	}

	private static final Identifier ID = Identifier.fromNamespaceAndPath("brutalvanilla-kit", "carcass");
	private static final EntityDataSerializer<Body> BODY = EntityDataSerializer.forValueType(Body.CODEC);
	private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, ID);
	public static final EntityType<Carcass> TYPE = EntityType.Builder.<Carcass>of(Carcass::new, MobCategory.MISC)
			.sized(1, 1).clientTrackingRange(10).noSummon().build(KEY);

	private static final EntityDataAccessor<Body> DATA_BODY = SynchedEntityData.defineId(Carcass.class, BODY);
	/** What is left of it in {@link #STEPS}; negative once it shrinks away. */
	private static final EntityDataAccessor<Byte> DATA_LEFT =
			SynchedEntityData.defineId(Carcass.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Integer> DATA_HOLDER =
			SynchedEntityData.defineId(Carcass.class, EntityDataSerializers.INT);

	/** Server: the prey, out of the world, for its save; null for a carcass that is not set up. */
	private @Nullable LivingEntity prey;
	private EntityDimensions size = EntityDimensions.scalable(1, 1);
	/** Server: the share of it left, and the tick it was last eaten from. */
	private double left = 1;
	private int eatenAt = -1;
	/** Server: the hunters whose kill it is, ticks nobody has kept it, whether it is eaten up, and ticks it has shrunk away. */
	private final List<Remains> keepers = new ArrayList<>();
	private int unkept;
	private boolean over;
	private int vanishing;
	/** Server: whether it has come to rest, and ticks it has sunk. */
	private boolean rests;
	private int sunk;
	private @Nullable AnimatedMob holder;
	/** Server: where a hunter drags it to in this tick, null for none. */
	private @Nullable Vec3 dragged;

	/** Client: what it is drawn as, never in the level: the client's own prey as it stood, or one made from the synched body. */
	public @Nullable LivingEntity standIn;
	/** Client: the prey's trunk as drawn, measured by its renderer once: blocks from its feet to its middle, half its thickness. */
	public float trunkMiddle = Float.NaN, trunkHalf;
	/** Client: whether it fell just now, so that it is seen to. */
	private boolean fresh;
	private float shown = 1, shownBefore = 1;
	/** Client: what its size loses a tick as it shrinks away. */
	private float fade;

	public Carcass(EntityType<? extends Carcass> type, Level level) {
		super(type, level);
	}

	/** Registers the entity and its synched body. */
	static void register() {
		FabricEntityDataRegistry.register(ID, BODY);
		Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, TYPE);
	}

	/**
	 * Server: the carcass of prey a hunter has just killed, which leaves the world in this same tick; null for a player,
	 * whose body is the player's.
	 */
	static @Nullable Carcass of(LivingEntity prey) {
		if (prey instanceof Player || prey.isRemoved() || !(prey.level() instanceof ServerLevel level)) {
			return null;
		}
		var carcass = new Carcass(TYPE, level);
		carcass.is(prey);
		carcass.snapTo(prey.getX(), prey.getY(), prey.getZ(), prey.yBodyRot, 0);
		carcass.setDeltaMovement(prey.getDeltaMovement());
		if (!level.addFreshEntity(carcass)) {
			return null;
		}
		prey.remove(RemovalReason.KILLED);
		return carcass;
	}

	/** Server: the nearest carcass within this many blocks of a place that passes, null with none. */
	static @Nullable Carcass near(Level level, Vec3 at, double within, Predicate<Carcass> which) {
		Carcass nearest = null;
		for (Carcass one : level.getEntitiesOfClass(Carcass.class, AABB.ofSize(at, 2 * within, 2 * within, 2 * within),
				c -> c.vanishing == 0 && !c.over && which.test(c))) {
			if (nearest == null || one.distanceToSqr(at) < nearest.distanceToSqr(at)) {
				nearest = one;
			}
		}
		return nearest;
	}

	/**
	 * Server: the bodies within so many blocks of a place that no hunter keeps, lying for any meat eater, as a site
	 * reports its carcasses ({@link GroundSite#carcasses}). One a hunter keeps, the others find through that hunter
	 * ({@link FoodSignal}).
	 */
	public static List<Seen> free(Level level, Vec3 from, double within, Function<Vec3, String> zone) {
		return level.getEntitiesOfClass(Carcass.class, AABB.ofSize(from, 2 * within, 2 * within, 2 * within),
				c -> c.vanishing == 0 && !c.over && c.position().closerThan(from, within)
						&& c.keepers.stream().noneMatch(keeper -> keeper.keeps(c)))
				.stream()
				.map(c -> new Seen(c.getId(), c.getX(), c.getY(), c.getZ(), zone.apply(c.position()), false, false))
				.toList();
	}

	private void is(LivingEntity prey) {
		this.prey = prey;
		entityData.set(DATA_BODY, Body.of(prey));
		sizeOf(prey);
	}

	/** On its side a body is as high as it was wide. */
	private void sizeOf(LivingEntity prey) {
		size = EntityDimensions.scalable(prey.getBbWidth(), Math.min(prey.getBbWidth(), prey.getBbHeight()));
		refreshDimensions();
	}

	/** Whether this was that entity; false for every one after a reload. */
	boolean was(Entity prey) {
		return this.prey == prey;
	}

	/** What the prey was. */
	public EntityType<?> preyType() {
		return entityData.get(DATA_BODY).type();
	}

	// --- Being kept and eaten ----------------------------------------------------------------------------------

	/** Server: it is this hunter's kill, for as long as {@link Remains#keeps} says. */
	void keep(Remains keeper) {
		keepers.add(keeper);
		unkept = 0;
	}

	/** Server: whether a hunter of this species keeps it. */
	boolean isKillOf(EntityType<?> species) {
		return keepers.stream().anyMatch(keeper -> keeper.isOf(species) && keeper.keeps(this));
	}

	/** Server, each tick of a meal: it goes down evenly to this share of it, over the ticks the meal still takes. */
	void eatenTo(double share, int ticksLeft) {
		if (eatenAt != tickCount) {
			// More than one at it eat no faster.
			eatenAt = tickCount;
			eat((left - share) / Math.max(1, ticksLeft));
		}
	}

	private void eat(double share) {
		left = Mth.clamp(left - Math.max(0, share), 0, 1);
		if (vanishing == 0) {
			entityData.set(DATA_LEFT, (byte) Math.ceil(left * STEPS));
		}
	}

	/** The share of it that is left. */
	public double left() {
		return left;
	}

	/** Server: it is eaten up, and shrinks away once nobody else keeps it. */
	void finish() {
		over = true;
	}

	/** Whether it is on its way out of the world. */
	public boolean vanishes() {
		return entityData.get(DATA_LEFT) < 0;
	}

	// --- In a hunter's jaws ------------------------------------------------------------------------------------

	/** Server: this animal has it in its jaws now. */
	void hold(AnimatedMob by) {
		if (holder != by) {
			holder = by;
			by.jaws = this;
			entityData.set(DATA_HOLDER, by.getId());
			moveToHolder(atMouth(by));
		}
	}

	/** Server: its holder lets go of it, as near before its mouth as it has room and ground, at worst where it stands. */
	void letGo() {
		double ahead = atMouth(holder);
		moveToHolder(ahead);
		while (ahead > 0 && !fits()) {
			ahead = Math.max(0, ahead - BACK);
			moveToHolder(ahead);
		}
		release();
	}

	private boolean fits() {
		return level().noCollision(this) && supported();
	}

	private void release() {
		if (holder.jaws == this) {
			holder.jaws = null;
		}
		holder = null;
		entityData.set(DATA_HOLDER, NO_HOLDER);
		setDeltaMovement(Vec3.ZERO);
		rests = false;
	}

	/** Blocks from its middle an animal has it before its mouth; on land no further than one eats from. */
	private static double atMouth(AnimatedMob by) {
		return by.isInWater() ? by.bodyLength() / 2 : Math.min(by.bodyLength() / 2, PredatorFeed.AT_FOOD - 0.1);
	}

	/** To this many blocks before its holder's middle, across it. */
	private void moveToHolder(double ahead) {
		AnimatedMob by = holder();
		setPos(by.position().add(Vec3.directionFromRotation(0, by.yBodyRot).scale(ahead)));
		setYRot(by.yBodyRot + ACROSS);
		setDeltaMovement(Vec3.ZERO);
	}

	/** The animal that has it in its jaws, null for one that lies. */
	public @Nullable AnimatedMob holder() {
		return level().isClientSide() ? level().getEntity(entityData.get(DATA_HOLDER)) instanceof AnimatedMob by ? by : null
				: holder;
	}

	// --- Each tick ---------------------------------------------------------------------------------------------

	/** Not the game's own tick of an entity: it neither burns, drowns, floats with a current nor steps on anything. */
	@Override
	public void tick() {
		if (level().isClientSide()) {
			clientTick();
			return;
		}
		if (vanishing > 0) {
			if (++vanishing > VANISH) {
				discard();
			}
			return;
		}
		boolean second = tickCount % SECOND == 0;
		if (second) {
			unkept = kept() ? 0 : unkept + SECOND;
			if (over && unkept > 0 || unkept >= ABANDONED) {
				vanishing = 1;
				entityData.set(DATA_LEFT, (byte) -1);
			}
		}
		if (holder != null) {
			if (holder.isRemoved() || !holder.isAlive()) {
				release();
			} else if (second) {
				moveToHolder(atMouth(holder));
			}
		} else if (!rests || second && !supported()) {
			fall();
		}
	}

	/** Whether a hunter keeps it. With none, those near that go for it do, and eat it up when they are at it. */
	private boolean kept() {
		keepers.removeIf(keeper -> !keeper.keeps(this));
		if (!keepers.isEmpty() || over) {
			return !keepers.isEmpty();
		}
		List<AnimatedMob> comers = level().getEntitiesOfClass(AnimatedMob.class, getBoundingBox().inflate(KEEPERS),
				o -> o.isAlive() && o.goesFor(getId()));
		for (AnimatedMob comer : comers) {
			if (comer.distanceTo(this) <= PredatorFeed.AT_FOOD + 0.5) {
				eat((double) SECOND / EATEN_BY_COMER);
			}
		}
		over = left == 0;
		return !comers.isEmpty();
	}

	/** Server: whether it has come to rest. */
	boolean rests() {
		return rests;
	}

	/** Server: for its next tick it goes along over the ground to this place. */
	void dragTo(Vec3 place) {
		dragged = place;
		rests = false;
	}

	private boolean inWater() {
		return level().getFluidState(blockPosition()).is(FluidTags.WATER);
	}

	private boolean supported() {
		return inWater() || !level().noCollision(this, getBoundingBox().move(0, -0.1, 0));
	}

	/** One tick of its fall or slide, at the game's rates, until it lies or has sunk for a second. */
	private void fall() {
		Vec3 now = getDeltaMovement();
		boolean wet = inWater();
		if (wet) {
			now = now.scale(WATER_DRAG).add(0, -WATER_GRAVITY, 0);
		} else {
			double drag = onGround() ? GROUND_DRAG : 0.91;
			now = new Vec3(now.x * drag, (now.y - GRAVITY) * AIR_DRAG, now.z * drag);
		}
		if (dragged != null) {
			now = new Vec3(FOLLOWS * (dragged.x - getX()), now.y, FOLLOWS * (dragged.z - getZ()));
			dragged = null;
		}
		setDeltaMovement(now);
		move(MoverType.SELF, now);
		sunk = wet ? sunk + 1 : 0;
		rests = wet ? sunk >= SECOND : onGround() && getDeltaMovement().horizontalDistanceSqr() < 1.0E-4;
		if (rests) {
			setDeltaMovement(Vec3.ZERO);
		}
		checkBelowWorld();
	}

	private void clientTick() {
		shownBefore = shown;
		float goal = goal();
		if (goal > 0) {
			shown = Mth.lerp(0.1F, shown, goal);
		} else {
			// Evenly, and gone before the server takes it away.
			fade = fade > 0 ? fade : shown / (VANISH - 2);
			shown = Math.max(0, shown - fade);
		}
		AnimatedMob by = holder();
		if (by != null) {
			by.jaws = this;
			moveToHolder(atMouth(by));
			getInterpolation().cancel();
		}
	}

	private float goal() {
		byte steps = entityData.get(DATA_LEFT);
		return steps < 0 ? 0 : SMALLEST + (1 - SMALLEST) * steps / STEPS;
	}

	/** Server: blocks from its middle to its edge in this direction, at the size it is drawn at. */
	double extent(Vec3 towards) {
		double length = prey instanceof AnimatedMob animal ? animal.bodyLength() : size.width();
		return goal() * AnimatedMob.extent(length, size.width(), getYRot(), towards);
	}

	/** Client: its size as a share of its prey's. */
	public float shownSize(float partialTicks) {
		return Mth.lerp(partialTicks, shownBefore, shown);
	}

	/** Client: how far it has fallen onto its side, 0 to 1; it falls faster and faster, as the game's dead. */
	public float fallen(float partialTicks) {
		return fresh ? Mth.square(Math.min(1, (tickCount + partialTicks) / FALL)) : 1;
	}

	// --- To clients --------------------------------------------------------------------------------------------

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(DATA_BODY, new Body(TYPE, List.of()));
		entityData.define(DATA_LEFT, (byte) STEPS);
		entityData.define(DATA_HOLDER, NO_HOLDER);
	}

	/** A fresh one names its prey, which clients still have. */
	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
		return new ClientboundAddEntityPacket(this, serverEntity, prey != null && tickCount <= 1 ? prey.getId() : 0);
	}

	/** Takes the client's own prey over, just where and as it stood when it died. */
	@Override
	public void recreateFromPacket(ClientboundAddEntityPacket packet) {
		super.recreateFromPacket(packet);
		fresh = packet.getData() != 0;
		if (fresh && level().getEntity(packet.getData()) instanceof LivingEntity prey) {
			standIn = prey;
		}
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (!level().isClientSide()) {
			return;
		}
		if (DATA_BODY.equals(accessor)) {
			Body body = entityData.get(DATA_BODY);
			if (standIn == null || standIn.getType() != body.type()) {
				standIn = body.type().create(level(), EntitySpawnReason.LOAD) instanceof LivingEntity made ? made : null;
				if (standIn != null) {
					standIn.getEntityData().assignValues(body.look());
					standIn.setYBodyRot(getYRot());
					standIn.yBodyRotO = getYRot();
					standIn.setYHeadRot(getYRot());
					standIn.yHeadRotO = getYRot();
					// It never enters the level, which would give it one, and the game's renderer asks for it.
					standIn.setId(getId());
				}
			}
			if (standIn != null) {
				// Dead to its renderer, so it plays no idle.
				standIn.setHealth(0);
				sizeOf(standIn);
			}
		} else if (DATA_LEFT.equals(accessor) && tickCount == 0) {
			shown = shownBefore = goal();
		}
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return SteppedInterpolationHandler.create(this);
	}

	// --- What the game asks of an entity -----------------------------------------------------------------------

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		// The game asks once before this class has its fields.
		return size == null ? super.getDimensions(pose) : size;
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	public boolean isAttackable() {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		if (prey != null) {
			ValueOutput saved = output.child("prey");
			saved.putString("id", EntityType.getKey(prey.getType()).toString());
			prey.saveWithoutId(saved);
		}
		output.putDouble("left", left);
		output.putInt("unkept", unkept);
		output.putBoolean("over", over);
	}

	/** One whose prey this game does not know is not kept. */
	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		left = input.getDoubleOr("left", 1);
		unkept = input.getIntOr("unkept", 0);
		over = input.getBooleanOr("over", false);
		if (EntityType.create(input.childOrEmpty("prey"), level(), new EntitySpawnRequest(EntitySpawnReason.LOAD, false))
				.orElse(null) instanceof LivingEntity prey) {
			prey.setHealth(0);
			is(prey);
			eat(0);
		} else {
			discard();
		}
	}
}
