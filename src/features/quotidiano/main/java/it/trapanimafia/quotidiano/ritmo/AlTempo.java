package it.trapanimafia.quotidiano.ritmo;

import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sport.Filo;
import it.trapanimafia.quotidiano.sport.Filo.Basta;
import it.trapanimafia.quotidiano.sport.Filo.Fare;
import it.trapanimafia.quotidiano.sport.Filo.Quadro;
import it.trapanimafia.quotidiano.sport.Sport;
import it.trapanimafia.quotidiano.sport.Tempismo;
import it.trapanimafia.residents.model.Gesto;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Whoever is doing something in time: a net, an oar, a dance, a drum (phase 32 [NC3-104, NC3-111, NC3-112]). The beats go on by themselves; who gives them says what happens at each. Server thread. */
public final class AlTempo {
	/** What follows the beats. */
	public interface Ascolto {
		/** A beat sounds, whoever is there to move. */
		default void suona(ServerPlayer p, int beat, boolean pull) {
		}

		/** One has moved, or has not: how right. */
		default void mossa(ServerPlayer p, double how) {
		}

		/** It is over: how right in all, and whether one has stayed to the end. */
		void fine(ServerPlayer p, double how, boolean stayed);
	}

	private static final class Sessione {
		final ServerPlayer p;
		final Ritmo r;
		final String nome;
		final Gesto gesto;
		final double x, y, z, reach;
		final Ascolto chi;
		Component parola = Component.empty();
		long parolaFino;
		Quadro detto;

		Sessione(ServerPlayer p, Ritmo r, String nome, Gesto gesto, double x, double y, double z, double reach, Ascolto chi) {
			this.p = p;
			this.r = r;
			this.nome = nome;
			this.gesto = gesto;
			this.x = x;
			this.y = y;
			this.z = z;
			this.reach = reach;
			this.chi = chi;
		}
	}

	private static final Map<UUID, Sessione> IN_CORSO = new HashMap<>();

	private AlTempo() {
	}

	/**
	 * A player begins.
	 *
	 * @param name    the key of what it is called, over the count
	 * @param gesture what the body does at every pull, or null
	 * @param reach   how far one may go from the place before one has left; 0: as far as one likes
	 */
	public static void comincia(ServerPlayer p, String name, Ritmo r, Gesto gesture, double x, double y, double z, double reach, Ascolto who) {
		smette(p, false);
		IN_CORSO.put(p.getUUID(), new Sessione(p, r, name, gesture, x, y, z, reach, who));
	}

	public static boolean tiene(ServerPlayer p) {
		return IN_CORSO.containsKey(p.getUUID());
	}

	private static void smette(ServerPlayer p, boolean stayed) {
		Sessione s = IN_CORSO.remove(p.getUUID());
		if (s != null) {
			if (!p.hasDisconnected()) {
				ServerPlayNetworking.send(p, new Basta("ritmo"));
				Corpo.libera(p);
			}
			s.chi.fine(p, s.r.media(), stayed);
		}
	}

	public static void tasto(ServerPlayer p, Filo.Tasto t) {
		Sessione s = IN_CORSO.get(p.getUUID());
		if (s == null || t.mossa() != Filo.Mossa.PREME) {
			return;
		}
		long now = p.level().getGameTime();
		double v = s.r.muove(now, Tempismo.largo());
		if (v < 0) {
			return;
		}
		if (s.gesto != null) {
			Corpo.fa(p, s.gesto);
		}
		dice(s, now, v >= 0.85 ? "ritmo.insieme" : v >= 0.45 ? "ritmo.quasi" : "ritmo.fuori");
		s.chi.mossa(p, v);
	}

	private static void dice(Sessione s, long now, String key) {
		s.parola = Component.translatable("trapani_mafia.sport." + key);
		s.parolaFino = now + 24;
	}

	public static void tick(ServerLevel city, long now) {
		for (Sessione s : List.copyOf(IN_CORSO.values())) {
			ServerPlayer p = s.p;
			if (p.hasDisconnected() || !p.isAlive() || s.reach > 0 && (p.level() != city || p.distanceToSqr(s.x, s.y, s.z) > s.reach * s.reach)) {
				smette(p, false);
				if (!p.hasDisconnected()) {
					Vita.sotto(p, ChatFormatting.GRAY, "sport.ritmo.via");
				}
				continue;
			}
			int beat = s.r.suona(now);
			if (beat >= 0) {
				s.chi.suona(p, beat, s.r.tira(beat));
			}
			int lost = s.r.perse(now);
			for (int k = 0; k < lost; k++) {
				dice(s, now, "ritmo.persa");
				s.chi.mossa(p, 0);
			}
			if (IN_CORSO.get(p.getUUID()) != s) {
				continue; // it has been ended by what follows it
			}
			if (s.r.finito(now)) {
				smette(p, true);
				continue;
			}
			int next = s.r.prossima(now);
			long left = s.r.battute() - Math.max(0, (now - s.r.da) / s.r.passo);
			Quadro q = new Quadro("ritmo", Sport.RITMO, 0, next < 0 ? Fare.NIENTE : Fare.BATTI, List.of(s.nome, ""), List.of(Math.round(s.r.media() * 100) + "%", String.valueOf(left)), now < s.parolaFino ? s.parola : Component.empty(), s.x, s.y, s.z,
					next < 0 ? 0 : s.r.quando(next), (float) (6 * Tempismo.largo()));
			if (!q.equals(s.detto)) {
				s.detto = q;
				ServerPlayNetworking.send(p, q);
			}
		}
	}

	/** What follows the beats has had enough. */
	public static void ferma(ServerPlayer p) {
		smette(p, true);
	}

	public static void clear() {
		IN_CORSO.clear();
	}
}
