package it.trapanimafia.core;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** «1 giorno», not «1 giorni», in the three languages: the examples, and every sentence of the mod. */
class SingolareTest {
	/** What a word that may be a plural ends with. */
	private static final Map<String, String> PLURAL = Map.of("it_it", "[ie]$", "scn_it", "[ia]$", "en_us", "s$");
	/** Words that look like a plural after a number and are none: after a name, mostly, or not something one counts. */
	private static final Map<String, Set<String>> NOT_THINGS = Map.of(
			"it_it", words(
			"aderisce agli ai alle appende apre capisce ce che chiede chiude ci cuce dalle davanti degli dei delle devi di dice disponibili dorme dovrebbe durante e esce finisce fuori " +
			"guadagnati i incassati insieme le legge li mi ne nelle niente oggi parli parte persi pluriclasse poche porzione preferisce propone quale quasi qui raccoglie ride scade " +
			"scrive se serve si siete sorride stanotte stende stringe sui sull'ospedale suoi te ti tue unisce vende vent’anni vi viene vince vive vorrebbe vuole "),
			"scn_it", words(
			"a abbannìa accatta accumincia addiventa adirisci all'una ammanca appenni appi arresta arridi arriva arrobba aspetta assemblea avi avissi avìa ca campa capisci carriuola " +
			"casa cc'era cci cerca chiamata chiudi chiusa ci cogghi contra cosa cueta cumincia cunta cuntata cunzignata cusi d'iddi davanti dda di dichiara dici dintra dinunzia dissi " +
			"dormi dumanna duna duranti era fa fici finisci finuta firma fora gira grapi grapìi guadagnati guida ha'a havi i isa junci l'acqua l'una l'ura l'àutra la lassa leggi li " +
			"l’acqua l’una matina mi murmurìa na ncassati nenti nesci nna nni nta ntra nzèmmula nàugura oggi ora paga pagata parra parti persi pi picca pirsuna porta porti posta " +
			"posteggia prifirisci prima prisintata proponi prova pulizzìa putìa p’accuminciari quali quasi rapri resta ridi rilancia ringrazia rispira s'acchiana s'aspetta s'assetta " +
			"s'avìa s'i saluta sapi scadi scrissi scrivi senza servi si sinni sirvuta siti smina sona sposta sta stanotti stenni strinci supra sutta s’adduma t'addumanna t'aspetta " +
			"tagghia talìa teni ti tira tocca torna tra trasi travagghia va veni vent’anni vi vinci vinni vitata voli vota vulissi vulìa ìsula "),
			"en_us", words(
			"always as asks bears beats becomes begins breaks brings business buys capers celebrates closes comes cries cuts declares defends does dries ends fails finishes follows " +
			"gets gives goes greets grumbles hangs has inaugurates invites is it's joins keeps knows laughs lays leads leaves less listens lives looks makes moves names needs offers " +
			"opens pays proposes puts raises reads recognises resigns rings s says sells sends shakes shoots shows shuts sides signs sinks sits smiles starts stays steals takes talks " +
			"thanks there's thinks this touches trusts understands waits wants was wins works writes yes "));

	private static Set<String> words(String all) {
		return Set.of(all.strip().split("\\s+"));
	}

	@Test
	void theWordFollowsTheNumber() {
		assertEquals("fra 1 giorno", say("it_it", "fra %s giorni", 1));
		assertEquals("fra 2 giorni", say("it_it", "fra %s giorni", 2));
		assertEquals("fra 21 giorni", say("it_it", "fra %s giorni", 21));
		assertEquals("Resta 1 scatolone.", say("it_it", "Restano %1$s scatoloni.", 1));
		assertEquals("1 persona diversa", say("it_it", "%s persone diverse", 1));
		assertEquals("Ci sono 3 pacchi, c'è 1 firma", say("it_it", "Ci sono %s pacchi, ci sono %s firme", 3, 1));
		assertEquals("Fa freddo, e in città 1 persona dorme fuori.", say("it_it", "Fa freddo, e in città %s persone dormono fuori.", 1));
		assertEquals("È arrivata 1 cosa per te", say("it_it", "Sono arrivate %s cose per te", 1));
		assertEquals("Colpo 1 di 5: 1 punto", say("it_it", "Colpo %s di %s: %s punti", 1, 5, 1));
		assertEquals("nta 1 jornu, 1 pirsuna", say("scn_it", "nta %s jorna, %s pirsuni", 1, 1));
		assertEquals("in 1 day, 1 person", say("en_us", "in %s days, %s people", 1, 1));
		assertEquals("1 giorni", ModLang.format("%s giorni", 1), "in no language of the mod nothing is touched");
	}

	private static String say(String code, String pattern, Object... args) {
		return ModLang.format(code, pattern, args);
	}

	/** Every sentence that puts something after an argument: a word that may be a plural is in the table, or among those that are not. */
	@Test
	void everyWordThatIsCountedHasItsSingular() throws Exception {
		Pattern after = Pattern.compile("%(?:\\d+\\$)?s ([\\p{L}\\p{M}’']+)");
		Set<String> unknown = new TreeSet<>();
		int seen = 0;
		try (Stream<Path> features = Files.list(Path.of("src", "features"))) {
			for (Path feature : features.toList()) {
				for (String code : List.of("it_it", "scn_it", "en_us")) {
					Path file = feature.resolve("main").resolve("lang").resolve(code + ".json");
					if (!Files.exists(file)) {
						continue;
					}
					Pattern plural = Pattern.compile(PLURAL.get(code));
					for (var e : JsonParser.parseString(Files.readString(file)).getAsJsonObject().entrySet()) {
						Matcher m = after.matcher(e.getValue().getAsString());
						while (m.find()) {
							boolean counted = Singolare.parole(code).dopo().containsKey(m.group(1));
							seen += counted ? 1 : 0;
							if (!counted && plural.matcher(m.group(1)).find() && !NOT_THINGS.get(code).contains(m.group(1))) {
								unknown.add(code + " " + m.group(1) + " (" + e.getKey() + ")");
							}
						}
					}
				}
			}
		}
		System.out.println("things counted: " + seen);
		assertTrue(seen > 2500, "things counted: " + seen);
		assertTrue(unknown.isEmpty(), "put them in singolari.json with their singular, or among the words that are not things: " + unknown);
	}
}
