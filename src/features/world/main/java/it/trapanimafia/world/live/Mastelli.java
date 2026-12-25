package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.Houses;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The bins of the door-to-door collection (E-16): put out beside the doors in the evening, the one of the next morning, and taken in
 * when the lorry has gone by. The Comune of Trapani speaks of five containers; which comes on which day is our guess, until somebody
 * who lives there tells.
 */
public final class Mastelli {
	private static final double EVENING = 20.4, GONE = 6.2;

	private record Known(CityData data, List<int[]> doors) {
	}

	private static volatile Known known;

	private Mastelli() {
	}

	public static void register() {
		SetUps.register(Mastelli::setUps);
	}

	/** What is collected on the morning of a day, null for nothing: organic waste three times a week, the rest once, paper and glass by turns. */
	public static String collected(long day) {
		if (CityCalendar.holiday(day)) {
			return null;
		}
		return switch (CityCalendar.weekday(day)) {
			case 0, 3, 5 -> "marrone";
			case 1 -> "giallo";
			case 2 -> Math.floorMod(Math.floorDiv(day, 7L), 2L) == 0 ? "azzurro" : "verde";
			case 4 -> "grigio";
			default -> null;
		};
	}

	/** One door in five of those where people live: the others keep their bins in the hall. */
	private static List<int[]> doors(CityData data, CityIndex index) {
		Known k = known;
		if (k == null || k.data != data) {
			List<int[]> out = new ArrayList<>();
			for (int b = 0; b < data.buildings().size(); b++) {
				Building bd = data.buildings().get(b);
				if (!Facades.grammar(bd.kind()) || bd.kind() == BuildingKind.GARAGE || bd.kind() == BuildingKind.SHED || bd.kind() == BuildingKind.KIOSK || bd.kind() == BuildingKind.INDUSTRIAL) {
					continue;
				}
				for (int li = 0; li < bd.lots().size(); li++) {
					Lot l = bd.lots().get(li);
					if (l.doorX() != Integer.MIN_VALUE && Math.floorMod(CityHash.mix(l.doorX() * 6151L + l.doorZ()), 5) == 0 && bd.lotEpoch(li) != Epoch.COUNTRY && bd.lotEpoch(li) != Epoch.WORKS
							&& Houses.trade(data, index, b, li) == null) {
						out.add(new int[] {l.doorX(), l.doorZ()});
					}
				}
			}
			known = k = new Known(data, List.copyOf(out));
		}
		return k.doors;
	}

	private static List<SetUps.SetUp> setUps(long day) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		String morning = collected(day), tomorrow = collected(day + 1);
		for (int[] d : doors(city.data(), city.index())) {
			String id = "mastello/" + d[0] + "/" + d[1];
			if (morning != null && puts(d, day)) {
				out.add(new SetUps.SetUp(id + "/mattina", d[0], d[1], 0, GONE + own(d, day), () -> bin(city, d, morning, 0), altri(city, d, morning)));
			}
			if (tomorrow != null && puts(d, day + 1)) {
				out.add(new SetUps.SetUp(id + "/sera", d[0], d[1], EVENING + 2 * own(d, day), 24, () -> bin(city, d, tomorrow, 0), altri(city, d, tomorrow)));
			}
		}
		return out;
	}

	/** A part of an hour of each door. */
	private static double own(int[] door, long day) {
		return Math.floorMod(CityHash.mix(door[0] * 31L + door[1] * 17L + day), 100) / 100.0;
	}

	/** Whether that family has something to put out: the organic always, the others when they remember. */
	private static boolean puts(int[] door, long day) {
		return Math.floorMod(CityHash.mix(door[0] * 97L + door[1] * 13L + day * 7), 10) < ("marrone".equals(collected(day)) ? 9 : 7);
	}

	/** Where else it is put, where there is a rain pipe or a pole: on the other side of the door, or a step farther. */
	private static List<java.util.function.Supplier<Map<BlockPos, BlockState>>> altri(CityRepository.Loaded city, int[] door, String paint) {
		return List.of(() -> bin(city, door, paint, 1), () -> bin(city, door, paint, 2), () -> bin(city, door, paint, 3));
	}

	/** @param skip how many of the places that would do are passed over */
	private static Map<BlockPos, BlockState> bin(CityRepository.Loaded city, int[] door, String paint, int skip) {
		int[] out = CityTerrain.doorSide(city.data(), city.index(), door[0], door[1]);
		if (out == null) {
			return Map.of();
		}
		int dx = out[0] - door[0], dz = out[1] - door[1], level = CityTerrain.streetY(out[0], out[1]);
		int first = own(door, 0) < 0.5 ? 1 : -1;
		for (int n = 0; n < 4; n++) {
			int side = (n % 2 == 0 ? first : -first) * (1 + n / 2), x = out[0] + side * dz, z = out[1] + side * dx;
			if (it.trapanimafia.world.gen.Cunei.qui(city.data(), city.index(), x, z)) { // against the wall as it really runs
				x += dx;
				z += dz;
			}
			int road = StreetLevels.pick(city.data(), city.index(), x, z, true).road();
			if (OpenGround.free(city.data(), city.index(), x, z, OpenGround.Where.ANYWHERE) && CityTerrain.streetY(x, z) == level
					&& (road < 0 || !StreetLevels.carriageway(city.data().roads().get(road)) || StreetLevels.rank(city.data().roads().get(road).kind()) <= 5) && skip-- == 0) {
				return new Pieces().add("mastello_" + paint, x, level + 1, z, dz < 0 ? 0 : dx > 0 ? 1 : dz > 0 ? 2 : 3).blocks();
			}
		}
		return Map.of();
	}
}
