package it.trapanimafia.provincia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.vehicles.Danni;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The garages of the towns that have none on the map (leftover of the seventh phase [NC3-126]): a shed of sheet metal on level free ground by a street, two bays open on the front, one with the lift and a
 * car up on it, one free for whoever comes; a mechanic of the town who works there, mends what is brought to the door, and to whom the tow truck takes what broke down nearby. Where each stands is in
 * {@code officine.json}, written by OfficineTest; where there is no room for one there is none, and one goes to the next town.
 */
public final class Officine {
	/** Where it stands: the column of the left corner of its front for who stands inside and looks out, and the way the front looks: 0 north, 1 east, 2 south, 3 west. */
	public record Officina(String comune, int x, int z, int way) {
	}

	/** How long its front is, how deep it is, in blocks; the columns of the bay that is free, first and last. */
	public static final int FRONTE = 10, FONDO = 8, LIBERA_DA = 1, LIBERA_A = 4;
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
	private static final Map<String, UUID> DI_TURNO = new ConcurrentHashMap<>();
	private static volatile long turno = Long.MIN_VALUE;
	private static Map<String, Officina> all;

	private Officine() {
	}

	static void register() {
		SetUps.register((long day) -> tutte().values().stream().map(o -> new SetUps.SetUp(SetUps.FAR + "officina/" + o.comune, o.x, o.z, 0, 24, () -> blocchi(o))).toList());
		Paesani.register(Officine::lavoro);
		for (Officina o : tutte().values()) {
			Danni.ALTRE.add(punto(o, 2, -3));
		}
		Danni.banco = r -> {
			Officina o = di(Paesani.town(r.id()));
			return o != null && r.id().equals(DI_TURNO.get(o.comune));
		};
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			DI_TURNO.clear();
			turno = Long.MIN_VALUE;
		});
	}

	public static synchronized Map<String, Officina> tutte() {
		if (all == null) {
			Map<String, Officina> out = new TreeMap<>();
			try (InputStream in = Officine.class.getResourceAsStream("/data/trapani_mafia/provincia/officine.json")) {
				if (in != null) {
					for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
						JsonArray v = e.getAsJsonArray();
						out.put(v.get(0).getAsString(), new Officina(v.get(0).getAsString(), v.get(1).getAsInt(), v.get(2).getAsInt(), v.get(3).getAsInt()));
					}
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			all = out;
		}
		return all;
	}

	/** The one of a comune, or null: because the map has one, or because there was no room. */
	public static Officina di(String comune) {
		return comune == null ? null : tutte().get(comune);
	}

	/** A column of it: {@code u} along the front, from its left end for who stands inside and looks out, {@code v} from the front back; {x, z}. */
	static int[] punto(Officina o, int u, int v) {
		int right = o.way + 1 & 3;
		return new int[] {o.x + DX[right] * u - DX[o.way] * v, o.z + DZ[right] * u - DZ[o.way] * v};
	}

	/** The rectangle between two of its columns, whichever way it looks: {x0, z0, x1, z1}. */
	public static int[] tra(Officina o, int u0, int v0, int u1, int v1) {
		int[] a = punto(o, u0, v0), b = punto(o, u1, v1);
		return new int[] {Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])};
	}

	/** Whether the mechanic is there: half past eight to one, half past three to half past six; on Saturday only the morning. Pure. */
	public static boolean aperta(long day, double hour) {
		int week = CityCalendar.weekday(day);
		return week != 6 && !CityCalendar.holiday(day) && (hour >= 8.5 && hour < 13 || week != 5 && hour >= 15.5 && hour < 18.5);
	}

	/** The mechanic of the town who lives nearest is at the bench; where there is none, a workman who has learnt. */
	private static Programme.Duty lavoro(Resident r, long day, double hour) {
		if (r.profession() != Profession.MECCANICO && r.profession() != Profession.OPERAIO || !aperta(day, hour)) {
			return null;
		}
		Officina o = di(Paesani.town(r.id()));
		if (o == null) {
			return null;
		}
		long now = day * 24 + (long) hour;
		if (now != turno) { // looked for again every hour: people move, and die
			turno = now;
			DI_TURNO.clear();
		}
		UUID who = DI_TURNO.get(o.comune);
		if (who == null) {
			Resident best = maestro(o);
			if (best == null) {
				return null;
			}
			DI_TURNO.put(o.comune, who = best.id());
		}
		if (!r.id().equals(who)) {
			return null;
		}
		int[] at = punto(o, (int) (hour * 2) % 3 == 0 ? 4 : 3, 5);
		return new Programme.Duty(Activity.WORK, at[0], at[1]);
	}

	private static Resident maestro(Officina o) {
		for (Profession job : new Profession[] {Profession.MECCANICO, Profession.OPERAIO}) {
			Resident r = Paesani.nearest(job, o.x, o.z, 3_000, q -> o.comune.equals(Paesani.town(q.id())) && q.home() != null);
			if (r != null) {
				return r;
			}
		}
		return null;
	}

	private static BlockState stato(String text) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			throw new IllegalArgumentException(text, e);
		}
	}

	/** All of it, in the world. */
	public static Map<BlockPos, BlockState> blocchi(Officina o) {
		int y = CityTerrain.streetY(o.x, o.z) + 1, way = o.way, left = way + 3 & 3, right = way + 1 & 3;
		String[] names = {"north", "east", "south", "west"};
		Pieces p = new Pieces();
		BlockState low = stato("minecraft:light_gray_concrete"), sheet = stato("trapani_mafia:lamiera_verde"), post = stato("minecraft:gray_concrete"), lamp = stato("minecraft:sea_lantern"), floor = stato("minecraft:gray_carpet");
		for (int u = 0; u < FRONTE; u++) {
			for (int v = 0; v < FONDO; v++) {
				int[] at = punto(o, u, v);
				boolean side = u == 0 || u == FRONTE - 1, back = v == FONDO - 1, front = v == 0, wall = side || back || front;
				boolean pillar = front && (side || u == 5);
				p.add(!wall && (v == 2 || v == 5) && (u == 2 || u == 7) ? lamp : sheet, at[0], y + 4, at[1]);
				for (int k = 0; k < 4 && wall; k++) {
					if (front && !pillar && k < 3) {
						continue; // the two bays, open: the shutters are rolled up
					}
					boolean pane = (side && (v == 2 || v == 3 || v == 5) || back && (u == 4 || u == 5)) && k == 2;
					if (pane) {
						p.add(stato("minecraft:light_gray_stained_glass"), at[0], y + k, at[1]);
					} else {
						p.add(pillar ? post : k == 0 ? low : sheet, at[0], y + k, at[1]);
					}
				}
				if (!wall) {
					p.add(floor, at[0], y, at[1]);
					for (int k = 1; k < 4; k++) { // nothing grows in there
						p.add(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), at[0], y + k, at[1]);
					}
				}
			}
		}
		// in one bay the lift with somebody's car; along the back the bench, the tyres, the air; the trolley and the jack where they were left
		Object[][] things = {{"ponte_auto", 6, 4, 0, way}, {"rastrelliera_gomme", 1, 6, 0, way}, {"banco_morsa", 3, 6, 0, way}, {"compressore_officina", 6, 6, 0, way}, {"pannello_attrezzi", 3, 6, 2, way},
				{"carrello_attrezzi", 5, 3, 0, left}, {"cric_carrello", 1, 4, 0, right}, {"estintore", 8, 6, 1, way}, {"orologio_parete", 6, 6, 2, way}, {"insegna_officina", 3, -1, 3, way}, {"pila_gomme", 0, -1, 0, way}};
		for (Object[] t : things) {
			int[] at = punto(o, (int) t[1], (int) t[2]);
			p.add((String) t[0], at[0], y + (int) t[3], at[1], (int) t[4]);
		}
		assert names.length == 4;
		return p.blocks();
	}

	/** The columns inside and just before it one could walk on, for the checks. */
	static List<int[]> dentro(Officina o) {
		List<int[]> out = new ArrayList<>();
		for (int u = 1; u < FRONTE - 1; u++) {
			for (int v = -1; v < FONDO - 1; v++) {
				out.add(punto(o, u, v));
			}
		}
		return out;
	}
}
