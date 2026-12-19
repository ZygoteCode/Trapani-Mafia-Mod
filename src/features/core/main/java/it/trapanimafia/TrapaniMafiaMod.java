package it.trapanimafia;

import it.trapanimafia.core.CoreBootstrap;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Core entrypoint of Trapani Mafia Mod. Every feature has its own Fabric entrypoint
 * (listed after this one in fabric.mod.json) and only depends on core APIs.
 */
public final class TrapaniMafiaMod implements ModInitializer {
	public static final String MOD_ID = "trapani_mafia";
	public static final Logger LOGGER = LoggerFactory.getLogger("TrapaniMafia");

	@Override
	public void onInitialize() {
		CoreBootstrap.init();
		LOGGER.info("TRAPANI MAFIA — Benvenuto nella famiglia.");
	}
}
