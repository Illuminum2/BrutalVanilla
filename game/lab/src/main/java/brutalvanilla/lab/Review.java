package brutalvanilla.lab;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A review on one stage: a tester goes through the scenes and answers their questions yes or no, with notes, and ships
 * when done; an agent reads what they said in the review's folder ({@link ReviewFolder}) and may replace the scenes
 * with its own file there, which the review picks up within a second (a broken file is reported and the scenes stay).
 * Showing a scene builds its stage, puts a fresh animal on it, places the tester at the scene's camera and runs the
 * setup, its waits over the following ticks. A new scene file starts a new round: the counts and the ship start over.
 *
 * <p>In the lab's world one review runs ({@link #start}); the client's keys act on it through {@link #submit} and its
 * panel shows {@link #published()}. Tests make their own on their own stage and folder, through the public
 * constructor and {@link #tick}. Everything but {@link #published()} and {@link #submit} runs on the server thread.
 */
public final class Review {
	/** After 30 s a wait gives way to the next step, but a failed expectation stops the setup. */
	private static final int WAIT_LIMIT = 600;
	/** How often the scene file and stray animals are checked, and the state file written at most. */
	private static final int CHECK_TICKS = 20;
	private static final int NOTICE_TICKS = 100;
	/** Marks the review's own animals, so one the tester summons is left alone. */
	private static final String TAG = "brutalvanilla_lab_review";
	private static final float ANIMAL_YAW = -90.0F;
	private static final double EYE_HEIGHT = 1.62;
	private static final double LOOK_HEIGHT = 0.9;
	private static final String DEFAULT_SOURCE = "default";

	private static @Nullable Review running;
	private static volatile @Nullable View published;

	private final ServerLevel level;
	private final BlockPos centre;
	private final ReviewFolder folder;
	private List<Scene> scenes = List.of();
	private String source = DEFAULT_SOURCE;
	private @Nullable String error;
	private @Nullable String fileStamp;
	private int sceneIndex;
	private int questionIndex;
	private @Nullable LabAnimal animal;
	private int step;
	private int stepTicks;
	private @Nullable String failure;
	private final Set<String> answered = new HashSet<>();
	private boolean shipped;
	private @Nullable ServerPlayer tester;
	private @Nullable String notice;
	private int noticeUntil;
	private int ticks;
	/** When the scene shown started. */
	private int sceneStart;
	/** The first step of the scene's setup that was given up or could not be done. */
	private @Nullable String problem;
	private @Nullable Decision lastDecision;
	private @Nullable String lastState;
	private int lastStateWrite = -CHECK_TICKS;

	/**
	 * What the review shows now, for the panel and the state file.
	 *
	 * @param scene    the scene shown
	 * @param question the question to answer, null once the scene's are all answered
	 * @param setUp    whether the scene's setup has run through
	 * @param mob      the animal's state
	 * @param scenes   where the scenes come from, and the problem with the agent's file if it is broken
	 * @param tester   whether a tester is in the world, and who
	 * @param answered questions answered in this round
	 * @param open     questions not answered yet in this round
	 * @param shipped  whether the tester shipped this round
	 * @param notice   a short message to the tester, null with none
	 */
	public record View(SceneView scene, @Nullable QuestionView question, boolean setUp, MobState mob,
			ScenesView scenes, TesterView tester, int answered, int open, boolean shipped, @Nullable String notice) {
	}

	/** The scene shown, number {@code number} of {@code count}. */
	public record SceneView(String id, String title, String what, int number, int count) {
	}

	/** The question to answer, number {@code number} of the scene's {@code count}. */
	public record QuestionView(String id, String text, int number, int count) {
	}

	/** Where the scenes come from ({@code default} or the agent's file), and its problem, null with none. */
	public record ScenesView(String source, @Nullable String error) {
	}

	public record TesterView(boolean present, @Nullable String name) {
	}

	/** What the feedback file holds per line; {@code kind} is {@code answer}, {@code note} or {@code ship}. */
	private record Entry(String kind, String scene, @Nullable String question, @Nullable String text,
			@Nullable String answer, @Nullable String note, String time, @Nullable String player, MobState mob) {
	}

	/** A change of what the animal has chosen, {@code tick} ticks into the scene; a line of the decision log. */
	private record Decision(String scene, String mob, int tick, String behaviour, String reason,
			@Nullable String action) {
		boolean sameChoice(@Nullable Decision other) {
			return other != null && behaviour.equals(other.behaviour) && reason.equals(other.reason);
		}
	}

	/** Builds the review's first scene on the pad whose centre grass block is {@code centre}. */
	public Review(ServerLevel level, BlockPos centre, Path folder) {
		this.level = level;
		this.centre = centre;
		this.folder = new ReviewFolder(folder);
		this.folder.clearDecisions();
		loadScenes();
		show(0, false);
	}

	// --- In the lab's world -----------------------------------------------------------------------------------

	/** Starts the review of the lab's world, its pad centred on the world spawn. */
	static void start(MinecraftServer server) {
		ServerLevel level = server.overworld();
		running = new Review(level, level.getRespawnData().pos().below(),
				FabricLoader.getInstance().getGameDir().resolve(ReviewFolder.NAME));
	}

	static void stop() {
		if (running != null) {
			running.close();
		}
		running = null;
		published = null;
	}

	static @Nullable Review running() {
		return running;
	}

	/** Client of the lab's world: what its review shows now, null without one. */
	public static @Nullable View published() {
		return published;
	}

	/** Client of the lab's world: does {@code action} on its review, on the server thread. */
	public static void submit(MinecraftServer server, Consumer<Review> action) {
		server.execute(() -> {
			if (running != null) {
				action.accept(running);
			}
		});
	}

	static void tickRunning() {
		if (running != null) {
			running.tick();
			published = running.view();
		}
	}

	// --- The tester ---------------------------------------------------------------------------------------------

	/** A tester came into the world: they are placed at the scene; the panel shows them the keys. */
	public void join(ServerPlayer player) {
		tester = player;
		place();
	}

	/** The tester left the world. */
	void leave(ServerPlayer player) {
		if (player == tester) {
			tester = null;
			writeState(true);
		}
	}

	public void previous() {
		show(Math.floorMod(sceneIndex - 1, scenes.size()), true);
	}

	public void next() {
		show((sceneIndex + 1) % scenes.size(), true);
	}

	/** Shows the scene again from the start, the tester staying where they are. */
	public void replay() {
		show(sceneIndex, false);
	}

	/** Records the answer to the question and moves to the next, or to the next scene after the scene's last. */
	public void answer(boolean yes) {
		Scene scene = scenes.get(sceneIndex);
		if (questionIndex == scene.questions().size()) {
			tell("This scene's questions are answered; pick another scene.");
			return;
		}
		Scene.Question question = scene.questions().get(questionIndex);
		if (!record("answer", question, yes ? "yes" : "no", null)) {
			return;
		}
		answered.add(key(scene, question));
		questionIndex++;
		if (questionIndex < scene.questions().size()) {
			tell("Recorded " + (yes ? "yes" : "no") + ".");
		} else if (sceneIndex + 1 < scenes.size()) {
			show(sceneIndex + 1, true);
			tell("Recorded " + (yes ? "yes" : "no") + ". Next scene.");
		} else {
			tell("Recorded " + (yes ? "yes" : "no") + ". That was the last scene: ship when you are done.");
		}
	}

	/** Records a note to the question shown, or to the scene once its questions are answered. */
	public void note(String text) {
		Scene scene = scenes.get(sceneIndex);
		Scene.Question question = questionIndex < scene.questions().size() ? scene.questions().get(questionIndex)
				: null;
		if (record("note", question, null, text.strip())) {
			tell("Note saved.");
		}
	}

	/** Records that the tester is done with this round. */
	public void ship() {
		if (record("ship", null, null, null)) {
			shipped = true;
			tell("Shipped: the agent has your answers.");
		}
	}

	// --- The round ------------------------------------------------------------------------------------------------

	/** Server, each tick: checks the scene file, keeps the animal, runs the setup and writes the state. */
	public void tick() {
		ticks++;
		if (ticks % CHECK_TICKS == 0) {
			if (loadScenes()) {
				Scene now = scenes.stream().filter(s -> s.id().equals(currentId())).findFirst().orElse(null);
				show(now == null ? 0 : scenes.indexOf(now), now == null);
			}
			removeStrays();
		}
		if (animal == null || animal.isRemoved()) {
			show(sceneIndex, false);
		}
		logDecision();
		runSetup();
		writeState(false);
	}

	/** Removes the animal and writes the state once more, with no tester. */
	public void close() {
		if (animal != null) {
			animal.discard();
		}
		StandIn.removeAll(level, Stage.bounds(centre).inflate(Step.STAND_IN_RANGE));
		tester = null;
		writeState(true);
	}

	public View view() {
		Scene scene = scenes.get(sceneIndex);
		QuestionView question = questionIndex < scene.questions().size()
				? new QuestionView(scene.questions().get(questionIndex).id(),
						scene.questions().get(questionIndex).text(), questionIndex + 1, scene.questions().size())
				: null;
		int total = scenes.stream().mapToInt(s -> s.questions().size()).sum();
		int done = (int) scenes.stream().flatMap(s -> s.questions().stream().map(q -> key(s, q)))
				.filter(answered::contains).count();
		return new View(new SceneView(scene.id(), scene.title(), scene.what(), sceneIndex + 1, scenes.size()),
				question, step == scene.setup().size(), MobState.of(animal), new ScenesView(source, error),
				new TesterView(tester != null, tester == null ? null : tester.getName().getString()), done,
				total - done, shipped, failure != null ? failure : ticks < noticeUntil ? notice : null);
	}

	/** What went wrong in the scene's setup: a failed expectation, or else a step given up or impossible; or null. */
	public @Nullable String failure() {
		return failure != null ? failure : problem;
	}

	/** Appends what the animal has chosen to the decision log if that changed. */
	private void logDecision() {
		MobState state = MobState.of(animal);
		Decision now = new Decision(currentId(), state.mob(), ticks - sceneStart, state.behaviour(), state.reason(),
				state.action());
		if (now.sameChoice(lastDecision)) {
			return;
		}
		lastDecision = now;
		try {
			folder.logDecision(now);
		} catch (IOException e) {
			LabMod.LOGGER.warn("Could not write the decision log: {}", e.getMessage());
		}
	}

	private String currentId() {
		return scenes.isEmpty() ? "" : scenes.get(sceneIndex).id();
	}

	/** Builds the scene's stage, puts a fresh animal on it and starts the setup; with {@code place}, the tester too. */
	private void show(int index, boolean place) {
		sceneIndex = index;
		questionIndex = 0;
		step = 0;
		stepTicks = 0;
		failure = null;
		problem = null;
		sceneStart = ticks;
		lastDecision = null;
		Scene scene = scenes.get(index);
		if (animal != null) {
			animal.discard();
		}
		StandIn.removeAll(level, Stage.bounds(centre).inflate(Step.STAND_IN_RANGE));
		Stage.build(level, centre, scene.stage());
		animal = LabMobs.create(scene.mob(), level);
		// A distant player joining the level must not despawn the subject mid-scene.
		animal.setPersistenceRequired();
		animal.addTag(TAG);
		animal.manual();
		// On top of a mark's carpet: from inside it the first step would be a jump (#385). A pool has no floor.
		double floor = Math.max(0.0, level.getBlockFloorHeight(centre.above()));
		animal.snapTo(centre.getX() + 0.5, centre.getY() + 1.0 + floor, centre.getZ() + 0.5, ANIMAL_YAW, 0.0F);
		animal.setYBodyRot(ANIMAL_YAW);
		animal.setYHeadRot(ANIMAL_YAW);
		level.addFreshEntity(animal);
		removeStrays();
		if (place) {
			place();
		}
		runSetup();
	}

	/** Places the tester at the scene's camera, looking at the animal. */
	private void place() {
		if (tester == null) {
			return;
		}
		Vec3 spot = Vec3.atBottomCenterOf(centre.above());
		Vec3 eye = spot.add(scenes.get(sceneIndex).camera().offset).add(0.0, EYE_HEIGHT, 0.0);
		Vec3 look = spot.add(0.0, LOOK_HEIGHT, 0.0).subtract(eye);
		float yaw = (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90.0F;
		float pitch = (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance()));
		tester.teleportTo(level, eye.x, eye.y - EYE_HEIGHT, eye.z, Set.of(), yaw, pitch, false);
	}

	/** Runs the setup as far as its waits allow. */
	private void runSetup() {
		List<Step> setup = scenes.get(sceneIndex).setup();
		while (failure == null && step < setup.size()) {
			Step next = setup.get(step);
			if (next.isWait() && !next.over(animal, stepTicks)) {
				if (++stepTicks < WAIT_LIMIT) {
					return;
				}
				if (next.isCheck()) {
					MobState state = MobState.of(animal);
					failure = currentId() + " tick " + ticks + ": " + next + ", got " + state.line()
							+ " (" + state.behaviour() + ", " + state.reason() + ")";
					return;
				}
				report("The setup gave up on '" + next + "' and went on.");
			}
			try {
				next.apply(animal);
			} catch (IllegalArgumentException e) {
				report("The setup could not '" + next + "': " + e.getMessage());
			}
			step++;
			stepTicks = 0;
		}
	}

	private void report(String message) {
		if (problem == null) {
			problem = message;
		}
		tell(message);
	}

	private void removeStrays() {
		level.getEntitiesOfClass(LabAnimal.class, Stage.bounds(centre),
						b -> b != animal && b.entityTags().contains(TAG))
				.forEach(LabAnimal::discard);
	}

	/**
	 * Reads the agent's scene file if it changed since the last look (the lab's own scenes without one); true if the
	 * scenes changed. A broken file is reported and the scenes stay as they were.
	 */
	private boolean loadScenes() {
		Path file = folder.scenes();
		String stamp;
		try {
			stamp = Files.exists(file) ? Files.getLastModifiedTime(file) + " " + Files.size(file) : null;
		} catch (IOException e) {
			stamp = null;
		}
		if (java.util.Objects.equals(stamp, fileStamp) && !scenes.isEmpty()) {
			return false;
		}
		fileStamp = stamp;
		String where = ReviewFolder.NAME + "/" + file.getFileName();
		if (stamp == null) {
			setScenes(Scene.defaults(), DEFAULT_SOURCE, "the lab's own scenes");
			return true;
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			setScenes(Scene.parse(reader, where), where, where);
			return true;
		} catch (IOException | IllegalArgumentException e) {
			error = e.getMessage();
			LabMod.LOGGER.warn("Scene file not loaded: {}", error);
			if (scenes.isEmpty()) {
				setScenes(Scene.defaults(), DEFAULT_SOURCE, null);
				error = e.getMessage();
				return true;
			}
			if (tester != null) {
				tester.sendSystemMessage(Component.literal("The scene file is broken, the scenes stay as they were: "
						+ error).withStyle(ChatFormatting.RED));
			}
			return false;
		}
	}

	/** New scenes start a new round; the tester is told where they come from (unless {@code told} is null). */
	private void setScenes(List<Scene> next, String from, @Nullable String told) {
		boolean first = scenes.isEmpty();
		scenes = next;
		source = from;
		error = null;
		answered.clear();
		shipped = false;
		if (!first && told != null) {
			tell("New scenes from " + told + ": " + next.size() + " scenes, a new round.");
			if (tester != null) {
				tester.sendSystemMessage(Component.literal("New scenes from " + told + ": " + next.size()
						+ " scenes. A new round starts.").withStyle(ChatFormatting.GOLD));
			}
		}
	}

	/** Appends a record with the animal's state now; false, with the tester told, if that failed. */
	private boolean record(String kind, Scene.@Nullable Question question, @Nullable String answer,
			@Nullable String note) {
		Entry entry = new Entry(kind, currentId(), question == null ? null : question.id(),
				question == null ? null : question.text(), answer, note, Instant.now().toString(),
				tester == null ? null : tester.getName().getString(), MobState.of(animal));
		try {
			folder.append(entry);
			return true;
		} catch (IOException e) {
			tell("Could not write the feedback file: " + e.getMessage());
			return false;
		}
	}

	/** Writes the state file if it changed, at most once per check unless {@code now}. */
	private void writeState(boolean now) {
		JsonObject state = new JsonObject();
		state.addProperty("updated", "");
		ReviewFolder.tree(view()).getAsJsonObject().asMap().forEach(state::add);
		String content = state.toString();
		if (content.equals(lastState) || !now && ticks - lastStateWrite < CHECK_TICKS) {
			return;
		}
		state.addProperty("updated", Instant.now().toString());
		try {
			folder.writeState(state);
			lastState = content;
			lastStateWrite = ticks;
		} catch (IOException e) {
			LabMod.LOGGER.warn("Could not write the review state: {}", e.getMessage());
		}
	}

	private void tell(String message) {
		notice = message;
		noticeUntil = ticks + NOTICE_TICKS;
	}

	private static String key(Scene scene, Scene.Question question) {
		return scene.id() + "/" + question.id();
	}
}
