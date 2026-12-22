package brutalvanilla.kit;

import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A routine's lasting drives, 0 to 1, as saved with the mob.
 *
 * @param urge its seasonal urge to fight or call (the rut's), 0 for one whose plan has none
 */
public record Needs(double hunger, double tired, double urge) {
	private static final String TAG_HUNGER = "Hunger";
	private static final String TAG_TIREDNESS = "Tiredness";
	private static final String TAG_URGE = "Urge";

	public Needs(double hunger, double tired) {
		this(hunger, tired, 0);
	}

	public void save(ValueOutput output) {
		output.putDouble(TAG_HUNGER, hunger);
		output.putDouble(TAG_TIREDNESS, tired);
		output.putDouble(TAG_URGE, urge);
	}

	/**
	 * Null unless hunger and tiredness are there and finite, as in a save from before they were kept. One from before the
	 * urge was kept starts it at 0.
	 */
	public static @Nullable Needs load(ValueInput input) {
		double hunger = input.getDoubleOr(TAG_HUNGER, Double.NaN);
		double tired = input.getDoubleOr(TAG_TIREDNESS, Double.NaN);
		if (!Double.isFinite(hunger) || !Double.isFinite(tired)) {
			return null;
		}
		double urge = input.getDoubleOr(TAG_URGE, 0);
		return new Needs(Mth.clamp(hunger, 0, 1), Mth.clamp(tired, 0, 1),
				Double.isFinite(urge) ? Mth.clamp(urge, 0, 1) : 0);
	}
}
