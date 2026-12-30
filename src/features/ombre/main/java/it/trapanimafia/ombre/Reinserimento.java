package it.trapanimafia.ombre;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TerraRitrovata;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Work again (phase 30 [DD-24]): a place among the olive trees of «Terra Ritrovata», for thirty days and for half the wage, to whoever has got to the end of something. Server thread. */
final class Reinserimento {
	static final String T = "trapani_mafia.ombre.borsa.";
	/** What a member of the cooperative carries: see its land, in the town. */
	private static final String SOCIO = "socio_terra";
	private static final int META = 50;
	private static final Oggi MOSTRATA = new Oggi("ombre_borsa");

	private Reinserimento() {
	}

	static void register() {
		TerraRitrovata.quota = p -> Taccuino.borsa(p).attiva() ? META : 0;
		var before = TerraRitrovata.turno;
		TerraRitrovata.turno = (p, day) -> {
			before.accept(p, day);
			Borsa b = Taccuino.borsa(p);
			if (b.attiva()) {
				Taccuino.salva(p, b.turno());
				Ombre.salva(p, Ombre.di(p).aiuta(5, 1));
			}
		};
		Pagine.register("borsa", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Reinserimento.pagina(Taccuino.borsa(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Borsa b = Taccuino.borsa(p);
				if (action.equals("si") && b.aspetta()) {
					Taccuino.salva(p, b.accetta(Ombre.giorno(p)));
					sms(p, "sms.inizio");
					Pagine.apri(p, "borsa:");
				} else if (action.equals("poi")) {
					Pagine.chiudi(p);
				}
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	private static void sms(ServerPlayer p, String key, Object... args) {
		PhoneService.notify(p, t("mittente"), "campo", t(key, args));
	}

	static Pagina pagina(Borsa b) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).disegno(ulivi());
		if (b.aspetta()) {
			return w.testo(t("offre")).dato(t("durata"), t("giorni", Borsa.DURATA)).dato(t("paga"), t("meta")).tasto(t("si"), "borsa:si").tasto(t("poi"), "borsa:poi").pagina("borsa");
		}
		if (b.attiva()) {
			return w.testo(t("in_corso")).dato(t("turni"), Component.literal(b.turni() + "/" + Borsa.PIENI)).dato(t("fino"), Agenda.data(b.da() + Borsa.DURATA)).piccolo(t("orario")).pagina("borsa");
		}
		return w.testo(t(b.esito() == 1 ? "assunto" : "non_ancora")).pagina("borsa");
	}

	private static Disegno ulivi() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(60).pieno(0, 0, w, 60, 0xCFE6EE).pieno(0, 26, w, 60, 0xB98A5A).poligono(0x9C8A9A, 100, 26, 128, 12, 160, 26);
		for (int k = 0; k < 5; k++) {
			int x = 18 + 36 * k, y = 34 + 4 * (k % 2);
			d.pieno(x - 2, y, x + 3, y + 14, 0x6B5238).poligono(0x8FA57A, x - 15, y + 1, x - 12, y - 10, x - 2, y - 15, x + 9, y - 13, x + 15, y - 3, x + 11, y + 4, x - 9, y + 5).pieno(x - 6, y - 7, x - 4, y - 5, 0x4A3E5A).pieno(x + 4, y - 4, x + 6, y - 2, 0x4A3E5A);
		}
		return d.pieno(62, 46, 84, 56, 0xB88D55).cornice(62, 46, 83, 55, 0x7E5C34).pieno(65, 43, 81, 47, 0x4A3E5A).pieno(124, 48, 142, 57, 0xB88D55).cornice(124, 48, 141, 56, 0x7E5C34);
	}

	/** Something is over, and well: a message from the cooperative. */
	static void offre(ServerPlayer p, long day) {
		Borsa b = Taccuino.borsa(p), next = b.offre(day);
		if (next != b) {
			Taccuino.salva(p, next);
			sms(p, "sms.offerta");
		}
	}

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p) {
		Borsa b = Taccuino.borsa(p);
		long day = Ombre.giorno(p);
		if (b.aspetta() && b.offerta() == day - 1 && Taccuino.ora(p) >= 9 && MOSTRATA.getOrDefault(p.getUUID(), -1L) != day) {
			MOSTRATA.put(p.getUUID(), day);
			Pagine.quandoVuole(p, "borsa:");
		}
		Borsa next = b.passa(day, CityHash.mix(p.getUUID().getLeastSignificantBits() ^ b.da() * 0x51ED27L));
		if (next == b) {
			return;
		}
		Taccuino.salva(p, next);
		if (next.esito() == 1) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withFlag(SOCIO));
			Taccuino.salva(p, Richiami.NESSUNO); // with their letter whoever had let one go opens the door again
		}
		sms(p, next.esito() == 1 ? "sms.assunto" : "sms.non_ancora");
		Pagine.quandoVuole(p, "borsa:");
	}
}
