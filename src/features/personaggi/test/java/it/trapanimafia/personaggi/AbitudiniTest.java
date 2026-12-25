package it.trapanimafia.personaggi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.personaggi.Abitudini.Abitudine;
import it.trapanimafia.personaggi.Abitudini.Momento;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the citizens wear, hold and do with their hands (A-01 ... A-28, NC-31): the rules, and the files of each thing. */
class AbitudiniTest {
	private static final Path ASSETS = Path.of("src/features/personaggi/main/resources/assets/trapani_mafia"), LANG = Path.of("src/features/personaggi/main/lang");

	private static JsonObject json(Path p) throws IOException {
		try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(r).getAsJsonObject();
		}
	}

	private static Momento moment(Profession job, Activity doing, boolean female, int age, int index, boolean seated, boolean there, char weather, double hour, long turn) {
		return new Momento(job, doing, female, age, index, seated, there, weather, false, hour, turn);
	}

	@Test
	void theCoppolaIsForTwoOldMenInThree() {
		int capped = 0;
		for (int index = 0; index < 300; index++) {
			assertFalse(Abitudini.coppola(true, 80, index), "never on a woman");
			assertFalse(Abitudini.coppola(false, 45, index), "never on a man under sixty");
			capped += Abitudini.coppola(false, 70, index) ? 1 : 0;
		}
		assertEquals(200, capped, "two old men in three");
		assertEquals(Accessorio.COPPOLA, Abitudini.of(moment(Profession.PENSIONATO, Activity.PASSEGGIATA, false, 70, 1, false, false, 'm', 11, 0)).head());
		assertNull(Abitudini.of(moment(Profession.PENSIONATO, Activity.CHURCH, false, 70, 1, true, true, 'm', 11, 0)).head(), "off in church");
	}

	@Test
	void eachDoesTheirOwnThing() {
		Set<Gesto> bar = new HashSet<>();
		for (int turn = 0; turn < 3; turn++) {
			Abitudine a = Abitudini.of(moment(Profession.BARISTA, Activity.WORK, false, 30, 0, false, true, 'm', 8, turn));
			bar.add(a.habit() == null ? a.act() : a.habit());
			assertNotNull(a.hand(), "a barman always has something in his hand");
		}
		assertEquals(Set.of(Gesto.ASCIUGA, Gesto.BATTE_FILTRO, Gesto.SERVE), bar, "he dries, he bangs the filter, he serves");
		boolean cries = false;
		for (int turn = 0; turn < 2; turn++) {
			cries |= Abitudini.of(moment(Profession.PESCIVENDOLO, Activity.WORK, false, 40, 0, false, true, 'm', 9, turn)).act() == Gesto.ABBANNIA;
			assertEquals(Gesto.MOSTRA, Abitudini.of(moment(Profession.PESCIVENDOLO, Activity.WORK, false, 40, 0, false, true, 'm', 17, turn)).act(), "in the afternoon nobody cries any more");
		}
		assertTrue(cries, "the fishmonger cries his fish in the morning");
		assertEquals(Accessorio.BERRETTO_VIGILE, Abitudini.of(moment(Profession.VIGILE, Activity.WORK, true, 40, 0, false, true, 'm', 9, 0)).head());
		assertNull(Abitudini.of(moment(Profession.VIGILE, Activity.PASSEGGIATA, true, 40, 0, false, true, 'h', 19, 0)).head(), "off duty without the cap");
		assertEquals(Accessorio.RETE_IN_SPALLA, Abitudini.of(moment(Profession.PESCATORE, Activity.FISHING, false, 40, 0, false, false, 'c', 4, 0)).hand(), "to the boat with the net on the shoulder");
		assertEquals(Gesto.SVENTOLA, Abitudini.of(moment(Profession.PENSIONATO, Activity.PASSEGGIATA, true, 70, 3, false, true, 'h', 19, 0)).habit());
		assertNull(Abitudini.of(moment(Profession.PENSIONATO, Activity.PASSEGGIATA, true, 70, 3, false, true, 'c', 19, 0)).hand(), "no fan in January");
		// on Sunday morning somebody carries the pastries
		assertEquals(Accessorio.GUANTIERA_DOLCI, Abitudini.of(new Momento(Profession.IMPIEGATO, Activity.PASSEGGIATA, true, 40, 7, false, false, 'm', true, 11.5, 0)).hand());
		assertTrue(Abitudini.of(moment(Profession.STUDENTE, Activity.PASSEGGIATA, false, 17, 0, false, false, 'm', 17, 0)).telephone());
	}

	@Test
	void everyMomentHoldsTogether() {
		Set<Accessorio> seen = EnumSet.noneOf(Accessorio.class);
		java.util.Random any = new java.util.Random(31);
		for (Profession job : Profession.values()) {
			for (Activity doing : Activity.values()) {
				for (int k = 0; k < 1500; k++) {
					int age = new int[] {8, 16, 25, 45, 66, 80}[any.nextInt(6)];
					Abitudine a = Abitudini.of(new Momento(job, doing, any.nextBoolean(), age, any.nextInt(1000), any.nextBoolean(), any.nextInt(3) != 0, "hmc".charAt(any.nextInt(3)), any.nextInt(4) == 0, 6 + any.nextInt(18), any.nextInt(1000)));
					assertTrue(a.head() == null || a.head().worn(), "on the head: " + a);
					assertTrue((a.hand() == null || !a.hand().worn()) && (a.other() == null || !a.other().worn()), "in the hands: " + a);
					assertTrue(a.habit() == null || !a.habit().once(), "a habit is kept up: " + a);
					assertTrue(a.act() == null || a.act().once(), "what is done once ends: " + a);
					if (age < 12 && doing != Activity.WORK && doing != Activity.FISHING) {
						assertTrue((a.hand() == null || a.hand() == Accessorio.CONO_GELATO || a.hand() == Accessorio.CONO_CALIA) && a.other() == null, "children carry nothing, but an ice cream: " + a);
					}
					for (Accessorio thing : new Accessorio[] {a.head(), a.hand(), a.other()}) {
						if (thing != null) {
							seen.add(thing);
						}
					}
				}
			}
		}
		// what nobody carries every day belongs to the bosses, to the band, to the volunteers and to the traffic
		Set<Accessorio> others = EnumSet.complementOf(EnumSet.copyOf(seen));
		assertTrue(seen.size() >= 35, seen.size() + " things are about in the streets; not these: " + others);
	}

	@Test
	void everythingHasItsModelItsPictureAndItsNames() throws IOException {
		JsonObject it = json(LANG.resolve("it_it.json")), en = json(LANG.resolve("en_us.json")), scn = json(LANG.resolve("scn_it.json"));
		for (Accessorio thing : Accessorio.values()) {
			String id = thing.id();
			JsonObject model = json(ASSETS.resolve("models/item/" + id + ".json"));
			assertTrue(model.getAsJsonArray("elements").size() >= 2, id + ": a model in relief, made in Blockbench");
			assertEquals("trapani_mafia:item/" + id, model.getAsJsonObject("textures").get("particle").getAsString(), id);
			assertTrue(model.getAsJsonObject("display").has(thing.worn() ? "head" : "thirdperson_righthand"), id + ": shown where it goes");
			assertTrue(Files.isRegularFile(ASSETS.resolve("textures/item/" + id + ".png")), id + ": its texture");
			assertEquals("trapani_mafia:item/" + id, json(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
			assertTrue(Files.isRegularFile(Path.of("art/blockbench/personaggi/" + id + ".bbmodel")), id + ": the Blockbench project");
			String key = "item.trapani_mafia." + id;
			assertTrue(it.has(key) && en.has(key) && scn.has(key), id + ": named in Italian, English and Sicilian");
		}
	}
}
