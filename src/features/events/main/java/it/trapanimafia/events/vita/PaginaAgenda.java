package it.trapanimafia.events.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.Agenda.Impegno;
import it.trapanimafia.phone.Agenda.Tipo;
import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Eta;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** The pages of the diary (leftover of the fourth phase): the days from today on with what there is to do, one's own birthday, one's own notes. */
final class PaginaAgenda implements Pagine.Libro {
	private static final String K = "trapani_mafia.agenda.";
	/** How many days one sees, and how many entries at the most. */
	static final int GIORNI = 9, VOCI = 26;

	static void register() {
		Pagine.app("agenda", new PaginaAgenda());
		Agenda.register(PaginaAgenda::citta);
		Agenda.register(PaginaAgenda::persone);
	}

	/** What the calendar of the town has on a day, by its name; empty on a day like the others. */
	static String festa(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return switch (cycle) {
			case CityCalendar.MEMORIA_DAY -> "memoria";
			case CityCalendar.MISTERI_DAY -> "misteri";
			case CityCalendar.EASTER_DAY -> "pasqua";
			case CityCalendar.SANTU_PATRI_DAY -> "santu_patri";
			case CityCalendar.PORTE_APERTE_DAY -> "porte_aperte";
			case CityCalendar.SANT_ALBERTO_DAY -> "sant_alberto";
			case CityCalendar.FESTA_DAY -> "madonna";
			case CityCalendar.SANTA_BARBARA_DAY -> "santa_barbara";
			default -> CityCalendar.festa(day);
		};
	}

	/** The feasts of the town and the days of memory. */
	private static void citta(ServerPlayer p, long from, long to, Consumer<Impegno> out) {
		for (long d = from; d <= to; d++) {
			String festa = festa(d);
			if (!festa.isEmpty()) {
				out.accept(new Impegno(d, -1, Tipo.FESTA, Component.translatable(festa.equals("memoria") ? K + "memoria" : K + "festa." + festa)));
			}
		}
	}

	/** The birthdays and the name days of the contacts; the peace one has arranged between two neighbours; one's own birthday. */
	private static void persone(ServerPlayer p, long from, long to, Consumer<Impegno> out) {
		int mine = Agenda.di(p).compleanno();
		for (long d = from; d <= to; d++) {
			if (mine == Math.floorMod(d, CityCalendar.CYCLE)) {
				out.accept(new Impegno(d, -1, Tipo.PERSONE, Component.translatable(K + "mio")));
			}
		}
		for (PhoneData.Contact c : PhoneService.data(p).contacts()) {
			Resident r = di(c.residentId());
			if (r == null || !r.alive) {
				continue;
			}
			long next = from + Eta.mancano(r.id(), from);
			if (next <= to) {
				out.accept(new Impegno(next, -1, Tipo.PERSONE, Component.translatable(K + "compleanno", c.name(), next == from ? r.identity().age() : r.identity().age() + 1)));
			}
			for (long d = from; d <= to; d++) {
				if (NameDays.isNameDay(r.identity().firstName(), d)) {
					out.accept(new Impegno(d, -1, Tipo.PERSONE, Component.translatable(K + "onomastico", c.name())));
				}
			}
			Legami.Lite l = Legami.lite(r.id());
			if (l != null && l.pace() >= from && l.pace() <= to && l.paciere().equals(p.getUUID().toString()) && l.a().equals(r.id())) {
				Resident b = ResidentsFeature.resident(l.b());
				out.accept(new Impegno(l.pace(), 18.5, Tipo.IMPEGNO, Component.translatable(K + "pace", r.identity().firstName(), b == null ? "" : b.identity().firstName())));
			}
		}
	}

	private static Resident di(String id) {
		try {
			return ResidentsFeature.resident(UUID.fromString(id));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	// ------------------------------------------------------------------ the pages

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (about.equals("compleanno")) {
			return compleanno(Agenda.di(p).compleanno(), day);
		}
		return giorni(day, Agenda.impegni(p, day, day + GIORNI - 1), Agenda.di(p).compleanno());
	}

	/** The days with what there is to do. Pure. */
	static Pagina giorni(long today, List<Impegno> all, int birthday) {
		Pagina.Penna w = new Pagina.Penna().titolo(Agenda.data(today));
		long last = Long.MIN_VALUE;
		int n = 0;
		for (Impegno i : all) {
			if (n++ >= VOCI) {
				break;
			}
			if (i.giorno() != last) {
				last = i.giorno();
				w.riga().dato(Agenda.data(last), last == today ? Component.translatable(K + "adesso") : last == today + 1 ? Component.translatable(K + "domani") : Component.translatable(K + "fra", last - today));
			}
			Component text = i.ora() < 0 ? i.testo() : Component.translatable(K + "alle", Agenda.ora(i.ora()), i.testo());
			switch (i.tipo()) {
				case FESTA -> w.avviso(text);
				case PERSONE -> w.buono(text);
				case SCADENZA -> w.male(text);
				default -> w.testo(text);
			}
			if (i.nota() >= 0) {
				w.tasto(Component.translatable(K + "tasto.cancella"), "agenda:cancella/" + i.nota());
			}
		}
		if (all.isEmpty()) {
			w.piccolo(Component.translatable(K + "vuota"));
		}
		w.riga().piccolo(Component.translatable(K + "scrivi"));
		w.tasto(Component.translatable(K + "tasto.oggi"), "agenda:nota/0/*").tasto(Component.translatable(K + "tasto.domani"), "agenda:nota/1/*").tasto(Component.translatable(K + "tasto.settimana"), "agenda:nota/7/*");
		return w.riga().tasto(birthday < 0 ? Component.translatable(K + "tasto.compleanno") : Component.translatable(K + "tasto.compleanno.gia", giorno(birthday)), "agenda:compleanno").pagina("agenda");
	}

	/** A day of the cycle: the number and the month. */
	static Component giorno(int cycle) {
		java.time.LocalDate date = java.time.LocalDate.ofYearDay(2025, Math.clamp(NameDays.dayOfYear(cycle) + 1, 1, 365));
		return Component.translatable(K + "giorno", date.getDayOfMonth(), Component.translatable("trapani_mafia.mese." + date.getMonthValue()));
	}

	/** Which day one was born on: the twenty-eight days of the year of the game. Pure. */
	static Pagina compleanno(int mine, long today) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "compleanno.titolo")).testo(Component.translatable(K + "compleanno.testo"));
		if (mine >= 0) {
			w.buono(Component.translatable(K + "compleanno.scelto", giorno(mine)));
		}
		for (int d = 0; d < CityCalendar.CYCLE; d++) {
			if (d != mine) {
				w.tasto(giorno(d), "agenda:nato/" + d);
			}
		}
		return w.pagina("agenda/compleanno");
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		String[] w = action.split("/", 3);
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		switch (w[0]) {
			case "compleanno" -> Pagine.apri(p, "agenda:compleanno");
			case "nato" -> {
				Agenda.compleanno(p, numero(w[1]));
				Pagine.apri(p, "agenda:");
			}
			case "indietro" -> Pagine.apri(p, "agenda:");
			case "cancella" -> Agenda.cancella(p, numero(w[1]));
			case "nota" -> {
				String text = w.length < 3 ? "" : PhoneService.clean(w[2]);
				if (!text.isEmpty()) {
					Agenda.scrivi(p, day + Math.clamp(numero(w[1]), 0, 27), text);
				}
			}
			default -> {
			}
		}
	}

	private static int numero(String s) {
		try {
			return Integer.parseInt(s);
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
