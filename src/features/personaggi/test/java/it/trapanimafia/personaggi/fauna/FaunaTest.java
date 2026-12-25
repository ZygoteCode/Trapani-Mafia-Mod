package it.trapanimafia.personaggi.fauna;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.personaggi.fauna.Stormi.Posto;
import it.trapanimafia.personaggi.fauna.Stormi.Stormo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.SaltPans;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The flamingos of the salt pans and the gulls of the port (E-70): how many, where, and how they fly. */
class FaunaTest {
	private static CityRepository.Loaded city;
	private static SaltPans pans;

	@BeforeAll
	static void load() {
		city = CityRepository.get();
		assertNotNull(city, "bundled city data missing");
		pans = SaltPans.of(city.data());
	}

	@Test
	void theSeasonsFollowTheYear() {
		int last = -1;
		for (int c = 0; c < CityCalendar.CYCLE; c++) {
			int d = NameDays.dayOfYear(c);
			assertTrue(d > last && d < 365, "day " + c + " of the cycle is day " + d + " of the year");
			last = d;
		}
		assertEquals(CityCalendar.MEMORIA_DAY, NameDays.cycleDayOf(3, 27), "the middle of a day of the cycle falls in it");
	}

	/** All the year round, most of all at the end of the summer: never more than have been counted, never nobody. */
	@Test
	void asManyAsTheNaturalistsCount() {
		StringBuilder line = new StringBuilder();
		double august = 0, february = 0;
		for (int year = 0; year < 12; year++) {
			for (int c = 0; c < CityCalendar.CYCLE; c++) {
				int n = Stormi.present(year * CityCalendar.CYCLE + c);
				assertTrue(n >= 170 && n <= 1450, "flamingos on day " + c + ": " + n);
				august += c == 18 ? n : 0;
				february += c == 3 ? n : 0;
				if (year == 0) {
					line.append(n).append(' ');
				}
			}
		}
		System.out.println("fenicotteri nei giorni del ciclo: " + line);
		assertTrue(august > 2 * february, "more in August than in February: " + august / 12 + " and " + february / 12);
	}

	/** Every bird stands in the water, far from the embankments, with room about it; the flocks far from one another. */
	@Test
	void theFlocksStandInTheBasins() {
		int flocks = 0, birds = 0, dry = 0, close = 0;
		for (long day : new long[] {1, 9, 18, 24}) {
			List<Stormo> all = Stormi.of(city.data(), day);
			assertEquals(all, Stormi.of(city.data(), day), "the same for whoever asks");
			int sum = all.stream().mapToInt(Stormo::birds).sum();
			assertTrue(sum >= Stormi.present(day) * 0.9, "all of them have found a place on day " + day + ": " + sum + " of " + Stormi.present(day));
			for (Stormo f : all) {
				flocks++;
				for (Stormo o : all) {
					assertTrue(o == f || Math.hypot(o.x() - f.x(), o.z() - f.z()) >= 64, f + " and " + o);
				}
				for (long tick : new long[] {0, 12345}) {
					double[][] at = new double[f.birds()][];
					for (int b = 0; b < f.birds(); b++) {
						at[b] = Stormi.spot(f, b, Stormi.spell(f, b, tick));
						birds++;
						dry += Stormi.water(pans, f.x() + at[b][0], f.z() + at[b][1]) ? 0 : 1;
						assertTrue(Math.hypot(at[b][0], at[b][1]) <= f.radius() + 0.2, "in the flock");
						for (int a = 0; a < b; a++) {
							close += Math.hypot(at[a][0] - at[b][0], at[a][1] - at[b][1]) < 0.35 ? 1 : 0;
						}
					}
				}
			}
		}
		System.out.println("stormi: " + flocks + " in quattro giorni, " + birds + " posti, " + dry + " all'asciutto, " + close + " coppie troppo vicine");
		assertEquals(0, dry, "birds on dry land");
		assertTrue(close < birds / 25, "birds one in the other: " + close + " of " + birds);
	}

	/** The egrets, the spoonbills, the avocets and the stilts (phase 15): in the water, near a bank, in the months in which they are there; the stilts are in Africa in the winter. */
	@Test
	void theOtherWaders() {
		int[][] by = new int[Specie.values().length][13];
		int dry = 0;
		for (long day = 0; day < 28; day++) {
			List<Stormo> all = Stormi.altri(city.data(), day);
			assertEquals(all, Stormi.altri(city.data(), day), "the same for whoever asks");
			assertEquals(all.size(), all.stream().map(Stormo::number).distinct().count(), "each its own number");
			int month = it.trapanimafia.core.provincia.Tempo.mese(day);
			for (Stormo f : all) {
				assertTrue(f.number() >= Stormi.ALTRI && f.specie() != Specie.FENICOTTERO, "not mistaken for the flamingos");
				assertTrue(f.birds() >= f.specie().da && f.birds() <= f.specie().a, f.toString());
				by[f.specie().ordinal()][month] += f.birds();
				for (int b = 0; b < f.birds(); b++) {
					double[] at = Stormi.spot(f, b, Stormi.spell(f, b, 12345));
					dry += Stormi.water(pans, f.x() + at[0], f.z() + at[1]) ? 0 : 1;
				}
			}
		}
		for (Specie kind : Specie.values()) {
			System.out.println(kind.id + " per mese: " + java.util.Arrays.toString(by[kind.ordinal()]));
		}
		assertEquals(0, dry, "waders on dry land");
		int[] stilts = by[Specie.CAVALIERE.ordinal()];
		assertTrue(stilts[1] + stilts[2] + stilts[11] + stilts[12] == 0 && stilts[5] > 0, "the stilts winter in Africa");
		for (Specie kind : List.of(Specie.GARZETTA, Specie.SPATOLA, Specie.AVOCETTA)) {
			assertTrue(by[kind.ordinal()][1] > 0, kind + " in January");
		}
	}

	/** build/fauna.json: the flamingos of the middle of August, or of the day TRAPANI_GIORNO, at ten in the morning, as tools/preview_strada.py puts them in its pictures. */
	@Test
	void whereTheyAreForThePreviews() throws Exception {
		StringBuilder out = new StringBuilder("[");
		StringBuilder middles = new StringBuilder();
		long day = Long.parseLong(System.getenv().getOrDefault("TRAPANI_GIORNO", "18"));
		for (Stormo f : Stormi.of(city.data(), day)) {
			middles.append(String.format(java.util.Locale.ROOT, "%d;%.0f;%.0f;%d%n", f.number(), f.x(), f.z(), f.birds()));
			for (int b = 0; b < f.birds(); b++) {
				long spell = Stormi.spell(f, b, 24000);
				double[] at = Stormi.spot(f, b, spell);
				double x = f.x() + at[0], z = f.z() + at[1];
				out.append(out.length() > 1 ? "," : "").append(String.format(java.util.Locale.ROOT,
						"%n{\"model\": \"fauna/fenicottero\", \"texture\": \"%s\", \"poses\": [[\"%s\", %.2f]], \"at\": [%.2f, %.2f, %.2f], \"yaw\": %d, \"scale\": 0.5}",
						Stormi.young(f, b, day) ? "fenicottero_giovane" : "fenicottero", Stormi.act(f, b, spell, 10).name().toLowerCase(java.util.Locale.ROOT), (b * 0.37) % 3, x, Stormi.bottom(x, z), z, b * 77 % 360));
			}
		}
		Files.createDirectories(Path.of("build"));
		Files.writeString(Path.of("build/fauna.json"), out + "\n]\n");
		Files.writeString(Path.of("build/fauna.csv"), middles);
	}

	/** By day most of them feed, by night they sleep; who rests does not move. */
	@Test
	void theyFeedByDayAndSleepByNight() {
		Stormo f = new Stormo(3, 0, 0, 7, 40);
		int[] day = new int[Atto.values().length], night = new int[Atto.values().length];
		for (int b = 0; b < f.birds(); b++) {
			for (long s = 100; s < 160; s++) {
				day[Stormi.act(f, b, s, 11).ordinal()]++;
				night[Stormi.act(f, b, s, 23.5).ordinal()]++;
				Atto act = Stormi.act(f, b, s, 11);
				if (act == Atto.RIPOSO || act == Atto.DORME) {
					double[] now = Stormi.spot(f, b, s), before = Stormi.spot(f, b, s - 1);
					assertEquals(before[0], now[0], 1e-9, "it rests where it was");
				}
			}
		}
		int all = f.birds() * 60;
		assertTrue(day[Atto.PASCOLO.ordinal()] > all / 2 && night[Atto.DORME.ordinal()] > all / 2, day[Atto.PASCOLO.ordinal()] + " feed, " + night[Atto.DORME.ordinal()] + " sleep of " + all);
	}

	/** Scared, a flock finds other waters; its flight begins and ends where it must, smooth, at the speed of a flamingo, over the basins. */
	@Test
	void theFlightOfAFlock() {
		List<Stormo> all = Stormi.of(city.data(), 18);
		int found = 0;
		for (Stormo f : all) {
			double[] to = Stormi.landing(city.data(), f, f.x(), f.z(), List.of(new double[] {f.x() + 9, f.z()}), List.of(), 5);
			if (to == null) {
				continue;
			}
			found++;
			assertTrue(Stormi.water(pans, to[0], to[1]) && Math.hypot(to[0] - f.x() - 9, to[1] - f.z()) >= 46, "far from who scared it");
			Rotta way = new Rotta(f.x(), 62.5, f.z(), to[0], 62.5, to[1], found % 2 == 0 ? 1 : -1, 12);
			double[] last = way.at(0);
			assertEquals(f.x(), last[0], 1e-6);
			assertEquals(f.z(), last[2], 1e-6);
			double fastest = 0, top = 0, turn = 0, heading = Double.NaN;
			for (double t = 1; t <= way.ticks() + 1; t++) {
				double[] at = way.at(t);
				double step = Math.sqrt(Math.pow(at[0] - last[0], 2) + Math.pow(at[1] - last[1], 2) + Math.pow(at[2] - last[2], 2));
				fastest = Math.max(fastest, step);
				top = Math.max(top, at[1] - 62.5);
				assertTrue(at[1] >= 62.5 - 0.6, "under the water at " + t + ": " + at[1]);
				if (step > 0.1) {
					double h = Math.atan2(at[2] - last[2], at[0] - last[0]);
					turn = Double.isNaN(heading) ? turn : Math.max(turn, Math.abs(Math.atan2(Math.sin(h - heading), Math.cos(h - heading))));
					heading = h;
				}
				last = at;
			}
			assertEquals(to[0], last[0], 1e-6);
			assertEquals(to[1], last[2], 1e-6);
			assertTrue(fastest < Rotta.SPEED * 1.15, "blocks a tick: " + fastest);
			assertTrue(top > 9 && top < 19, "as high as " + top);
			assertTrue(Math.toDegrees(turn) < 14, "turns of " + Math.toDegrees(turn) + " degrees a tick");
			assertTrue(way.ticks() > 150 && way.ticks() < 900, "ticks: " + way.ticks());
		}
		System.out.println("voli: " + found + " stormi su " + all.size() + " trovano altre acque");
		assertTrue(found >= all.size() * 0.8, "flocks with somewhere to go: " + found + " of " + all.size());
	}

	/** The gulls have their places from the port to San Giuliano; they go round without jumps, some up and some down, and at night they roost. */
	@Test
	void theGullsOfThePort() {
		List<Posto> places = Stormi.places();
		assertTrue(places.size() >= 8, "places with gulls: " + places.size());
		for (Posto p : places) {
			assertEquals(0, Stormi.gulls(p, 23));
			int aloft = 0, all = p.flying() + p.standing();
			for (int g = 0; g < all; g++) {
				double[] last = Stormi.ring(p, g, 1000);
				for (int t = 1001; t < 1600; t++) {
					double[] at = Stormi.ring(p, g, t);
					double step = Math.sqrt(Math.pow(at[0] - last[0], 2) + Math.pow(at[1] - last[1], 2) + Math.pow(at[2] - last[2], 2));
					assertTrue(step > 0.12 && step < 0.55, "a gull at " + step + " blocks a tick");
					assertTrue(at[1] > 1.5, "over the roofs: " + at[1]);
					last = at;
				}
				for (long t = 0; t < 900 * 40; t += 900) {
					aloft += Stormi.aloft(p, g, t) ? 1 : 0;
				}
			}
			double part = aloft / (all * 40.0);
			assertTrue(Math.abs(part - p.flying() / (double) all) < 0.17, p.meta() + ": on the wing " + part);
		}
		Posto port = places.getFirst();
		assertTrue(Stormi.gulls(port, 7) > Stormi.gulls(port, 15), "more of them when the boats come back");
	}

	/** What the client needs: textures, the clips of the projects, the cries. */
	@Test
	void theFilesOfTheBirds() throws Exception {
		Path assets = Path.of("src/features/personaggi/client/resources/assets/trapani_mafia");
		for (String t : new String[] {"fenicottero", "fenicottero_giovane", "gabbiano"}) {
			var img = ImageIO.read(assets.resolve("textures/entity/fauna/" + t + ".png").toFile());
			assertEquals(t.equals("gabbiano") ? 64 : 128, img.getWidth(), t);
			assertEquals(64, img.getHeight(), t);
		}
		JsonObject sounds = JsonParser.parseString(Files.readString(assets.resolve("sounds.json"))).getAsJsonObject();
		for (var s : sounds.getAsJsonObject("gabbiano").getAsJsonArray("sounds")) {
			String name = s.getAsString().substring("trapani_mafia:".length());
			byte[] ogg = Files.readAllBytes(assets.resolve("sounds/" + name + ".ogg"));
			assertTrue(ogg.length > 4000 && ogg[0] == 'O' && ogg[1] == 'g', name);
		}
		for (String b : new String[] {"fenicottero", "gabbiano"}) {
			JsonObject project = JsonParser.parseString(Files.readString(Path.of("art/blockbench/fauna/" + b + ".bbmodel"))).getAsJsonObject();
			assertTrue(project.getAsJsonArray("animations").size() >= 5, "the clips of " + b);
		}
	}
}
