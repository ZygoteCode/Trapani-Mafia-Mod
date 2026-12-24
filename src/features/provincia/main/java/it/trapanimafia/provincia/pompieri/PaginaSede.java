package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.pompieri.Uscite.Uscita;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** What the board of a station says (phase 26 [VF-32, VF-46]): which shift is on duty, where they have been today and yesterday, which towns they go to and how long it takes. Pure. */
public final class PaginaSede {
	/** A line of the register. */
	record Riga(long day, Uscita uscita, Comuni.Profilo comune, int minuti) {
	}

	/** Who reads: what they are among the volunteers (null for nothing), their name for the questions, whether they are on a shift, why they cannot begin one (null when they can), whether they may look the pumper over now, how many things have come for them. */
	public record Chi(Volontario v, String who, boolean turno, String no, boolean controlli, int doni) {
		public Chi(Volontario v, String who, boolean turno, String no) {
			this(v, who, turno, no, false, 0);
		}
	}

	/** What the board of the airport tells of the drill: the best times, in tenths of a second, and why one cannot begin (null when one can). */
	public record Pista(List<Map.Entry<String, Integer>> migliori, String no) {
	}

	private static final int RIGHE = 6;

	private PaginaSede() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(Pompieri.K + "sede." + key, args);
	}

	/** The calls of a station on a day up to an hour, the last first. */
	static List<Riga> registro(Sedi.Sede s, long day, double hour) {
		List<Riga> out = new ArrayList<>();
		for (Comuni.Profilo c : Sedi.zona(s)) {
			int[] at = Piazze.centro(c.id());
			for (Uscita u : Uscite.del(day, c)) {
				int minutes = u.minuti(s.km(at[0], at[1]));
				if (u.ora() + minutes / 60.0 <= hour) {
					out.add(new Riga(day, u, c, minutes));
				}
			}
		}
		out.sort(Comparator.comparingDouble((Riga r) -> -r.uscita().ora()));
		return out;
	}

	/** @param names who has given a hand, by the name of the call; {@code out} the trucks that are in the streets now */
	public static Pagina di(Sedi.Sede s, long day, double hour, Map<String, String> names, Chi who, List<VehicleType> out, Pista drill) {
		Pagina.Penna w = new Pagina.Penna();
		boolean night = hour < 8 || hour >= 20;
		boolean post = Presidi.presidio(s);
		w.titolo(post ? t("titolo.presidio", Comuni.of(s.comune()).nome()) : t("titolo." + s.id()));
		if (post) {
			w.piccolo(t("presidio"));
		}
		w.dato(t("turno"), t(night ? "turno_notte" : "turno_giorno", String.valueOf(Uscite.turno(hour < 8 ? day - 1 : day, night))));
		w.piccolo(t("numero"));
		mezzi(w, s, out);
		Flotta.Mezzo mended = Manutenzione.fermo(s, day);
		if (mended != null) {
			w.avviso(t("officina", Component.translatable(mended.tipo().nameKey()), mended.targa()));
		}
		if (who != null && who.doni() > 0) {
			w.buono(Component.translatable(PaginaGrazie.K + (who.doni() == 1 ? "bacheca_uno" : "bacheca"), who.doni()));
			w.tasto(Component.translatable(PaginaGrazie.K + "tasto"), "vvf:grazie");
		}
		if (who != null && who.controlli()) {
			w.tasto(Component.translatable(Pompieri.K + "controlli.tasto"), "vvf:controlli");
		}
		if (!s.territorio()) {
			w.testo(t("compito." + s.id()));
			if (drill != null) {
				pista(w, drill, day);
			}
			return w.pagina("vvf");
		}
		if (s.id().equals("pantelleria")) { // who comes with the ferry
			long landed = Rinforzi.arrivati(day);
			if (landed >= 0) {
				w.buono(t("rinforzi.ci_sono", Rinforzi.QUANTI, day - landed + 1));
			} else if (Rinforzi.aspettano(day)) {
				w.avviso(t("rinforzi.aspettano"));
			} else {
				w.piccolo(t("rinforzi.estate"));
			}
		}
		w.riga();
		righe(w, t("oggi"), registro(s, day, hour), names);
		righe(w, t("ieri"), day > 0 ? registro(s, day - 1, 24.5) : List.of(), names);
		if (who != null) {
			w.riga();
			volontari(w, who, day);
		}
		w.riga();
		w.tasto(Component.translatable(PaginaCarriera.K + "tasto.bacheca"), "vvf:carriera");
		w.tasto(Component.translatable(Pompieri.K + "ospiti.tasto"), "vvf:ospiti");
		if (CityCalendar.cycleDay(day) >= CityCalendar.SANTA_BARBARA_DAY && (!SantaBarbara.giorno(day) || hour >= SantaBarbara.BILANCIO)) {
			w.tasto(Component.translatable(Pompieri.K + "bilancio.tasto"), "vvf:bilancio");
		}
		w.riga();
		w.testo(t("zona"));
		List<Comuni.Profilo> towns = Sedi.zona(s);
		towns.sort(Comparator.comparingDouble(c -> far(s, c)));
		for (Comuni.Profilo c : towns) {
			// a kilometre and a bit a minute with the siren on, and two to get off
			w.dato(Component.literal(c.nome()), c.isola() && !c.id().equals(s.comune()) ? t("isola") : t("minuti", Sedi.minuti(far(s, c))));
		}
		return w.pagina("vvf");
	}

	private static Component d(String key, Object... args) {
		return Component.translatable(Pompieri.K + "pista." + key, args);
	}

	/** The drill on the mock plane: how it is done, the best, the button. */
	private static void pista(Pagina.Penna w, Pista drill, long day) {
		w.riga();
		w.testo(d("titolo"));
		w.piccolo(d("come"));
		if (ProvaPista.giorno(day)) {
			w.avviso(d("oggi", CityCalendar.clock(ProvaPista.ORA)));
		}
		int n = 1;
		for (Map.Entry<String, Integer> e : drill.migliori()) {
			w.dato(Component.literal(n++ + ". " + e.getKey()), d("tempo", e.getValue() / 10, e.getValue() % 10));
		}
		if (drill.no() == null) {
			w.tasto(d("tasto"), "vvf:pista");
		} else {
			w.piccolo(d("no." + drill.no()));
		}
	}

	/** The trucks: how many of each kind, how many are out, the plates. */
	private static void mezzi(Pagina.Penna w, Sedi.Sede s, List<VehicleType> out) {
		w.riga();
		w.testo(t("mezzi"));
		Map<VehicleType, List<String>> all = new java.util.EnumMap<>(VehicleType.class);
		for (Flotta.Mezzo m : Flotta.di(s)) {
			all.computeIfAbsent(m.tipo(), k -> new ArrayList<>()).add(m.targa());
		}
		all.forEach((kind, plates) -> {
			long away = Math.min(plates.size(), out.stream().filter(o -> o == kind).count());
			w.dato(Component.translatable(kind.nameKey()), away == 0 ? Component.literal(String.join(", ", plates)) : t(away == plates.size() ? "mezzi_fuori" : "mezzi_uno_fuori", plates.getFirst()));
		});
	}

	private static Component v(String key, Object... args) {
		return Component.translatable(Pompieri.K + "turno." + key, args);
	}

	/** The volunteers: how to be one, the lesson of the day, the shift. */
	private static void volontari(Pagina.Penna w, Chi who, long day) {
		w.testo(v("titolo"));
		Volontario me = who.v();
		Volontario.Regole r = Volontario.regole();
		if (me == null) {
			w.piccolo(v("presenta", r.lezioni()));
			w.tasto(v("tasto.iscrivi"), "vvf:iscrivi");
			return;
		}
		if (!me.abilitato()) {
			w.dato(v("lezioni"), v("lezioni_di", me.lezioni(), r.lezioni()));
			if (!me.lezione(day)) {
				w.piccolo(v("domani"));
				return;
			}
			String q = "domanda." + me.domanda(who.who());
			w.testo(v(q));
			for (int k = 1; k <= Volontario.RISPOSTE; k++) {
				w.tasto(v(q + "." + k), "vvf:r" + k);
			}
			return;
		}
		w.dato(v("grado"), v(me.caposquadra() ? "grado.caposquadra" : "grado.vigile"));
		w.dato(v("interventi"), Component.literal(String.valueOf(me.interventi())));
		if (who.turno()) {
			w.buono(v("in_turno"));
			w.tasto(v("tasto.basta"), "vvf:basta");
		} else if (who.no() == null) {
			w.piccolo(v("come", r.chiamate()));
			w.tasto(v("tasto.inizia"), "vvf:inizia");
		} else {
			w.piccolo(v("no." + who.no()));
		}
	}

	private static double far(Sedi.Sede s, Comuni.Profilo c) {
		int[] at = Piazze.centro(c.id());
		return s.km(at[0], at[1]);
	}

	private static void righe(Pagina.Penna w, Component title, List<Riga> all, Map<String, String> names) {
		w.testo(title);
		if (all.isEmpty()) {
			w.piccolo(t("nessuna"));
		}
		for (Riga r : all.subList(0, Math.min(RIGHE, all.size()))) {
			w.dato(t("riga", CityCalendar.clock(r.uscita().ora()), r.comune().nome()), t("dove", t("caso." + r.uscita().caso().id()), r.minuti()));
			String who = names.get(Uscite.nome(r.day(), r.comune().id(), r.uscita().numero()));
			if (who != null) {
				w.buono(t("aiutato", who));
			}
		}
		if (all.size() > RIGHE) {
			w.piccolo(t("altre", all.size() - RIGHE));
		}
	}
}
