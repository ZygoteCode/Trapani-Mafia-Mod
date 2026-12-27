package it.trapanimafia.silvestro;

import it.trapanimafia.armi.Largo;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Bottega.Giorno;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;

import java.util.ArrayList;
import java.util.List;

/**
 * What stands on the pavements in the last days of the year (phase 31 [CB-4, CB-6, CB-14]): the notice of the mayor by the door of the town hall, the stands of what sparkles before the shops that have some, the boards of who shuts at two and
 * goes home to cook. Server thread.
 */
final class Esposti {
	private static final String FAR = SetUps.FAR + "botti/";
	/** How far from the middle of a town its town hall may be. */
	private static final int MUNICIPIO = 900;

	private Esposti() {
	}

	static void register() {
		Usi.on((p, level, pos, state) -> {
			Pagine.mostra(p, Libretto.LIBRO + ":ordinanza");
			return true;
		}, "avviso_botti");
		SetUps.register(Esposti::intorno);
	}

	/** Whether a town has its notice up on a day. Pure. */
	static boolean avviso(String town, long day) {
		return SanSilvestro.feste(day) && Ordinanza.regola(town, day) != Ordinanza.Regola.NESSUNA;
	}

	static List<SetUp> intorno(long day, int x0, int z0, int side) {
		if (!SanSilvestro.feste(day)) {
			return List.of();
		}
		List<SetUp> out = new ArrayList<>();
		for (Comuni.Profilo town : Comuni.all()) {
			int[] middle = avviso(town.id(), day) ? Piazze.centro(town.id()) : null;
			if (middle == null || middle[0] < x0 - MUNICIPIO || middle[0] >= x0 + side + MUNICIPIO || middle[1] < z0 - MUNICIPIO || middle[1] >= z0 + side + MUNICIPIO) {
				continue;
			}
			CityRepository.Loaded l = CityRepository.ready(middle[0], middle[1]);
			if (l == null) {
				return null;
			}
			int[] at = Luoghi.vicini(l, middle[0], middle[1], MUNICIPIO, k -> k == PoiKind.TOWNHALL).stream().findFirst().map(p -> accanto(Largo.soglia(l, p), -3)).orElse(new int[] {middle[0] - 2, middle[1], 2});
			if (dentro(at, x0, z0, side)) {
				out.add(pezzo(FAR + "avviso/" + town.id(), "avviso_botti", at, 0, 24, 9));
			}
		}
		if (!SanSilvestro.stagione(day)) {
			return out;
		}
		CityRepository.Loaded l = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (l == null) {
			return CityRepository.at(x0 + side / 2, z0 + side / 2) == null ? out : null;
		}
		boolean last = SanSilvestro.di(day) == Fase.SILVESTRO;
		for (int k : l.index().pois(x0 - 40, z0 - 40, x0 + side + 40, z0 + side + 40)) {
			Poi p = l.data().pois().get(k);
			boolean lights = p.kind() == PoiKind.SUPERMARKET || p.kind() == PoiKind.TOBACCO || p.kind() == PoiKind.BOOKS || p.kind() == PoiKind.NEWSAGENT;
			boolean early = last && !lights && chiudePresto(p.kind()) && Math.floorMod(CityHash.mix(p.osmRef() * 31), 100L) < 55;
			if (!lights && !early) {
				continue;
			}
			Giorno hours = it.trapanimafia.world.guide.Bottega.di(p.kind(), p.osmRef(), day);
			if (hours.ore() == null || hours.ore().length < 2) {
				continue;
			}
			int[] at = accanto(Largo.soglia(l, p), Math.floorMod(p.osmRef(), 2L) == 0 ? 2 : -2);
			if (dentro(at, x0, z0, side)) {
				out.add(pezzo(FAR + (lights ? "luci/" : "orario/") + p.osmRef(), lights ? "espositore_luci" : "cartello_orario", at, hours.ore()[0], hours.ore()[hours.ore().length - 1], 2));
			}
		}
		for (Bottega.Una b : Bottega.TUTTE) {
			int[] door = Math.abs(b.x() - x0 - side / 2) < side + 130 && Math.abs(b.z() - z0 - side / 2) < side + 130 ? Bottega.fuori(b) : null;
			double[] h = it.trapanimafia.world.live.LotLife.oreFesta(day);
			if (door != null && h.length > 1) {
				int[] one = accanto(door, -2);
				if (dentro(one, x0, z0, side)) {
					out.add(pezzo(FAR + "festa/" + b.id(), "espositore_luci", one, h[0], h[h.length - 1], 3));
				}
			}
		}
		return out;
	}

	/** Who shuts at two on the last day, and says so on a board. */
	private static boolean chiudePresto(PoiKind k) {
		return switch (k) {
			case BAKERY, FISHMONGER, GREENGROCER, BUTCHER, DELI, CONVENIENCE, HAIRDRESSER, CLOTHES, FLORIST, WINE -> true;
			default -> false;
		};
	}

	/** Some steps along the wall from a door: x, z and the way it looks. */
	static int[] accanto(int[] door, int steps) {
		int dx = door[2] == 1 ? 1 : door[2] == 3 ? -1 : 0, dz = door[2] == 2 ? 1 : door[2] == 0 ? -1 : 0;
		return new int[] {door[0] + dz * steps, door[1] - dx * steps, door[2]};
	}

	private static boolean dentro(int[] at, int x0, int z0, int side) {
		return at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side;
	}

	private static SetUp pezzo(String id, String piece, int[] at, double from, double to, int reach) {
		return new SetUp(id, at[0], at[1], from, Math.min(24, to), () -> new Pieces().add(piece, at[0], CityTerrain.standY(at[0], at[1]), at[1], at[2]).blocks()).vicino(reach);
	}

	/** Whether the town keeps it to the letter tonight. */
	static boolean tranquilla() {
		return TrapaniConfig.get().newYear.quietNight || TrapaniConfig.get().gameplay.schoolMode;
	}
}
