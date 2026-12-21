package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.Fronts.Front;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.monument.Monument;
import it.trapanimafia.world.live.LotLife;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The shut houses of the towns, as the street sees them (phase 20 [PV-16, PV-35]): the shutters closed by day and no light in the evening, the rolling shutter that does not go up any
 * more (LotLife); on some doors a board for sale, on the oldest the planks, at the foot of the wall the weeds, the letter-box full of leaflets; by the sea the shops that wait for Easter
 * and the houses that open in July. How many there are is told by who lives in each comune ({@link Demografia}); which ones, by their number: when a family leaves another
 * house of the town shuts, when somebody comes back one opens again. Nothing of this is written in the world for good.
 */
public final class CaseVuote implements LotLife.Vuoti {
	/** One column of a front on the street: the cell before the wall, and whether something can hang there and stand at its foot. */
	private record Colonna(int x, int z, boolean muro, boolean libera) {
	}

	/** A house by its front on the street: the column of its door, whether that is a door of one leaf, whether there is a shop nobody knows of, or a place of the map, which way it looks. */
	private record Fronte(String paese, String id, long seme, boolean intera, boolean bottega, Poi luogo, List<Colonna> colonne, int porta, boolean anta, int verso) {
	}

	/** How many squares of the world keep their fronts. */
	private static final int KEPT = 80;
	private static final String[] ERBE = {"erbacce_parietaria", "erbacce_gramigna", "erbacce_cappero"};
	private static final Map<Long, List<Fronte>> FRONTI = java.util.Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, List<Fronte>> eldest) {
			return size() > KEPT;
		}
	});
	private static final Set<Long> ASKED = ConcurrentHashMap.newKeySet();

	private final java.util.function.Supplier<StatoProvincia> stato;

	private CaseVuote(java.util.function.Supplier<StatoProvincia> stato) {
		this.stato = stato;
	}

	/** The shut houses of a province: for the previews and the tests. */
	public static LotLife.Vuoti di(StatoProvincia s) {
		return new CaseVuote(() -> s);
	}

	static void register() {
		LotLife.vuoti = new CaseVuote(() -> ProvinciaServer.seen);
		SetUps.register(CaseVuote::intorno);
	}

	// ------------------------------------------------------------------ which ones

	@Override
	public String paese(int x, int z) {
		return AcquaInPaese.paese(x, z);
	}

	@Override
	public boolean casa(String town, long seed, long day) {
		StatoProvincia s = stato.get();
		if (s == null) {
			return false;
		}
		Comuni.Profilo c = Comuni.of(town);
		int roll = sorte(seed), shut = (int) Demografia.di(s, town).case_;
		return roll < shut || roll < shut + Demografia.seconde(c) && !Demografia.seconda(seed, day);
	}

	@Override
	public boolean bottega(String town, long seed, long day) {
		StatoProvincia s = stato.get();
		return s != null && sorteBottega(seed) < Demografia.serrande(s, Comuni.of(town), day);
	}

	@Override
	public boolean ufficio(String town, PoiKind kind, long ref, long day) {
		StatoProvincia s = stato.get();
		if (s == null) {
			return false;
		}
		Comuni.Profilo c = Comuni.of(town);
		return switch (kind) {
			case POST_OFFICE -> !Demografia.posta(c, day);
			case DOCTORS -> !Demografia.ambulatorio(s, c, day);
			case BANK -> Demografia.di(s, town).banca != null;
			default -> Demografia.stagionale(c, kind, ref, day);
		};
	}

	/** The place of a house among a thousand: the first to shut, the last to open again. */
	static int sorte(long seed) {
		return (int) Math.floorMod(CityHash.mix(seed ^ 0x5B0A5L), 1000L);
	}

	static int sorteBottega(long seed) {
		return (int) Math.floorMod(CityHash.mix(seed ^ 0x5B07EL), 1000L);
	}

	// ------------------------------------------------------------------ what hangs on them

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		StatoProvincia s = ProvinciaServer.seen;
		CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (data == null || s == null) {
			return null;
		}
		long key = (long) x0 << 32 | z0 & 0xFFFFFFFFL;
		List<Fronte> fronts = FRONTI.get(key);
		if (fronts == null) {
			if (ASKED.add(key)) {
				Util.backgroundExecutor().execute(() -> {
					List<Fronte> found = List.of();
					try {
						found = fronti(data, x0, z0, side);
					} catch (RuntimeException e) {
						it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Case vuote: {} {}", x0, z0, e);
					}
					FRONTI.put(key, found);
					ASKED.remove(key);
				});
			}
			return null;
		}
		return cose(s, fronts, day);
	}

	/** What hangs on the houses of a square on a day, worked out here and now: for the previews and the tests. */
	public static List<SetUps.SetUp> cose(StatoProvincia s, CityRepository.Loaded data, long day, int x0, int z0, int side) {
		return cose(s, fronti(data, x0, z0, side), day);
	}

	private static List<SetUps.SetUp> cose(StatoProvincia s, List<Fronte> fronts, long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Fronte f : fronts) {
			Demografia.Vita v = Demografia.di(s, f.paese());
			Comuni.Profilo c = Comuni.of(f.paese());
			int h = (int) Math.floorMod(CityHash.mix(f.seme() ^ 0x5B0F0L), 1_000_000L), home = sorte(f.seme()), shop = sorteBottega(f.seme());
			boolean shut = f.luogo() == null && f.intera() && home < v.case_, old = shut && home < v.case_ * 0.34;
			boolean closed = f.bottega() && shop < v.botteghe, season = f.bottega() && !closed && shop < v.botteghe + Demografia.stagionali(c, day)
					|| f.luogo() != null && Demografia.stagionale(c, f.luogo().kind(), f.luogo().osmRef(), day);
			if (!shut && !closed && !season) {
				continue;
			}
			List<String[]> hang = new ArrayList<>(); // a piece, and where: beside the door, at the door, along the wall
			if (closed) {
				hang.add(new String[] {"cartello_casa_affittasi", "accanto"});
			} else if (season) {
				hang.add(new String[] {"cartello_casa_riapre", "accanto"});
			} else if (h % 10 < 4) {
				hang.add(new String[] {h % 7 < 3 ? "cartello_casa_vendo" : "cartello_casa_vendesi", "accanto"});
			} else if (h % 10 < 6) {
				hang.add(new String[] {"posta_piena", "accanto"});
			}
			if (old && f.anta() && h / 10 % 10 < 6) {
				hang.add(new String[] {"assi_porta", "porta"});
			}
			Colonna door = f.colonne().get(f.porta());
			int weeds = season ? 0 : old ? 62 : shut ? 34 : 18;
			out.add(SetUps.SetUp.loose(SetUps.FAR + "vuota/" + f.id(), door.x(), door.z(), 0, 24, () -> {
				Pieces p = new Pieces();
				int beside = accanto(f);
				for (int k = 0; k < f.colonne().size(); k++) {
					Colonna q = f.colonne().get(k);
					boolean sign = k == beside && !hang.isEmpty() && hang.getFirst()[1].equals("accanto");
					if (!q.libera() || k == f.porta() && !old) {
						continue;
					}
					int g = CityHash.at(q.x(), q.z(), 0x5B1), y = CityTerrain.streetY(q.x(), q.z()) + 1;
					if (k != f.porta() && (sign || g % 100 < weeds)) {
						p.add(ERBE[(g >> 8) % 3], q.x(), y, q.z(), f.verso());
					}
					if (sign) {
						p.add(hang.getFirst()[0], q.x(), y + 1, q.z(), f.verso());
					}
				}
				if (hang.stream().anyMatch(a -> a[1].equals("porta")) && door.libera()) {
					p.add("assi_porta", door.x(), CityTerrain.streetY(door.x(), door.z()) + 1, door.z(), f.verso());
				}
				return p.blocks();
			}));
		}
		return out;
	}

	/** The column beside the door where a board can hang: on one side or on the other, the nearest. */
	private static int accanto(Fronte f) {
		int first = f.seme() % 2 == 0 ? 1 : -1;
		for (int r = 1; r <= 4; r++) {
			for (int way = first; way == first || way == -first; way = way == first ? -first : 99) {
				int k = f.porta() + r * way;
				if (k >= 0 && k < f.colonne().size() && f.colonne().get(k).muro() && f.colonne().get(k).libera()) {
					return k;
				}
			}
		}
		return -1;
	}

	/** The fronts with a door of the houses of a square that belong to a town: any thread. */
	private static List<Fronte> fronti(CityRepository.Loaded data, int x0, int z0, int side) {
		List<Fronte> out = new ArrayList<>();
		for (int b : data.index().buildings(x0, z0, x0 + side, z0 + side)) {
			Building bd = data.data().buildings().get(b);
			if (!Facades.grammar(bd.kind()) || bd.lots().isEmpty() || Monument.ofBuilding(data.data(), b) != null || !abitata(bd.kind())) {
				continue;
			}
			House house = null;
			for (int li = 0; li < bd.lots().size(); li++) {
				Lot l = bd.lots().get(li);
				if (l.doorX() == Integer.MIN_VALUE || l.doorX() < x0 || l.doorZ() < z0 || l.doorX() >= x0 + side || l.doorZ() >= z0 + side) {
					continue;
				}
				String town = AcquaInPaese.paese(l.doorX(), l.doorZ());
				if (town == null) {
					continue;
				}
				house = house == null ? Houses.of(data.data(), data.index(), b) : house;
				if (house == null) {
					break;
				}
				Poi place = Houses.business(data.data(), data.index(), b, li);
				int level = CityTerrain.lotY(data.data(), data.index(), b, li);
				for (Map.Entry<Front, Facades.Sheet> e : house.lot(li).sheets().entrySet()) {
					Front f = e.getKey();
					if (f.door < 0 || f.yard) {
						continue;
					}
					List<Colonna> columns = new ArrayList<>();
					boolean shutter = false;
					for (int c = 0; c < f.length(); c++) {
						int x = f.x(c) + f.side.dx, z = f.z(c) + f.side.dz, y = CityTerrain.streetY(x, z) + 1 - level;
						columns.add(new Colonna(x, z, piano(e.getValue(), c, y) && piano(e.getValue(), c, y + 1), vuoto(e.getValue(), c, y) && vuoto(e.getValue(), c, y + 1)));
						shutter |= y >= 1 && y < e.getValue().out[c].length && e.getValue().out[c][y] != null && e.getValue().out[c][y].contains("serranda");
					}
					String door = e.getValue().wall[f.door][1];
					int way = switch (f.side) {
						case NORTH -> 0;
						case EAST -> 1;
						case SOUTH -> 2;
						case WEST -> 3;
					};
					out.add(new Fronte(town, bd.osmRef() + "/" + li + "/" + l.doorX(), LotLife.seme(bd, li), LotLife.intera(bd, li), shutter && place == null, place, List.copyOf(columns), f.door,
							door != null && door.contains("porta_") && door.contains("half=lower"), way));
					break;
				}
			}
		}
		return List.copyOf(out);
	}

	private static boolean abitata(BuildingKind k) {
		return switch (k) {
			case GENERIC, RESIDENTIAL, APARTMENTS, HOUSE, TERRACE, COMMERCIAL, RETAIL -> true;
			default -> false;
		};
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

	/** Whether a comune is one of those that empty, for who asks why. */
	static boolean siSvuota(Comuni.Profilo c) {
		return c.problema(Problema.SPOPOLAMENTO) >= 2;
	}
}
