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
import java.util.function.Supplier;

/**
 * What stands in the street because of a call (phase 26 [VF-1, VF-18, VF-20]): the branch as long as nobody has cut it, the ladder and the tape while the crew is there. Put up as everything of the streets is
 * ({@link SetUps}), where there is room, and taken away. Pure.
 */
public final class Scena {
	/** One thing: its name, where, which way it looks. */
	public record Cosa(String pezzo, int x, int y, int z, int way) {
		Map<BlockPos, BlockState> blocchi() {
			return new Pieces().add(pezzo, x, y, z, way).blocks();
		}
	}

	private Scena() {
	}

	/** The way 0 north, 1 east, 2 south, 3 west of one of the four directions. */
	static int verso(int dx, int dz) {
		return dx > 0 ? 1 : dx < 0 ? 3 : dz > 0 ? 2 : 0;
	}

	private static Cosa a(String piece, Posto p, int out, int side, int up, int way) {
		int x = p.x() + p.wx() * out + p.px() * side, z = p.z() + p.wz() * out + p.pz() * side;
		return new Cosa(piece, x, CityTerrain.standY(x, z) + up, z, way);
	}

	/** What there is before anybody comes. */
	public static List<Cosa> prima(Posto p) {
		int out = verso(p.wx(), p.wz());
		return switch (p.caso()) {
			case GATTO -> List.of(a("ramo_gatto", p, 1, 0, p.alto(), out));
			case RAMO -> List.of(a("ramo_caduto", p, 0, 0, 0, out));
			default -> List.of();
		};
	}

	/** What the crew puts down. */
	public static List<Cosa> durante(Posto p) {
		int out = verso(p.wx(), p.wz()), back = out + 2 & 3, right = verso(p.px(), p.pz());
		return switch (p.caso()) {
			case GATTO -> List.of(a("scala_italiana", p, 1, 1, 0, out), a("gabbietta_gatto", p, 2, -1, 0, right), a("nastro_vvf", p, 3, -3, 0, back));
			case RAMO -> List.of(a("nastro_vvf", p, 0, -3, 0, right), a("nastro_vvf", p, 0, 4, 0, right));
			case PENTOLA -> List.of(a("manichetta_stesa", p, 2, 0, 0, out), a("nastro_vvf", p, 2, 4, 0, right), a("estintore", p, 1, -1, 0, out));
			case AUTO -> List.of(a("estintore", p, 2, 0, 0, back), a("manichetta_stesa", p, 2, -3, 0, right), a("nastro_vvf", p, 2, 3, 0, out));
			case PORTA -> List.of(a("scala_italiana", p, 1, 2, 0, out));
			case CANTINA -> List.of(a("manichetta_stesa", p, 2, 0, 0, out), a("nastro_vvf", p, 2, 4, 0, right));
		};
	}

	/** Other places for a thing, near by, when its own is taken: a step this way or that. */
	private static final int[][] INTORNO = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}, {3, 0}, {0, 2}, {0, -2}};

	/** The things as the streets put them up. {@code id} begins their names. */
	public static List<SetUps.SetUp> cose(String id, List<Cosa> all) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k = 0; k < all.size(); k++) {
			Cosa c = all.get(k);
			List<Supplier<Map<BlockPos, BlockState>>> others = new ArrayList<>();
			boolean leans = c.pezzo().equals("scala_italiana");
			if (leans && all.size() > 1) { // on the other side of the branch
				int[] d = {out(c.way())[1] * 2, -out(c.way())[0] * 2};
				others.add(() -> new Cosa(c.pezzo(), c.x() + d[0], CityTerrain.standY(c.x() + d[0], c.z() + d[1]), c.z() + d[1], c.way()).blocchi());
			} else if (leans) { // against the wall: only along it
				boolean x = c.way() == 0 || c.way() == 2;
				for (int k2 : new int[] {-4, 1, -5, 2, -1, 3, -6}) {
					int d = k2 * ((x ? c.way() == 0 : c.way() == 1) ? 1 : -1);
					others.add(() -> new Cosa(c.pezzo(), c.x() + (x ? d : 0), CityTerrain.standY(c.x() + (x ? d : 0), c.z() + (x ? 0 : d)), c.z() + (x ? 0 : d), c.way()).blocchi());
				}
			} else if (!c.pezzo().equals("ramo_gatto")) {
				for (int[] d : INTORNO) {
					int x = c.x() + d[0], z = c.z() + d[1];
					others.add(() -> new Cosa(c.pezzo(), x, CityTerrain.standY(x, z), z, c.way()).blocchi());
				}
			}
			out.add(new SetUps.SetUp(id + "/" + c.pezzo() + "/" + k, c.x(), c.z(), 0, 24, c::blocchi, others));
		}
		return out;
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

	/** Where the k-th of the crew stands: the one in charge a little apart, the two others at the work. */
	public static int[] squadra(Posto p, int k) {
		int out = k == 0 ? 4 : 2, side = k == 0 ? 2 : k == 1 ? 1 : -1;
		if (p.caso().dove == Caso.Dove.STRADA) {
			// the thing is in the street: they stand by the pavement
			out = k == 0 ? 3 : 1;
			side = k == 0 ? 0 : k == 1 ? 2 : -2;
		}
		return new int[] {p.x() + p.wx() * out + p.px() * side, p.z() + p.wz() * out + p.pz() * side};
	}

	/** Where whoever has called waits. */
	public static int[] vicino(Posto p) {
		int side = p.caso().dove == Caso.Dove.ALBERO ? 4 : -4; // away from the tape
		return new int[] {p.x() + p.wx() * 2 + p.px() * side, p.z() + p.wz() * 2 + p.pz() * side};
	}

	/** Which coat the cat has. */
	static int manto(int id) {
		return (int) Math.floorMod(CityHash.mix(id * 0x9E3779B97F4A7C15L), 4L);
	}
}
