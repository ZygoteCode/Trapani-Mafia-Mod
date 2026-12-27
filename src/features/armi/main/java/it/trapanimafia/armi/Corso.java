package it.trapanimafia.armi;

import it.trapanimafia.armi.Domande.Domanda;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The course on safety with who runs the line (phase 29 [AR-11, AR-16]): it is paid once, one sits in the classroom, listens to six things, answers three questions, and starts again for nothing until they are all right. Server thread. */
final class Corso {
	static final String LIBRO = "corso_armi";

	private static final class Lezioni {
		final long seme;
		int passo, toccata = -1, n, giuste, giro;
		List<Domanda> domande = List.of();
		boolean aperta, finita, promosso;

		Lezioni(long seed) {
			seme = seed;
		}
	}

	private static final Map<UUID, Lezioni> IN_CORSO = new HashMap<>();

	private Corso() {
	}

	static void clear() {
		IN_CORSO.clear();
	}

	/** Whether somebody is there to be taught: then who runs the line is in the classroom. */
	static boolean qualcuno() {
		return !IN_CORSO.isEmpty();
	}

	static void register() {
		Pagine.register(LIBRO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Lezioni l = IN_CORSO.get(p.getUUID());
				if (l == null) {
					return null;
				}
				if (l.finita) {
					return PaginaUffici.corsoEsito(l.promosso, l.giuste, l.domande.size());
				}
				return l.passo < Lezione.PASSI ? PaginaUffici.lezione(l.passo, l.seme + l.giro, l.toccata) : PaginaUffici.domanda(LIBRO, Component.translatable("trapani_mafia.armi.corso.titolo"), l.domande.get(l.n), l.n, l.domande.size());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Lezioni l = IN_CORSO.get(p.getUUID());
				if (l != null) {
					tocca(p, l, action.split("/"));
				}
			}
		});
	}

	private static void tocca(ServerPlayer p, Lezioni l, String[] w) {
		if (w[0].equals("ancora") && l.finita && !l.promosso) {
			l.finita = false;
			l.passo = 0;
			l.toccata = -1;
			l.n = 0;
			l.giuste = 0;
			l.giro++;
		} else if (w[0].equals("figura") && w.length == 2 && !l.finita && l.passo < Lezione.PASSI && Lezione.chiede(l.passo) && l.toccata < 0 && w[1].matches("[0-2]")) {
			l.toccata = Integer.parseInt(w[1]);
		} else if (w[0].equals("avanti") && w.length == 2 && !l.finita && w[1].equals(String.valueOf(l.passo)) && (l.toccata >= 0 || !Lezione.chiede(l.passo))) {
			l.toccata = -1;
			if (++l.passo == Lezione.PASSI) {
				l.domande = Lezione.domande(l.seme * 13 + l.giro);
			}
		} else if (w[0].equals("risposta") && w.length == 3 && !l.finita && l.passo == Lezione.PASSI && w[1].equals(String.valueOf(l.n)) && w[2].matches("[0-2]")) {
			l.giuste += l.domande.get(l.n).giusta() == Integer.parseInt(w[2]) ? 1 : 0;
			if (++l.n == l.domande.size()) {
				l.finita = true;
				l.promosso = l.giuste == l.domande.size();
				if (l.promosso) {
					long day = Carte.giorno(p);
					Carte.salva(p, Carte.di(p).rilascia(Documento.MANEGGIO, day));
					p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.8f, 1);
				}
				CittadinoEntity officer = Sezione.chi("direttore");
				if (officer != null) {
					officer.face(p, 100);
					officer.gesture(l.promosso ? Gesto.STRETTA_DI_MANO : Gesto.MANO_A_CARCIOFO);
					Spoken.key("trapani_mafia.armi.direttore." + (l.promosso ? "promosso" : "ancora")).aloud(officer, 110);
				}
			}
		}
	}

	/** What who runs the line answers to who asks for the course: what is in the way, or "siede". */
	static String presenta(ServerPlayer p) {
		long day = Carte.giorno(p);
		Documenti d = Carte.di(p);
		if (PaginaUffici.presto(Documento.MANEGGIO, d, day)) {
			return "gia";
		}
		if (!d.ha(Documento.TESSERA, day)) {
			return "tessera";
		}
		if (IN_CORSO.containsKey(p.getUUID())) {
			return "siede";
		}
		if (!Uffici.corso(day, Carte.ora(p))) {
			return "tardi";
		}
		if (!EconomyService.pay(p, Dati.prezzo("corso"), "trapani_mafia.ledger.corso_sicurezza", "")) {
			return "soldi";
		}
		IN_CORSO.put(p.getUUID(), new Lezioni(p.getUUID().getMostSignificantBits() ^ day));
		return "siede";
	}

	/** Every ten ticks. */
	static void tick(ServerLevel city) {
		for (Iterator<Map.Entry<UUID, Lezioni>> i = IN_CORSO.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Lezioni> e = i.next();
			Lezioni l = e.getValue();
			if (!(city.getEntity(e.getKey()) instanceof ServerPlayer p) || !Sezione.dentro(p)) {
				i.remove();
				continue;
			}
			if (Sezione.seduto(p)) {
				if (!l.aperta) {
					l.aperta = true;
					Pagine.mostra(p, LIBRO + ":");
				}
			} else {
				l.aperta = false;
				if (l.promosso) {
					i.remove();
				}
			}
		}
	}
}
