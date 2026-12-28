package brutalvanilla.kit;

import net.fabricmc.api.ModInitializer;

/** Registers what the kit itself adds to the game: the {@link Carcass}. */
public final class KitMod implements ModInitializer {
	@Override
	public void onInitialize() {
		Carcass.register();
	}
}
