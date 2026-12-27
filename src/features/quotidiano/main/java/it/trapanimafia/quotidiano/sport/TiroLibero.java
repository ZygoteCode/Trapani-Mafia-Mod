package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sport.Filo.Basta;
import it.trapanimafia.quotidiano.sport.Filo.Fare;
import it.trapanimafia.quotidiano.sport.Filo.Modo;
import it.trapanimafia.quotidiano.sport.Filo.Palla;
import it.trapanimafia.quotidiano.sport.Filo.Quadro;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Alone with a ball at a hoop (phase 32 [NC3-117]): whoever has a ball of the basket in the hand near a real hoop shoots as in a match, and counts how many go in one after the other. The best row of the place is that of somebody who lives there,
 * until one does better. A shot counts from beyond the line of the free ones; from nearer it goes in and is only good for the mood. Server thread.
 */
final class TiroLibero {
	/** One at a hoop. */
	private static final class Prova {
		/** The number of the body: the ball in the air is told by it. */
		int chi;
		Campi.Voce voce;
		Campo meta;
		Volo volo;
		double entra;
		boolean dentro, vale;
		long torna = -1;
		int fila;
		Component parola = Component.empty();
		long parolaFino;
		Quadro detto;
	}

	/** From how far one may shoot; from where it counts, in blocks from the ring. */
	private static final double FIN_DOVE = 9.5, LUNETTA = 4.2;
	private static final Map<UUID, Prova> PROVE = new HashMap<>();
	private static Item pallone;

	private TiroLibero() {
	}

	static void register() {
	}

	private static boolean haPalla(ServerPlayer p) {
		if (pallone == null) {
			pallone = BuiltInRegistries.ITEM.getValue(TrapaniIds.id("pallone"));
		}
		return p.getMainHandItem().is(pallone);
	}

	/** Every second: who has come to a hoop with a ball, who has gone. */
	static void secondo(ServerLevel city, long day) {
		for (ServerPlayer p : city.players()) {
			Prova had = PROVE.get(p.getUUID());
			Campo meta = haPalla(p) && !Partite.gioca(p) && !p.isPassenger() ? canestro(p) : null;
			if (meta == null) {
				if (had != null && had.volo == null) {
					lascia(p);
				}
			} else if (had == null || !had.voce.id().equals(meta.id()) || Math.hypot(had.meta.x() - meta.x(), had.meta.z() - meta.z()) > 1) {
				Prova n = new Prova();
				n.voce = Campi.di(meta.id());
				n.meta = meta;
				n.chi = p.getId();
				PROVE.put(p.getUUID(), n);
				manda(p, n, p.level().getGameTime());
			}
		}
	}

	/** The half of the pitch before the nearest hoop, when nobody plays a match there; null when there is none within reach. */
	private static Campo canestro(ServerPlayer p) {
		for (Campi.Voce v : Campi.vicini(p.getX(), p.getZ(), 26)) {
			Campo c = v.sport() == Sport.BASKET ? Campi.campo(v) : null;
			if (c == null || Math.abs(p.getY() - c.y()) > 3) {
				continue;
			}
			for (int side : new int[] {-1, 1}) {
				if (side == UnoControUno.lato(v.id()) && Partite.viva(v.id())) {
					continue; // two are playing at that one: the other hoop is free
				}
				Campo half = UnoControUno.meta(c, side);
				double[] at = half.campo(p.getX(), p.getZ());
				if (Math.hypot(at[0], at[1]) < FIN_DOVE + 1.5 && at[0] > -1) {
					return half;
				}
			}
		}
		return null;
	}

	/** It is put down. */
	static void lascia(ServerPlayer p) {
		Prova a = PROVE.remove(p.getUUID());
		if (a != null) {
			posa(p.level().getServer().getLevel(TrapaniWorld.LEVEL), a);
			if (!p.hasDisconnected()) {
				ServerPlayNetworking.send(p, new Basta("solo"));
				Corpo.libera(p);
			}
		}
	}

	/** The ball is nobody's: whoever sees it in the air does not see it any more. */
	private static void posa(ServerLevel city, Prova a) {
		if (city != null && (a.volo != null || a.torna >= 0)) {
			Palla gone = new Palla("solo/" + a.chi, 0, "economy:pallone", Modo.VIA, -1, new Volo(0, 0, 0, 0, 0, 0, Volo.G, 0));
			city.players().forEach(o -> ServerPlayNetworking.send(o, gone));
		}
	}

	static void tasto(ServerPlayer p, Filo.Tasto t) {
		Prova a = PROVE.get(p.getUUID());
		if (a == null || a.volo != null || a.torna >= 0) {
			return;
		}
		if (t.mossa() == Filo.Mossa.PREME) {
			Corpo.fa(p, Gesto.TIRA_A_CANESTRO);
			return;
		}
		if (t.mossa() != Filo.Mossa.LASCIA || t.tenuto() <= Uno.FINTA) {
			return;
		}
		long now = p.level().getGameTime();
		double[] at = a.meta.campo(p.getX(), p.getZ());
		double far = Math.hypot(at[0], at[1]);
		if (far > FIN_DOVE || far < 0.4) {
			dice(a, now, "troppo_lontano");
			manda(p, a, now);
			return;
		}
		SplittableRandom luck = new SplittableRandom(p.getRandom().nextLong());
		double good = riesce(far, t.tenuto());
		a.dentro = luck.nextDouble() < good;
		a.vale = far >= LUNETTA;
		double side = luck.nextDouble() * Math.PI * 2, off = a.dentro ? 0.04 : good < 0.12 ? 0.5 : Uno.RAGGIO * (0.9 + 0.3 * luck.nextDouble());
		a.volo = Volo.arco(at[0], 2.3 + (p.getY() - a.meta.y()), at[1], off * Math.cos(side), Uno.ANELLO, off * Math.sin(side), 0.5 + 0.11 * far, Volo.G, now);
		a.entra = a.volo.scende(Uno.ANELLO);
		dice(a, now, good >= 0.7 ? "tiro.perfetto" : good >= 0.45 ? "tiro.buono" : good >= 0.2 ? "tiro.difficile" : "tiro.fuori_tempo");
		tutti(p, new Palla("solo/" + p.getId(), 0, "economy:pallone", Modo.VOLO, p.getId(), a.meta.mondo(a.volo)));
		manda(p, a, now);
	}

	/** The chance of a shot from there held for so long, with nobody in the way. Pure, but for the option of the time. */
	static double riesce(double far, int held) {
		double range = far < 2 ? 1 : far < 4.5 ? 1 - 0.03 * (far - 2) : far < 7.6 ? 0.925 - 0.06 * (far - 4.5) : Math.max(0.2, 0.74 - 0.14 * (far - 7.6));
		return Math.clamp(0.02 + 0.96 * Tempismo.di(held - Uno.MEGLIO, Uno.TEMPO) * range, 0.01, 0.97);
	}

	static void tick(ServerLevel city, long now) {
		for (Map.Entry<UUID, Prova> e : Map.copyOf(PROVE).entrySet()) {
			Prova a = e.getValue();
			if (!(city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p)) {
				ServerPlayer away = city.getServer().getPlayerList().getPlayer(e.getKey());
				if (away != null) { // through a portal with the ball in hand: their hands are free again
					lascia(away);
				} else {
					PROVE.remove(e.getKey());
					posa(city, a);
				}
				continue;
			}
			if (a.volo != null && now >= a.entra) {
				double x = a.meta.x(), z = a.meta.z();
				city.playSound(null, x, a.meta.y() + 3, z, a.dentro ? QuotidianoSuoni.RETINA : QuotidianoSuoni.FERRO, SoundSource.PLAYERS, 0.9f, 1);
				double[] in = a.volo.a(a.entra);
				Volo down = a.dentro ? new Volo(0, Uno.ANELLO - 0.1, 0, 0.01, -0.04, 0, Volo.G, now) : Volo.arco(in[0], in[1] + 0.1, in[2], 1.4 + p.getRandom().nextDouble() * 1.8, Uno.PALLA, (p.getRandom().nextDouble() - 0.5) * 3, 0.4, Volo.G, now);
				tutti(p, new Palla("solo/" + p.getId(), 0, "economy:pallone", Modo.VOLO, -1, a.meta.mondo(down)));
				a.volo = null;
				a.torna = now + 24;
				if (a.dentro && a.vale) {
					a.fila++;
					dice(a, now, "di_fila", a.fila);
					Partite.primato(p, a.voce, "canestri", a.fila);
				} else if (a.dentro) {
					dice(a, now, "da_vicino");
				} else {
					if (a.fila >= 3) {
						Vita.sotto(p, ChatFormatting.GRAY, "sport.fila_finita", a.fila);
					}
					a.fila = 0;
				}
				manda(p, a, now);
			}
			if (a.torna >= 0 && now >= a.torna) { // the ball comes back: one goes on
				a.torna = -1;
				tutti(p, new Palla("solo/" + p.getId(), 0, "economy:pallone", Modo.VIA, -1, new Volo(0, 0, 0, 0, 0, 0, Volo.G, 0)));
				manda(p, a, now);
			}
		}
	}

	private static void dice(Prova a, long now, String key, Object... args) {
		a.parola = Component.translatable("trapani_mafia.sport." + key, args);
		a.parolaFino = now + 40;
	}

	private static void manda(ServerPlayer p, Prova a, long now) {
		Primati.Primato best = Primati.di(p.level().getServer(), "canestri/" + a.voce.id(), a.voce.x(), a.voce.z(), 6, 11);
		boolean ready = a.volo == null && a.torna < 0;
		Quadro q = new Quadro("solo", Sport.BASKET, 0, ready ? Fare.TIENI : Fare.NIENTE, List.of(p.getGameProfile().name(), best.di()), List.of(String.valueOf(a.fila), String.valueOf(best.quanto())), now < a.parolaFino ? a.parola : Component.empty(),
				a.meta.x(), a.meta.y(), a.meta.z(), Uno.MEGLIO, (float) (Uno.TEMPO * Tempismo.largo()));
		if (!q.equals(a.detto)) {
			a.detto = q;
			ServerPlayNetworking.send(p, q);
		}
	}

	private static void tutti(ServerPlayer p, Palla what) {
		for (ServerPlayer o : ((ServerLevel) p.level()).players()) {
			if (o.distanceToSqr(p) < 60 * 60) {
				ServerPlayNetworking.send(o, what);
			}
		}
	}

	static void clear() {
		PROVE.clear();
	}
}
