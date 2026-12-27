package it.trapanimafia.forze;

import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What each player is in the middle of, of all that the barracks, a project of the civil service or the volunteers have one do (phase 28): one thing at a time, and what comes of it. Server thread. */
final class InCorso {
	/** What happens when it is done: how it went, from 0 to 2, and the points of those that count them. */
	@FunctionalInterface
	interface Fine {
		void finito(ServerPlayer p, ServerLevel city, Lavoro what, int vote, int points);
	}

	private record Uno(Lavoro cosa, Fine fine) {
	}

	private static final Map<UUID, Uno> TUTTI = new HashMap<>();

	private InCorso() {
	}

	static void clear() {
		TUTTI.clear();
	}

	/** What somebody is doing, or null. */
	static Lavoro di(ServerPlayer p) {
		Uno u = TUTTI.get(p.getUUID());
		return u == null ? null : u.cosa;
	}

	static boolean occupato(ServerPlayer p) {
		return TUTTI.containsKey(p.getUUID());
	}

	static void comincia(ServerPlayer p, Lavoro what, Fine end) {
		basta(p, false);
		if (it.trapanimafia.core.Lucidita.ferma(p)) {
			return;
		}
		TUTTI.put(p.getUUID(), new Uno(what, end));
	}

	/** Opens the sheet of what has just begun, when it has one; otherwise shuts the one it was chosen on. */
	static void apri(ServerPlayer p) {
		Lavoro w = di(p);
		if (w instanceof Lavoro.Lettera) {
			Pagine.apri(p, "lettera:");
		} else if (w != null && w.fogli() != null) {
			Pagine.apri(p, "quesito:");
		} else if (w != null) {
			Pagine.chiudi(p);
			p.closeContainer();
		}
	}

	/** Puts down what somebody was doing. */
	static void basta(ServerPlayer p, boolean said) {
		Uno was = TUTTI.remove(p.getUUID());
		if (was != null) {
			if (p.level() instanceof ServerLevel city) {
				was.cosa.finisce(city);
			}
			if (said) {
				p.sendSystemMessage(Component.translatable(Lavoro.K + "lasciato").withStyle(ChatFormatting.GRAY));
			}
		}
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now) {
		for (UUID id : List.copyOf(TUTTI.keySet())) {
			Uno u = TUTTI.get(id);
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
			if (u == null) {
				continue;
			}
			if (p == null || p != u.cosa.chi || p.level() != city) {
				TUTTI.remove(id);
				u.cosa.finisce(city);
				continue;
			}
			int how = u.cosa.tick(city, now);
			if (how == -2) {
				basta(p, true);
			} else if (how >= 0) {
				int points = u.cosa.punti();
				basta(p, false);
				u.fine.finito(p, city, u.cosa, how, points);
			}
		}
	}

	static void register() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> basta(handler.player, false));
		Pagine.register("quesito", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Lavoro w = di(p);
				return w == null || w.fogli() == null ? Pagina.VUOTA : w.fogli().pagina();
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Lavoro w = di(p);
				if (w != null && w.fogli() != null && action.length() == 1) {
					w.fogli().preme(action.charAt(0) - '0');
				}
			}
		});
		Pagine.register("lettera", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return di(p) instanceof Lavoro.Lettera letter && letter.meta < 2 ? PaginaConcorsi.lettera(letter.meta) : Pagina.VUOTA;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (di(p) instanceof Lavoro.Lettera letter && action.length() == 1) {
					letter.preme(action.charAt(0) - '0');
				}
			}
		});
	}
}
