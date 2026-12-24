package brutalvanilla.kit.client;

import brutalvanilla.kit.Carcass;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Registers how the kit's own entity, the {@link Carcass}, is drawn. */
public final class KitClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(Carcass.TYPE, CarcassRenderer::new);
	}
}
