package it.trapanimafia.provincia.vendita;

import it.trapanimafia.provincia.attrezzi.ConsorzioAgrario;
import it.trapanimafia.provincia.impresa.Laboratorio;
import it.trapanimafia.provincia.podere.Appezzamento;
import it.trapanimafia.provincia.podere.Fondo;
import it.trapanimafia.provincia.podere.Particella;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Where the things of who sells stand: the stand at the gate of a farm or of an orchard, the chairs of the assembly of the cooperative (phase 25 [IT-30, IT-32]). Pure but for the map. */
public final class Posa {
	private Posa() {
	}

	/** Where the gate of a place is, as "podere/salemi/1" or "frutteto/vita/0"; or null. */
	static int[] cancello(String place) {
		if (place.startsWith("podere/")) {
			Particella q = Particella.di(place.substring(7));
			return q == null ? null : new int[] {q.cx(), q.cz()};
		}
		Appezzamento a = place.startsWith("frutteto/") ? Appezzamento.di(place.substring(9)) : null;
		return a == null ? null : new int[] {a.cx(), a.cz()};
	}

	static String banchetto(String place) {
		return SetUps.FAR + "banchetto/" + place;
	}

	/** The stand at the gate of a place; null while the map is not there. */
	public static SetUps.SetUp banchetto(String place, String piece) {
		int[] at = cancello(place);
		return at == null ? null : Fondo.vicino(banchetto(place), piece, at[0], at[1], 7, 18);
	}

	static String assembleaDi(String town) {
		return SetUps.FAR + "assemblea_coop/" + town;
	}

	/** Where the chairs are, from the first cell of the table: to the right, away from it. The last, beside the table, is of who presides. */
	static final int[][] SEDIE = {{-1, 2}, {0, 2}, {1, 2}, {2, 2}, {-1, 4}, {0, 4}, {1, 4}, {2, 4}, {2, 0}};

	/** The table and the chairs of the assembly, at one of the free places near the shop of the consortium; null where there is none. */
	public static SetUps.SetUp assemblea(String town) {
		List<int[]> spots = new ArrayList<>(Laboratorio.consorzio(town));
		int[] shop = ConsorzioAgrario.dove(town);
		if (shop != null) {
			spots.removeIf(s -> Math.hypot(s[0] - shop[0], s[2] - shop[1]) < 5);
		}
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int[] s : spots) {
			for (int way = 0; way < 4; way++) {
				int w = (Laboratorio.verso(town, s[0], s[2]) + way) % 4;
				places.add(() -> cose(s[0], s[1], s[2], w));
			}
		}
		if (places.isEmpty()) {
			return null;
		}
		return new SetUps.SetUp(assembleaDi(town), spots.getFirst()[0], spots.getFirst()[2], Cooperativa.DALLE - 0.8, Cooperativa.ALLE + 0.3, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	static BlockPos sedia(int x, int y, int z, int way, int k) {
		Direction front = Pieces.way(way), right = front.getClockWise();
		BlockPos at = new BlockPos(x, y, z).relative(front, SEDIE[k][1]).relative(right, SEDIE[k][0]);
		return new BlockPos(at.getX(), CityTerrain.groundY(at.getX(), at.getZ()) + 1, at.getZ());
	}

	private static Map<BlockPos, BlockState> cose(int x, int y, int z, int way) {
		// the middle of the free place is between the two rows
		BlockPos at = new BlockPos(x, y, z).relative(Pieces.way(way).getOpposite(), 2);
		Pieces all = new Pieces().add("tavolo_lungo", at.getX(), at.getY(), at.getZ(), way);
		for (int k = 0; k < SEDIE.length; k++) {
			BlockPos s = sedia(at.getX(), at.getY(), at.getZ(), way, k);
			all.add("sedia_impagliata", s.getX(), s.getY(), s.getZ(), k == SEDIE.length - 1 ? way : (way + 2) % 4);
		}
		return all.blocks();
	}
}
