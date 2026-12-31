package it.trapanimafia.events;

import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Origine;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who arrives and who leaves: a household with a flat, work and names of its origin; a young one free to go; the van on the right side of the street. */
class TraslochiTest {
	private static final Census CENSUS = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 3000);

	@Test
	void aHouseholdArrives() {
		Set<Integer> households = new HashSet<>();
		for (Resident r : CENSUS.residents()) {
			households.add(r.home().household());
		}
		int families = 0, abroad = 0;
		for (long day = 9; day < 9 + 30 * 24; day += 15) {
			List<Resident> in = Traslochi.arrivals(CENSUS, day);
			assertTrue(!in.isEmpty() && in.size() <= 4, "a household: " + in.size());
			Origine o = Origine.of(in.getFirst().identity());
			assertTrue(o != Origine.TRAPANI, "from elsewhere");
			abroad += o.foreign() ? 1 : 0;
			int household = in.getFirst().home().household();
			assertTrue(!households.contains(household), "a flat of their own");
			for (Resident r : in) {
				assertEquals(household, r.home().household());
				assertEquals(o, Origine.of(r.identity()));
				assertTrue(r.home().buildingRef() != 0 && !r.home().street().isEmpty(), "in a building of the town");
				if (r.identity().age() >= 19 && r.identity().age() < 62 && r.work().hasPlace()) {
					int wx = r.work().x(), wz = r.work().z();
					assertTrue(CENSUS.residents().stream().anyMatch(x -> x.work().hasPlace() && x.work().x() == wx && x.work().z() == wz), "where others work");
				}
				if (!o.sicilianNames() && r.identity().age() >= 18) {
					assertTrue(o.surnames().contains(r.identity().lastName()), r.fullName());
				}
				assertNull(CENSUS.get(r.id()), "a new citizen");
			}
			if (in.size() >= 2) {
				families++;
				assertEquals(in.get(1).id(), in.get(0).family().spouse());
				for (Resident child : in.subList(2, in.size())) {
					assertTrue(child.family().parents().contains(in.get(0).id()) && child.identity().age() < in.get(1).identity().age());
				}
			}
			assertEquals(in.stream().map(Resident::fullName).toList(), Traslochi.arrivals(CENSUS, day).stream().map(Resident::fullName).toList(), "the same on the same day");
			assertEquals(in.stream().map(Resident::id).toList(), Traslochi.arrivals(CENSUS, day).stream().map(Resident::id).toList());
		}
		System.out.println("families " + families + ", from abroad " + abroad);
		assertTrue(families > 0 && abroad > 0);
	}

	@Test
	void aYoungOneLeaves() {
		Set<UUID> roles = new HashSet<>(CENSUS.roles().values());
		for (long day = 13; day < 13 + 30 * 24; day += 14) {
			Resident r = Traslochi.leaver(CENSUS, day, Set.of());
			assertNotNull(r);
			int age = r.identity().age();
			assertTrue(age >= 19 && age <= 34 && r.faction.isEmpty() && r.family().spouse() == null && r.family().children().isEmpty() && !roles.contains(r.id()), r.fullName());
			assertTrue(Traslochi.leaver(CENSUS, day, Set.of(r.id())) != r, "who is kept stays");
			int why = Traslochi.reason(day);
			assertTrue(Traslochi.REASONS.get(why).contains(Traslochi.city(day, why)));
		}
	}

	/** Two arrivals and two departures a cycle, and none on a feast: the first one used to come on Easter morning, the last one left on New Year's Eve (phase 33). */
	@Test
	void nobodyMovesOnAFeast() {
		int in = 0, out = 0;
		for (long day = 28; day < 56; day++) {
			boolean moves = Traslochi.arrivalDay(day) || Traslochi.departureDay(day);
			in += Traslochi.arrivalDay(day) ? 1 : 0;
			out += Traslochi.departureDay(day) ? 1 : 0;
			assertTrue(!moves || !it.trapanimafia.core.CityCalendar.holiday(day) && !it.trapanimafia.core.CityCalendar.solemn(day) && it.trapanimafia.core.SanSilvestro.di(day) == it.trapanimafia.core.SanSilvestro.Fase.NIENTE, "day " + day);
		}
		assertEquals(2, in);
		assertEquals(2, out);
	}

	@Test
	void theVanParksOnTheSideOfTheDoor() {
		int checked = 0;
		for (int k = 0; k < CENSUS.size() && checked < 60; k += 41) {
			Resident r = CENSUS.residents().get(k);
			CityLocator.StreetHit hit = CityLocator.nearestStreet(CityRepository.get(), r.home().doorX(), r.home().doorZ(), 30);
			if (hit == null) {
				continue;
			}
			Traslochi.Parking p = Traslochi.park(hit.road(), r.home().doorX(), r.home().doorZ());
			assertNotNull(p);
			checked++;
			// the door is on the right of the heading (the right of who faces +z is -x)
			double tx = r.home().doorX() + 0.5 - p.x(), tz = r.home().doorZ() + 0.5 - p.z();
			assertTrue(-p.hz() * tx + p.hx() * tz >= -0.5, "door on the right");
			assertTrue(Math.hypot(tx, tz) < hit.distance() + 6, "near the door");
			assertEquals(1, Math.hypot(p.hx(), p.hz()), 1e-6);
			// the yaw faces the heading
			double yaw = Math.toRadians(p.yaw());
			assertEquals(p.hx(), -Math.sin(yaw), 1e-6);
			assertEquals(p.hz(), Math.cos(yaw), 1e-6);
			double[] near = Traslochi.along(hit.road(), p.x(), p.z(), p.hx(), p.hz(), 0.01), away = Traslochi.along(hit.road(), p.x(), p.z(), p.hx(), p.hz(), 30);
			assertTrue(Math.hypot(near[0] - p.x(), near[1] - p.z()) < 0.5, "it starts where it was parked");
			assertTrue(Math.hypot(away[0] - p.x(), away[1] - p.z()) > 8, "it goes away: " + hit.name());
		}
		assertTrue(checked > 20, "doors with a street: " + checked);
	}
}
