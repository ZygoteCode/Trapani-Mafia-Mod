package it.trapanimafia.provincia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.provincia.CaseAntiche.Vecchia;
import it.trapanimafia.world.guide.Facciate.Colonna;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.MuroBlock;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.live.Pieces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * An old house as it is found and as it becomes, block by block (phase 20 [PV-17]). In ruin the rooms are empty, the rubble lies on the ground floor, the roof is open in a place and
 * the plaster falls off the front; then the rubble goes, the roof is closed, the lamps and the bathroom are back, and at the end the front has the colour that was chosen and the rooms
 * their furniture. Everything that is taken away is written down as it was, so that nothing of the house is lost, whatever happens to the works. What somebody has put there meanwhile
 * stays.
 */
public final class Restauro {
	/** Where the blocks are looked at and changed: the game, or the town of a test. */
	public interface Mondo {
		BlockState guarda(BlockPos at);

		void metti(BlockPos at, BlockState state);
	}

	/** A block that was somewhere. */
	public record Posto(long dove, BlockState era) {
		static final Codec<Posto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("p").forGetter(Posto::dove), BlockState.CODEC.fieldOf("s").forGetter(Posto::era)).apply(i, Posto::new));
	}

	/** How far the works are in the blocks: in ruin, cleared, with its roof, with lamps and water, finished. */
	public static final int ROVINA = 0, SGOMBRA = 1, COPERTA = 2, ALLACCIATA = 3, FINITA = 4;

	/**
	 * A house as it has been left.
	 *
	 * @param fatto   how far it is; {@code colore} the paint of the front, -1 before the end
	 * @param mobili  what stood in the rooms; {@code tetto} the piece of roof that has fallen in; {@code muri} the plaster of the front as it was; {@code macerie} where the rubble lies
	 */
	public record Stato(int fatto, int colore, List<Posto> mobili, List<Posto> tetto, List<Posto> muri, List<Long> macerie) {
		static final Codec<Stato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("fatto").forGetter(Stato::fatto), Codec.INT.optionalFieldOf("colore", -1).forGetter(Stato::colore),
				Posto.CODEC.listOf().fieldOf("mobili").forGetter(Stato::mobili), Posto.CODEC.listOf().fieldOf("tetto").forGetter(Stato::tetto), Posto.CODEC.listOf().fieldOf("muri").forGetter(Stato::muri),
				Codec.LONG.listOf().fieldOf("macerie").forGetter(Stato::macerie)).apply(i, Stato::new));
	}

	/** What is of the house itself and not of who lived there. */
	private static final List<String> STRUTTURA = List.of("@", "minecraft:", "tramezzo", "pavimento_", "marmo_", "cotto_", "graniglia_", "volta", "porta_", "ringhiera_", "ascensore", "scala_", "intonaco_");
	/** What comes back with the pipes and the wires. */
	private static final List<String> IMPIANTI = List.of("plafoniera", "lampadario", "wc", "lavabo", "vasca", "doccia", "bidet", "specchio_bagno", "asciugamano", "cucina_", "frigorifero", "termosifone", "lavatrice", "serbatoio_", "antenna_");
	/** How many heaps of rubble there are to carry out. */
	static final int MUCCHI = Rinascita.CARRIOLE;

	private Restauro() {
	}

	/** The plaster a town allows, by number. */
	public static Block colore(int k) {
		return switch (Math.floorMod(k, Rinascita.COLORI)) {
			case 0 -> Materiali.INTONACO_BIANCO;
			case 1 -> Materiali.INTONACO_CREMA;
			case 2 -> Materiali.INTONACO_OCRA;
			case 3 -> Materiali.INTONACO_ROSA;
			case 4 -> Materiali.INTONACO_SIENA;
			default -> Materiali.INTONACO_PAGLIERINO;
		};
	}

	private static boolean of(List<String> kinds, String name) {
		String plain = name.startsWith("trapani_mafia:") ? name.substring(14) : name;
		return kinds.stream().anyMatch(plain::startsWith);
	}

	private static String name(BlockState s) {
		return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	/** Whether a block is plaster a painter can paint over, or bare tufa a mason can plaster; the cut stone of a palace stays as it is. */
	private static boolean intonaco(BlockState s) {
		String n = name(s);
		return s.getBlock() instanceof MuroBlock && (n.startsWith("intonaco_") || n.startsWith("graffiato_") || n.equals("cemento_facciata") || n.equals("tufo"));
	}

	/** Another plaster in the place of one, lined inside as it was. */
	private static BlockState come(Block paint, BlockState was) {
		BlockState out = paint.defaultBlockState();
		for (Property<?> p : was.getProperties()) {
			out = copy(out, was, p);
		}
		return out;
	}

	private static <T extends Comparable<T>> BlockState copy(BlockState to, BlockState from, Property<T> p) {
		return to.hasProperty(p) ? to.setValue(p, from.getValue(p)) : to;
	}

	// ------------------------------------------------------------------ in ruin

	/** Leaves a house as nobody has touched it for thirty years, and says what there was. The data are those its town is numbered in ({@link CaseAntiche#dati}). */
	public static Stato rovina(Mondo world, CityRepository.Loaded data, Vecchia v) {
		int b = v.fronte().edificio(), li = v.fronte().lotto(), ground = v.fronte().livello();
		House house = Houses.of(data.data(), data.index(), b);
		List<Posto> things = new ArrayList<>(), roof = new ArrayList<>(), plaster = new ArrayList<>();
		List<BlockPos> floor = new ArrayList<>();
		int high = ground;
		for (Interior in : house.lot(li).inside()) {
			for (int z = in.plot.z0; z < in.plot.z0 + in.plot.h; z++) {
				for (int x = in.plot.x0; x < in.plot.x0 + in.plot.w; x++) {
					if (!in.plot.room(x, z)) {
						continue;
					}
					int column = in.column(x, z);
					for (int y = in.blocks.top; y >= 1; y--) {
						String is = in.blocks.get(column, y);
						if (is != null && !of(STRUTTURA, is)) {
							BlockPos at = new BlockPos(x, ground + y, z);
							BlockState there = world.guarda(at);
							if (!there.isAir() && is.startsWith("trapani_mafia:" + name(there))) {
								things.add(new Posto(at.asLong(), there));
								world.metti(at, Blocks.AIR.defaultBlockState());
							}
						}
					}
					high = Math.max(high, ground + in.blocks.top);
					BlockPos foot = new BlockPos(x, ground + 1, z);
					if (world.guarda(foot).isAir() && world.guarda(foot.above()).isAir() && world.guarda(foot.below()).isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, foot.below())) {
						floor.add(foot);
					}
				}
			}
		}
		tetto(world, house.lot(li).inside(), v, ground, high + 9, roof);
		// the front: patches where it has come off, the larger ones low down where the damp is
		for (Colonna c : v.fronte().colonne()) {
			for (int y = 1; y <= v.fronte().alto(); y++) {
				BlockPos at = new BlockPos(c.muroX(), ground + y, c.muroZ());
				BlockState there = world.guarda(at);
				if (!intonaco(there) || y == 1 && name(there).equals("tufo")) {
					continue; // the foot of a house stays of stone
				}
				plaster.add(new Posto(at.asLong(), there));
				int along = c.muroX() + c.muroZ(), noise = (CityHash.at(along >> 1, ground + y >> 1, 0x1E1) % 100 + CityHash.at(along, ground + y, 0x1E2) % 40) - y * 3;
				if (noise > 62) {
					world.metti(at, come(Materiali.INTONACO_SCROSTATO, there));
				}
			}
		}
		return new Stato(ROVINA, -1, List.copyOf(things), List.copyOf(roof), List.copyOf(plaster), macerie(world, v, floor));
	}

	/** A hole in the roof, over a room and not over the stairs: three steps wide, with the sky in it. */
	private static void tetto(Mondo world, Interior[] wings, Vecchia v, int ground, int from, List<Posto> out) {
		Interior in = wings[0];
		int best = Integer.MIN_VALUE, hx = 0, hz = 0;
		for (int z = in.plot.z0 + 1; z < in.plot.z0 + in.plot.h - 1; z++) {
			for (int x = in.plot.x0 + 1; x < in.plot.x0 + in.plot.w - 1; x++) {
				int room = 0;
				for (int dz = -1; dz <= 1; dz++) {
					for (int dx = -1; dx <= 1; dx++) {
						room += in.plot.room(x + dx, z + dz) ? 1 : 0;
					}
				}
				int score = room * 100 + CityHash.at(x, z, (int) v.fronte().seme()) % 90;
				if (score > best) {
					best = score;
					hx = x;
					hz = z;
				}
			}
		}
		if (best < 500) {
			return; // too narrow for it
		}
		for (int dz = -1; dz <= 1; dz++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (!in.plot.room(hx + dx, hz + dz) || Math.abs(dx) + Math.abs(dz) == 2 && CityHash.at(hx + dx, hz + dz, 0x1E3) % 3 != 0) {
					continue;
				}
				List<Posto> column = new ArrayList<>();
				boolean inside = false;
				for (int y = from; y > ground + 1; y--) {
					BlockPos at = new BlockPos(hx + dx, y, hz + dz);
					BlockState there = world.guarda(at);
					if (there.isAir()) {
						if (!column.isEmpty()) {
							inside = true;
							break;
						}
						continue;
					}
					column.add(new Posto(at.asLong(), there));
					if (column.size() > 4) {
						break; // a wall under it, or the cabin of the stairs
					}
				}
				if (inside) {
					for (Posto p : column) {
						world.metti(BlockPos.of(p.dove()), Blocks.AIR.defaultBlockState());
					}
					out.addAll(column);
				}
			}
		}
	}

	/** The heaps on the ground floor: not on each other, and not where one comes in. */
	private static List<Long> macerie(Mondo world, Vecchia v, List<BlockPos> floor) {
		Colonna door = v.fronte().ingresso();
		List<BlockPos> free = new ArrayList<>(floor);
		free.removeIf(p -> Math.abs(p.getX() - door.muroX()) + Math.abs(p.getZ() - door.muroZ()) < 3);
		free.sort(java.util.Comparator.comparingInt(p -> CityHash.at(p.getX(), p.getZ(), 0x1E4)));
		List<Long> out = new ArrayList<>();
		for (int near = 2; near >= 1 && out.size() < MUCCHI; near--) {
			for (BlockPos p : free) {
				int least = near;
				if (out.size() < MUCCHI && out.stream().map(BlockPos::of).allMatch(q -> Math.max(Math.abs(q.getX() - p.getX()), Math.abs(q.getZ() - p.getZ())) >= least)) {
					out.add(p.asLong());
					int h = CityHash.at(p.getX(), p.getZ(), 0x1E5);
					world.metti(p, new Pieces().add(h % 3 == 0 ? "macerie_tetto" : "macerie_muro", p.getX(), p.getY(), p.getZ(), h >> 4 & 3).blocks().get(p));
				}
			}
		}
		return List.copyOf(out);
	}

	// ------------------------------------------------------------------ the works

	/** How many heaps are still in the house. */
	public static int restano(Function<BlockPos, BlockState> world, Stato s) {
		return (int) s.macerie().stream().filter(p -> macerie(world.apply(BlockPos.of(p)))).count();
	}

	static boolean macerie(BlockState s) {
		return name(s).startsWith("macerie_");
	}

	/** Takes a house as far as it has to be, forward only, with the paint of the front when it is finished. */
	public static Stato porta(Mondo world, Stato s, int to, int paint) {
		if (to >= SGOMBRA && s.fatto() < SGOMBRA) {
			for (long p : s.macerie()) {
				if (macerie(world.guarda(BlockPos.of(p)))) {
					world.metti(BlockPos.of(p), Blocks.AIR.defaultBlockState());
				}
			}
		}
		if (to >= COPERTA && s.fatto() < COPERTA) {
			rimetti(world, s.tetto(), n -> true);
		}
		if (to >= ALLACCIATA && s.fatto() < ALLACCIATA) {
			rimetti(world, s.mobili(), n -> of(IMPIANTI, n));
		}
		if (to >= FINITA && s.fatto() < FINITA) {
			rimetti(world, s.mobili(), n -> true);
			for (Posto p : s.muri()) {
				BlockPos at = BlockPos.of(p.dove());
				if (intonaco(world.guarda(at))) {
					world.metti(at, come(colore(paint), p.era()));
				}
			}
		}
		return to <= s.fatto() ? s : new Stato(to, to >= FINITA ? paint : -1, s.mobili(), s.tetto(), s.muri(), s.macerie());
	}

	/** Puts back what was there, from the ground up, where nobody has put anything else. */
	private static void rimetti(Mondo world, List<Posto> what, java.util.function.Predicate<String> which) {
		for (Posto p : what.stream().sorted(java.util.Comparator.comparingInt(q -> BlockPos.getY(q.dove()))).toList()) {
			BlockPos at = BlockPos.of(p.dove());
			if (which.test(name(p.era())) && world.guarda(at).canBeReplaced()) {
				world.metti(at, p.era());
			}
		}
	}

	/** Puts back everything as it was before the ruin, for a house that begins again from there. */
	static void comEra(Mondo world, Stato s) {
		porta(world, s, ALLACCIATA, 0);
		rimetti(world, s.mobili(), n -> true);
		for (Posto p : s.muri()) {
			if (intonaco(world.guarda(BlockPos.of(p.dove())))) {
				world.metti(BlockPos.of(p.dove()), p.era());
			}
		}
	}

	/** How far the blocks have to be for what the province says of a house. */
	static int fase(Rinascita.Fase f) {
		return switch (f) {
			case LIBERA, PROGETTO, SGOMBERO -> ROVINA;
			case TETTO -> SGOMBRA;
			case IMPIANTI -> COPERTA;
			case FINITURE -> ALLACCIATA;
			case FINITA -> FINITA;
		};
	}

	static Direction facing(int way) {
		return Pieces.way(way);
	}
}
