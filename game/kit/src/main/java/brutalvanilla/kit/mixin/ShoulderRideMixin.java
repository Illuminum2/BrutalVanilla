package brutalvanilla.kit.mixin;

import brutalvanilla.kit.AnimatedMob;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The server lets nothing ride an entity that is not saved, a player among them. An animated mob may, as it saves
 * itself there ({@link AnimatedMob#save}).
 */
@Mixin(Entity.class)
abstract class ShoulderRideMixin {
	@ModifyExpressionValue(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z"))
	private boolean brutalvanilla$ontoAPlayer(boolean saved, Entity vehicle) {
		return saved || vehicle.getType() == EntityTypes.PLAYER && (Object) this instanceof AnimatedMob;
	}
}
