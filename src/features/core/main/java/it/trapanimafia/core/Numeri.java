package it.trapanimafia.core;

import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The useful numbers of the phone (phase 16 [NC-63]): the 112 and the anti-racket desk, which answer with something that really comes: a patrol, a volunteer.
 * Each feature that answers a number puts it here; the phone calls it and says what the operator said (a translation key).
 */
public final class Numeri {
	public static final String EMERGENZA = "112", ANTIRACKET = "antiracket_sos", SOCCORSO = "soccorso_stradale";
	/** Who answers a number: what happens, and the key of what the operator says. */
	public static final Map<String, Function<ServerPlayer, String>> CALLS = new ConcurrentHashMap<>();

	private Numeri() {
	}
}
