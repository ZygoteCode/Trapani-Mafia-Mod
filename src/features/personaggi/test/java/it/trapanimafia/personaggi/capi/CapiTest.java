package it.trapanimafia.personaggi.capi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Riguardo;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The invented bosses (P-01 ... P-11): their files, their words, where and when one comes across them. */
class CapiTest {
	private static final Path FEATURE = Path.of("src/features/personaggi");

	private static JsonObject lang(String name) throws IOException {
		return JsonParser.parseString(Files.readString(FEATURE.resolve("main/lang/" + name + ".json"))).getAsJsonObject();
	}

	@Test
	void everyBossHasAPictureAndAProject() throws IOException {
		for (Capo who : Capo.values()) {
			String file = who == Capo.GERLANDO ? "zu_gerlando_coppolone" : who.id();
			var picture = ImageIO.read(FEATURE.resolve("main/resources/assets/trapani_mafia/textures/entity/personaggi/" + file + ".png").toFile());
			assertNotNull(picture, who.id());
			assertEquals(128, picture.getWidth(), who.id());
			if (who.province()) {
				assertEquals(64, picture.getHeight(), who + " has the sheet of the citizens");
				assertTrue(who.head() != null || who.hand() != null || who.other() != null, who + " has the thing that gives them away");
				assertTrue(who.gesture().once(), who + " does it once");
				assertTrue(who.habit() == null || !who.habit().once());
			} else {
				assertTrue(Files.isRegularFile(Path.of("art/blockbench/personaggi/" + file + ".bbmodel")), "the Blockbench project of " + who);
			}
		}
	}

	@Test
	void theGesturesLastAsTheirClips() throws IOException {
		String models = Files.readString(FEATURE.resolve("client/java/it/trapanimafia/personaggi/client/CapiModels.java"));
		Map<Capo, List<String>> clips = Map.of(Capo.SARO, List.of("SARO_STRETTA", "SARO_CANTIERE"), Capo.NINNI, List.of("NINNI_BUSTA", "NINNI_SALUTO", "NINNI_PACCA"), Capo.CONCETTA, List.of("CONCETTA_OFFRE", "CONCETTA_OCCHIALI", "CONCETTA_COTONATURA"));
		clips.forEach((who, names) -> {
			assertEquals(names.size(), who.gestures());
			for (int k = 0; k < names.size(); k++) {
				Matcher m = Pattern.compile(names.get(k) + " = AnimationDefinition\\.Builder\\.withLength\\(([0-9.]+)f\\)").matcher(models);
				assertTrue(m.find(), names.get(k));
				assertEquals(Math.round(Float.parseFloat(m.group(1)) * 20), who.ticks(k), names.get(k));
			}
		});
	}

	@Test
	void theyHaveSomethingToSayInThreeLanguages() throws IOException {
		for (String name : new String[] {"it_it", "en_us", "scn_it"}) {
			JsonObject l = lang(name);
			for (Capo who : Capo.values()) {
				assertTrue(l.has("entity.trapani_mafia." + who.id()), name + " " + who);
				for (int k = 0; k < who.lines(); k++) {
					assertTrue(l.has("trapani_mafia.capo." + who.line(k)), name + " " + who.line(k));
				}
				assertFalse(l.has("trapani_mafia.capo." + who.id() + ".line." + who.lines()), name + ": no line of " + who + " is left out");
			}
			for (int k = 0; k < Riunione.SCRIPT.size(); k++) {
				assertTrue(l.has("trapani_mafia.capo.riunione." + k), name + " " + k);
				assertFalse(Riunione.SCRIPT.get(k).who().province(), "only those of the town sit at the table");
			}
			for (String ending : new String[] {"comando", "collabora", "lascia"}) {
				assertTrue(l.has("trapani_mafia.capo.finale." + ending));
			}
		}
	}

	@Test
	void theyKeepAwayFromWhatIsOwedRegard() {
		CityRepository.Loaded city = CityRepository.get();
		for (Capo who : Capo.values()) {
			if (who.province()) {
				continue;
			}
			List<int[]> places = GiroDeiCapi.places(city, who);
			assertTrue(places.size() >= 5, who + " has " + places.size() + " places");
			for (int[] p : places) {
				assertNull(Riguardo.near(city, p[0], p[1], GiroDeiCapi.REGARD), who + " by a church, a school or a memorial: " + p[0] + " " + p[1]);
				assertFalse(Riguardo.named(CityPlaces.describe(city, p[0], p[1]).street()), who + " at " + p[0] + " " + p[1]);
			}
			System.out.println(who + ": " + places.size() + " places");
		}
		assertTrue(Riguardo.named("Via Giovanni Falcone e Paolo Borsellino") && Riguardo.named("Piazza Martiri d'Ungheria") && !Riguardo.named("Via Torrearsa"));
	}

	@Test
	void oneComesAcrossThemSomeDays() {
		CityRepository.Loaded city = CityRepository.get();
		Map<Capo, Integer> walks = new EnumMap<>(Capo.class);
		int meetings = 0;
		for (long day = 0; day < CityCalendar.CYCLE * 3L; day++) {
			List<GiroDeiCapi.Uscita> out = GiroDeiCapi.of(city, day);
			if (CityCalendar.cycleDay(day) == CityCalendar.MEMORIA_DAY || CityCalendar.cycleDay(day) == CityCalendar.MISTERI_DAY || CityCalendar.cycleDay(day) == CityCalendar.FESTA_DAY) {
				assertTrue(out.isEmpty(), "nobody of them on day " + day);
				assertFalse(Riunione.on(day));
			}
			meetings += Riunione.on(day) ? 1 : 0;
			for (GiroDeiCapi.Uscita u : out) {
				walks.merge(u.who(), 1, Integer::sum);
				assertFalse(u.who().province(), "those of the province are not in town");
				assertTrue(u.from() >= 10 && u.to() <= 21 && u.to() - u.from() > 1.5);
				assertFalse(Riunione.on(day) && u.to() > Riunione.FROM - 2, "on the evening of the meeting they get ready");
			}
		}
		System.out.println("walks in three cycles: " + walks + ", meetings: " + meetings);
		assertEquals(3, meetings, "one evening a cycle");
		assertEquals(4, walks.size());
		walks.forEach((who, n) -> assertTrue(n >= 25 && n <= 60, who + " " + n));
		assertNotNull(Riunione.place(city));
	}
}
