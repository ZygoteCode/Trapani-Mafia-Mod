package it.trapanimafia.client;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.KeyMapping;

/** The category of the mod's keys in the controls screen, registered once for every feature. */
public final class TrapaniKeys {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(TrapaniIds.id("main"));

	private TrapaniKeys() {
	}
}
