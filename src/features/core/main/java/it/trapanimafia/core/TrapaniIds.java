package it.trapanimafia.core;

import it.trapanimafia.TrapaniMafiaMod;
import net.minecraft.resources.Identifier;

/** Identifier helpers for the {@code trapani_mafia} namespace. */
public final class TrapaniIds {
	private TrapaniIds() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(TrapaniMafiaMod.MOD_ID, path);
	}
}
