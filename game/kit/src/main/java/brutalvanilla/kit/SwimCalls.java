package brutalvanilla.kit;

import brutalvanilla.kit.GroundCalls.Call;
import brutalvanilla.kit.GroundCalls.Sends;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * One swimmer's {@code call}s (#385): {@link GroundCalls}' pacing and the signals of {@link SignalDelivery}, for the
 * forms that make them. A call comes now and then, or in answer to one of its kind: to the signal that starts it, or to
 * its own signal. {@link SwimDriver} says when it is free for one; this plays it and sends its signal at the clip's
 * {@code sound} mark.
 */
public final class SwimCalls {
	private static final int SECOND = 20;

	/**
	 * @param call     its {@code minutes} are 0 for one that does not come now and then; its {@code only} gives the season
	 *                 and urge in which it comes by itself, and does not hold back an answer
	 * @param forms    the forms that make it ({@code sex_is}); empty for all
	 * @param startsOn the signal of another of its kind that starts it, null for none
	 */
	public record Own(Call call, Set<String> forms, @Nullable String startsOn) {}

	private final List<Own> own;
	private final GroundCalls paced;
	private final AnimatedMob mob;
	private final Random random;
	/** The call heard that it answers at its next free choice, and the ticks from and until which it may. */
	private @Nullable Call answer;
	private int answerFrom, answerUntil;
	/** The call it answers with, or the one it came to by itself: a call that answers one is not answered back. */
	private boolean answers, answering;
	/** The call to play once it is up, the tick it gives up, and the one whose sound is still to come. */
	private @Nullable Call calling, sounding;
	private int giveUp;

	SwimCalls(List<Own> own, AnimatedMob mob, Random random) {
		this.own = own;
		this.mob = mob;
		this.random = random;
		paced = new GroundCalls(own.stream().map(Own::call).filter(SwimCalls::byItself).toList());
	}

	private static boolean byItself(Call call) {
		return call.minutes() > 0 || call.only().urgeAbove() >= 0;
	}

	/** Whether one of its calls waits for an urge, in any season. */
	boolean waitsForUrge() {
		return own.stream().anyMatch(o -> o.call().only().urgeAbove() >= 0);
	}

	/** Whether one its form makes waits for an urge that rises in this season. */
	boolean urges(GroundSeason.@Nullable Season season) {
		return paced.urges(season, mob.form()) && own.stream().anyMatch(o -> o.call().only().urgeAbove() >= 0 && makes(o));
	}

	/** Makes its paced calls due, or none: a scene's controlled input. */
	void set(boolean due) {
		paced.set(due);
	}

	void roll(int ticks, GroundTime.Phase now) {
		paced.roll(ticks, now, random);
	}

	/** A signal from another of its kind while it is free; the answer comes 1 to 3 s later, within 10 s (the ground's). */
	void hear(String signal, Entity from) {
		if (from == mob || from.getType() != mob.getType() || answer != null) {
			return;
		}
		for (Own o : own) {
			boolean starts = signal.equals(o.startsOn());
			if ((starts || signal.equals(o.call().sends().signal())) && makes(o)) {
				answer = o.call();
				answers = !starts;
				answerFrom = mob.tickCount + SECOND + random.nextInt(2 * SECOND);
				answerUntil = answerFrom + 10 * SECOND;
				return;
			}
		}
	}

	/** The answer that is due, which then is no longer; null with none. */
	@Nullable Call takeAnswer() {
		if (answer != null && mob.tickCount > answerUntil) {
			answer = null;
		}
		if (answer == null || mob.tickCount < answerFrom) {
			return null;
		}
		Call call = answer;
		answer = null;
		answering = answers;
		if (byItself(call)) {
			paced.made(call, mob.tickCount);
		}
		return call;
	}

	/** A call that is due by itself, now and then or by its urge, and its form makes, null with none. */
	@Nullable Call take(GroundTime.Phase now, GroundSeason.@Nullable Season season, double urge) {
		Call call = paced.take(now, mob.tickCount, new GroundCalls.Me(season, mob.form(), urge));
		if (call == null || own.stream().noneMatch(o -> o.call() == call && makes(o))) {
			return null;
		}
		answering = false;
		return call;
	}

	private boolean makes(Own o) {
		return o.forms().isEmpty() || o.forms().contains(mob.form());
	}

	/** Takes up a call, which {@link #play} then plays. */
	void start(Call call) {
		calling = call;
		giveUp = mob.tickCount + 30 * SECOND;
	}

	/** Each tick of a call: plays it once it is {@code up}; false once it is over or given up. */
	boolean play(boolean up) {
		if (mob.action() != null || mob.hasWaiting()) {
			return true;
		}
		if (calling == null || mob.tickCount >= giveUp) {
			return false;
		}
		if (up) {
			sounding = calling;
			calling = null;
			mob.play(sounding.clip());
			if (!mob.rig().clip(sounding.clip()).marks().containsKey(GroundCalls.SOUND)) {
				sound();
			}
		}
		return true;
	}

	/** Drops the call it was about to play. */
	void stop() {
		calling = null;
		sounding = null;
	}

	/** A mark of its clip: its call sounds. */
	void mark(String mark) {
		if (mark.equals(GroundCalls.SOUND) && sounding != null && mob.action() != null
				&& mob.action().name().equals(sounding.clip())) {
			sound();
		}
	}

	/**
	 * Every animal the signal reaches that does something at it hears it, as the ground routine's; a {@code noise}
	 * reaches all, as a hunt's does, and each one's own plan says what it makes of it (#590).
	 */
	private void sound() {
		Sends sends = sounding.sends();
		sounding = null;
		boolean noise = sends.signal().equals(GroundRoutine.NOISE);
		mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(sends.range()),
				o -> o != mob && o.isAlive()).forEach(o -> {
					var delivery = GroundCalls.reaches(sends, mob, o, mob.distanceTo(o), o.hasLineOfSight(mob),
							o.getType() == mob.getType());
					if (delivery != null && (noise || delivery.reaction().equals(GroundCalls.MOVE_NEARER)
							|| delivery.reaction().equals(GroundCalls.ANSWER) && !answering)) {
						o.hear(sends.signal(), mob);
					}
				});
	}
}
