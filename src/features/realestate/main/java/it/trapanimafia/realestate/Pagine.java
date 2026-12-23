package it.trapanimafia.realestate;

import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Which page of the property app a player has open, and who writes it (phase 21). The name of a page is its book and what it is about: {@code casa:lot/12/0}. Server thread. */
public final class Pagine {
	/** Who writes the pages of a kind and listens to their buttons. */
	public interface Libro {
		Pagina pagina(ServerPlayer p, String about);

		void tasto(ServerPlayer p, String about, String action);
	}

	private static final Map<String, Libro> LIBRI = new HashMap<>();
	private static final Map<UUID, String> APERTE = new HashMap<>();

	private Pagine() {
	}

	static void register() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> APERTE.clear());
	}

	public static void register(String kind, Libro book) {
		LIBRI.put(kind, book);
	}

	public static void apri(ServerPlayer p, String name) {
		if (LIBRI.containsKey(kind(name))) {
			APERTE.put(p.getUUID(), name);
		}
	}

	private static String kind(String name) {
		int k = name.indexOf(':');
		return k < 0 ? name : name.substring(0, k);
	}

	private static String about(String name) {
		int k = name.indexOf(':');
		return k < 0 ? "" : name.substring(k + 1);
	}

	/** A button of the open page: {@code kind:action}. One of another page is not listened to. */
	static void tasto(ServerPlayer p, String action) {
		String open = APERTE.get(p.getUUID());
		if (open != null && kind(open).equals(kind(action))) {
			LIBRI.get(kind(open)).tasto(p, about(open), about(action));
		}
	}

	static Pagina di(ServerPlayer p) {
		String open = APERTE.get(p.getUUID());
		Pagina page = open == null ? null : LIBRI.get(kind(open)).pagina(p, about(open));
		return page == null ? Pagina.VUOTA : page;
	}
}
