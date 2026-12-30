package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.ombre.Procedimento.Fase;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** The office of the Prefecture that writes to one (phase 30 [DD-15]): a letter, a door on Viale Regina Margherita on the mornings of the week, somebody with a folder who asks three things and writes little. Server thread. */
final class Prefettura implements DialogueOptions.Provider {
	static final String T = "trapani_mafia.ombre.prefettura.";
	/** Before the façade of the Government Palace; the hours of the office. */
	private static final int X = 134, Z = -63;
	static final double APRE = 9, CHIUDE = 13;
	private static final Oggi TORNATA = new Oggi("ombre_patente");

	static void register() {
		DialogueOptions.register(new Prefettura());
		Autoscuola.SOSPESA = p -> Regole.permesso(Cosa.CONTROLLI) && Taccuino.procedimento(p).senzaPatente(Ombre.giorno(p));
		Agenda.register((p, from, to, out) -> {
			Procedimento q = Taccuino.procedimento(p);
			if ((q.fase() == Fase.CONVOCATO || q.fase() == Fase.SCELTA) && q.giorno() >= from && q.giorno() <= to) {
				out.accept(new Agenda.Impegno(q.giorno(), APRE, Agenda.Tipo.IMPEGNO, Component.translatable(T + "agenda")));
			}
		});
		Pagine.register("prefettura", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Procedimento q = Taccuino.procedimento(p);
				return about.equals("lettera") ? lettera(q) : about.equals("fine") ? fine(q) : q.fase() == Fase.SCELTA ? scelta() : domanda(q);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				long day = Ombre.giorno(p);
				Procedimento q = Taccuino.procedimento(p);
				if (action.equals("portami")) {
					Pagine.portami(p, Component.translatable(T + "nome"), X, Z - 2);
				} else if (q.atteso(day) && action.length() == 1 && Character.isDigit(action.charAt(0)) && q.fase() == Fase.CONVOCATO) {
					Procedimento next = q.risponde(action.charAt(0) - '0', day);
					Taccuino.salva(p, next);
					Pagine.apri(p, next.fase() == Fase.NIENTE ? "prefettura:fine" : "prefettura:");
				} else if (q.fase() == Fase.SCELTA && (action.equals("programma") || action.equals("sospesa"))) {
					Taccuino.salva(p, q.sceglie(action.equals("programma"), day));
					Pagine.apri(p, "prefettura:fine");
				}
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	// ------------------------------------------------------------------ the pages

	static Pagina lettera(Procedimento q) {
		return new Pagina.Penna().titolo(t("lettera.titolo")).disegno(busta()).testo(t("lettera.testo")).dato(t("lettera.quando"), Agenda.data(q.giorno())).dato(t("lettera.entro"), Agenda.data(q.scade())).dato(t("lettera.ore"), Component.literal("9-13")).riga()
				.piccolo(t("lettera.nota")).tasto(t("portami"), "prefettura:portami").pagina("prefettura/lettera");
	}

	static Pagina domanda(Procedimento q) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("colloquio.titolo", q.domanda() + 1, Procedimento.DOMANDE)).disegno(stanza(q.domanda())).testo(t("colloquio." + q.domanda()));
		for (int k = 0; k < 3; k++) {
			w.tasto(t("colloquio." + q.domanda() + ".r" + k), "prefettura:" + k);
		}
		return w.pagina("prefettura");
	}

	static Pagina scelta() {
		return new Pagina.Penna().titolo(t("scelta.titolo")).disegno(stanza(3)).testo(t("scelta.testo")).tasto(t("scelta.programma", Procedimento.PRESENZE, Procedimento.DURATA), "prefettura:programma").tasto(t("scelta.sospesa", Procedimento.SOSPENSIONE), "prefettura:sospesa")
				.riga().piccolo(t("scelta.nota")).pagina("prefettura");
	}

	static Pagina fine(Procedimento q) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("fine.titolo")).disegno(viale(q.fase() == Fase.SOSPESO));
		return switch (q.fase()) {
			case PROGRAMMA -> w.testo(t("fine.programma")).dato(t("fine.presenze"), Component.literal(q.presenze() + "/" + Procedimento.PRESENZE)).dato(t("fine.entro"), Agenda.data(q.giorno())).pagina("prefettura/fine");
			case SOSPESO -> w.testo(t("fine.sospeso")).dato(t("fine.torna"), Agenda.data(q.giorno() + 1)).pagina("prefettura/fine");
			default -> w.testo(t("fine.invito")).riga().buono(t("fine.chiuso")).pagina("prefettura/fine");
		};
	}

	/** An envelope that nobody likes to find, on the mat; the stamp of an office, that is of no office in particular. */
	private static Disegno busta() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(66).pieno(0, 0, w, 66, 0x6A4A34);
		for (int k = 0; k < 6; k++) {
			d.linea(0x5A3E2B, 0, 11 * k, w, 11 * k);
		}
		d.poligono(0x8A7A5C, 22, 14, 160, 8, 168, 58, 28, 64).poligono(0xF6F3E8, 46, 16, 138, 12, 142, 50, 50, 55).linea(0xC9C2AE, 46, 16, 95, 36, 138, 12).pieno(100, 38, 130, 40, 0x6A7078).pieno(100, 43, 124, 45, 0x6A7078);
		return d.poligono(0x2B4F86, 56, 22, 66, 21, 67, 31, 57, 32).poligono(0xF6F3E8, 59, 24, 64, 24, 64, 29, 59, 29).pieno(70, 23, 88, 24, 0x2B4F86).pieno(70, 27, 84, 28, 0x2B4F86).poligono(0xC8433A, 112, 18, 132, 16, 133, 24, 113, 26);
	}

	/** Outside again: the long front of the palace, two palms, a bench; and a bus that comes, for whoever has left something in there. */
	private static Disegno viale(boolean bus) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 74, 0xA9D3EA).pieno(118, 6, 146, 9, 0xEEF5F8).pieno(110, 9, 152, 12, 0xEEF5F8).pieno(0, 52, w, 60, 0xCFC4A8).pieno(0, 59, w, 61, 0x9A917C).pieno(0, 61, w, 74, 0x6C6E72);
		d.pieno(12, 16, 150, 52, 0xE3C794).pieno(9, 13, 153, 17, 0xC9A66E).pieno(12, 33, 150, 35, 0xC9A66E);
		for (int k = 0; k < 7; k++) {
			int x = 18 + 19 * k;
			d.pieno(x, 20, x + 8, 31, 0x5F7F90).pieno(x - 1, 31, x + 9, 32, 0xF1E3C2);
			if (k != 3) {
				d.pieno(x, 38, x + 8, 48, 0x4E6C7C);
			}
		}
		d.pieno(73, 37, 87, 52, 0x4A3222).poligono(0xF1E3C2, 70, 38, 80, 33, 90, 38).linea(0x2E1E14, 80, 38, 80, 52).pieno(70, 51, 90, 53, 0xB8AE98); // the door, that closes behind one
		for (int x : new int[] {5, 160}) {
			d.poligono(0x8A6A48, x + 3, 58, x + 5, 26, x + 7, 26, x + 9, 58);
			for (int[] leaf : new int[][] {{-9, 30}, {-8, 20}, {2, 13}, {13, 17}, {20, 24}, {19, 33}}) {
				d.poligono(0x4F8A46, x + 4, 27, x + leaf[0], leaf[1], x + 8, 24);
			}
		}
		if (bus) {
			d.pieno(96, 40, 176, 66, 0xD9772E).pieno(99, 44, 173, 55, 0xCDE4EC).pieno(96, 57, 176, 59, 0xF4F0E4).pieno(104, 63, 114, 70, 0x1E1E22).pieno(156, 63, 166, 70, 0x1E1E22).pieno(107, 65, 111, 68, 0x9A9CA0).pieno(159, 65, 163, 68, 0x9A9CA0);
			for (int k = 0; k < 4; k++) {
				d.pieno(116 + 15 * k, 44, 118 + 15 * k, 55, 0xD9772E);
			}
			return d.pieno(58, 36, 60, 62, 0x5A5E64).pieno(52, 32, 66, 41, 0x2F5C9A).pieno(55, 34, 63, 38, 0xF4F0E4); // and its stop
		}
		return d.pieno(100, 55, 126, 57, 0x7A5638).pieno(100, 50, 126, 52, 0x7A5638).pieno(103, 57, 105, 61, 0x3A3A3E).pieno(121, 57, 123, 61, 0x3A3A3E);
	}

	/** A small room: a desk, a folder, a plant that has seen everything, a clock; whoever asks takes off their glasses at the last question. */
	private static Disegno stanza(int question) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 74, 0xE2DBC8).pieno(0, 46, w, 74, 0xB8A98C).pieno(0, 44, w, 46, 0x9A8C70).pieno(10, 8, 44, 36, 0xBFD8E4).cornice(9, 7, 44, 36, 0x8A6A44).linea(0x8A6A44, 27, 8, 27, 36).poligono(0x8FA86E, 10, 36, 10, 26, 20, 22, 30, 27, 44, 24, 44, 36);
		d.pieno(140, 8, 156, 24, 0xF7F4EA).cornice(139, 7, 156, 24, 0x4A4A4E).linea(0x2A2A2E, 148, 16, 148, 11).linea(0x2A2A2E, 148, 16, 152 - question, 18);
		d.poligono(0x4E7A44, 20, 48, 12, 34, 22, 40, 24, 28, 28, 40, 38, 34, 30, 48).pieno(18, 48, 32, 60, 0xA8653C);
		d.poligono(0x3C4654, 74, 50, 76, 32, 84, 27, 100, 27, 108, 32, 110, 50).pieno(84, 8, 100, 26, 0xD0A07C).poligono(0x6A625C, 82, 16, 82, 7, 88, 3, 98, 3, 102, 8, 102, 16, 98, 10, 86, 10).poligono(0xF2F0E8, 90, 27, 94, 27, 95, 40, 89, 40).pieno(91, 28, 93, 40, 0x8A2F3A);
		if (question < 2) {
			d.cornice(86, 14, 91, 18, 0x2A2A2E).cornice(93, 14, 98, 18, 0x2A2A2E).pieno(91, 15, 93, 16, 0x2A2A2E);
		} else {
			d.pieno(88, 15, 90, 16, 0x2A1A14).pieno(94, 15, 96, 16, 0x2A1A14).cornice(112, 48, 117, 51, 0x2A2A2E).cornice(118, 48, 123, 51, 0x2A2A2E);
		}
		d.pieno(89, 21, 96, 22, 0x9A5A4A).pieno(48, 50, 150, 56, 0x7A5638).pieno(52, 56, 146, 74, 0x5E4028).poligono(0xD9B25A, 70, 47, 108, 46, 110, 51, 68, 51).poligono(0xF9F6EA, 74, 45, 104, 44, 106, 49, 72, 50);
		for (int k = 0; k <= Math.min(question, 2); k++) {
			d.linea(0x5A6A84, 77, 46 + k, 90 + 4 * k, 46 + k);
		}
		return d.linea(0x1E2A44, 104, 50, 112, 38).pieno(132, 44, 142, 50, 0xF4F2EA).pieno(133, 43, 141, 45, 0x4A2A14);
	}

	// ------------------------------------------------------------------ by the clock

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p) {
		Procedimento q = Taccuino.procedimento(p);
		long day = Ombre.giorno(p);
		if (!Regole.permesso(Cosa.CONTROLLI)) { // whoever does not want to hear of it any more has no letter waiting either
			if (q.aperto() || q.senzaPatente(day)) {
				Taccuino.salva(p, Procedimento.NESSUNO);
			}
			return;
		}
		if (Taccuino.ora(p) < APRE) {
			return;
		}
		if (!q.aperto()) {
			if (q.sospesa() == day - 1 && TORNATA.getOrDefault(p.getUUID(), -1L) != day) { // taken away at a road block, with no letter
				TORNATA.put(p.getUUID(), day);
				PhoneService.notify(p, t("mittente"), "prefettura", t("sms.finita"));
			}
			return;
		}
		Procedimento next = q.passa(day);
		if (next == q) {
			return;
		}
		Taccuino.salva(p, next);
		String key = next.fase() == Fase.CONVOCATO ? "sms.lettera" : next.fase() == Fase.SOSPESO ? q.fase() == Fase.PROGRAMMA ? "sms.interrotto" : "sms.assente" : "sms.finita";
		PhoneService.notify(p, t("mittente"), "prefettura", next.fase() == Fase.CONVOCATO ? t(key, Agenda.data(next.giorno())) : t(key));
		if (next.fase() == Fase.CONVOCATO) {
			Pagine.quandoVuole(p, "prefettura:lettera");
		}
	}

	static boolean aperta(long day, double hour) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.solemn(day) && !CityCalendar.holiday(day) && !CityCalendar.quiet(day) && hour >= APRE && hour < CHIUDE;
	}

	/** Every second. */
	static void gente(ServerLevel city, long day, double hour) {
		if (aperta(day, hour) && Regole.permesso(Cosa.CONTROLLI)) {
			Custodi.tiene(city, "prefettura/nucleo", 60_000, r -> r.profession() == Profession.IMPIEGATO && r.faction.isEmpty() && r.identity().age() >= 38, X, CityTerrain.standY(X, Z), Z, 0, Abito.ABITO_SCURO, null, Accessorio.FASCICOLO, Gesto.LEGGE);
		}
	}

	private static boolean sua(Resident r) {
		return "prefettura/nucleo".equals(Custodi.chiave(r.id()));
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return sua(r);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (sua(r)) {
			if (Taccuino.procedimento(p).atteso(Ombre.giorno(p))) {
				out.add(new DialogueOptions.Option("ombre_colloquio", t("opzione.colloquio"), 0));
			}
			out.add(new DialogueOptions.Option("ombre_nucleo", t("opzione.che"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!sua(r)) {
			return null;
		}
		if (id.equals("ombre_nucleo")) {
			return DialogueOptions.Reply.of(Spoken.key(T + "dice.che." + Math.floorMod(Ombre.giorno(p), 2)));
		}
		if (id.equals("ombre_colloquio") && Taccuino.procedimento(p).atteso(Ombre.giorno(p))) {
			TrapaniScheduler.later(10, server -> Pagine.mostra(p, "prefettura:"));
			return new DialogueOptions.Reply(Spoken.key(T + "dice.venga"), true);
		}
		return null;
	}
}
