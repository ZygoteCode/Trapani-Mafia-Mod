package it.trapanimafia.world.live;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Cunei;

import java.util.ArrayList;
import java.util.List;

/**
 * The curtains of beads (phase 15): from June to September they hang before the doors of the low houses, in the lanes of the old town, in the hamlets and in the towns of the province; the flies stay out and
 * the air comes in. Always the same doors, one in five.
 */
public final class Perline {
	private static final int IN_CENTO = 20;

	private Perline() {
	}

	public static void register() {
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> {
			if (!stagione(day)) {
				return List.of();
			}
			CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
			return data == null ? null : di(data.data(), data.index(), x0, z0, side);
		});
	}

	/** Whether the curtains are out. */
	public static boolean stagione(long day) {
		int month = Tempo.mese(day);
		return month >= 6 && month <= 9;
	}

	/** Those of a square of the world. Pure. */
	public static List<SetUps.SetUp> di(CityData data, CityIndex index, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int b : index.buildings(x0, z0, x0 + side - 1, z0 + side - 1)) {
			Building house = data.buildings().get(b);
			if (house.kind().isReligious() || house.kind().isLowStructure() || house.epoch() != Epoch.MEDIEVAL && house.epoch() != Epoch.VILLAGE && house.epoch() != Epoch.COUNTRY) {
				continue; // the palaces have their great doors
			}
			for (int l = 0; l < house.lots().size(); l++) {
				Lot lot = house.lots().get(l);
				if (!lot.conPorta() || lot.doorX() < x0 || lot.doorZ() < z0 || lot.doorX() >= x0 + side || lot.doorZ() >= z0 + side || CityHash.at(lot.doorX(), lot.doorZ(), 0x9E11) % 100 >= IN_CENTO) {
					continue;
				}
				int[] at = CityTerrain.doorSide(data, index, lot.doorX(), lot.doorZ());
				if (at == null || Cunei.qui(data, index, at[0], at[1]) || CityTerrain.lotY(data, index, b, l) != CityTerrain.streetY(at[0], at[1])) {
					continue;
				}
				int dx = at[0] - lot.doorX(), dz = at[1] - lot.doorZ(), way = dz < 0 ? 0 : dx > 0 ? 1 : dz > 0 ? 2 : 3;
				out.add(new SetUps.SetUp(SetUps.FAR + "perline/" + at[0] + "," + at[1], at[0], at[1], 0, 24,
						() -> new Pieces().add("tenda_perline", at[0], CityTerrain.streetY(at[0], at[1]) + 1, at[1], way).blocks()));
			}
		}
		return out;
	}
}
