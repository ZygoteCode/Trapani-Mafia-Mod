package it.trapanimafia.provincia;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/**
 * What happens in the province, in words (phase 20): the same facts for the app, the papers, the radio and who tells them in the street. {@code T} is what the words are
 * made of: a component for the screen, or a plain string in one of the languages for who speaks.
 */
public final class Racconto<T> {
	private static final String KEY = "trapani_mafia.provincia.";

	/** Puts a text together from its key and what goes in it. */
	public interface Lingua<T> {
		T say(String key, Object... args);
	}

	/** For the screen of the player. */
	public static final Racconto<Component> SCHERMO = new Racconto<>(Component::translatable);

	/** For who speaks a language of the mod (ModLang.SICILIAN, ITALIAN, ENGLISH). */
	public static Racconto<String> voce(String language) {
		return new Racconto<>((key, args) -> ModLang.text(language, key, args));
	}

	private final Lingua<T> in;

	private Racconto(Lingua<T> in) {
		this.in = in;
	}

	/** «42,3%» from thousandths. */
	public static String quota(int thousandths) {
		return String.format(Locale.ITALY, "%.1f%%", thousandths / 10.0);
	}

	/** «un giorno», «12 giorni». */
	public T giorni(long n) {
		return n == 1 ? in.say(KEY + "giorno_uno") : in.say(KEY + "giorni", String.valueOf(n));
	}

	/** «una volta», «3 volte». */
	public T volte(int n) {
		return n == 1 ? in.say(KEY + "volta_una") : in.say(KEY + "volte", String.valueOf(n));
	}

	/** «SP21, tra Marausa e Birgi». */
	public T tratta(String strada, String da, String a) {
		return a.isEmpty() ? in.say(KEY + "tratta_una", strada, da) : in.say(KEY + "tratta", strada, da, a);
	}

	/** «poco vento, cielo asciutto, massima 25°.» */
	public T tempo(long day) {
		Tempo.Giorno t = Tempo.di(day);
		String rain = t.pioggia() == 0 ? "asciutto" : t.pioggia() < 10 ? "pioggia" : t.pioggia() < 30 ? "pioggia_forte" : "temporale";
		return in.say(KEY + "tempo", in.say(KEY + "vento." + t.vento().name().toLowerCase(Locale.ROOT)), in.say(KEY + "cielo." + rain), String.valueOf(t.massima()));
	}

	/** What the Consorzio does with a decision: a road done again, or one of the works for schools and environment. */
	public T opera(String voce, String oggetto, String comune) {
		if (voce.equals("strade")) {
			Tratte.Tratta t = Tratte.of(oggetto);
			return t == null ? in.say(KEY + "opera.strade.nessuna") : in.say(KEY + "opera.strade", tratta(t.strada(), t.da(), t.a()));
		}
		return in.say(KEY + "opera." + voce + "." + oggetto, Comuni.of(comune).nome());
	}

	/** «47 min», «7 h 30», «3 h». */
	public static String durata(int minutes) {
		return minutes < 100 ? minutes + " min" : minutes % 60 == 0 ? minutes / 60 + " h" : String.format(Locale.ROOT, "%d h %02d", minutes / 60, minutes % 60);
	}

	/** «2.716» from the digits of a number. */
	static String migliaia(String number) {
		return String.format(Locale.ITALY, "%,d", Integer.parseInt(number));
	}

	static String soldi(int thousands) {
		return String.format(Locale.ITALY, "%,d.000 €", thousands);
	}

	/** A fact in a sentence. */
	public T di(StatoProvincia.Fatto f) {
		String town = Comuni.of(f.comune()).nome(), key = KEY + "fatto." + f.tipo();
		List<String> d = f.dati();
		// the town after a road, unless the road already says it
		String where = f.tipo().startsWith("strada_") && !town.equals(d.get(1)) && !town.equals(d.get(2)) ? " (" + town + ")" : "";
		return switch (f.tipo()) {
			case "strada_riaperta" -> in.say(key, tratta(d.get(0), d.get(1), d.get(2)), where);
			case "strada_rinvio" -> in.say(key, tratta(d.get(0), d.get(1), d.get(2)), where, giorni(Long.parseLong(d.get(3))));
			case "strada_chiusa", "strada_alternata" -> in.say(key, tratta(d.get(0), d.get(1), d.get(2)), where, in.say(KEY + "causa." + d.get(3)), giorni(Long.parseLong(d.get(4))));
			case "delibera_si", "delibera_no" -> in.say(key, opera(d.get(0), d.get(1), f.comune()), soldi(Integer.parseInt(d.get(2))), d.get(3), d.get(4));
			case "delibera_senza_soldi" -> in.say(key, opera(d.get(0), d.get(1), f.comune()), soldi(Integer.parseInt(d.get(2))));
			case "consorzio_eletto" -> in.say(key, town, quota(Integer.parseInt(d.get(0))));
			case "campagna" -> in.say(key, town, d.get(0));
			case "voto_di_scambio", "voto_denunciato", "comune_sciolto", "dimissioni" -> in.say(key, town, d.get(0));
			case "petizione_accolta", "interrogazione" -> in.say(key, town, d.get(0), in.say("trapani_mafia.politica.promessa." + d.get(1)));
			case "lista_ammessa", "lista_esclusa" -> in.say(key, town, d.get(0), d.get(1));
			case "giudizio_campagna" -> in.say(key, town, d.get(0), in.say("trapani_mafia.politica.giudizio.bene." + d.get(1)), in.say("trapani_mafia.politica.giudizio.male." + d.get(2)));
			case "consigliere_si", "consigliere_no" -> in.say(key, town, d.get(0), d.get(1));
			case "atto_gazzetta", "atto_anac", "manifesti_abusivi" -> in.say(key, town, d.get(0));
			case "comitato_ascoltato" -> in.say(key, town, in.say("trapani_mafia.politica.tema." + d.get(0)));
			case "partecipato" -> in.say(key, town, in.say("trapani_mafia.partecipa.cosa." + d.get(0)));
			case "consulta" -> in.say(key, town, in.say("trapani_mafia.partecipa.idea." + d.get(0)));
			case "fuori_annuncio_referendum" -> in.say(key, in.say("trapani_mafia.fuori.quesito." + d.get(0)));
			case "referendum_si", "referendum_no", "referendum_nullo" -> in.say(key, in.say("trapani_mafia.fuori.quesito." + d.get(0)), quota(Integer.parseInt(d.get(1))), quota(Integer.parseInt(d.get(2))), quota(Integer.parseInt(d.get(3))));
			case "regione_voto" -> in.say(key, d.get(0), quota(Integer.parseInt(d.get(1))), quota(Integer.parseInt(d.get(2))));
			case "satira" -> in.say("trapani_mafia.satira." + d.get(0), town);
			case "ballottaggio" -> in.say(key, town, d.get(0), quota(Integer.parseInt(d.get(1))), d.get(2), quota(Integer.parseInt(d.get(3))));
			case "eletto", "rieletto" -> in.say(key + (d.get(2).equals("1") ? "_ballottaggio" : "") + (d.get(4).equals("1") ? "_f" : ""), town, d.get(0), quota(Integer.parseInt(d.get(1))), d.get(3));
			case "opera_gara", "opera_lavori", "opera_inaugurata" -> in.say(key, town, in.say("trapani_mafia.opera." + d.get(0)));
			case "presidio_si", "presidio_no" -> in.say(key + "." + d.get(0), town);
			case "opera_ferma" -> in.say(key, town, in.say("trapani_mafia.opera." + d.get(0)), in.say("trapani_mafia.opera.perche." + d.get(1)));
			case "rifiuti_fermi" -> in.say(key, town, in.say("trapani_mafia.rifiuti.scusa." + d.get(0)));
			case "seduta_deserta" -> in.say(key, town, d.get(0), d.get(1));
			case "seduta_si" -> in.say(key, town, in.say("trapani_mafia.seduta.curiosita." + d.get(0)), d.get(1), d.get(2));
			case "seduta_no" -> in.say(key, town, in.say("trapani_mafia.seduta.curiosita." + d.get(0)), d.get(2), d.get(1));
			case "acqua_invaso" -> in.say(key, d.get(0));
			case "incendio" -> in.say(key, town, d.get(0));
			case "incendio_spento" -> in.say(key, town, d.get(0).replace('.', ','));
			case "grande_incendio", "rimboschimento" -> in.say(key, town, d.get(0));
			case "grande_incendio_spento" -> in.say(key, town, d.get(0), d.get(1), d.get(2));
			case "nascita", "medico_arriva" -> in.say(key + (d.getLast().equals("1") ? "_f" : ""), town, d.getFirst());
			case "famiglia_parte", "famiglia_torna" -> in.say(key, town, d.get(0), in.say("trapani_mafia.demografia.meta." + d.get(1)));
			case "negozio_chiude", "negozio_apre" -> in.say(key, town, in.say("trapani_mafia.demografia.bottega." + d.get(0)));
			case "medico_pensione", "scuola_pluriclasse", "scuola_classe", "scuola_deroga", "scuola_salva", "euro_bando", "turismo_pieno" -> in.say(key, town, d.get(0));
			case "raccolto_comincia", "raccolto_finisce" -> in.say(key, town, in.say("trapani_mafia.opifici.cosa." + d.get(0)), in.say("trapani_mafia.opifici.anno." + d.get(1)));
			case "sport_derby", "sport_semifinale", "sport_finale" -> in.say(key, d.get(0), d.get(2), d.get(3), d.get(1), d.get(4));
			case "euro_tua" -> in.say(key, town, d.get(0));
			case "euro_presa", "euro_finita" -> in.say(key, town, in.say("trapani_mafia.rinascita.chi." + d.get(0)));
			case "bilancio" -> in.say(key + (d.get(3).equals("1") ? "_su" : ""), migliaia(d.get(0)), migliaia(d.get(1)), migliaia(d.get(2)));
			case "acqua_dissalatore_fermo", "acqua_fine" -> in.say(key, town, giorni(Long.parseLong(d.get(0))));
			case "milo_intoppo" -> in.say(key + "." + d.get(0));
			case "milo_avanza" -> in.say(key, d.get(0));
			case "milo_collaudo" -> in.say(key, giorni(Long.parseLong(d.get(0))));
			default -> in.say(key, town);
		};
	}

	/** Something of the agenda. */
	public T di(Agenda.Voce v) {
		if (v.tipo().equals("opera")) {
			return in.say(KEY + "agenda.opera", Comuni.of(v.comune()).nome(), in.say("trapani_mafia.opera." + v.dati().getFirst()));
		}
		Object[] args = new Object[v.dati().size() + 1];
		args[0] = Comuni.of(v.comune()).nome();
		for (int i = 1; i < args.length; i++) {
			args[i] = v.dati().get(i - 1);
		}
		return in.say(KEY + "agenda." + v.tipo(), args);
	}

	T say(String key, Object... args) {
		return in.say(key, args);
	}
}
