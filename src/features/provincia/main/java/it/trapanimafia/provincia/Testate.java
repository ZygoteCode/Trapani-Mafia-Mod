package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.residents.gen.NameBank;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;

/**
 * The six papers of the province, all invented (phase 20 [PV-13]), each with its towns and its way of telling: the same closed road is a matter of marble for one, of
 * prawns for another. The front page is put together from what has happened: the news of the day, what the paper makes of it, the other news, and «Rispondono i
 * cittadini». On a day with no news they have something to say all the same. Pure.
 */
public enum Testate {
	COSTA_NORD("Il Perlato Quotidiano"), GOLFO("Il Faraglione Curioso"), BELICE("La Cipolla del Mattino"), MAZARESE("Il Gambero Informato"), MARSALESE("Lo Stagnone della Sera"), ISOLE("Il Cappero Parlante");

	private static final String KEY = "trapani_mafia.testate.";
	/** How many comments a paper has for each matter, headlines for a day without news, answers of the citizens for each matter. */
	static final int COMMENTI = 2, VUOTI = 3, RISPOSTE = 4;
	/** What news is about: the comments and the answers go by these. */
	static final List<String> MATERIE = List.of("strade", "politica", "servizi", "opere", "isole", "meteo", "fuoco", "gente", "turismo", "terra", "sport");
	private static final List<String> IMPORTANTI = List.of("milo_aperta", "eletto", "rieletto", "isola_scaffali", "ballottaggio", "consorzio_eletto", "opera_inaugurata", "presidio_si", "isola_senza_pane", "isola_pane_volontario", "grande_incendio", "grande_incendio_spento", "incendio_spento", "incendio", "rimboschimento", "turismo_pieno", "strada_chiusa", "raccolto_comincia", "sport_finale", "turismo_misure", "turismo_navetta", "turismo_chiuso", "turismo_attesa", "acqua_turni", "acqua_volontario", "scuola_salva", "scuola_pluriclasse", "euro_finita", "euro_tua", "nascita", "medico_arriva", "seduta_deserta", "rifiuti_fermi", "euro_bando", "medico_pensione", "sportello_chiude",
			"scuola_classe", "famiglia_torna", "opera_ferma", "campagna", "euro_presa", "famiglia_parte", "negozio_apre", "negozio_chiude", "sportello_riapre", "scuola_deroga", "euro_persa",
			"milo_collaudo", "milo_intoppo", "presidio_no", "seduta_no", "seduta_si", "delibera_si", "delibera_no", "delibera_senza_soldi", "strada_alternata", "strada_rinvio", "isola_rifornita", "opera_lavori", "rifiuti_ripresi", "strada_riaperta", "acqua_fine", "acqua_guasto", "acqua_riparata", "opera_gara", "turismo_fine", "raccolto_finisce", "sport_semifinale", "sport_derby", "milo_avanza");

	public final String nome;

	Testate(String nome) {
		this.nome = nome;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** A front page: the news of the day, what the paper says of it, the other news, the question to the citizens and two answers. */
	public record Pagina<T>(T titolo, T commento, List<T> altre, T domanda, List<T> risposte) {
	}

	/** The paper of a comune; the city has its own Gazzetta, and reads the one of the coast beside it. */
	public static Testate di(Comuni.Profilo c) {
		return c.zona().equals("citta") ? COSTA_NORD : valueOf(c.zona().toUpperCase(Locale.ROOT));
	}

	private boolean copre(String comune) {
		return Comuni.of(comune).zona().equals(id());
	}

	static String materia(String fact) {
		return fact.startsWith("turismo") ? "turismo" : fact.startsWith("raccolto") ? "terra" : fact.startsWith("sport_") ? "sport" : fact.matches("nascita|bilancio|(famiglia|negozio|medico|sportello|scuola|euro)_.*") ? "gente" : fact.startsWith("strada") || fact.startsWith("milo") ? "strade" : fact.startsWith("isola") ? "isole" : fact.startsWith("opera") ? "opere" : fact.startsWith("incendio") ? "fuoco" : fact.startsWith("rifiuti") || fact.startsWith("acqua") || fact.startsWith("presidio") ? "servizi" : "politica";
	}

	public <T> Pagina<T> prima(Racconto<T> in, StatoProvincia s) {
		SplittableRandom rng = new SplittableRandom(s.giorno * 0x9E3779B97F4A7C15L ^ ordinal() * 0xD6E8FEB86659FD93L);
		// the news of the last three days of its own towns, the weightiest first; then what is of the whole province
		List<StatoProvincia.Fatto> own = s.fatti.stream().filter(f -> s.giorno - f.giorno() < 3 && copre(f.comune())).sorted(Comparator.comparingInt((StatoProvincia.Fatto f) -> IMPORTANTI.indexOf(f.tipo()) < 0 ? 99 : IMPORTANTI.indexOf(f.tipo()))).toList();
		List<StatoProvincia.Fatto> all = s.fatti.stream().filter(f -> s.giorno - f.giorno() < 3 && !copre(f.comune()) && (f.tipo().startsWith("milo") || f.tipo().startsWith("acqua_invaso") || f.tipo().startsWith("acqua_dissalatore") || f.tipo().startsWith("consorzio") || f.tipo().startsWith("delibera") || f.tipo().equals("bilancio"))).toList();
		T title, comment;
		String about;
		List<T> others = new ArrayList<>();
		List<Comuni.Profilo> towns = Comuni.all().stream().filter(c -> c.zona().equals(id())).toList();
		Allerte.Allerta weather = Allerte.di(s.giorno);
		if (weather.almeno(Allerte.Livello.ARANCIONE)) {
			// on the days of the bad weather there is nothing else on the front page
			about = "meteo";
			title = in.say(KEY + "allerta." + AllerteMeteo.nome(weather.motivo()), in.say("trapani_mafia.allerta.livello." + AllerteMeteo.nome(weather.livello())), towns.get(rng.nextInt(towns.size())).nome());
			own.stream().limit(3).forEach(f -> others.add(in.di(f)));
		} else if (!own.isEmpty()) {
			StatoProvincia.Fatto lead = own.getFirst();
			about = materia(lead.tipo());
			title = in.di(lead);
			own.stream().skip(1).limit(3).forEach(f -> others.add(in.di(f)));
		} else {
			Comuni.Profilo worst = towns.stream().filter(c -> s.guaio(c.id()) != null).findFirst().orElse(null);
			if (worst != null && rng.nextBoolean()) {
				Problema q = s.guaio(worst.id());
				about = "servizi";
				title = in.say("trapani_mafia.provincia.titolo_guaio", worst.nome(), in.say("trapani_mafia.provincia.guaio." + q.name().toLowerCase(Locale.ROOT)));
			} else {
				about = "vuoto";
				title = in.say(KEY + id() + ".vuoto." + rng.nextInt(VUOTI), towns.get(rng.nextInt(towns.size())).nome());
			}
		}
		comment = in.say(about.equals("vuoto") ? KEY + id() + ".motto" : KEY + id() + "." + about + "." + rng.nextInt(COMMENTI));
		all.stream().limit(others.size() < 2 ? 2 : 1).forEach(f -> others.add(in.di(f)));
		for (Comuni.Profilo c : towns) {
			int until = Math.floorMod(c.patrono().ciclo() - CityCalendar.cycleDay(s.giorno), CityCalendar.CYCLE);
			if (until <= 3 && others.size() < 5) {
				others.add(until == 0 ? in.say(KEY + "festa_oggi", c.nome(), c.patrono().nome()) : in.say(KEY + "festa", c.nome(), c.patrono().nome(), in.giorni(until)));
			}
		}
		if (others.size() < 3) {
			others.add(in.say(KEY + "tempo", in.tempo(s.giorno)));
		}
		if (this == ISOLE) {
			Mari.Esito boat = Mari.oggi(Mari.of("egadi"), s.giorno);
			others.add(in.say(KEY + (boat == Mari.Esito.PARTE ? "nave" : "niente_nave")));
		}
		// the citizens answer, two different things
		String matter = about.equals("vuoto") ? MATERIE.get(rng.nextInt(4)) : about;
		int first = rng.nextInt(RISPOSTE), second = (first + 1 + rng.nextInt(RISPOSTE - 1)) % RISPOSTE;
		List<T> answers = new ArrayList<>();
		for (int k : new int[] {first, second}) {
			boolean woman = rng.nextBoolean();
			int age = rng.nextInt(19, 84);
			answers.add(in.say(KEY + "risposta", NameBank.firstName(woman, age, rng) + " " + NameBank.surname(rng).charAt(0) + ".", String.valueOf(age), towns.get(rng.nextInt(towns.size())).nome(), in.say(KEY + "risposte." + matter + "." + k)));
		}
		return new Pagina<>(title, comment, List.copyOf(others), in.say(KEY + "domanda." + matter), List.copyOf(answers));
	}
}
