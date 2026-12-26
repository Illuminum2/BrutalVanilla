package brutalvanilla.lab.test.mixin;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.test.TickCost;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LabAnimal.class)
abstract class LabAnimalMixin {
	@WrapMethod(method = "tick")
	private void brutalvanilla$costs(Operation<Void> tick) {
		TickCost.of((Entity) (Object) this, tick::call);
	}
}
