package it.trapanimafia.provincia;

import it.trapanimafia.arredi.LesenaBlock;
import it.trapanimafia.provincia.CaseAntiche.Vecchia;
import it.trapanimafia.world.guide.Facciate.Colonna;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * What stands before a house for one euro (phase 20 [PV-17]): the board of the comune and the planks while nobody has it, then the skip for the rubble, the scaffolding with the lime and
 * the tiles, and at the end two pots of geraniums. Pure, but for the ground it stands on.
 */
public final class Cantiere {
	private Cantiere() {
	}

	/** The things of a stage, for the whole day. */
	public static List<SetUps.SetUp> cose(Vecchia v, Rinascita.Fase stage) {
		List<SetUps.SetUp> out = new ArrayList<>();
		Fronte f = v.fronte();
		String id = SetUps.FAR + "euro/" + f.id() + "/" + stage.name().toLowerCase(java.util.Locale.ROOT) + "/";
		int beside = f.accanto(1);
		if (stage == Rinascita.Fase.FINITA) {
			gerani(out, id, f);
			return out;
		}
		boolean free = stage == Rinascita.Fase.LIBERA;
		// the board, over a tuft of grass until the works begin: beside the door, or on the nearest piece of wall that has nothing on it
		Colonna b = f.colonne().get(beside);
		List<Supplier<Map<BlockPos, BlockState>>> boards = new ArrayList<>();
		for (int r = 1; r < f.colonne().size(); r++) {
			for (int k : new int[] {beside > f.porta() ? f.porta() + r : f.porta() - r, beside > f.porta() ? f.porta() - r : f.porta() + r}) {
				if (k >= 0 && k < f.colonne().size() && f.colonne().get(k).muro() && f.colonne().get(k).libera()) {
					Colonna q = f.colonne().get(k);
					boards.add(() -> {
						int y = CityTerrain.streetY(q.x(), q.z()) + 1;
						return new Pieces().add(stage.cantiere() ? "sacchi_calce" : "erbacce_" + (f.seme() % 2 == 0 ? "parietaria" : "cappero"), q.x(), y, q.z(), f.verso())
								.add("cartello_euro_" + (free ? "libera" : "assegnata"), q.x(), y + 1, q.z(), f.verso()).blocks();
					});
				}
			}
		}
		out.add(new SetUps.SetUp(id + "cartello", b.x(), b.z(), 0, 24, boards.getFirst(), boards.subList(1, boards.size())));
		if (free) {
			Colonna d = f.ingresso();
			out.add(new SetUps.SetUp(id + "assi", d.x(), d.z(), 0, 24, () -> new Pieces().add("assi_porta", d.x(), CityTerrain.streetY(d.x(), d.z()) + 1, d.z(), f.verso()).blocks()));
		}
		if (!stage.cantiere()) {
			out.add(SetUps.SetUp.loose(id + "erbe", b.x(), b.z(), 0, 24, () -> {
				Pieces p = new Pieces();
				for (int k = 0; k < f.colonne().size(); k++) {
					Colonna q = f.colonne().get(k);
					int g = CityHash.at(q.x(), q.z(), 0x1E6);
					if (k != beside && k != f.porta() && q.libera() && g % 100 < 58) {
						p.add(CaseVuote.ERBE[(g >> 8) % 3], q.x(), CityTerrain.streetY(q.x(), q.z()) + 1, q.z(), f.verso());
					}
				}
				return p.blocks();
			}));
		}
		if (stage == Rinascita.Fase.SGOMBERO || stage == Rinascita.Fase.TETTO) {
			List<Supplier<Map<BlockPos, BlockState>>> places = cassone(f);
			out.add(new SetUps.SetUp(id + "cassone", f.ingresso().x(), f.ingresso().z(), 0, 24, places.getFirst(), places.subList(1, places.size())));
		}
		if (stage.cantiere()) {
			ponteggio(out, id, f);
			accanto(out, id, f, stage == Rinascita.Fase.TETTO ? "pila_tegole" : "betoniera", 3);
			accanto(out, id, f, "cartello_lavori", -3);
		}
		return out;
	}

	private static int[] punto(Fronte f, int column, int out) {
		Colonna c = f.colonne().get(Math.clamp(column, 0, f.colonne().size() - 1));
		int over = column < 0 ? column : Math.max(0, column - f.colonne().size() + 1);
		boolean alongX = f.dx() == 0;
		return new int[] {c.x() + f.dx() * (out - 1) + (alongX ? over : 0), c.z() + f.dz() * (out - 1) + (alongX ? 0 : over)};
	}

	/** The skip along the kerb: three blocks by two, on level ground, never before the door. */
	private static List<Supplier<Map<BlockPos, BlockState>>> cassone(Fronte f) {
		List<Supplier<Map<BlockPos, BlockState>>> out = new ArrayList<>();
		for (int far : new int[] {2, 1, 3, 4, 5}) {
			for (int k : new int[] {2, -4, 3, -5, 4, -6, 5, -7, 6, -8}) {
				if (far > 2 || k >= 2 || k + 2 <= -2) {
					out.add(() -> {
						Map<BlockPos, BlockState> best = Map.of();
						// the piece may run either way from its first cell: the one whose cells are along the front and out of it
						for (int way : new int[] {f.verso(), f.verso() + 2 & 3}) {
							int[] at = punto(f, f.porta() + (way == f.verso() ? k : k + 2), way == f.verso() ? far + 1 : far);
							Map<BlockPos, BlockState> here = new Pieces().add("cassone_macerie", at[0], CityTerrain.streetY(at[0], at[1]) + 1, at[1], way).blocks();
							if (here.keySet().stream().allMatch(p -> fuori(f, p) && CityTerrain.streetY(p.getX(), p.getZ()) + 1 == p.getY())) {
								best = here;
							}
						}
						return best;
					});
				}
			}
		}
		return out;
	}

	/** Whether a cell is out of the front, and not in the way of who goes in. */
	private static boolean fuori(Fronte f, BlockPos p) {
		Colonna d = f.ingresso();
		int ahead = (p.getX() - d.x()) * f.dx() + (p.getZ() - d.z()) * f.dz(), aside = Math.abs((p.getX() - d.x()) * f.dz()) + Math.abs((p.getZ() - d.z()) * f.dx());
		return ahead >= 0 && (aside >= 2 || ahead >= 3);
	}

	/** The scaffolding, two steps from the wall where the street has room, each upright as high as it finds the sky free. */
	private static void ponteggio(List<SetUps.SetUp> out, String id, Fronte f) {
		int up = Math.clamp(f.alto() + 1, 4, 14);
		for (int c = 0; c < f.colonne().size(); c++) {
			int k = c;
			int[] at = punto(f, c, 2), near = punto(f, c, 1);
			out.add(new SetUps.SetUp(id + "ponteggio/" + c, at[0], at[1], 0, 24, () -> asta(at, up, f), List.of(() -> k == f.porta() ? Map.of() : asta(near, up, f), () -> asta(at, 4, f))));
		}
	}

	private static Map<BlockPos, BlockState> asta(int[] at, int up, Fronte f) {
		Map<BlockPos, BlockState> out = new LinkedHashMap<>();
		int y0 = CityTerrain.streetY(at[0], at[1]) + 1;
		BlockState base = Pieces.block("ponteggio").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Pieces.way(f.verso()));
		for (int k = 0; k < up; k++) {
			out.put(new BlockPos(at[0], y0 + k, at[1]), base.setValue(LesenaBlock.TRATTO, k == 0 ? LesenaBlock.Tratto.BASE : k == up - 1 ? LesenaBlock.Tratto.CAPITELLO : LesenaBlock.Tratto.FUSTO));
		}
		return out;
	}

	/** A thing of the works some steps from the door, on one side or on the other. */
	private static void accanto(List<SetUps.SetUp> out, String id, Fronte f, String piece, int from) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		int way = from > 0 ? 1 : -1;
		for (int far : new int[] {3, 1, 4}) {
			for (int k = 0; k < 5; k++) {
				int[] at = punto(f, f.porta() + from + k * way, far);
				places.add(() -> new Pieces().add(piece, at[0], CityTerrain.streetY(at[0], at[1]) + 1, at[1], f.verso()).blocks());
			}
		}
		int[] first = punto(f, f.porta() + from, 3);
		out.add(new SetUps.SetUp(id + piece, first[0], first[1], 0, 24, places.getFirst(), places.subList(1, places.size())));
	}

	private static void gerani(List<SetUps.SetUp> out, String id, Fronte f) {
		for (int k : new int[] {-1, 1}) {
			int c = f.porta() + k;
			if (c >= 0 && c < f.colonne().size() && f.colonne().get(c).libera()) {
				Colonna q = f.colonne().get(c);
				out.add(new SetUps.SetUp(id + "gerani" + k, q.x(), q.z(), 0, 24, () -> new Pieces().add(CityHash.at(q.x(), q.z(), 0x1E7) % 3 == 0 ? "vaso_basilico" : "vaso_gerani", q.x(), CityTerrain.streetY(q.x(), q.z()) + 1, q.z(), f.verso()).blocks()));
			}
		}
	}
}
