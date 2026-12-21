package it.trapanimafia.provincia;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Corriere;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.core.provincia.Tempo;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The province of a day (TRAPANI_GIORNO, or the one of the first fifteen cycles with most going on), written out for the previews without the game: tools/preview_provincia.py. */
class ProvinciaAnteprimaTest {
	/** The day with the most roads out of order while some comune is in campaign. */
	private static long piena() {
		StatoProvincia s = StatoProvincia.nuovo(100);
		long best = 100;
		int most = -1;
		for (long d = 100; d < 420; d++) {
			s.fino(d);
			long now = d;
			int n = 3 * s.chiusure.size() + (int) Comuni.all().stream().filter(c -> s.campagna(c, now)).count() + (int) s.chiusure.stream().filter(c -> c.rinvii > 0).count();
			if (n > most) {
				most = n;
				best = d;
			}
		}
		return best;
	}

	@Test
	void writesTheProvinceOut() throws Exception {
		String day = System.getenv("TRAPANI_GIORNO");
		StatoProvincia s = StatoProvincia.nuovo(day == null ? piena() : Long.parseLong(day));
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("stato", JsonParser.parseString(s.scrivi()));
		Map<String, Object> roads = new LinkedHashMap<>(), towns = new LinkedHashMap<>(), late = new LinkedHashMap<>();
		Tratte.all().forEach(t -> roads.put(t.id(), t));
		Mappa.Albero today = Mappa.get().albero(Comuni.of("trapani"), Strade.chiuse(s));
		for (Comuni.Profilo c : Comuni.all()) {
			StatoProvincia.Paese p = s.paesi.get(c.id());
			Amministrazione a = Amministrazione.di(c, p);
			Map<String, Object> t = new LinkedHashMap<>();
			t.put("sindaco", a.sindaco());
			t.put("stile", a.stile());
			t.put("lista", a.listaSindaco());
			t.put("liste", a.liste());
			t.put("giunta", a.giunta());
			t.put("consiglio", a.consiglio());
			t.put("prossima", Elezioni.prossima(c, s.giorno));
			List<Object> run = new ArrayList<>();
			if (s.campagna(c, s.giorno)) {
				run.addAll(Elezioni.candidati(c, p));
			}
			t.put("candidati", run);
			t.put("guaio", s.guaio(c.id()));
			t.put("gente", Map.of("serrande", Demografia.serrande(s, c, s.giorno), "seconde", Demografia.seconde(c), "giorni", Demografia.giorni(c), "sportello", Demografia.sportelloMobile(c), "postaRidotta", Demografia.postaRidotta(c),
					"farmacia", Demografia.farmacia(c.zona(), s.giorno).nome(), "saldo", Demografia.saldo(Demografia.di(s, c.id())), "alunni", Demografia.alunni(Demografia.di(s, c.id()))));
			towns.put(c.id(), t);
			Strade.Ritardo r = Strade.ritardo(s, c, today);
			late.put(c.id(), Map.of("minuti", r.minuti(), "colpa", r.colpa() == null ? "" : r.colpa().strada()));
		}
		// the houses for one euro of Salemi as somebody who is mending one sees them
		List<Rinascita.Casa> houses = s.rinascita.paesi.computeIfAbsent("salemi", k -> new ArrayList<>());
		houses.clear();
		Rinascita.Fase[] stages = {Rinascita.Fase.TETTO, Rinascita.Fase.LIBERA, Rinascita.Fase.FINITURE, Rinascita.Fase.LIBERA};
		List<Object> shown = new ArrayList<>();
		for (int k = 0; k < stages.length; k++) {
			Rinascita.Casa h = new Rinascita.Casa();
			h.quale = k;
			if (stages[k] != Rinascita.Fase.LIBERA) {
				Rinascita.prende(h, k == 0 ? "io" : Rinascita.NUOVI, k == 0 ? "io" : "3", s.giorno - 9);
				h.fase = stages[k];
				h.fino = k == 0 ? (Long) (s.giorno + 2) : null;
			}
			houses.add(h);
			CaseAntiche.Vecchia v = CaseAntiche.trova("salemi").get(k);
			shown.add(Map.of("via", v.via(), "metri", v.metri(), "fase", h.fase.name().toLowerCase(), "ordine", h.fase.ordinal(), "mia", h.di("io"), "nome", h.nome, "giorni", h.fino == null ? 0 : h.fino - s.giorno, "scade", h.scadenza == null ? 0 : h.scadenza - s.giorno));
		}
		s.rinascita.uscite.put("salemi", 6);
		out.put("euro", Map.of("salemi", shown));
		out.put("tratte", roads);
		out.put("comuni", towns);
		out.put("ritardi", late);
		out.put("tempo", Tempo.di(s.giorno));
		List<Object> lines = new ArrayList<>(), sea = new ArrayList<>();
		for (Corriere.Linea l : Corriere.all()) {
			lines.add(Map.of("codice", l.codice(), "capolinea", l.capolinea(), "tappe", l.tappe(), "partenze", l.partenze(s.giorno)));
		}
		out.put("corriere", lines);
		out.put("treni", it.trapanimafia.world.live.treno.Treni.departures(s.giorno).stream().map(t -> Corriere.ora((int) (CityCalendar.hour(t.longValue()) * 60))).toList());
		Mari.CORSE.forEach(c -> sea.add(Map.of("porto", c.porto(), "meta", c.meta(), "mezzo", c.mezzo(), "minuti", c.minuti(), "esito", Mari.oggi(c, s.giorno).name().toLowerCase())));
		out.put("mare", sea);
		out.put("agenda", Agenda.prossimi(s, s.giorno, 15));
		Map<String, Object> papers = new LinkedHashMap<>();
		for (Testate t : Testate.values()) {
			papers.put(t.id(), Map.of("nome", t.nome, "pagina", t.prima(Racconto.voce(it.trapanimafia.core.ModLang.ITALIAN), s)));
		}
		out.put("giornali", papers);
		out.put("prossimaConsorzio", Consorzio.prossima(s, s.giorno + 1));
		Path to = Path.of("build/anteprime-provincia/stato.json");
		Files.createDirectories(to.getParent());
		Files.writeString(to, new GsonBuilder().disableHtmlEscaping().create().toJson(out), StandardCharsets.UTF_8);
		assertTrue(Files.size(to) > 10_000);
	}
}
