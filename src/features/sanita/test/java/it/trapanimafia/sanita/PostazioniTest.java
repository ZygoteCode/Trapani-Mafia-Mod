package it.trapanimafia.sanita;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.arredi.Town;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.world.CityLocator.StreetHit;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.SetUps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The posts of the 118 [OS-4]: near the streets the Region names, on ground where their cabin really stands, with an ambulance by the kerb. */
class PostazioniTest {
	/** id, comune, name, street, numbers, which have a doctor, where to look: x, z; whether it is of the health service and not of the 118. */
	private static final Object[][] ELENCO = {
			{"tp4", "trapani", "Trapani città - TP 4", "Corso Vittorio Emanuele 215", "55", "0", -495, 210, false}, {"tp2", "erice", "Trapani 2", "Viale delle Provincie, Casa Santa", "46", "1", 3143, -1030, false},
			{"tp1", "valderice", "Trapani 1 - Valderice", "Via Lazio, contrada Misericordia", "18", "1", 10389, -3103, false}, {"tp3", "trapani", "Trapani 3 - Fulgatore", "Piazza Martiri di Nassirya, Fulgatore", "52", "0", 0, 0, false},
			{"erice", "erice", "Erice", "SP3, contrada Piano delle Forche", "31", "0", 6165, -1870, false}, {"paceco", "paceco", "Paceco", "Via Crispi 1", "57", "0", 3825, 3969, false},
			{"buseto", "buseto_palizzolo", "Buseto Palizzolo", "Via S. Bonfiglio", "30", "0", 18059, -1209, false}, {"custonaci", "custonaci", "Custonaci", "Via Novara", "88", "0", 14445, -6310, false},
			{"san_vito", "san_vito_lo_capo", "San Vito Lo Capo", "Via B. Foritano", "34", "0", 19763, -16590, false}, {"castellammare", "castellammare_del_golfo", "Castellammare del Golfo", "Via Don Giuseppe Ancona", "29", "0", 32208, 177, false},
			{"alcamo", "alcamo", "Alcamo", "Via Virgilio", "85", "0", 39341, 5989, false}, {"alcamo_cmr", "alcamo", "Alcamo CMR", "Via F. Crispi", "19", "1", 39231, 4938, false},
			{"calatafimi", "calatafimi_segesta", "Calatafimi", "Via A. De Gasperi", "58", "0", 30800, 11953, false}, {"gibellina", "gibellina", "Gibellina", "Viale Carlo Gemmellaro 1", "87", "0", 31004, 24539, false},
			{"salaparuta", "salaparuta", "Salaparuta", "Centro di aggregazione giovanile", "60", "0", 42973, 29873, false}, {"partanna", "partanna", "Partanna", "Via Gramsci", "33", "0", 31789, 32977, false},
			{"salemi", "salemi", "Salemi", "Contrada Rocche San Leonardo", "36", "0", 24253, 21571, false}, {"castelvetrano", "castelvetrano", "Castelvetrano", "Piazza Generale Cascino", "35,86", "1,0", 23944, 38850, false},
			{"campobello", "campobello_di_mazara", "Campobello di Mazara", "Via San Giovanni Bosco", "59", "0", 18836, 42730, false}, {"mazara", "mazara_del_vallo", "Mazara del Vallo", "Via Livorno", "32,90", "1,0", 6769, 40289, false},
			{"petrosino", "petrosino", "Petrosino", "Via Cafiso", "53", "0", -2367, 34763, false}, {"marsala_1", "marsala", "Marsala 1", "Via Colocasio", "37", "0", -7309, 23699, false},
			{"marsala_2", "marsala", "Marsala 2", "Contrada Cardilla 1", "56", "1", -1945, 24640, false}, {"pantelleria", "pantelleria", "Pantelleria", "Piazzale Nicolò Almanza 21", "91", "0", -54224, 129805, false},
			{"favignana", "favignana", "Favignana", "Presidio sanitario dell'isola", "1", "0", -16556, 9573, true}};

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	/** Where the ambulance waits for a cabin whose door is there: by the kerb of the nearest street wide enough; null where there is none. */
	private static double[] sosta(CityRepository.Loaded data, int x, int z, int way, int wide) {
		int[] out = Cabina118.punto(x, z, way, Cabina118.PORTA, -3);
		StreetHit hit = Posto.via(data, out[0], out[1], 15);
		if (hit == null || hit.road().widthDm() < wide || hit.road().widthDm() > 160) {
			return null;
		}
		double[] at = RoadWalk.park(hit.road(), out[0], out[1]);
		return at == null || Math.abs(CityTerrain.streetY((int) Math.floor(at[0]), (int) Math.floor(at[1])) - CityTerrain.standY(x, z)) > 2 ? null : at;
	}

	private static boolean libera(CityRepository.Loaded data, int x, int z, int way) {
		int[] r = Cabina118.pianta(x, z, way);
		if (OpenGround.level(data.data(), data.index(), r[0] - 1, r[1] - 1, r[2] + 1, r[3] + 1, OpenGround.Where.ANYWHERE) == Integer.MIN_VALUE) {
			return false;
		}
		for (int cx = r[0]; cx <= r[2]; cx += 2) {
			for (int cz = r[1]; cz <= r[3]; cz += 2) {
				StreetHit near = Posto.via(data, cx, cz, 24);
				if (near != null && near.distance() < near.road().widthDm() / 20.0 + 1.2) {
					return false;
				}
			}
		}
		return true;
	}

	/** Looks near each street for the ground of its cabin, and writes them; only when asked. */
	@Test
	void thePlaces() throws Exception {
		if (System.getenv("TRAPANI_118") == null) {
			return;
		}
		// Fulgatore has no such square on the map: the middle of its houses
		int[] ful = null;
		int most = 0;
		CityRepository.Loaded country = CityRepository.at(13_400, 8_100);
		for (int x = 11_400; x <= 15_400; x += 100) {
			for (int z = 6_100; z <= 10_100; z += 100) {
				int n = country.data().inRegion(x, z) ? country.index().buildings(x - 120, z - 120, x + 120, z + 120).length : 0;
				if (n > most) {
					most = n;
					ful = new int[] {x, z};
				}
			}
		}
		System.out.println("FULGATORE " + java.util.Arrays.toString(ful) + " case " + most);
		int[] village = ful;
		String asked = System.getenv("TRAPANI_118");
		Path file = Path.of("src/features/sanita/main/resources/data/trapani_mafia/sanita/postazioni.json");
		Map<String, String> known = new java.util.HashMap<>();
		if (Files.exists(file)) {
			for (String line : Files.readAllLines(file)) {
				if (line.startsWith("\t\t{\"id\": \"")) {
					known.put(line.substring(10, line.indexOf('"', 10)), line.endsWith(",") ? line.substring(0, line.length() - 1) : line);
				}
			}
		}
		List<String> out = java.util.Arrays.stream(ELENCO).parallel().map(o -> {
			if (known.containsKey(o[0]) && !List.of(asked.split(",")).contains(o[0])) {
				return known.get(o[0]);
			}
			int tx = (int) o[6], tz = (int) o[7];
			if (o[0].equals("tp3")) {
				tx = village[0];
				tz = village[1];
			}
			CityRepository.Loaded data = CityRepository.over(tx - 330, tz - 330, tx + 330, tz + 330);
			Town town = new Town(Map.of());
			int[] best = null;
			double[] stop = null;
			double least = Double.MAX_VALUE;
			for (int reach : new int[] {34, 70, 120, 200, 320}) {
				for (int k = 0; k < (2 * reach + 1) * (2 * reach + 1) * 4 && data != null; k++) {
					int dx = k / 4 % (2 * reach + 1) - reach, dz = k / 4 / (2 * reach + 1) - reach, way = k & 3, x = tx + dx, z = tz + dz;
					double cost = Math.hypot(dx, dz);
					if (cost >= least || !libera(data, x, z, way)) {
						continue;
					}
					double[] at = sosta(data, x, z, way, reach > 100 ? 45 : 55);
					if (at == null) {
						continue;
					}
					cost += 1.5 * Math.hypot(at[0] - x, at[1] - z);
					if (cost < least && town.ciSta(data, Cabina118.blocchi(x, z, way))) {
						least = cost;
						best = new int[] {x, z, way};
						stop = at;
					}
				}
				if (best != null) {
					break;
				}
			}
			System.out.println("CABINA " + o[0] + " " + (best == null ? "NESSUNA" : best[0] + "," + best[1] + " way " + best[2] + " sosta " + String.format(Locale.ROOT, "%.1f,%.1f", stop[0], stop[1]) + " a " + Math.round(Math.hypot(best[0] - tx, best[1] - tz)) + " blocchi"));
			if (best == null) {
				return null;
			}
			String numbers = String.join(", ", java.util.Arrays.stream(((String) o[4]).split(",")).map(s -> "\"" + s + "\"").toList());
			String doctors = String.join(", ", java.util.Arrays.stream(((String) o[5]).split(",")).map(s -> s.equals("1") ? "true" : "false").toList());
			return String.format(Locale.ROOT, "\t\t{\"id\": \"%s\", \"comune\": \"%s\", \"nome\": \"%s\", \"via\": \"%s\", \"sigle\": [%s], \"medici\": [%s], \"cabina\": [%d, %d, %d], \"sosta\": [%.2f, %.2f, %.1f], \"asp\": %s}", o[0], o[1], o[2], o[3], numbers,
					doctors, best[0], best[1], best[2], stop[0], stop[1], stop[2], o[8]);
		}).filter(java.util.Objects::nonNull).toList();
		Files.writeString(file, """
				{
					"nota": "Le postazioni del 118 della provincia: nomi, sigle e vie dalle Linee di indirizzo dell'Assessorato della Salute della Regione Siciliana (settembre 2026), tranne Favignana, che e' un presidio dell'ASP. Dove sta la cabina, quali ambulanze hanno il medico e quanto spesso manca sono ipotesi di gioco: luoghi scelti sul terreno della mappa vicino a quelle vie (PostazioniTest).",
					"verificato": false,
					"postazioni": [
				""" + String.join(",\n", out) + "\n\t]\n}\n");
	}

	@Test
	void everyPostStands() throws Exception {
		List<Postazione> all = Postazione.tutte();
		assertEquals(ELENCO.length, all.size(), "every post has found its ground");
		Set<String> names = new HashSet<>();
		List<String> none = new ArrayList<>();
		Town town = new Town(Map.of());
		for (Postazione p : all) {
			assertTrue(names.add(p.id()), p.id());
			assertNotNull(Comuni.of(p.comune()), p.id());
			assertEquals(p.sigle().size(), p.medici().size(), p.id());
			CityRepository.Loaded data = CityRepository.at(p.x(), p.z());
			assertTrue(libera(data, p.x(), p.z(), p.way()), p.id());
			assertTrue(Math.hypot(p.sosta()[0] - p.x(), p.sosta()[1] - p.z()) < 18, p.id() + ": the ambulance is by the door");
			if (!town.ciSta(data, Cabina118.blocchi(p.x(), p.z(), p.way()))) {
				none.add(p.id());
			}
			assertEquals(4, Cabina118.dentro(p).size());
		}
		System.out.println("  postazioni: " + all.size() + ", ambulanze " + all.stream().mapToInt(p -> p.sigle().size()).sum() + ", con medico previsto " + all.stream().mapToLong(p -> p.medici().stream().filter(m -> m).count()).sum() + "; non ci stanno: " + none);
		assertEquals(List.of(), none);
		assertTrue(new SetUps.SetUp("x", 0, 0, 0, 24, () -> Cabina118.blocchi(all.getFirst().x(), all.getFirst().z(), all.getFirst().way())).blocks().get().size() > 60);
	}
}
