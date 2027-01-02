package brutalvanilla.kit;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Registers what the kit itself adds to the game: the {@link Carcass}. */
public final class KitMod implements ModInitializer {
	@Override
	public void onInitialize() {
		Carcass.register();
		if (DefenceTrace.MODE == DefenceTrace.Mode.TRIAL) {
			ServerTickEvents.END_LEVEL_TICK.register(DefenceTurns::finish);
		}
	}
}
