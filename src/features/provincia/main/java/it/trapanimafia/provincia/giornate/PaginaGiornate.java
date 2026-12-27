package it.trapanimafia.provincia.giornate;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** The app «Giornate»: what there is today and in the next days in the towns, what one can visit, what one has seen; and the sheet of each. */
public final class PaginaGiornate implements Pagine.Libro {
	private static final String K = Giornate.K;
	/** How many days ahead one looks. */
	private static final int AVANTI = 9;

	static void register() {
		Pagine.app("giornate", new PaginaGiornate());
		Pagine.register("giornata", new Foglio());
	}

	/** A line: what, on which day, how far. */
	record Riga(Momento m, long giorno, int lontano) {
	}

	/** What comes, by the day; what is always there only when one asks for it. Pure. */
	static List<Riga> prossimi(long day, double x, double z, boolean always) {
		List<Riga> out = new ArrayList<>();
		for (Momento m : Momento.tutti().values()) {
			if (m.posto() == null || m.sempre() != always || !m.se().isEmpty() && !m.on(day) && m.sempre()) {
				continue;
			}
			long next = m.prossimo(day);
			if (next >= 0 && (always || next - day <= AVANTI)) {
				out.add(new Riga(m, next, (int) Math.hypot(m.posto().x() - x, m.posto().z() - z)));
			}
		}
		out.sort(always ? Comparator.comparingInt(Riga::lontano) : Comparator.comparingLong(Riga::giorno).thenComparingDouble(r -> r.m().dalle()));
		return out;
	}

	private static Component ore(Momento m) {
		return Component.literal(CityCalendar.clock(m.dalle()) + "-" + CityCalendar.clock(m.alle()));
	}

	private static Component lontano(int blocks) {
		return blocks < 1_000 ? Component.literal(blocks + " m") : Component.literal(String.format(java.util.Locale.ROOT, "%.1f km", blocks / 1_000.0));
	}

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Set<String> seen = Giornate.visti(p).visti().stream().map(s -> s.substring(0, s.indexOf('@'))).collect(Collectors.toSet());
		return about.equals("posti") ? posti(prossimi(day, p.getX(), p.getZ(), true), seen) : about.equals("visti") ? visti(seen) : prima(prossimi(day, p.getX(), p.getZ(), false), day, seen);
	}

	/** Pure. */
	static Pagina prima(List<Riga> all, long day, Set<String> seen) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "app"));
		w.tasto(Component.translatable(K + "tasto.posti"), "giornate:posti").tasto(Component.translatable(K + "tasto.visti", seen.size(), Momento.quanti()), "giornate:visti");
		long last = -1;
		int n = 0;
		for (Riga r : all) {
			if (n++ >= 14) {
				break;
			}
			if (r.giorno() != last) {
				last = r.giorno();
				w.riga().titolo(last == day ? Component.translatable(K + "oggi") : last == day + 1 ? Component.translatable(K + "domani") : Agenda.data(last));
			}
			riga(w, r, seen);
		}
		if (all.isEmpty()) {
			w.riga().testo(Component.translatable(K + "niente"));
		}
		return w.pagina("giornate");
	}

	private static void riga(Pagina.Penna w, Riga r, Set<String> seen) {
		Component name = Component.translatable(r.m().chiave("nome"));
		if (seen.contains(r.m().id())) {
			w.buono(name);
		} else {
			w.testo(name);
		}
		w.dato(Component.literal(Comuni.of(r.m().comune()).nome() + ", ").append(ore(r.m())), lontano(r.lontano()));
		w.tasto(Component.translatable(K + "tasto.portami"), "giornate:vai/" + r.m().id());
		if (!r.m().sempre()) {
			w.tasto(Component.translatable(K + "tasto.segna"), "giornate:segna/" + r.m().id());
		}
	}

	/** Pure. */
	static Pagina posti(List<Riga> all, Set<String> seen) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "posti"));
		int n = 0;
		for (Riga r : all) {
			if (n++ >= 18) {
				break;
			}
			w.riga();
			riga(w, r, seen);
		}
		return w.riga().tasto(Component.translatable(K + "tasto.indietro"), "giornate:indietro").pagina("giornate/posti");
	}

	/** Pure. */
	static Pagina visti(Set<String> seen) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "visti", seen.size(), Momento.quanti()));
		int grade = seen.size() >= 60 ? 4 : seen.size() >= 35 ? 3 : seen.size() >= 18 ? 2 : seen.size() >= 6 ? 1 : 0;
		w.testo(Component.translatable(K + "grado." + grade));
		for (Comuni.Profilo c : Comuni.all()) {
			List<Momento> here = Momento.tutti().values().stream().filter(m -> !m.memoria() && m.comune().equals(c.id())).toList();
			if (!here.isEmpty()) {
				w.dato(Component.literal(c.nome()), Component.literal(here.stream().filter(m -> seen.contains(m.id())).count() + "/" + here.size()));
			}
		}
		return w.riga().tasto(Component.translatable(K + "tasto.indietro"), "giornate:indietro").pagina("giornate/visti");
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		if (action.equals("posti") || action.equals("visti")) {
			Pagine.apri(p, "giornate:" + action);
		} else if (action.equals("indietro")) {
			Pagine.apri(p, "giornate:");
		} else if (action.startsWith("vai/")) {
			Momento m = Momento.di(action.substring(4));
			if (m != null && m.posto() != null) {
				Pagine.portami(p, Component.translatable(m.chiave("nome")), m.posto().x(), m.posto().z());
			}
		} else if (action.startsWith("segna/")) {
			Momento m = Momento.di(action.substring(6));
			long next = m == null ? -1 : m.prossimo(CityCalendar.day(p.level().getOverworldClockTime()));
			if (next >= 0) {
				Agenda.segna(p, next, m.dalle(), m.chiave("nome"));
				p.sendOverlayMessage(Component.translatable(K + "segnato"));
			}
		}
	}

	/** The sheet of one: about "id", or "id/k" for one of its cards. */
	static final class Foglio implements Pagine.Libro {
		@Override
		public Pagina pagina(ServerPlayer p, String about) {
			int cut = about.indexOf('/');
			Momento m = Momento.di(cut < 0 ? about : about.substring(0, cut));
			if (m == null) {
				return Pagina.VUOTA;
			}
			long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
			if (cut >= 0) {
				long read = Giornate.visti(p).schede().stream().filter(s -> s.startsWith(m.id() + "/")).count();
				return scheda(m, Integer.parseInt(about.substring(cut + 1)), (int) read);
			}
			Giornate.Turno t = Giornate.turno(p);
			if (m.prenota() && !Giornate.prenotato(p, m, day)) { // only for who has booked: it can be done for the next time
				long next = m.prossimo(day + 1);
				return daPrenotare(m, next, next >= 0 && Giornate.prenotato(p, m, next));
			}
			double hour = CityCalendar.hour(clock);
			return foglio(m, m.aperto(day, hour), t != null && t.m == m ? t.fatti : -1, Giornate.risposta(p, m, day), Giornate.racconta(m),
					w -> {
						if (m.fare().tipo().equals("gara")) {
							it.trapanimafia.provincia.Cronoscalata.foglio(w, p, day);
						} else if (m.fare().tipo().equals("classifica")) {
							it.trapanimafia.provincia.Cronoscalata.classifica(w, day, hour);
						}
					});
		}

		@Override
		public void tasto(ServerPlayer p, String about, String action) {
			int cut = about.indexOf('/');
			Momento m = Momento.di(cut < 0 ? about : about.substring(0, cut));
			if (m != null) {
				Giornate.preme(p, m, action);
			}
		}
	}

	/** One card. Pure. */
	static Pagina scheda(Momento m, int k, int read) {
		return new Pagina.Penna().titolo(Component.translatable(m.chiave("scheda." + k + ".titolo"))).testo(Component.translatable(m.chiave("scheda." + k)))
				.riga().piccolo(Component.translatable(K + "lette", Component.translatable(m.chiave("nome")), read, m.schede())).pagina("giornata");
	}

	/** The sheet of what has to be booked. Pure. */
	static Pagina daPrenotare(Momento m, long next, boolean booked) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(m.chiave("nome"))).piccolo(Component.literal(Comuni.of(m.comune()).nome() + ", ").append(ore(m))).testo(Component.translatable(m.chiave("che"))).riga();
		if (booked) {
			w.buono(Component.translatable(K + "prenotato", Agenda.data(next)));
		} else {
			w.avviso(Component.translatable(K + "da_prenotare")).tasto(Component.translatable(K + "tasto.prenota", next < 0 ? Component.empty() : Agenda.data(next)), "giornata:prenoto");
		}
		return w.pagina("giornata");
	}

	/** The sheet: what it is, when, and what one can do now. {@code done} is how much one has done, -1 when one has not begun. Pure. */
	static Pagina foglio(Momento m, boolean open, int done, int answer, boolean telling) {
		return foglio(m, open, done, answer, telling, w -> {
		});
	}

	static Pagina foglio(Momento m, boolean open, int done, int answer, boolean telling, java.util.function.Consumer<Pagina.Penna> more) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(m.chiave("nome"))).piccolo(Component.literal(Comuni.of(m.comune()).nome() + ", ").append(ore(m))).testo(Component.translatable(m.chiave("che")));
		Momento.Fare f = m.fare();
		if (f.tipo().equals("scegli")) {
			if (answer >= 0) {
				w.riga().testo(Component.translatable(m.chiave("scelta." + answer))).avviso(Component.translatable(m.chiave("esito." + answer)));
			} else {
				w.riga();
				for (int k = 0; k < f.scelte().size(); k++) {
					w.tasto(Component.translatable(m.chiave("scelta." + k)), "giornata:scelgo/" + k);
				}
			}
			return w.pagina("giornata");
		}
		if (!open) {
			return w.riga().piccolo(Component.translatable(K + "chiuso", CityCalendar.clock(m.dalle()))).pagina("giornata");
		}
		switch (f.tipo()) {
			case "porta", "lavora", "cammina" -> {
				w.riga();
				if (done >= 0) {
					w.testo(f.tipo().equals("cammina") ? Component.translatable(K + "in_cammino") : Component.translatable(K + "a_che_punto", done, f.volte()));
				} else {
					w.tasto(Component.translatable(m.chiave("tasto")), "giornata:fai");
				}
			}
			case "ascolta" -> {
				w.riga();
				if (telling) {
					w.piccolo(Component.translatable(K + "sta_parlando"));
				} else {
					w.tasto(Component.translatable(m.chiave("tasto")), "giornata:ascolto");
				}
			}
			case "barca" -> w.riga().tasto(f.prezzo() > 0 ? Component.translatable(m.chiave("tasto"), Money.format(f.prezzo())) : Component.translatable(m.chiave("tasto")), "giornata:barca");
			case "assaggia" -> w.riga().tasto(f.prezzo() > 0 ? Component.translatable(m.chiave("tasto"), Money.format(f.prezzo())) : Component.translatable(m.chiave("tasto")), "giornata:assaggio");
			case "gioco" -> {
				if (telling) {
					w.riga().piccolo(Component.translatable(K + "sta_parlando"));
				} else {
					w.riga().tasto(f.prezzo() > 0 ? Component.translatable(m.chiave("tasto"), Money.format(f.prezzo())) : Component.translatable(m.chiave("tasto")), "giornata:gioco");
				}
			}
			case "gara", "classifica" -> more.accept(w);
			default -> {
			}
		}
		return w.pagina("giornata");
	}
}
