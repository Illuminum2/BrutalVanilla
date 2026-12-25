package brutalvanilla.kit.client;

import brutalvanilla.anim.AnimFrame;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.BodyTurn;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.jspecify.annotations.Nullable;

/** What {@link AnimatedModel} needs from an animated mob for one frame, written by {@link AnimatedMobRenderer}. */
public class AnimatedRenderState extends LivingEntityRenderState {
	/** Room for three gaits, a few actions (two samples each while hurried) and the adders on every part. */
	private static final int FRAME_CAPACITY = 256;

	/** The animation player's frame. */
	public final AnimFrame frame = new AnimFrame(FRAME_CAPACITY);
	/** The mob's form, which chooses its model. */
	public String form = AnimatedMob.MAIN;
	/** How it is turned to what carries it, null on its own feet. */
	public BodyTurn.@Nullable Turn turn;
	public boolean blinking;
	/** The tint of its dyed wool, 0 for the coat as painted. */
	public int woolColor;
	/** Weight of the ear lock, 0 to 1. */
	public float earLock;
	/** Degrees from the body's heading to the ear lock's target, eased; kept while the lock fades out. */
	public float earYaw;
	/** Degrees its head is raised, to hold the nose out of the water. */
	public float headRaise;
	/** The prey it has in its mouth, null while it has none; blocks from that one's feet to what the mouth holds, and its size. */
	public @Nullable EntityRenderState prey;
	public float preyMiddle;
	public float preySize;
	public @Nullable CameraRenderState camera;
}
