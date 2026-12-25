package it.trapanimafia.provincia.podere;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** What stands at the edge of a farm (phase 25 [IT-9]): the board, the gate, the shed, the crates of the harvest, the well or the rig that drills it, the sluice; the brambles where nobody goes. Pure but for the map. */
public final class Fondo {
	private Fondo() {
	}

	static String nome(Particella p, String what) {
		return SetUps.FAR + "podere/" + p.id() + "/" + what;
	}

	/** All of it, as it is; null while the map is not there. @param o the farm, or null when nobody has it */
	public static List<SetUps.SetUp> cose(Particella p, Podere o, long day) {
		CityRepository.Loaded data = CityRepository.ready(p.cx(), p.cz());
		if (data == null) {
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		boolean taken = o != null, mine = taken && !o.titolo.equals(Podere.VICINO);
		String board = taken ? "nome" : switch (p.come()) {
			case VENDITA -> "vendesi";
			case AFFITTO -> "affittasi";
			case BANDO -> "bando";
		};
		out.add(uno(data, p, "cartello_terra_" + board, 0, 9));
		if (p.come() == Particella.Come.BANDO && !taken) {
			for (int k = 0; k < 5; k++) {
				out.add(uno(data, p, "rovi", 1 + k, 12));
			}
			return out;
		}
		out.add(uno(data, p, "cancello_podere", 1, 9));
		if (!mine) {
			return out;
		}
		out.add(uno(data, p, "casotto_attrezzi", 2, 14));
		if (o.cassette > 0) {
			for (int k = 0; k < Math.min(4, 1 + o.cassette / 800); k++) {
				out.add(uno(data, p, "cassette_podere_" + p.coltura().id(), 3 + k, 12));
			}
		}
		if (p.coltura() == Coltura.OLIVO && o.attesi > 0) {
			out.add(uno(data, p, "telo_olive", 8, 16));
			out.add(uno(data, p, "scala_raccolta", 9, 16));
		}
		if (o.potate > 4 && o.attesi == 0) {
			out.add(uno(data, p, "fascine_potatura", 10, 14));
		}
		if (o.pozzo || o.pozzoScavo >= 0) {
			out.add(uno(data, p, o.pozzo ? "pozzo_podere" : "trivella_pozzo", 11, 14));
		}
		if (o.consorzio) {
			out.add(uno(data, p, "paratoia_consorzio", 12, 14));
		}
		if (o.erba > 85) {
			out.add(uno(data, p, "rovi", 13, 12));
		}
		if (o.cantina != null) {
			out.add(uno(data, p, "cantina_podere", 14, 26));
		}
		if (o.frantoio != null) {
			out.add(uno(data, p, "frantoio_podere", 15, 30));
		}
		if (o.minaccia.cenere(day)) {
			out.add(uno(data, p, "fascine_bruciate", 16, 14));
		}
		return out;
	}

	/** One piece at the first good place about the gate, always tried in the same order: outside the road, never on it. */
	private static SetUps.SetUp uno(CityRepository.Loaded data, Particella p, String piece, int n, int far) {
		CityLocator.StreetHit hit = CityLocator.nearestStreet(data, p.cx(), p.cz(), 70);
		double dx = hit == null ? 0 : hit.x() - p.cx(), dz = hit == null ? 1 : hit.z() - p.cz();
		int way = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		List<int[]> spots = new ArrayList<>();
		for (int x = -far; x <= far; x++) {
			for (int z = -far; z <= far; z++) {
				if (Math.hypot(x, z) <= far && (n < 2 || Math.hypot(x, z) >= 3.5)) { // nobody wants to climb over things to get in
					spots.add(new int[] {x, z});
				}
			}
		}
		// the net and the ladder are among the trees, some steps in from the gate
		double in = Math.hypot(p.x() - p.cx(), p.z() - p.cz());
		boolean among = n == 8 || n == 9;
		int ox = p.cx() + (among ? (int) Math.round((p.x() - p.cx()) * Math.min(1, 15 / in)) : 0), oz = p.cz() + (among ? (int) Math.round((p.z() - p.cz()) * Math.min(1, 15 / in)) : 0);
		// the board and the gate as near as they can be; the rest each at its own distance, so that they are not one on the other
		boolean crates = piece.startsWith("cassette");
		double want = n < 2 ? 0 : among ? 3 : crates ? 4.5 : 5 + n * 5 % 8;
		int side = crates ? 3 : n * 5 % 8;
		// the cellar and the mill are houses: beside the road rather than among the plants
		it.trapanimafia.world.city.Polygon2 field = piece.startsWith("cantina") || piece.startsWith("frantoio") ? p.bordi(data) : null;
		spots.sort(java.util.Comparator.comparingDouble(s -> (field != null && field.containsBlock(ox + s[0], oz + s[1]) ? 100 : 0) + Math.abs(Math.hypot(s[0], s[1]) - want) + 1.2 * Math.abs(Math.IEEEremainder(Math.atan2(s[1], s[0]) - side * Math.PI / 4, 2 * Math.PI)) * (n < 2 ? 0 : 1) + s[0] * 0.001 + s[1] * 0.0001));
		for (int[] s : spots) {
			int x = ox + s[0], z = oz + s[1];
			if (places.size() < 90 && libero(data, x, z)) {
				places.add(() -> new Pieces().add(piece, x, CityTerrain.groundY(x, z) + 1, z, way).blocks());
			}
		}
		if (places.isEmpty()) {
			if (far < 40) { // a slope, a wall, the road all round: farther on, rather than a field without its board
				return uno(data, p, piece, n, far * 2);
			}
			places.add(Map::of);
		}
		return new SetUps.SetUp(nome(p, piece + "/" + n), p.cx(), p.cz(), 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	/** A piece at the first good place round a point, looking at the road: what is put at the gate of a farm or of an orchard. Null while the map is not there. */
	public static SetUps.SetUp vicino(String id, String piece, int cx, int cz, double want, int far) {
		CityRepository.Loaded data = CityRepository.ready(cx, cz);
		if (data == null) {
			return null;
		}
		CityLocator.StreetHit hit = CityLocator.nearestStreet(data, cx, cz, 70);
		double dx = hit == null ? 0 : hit.x() - cx, dz = hit == null ? 1 : hit.z() - cz;
		int way = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
		List<int[]> spots = new ArrayList<>();
		for (int x = -far; x <= far; x++) {
			for (int z = -far; z <= far; z++) {
				double d = Math.hypot(x, z);
				if (d <= far && d >= 3 && libero(data, cx + x, cz + z)) {
					spots.add(new int[] {x, z});
				}
			}
		}
		// as far from the gate as it should be, and rather towards the road, where people pass
		double road = Math.max(1, Math.hypot(dx, dz));
		spots.sort(java.util.Comparator.comparingDouble(s -> Math.abs(Math.hypot(s[0], s[1]) - want) - 0.35 * (s[0] * dx + s[1] * dz) / road + s[0] * 0.001 + s[1] * 0.0001));
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int[] s : spots.subList(0, Math.min(90, spots.size()))) {
			int x = cx + s[0], z = cz + s[1];
			places.add(() -> new Pieces().add(piece, x, CityTerrain.groundY(x, z) + 1, z, way).blocks());
		}
		if (places.isEmpty()) {
			return far < 40 ? vicino(id, piece, cx, cz, want, far * 2) : null;
		}
		return new SetUps.SetUp(id, cx, cz, 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	private static boolean libero(CityRepository.Loaded data, int x, int z) {
		int y = CityTerrain.groundY(x, z);
		for (int a = -1; a <= 1; a++) {
			for (int b = -1; b <= 1; b++) {
				if (CityTerrain.groundY(x + a, z + b) != y || StreetLevels.pick(data.data(), data.index(), x + a, z + b, true).road() >= 0) {
					return false;
				}
			}
		}
		return CityTerrain.land(data, x, z) && !CityTerrain.built(data.data(), data.index(), x, z);
	}
}
