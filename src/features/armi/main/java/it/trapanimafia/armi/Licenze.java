package it.trapanimafia.armi;

import it.trapanimafia.armi.Pratiche.Fedina;
import it.trapanimafia.armi.Pratiche.Pratica;
import it.trapanimafia.armi.Pratiche.Stato;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.justice.JusticeData;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.justice.Offence;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.sim.Seating;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.monument.Monument;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.List;
import java.util.UUID;

/**
 * The window of the licences at the Questura (phase 29 [AR-10, AR-17]): one takes a number, asks, waits while the Carabinieri ask around, comes back for the paper; what one has is declared there. When the Questore says no one may write to
 * the Prefetto from the phone, and nobody can be hurried. Server thread.
 */
final class Licenze {
	static final String LIBRO = "licenze", CUSTODE = "licenze/questura";
	private static final long QUESTURA = 105517830L;
	/** Nobody: whoever has the window is kept there by {@link Custodi}, and nobody else sits at it. */
	private static final UUID NESSUNO = new UUID(0x7A29L, 1);
	private static volatile Premises.Spot posto;

	private Licenze() {
	}

	/** Where whoever has the window stands. */
	static Premises.Spot posto() {
		if (posto == null) {
			CityRepository.Loaded city = CityRepository.get();
			for (int b = 0; b < city.data().buildings().size(); b++) {
				if (city.data().buildings().get(b).osmRef() == QUESTURA) {
					Monument m = Monument.ofBuilding(city.data(), b);
					int[] at = m.posts().get(1);
					posto = new Premises.Spot(at[0], m.level(city.data(), city.index()) + 1, at[1], at[2], false);
				}
			}
		}
		return posto;
	}

	static void register() {
		Seating.desk(place -> place.ref() == QUESTURA ? new Seating.Desk(NESSUNO, posto()) : null);
		Usi.AL_LAVORO.add(e -> CUSTODE.equals(Custodi.chiave(e.residentId())));
		Usi.SPORTELLO.add((p, level, pos, state) -> {
			Premises.Spot at = posto();
			if (Math.abs(pos.getX() - at.x()) > 2 || Math.abs(pos.getZ() - at.z()) > 2 || !Parte.MODULO.acceso()) {
				return false;
			}
			Pagine.mostra(p, LIBRO + ":");
			return true;
		});
		Pagine.register(LIBRO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaUffici.licenze(Carte.di(p), Carte.pratiche(p), Carte.fascicolo(p), Carte.vigilato(p).consegna(), Carte.giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Licenze.tasto(p, action);
			}
		});
	}

	private static void tasto(ServerPlayer p, String action) {
		long day = Carte.giorno(p);
		Documenti d = Carte.di(p);
		Pratiche q = Carte.pratiche(p);
		String[] w = action.split("/");
		boolean done = false;
		if (w[0].equals("denuncia") && !d.daDenunciare().isEmpty()) {
			denuncia(p, day);
			done = true;
		} else if (w[0].equals("consegna") && !d.armi().isEmpty()) {
			Revoca.consegna(p);
			done = true;
		} else if (w[0].equals("deposito") && w.length == 2) {
			done = ritira(p, Integer.parseInt(w[1]), day);
		} else if (w.length == 2) {
			Documento what = PaginaUffici.SERVIZI.stream().filter(o -> o.id().equals(w[1])).findFirst().orElse(null);
			Pratica open = what == null ? null : q.di(what);
			if (what != null && w[0].equals("chiedi") && open == null && !PaginaUffici.presto(what, d, day) && Pratiche.manca(what, d, day).isEmpty()) {
				if (!EconomyService.pay(p, PaginaUffici.prezzo(what), "trapani_mafia.ledger.licenza", "")) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.licenze.soldi"));
					return;
				}
				Carte.salva(p, q.chiede(what, day, p.getUUID().getLeastSignificantBits()));
				done = true;
			} else if (open != null && w[0].equals("ritira") && open.stato() == Stato.PRONTA) {
				Carte.salva(p, d.rilascia(what, day));
				Carte.salva(p, q.senza(what));
				done = true;
			}
		}
		if (done) {
			p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.8f, 1);
			CittadinoEntity clerk = Custodi.chi(CUSTODE) == null ? null : it.trapanimafia.residents.ResidentsFeature.director().entityOf(Custodi.chi(CUSTODE));
			if (clerk != null) {
				clerk.gesture(Gesto.SERVE);
			}
		}
	}

	/** Everything that is still to be declared is declared, here or at a station: a receipt for each; a ticket when the three days have gone by [AR-17]. @return whether it was late */
	static boolean denuncia(ServerPlayer p, long day) {
		Documenti d = Carte.di(p);
		boolean late = d.inRitardo(day);
		for (Documenti.Detenuta one : d.daDenunciare()) {
			InMano.rende(p, CartaItem.ricevuta(p.getGameProfile().name(), one.matricola(), day));
		}
		Carte.salva(p, d.denuncia(day));
		if (late) {
			it.trapanimafia.civic.Verbali.issue(p, "armi_tardi", "", 15_000, "trapani_mafia.armi.prefettura", "prefettura");
		}
		return late;
	}

	/** What lies in the store goes back to who has the papers for it again. */
	private static boolean ritira(ServerPlayer p, int number, long day) {
		Fascicolo f = Carte.fascicolo(p);
		Fascicolo.Deposito one = f.in(number);
		if (one == null || !PaginaUffici.torna(one, Carte.di(p), day) || !EconomyService.pay(p, Fascicolo.CUSTODIA, "trapani_mafia.ledger.licenza", "")) {
			return false;
		}
		net.minecraft.world.item.ItemStack gun = new net.minecraft.world.item.ItemStack(ArmiFeature.di(one.arma()));
		Carica.metti(gun, Carica.NUOVA.matricola(number));
		Carte.salva(p, f.ritira(number));
		Carte.salva(p, Carte.di(p).prende(number, one.arma(), day, "").denuncia(day));
		InMano.rende(p, gun);
		return true;
	}

	/** In the morning: who still has something to declare is told so on the last two days. */
	static void ricorda(ServerPlayer p, long day) {
		for (Documenti.Detenuta one : Carte.di(p).daDenunciare()) {
			if (one.resta(day) == 1 || one.resta(day) == 0) {
				PhoneService.notify(p, Component.translatable("trapani_mafia.armi.licenze.titolo"), "questura", Component.translatable("trapani_mafia.armi.licenze.ricorda." + one.resta(day), Component.translatable("item.trapani_mafia." + one.arma()), Carica.scritta(one.matricola())));
			}
		}
	}

	/** What the office finds about somebody. */
	static Fedina fedina(ServerPlayer p) {
		JusticeData d = JusticeFeature.data(p);
		List<Fedina.Reato> done = d.record().stream().filter(o -> o.status().equals(Offence.CONVICTED)).map(o -> new Fedina.Reato(o.kind(), o.severity(), o.day())).toList();
		List<Fedina.Reato> open = d.record().stream().filter(o -> o.pending() || o.status().equals(Offence.IN_TRIAL)).map(o -> new Fedina.Reato(o.kind(), o.severity(), o.day())).toList();
		return new Fedina(done, open);
	}

	/** Every second: somebody at the window in its hours. */
	static void tick(ServerLevel city, long day, double hour) {
		if (Parte.MODULO.acceso() && Uffici.licenze(day, hour)) {
			Premises.Spot at = posto();
			Custodi.tiene(city, CUSTODE, 2_500, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 34 && r.identity().age() <= 64, at.x(), at.y(), at.z(), at.way(), null, null, null, Gesto.TIMBRA);
		}
	}

	/** Every five seconds, for each player: what has been decided meanwhile, and a message about it, by day. */
	static void decide(ServerPlayer p, long day, double hour) {
		Pratiche q = Carte.pratiche(p);
		if (hour < 9 || q.aperte().isEmpty()) {
			return;
		}
		Pratiche now = q.passa(fedina(p), Carte.di(p).divieto(), day);
		if (now.equals(q)) {
			return;
		}
		Carte.salva(p, now);
		for (Pratica one : now.aperte()) {
			Pratica was = q.di(one.cosa());
			if (was != null && was.stato() != one.stato()) {
				boolean prefect = was.stato() == Stato.RICORSO;
				PhoneService.notify(p, Component.translatable("trapani_mafia.armi.licenze." + (prefect ? "prefettura" : "titolo")), "questura",
						Component.translatable("trapani_mafia.armi.licenze.messaggio." + (prefect ? "ricorso." : "") + one.stato().name().toLowerCase(java.util.Locale.ROOT), Component.translatable(one.cosa().key()), Component.translatable(one.motivo().key())));
			}
		}
	}
}
