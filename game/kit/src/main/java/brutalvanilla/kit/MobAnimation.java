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

	/** Called on the server tick an action's clip time passes one of its marks (not once it is hurried). */
	@FunctionalInterface
	interface MarkListener {
		void mark(Clip action, String mark);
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

	/** Hurries the action out within {@code budget} seconds (at least its {@code least}); nothing if none plays. */
	void hurry(float budget);

	/** Stops the action at once and drops the waiting one; clients freeze it and fade it out. */
	void cut();

	/** The current action's clip, null for none. */
	@Nullable Clip action();

	/** Whether the current action is held (neither released nor hurried). */
	boolean isHeld();

	/** Whether an action waits for the current one to play out. */
	boolean hasWaiting();

	/** Sets who receives the actions' marks; null for nobody. */
	void onMark(@Nullable MarkListener listener);

	/** Locks the ears onto {@code target}, or with null lets them go (a game-driven adder, synced to clients). */
	void earTarget(@Nullable Entity target);
}
