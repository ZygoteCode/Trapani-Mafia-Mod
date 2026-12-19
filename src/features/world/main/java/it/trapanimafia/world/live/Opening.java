package it.trapanimafia.world.live;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * The opening of an exhibition at the Museo Pepoli (NC-19): a red carpet before the door, and from half past five those who have come
 * for it, who talk more than they look.
 */
public final class Opening {
	public static final double FROM = 17, STARTS = 17.5, ENDS = 20.5;
	private static final int LONG = 7;
	/** The forecourt between the old convent, where the museum is, and Via Conte Agostino Pepoli. */
	private static final int FORECOURT_X = 2530, FORECOURT_Z = -97;
	private static final java.util.function.Supplier<BlockState> CARPET = () -> BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("red_carpet")).defaultBlockState();

	/** Where the door is and the side it opens on; the carpet runs away from it. */
	private record Site(CityData data, int x, int z, int way) {
	}

	private static volatile Site site;

	private Opening() {
	}

	public static void register() {
		SetUps.register(Opening::setUps);
		Premises.open(Opening::at);
	}

	private static Site site() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		Site s = site;
		if (s == null || s.data != city.data()) {
			site = s = find(city.data(), city.index(), FORECOURT_X, FORECOURT_Z);
		}
		return s.x == Integer.MIN_VALUE ? null : s;
	}

	/** The nearest place by the museum with room for a carpet that begins at a wall. */
	private static Site find(CityData data, CityIndex index, int x, int z) {
		for (int r = 0; r < 40; r++) {
			for (int dz = -r; dz <= r; dz++) {
				for (int dx = -r; dx <= r; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					for (int way = 0; way < 4; way++) {
						int wx = x + dx, wz = z + dz;
						if (CityTerrain.built(data, index, wx - Fair.dx(way), wz - Fair.dz(way)) && OpenGround.level(data, index, Math.min(wx, wx + Fair.dx(way) * LONG) - Math.abs(Fair.dz(way)) * 2,
								Math.min(wz, wz + Fair.dz(way) * LONG) - Math.abs(Fair.dx(way)) * 2, Math.max(wx, wx + Fair.dx(way) * LONG) + Math.abs(Fair.dz(way)) * 2,
								Math.max(wz, wz + Fair.dz(way) * LONG) + Math.abs(Fair.dx(way)) * 2, OpenGround.Where.ANYWHERE) != Integer.MIN_VALUE) {
							return new Site(data, wx, wz, way);
						}
					}
				}
			}
		}
		return new Site(data, Integer.MIN_VALUE, 0, 0);
	}

	/** The column in the middle of the carpet, {x, z}; null when there is no room for one. */
	public static int[] place() {
		Site s = site();
		return s == null ? null : new int[] {s.x + Fair.dx(s.way) * 4, s.z + Fair.dz(s.way) * 4};
	}

	private static List<SetUps.SetUp> setUps(long day) {
		Site s = DailyEvents.of(day) == DailyEvents.Event.MOSTRA ? site() : null;
		if (s == null) {
			return List.of();
		}
		int r = Fair.right(s.way), y = CityTerrain.streetY(s.x, s.z) + 1;
		return List.of(new SetUps.SetUp("mostra/tappeto", s.x, s.z, FROM, ENDS + 1, () -> {
			Pieces p = new Pieces();
			for (int a = 0; a < LONG; a++) {
				for (int k = 0; k < 2; k++) {
					p.add(CARPET.get(), s.x + Fair.dx(s.way) * a + Fair.dx(r) * k, y, s.z + Fair.dz(s.way) * a + Fair.dz(r) * k);
				}
			}
			for (int side : new int[] {-1, 2}) {
				p.add("vaso_gerani", s.x + Fair.dx(r) * side, y, s.z + Fair.dz(r) * side, s.way);
			}
			return p.blocks();
		}));
	}

	private static Premises.Place at(int x, int z) {
		int[] middle = place();
		if (middle == null || x != middle[0] || z != middle[1]) {
			return null;
		}
		Site s = site();
		List<Spot> guests = new ArrayList<>();
		int r = Fair.right(s.way);
		for (int a = 1; a < LONG + 1; a += 2) {
			for (int side : new int[] {-2, 3}) {
				int gx = s.x + Fair.dx(s.way) * a + Fair.dx(r) * side, gz = s.z + Fair.dz(s.way) * a + Fair.dz(r) * side;
				guests.add(new Spot(gx, CityTerrain.streetY(gx, gz) + 1, gz, side < 0 ? r : r + 2 & 3, false));
			}
		}
		return new Premises.Place(0, List.of(), guests);
	}
}
