package it.trapanimafia.armi;

import it.trapanimafia.armi.Domande.Domanda;
import it.trapanimafia.armi.Domande.Materia;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The exam before the commission (phase 29 [AR-8]): one says one is there, sits down at a desk, answers twenty questions, hears at once how it went. The seat may be booked from the phone or paid for there. Server thread. */
final class Esame {
	static final String LIBRO = "esame_caccia";

	private static final class Foglio {
		final List<Domanda> domande;
		final Map<Materia, Integer> sbagliate = new EnumMap<>(Materia.class);
		int n, giuste;
		boolean aperto, finito;

		Foglio(long seed) {
			domande = Domande.foglio(seed);
		}
	}

	private static final Map<UUID, Foglio> FOGLI = new HashMap<>();

	private Esame() {
	}

	static void clear() {
		FOGLI.clear();
	}

	static void register() {
		Pagine.register(LIBRO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Foglio f = FOGLI.get(p.getUUID());
				if (f == null) {
					return null;
				}
				return f.finito ? PaginaUffici.esito(f.giuste, f.domande.size(), minimo(), f.sbagliate) : PaginaUffici.domanda(LIBRO, Component.translatable("trapani_mafia.armi.esame.titolo"), f.domande.get(f.n), f.n, f.domande.size());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Foglio f = FOGLI.get(p.getUUID());
				String[] w = action.split("/");
				if (f == null || f.finito || w.length != 3 || !w[0].equals("risposta") || !w[1].equals(String.valueOf(f.n)) || !w[2].matches("[0-2]")) {
					return; // a button of a sheet that has already been turned
				}
				Domanda q = f.domande.get(f.n);
				if (q.giusta() == Integer.parseInt(w[2])) {
					f.giuste++;
				} else {
					f.sbagliate.merge(q.materia(), 1, Integer::sum);
				}
				if (++f.n >= f.domande.size()) {
					finisce(p, f);
				}
			}
		});
	}

	static int minimo() {
		return (int) Dati.numero("esame.minimo");
	}

	/** What the president answers to who says they are there for the exam: what is in the way, or "siede" when they may sit down. */
	static String presenta(ServerPlayer p) {
		long day = Carte.giorno(p);
		Pratiche q = Carte.pratiche(p);
		if (Carte.ha(p, Documento.ABILITAZIONE)) {
			return "gia";
		}
		if (FOGLI.containsKey(p.getUUID()) && !FOGLI.get(p.getUUID()).finito) {
			return "riprende";
		}
		if (day < q.riprova()) {
			return "presto";
		}
		if (q.prenotato() != day && !EconomyService.pay(p, Dati.prezzo("esame"), "trapani_mafia.ledger.esame_caccia", "")) {
			return "soldi";
		}
		FOGLI.put(p.getUUID(), new Foglio(p.getUUID().getLeastSignificantBits() ^ day * 0x9E3779B97F4A7C15L ^ q.prove()));
		return "siede";
	}

	/** Books the next morning there is. @return its day, or -1 when it cannot be */
	static long prenota(ServerPlayer p) {
		long day = Carte.giorno(p);
		Pratiche q = Carte.pratiche(p);
		if (Carte.ha(p, Documento.ABILITAZIONE) || q.prenotato() >= day) {
			return -1;
		}
		long when = Pratiche.seduta(Math.max(q.riprova(), day + (Carte.ora(p) < Dati.numero("esame.alle") - 1 ? 0 : 1)));
		if (!EconomyService.pay(p, Dati.prezzo("esame"), "trapani_mafia.ledger.esame_caccia", "")) {
			return -1;
		}
		Carte.salva(p, q.prenota(when));
		return when;
	}

	/** Every ten ticks: whoever has said they are there gets the sheet as soon as they sit; whoever leaves the room leaves it on the desk. */
	static void tick(ServerLevel city) {
		for (Iterator<Map.Entry<UUID, Foglio>> i = FOGLI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Foglio> e = i.next();
			Foglio f = e.getValue();
			if (!(city.getEntity(e.getKey()) instanceof ServerPlayer p)) {
				i.remove();
				continue;
			}
			boolean sits = Sezione.seduto(p);
			if (sits && !f.aperto && !f.finito) {
				f.aperto = true;
				Pagine.mostra(p, LIBRO + ":");
				city.playSound(null, p.blockPosition(), ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.5f, 1);
			} else if (!sits) {
				f.aperto = false;
				if (f.finito || !Sezione.dentro(p)) {
					i.remove();
					if (!f.finito && f.n > 0) { // a sheet left half way counts as one that did not go well
						Carte.salva(p, Carte.pratiche(p).esaminato(false, Carte.giorno(p)));
						p.sendSystemMessage(Component.translatable("trapani_mafia.armi.esame.lasciato").withStyle(ChatFormatting.YELLOW));
					}
				}
			}
		}
	}

	private static void finisce(ServerPlayer p, Foglio f) {
		f.finito = true;
		long day = Carte.giorno(p);
		boolean passed = f.giuste >= minimo();
		Carte.salva(p, Carte.pratiche(p).esaminato(passed, day));
		ServerLevel city = p.level();
		if (passed) {
			Carte.salva(p, Carte.di(p).rilascia(Documento.ABILITAZIONE, day));
			city.playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.8f, 1);
		}
		CittadinoEntity head = Sezione.chi("commissione/0");
		if (head != null) {
			head.face(p, 100);
			head.gesture(passed ? Gesto.APPLAUDE : Gesto.NZU);
			Spoken.key("trapani_mafia.armi.commissione.esito." + (passed ? "si." : "no.") + Math.floorMod(day, 2L)).aloud(head, 120);
		}
		for (int k = 1; passed && k < 3; k++) {
			CittadinoEntity other = Sezione.chi("commissione/" + k);
			if (other != null) {
				other.gesture(Gesto.APPLAUDE);
			}
		}
	}
}
