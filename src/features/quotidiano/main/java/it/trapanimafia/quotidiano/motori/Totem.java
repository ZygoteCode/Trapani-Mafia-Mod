package it.trapanimafia.quotidiano.motori;

import it.trapanimafia.arredi.ScrittaEntity;
import it.trapanimafia.vehicles.Carburante;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.ATerra;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The sign with the two prices, before a filling station (phase 32 [AD-17]): what it costs today by oneself and served, in figures one reads from the street and does not like. Server thread, but for the figures. */
final class Totem {
	/** Where each stands: {x, y, z, way}; empty where there is no room. */
	private static final Map<Long, int[]> POSTI = new HashMap<>();
	private static final int LONTANO = 9;

	private Totem() {
	}

	static void clear() {
		POSTI.clear();
	}

	/** The two lines of a day. Pure. */
	static List<String> prezzi(long day) {
		double alone = Carburante.price(day) / 100.0;
		return List.of(String.format(Locale.ITALY, "SELF %.2f", alone), String.format(Locale.ITALY, "SERV %.2f", alone + Carburante.SERVITO / 100.0));
	}

	/** Every now and then, for a station somebody is near to. */
	static void tieni(ServerLevel city, long ref, List<BlockPos> pumps, long day) {
		if (pumps.isEmpty()) {
			return;
		}
		int[] at = POSTI.computeIfAbsent(ref, k -> cerca(city, pumps));
		if (at == null || at.length == 0) {
			return;
		}
		String id = "totem_prezzi/" + ref;
		if (!SetUps.up(id)) {
			SetUps.add(new SetUps.SetUp(id, at[0], at[2], 0, 24, () -> new Pieces().add("totem_prezzi", at[0], at[1], at[2], at[3]).blocks()));
			return;
		}
		List<String> now = prezzi(day);
		for (int up = 0; up < 3; up++) {
			if (city.getBlockEntity(new BlockPos(at[0], at[1] + up, at[2])) instanceof ScrittaEntity words && !words.lines().equals(now)) {
				words.write(now, 0, "");
			}
		}
	}

	/** The free cell nearest to the street, not on it, not in the way of who comes to a pump. */
	private static int[] cerca(ServerLevel city, List<BlockPos> pumps) {
		BlockPos first = pumps.getFirst();
		CityRepository.Loaded l = CityRepository.ready(first.getX(), first.getZ());
		if (l == null) {
			return null; // the map of that place is not read yet: one looks again
		}
		int[] best = new int[0];
		double least = 1e9;
		for (int dx = -LONTANO; dx <= LONTANO; dx++) {
			for (int dz = -LONTANO; dz <= LONTANO; dz++) {
				int x = first.getX() + dx, z = first.getZ() + dz;
				if (pumps.stream().anyMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < 4.2)) {
					continue;
				}
				BlockPos cell = ATerra.cella(city, x, z);
				if (cell == null || !city.getBlockState(cell.above(2)).isAir() || !city.canSeeSky(cell)) {
					continue;
				}
				CityLocator.StreetHit hit = CityLocator.nearestStreet(l, x + 0.5, z + 0.5, 40);
				if (hit == null || hit.distance() < 4.4 || hit.distance() >= least) {
					continue;
				}
				double ux = hit.x() - x, uz = hit.z() - z;
				least = hit.distance();
				best = new int[] {x, cell.getY(), z, Math.abs(ux) > Math.abs(uz) ? ux > 0 ? 1 : 3 : uz > 0 ? 2 : 0}; // it looks at who goes by
			}
		}
		return best;
	}
}
