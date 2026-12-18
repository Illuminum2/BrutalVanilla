package brutalvanilla.kit.mixin;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.BodyShape;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Lets the hit parts of an animated mob ({@link AnimatedMob#hitParts}) be hit where vanilla clips a ray against an
 * entity's box: the crosshair and melee pick, projectiles, and the reach of spears. Where vanilla clips an entity's
 * box, the parts are clipped too, with the same margin, and the nearest hit counts. The entity search areas there are
 * inflated by a block by vanilla's callers, which covers parts that stick out of the box by 0.9 (an arrow's margin
 * keeps 0.05 of it); the kit widens them by {@link #WIDER}, so a part may reach {@link BodyShape#REACH}.
 */
@Mixin(ProjectileUtil.class)
abstract class ProjectileUtilMixin {
	/** How much further than vanilla the entities are searched: what {@link BodyShape#REACH} needs beyond 0.9. */
	private static final double WIDER = BodyShape.REACH - 0.9;
	private static final String CLIP = "Lnet/minecraft/world/phys/AABB;clip(Lnet/minecraft/world/phys/Vec3;"
			+ "Lnet/minecraft/world/phys/Vec3;)Ljava/util/Optional;";

	/** The entities each of the three clips below looks at: those near enough for a part to be on the ray. */
	@ModifyArg(method = {"getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;"
			+ "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)"
			+ "Lnet/minecraft/world/phys/EntityHitResult;",
			"getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;"
			+ "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;"
			+ "Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
			"getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;"
			+ "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;"
			+ "Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntities("
					+ "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)"
					+ "Ljava/util/List;"), index = 1)
	private static AABB brutalvanilla$searchWider(AABB area) {
		return area.inflate(WIDER);
	}

	/** The pick of what the crosshair is on and of a melee hit. */
	@WrapOperation(method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;"
			+ "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)"
			+ "Lnet/minecraft/world/phys/EntityHitResult;", at = @At(value = "INVOKE", target = CLIP))
	private static Optional<Vec3> brutalvanilla$pickParts(AABB box, Vec3 from, Vec3 to, Operation<Optional<Vec3>> clip,
			@Local(ordinal = 2) Entity entity) {
		return withParts(clip.call(box, from, to), box, entity, from, to);
	}

	/** A projectile's hit, arrows among them. */
	@WrapOperation(method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;"
			+ "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;"
			+ "Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
			at = @At(value = "INVOKE", target = CLIP))
	private static Optional<Vec3> brutalvanilla$projectileParts(AABB box, Vec3 from, Vec3 to,
			Operation<Optional<Vec3>> clip, @Local(ordinal = 2) Entity entity) {
		return withParts(clip.call(box, from, to), box, entity, from, to);
	}

	/** The exact hit of everything along a reach (spears); its margin fallback keeps to the box. */
	@WrapOperation(method = "getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;"
			+ "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;"
			+ "Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;",
			at = @At(value = "INVOKE", target = CLIP, ordinal = 0))
	private static Optional<Vec3> brutalvanilla$reachParts(AABB box, Vec3 from, Vec3 to,
			Operation<Optional<Vec3>> clip, @Local(ordinal = 1) Entity entity) {
		return withParts(clip.call(box, from, to), box, entity, from, to);
	}

	/** The nearer of {@code hit} on {@code box} and the hits on the entity's parts, given the margin {@code box} has. */
	private static Optional<Vec3> withParts(Optional<Vec3> hit, AABB box, Entity entity, Vec3 from, Vec3 to) {
		if (!(entity instanceof AnimatedMob mob)) {
			return hit;
		}
		List<AABB> parts = mob.hitParts();
		if (parts.isEmpty()) {
			return hit;
		}
		double margin = entity.getBoundingBox().minY - box.minY;
		Optional<Vec3> nearest = hit;
		double nearestDistance = hit.isPresent() ? from.distanceToSqr(hit.get()) : Double.MAX_VALUE;
		for (AABB part : parts) {
			Optional<Vec3> partHit = (margin == 0.0 ? part : part.inflate(margin)).clip(from, to);
			if (partHit.isPresent() && from.distanceToSqr(partHit.get()) < nearestDistance) {
				nearest = partHit;
				nearestDistance = from.distanceToSqr(partHit.get());
			}
		}
		return nearest;
	}
}
