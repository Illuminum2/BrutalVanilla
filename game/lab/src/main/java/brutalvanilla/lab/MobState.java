package brutalvanilla.lab;

import brutalvanilla.anim.Clip;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

/**
 * What the bison is doing at a moment, as the panel shows it and the review files keep it.
 *
 * @param action     the action it plays, null with none
 * @param phase      the action's phase: {@code none}, {@code in}, {@code hold}, {@code out} or {@code hurried}
 * @param gait       the gait of the lab's move under way, {@code stand} with none
 * @param boxHeight  the height of its collision box, in blocks
 * @param hitParts   whether it has hit boxes at the head and the rump
 * @param playFormat the format of the play data it was built from
 * @param labVersion the lab's version
 * @param behaviour the selected behaviour or {@code manual}
 * @param reason     why the mob chose it
 */
public record MobState(@Nullable String action, String phase, String gait, double boxHeight, boolean hitParts,
		int playFormat, String labVersion, String behaviour, String reason) {
	private static final double BOX_PRECISION = 1000.0;
	private static final String LAB_VERSION = FabricLoader.getInstance().getModContainer(LabMod.MOD_ID).orElseThrow()
			.getMetadata().getVersion().getFriendlyString();

	static MobState of(Bison bison) {
		Clip action = bison.action();
		return new MobState(action == null ? null : action.name(), bison.phase().name().toLowerCase(Locale.ROOT),
				bison.gait(), Math.round(bison.getBbHeight() * BOX_PRECISION) / BOX_PRECISION,
				!bison.hitParts().isEmpty(), BisonPlay.FORMAT, LAB_VERSION, bison.behaviour(), bison.reason());
	}

	/** One line for the panel, such as {@code sleep, hold, stand, box 1.4}. */
	public String line() {
		return (action == null ? "no action" : action) + ", " + phase + ", " + gait + ", box " + boxHeight;
	}
}
