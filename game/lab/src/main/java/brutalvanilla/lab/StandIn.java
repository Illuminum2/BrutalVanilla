package brutalvanilla.lab;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The scenes' other animals, which the setup places and moves: a wolf as the threat (in the kit's threat tag) and a
 * sheep as a neighbour that is none. They stand still without their own minds and face the lab mob.
 */
final class StandIn {
	static final String TAG = "brutalvanilla_lab_stand_in";
	/** How fast the threat walks when it approaches or retreats, in blocks a tick. */
	private static final double PACE = 0.15;
	/** Just past the farthest stand-in, so a test never finds another test's. */
	private static final double SEARCH = Step.STAND_IN_RANGE + 2;

	private StandIn() {
	}

	/** Puts a fresh one of the type {@code blocks} ahead of the lab mob, replacing one already there. */
	static void place(LabMob subject, EntityType<? extends Mob> type, double blocks) {
		ServerLevel level = (ServerLevel) subject.level();
		all(subject).stream().filter(m -> m.getType() == type).forEach(Mob::discard);
		Mob mob = type.create(level, EntitySpawnReason.COMMAND);
		if (mob == null) {
			throw new IllegalArgumentException("cannot make a " + type);
		}
		mob.setNoAi(true);
		mob.setPersistenceRequired();
		mob.addTag(TAG);
		Vec3 at = subject.position().add(subject.heading().scale(blocks));
		mob.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		level.addFreshEntity(mob);
		face(mob, subject);
	}

	/** The threat, null without one. */
	static @Nullable Mob threat(LabMob subject) {
		return all(subject).stream().filter(m -> m.getType() == EntityTypes.WOLF).findFirst().orElse(null);
	}

	/** Walks the threat one tick's way to {@code blocks} from the lab mob; true once there or without a threat. */
	static boolean walk(LabMob subject, double blocks) {
		Mob threat = threat(subject);
		if (threat == null) {
			return true;
		}
		Vec3 away = threat.position().subtract(subject.position()).multiply(1, 0, 1);
		double now = away.length();
		if (Math.abs(now - blocks) <= PACE) {
			return true;
		}
		Vec3 to = subject.position().add(away.normalize().scale(now + Mth.clamp(blocks - now, -PACE, PACE)));
		threat.setPos(to.x, threat.getY(), to.z);
		face(threat, subject);
		return false;
	}

	/** Removes every stand-in within the box. */
	static void removeAll(ServerLevel level, AABB box) {
		level.getEntitiesOfClass(Mob.class, box, m -> m.entityTags().contains(TAG)).forEach(Mob::discard);
	}

	private static List<Mob> all(LabMob subject) {
		return subject.level().getEntitiesOfClass(Mob.class, subject.getBoundingBox().inflate(SEARCH),
				m -> m.entityTags().contains(TAG));
	}

	private static void face(Mob mob, LabMob subject) {
		float yaw = (float) (Mth.atan2(subject.getZ() - mob.getZ(), subject.getX() - mob.getX()) * Mth.RAD_TO_DEG)
				- 90.0F;
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
	}
}
