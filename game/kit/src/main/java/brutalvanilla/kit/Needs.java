package brutalvanilla.kit;

import net.minecraft.core.GlobalPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A routine's lasting drives, 0 to 1, a hunter's kill and a bat's roost, as saved with the mob.
 *
 * @param urge its seasonal urge to fight or call (the rut's), 0 for one whose plan has none
 * @param kill its kill, null without one
 * @param roost the block it hangs in, which it may be loaded too far from to find again; null for one that keeps none
 */
public record Needs(double hunger, double tired, double urge, @Nullable Kill kill, @Nullable GlobalPos roost) {
	private static final String TAG_HUNGER = "Hunger";
	private static final String TAG_TIREDNESS = "Tiredness";
	private static final String TAG_URGE = "Urge";
	private static final String TAG_KILL = "Kill";
	private static final String TAG_ROOST = "Roost";

	/**
	 * A kill, which is its hunter's own: the {@link Carcass} lying there does not know whose it is.
	 *
	 * @param zone  the zone it lies in
	 * @param meals meals eaten from it so far
	 * @param atIt  whether its hunter was still at it, or had left it and may come back
	 */
	public record Kill(double x, double y, double z, String zone, int meals, boolean atIt) {
		private void save(ValueOutput output) {
			output.putDouble("X", x);
			output.putDouble("Y", y);
			output.putDouble("Z", z);
			output.putString("Zone", zone);
			output.putInt("Meals", meals);
			output.putBoolean("AtIt", atIt);
		}

		/** Null unless its place is there and finite. */
		private static @Nullable Kill load(ValueInput input) {
			double x = input.getDoubleOr("X", Double.NaN), y = input.getDoubleOr("Y", Double.NaN),
					z = input.getDoubleOr("Z", Double.NaN);
			return !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) ? null
					: new Kill(x, y, z, input.getStringOr("Zone", "ground"), Math.max(0, input.getIntOr("Meals", 0)),
							input.getBooleanOr("AtIt", false));
		}
	}

	public Needs(double hunger, double tired) {
		this(hunger, tired, 0);
	}

	public Needs(double hunger, double tired, double urge) {
		this(hunger, tired, urge, null);
	}

	public Needs(double hunger, double tired, double urge, @Nullable Kill kill) {
		this(hunger, tired, urge, kill, null);
	}

	public void save(ValueOutput output) {
		output.putDouble(TAG_HUNGER, hunger);
		output.putDouble(TAG_TIREDNESS, tired);
		output.putDouble(TAG_URGE, urge);
		if (kill != null) {
			kill.save(output.child(TAG_KILL));
		}
		output.storeNullable(TAG_ROOST, GlobalPos.CODEC, roost);
	}

	/**
	 * Null unless hunger and tiredness are there and finite, as in a save from before they were kept. One from before the
	 * urge was kept starts it at 0, and one from before the roost was kept has none.
	 */
	public static @Nullable Needs load(ValueInput input) {
		double hunger = input.getDoubleOr(TAG_HUNGER, Double.NaN);
		double tired = input.getDoubleOr(TAG_TIREDNESS, Double.NaN);
		if (!Double.isFinite(hunger) || !Double.isFinite(tired)) {
			return null;
		}
		double urge = input.getDoubleOr(TAG_URGE, 0);
		return new Needs(Mth.clamp(hunger, 0, 1), Mth.clamp(tired, 0, 1),
				Double.isFinite(urge) ? Mth.clamp(urge, 0, 1) : 0, input.child(TAG_KILL).map(Kill::load).orElse(null),
				input.read(TAG_ROOST, GlobalPos.CODEC).orElse(null));
	}
}
