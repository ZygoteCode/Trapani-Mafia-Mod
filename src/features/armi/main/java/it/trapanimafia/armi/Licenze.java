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
				return PaginaUffici.licenze(Carte.di(p), Carte.pratiche(p), Carte.giorno(p));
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
			Carte.salva(p, d.denuncia(day));
			done = true;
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
