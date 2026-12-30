package it.trapanimafia.residents.gen;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The police forces at their own stations and the maresciallo in the census, in a new world and in one saved by an older version. */
class RuoliTest {
	private static final long[] SEEDS = {42, 7, -3_141_592_653L};
	private static final Set<Long> STATIONS = CityRepository.get().data().pois().stream().filter(p -> p.kind() == PoiKind.POLICE).map(Poi::osmRef).collect(Collectors.toSet());

	private static Census census(long seed) {
		return CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), seed, 2000);
	}

	private static void right(Census c) {
		assertEquals(Census.VERSION, c.version());
		int officers = 0;
		for (Resident r : c.residents()) {
			// the Finanza is at the ferries too, where there is no station
			if (r.profession().lawEnforcement() && STATIONS.contains(r.work().poiRef())) {
				assertEquals(Profession.corps(r.work().placeName()), r.profession(), r.fullName() + " at " + r.work().placeName());
			}
			officers += r.profession() == Profession.VIGILE ? 1 : 0;
			assertTrue(r.profession().suits(r.identity().female(), r.identity().age()), r.fullName() + ", " + r.identity().age() + ", " + r.profession());
		}
		assertTrue(officers >= 5, officers + " officers of the Polizia Municipale");
		Resident chief = c.role(Ruoli.MARESCIALLO);
		assertNotNull(chief);
		assertEquals("Calogero Lo Cascio", chief.displayName());
		assertEquals(Profession.CARABINIERE, chief.profession());
		assertTrue(chief.work().placeName().contains("Compagnia Carabinieri"), chief.work().placeName());
		assertTrue(chief.identity().age() >= 46 && chief.identity().age() <= 60);
		assertSame(chief, c.get(chief.id()));
	}

	/** Nobody was a nurse or a butcher, and only the game said it: every trade of the city has somebody, but for those of the country and who is passing through. */
	@Test
	void everyTradeHasSomebody() {
		List<String> none = new ArrayList<>();
		for (long seed : new long[] {42, 7, -3_141_592_653L, 1, 2, 3, 2026, 99_991}) {
			java.util.EnumMap<Profession, Integer> many = new java.util.EnumMap<>(Profession.class);
			census(seed).residents().forEach(r -> many.merge(r.profession(), 1, Integer::sum));
			System.out.println("mestieri " + many);
			for (Profession p : Profession.values()) {
				if (p != Profession.CONTADINO && p != Profession.TURISTA && many.getOrDefault(p, 0) == 0) {
					none.add(p + " in " + seed);
				}
			}
			assertTrue(many.getOrDefault(Profession.INFERMIERE, 0) >= 8 && many.getOrDefault(Profession.MACELLAIO, 0) >= 2, many.toString());
		}
		assertEquals(List.of(), none, "trades with nobody");
	}

	@Test
	void everyForceIsAtItsOwnStation() {
		for (long seed : SEEDS) {
			right(census(seed));
		}
		assertEquals(Profession.POLIZIOTTO, Profession.corps("Questura di Trapani"));
		assertEquals(Profession.GUARDIA_COSTIERA, Profession.corps("Capitaneria di Porto di Trapani"));
		assertEquals(Profession.FINANZIERE, Profession.corps("Comando Provinciale Guardia di Finanza"));
		assertEquals(Profession.POLIZIOTTO, Profession.corps(null));
	}

	@Test
	void anOldWorldIsPutRightOnce() {
		CityData data = CityRepository.get().data();
		List<Resident> old = new ArrayList<>(census(42).residents());
		// as the first version gave the jobs: half and half, whatever the station
		int k = 0;
		for (int i = 0; i < old.size(); i++) {
			Resident r = old.get(i);
			if (STATIONS.contains(r.work().poiRef())) {
				Resident.Work w = r.work();
				r.setWork(new Resident.Work((k++ % 2 == 0 ? Profession.POLIZIOTTO : Profession.CARABINIERE).name(), w.x(), w.z(), w.poiRef(), w.placeName()));
			}
		}
		Census saved = new Census(1, 42, data.osmTimestamp(), old);
		Census settled = Ruoli.settle(saved, data);
		right(settled);
		assertEquals(old.size(), settled.size());
		assertSame(settled, Ruoli.settle(settled, data));
		// it comes back from the disk with who is who
		Census read = Census.CODEC.parse(JsonOps.INSTANCE, Census.CODEC.encodeStart(JsonOps.INSTANCE, settled).getOrThrow()).getOrThrow();
		assertEquals(settled.role(Ruoli.MARESCIALLO).id(), read.role(Ruoli.MARESCIALLO).id());
		assertSame(read, Ruoli.settle(read, data));
	}
}
