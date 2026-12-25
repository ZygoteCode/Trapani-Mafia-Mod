package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * What stands in the street because of a call (phase 26 [VF-1, VF-18, VF-20, VF-23...VF-27]): the branch as long as nobody has cut it, the ladder and the tape while the crew is there, the stretcher when its moment comes. Put up as
 * everything of the streets is ({@link SetUps}), where there is room, and taken away. Pure.
 */
public final class Scena {
	/** Until when a thing is there, as a part of the work: until the crew goes; until nobody is left. */
	static final double FINE = 1, RESTA = 2;

	/**
	 * One thing: its name, where, which way it looks.
	 *
	 * @param dal from which step of the work it is there, -1 from before anybody comes
	 * @param via the part of the work, 0 to 1, after which it is gone; {@link #FINE} when the work is over, {@link #RESTA} when nobody is left
	 */
	public record Cosa(String pezzo, int x, int y, int z, int way, int dal, double via) {
		Map<BlockPos, BlockState> blocchi() {
			return new Pieces().add(pezzo, x, y, z, way).blocks();
		}

		/** Whether it is there now: {@code al_lavoro} the crew is at it, {@code finito} it is over. */
		public boolean ci(boolean alLavoro, boolean finito, int passo, double parte) {
			return finito ? via > FINE : (dal < 0 || alLavoro && passo >= dal) && (!alLavoro || via >= FINE || parte < via);
		}
	}

	private Scena() {
	}

	/** The way 0 north, 1 east, 2 south, 3 west of one of the four directions. */
	static int verso(int dx, int dz) {
		return dx > 0 ? 1 : dx < 0 ? 3 : dz > 0 ? 2 : 0;
	}

	private static Cosa a(String piece, Posto p, int out, int side, int up, int way, int from, double until) {
		int x = p.x() + p.wx() * out + p.px() * side, z = p.z() + p.wz() * out + p.pz() * side;
		return new Cosa(piece, x, CityTerrain.standY(x, z) + up, z, way, from, until);
	}

	private static Cosa a(String piece, Posto p, int out, int side, int way, int from) {
		return a(piece, p, out, side, 0, way, from, FINE);
	}

	/** Everything a call puts in the street, always in the same order. Out is away from the door or the trunk; for what is by the kerb it is the pavement, and less than nothing the street. */
	public static List<Cosa> tutte(Posto p) {
		int out = verso(p.wx(), p.wz()), back = out + 2 & 3, right = verso(p.px(), p.pz()), left = right + 2 & 3;
		return switch (p.caso()) {
			case GATTO -> List.of(a("ramo_gatto", p, 1, 0, p.alto(), out, -1, RESTA), a("scala_italiana", p, 1, 1, out, 0), a("gabbietta_gatto", p, 2, -1, 0, right, 0, RESTA), a("nastro_vvf", p, 3, -3, back, 0));
			case RAMO -> List.of(a("ramo_caduto", p, 0, 0, 0, out, -1, 0.92), a("nastro_vvf", p, 0, -3, right, 0), a("nastro_vvf", p, 0, 4, right, 0));
			case PENTOLA -> List.of(a("manichetta_stesa", p, 2, 0, out, 0), a("nastro_vvf", p, 2, 4, right, 0), a("estintore", p, 1, -1, out, 0));
			case AUTO -> List.of(a("estintore", p, 2, 0, back, 0), a("manichetta_stesa", p, 2, -3, right, 0), a("nastro_vvf", p, 2, 3, out, 0));
			case PORTA -> List.of(a("scala_italiana", p, 1, 2, out, 0));
			case CANTINA -> List.of(a("manichetta_stesa", p, 2, 0, out, 0), a("nastro_vvf", p, 2, 4, right, 0));
			case INCIDENTE -> List.of(a("cono_stradale", p, -2, 4, out, 0), a("cono_stradale", p, -3, -7, out, 0), a("cono_stradale", p, -1, -9, out, 0), a("cunei_legno", p, 1, 1, back, 1), a("cesoia_idraulica", p, 2, -1, back, 2),
					a("barella_vvf", p, 1, 3, back, 3), a("nastro_vvf", p, 3, 0, back, 0));
			case GAS -> List.of(a("contatore_gas", p, 1, -2, 0, out, -1, RESTA), a("nastro_vvf", p, 4, -1, back, 0), a("nastro_vvf", p, 2, 5, right, 0), a("rilevatore_gas", p, 1, 1, out, 1));
			case CORNICIONE -> List.of(a("calcinacci", p, 2, 2, 0, out, -1, 0.7), a("nastro_vvf", p, 5, 0, back, 0), a("nastro_vvf", p, 2, 6, right, 0), a("puntelli_vvf", p, 1, -2, 0, out, 2, RESTA));
			case ALBERO -> List.of(a("albero_caduto", p, 1, 0, 0, right, -1, 0.94), a("nastro_vvf", p, 0, -4, right, 0), a("nastro_vvf", p, 0, 5, right, 0), a("brache_gru", p, 2, -2, right, 2));
			case CASSONETTO -> List.of(a("cassonetto_bruciato", p, 0, 0, 0, back, -1, RESTA), a("manichetta_stesa", p, 2, 1, back, 0), a("nastro_vvf", p, 2, -3, out, 0));
			case ASCENSORE -> List.of(a("valigetta_vvf", p, 1, 1, out, 0));
			case CHIUSA -> List.of(a("valigetta_vvf", p, 1, 1, back, 0));
			case POZZO -> List.of(a("pozzo_scoperto", p, 0, 0, 0, out, -1, 0.17), a("nastro_vvf", p, 3, 0, back, 0), a("pozzo_treppiede", p, 0, 0, 0, out, 1, RESTA), a("cesta_animali", p, 2, 3, 0, right, 1, RESTA));
			case CAVALLO -> List.of(a("fango_vvf", p, 0, 0, 0, out, -1, RESTA), a("nastro_vvf", p, 5, 0, back, 0), a("brache_gru", p, 3, -2, right, 1), a("manichetta_stesa", p, 3, 3, out, 2));
			case RICCIO -> List.of(a("rete_orto", p, 0, 0, 0, out, -1, 0.8), a("cesta_animali", p, 1, 2, 0, out, 0, RESTA));
			case BISCIA -> List.of(a("cesta_animali", p, 2, 1, 0, out, 0, RESTA), a("nastro_vvf", p, 4, 0, back, 0));
			case GABBIANO -> List.of(a("cesta_animali", p, 1, 1, 0, back, 0, RESTA));
			case SCIAME -> List.of(a("sciame", p, 1, 0, p.alto(), out, -1, 0.82), a("scala_italiana", p, 1, 1, out, 0), a("arnia", p, 2, 0, 0, out, 0, RESTA), a("nastro_vvf", p, 4, -2, back, 0));
			case DISPERSO -> List.of(a("mappa_ricerca", p, 0, 0, 0, out, 0, RESTA), a("zaino_ricerca", p, 2, -2, 0, out, 0, RESTA), a("drone_vvf", p, 1, 3, 0, out, 0, RESTA), a("cassa_coperte", p, 3, 4, back, 2));
			case MARE -> List.of(a("cima_gommone", p, 0, 0, 0, back, 0, RESTA), a("salvagente_vvf", p, 1, 3, 0, out, 0, RESTA), a("cassa_coperte", p, 3, 4, back, 2));
			case CREPA -> List.of(a("crepa_facciata", p, 1, 2, 0, out, -1, RESTA), a("nastro_vvf", p, 5, 0, back, 0), a("nastro_vvf", p, 2, 6, right, 0), a("vetrino_spia", p, 1, -2, 1, out, 0, RESTA), a("puntone_legno", p, 1, -3, 0, out, 2, RESTA),
					a("puntone_legno", p, 1, 5, 0, out, 2, RESTA), a("valigie_sgombero", p, 3, -1, 0, out, 3, RESTA), a("ordinanza_sgombero", p, 1, 1, 1, out, 3, RESTA));
			case FONDALE -> List.of(a("autorespiratori_vvf", p, 0, 0, 0, back, 0, RESTA), a("boa_sub", p, 1, 3, 0, out, 0, RESTA), a("cassa_coperte", p, 3, 4, back, 2));
			case APPARTAMENTO -> List.of(a("autorespiratori_vvf", p, 3, 1, back, 0), a("manichetta_stesa", p, 2, -2, out, 0), a("nastro_vvf", p, 5, 0, back, 0), a("nastro_vvf", p, 2, 6, right, 0), a("ventilatore_vvf", p, 2, 0, back, 2),
					a("cassa_coperte", p, 3, -4, back, 1));
		};
	}

	/** The name of the k-th of them; and that of the first one of a kind, or null. */
	static String nome(String key, List<Cosa> all, int k) {
		return key + "/" + all.get(k).pezzo() + "/" + k;
	}

	static String nome(String key, List<Cosa> all, String piece) {
		for (int k = 0; k < all.size(); k++) {
			if (all.get(k).pezzo().equals(piece)) {
				return nome(key, all, k);
			}
		}
		return null;
	}

	/** Where the ladder or the crane of a truck reaches for, in the world; null when there is nothing up there. */
	public static double[] mira(Posto p) {
		double x = p.x() + 0.5, z = p.z() + 0.5, y = CityTerrain.standY(p.x() + p.wx(), p.z() + p.wz());
		return switch (p.caso()) {
			case CORNICIONE -> new double[] {x + p.wx() * 2.1 + p.px() * 2, y + Math.min(p.cima(), 15) - 1.4, z + p.wz() * 2.1 + p.pz() * 2};
			case APPARTAMENTO -> new double[] {p.casa().finestra()[0] + 0.5 + p.wx() * 1.3, p.casa().finestra()[1] - 0.4, p.casa().finestra()[2] + 0.5 + p.wz() * 1.3};
			case CAVALLO -> new double[] {x + p.wx() + p.px(), y + 5.4, z + p.wz() + p.pz()}; // over the middle of the mud
			case ALBERO -> new double[] {x - p.wx() * 0.6 + p.px() * 0.5, y + 6.2, z - p.wz() * 0.6 + p.pz() * 0.5};
			default -> null;
		};
	}

	/** Other places for a thing, near by, when its own is taken: a step this way or that. */
	private static final int[][] INTORNO = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}, {3, 0}, {0, 2}, {0, -2}};

	/** What stands against the wall, or hangs on it: it may be moved along it. */
	private static final Set<String> APPOGGIATE = Set.of("scala_italiana", "puntelli_vvf", "puntone_legno", "crepa_facciata", "vetrino_spia", "ordinanza_sgombero");

	/** What has its place and no other: where that is taken, the thing is not there. */
	private static final Set<String> FISSE = Set.of("ramo_gatto", "albero_caduto", "contatore_gas", "sciame", "pozzo_scoperto", "pozzo_treppiede", "fango_vvf");

	/** The things as the streets put them up. {@code id} begins their names. */
	public static List<SetUps.SetUp> cose(String id, List<Cosa> all) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k = 0; k < all.size(); k++) {
			Cosa c = all.get(k);
			List<Supplier<Map<BlockPos, BlockState>>> others = new ArrayList<>();
			boolean leans = APPOGGIATE.contains(c.pezzo());
			if (leans && all.stream().anyMatch(o -> o.pezzo().equals("ramo_gatto") || o.pezzo().equals("sciame"))) { // on the other side of the branch
				int[] d = {out(c.way())[1] * 2, -out(c.way())[0] * 2};
				others.add(() -> altrove(c, d[0], d[1]).blocchi());
			} else if (leans) { // against the wall: only along it
				boolean x = c.way() == 0 || c.way() == 2;
				int up = c.y() - CityTerrain.standY(c.x(), c.z()); // what hangs stays as high as it was
				for (int k2 : new int[] {-4, 1, -5, 2, -1, 3, -6}) {
					int d = k2 * ((x ? c.way() == 0 : c.way() == 1) ? 1 : -1);
					others.add(() -> altrove(c, x ? d : 0, x ? 0 : d, up).blocchi());
				}
				for (int k2 : new int[] {0, -1, 1, -2, 2, -3, 3, -4, 4, -7, 7, -8, 8}) { // a sheet of paper finds a little of wall free higher up, or farther along
					if (c.pezzo().equals("ordinanza_sgombero") || c.pezzo().equals("vetrino_spia")) {
						others.add(() -> altrove(c, x ? k2 : 0, x ? 0 : k2, Math.abs(k2) > 6 ? up : up + 1).blocchi());
					}
				}
			} else if (!FISSE.contains(c.pezzo())) {
				for (int[] d : INTORNO) {
					others.add(() -> altrove(c, d[0], d[1]).blocchi());
				}
			}
			out.add(new SetUps.SetUp(nome(id, all, k), c.x(), c.z(), 0, 24, c::blocchi, others));
		}
		return out;
	}

	private static Cosa altrove(Cosa c, int dx, int dz) {
		return altrove(c, dx, dz, 0);
	}

	private static Cosa altrove(Cosa c, int dx, int dz, int up) {
		return new Cosa(c.pezzo(), c.x() + dx, CityTerrain.standY(c.x() + dx, c.z() + dz) + up, c.z() + dz, c.way(), c.dal(), c.via());
	}

	/** The step of one of the ways of {@link #verso}. */
	private static int[] out(int way) {
		return new int[][] {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}[way & 3];
	}

	/** How high over the ground a branch may come out of the trunk of a tree: under the leaves, with the trunk behind; -1 where the tree is too low, or there is something before it. */
	public static int ramo(BlockGetter world, Posto p) {
		int y = CityTerrain.standY(p.x() + p.wx(), p.z() + p.wz()), found = -1;
		for (int up = 0; up <= 4; up++) {
			BlockPos before = new BlockPos(p.x() + p.wx(), y + up, p.z() + p.wz()), trunk = new BlockPos(p.x(), y + up, p.z());
			if (!world.getBlockState(before).canBeReplaced()) {
				break;
			}
			found = up >= 2 && !world.getBlockState(trunk).getCollisionShape(world, trunk).isEmpty() ? up : found;
		}
		return found;
	}

	/** Where the k-th of the crew stands: the one in charge a little apart, two at the work; then those of the other trucks. */
	public static int[] squadra(Posto p, int k) {
		int[][] by = p.caso().dove.bordo()
				// the thing is in the street: they stand by the pavement; the fourth stops who comes
				? new int[][] {{3, 0}, {1, 2}, {1, -2}, {-3, 5}, {2, -4}} : p.caso() == Caso.CAVALLO // round the mud, not in it
						? new int[][] {{5, 2}, {3, 1}, {1, -1}, {4, -2}, {1, 3}} : new int[][] {{4, 2}, {2, 1}, {2, -1}, {4, -2}, {3, 4}};
		int[] at = by[Math.min(k, by.length - 1)];
		return new int[] {p.x() + p.wx() * at[0] + p.px() * at[1], p.z() + p.wz() * at[0] + p.pz() * at[1]};
	}

	/** Where whoever has called waits: away from the tape. */
	public static int[] vicino(Posto p) {
		boolean tree = p.caso().dove == Caso.Dove.ALBERO, wide = p.caso() == Caso.GAS || p.caso() == Caso.CORNICIONE || p.caso() == Caso.APPARTAMENTO || p.caso() == Caso.CREPA;
		int out = wide ? 6 : 2, side = tree ? 4 : wide ? -3 : -4;
		return new int[] {p.x() + p.wx() * out + p.px() * side, p.z() + p.wz() * out + p.pz() * side};
	}

	/** Which coat the cat has. */
	static int manto(int id) {
		return (int) Math.floorMod(CityHash.mix(id * 0x9E3779B97F4A7C15L), 4L);
	}
}
