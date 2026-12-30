package it.trapanimafia.client;

import it.trapanimafia.core.Riparo;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** The same roof as {@link Riparo} for what is done at every tick on the side of who plays. */
public final class RiparoClient {
	private RiparoClient() {
	}

	/** At the end of each tick of the client. */
	public static void ogni(ClientTickEvents.EndTick what) {
		Riparo.Tetto roof = new Riparo.Tetto(Riparo.chi());
		ClientTickEvents.END_CLIENT_TICK.register(mc -> roof.fa(() -> what.onEndTick(mc)));
	}
}
