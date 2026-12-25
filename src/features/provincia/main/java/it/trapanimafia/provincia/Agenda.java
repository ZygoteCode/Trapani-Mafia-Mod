package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What is on in the province in the next days (phase 20 [PV-39]): the patron feasts of the comuni, the votes, the assembly of the Consorzio, the inauguration of the
 * railway; whatever else a town puts on adds itself here. Pure.
 */
public final class Agenda {
	/** Something on: the day, the comune, what, and the words for its text (trapani_mafia.provincia.agenda.&lt;tipo&gt;, the name of the town first). */
	public record Voce(long giorno, String comune, String tipo, List<String> dati) {
	}

	private Agenda() {
	}

	/** From a day on, today included, for so many days, in order. */
	public static List<Voce> prossimi(StatoProvincia s, long from, int days) {
		List<Voce> out = new ArrayList<>();
		for (long day = from; day < from + days; day++) {
			for (Comuni.Profilo c : Comuni.all()) {
				if (CityCalendar.cycleDay(day) == c.patrono().ciclo()) {
					out.add(new Voce(day, c.id(), "patrono", List.of(c.patrono().nome())));
				}
				Opere.Opera work = s.paesi.get(c.id()).opera;
				if (work.fase == Opere.Fase.COLLAUDO && work.fino == day) {
					out.add(new Voce(day, c.id(), "opera", List.of(work.tipo.name().toLowerCase(java.util.Locale.ROOT))));
				}
				it.trapanimafia.world.live.Mercati.Mercato market = day - from < 2 ? it.trapanimafia.world.live.Mercati.di(c.id()) : null;
				if (market != null && market.oggi(day)) {
					out.add(new Voce(day, c.id(), "mercato", List.of()));
				}
				if (c.id().equals("mazara_del_vallo") && day - from < 4 && it.trapanimafia.world.live.Flotta.rientro(day) >= 0) {
					out.add(new Voce(day, c.id(), "rientro", List.of()));
				}
				Sagre.Sagra food = Sagre.di(c.id());
				if (food != null && food.on(day)) {
					out.add(new Voce(day, c.id(), "sagra_" + food.cibo(), List.of()));
				}
				Torneo.Gara match = day - from < 5 ? Torneo.oggi(c.id(), day) : null;
				if (match != null && match.casa().equals(c.id()) && (match.turno() > 4 || match.derby() || day - from < 2)) {
					out.add(new Voce(day, c.id(), match.turno() == 6 ? "finale" : match.derby() ? "derby" : "partita", List.of(Torneo.squadra(match.casa()), Torneo.squadra(match.ospiti()))));
				}
				if (day - from < 3 && Sedute.oggi(c, day)) { // six towns every Thursday: only those that are near
					out.add(new Voce(day, c.id(), "seduta", List.of()));
				}
				if (day - from < 4 && it.trapanimafia.provincia.pompieri.ProvaScuola.oggi(c, day)) {
					out.add(new Voce(day, c.id(), "prova_scuola", List.of()));
				}
				if (s.paesi.get(c.id()).attesa == day) {
					out.add(new Voce(day, c.id(), "ballottaggio", List.of()));
				} else if (Elezioni.prossima(c, day) == day) {
					out.add(new Voce(day, c.id(), "voto", List.of(String.valueOf(Amministrazione.quanteListe(c)))));
				}
			}
			if (CityCalendar.weekday(day) == Consorzio.ASSEMBLEA && !CityCalendar.solemn(day)) {
				out.add(new Voce(day, "trapani", "assemblea", List.of()));
			}
			if (Consorzio.prossima(s, day) == day) {
				out.add(new Voce(day, "trapani", "consorzio", List.of()));
			}
			if (s.milo.stato == Milo.Stato.COLLAUDO && s.milo.apertura == day) {
				out.add(new Voce(day, "trapani", "milo", List.of()));
			}
		}
		out.sort(Comparator.comparingLong(Voce::giorno));
		return List.copyOf(out);
	}
}
