package it.trapanimafia.personaggi.giornale;

import it.trapanimafia.personaggi.capi.Capo;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Which photograph of the "Gazzetta della Falce" goes with a headline: our people posed in our city, printed in ink and dots (tools/gen_foto_gazzetta.py). The invented bosses are
 * photographed only with their own organisations, and not at all in school mode; the day of the memory has no photograph.
 */
public final class Foto {
	private static final String NEWS = "trapani_mafia.news.";
	private static final Map<String, String> OF = new HashMap<>();

	private static void put(String photo, String... headlines) {
		for (String h : headlines) {
			OF.put(NEWS + h, photo);
		}
	}

	static {
		put("lungomare", "1", "special.maestrale");
		put("fardella", "2", "special.lavori");
		put("granita", "3");
		put("parcheggi", "4");
		put("porto", "5");
		put("pesce", "6");
		put("scirocco", "8", "special.scirocco");
		put("banda", "9", "special.misteri", "special.misteri_domani", "special.festa", "special.settimana_santa");
		put("musica", "10", "special.concerto", "special.concerto_domani");
		put("saline", "11");
		put("calcio", "12");
		put("saro", "13");
		put("comitato", "14", "special.comitato", "special.denuncia", "special.adesivi_dopo");
		put("gerlando", "15");
		put("cannolo", "16");
		put("ninni", "17");
		put("concetta", "18");
		put("volontari", "special.bene_confiscato", "special.bando");
		put("tribunale", "special.denuncia_confermata", "special.sequestro");
		put("sciopero", "special.sciopero", "special.sciopero_domani");
		put("crociera", "special.crociera");
		put("natale", "special.natale");
		put("sagrato", "special.sant_alberto", "special.pasqua");
	}

	private Foto() {
	}

	/** The photograph of a boss. */
	public static String of(Capo who) {
		return who.name().toLowerCase(Locale.ROOT);
	}

	/** The photograph of a headline ("key|argument|..."), or null. */
	public static String of(String headline, boolean school) {
		String photo = OF.get(headline.split("\\|")[0]);
		return photo == null || school && boss(photo) ? null : photo;
	}

	private static boolean boss(String photo) {
		return Arrays.stream(Capo.values()).anyMatch(c -> of(c).equals(photo));
	}

	/** Every photograph there must be. */
	public static Set<String> all() {
		Set<String> out = new TreeSet<>(OF.values());
		Arrays.stream(Capo.values()).map(Foto::of).forEach(out::add);
		out.addAll(Set.of("operazione", "vita_nuova"));
		return out;
	}
}
