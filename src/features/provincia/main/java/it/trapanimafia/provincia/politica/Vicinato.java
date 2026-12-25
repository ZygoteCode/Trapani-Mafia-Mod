package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * What a day brings to the life round a town hall (phase 24 [PE-31 to PE-43]): the papers that are answered or are late, the committees that grow and fade, the box in the square, the ideas of the
 * young, the votes that come from outside, and what the paper finds to laugh about. Pure.
 */
public final class Vicinato {
	/** How often, in a hundred, posters put up where they should not be are found by the morning. */
	private static final int SCOPERTI = 55;

	private Vicinato() {
	}

	/** How many committees a comune has: one in the small ones. */
	public static int comitati(Comuni.Profilo c) {
		return c.abitanti() <= 8_000 ? 1 : c.abitanti() <= 20_000 ? 2 : c.abitanti() <= 45_000 ? 3 : 5;
	}

	public static void avanza(StatoProvincia s, Comuni.Profilo c, StatoProvincia.Paese p, Amministrazione.Stile way, long day) {
		for (Accesso a : p.accessi) {
			a.avanza(c, p, way, day);
		}
		p.accessi.removeIf(a -> a.stato == Accesso.RISPOSTO && a.detto && day > a.giorno + CityCalendar.CYCLE);
		while (p.comitati.size() < comitati(c)) {
			int n = p.comitati.size();
			List<Temi.Peso> themes = Temi.calcola(List.of(), p);
			p.comitati.add(Comitato.nuovo(n, n < 2 ? themes.get(n).tema().ordinal() : (int) Math.floorMod(CityHash.mix(c.istat().hashCode() * 19L + n), (long) Temi.Tema.values().length)));
		}
		for (Comitato k : p.comitati) {
			k.avanza();
			if (CityCalendar.weekday(day) == Comitato.GIORNO + 1 && k.ascolta()) { // the morning after the meeting
				Temi.Tema t = Temi.Tema.values()[k.tema];
				s.muovi(c.id(), t.per, 3.5);
				s.nota(day, c.id(), "comitato_ascoltato", t.key());
				k.tema = Temi.calcola(List.of(), p).get((int) Math.floorMod(day, 3L)).tema().ordinal(); // there is always something else
			}
		}
		if (CityCalendar.cycleDay(day) == Partecipato.GIORNO + 1) {
			p.partecipato.conta(c, Temi.calcola(List.of(), p), day - 1);
			Partecipato.Cosa won = Partecipato.Cosa.values()[p.partecipato.vinto];
			s.muovi(c.id(), won.per.per, 2);
			s.nota(day, c.id(), "partecipato", won.key());
		}
		if (CityCalendar.cycleDay(day) == Partecipato.CONSULTA + 1) {
			List<Integer> ideas = Partecipato.idee(c, day);
			int best = ideas.get((int) Math.floorMod(CityHash.mix(c.istat().hashCode() * 3L + day), (long) ideas.size())), most = 0;
			for (int i : ideas) {
				int n = (int) p.partecipato.sostegni.stream().filter(v -> v.endsWith("/" + i)).count();
				if (n > most) {
					most = n;
					best = i;
				}
			}
			p.partecipato.idea = best;
			p.partecipato.sostegni.clear();
			s.muovi(c.id(), Problema.SPOPOLAMENTO, 1.2);
			s.nota(day, c.id(), "consulta", String.valueOf(best));
		}
		for (Corsa k : p.corse) {
			if (k.abusivi == 1) {
				k.abusivi = Math.floorMod(CityHash.mix(k.chi.hashCode() * 7L + day), 100L) < SCOPERTI ? 2 : 3;
				if (k.abusivi == 2) {
					s.nota(day, c.id(), "manifesti_abusivi", k.nome);
				}
			}
		}
	}

	/** The votes of the whole province, and the smile of the day. */
	public static void fuori(StatoProvincia s, long day) {
		if (VotoEsterno.oggi(day + 4)) {
			s.nota(day, "trapani", "fuori_annuncio_" + VotoEsterno.tipo(day + 4).key(), String.valueOf(VotoEsterno.quesito(day + 4)));
		}
		if (VotoEsterno.oggi(day - 1)) {
			VotoEsterno.Esito e = VotoEsterno.esito(day - 1, s.fuori);
			if (e.tipo() == VotoEsterno.Tipo.REFERENDUM) {
				s.nota(day, "trapani", e.valido() ? e.vinceSi() ? "referendum_si" : "referendum_no" : "referendum_nullo", String.valueOf(e.quesito()), String.valueOf(e.affluenza()), String.valueOf(e.quote()[0]),
						String.valueOf(e.quote()[1]));
			} else {
				s.nota(day, "trapani", "regione_voto", VotoEsterno.LISTE.get(e.primo()), String.valueOf(e.quote()[e.primo()]), String.valueOf(e.affluenza()));
			}
			s.fuori.voti.clear();
		}
		if (Satira.oggi(day)) {
			s.nota(day, Comuni.IDS.get((int) Math.floorMod(CityHash.mix(day * 77), (long) Comuni.IDS.size())), "satira", String.valueOf(Satira.quale(day)));
		}
	}
}
