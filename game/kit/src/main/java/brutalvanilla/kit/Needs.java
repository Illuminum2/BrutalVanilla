package brutalvanilla.kit;

import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** A routine's lasting drives, 0 to 1, as saved with the mob. */
public record Needs(double hunger, double tired) {
	private static final String TAG_HUNGER = "Hunger";
	private static final String TAG_TIREDNESS = "Tiredness";

	public void save(ValueOutput output) {
		output.putDouble(TAG_HUNGER, hunger);
		output.putDouble(TAG_TIREDNESS, tired);
	}

	/** Null unless both are there and finite, as in a save from before they were kept. */
	public static @Nullable Needs load(ValueInput input) {
		double hunger = input.getDoubleOr(TAG_HUNGER, Double.NaN);
		double tired = input.getDoubleOr(TAG_TIREDNESS, Double.NaN);
		if (!Double.isFinite(hunger) || !Double.isFinite(tired)) {
			return null;
		}
		return new Needs(Mth.clamp(hunger, 0, 1), Mth.clamp(tired, 0, 1));
	}
}
