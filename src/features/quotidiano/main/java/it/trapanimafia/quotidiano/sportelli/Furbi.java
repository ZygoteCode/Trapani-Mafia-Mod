package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sportelli.Fila.Posto;
import it.trapanimafia.quotidiano.sportelli.Uffici.Aperto;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * «Only a question» (phase 32 [AD-8]): once in a while the last who has come asks who is about to be called whether they may go before. One lets them, one says kindly that there is a number, one has only a question too. And the other
 * way round: who tries it themselves is let through once in four times, and heard by everybody the other three. Server thread.
 */
final class Furbi {
	private static final String T = "trapani_mafia.fila.furbo.";
	/** With which number somebody has already been asked, or has already tried. */
	private static final Map<UUID, Integer> CHIESTO = new HashMap<>();
	private static final Set<UUID> PROVATO = new HashSet<>();

	private Furbi() {
	}

	static void clear() {
		CHIESTO.clear();
		PROVATO.clear();
	}

	/** Whether with this number somebody comes to ask: always the same answer for the same number and day. Pure. */
	static boolean arriva(int numero, long day) {
		return Math.floorMod(CityHash.mix(numero * 131L + day * 7_919L), 100L) < 42;
	}

	/** Whether a player who tries it gets away with it. Pure. */
	static boolean riesce(int numero, long day) {
		return Math.floorMod(CityHash.mix(numero * 977L ^ day * 31L), 4L) == 0;
	}

	static void tick(ServerPlayer p, Aperto a, double hour) {
		Posto mine = a == null || a.fila == null ? null : a.fila.di(Uffici.mio(p));
		if (mine == null || !TrapaniConfig.get().everyday.queues) {
			PROVATO.remove(p.getUUID());
			return;
		}
		int before = a.fila.davantiA(mine.chi);
		if (mine.sportello >= 0 || before < 0 || before > 2 || CHIESTO.getOrDefault(p.getUUID(), 0) == mine.numero || !arriva(mine.numero, a.giorno) || a.lontano(p.getX(), p.getZ()) > 13) {
			return;
		}
		Posto last = null;
		for (Posto q : a.fila.attesa()) {
			last = !q.giocatore() && q.numero > mine.numero ? q : last;
		}
		CittadinoEntity e = last == null ? null : Vita.al(Uffici.chiave(a, last));
		if (e == null || e.resident() == null) {
			return;
		}
		CHIESTO.put(p.getUUID(), mine.numero);
		e.face(p, 160);
		e.gesture(Gesto.MANO_A_CARCIOFO);
		int which = (int) Math.floorMod(CityHash.mix(mine.numero * 7L + a.giorno), 4L);
		Vita.dice(e, "fila.furbo.chiede." + which);
		Scelte.quandoVuole(p, Component.literal(e.resident().fullName()), Component.translatable(T + "chiede." + which), List.of(
				new Scelte.Opzione(Component.translatable(T + "prego"), q -> passa(q, a, e)),
				new Scelte.Opzione(Component.translatable(T + "numero"), q -> {
					Vita.dice(e, "fila.furbo.scusi");
					Vita.affetto(q, e.resident(), 1);
					Vita.sotto(q, ChatFormatting.GREEN, "fila.furbo.sala");
				}),
				Scelte.Opzione.esce(Component.translatable(T + "anche_io"), q -> {
					e.gesture(Gesto.RIDE);
					Vita.dice(e, "fila.furbo.ride");
				})));
	}

	private static void passa(ServerPlayer p, Aperto a, CittadinoEntity e) {
		Posto gone = a.fila.faPassare(Uffici.mio(p));
		if (gone == null) {
			return;
		}
		Vita.dice(e, "fila.furbo.grazie");
		Vita.affetto(p, e.resident(), 3);
		TrapaniScheduler.later(60, server -> {
			List<CittadinoEntity> others = Uffici.compagni(p);
			if (!others.isEmpty() && !p.hasDisconnected()) {
				Vita.dice(others.getLast(), "fila.furbo.sospira");
			}
		});
	}

	/** A player says it to who waits: «only a question». */
	static Spoken prova(ServerPlayer p, CittadinoEntity to) {
		Aperto a = Uffici.dove(p);
		Posto mine = a == null ? null : a.fila.di(Uffici.mio(p));
		if (mine == null || mine.sportello >= 0 || !PROVATO.add(p.getUUID())) {
			return null;
		}
		if (riesce(mine.numero, a.giorno)) {
			a.fila.davanti(mine.chi);
			return Spoken.key(T + "io.va");
		}
		for (CittadinoEntity e : Uffici.compagni(p)) {
			e.face(p, 60);
			e.gesture(Gesto.NZU);
			Vita.affetto(p, e.resident(), -1);
		}
		return Spoken.key(T + "io.no");
	}

	static boolean provato(ServerPlayer p) {
		return PROVATO.contains(p.getUUID());
	}
}
