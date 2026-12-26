package it.trapanimafia.forze;

import com.google.gson.Gson;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.forze.Orario.Squillo;
import it.trapanimafia.forze.Orario.Suona;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Vestire;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The switches, the gate, the hours and the people of the military zones (phase 28 [FA-1, FA-3, FA-5, FA-6]). */
class ForzeTest {
	@Test
	void everySwitchAndTheSchool() {
		TrapaniConfig.Forces f = new TrapaniConfig.Forces();
		for (Sistema s : Sistema.values()) {
			assertTrue(s.acceso(f, false), s + " is on at first");
			assertEquals(!s.soloGrandi(), s.acceso(f, true), s + " at school");
			s.scrivi(f, false);
			assertFalse(s.acceso(f, false));
			assertFalse(s.acceso(f, true));
			s.scrivi(f, true);
			assertEquals(s, Sistema.di(s.id()));
		}
		assertTrue(Sistema.CERIMONIE.acceso(f, true) && Sistema.SERVIZIO_CIVILE.acceso(f, true) && Sistema.EMERGENZE.acceso(f, true), "what a class sees");
		// a file written before this section
		TrapaniConfig old = new Gson().fromJson("{\"forces\": {\"range\": false}}", TrapaniConfig.class);
		assertFalse(old.forces.range);
		assertTrue(old.forces.ceremonies);
	}

	@Test
	void theSentrySaysItTwiceAndThenWalksOut() {
		for (Zona z : ZoneMilitari.aperte()) {
			double[] far = at(z, 0, -9), first = at(z, 0, -5), again = at(z, 1, -2), beside = at(z, 14, -2);
			assertEquals(Passo.LONTANO, Passo.di(z, far[0], far[1], false));
			assertEquals(Passo.AVVISO, Passo.di(z, first[0], first[1], false));
			assertEquals(Passo.RICHIAMO, Passo.di(z, again[0], again[1], false));
			assertEquals(Passo.LONTANO, Passo.di(z, beside[0], beside[1], false), "whoever walks along the fence is not spoken to");
			assertEquals(Passo.DENTRO, Passo.di(z, at(z, 0, 20)[0], at(z, 0, 20)[1], true));
		}
		assertEquals(Passo.DENTRO, Passo.di(ZoneMilitari.di("porto"), 0, 0, true), "a zone without a gate");
		assertEquals(3, Passo.VOLTE);
	}

	private static double[] at(Zona z, int u, int v) {
		return new double[] {z.x(u, v) + 0.5, z.z(u, v) + 0.5};
	}

	@Test
	void onesIsLeftOutside() {
		for (Zona z : ZoneMilitari.tutte()) {
			if (z.aperta()) {
				continue;
			}
			int[] in = z.id().equals("porto") ? new int[] {-1020, 180} : z.id().equals("stagnone") ? new int[] {-5800, 22_600} : z.id().equals("pantelleria_paese") ? new int[] {-55_120, 130_650} : new int[] {-53_650, 132_890};
			for (ZoneMilitari.Contorno c : ZoneMilitari.contorni(CityRepository.at(in[0], in[1]).data())) {
				Polygon2 shape = c.forma();
				double[] m = shape.centroid();
				double[] out = Ingresso.uscita(shape, m[0] / 10, m[1] / 10);
				assertFalse(shape.contains(out[0] * 10, out[1] * 10), z.id());
				assertTrue(shape.distanceToEdge(out[0] * 10, out[1] * 10) < 40, z.id());
			}
		}
	}

	@Test
	void theCallsOfTheDay() {
		int whole = 0;
		for (long day = 0; day < 28; day++) {
			List<Suona> calls = Orario.squilli(day);
			boolean work = Orario.feriale(day);
			whole += work ? 1 : 0;
			assertEquals(work ? 5 : 3, calls.size());
			for (int k = 1; k < calls.size(); k++) {
				assertTrue(calls.get(k).ora() > calls.get(k - 1).ora());
			}
			assertEquals(work ? Squillo.SVEGLIA : null, Orario.fra(day, 6.4, 6.6));
			assertEquals(Squillo.SILENZIO, Orario.fra(day, 22.4, 22.6));
			assertEquals(0, Orario.bandiera(day, 5));
			assertEquals(1, Orario.bandiera(day, 12));
			assertEquals(0, Orario.bandiera(day, 21));
			double half = Orario.bandiera(day, (work ? 8 : 9) + Orario.SALE / 2);
			assertEquals(0.5, half, 0.01, "it goes up slowly");
			assertTrue(Orario.tramonto(day) > 17 && Orario.tramonto(day) < 19);
		}
		assertTrue(whole >= 18 && whole <= 20, "working days: " + whole);
		assertFalse(Orario.feriale(CityCalendar.SANT_ALBERTO_DAY));
	}

	@Test
	void theClothIsWholeAndFollowsTheWind() {
		for (CityWeather.Wind w : CityWeather.Wind.values()) {
			List<Drappo.Faccia> cloth = Drappo.disegno(0, 0, 0, 1, 12.5, w);
			assertEquals(36, cloth.size());
			Set<Integer> colours = new HashSet<>();
			double far = 0, low = 99, high = 0;
			for (Drappo.Faccia f : cloth) {
				colours.add(f.colore());
				for (double[] p : f.punti()) {
					far = Math.max(far, Math.hypot(p[0], p[2]));
					low = Math.min(low, p[1]);
					high = Math.max(high, p[1]);
				}
			}
			assertEquals(3, colours.size());
			assertTrue(far < Drappo.LUNGO + 0.4 && far > 1.2, w + " " + far);
			assertTrue(high < 9 && low > 3, w + " " + low + " " + high);
		}
		assertTrue(Drappo.teso(CityWeather.Wind.MAESTRALE) > Drappo.teso(CityWeather.Wind.CALMO));
	}

	/** Forty people in uniform among thirty-six hundred, each at their place, with a home and mostly a family. */
	@Test
	void whoServes() {
		CityRepository.Loaded city = CityRepository.get();
		Census census = CensusGenerator.generate(city.data(), PlaceBook.get(), 20_281L, 3600);
		List<Resident> all = census.residents().stream().filter(r -> r.profession() == Profession.MILITARE).toList();
		long grown = census.residents().stream().filter(r -> r.identity().age() >= 18).count();
		assertTrue(all.size() >= 36 && all.size() <= 46, "in uniform: " + all.size());
		assertTrue(all.size() * 100.0 / grown > 1 && all.size() * 100.0 / grown < 2, "one grown-up in seventy or so");
		assertTrue(all.stream().allMatch(r -> r.identity().age() >= 19 && r.identity().age() < 60 && r.work().hasPlace() && r.faction.isEmpty()));
		assertTrue(all.stream().anyMatch(r -> r.identity().female()) && all.stream().filter(r -> r.family().spouse() != null || !r.family().parents().isEmpty() || !r.family().children().isEmpty()).count() > all.size() / 2, "they live with somebody");
		List<Resident> barracks = Organico.di(census, "giannettino"), lent = Organico.di(census, "deposito"), air = Organico.di(census, "birgi");
		assertEquals(all.size(), barracks.size() + lent.size() + air.size());
		assertEquals(5, lent.size());
		assertTrue(barracks.size() >= 22 && air.size() >= 8);
		assertTrue(barracks.getFirst().identity().age() >= 46, "who commands is the oldest");
		Set<UUID> guards = new HashSet<>();
		for (long watch = 0; watch < 60; watch++) {
			guards.add(Organico.turno(barracks, watch).id());
			assertNotEquals(air.getFirst().id(), Organico.turno(air, watch).id());
		}
		assertTrue(guards.size() > 10, "everybody in turn");
		assertEquals(null, Organico.turno(List.of(), 3));
		assertFalse(guards.contains(barracks.getFirst().id()));
		assertEquals(Abito.MIMETICA, Vestire.per(barracks.get(3), Activity.WORK));
		assertEquals(Abito.AVIERE, Vestire.per(air.get(3), Activity.WORK));
		assertEquals(Abito.CIVILE, Vestire.per(barracks.get(3), Activity.PASSEGGIATA), "in the evening in their own clothes");
		assertNotEquals(true, Profession.MILITARE.lawEnforcement(), "they stop and fine nobody");
		Organico.clear();
	}
}
