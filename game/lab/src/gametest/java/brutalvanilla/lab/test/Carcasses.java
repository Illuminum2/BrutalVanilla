package brutalvanilla.lab.test;

import brutalvanilla.kit.Carcass;
import java.util.Comparator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The carcasses hunters leave of a test's prey. */
final class Carcasses {
	/** Blocks from where the prey died that its carcass is looked for in. */
	private static final double NEAR = 6;

	private Carcasses() {}

	/** What a hunter left of this prey, null while it lives and once that is gone. */
	static @Nullable Carcass of(LivingEntity prey) {
		return !prey.isRemoved() ? null : prey.level()
				.getEntitiesOfClass(Carcass.class, prey.getBoundingBox().inflate(NEAR), c -> c.preyType() == prey.getType())
				.stream().min(Comparator.comparingDouble(c -> c.distanceToSqr(prey))).orElse(null);
	}

	/** The share left of the body lying here, 0 once it is gone. */
	static double left(GameTestHelper helper, Vec3 at) {
		return helper.getLevel().getEntitiesOfClass(Carcass.class, AABB.ofSize(at, NEAR, NEAR, NEAR)).stream()
				.mapToDouble(Carcass::left).findFirst().orElse(0);
	}

	/** Lays the prey's carcass here, true once it is done. */
	static boolean layAt(LivingEntity prey, Vec3 at) {
		Carcass carcass = of(prey);
		if (carcass == null) {
			return false;
		}
		carcass.snapTo(at.x, at.y, at.z);
		carcass.setDeltaMovement(Vec3.ZERO);
		return true;
	}
}
