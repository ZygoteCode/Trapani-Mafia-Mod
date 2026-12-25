package it.trapanimafia.world.guide;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.Fronts.Front;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.monument.Monument;
import it.trapanimafia.world.live.LotLife;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The houses as one sees them from the street: the front with the door, column by column, with where something can hang and stand (phase 20 [PV-16, PV-17]). Read from the
 * plans the generator builds from, never from the world. Any thread.
 */
public final class Facciate {
	/** One column of a front: the cell of the wall and the one before it; whether the wall is plain there, and whether nothing stands out of it. */
	public record Colonna(int muroX, int muroZ, int x, int z, boolean muro, boolean libera) {
	}

	/**
	 * A house by its front on the street.
	 *
	 * @param intera  whether it is of one family
	 * @param bottega whether there is a shop nobody knows of; {@code luogo} the place of the map it is, or null
	 * @param porta   the column of the door, {@code anta} whether it is of one leaf; {@code verso} which way it looks (0 north, 1 east, 2 south, 3 west)
	 * @param livello the level of the ground floor, {@code alto} how high the front goes over it; {@code metri} the square metres of the house, all its floors
	 * @param vetrina whether behind the rolling shutter there is a shop window, not a garage; {@code nata} whether the town was built with that shutter going up in the morning
	 * @param saracinesche the rolling shutters three columns wide that hide a wall: where a piece three blocks wide has its first one, {x, z}
	 */
	public record Fronte(String paese, int edificio, int lotto, String id, long seme, boolean intera, boolean bottega, Poi luogo, List<Colonna> colonne, int porta, boolean anta, int verso, int livello, int alto, int metri, String via, boolean vetrina, boolean nata, List<int[]> saracinesche) {
		public Colonna ingresso() {
			return colonne.get(porta);
		}

		/** One step out of the front. */
		public int dx() {
			return verso == 1 ? 1 : verso == 3 ? -1 : 0;
		}

		public int dz() {
			return verso == 2 ? 1 : verso == 0 ? -1 : 0;
		}

		/** Where one stands before the shop: a step out of the middle of its shutter, or of the door where there is none. */
		public int[] davanti() {
			if (saracinesche.isEmpty()) {
				return new int[] {ingresso().x() + dx(), ingresso().z() + dz()};
			}
			int[] at = saracinesche.getFirst();
			return new int[] {at[0] + dx() + (verso == 0 ? 1 : verso == 2 ? -1 : 0), at[1] + dz() + (verso == 1 ? 1 : verso == 3 ? -1 : 0)};
		}

		/** The columns beside the door where something can stand against the wall, from so many steps away, the nearest first. */
		public List<Colonna> vicine(int from) {
			List<Colonna> out = new ArrayList<>();
			int first = seme % 2 == 0 ? 1 : -1;
			for (int r = from; r <= from + 4; r++) {
				for (int way : new int[] {first, -first}) {
					int k = porta + r * way;
					if (k >= 0 && k < colonne.size() && colonne.get(k).muro() && colonne.get(k).libera()) {
						out.add(colonne.get(k));
					}
				}
			}
			return out;
		}

		/** Something against the wall beside the door, at the first place where there is room: {@code what} says its pieces for a column and the ground there. */
		public it.trapanimafia.world.live.SetUps.SetUp allestisce(String id, int from, java.util.function.BiFunction<Colonna, Integer, it.trapanimafia.world.live.Pieces> what) {
			List<Colonna> places = vicine(from);
			List<java.util.function.Supplier<Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>>> all = new ArrayList<>();
			places.forEach(c -> all.add(() -> what.apply(c, CityTerrain.streetY(c.x(), c.z()) + 1).blocks()));
			Colonna at = places.isEmpty() ? ingresso() : places.getFirst();
			return new it.trapanimafia.world.live.SetUps.SetUp(id, at.x(), at.z(), 0, 24, all.isEmpty() ? Map::of : all.getFirst(), all.size() < 2 ? List.of() : List.copyOf(all.subList(1, all.size())));
		}

		/** The column beside the door where a board can hang: on one side or on the other, the nearest; -1 where there is none. */
		public int accanto(int from) {
			int first = seme % 2 == 0 ? 1 : -1;
			for (int r = from; r <= from + 3; r++) {
				for (int way : new int[] {first, -first}) {
					int k = porta + r * way;
					if (k >= 0 && k < colonne.size() && colonne.get(k).muro() && colonne.get(k).libera()) {
						return k;
					}
				}
			}
			return -1;
		}
	}

	/** The town of a place, or null for those that are not looked at. */
	@FunctionalInterface
	public interface Dove {
		String paese(int x, int z);
	}

	private Facciate() {
	}

	/** The fronts with a door of the houses of a square that belong to a town. */
	public static List<Fronte> del(CityRepository.Loaded data, Dove where, int x0, int z0, int side) {
		List<Fronte> out = new ArrayList<>();
		for (int b : data.index().buildings(x0, z0, x0 + side, z0 + side)) {
			Building bd = data.data().buildings().get(b);
			for (int li = 0; li < bd.lots().size(); li++) {
				Lot l = bd.lots().get(li);
				if (l.doorX() == Integer.MIN_VALUE || l.doorX() < x0 || l.doorZ() < z0 || l.doorX() >= x0 + side || l.doorZ() >= z0 + side) {
					continue;
				}
				Fronte f = di(data, where, b, li);
				if (f != null) {
					out.add(f);
				}
			}
		}
		return List.copyOf(out);
	}

	/** Whether a building is a house, for who lives in it. */
	public static boolean abitata(CityRepository.Loaded data, int b) {
		Building bd = data.data().buildings().get(b);
		return Facades.grammar(bd.kind()) && !bd.lots().isEmpty() && Monument.ofBuilding(data.data(), b) == null && casa(bd.kind());
	}

	private static boolean casa(BuildingKind k) {
		return switch (k) {
			case GENERIC, RESIDENTIAL, APARTMENTS, HOUSE, TERRACE, COMMERCIAL, RETAIL -> true;
			default -> false;
		};
	}

	/** The front of a house of a town; null for what is no house, for one that is not looked at, for one without a door on the street. */
	public static Fronte di(CityRepository.Loaded data, Dove where, int b, int li) {
		Building bd = data.data().buildings().get(b);
		Lot l = bd.lots().get(li);
		if (l.doorX() == Integer.MIN_VALUE || !abitata(data, b)) {
			return null;
		}
		String town = where.paese(l.doorX(), l.doorZ());
		House house = town == null ? null : Houses.of(data.data(), data.index(), b);
		if (house == null) {
			return null;
		}
		Poi place = Houses.business(data.data(), data.index(), b, li);
		int level = CityTerrain.lotY(data.data(), data.index(), b, li);
		for (Map.Entry<Front, Facades.Sheet> e : house.lot(li).sheets().entrySet()) {
			Front f = e.getKey();
			Facades.Sheet s = e.getValue();
			if (f.door < 0 || f.yard) {
				continue;
			}
			List<Colonna> columns = new ArrayList<>();
			boolean shutter = false, window = false, born = false;
			// the number of the house and the names of the streets hang there too
			java.util.Set<Long> hung = new java.util.HashSet<>();
			house.hung(li).forEach(h -> hung.add(net.minecraft.core.BlockPos.asLong(h.x(), h.y(), h.z())));
			for (int c = 0; c < f.length(); c++) {
				int x = f.x(c) + f.side.dx, z = f.z(c) + f.side.dz, y = CityTerrain.streetY(x, z) + 1 - level;
				columns.add(new Colonna(f.x(c), f.z(c), x, z, piano(s, c, y) && piano(s, c, y + 1), (c == f.door || f.cuneo(c) == null) && vuoto(s, c, y) && vuoto(s, c, y + 1) && !hung.contains(net.minecraft.core.BlockPos.asLong(x, y, z)) && !hung.contains(net.minecraft.core.BlockPos.asLong(x, y + 1, z))));
				shutter |= y >= 1 && y < s.out[c].length && s.out[c][y] != null && s.out[c][y].contains("serranda");
				window |= y >= 1 && y <= s.top && s.wall[c][y] != null && s.wall[c][y].contains("vetrina_strada_");
				born |= y >= 1 && y < s.out[c].length && s.out[c][y] != null && s.out[c][y].contains("serranda[open=true");
			}
			String door = s.wall[f.door][1];
			int way = switch (f.side) {
				case NORTH -> 0;
				case EAST -> 1;
				case SOUTH -> 2;
				case WEST -> 3;
			};
			int levels = Math.max(1, bd.levels() + l.levelsDelta());
			int street = l.street() >= 0 ? l.street() : bd.street(), number = l.houseNumber() >= 0 ? l.houseNumber() : bd.houseNumber();
			String via = street < 0 ? "" : data.data().string(street), at = number < 0 ? "" : data.data().string(number);
			return new Fronte(town, b, li, bd.osmRef() + "/" + li, LotLife.seme(bd, li), LotLife.intera(bd, li), shutter && place == null, place, List.copyOf(columns), f.door,
					door != null && door.contains("porta_") && door.contains("half=lower"), way, level, s.top, (int) Math.round(bd.shape().areaSquareMetres() / bd.lots().size() * levels),
					((via == null ? "" : via) + (at == null || at.isEmpty() ? "" : " " + at)).trim(), window && shutter, born, saracinesche(s, f, way));
		}
		return null;
	}

	/** The shutters that are down on a wall, three columns one beside the other in a straight line. */
	private static List<int[]> saracinesche(Facades.Sheet s, Front f, int way) {
		List<int[]> out = new ArrayList<>();
		int run = 0;
		for (int c = 0; c < f.length(); c++) {
			String there = s.out[c].length > 1 ? s.out[c][1] : null;
			boolean down = there != null && there.contains("serranda[") && there.contains("open=false") && (s.wall[c][1] == null || !s.wall[c][1].contains("vetrina_strada_"))
					&& (run == 0 || Math.abs(f.x(c) - f.x(c - 1)) + Math.abs(f.z(c) - f.z(c - 1)) == 1 && (f.x(c) == f.x(c - 1)) == (way % 2 == 1));
			run = down ? run + 1 : 0;
			if (run == 3) {
				int a = c - 2, dx = f.side.dx, dz = f.side.dz;
				boolean first = way == 0 ? f.x(a) < f.x(c) : way == 1 ? f.z(a) < f.z(c) : way == 2 ? f.x(a) > f.x(c) : f.z(a) > f.z(c);
				out.add(new int[] {f.x(first ? a : c) + dx, f.z(first ? a : c) + dz});
				run = 0;
			}
		}
		return List.copyOf(out);
	}

	/** Whether the wall is only a wall there: no window, no door, no shop. */
	private static boolean piano(Facades.Sheet s, int c, int y) {
		if (y < 1 || y > s.top) {
			return y < 1; // the base of a house on a slope
		}
		String w = s.wall[c][y];
		return w == null || !w.contains("[") && !w.contains("porta") && !w.contains("finestra") && !w.contains("vetr");
	}

	private static boolean vuoto(Facades.Sheet s, int c, int y) {
		return y < 1 || y >= s.out[c].length || s.out[c][y] == null;
	}
}
