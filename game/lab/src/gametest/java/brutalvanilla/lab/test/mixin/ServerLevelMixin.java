package brutalvanilla.lab.test.mixin;

import brutalvanilla.lab.test.TestChance;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
	@WrapMethod(method = "getNextEntityId")
	private int brutalvanilla$ofTheTest(Operation<Integer> free) {
		TestChance chance = TestChance.running();
		return chance == null ? free.call() : chance.id(free::call);
	}
}
