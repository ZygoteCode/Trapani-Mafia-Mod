package it.trapanimafia.events.chiesa;

import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.List;

/** What one sees of the work of a parish (phase 23 [CC-15, CC-16]): the table with the parcels on Tuesdays and Fridays, who stands there, and the shops that give what is left. Pure. */
public final class Banco {
	private Banco() {
	}

	/** The shops that give what they have not sold: bakeries, pastry shops, trattorias near the parish; one in four does not. */
	static List<Giro.Tappa> tappe(Chiesa c, long day) {
		List<Giro.Tappa> out = new ArrayList<>();
		CityRepository.Loaded data = CityRepository.ready(c.x(), c.z());
		if (data == null) {
			return out;
		}
		for (Poi p : Luoghi.vicini(data, c.x(), c.z(), 900, k -> k == PoiKind.BAKERY || k == PoiKind.PASTRY || k == PoiKind.RESTAURANT || k == PoiKind.FAST_FOOD || k == PoiKind.GREENGROCER)) {
			if (out.size() < Giro.TAPPE && Math.floorMod(CityHash.mix(p.osmRef() ^ c.ref()), 4L) != 0 && !it.trapanimafia.world.guide.Bottega.chiusa(p.kind(), p.osmRef(), day)) {
				int[] door = it.trapanimafia.world.guide.Guida.door(data, p);
				String name = data.data().string(p.name());
				out.add(new Giro.Tappa(name == null || name.isEmpty() ? "?" : name, door[0], door[1]));
			}
		}
		return out;
	}

	/** Whether a parish gives out its parcels where one sees it: one in two; the others take them to the homes. */
	public static boolean tavolo(Chiesa c) {
		return c.comunita() == Comunita.PARROCCHIA && Math.floorMod(CityHash.mix(c.ref() * 13), 2L) == 0;
	}

	/** Where somebody stands: 0 and 1 behind the table, the others in a line beside it, not too near one another. Null for whoever has nothing to do with it. */
	public static int[] posto(Chiesa c, int k) {
		int way = c.verso(), dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 2 ? 1 : way == 0 ? -1 : 0, side = Math.floorMod(c.ref(), 2L) == 0 ? 1 : -1;
		int along = k < 2 ? 5 + k * 2 : 6, out = k < 2 ? 0 : 2 + (k - 2) * 2;
		return new int[] {c.sagrato()[0] + dx * out + dz * side * along, c.sagrato()[1] + dz * out + dx * side * along};
	}

	public static Programme.Duty duty(Resident r, long day, double hour) {
		if (!Dispensa.distribuisce(day) || hour < Dispensa.DALLE - 0.3 || hour >= Dispensa.ALLE || r.identity().age() < 25) {
			return null;
		}
		Chiesa c = Parrocchie.di(r.habits().churchX(), r.habits().churchZ());
		if (!tavolo(c)) {
			return null;
		}
		long h = Math.floorMod(CityHash.mix(r.id().getMostSignificantBits() ^ c.ref()), 1_000L);
		if (r.identity().age() >= 55 && r.profession().schedule() == it.trapanimafia.residents.model.Profession.Schedule.RETIRED && h < 24) {
			int[] at = posto(c, (int) (h % 2));
			return new Programme.Duty(Activity.CHURCH, at[0], at[1]);
		}
		if (h >= 960 && r.identity().age() < 75) { // for a while, and then somebody else
			int slot = (int) (h % 5);
			if ((int) ((hour - Dispensa.DALLE) * 4) % 5 >= slot && (int) ((hour - Dispensa.DALLE) * 4) % 5 < slot + 3) {
				int[] at = posto(c, 2 + slot);
				return new Programme.Duty(Activity.CHURCH, at[0], at[1]);
			}
		}
		return null;
	}

	public static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		if (!Dispensa.distribuisce(day)) {
			return List.of();
		}
		CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (data == null) {
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k : data.index().pois(x0, z0, x0 + side - 1, z0 + side - 1)) {
			Poi p = data.data().pois().get(k);
			Chiesa c = p.kind() == PoiKind.PLACE_OF_WORSHIP ? Parrocchie.di(data, p) : null;
			if (c != null && tavolo(c)) {
				out.add(banco(c));
			}
		}
		return out;
	}

	/** The table with the parcels. */
	public static SetUps.SetUp banco(Chiesa c) {
		int way = c.verso(), dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 2 ? 1 : way == 0 ? -1 : 0, side = Math.floorMod(c.ref(), 2L) == 0 ? 1 : -1;
		return SetUps.SetUp.loose(SetUps.FAR + "pacchi/" + c.ref(), c.sagrato()[0], c.sagrato()[1], Dispensa.DALLE - 0.5, Dispensa.ALLE + 0.2, () -> {
			Pieces p = new Pieces();
			for (int k = 0; k < 4; k++) {
				int along = 4 + k, x = c.sagrato()[0] + dx + dz * side * along, z = c.sagrato()[1] + dz + dx * side * along, y = CityTerrain.streetY(x, z) + 1;
				p.add("tavolo_bianco", x, y, z, way);
				if (k != 2) {
					p.add("pacco_viveri", x, y + 1, z, k == 1 ? way + 1 & 3 : way);
				}
			}
			int x = c.sagrato()[0] + dz * side * 8, z = c.sagrato()[1] + dx * side * 8;
			p.add("pacco_viveri", x, CityTerrain.streetY(x, z) + 1, z, way);
			return p.blocks();
		});
	}
}
