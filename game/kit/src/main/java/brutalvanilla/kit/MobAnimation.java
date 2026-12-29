package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a behaviour asks of an animated mob, on the server: a move and an action. Clip lengths, loop sections, the
 * gaits an action allows ({@code with}), marks and travel all come from the mob's play data; no behaviour times a
 * clip by hand.
 *
 * <p>Moves: the mob walks straight to the target at the speed asked for, and the gait follows from the speed. An
 * action that does not allow that gait is hurried out first ({@link #DEFAULT_HURRY}); the mob moves once it has played
 * out. An action that does not allow the gait of a move under way ends the move when it starts.
 *
 * <p>Actions: one at a time, and at most one waiting. An action asked for while another plays hurries the old one
 * out ({@link #DEFAULT_HURRY}, at least its {@code least}) and waits until it has played out; a newer request replaces
 * the waiting one. Asking for the action already held changes nothing.
 */
public interface MobAnimation {
	/** Seconds a hurry the kit gives itself may take (the action's {@code least} may make it longer). */
	float DEFAULT_HURRY = 0.25F;

	/**
	 * Where the current action is. Held: {@link #IN} until its loop section's start, then {@link #HOLD} (round the loop
	 * section). A clip without a loop section is {@link #IN} until its end and then {@link #HOLD} on its last pose until
	 * it is released or hurried. Released, whether by {@link #release} or from its start by {@link #play}:
	 * {@link #OUT}, also while it finishes the current round of its loop section (a played action never is in
	 * {@link #IN} or {@link #HOLD}). Hurried, from any phase: {@link #HURRIED}.
	 */
	enum Phase {
		NONE, IN, HOLD, OUT, HURRIED
	}

	/** How an action ended: it played out after a release, its hurry played out, or it was cut. */
	enum End {
		PLAYED_OUT, HURRIED, CUT
	}

	/**
	 * Server events of the actions: marks passed and phase changes, each in the tick or call that caused it. A
	 * gesture's marks come through {@link #mark} too, with the gesture as the clip.
	 */
	interface ActionListener {
		/** The action's clip time passed one of its marks (not once it is hurried). */
		default void mark(Clip action, String mark) {
		}

		/**
		 * The action's phase changed from {@code from} to {@code to}: one call per change, in order. {@code end} says how
		 * it ended when {@code to} is {@link Phase#NONE}, null otherwise. A new action reports {@code NONE} to its first
		 * phase when it starts, a waiting one in the tick it starts.
		 */
		default void phase(Clip action, Phase from, Phase to, @Nullable End end) {
		}
	}

	/** Walks straight to {@code target} at {@code blocksPerSecond}; replaces any move under way. */
	void move(Vec3 target, float blocksPerSecond);

	/** Drops the move under way, if any. */
	void stopMove();

	boolean isMoving();

	/** A gait's natural speed in blocks per second (stride / length): the speed to ask for that gait. */
	float gaitSpeed(String gait);

	/** Whether the mob may move at this speed now: with no action, or when the action allows that speed's gait. */
	boolean mayMoveAt(float blocksPerSecond);

	/** Starts the action held: it plays its way in, then round its loop section until released or hurried. */
	void start(String action);

	/** Starts the action released at once: it plays through once. */
	void play(String action);

	/** Lets the held action play on to its end; nothing if none is held. */
	void release();

	/**
	 * Hurries the action out within {@code budget} seconds (at least its {@code least}); nothing if none plays or it is
	 * already hurried (the first hurry stands, also against a shorter budget).
	 */
	void hurry(float budget);

	/**
	 * Plays a gesture once, over whatever action or gait runs: momentary, so a client that does not track the mob then
	 * misses it. A client does not show it where the action or gait claims its parts; its marks are reported anyway.
	 */
	void gesture(String clip);

	/** Stops the action at once and drops the waiting one; clients freeze it and fade it out. */
	void cut();

	/** The current action's clip, null for none. */
	@Nullable Clip action();

	/** Whether the current action is held (neither released nor hurried). */
	boolean isHeld();

	/** Whether an action waits for the current one to play out. */
	boolean hasWaiting();

	/** Sets who receives the actions' marks and phase changes; null for nobody. */
	void listen(@Nullable ActionListener listener);

	/** The current action's phase. */
	Phase phase();

	/** Seconds until the action is over if released now (as it stands if it is already leaving); 0 for none. */
	float secondsLeftIfReleased();

	/**
	 * Seconds until the action is over if hurried now with {@code budget}, by the same arithmetic the player plays it
	 * with (its {@code least}, the backward way out of the way in). An action already hurried keeps its hurry, so this
	 * is its time left. 0 for none.
	 */
	float secondsLeftIfHurried(float budget);

	/** Whether {@link #hurry} would change anything: there is an action and it is not hurried yet. */
	boolean mayHurry();

	/** Locks the ears onto {@code target}, or with null lets them go (a game-driven adder, synced to clients). */
	void earTarget(@Nullable Entity target);
}
