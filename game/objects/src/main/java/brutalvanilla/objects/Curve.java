package brutalvanilla.objects;

/** A piecewise linear curve through points with rising x, held level beyond its ends. */
public final class Curve {
	private final double[] xs;
	private final double[] ys;

	/** Points {@code (xs[i], ys[i])}; xs rise strictly. */
	public Curve(double[] xs, double[] ys) {
		this.xs = xs.clone();
		this.ys = ys.clone();
	}

	public double at(double x) {
		if (x <= xs[0]) {
			return ys[0];
		}
		for (int i = 1; i < xs.length; i++) {
			if (x <= xs[i]) {
				double t = (x - xs[i - 1]) / (xs[i] - xs[i - 1]);
				return ys[i - 1] + t * (ys[i] - ys[i - 1]);
			}
		}
		return ys[ys.length - 1];
	}
}
