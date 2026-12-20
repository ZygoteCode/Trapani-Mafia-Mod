package it.trapanimafia.civic.edilizia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.Landmark;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The building sites of phase 19 [UL-38] on the real town: how many, where the scaffold stands, the phases, the hours, the restorations. */
class CantiereEdileTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = CantiereEdileTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
	}

	@Test
	void everyCycleHasItsSitesWithTheirScaffold() {
		for (long cycle = 0; cycle < 8; cycle++) {
			List<CantiereEdile.Sito> sites = CantiereEdile.of(data, index, cycle);
			long fronts = sites.stream().filter(s -> !s.restauro()).count();
			assertEquals(CantiereEdile.PER_CYCLE, fronts, "three fronts in cycle " + cycle);
			for (CantiereEdile.Sito s : sites) {
				int run = s.c1() - s.c0() + 1;
				assertTrue(run >= CantiereEdile.MIN_RUN && run <= 18, "a stretch of six to eighteen columns: " + run);
				assertTrue(s.height() >= 4 && s.height() <= 60, "as high as the eaves: " + s.height());
				assertTrue(s.start() >= cycle * CityCalendar.CYCLE && s.days() >= 8, "in its cycle and long enough: " + s);
				for (int c = s.c0(); c <= s.c1(); c++) {
					int[] cell = s.cell(c);
					assertTrue(it.trapanimafia.world.live.OpenGround.free(data, index, cell[0], cell[1], it.trapanimafia.world.live.OpenGround.Where.PEOPLE),
							"the scaffold on the pavement, never on the carriageway: " + cell[0] + "," + cell[1]);
					assertTrue(s.front().level(c, s.c0()), "along a straight stretch of the wall");
				}
			}
			assertEquals(sites.size(), sites.stream().map(CantiereEdile.Sito::building).distinct().count(), "one site to a building");
		}
	}

	@Test
	void thePhasesAndTheHours() {
		CantiereEdile.Sito s = CantiereEdile.of(data, index, 2).get(0);
		assertNull(s.fase(s.start() - 1));
		assertEquals(CantiereEdile.Fase.MONTAGGIO, s.fase(s.start()));
		assertEquals(CantiereEdile.Fase.LAVORI, s.fase(s.start() + 3));
		assertEquals(CantiereEdile.Fase.SMONTAGGIO, s.fase(s.end() - 1));
		assertNull(s.fase(s.end()));
		assertTrue(s.standing(s.start()) < s.standing(s.start() + 1) || s.height() <= 4, "half of it on the first day");
		assertEquals(0, s.standing(s.end()));
		long monday = 0;
		assertTrue(CantiereEdile.working(monday, 9));
		assertFalse(CantiereEdile.working(monday, 13), "lunch");
		assertFalse(CantiereEdile.working(monday, 19), "evening");
		assertFalse(CantiereEdile.working(6, 9), "Sunday");
		assertFalse(CantiereEdile.on(data, index, s.start() + 1).isEmpty());
	}

	/** For tools/preview_cantiere.py: the blocks of a restoration with its crane and of an ordinary site, when TRAPANI_CANTIERE says where to write them. */
	@Test
	void writesTheSitesForThePreview() throws Exception {
		String target = System.getenv("TRAPANI_CANTIERE");
		if (target == null || it.trapanimafia.world.CityRepository.get() == null) {
			return;
		}
		StringBuilder json = new StringBuilder("[");
		boolean restoration = false, ordinary = false;
		for (long cycle = 0; cycle < 12 && !(restoration && ordinary); cycle++) {
			for (CantiereEdile.Sito s : CantiereEdile.of(data, index, cycle)) {
				int[] crane = s.restauro() ? CantiereEdile.crane(data, index, s) : null;
				boolean wanted = s.restauro() ? !restoration && crane != null : !ordinary && s.c1() - s.c0() >= 9 && s.height() >= 12;
				if (!wanted) {
					continue;
				}
				restoration |= s.restauro();
				ordinary |= !s.restauro();
				json.append(json.length() > 1 ? "," : "").append("{\"name\":\"").append(s.name().replace("\"", "'")).append("\",\"restauro\":").append(s.restauro())
						.append(",\"facing\":\"").append(s.front().side.id).append("\",\"height\":").append(s.height()).append(",\"columns\":[");
				for (int c = s.c0(); c <= s.c1(); c++) {
					int[] cell = s.cell(c);
					json.append(c > s.c0() ? "," : "").append("[").append(cell[0]).append(",").append(it.trapanimafia.world.CityTerrain.streetY(cell[0], cell[1]) + 1).append(",").append(cell[1]).append("]");
				}
				int[] top = s.cell((s.c0() + s.c1()) / 2), rope = s.middle();
				json.append("],\"top\":[").append(top[0]).append(",").append(it.trapanimafia.world.CityTerrain.streetY(top[0], top[1]) + 1).append(",").append(top[1]).append("]")
						.append(",\"rope\":[").append(rope[0]).append(",").append(it.trapanimafia.world.CityTerrain.streetY(rope[0], rope[1]) + 1).append(",").append(rope[1]).append("]");
				if (crane != null) {
					json.append(",\"crane\":[").append(crane[0]).append(",").append(it.trapanimafia.world.CityTerrain.streetY(crane[0], crane[1]) + 1).append(",").append(crane[1]).append(",")
							.append(crane[2]).append("]");
				}
				json.append("}");
			}
		}
		java.nio.file.Path out = java.nio.file.Path.of(target);
		java.nio.file.Files.createDirectories(out.getParent());
		java.nio.file.Files.writeString(out, json.append("]").toString());
	}

	@Test
	void theMonumentsHaveTheirRestoration() {
		boolean colombaia = false, purgatorio = false;
		for (long cycle = 0; cycle < 4; cycle++) {
			for (CantiereEdile.Sito s : CantiereEdile.of(data, index, cycle)) {
				if (s.restauro()) {
					Landmark l = data.buildings().get(s.building()).landmark();
					colombaia |= l == Landmark.COLOMBAIA;
					purgatorio |= l == Landmark.CHIESA_PURGATORIO;
					assertEquals(CantiereEdile.RESTAURO_DAYS, s.days());
				}
			}
		}
		assertTrue(colombaia || purgatorio, "at least one monument with room for its scaffold");
		int cranes = 0;
		for (long cycle = 0; cycle < 8; cycle++) {
			for (CantiereEdile.Sito s : CantiereEdile.of(data, index, cycle)) {
				int[] at = s.restauro() ? CantiereEdile.crane(data, index, s) : null;
				if (at != null) {
					cranes++;
					assertTrue(it.trapanimafia.world.live.OpenGround.free(data, index, at[0], at[1], it.trapanimafia.world.live.OpenGround.Where.PEOPLE), "the crane on the pavement");
				}
			}
		}
		assertTrue(cranes > 0, "a restoration with room for its crane");
	}
}
