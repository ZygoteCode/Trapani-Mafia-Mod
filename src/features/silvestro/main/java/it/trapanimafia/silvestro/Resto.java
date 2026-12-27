package it.trapanimafia.silvestro;

import it.trapanimafia.silvestro.Ordinanza.Regola;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.OpenGround.Where;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;

import java.util.ArrayList;
import java.util.List;

/**
 * What is left on the ground on the morning of the first of January (phase 31 [CB-34]): paper, tubes, a box, a bottle. Pure on the map.
 *
 * @param quale which of the four pictures; {@code da} from which hour of that day, {@code fino} until which
 */
record Resto(String id, int x, int z, int quale, int way, double da, double fino) {
	static final int QUALI = 4;
	/** From when the streets are swept; by when the middle of a town is clean. */
	static final double SPAZZANO = 6.5, PULITO = 10;
	/** So many in one place at most. */
	static final int TETTO = 90;

	/** How many there are on so many blocks of street: less where the mayor has forbidden what bangs, few where the town chose a quiet night, more where whoever plays has let off a lot. */
	static int quanti(double length, Regola rule, boolean quiet, int lit) {
		double each = quiet ? 2.5 : rule == Regola.NESSUNA ? 9 : 6;
		return (int) Math.min(TETTO, Math.round(length / 100 * each) + Math.min(24, lit / 5));
	}

	SetUp pezzo() {
		return new SetUp(id, x, z, da, fino, () -> new Pieces().add("resti_botti_" + (quale + 1), x, CityTerrain.standY(x, z), z, way).blocks());
	}

	/** One near a point, where there is room; null where there is none. {@code when} from 0 to 1: how late in the morning it is swept up. */
	static Resto vicino(CityData data, CityIndex index, String id, double x, double z, double wide, long seed, double when, Where where) {
		for (int k = 0; k < 9; k++) {
			long h = CityHash.mix(seed * 131 + k);
			double a = Math.floorMod(h, 360L) * Math.PI / 180, r = wide * (0.35 + 0.65 * Math.floorMod(h >>> 9, 100L) / 100.0);
			int px = (int) Math.floor(x + Math.cos(a) * r), pz = (int) Math.floor(z + Math.sin(a) * r);
			if (OpenGround.free(data, index, px, pz, where)) {
				return new Resto(id, px, pz, (int) Math.floorMod(h >>> 17, (long) QUALI), (int) Math.floorMod(h >>> 23, 4L), 0.3 + Math.floorMod(h >>> 29, 100L) / 100.0 * 1.4, SPAZZANO + (PULITO - SPAZZANO) * Math.clamp(when, 0.06, 1));
			}
		}
		return null;
	}

	/** Round a square, or on the beach: {@code where} says which ground will do. */
	static List<Resto> intorno(CityData data, CityIndex index, String name, double x, double z, double wide, int many, long seed, Where where) {
		List<Resto> out = new ArrayList<>();
		for (int k = 0; k < many; k++) {
			Resto one = vicino(data, index, SetUps.FAR + "resti/" + name + "/" + k, x, z, wide, seed * 97 + k * 7_919L, 0.25 + 0.75 * k / many, where);
			if (one != null && out.stream().noneMatch(o -> o.x == one.x && o.z == one.z)) {
				out.add(one);
			}
		}
		return List.copyOf(out);
	}
}
