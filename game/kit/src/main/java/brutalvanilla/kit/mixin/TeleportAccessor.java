package brutalvanilla.kit.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Distinguishes a server teleport between contact samples from the player moving through that space. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface TeleportAccessor {
	@Accessor("awaitingTeleport")
	int brutalvanilla$teleportSequence();
}
