package it.trapanimafia.armi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The days one remembers (phase 29 [AR-35]): on some of them the range, the clays and the gunsmiths are shut, nobody hunts and nothing leaves its case; on the others there is a black ribbon on a stand by the door, and that is all. Which days is written in
 * {@code armi/ricordi.json}, with the dates of the Memoria. No names here and no words of ours about anybody: they are in the Memoria, with their sources. Nothing to earn. Pure, but for the stands and the phone.
 */
final class Ricordi {
	/** A date: which day of which month, of which year (0 for none), where; whether everything of the module is shut. */
	record Ricordo(int mese, int giorno, int anno, String luogo, boolean chiude) {
		int ciclo() {
			return NameDays.cycleDayOf(mese, giorno);
		}

		Component data() {
			Component month = Component.translatable("trapani_mafia.mese." + mese);
			return anno == 0 ? Component.translatable(T + "data", giorno, month) : Component.translatable(T + "data_anno", giorno, month, anno);
		}
	}

	private static final String T = "trapani_mafia.armi.ricordi.";
	private static final List<Ricordo> TUTTI = new ArrayList<>();
	private static final boolean[] CHIUSI = new boolean[CityCalendar.CYCLE];

	static {
		for (JsonElement e : Dati.leggi("ricordi").getAsJsonArray("giorni")) {
			JsonObject o = e.getAsJsonObject();
			Ricordo r = new Ricordo(o.get("mese").getAsInt(), o.get("giorno").getAsInt(), o.has("anno") ? o.get("anno").getAsInt() : 0, o.get("luogo").getAsString(), o.has("chiude") && o.get("chiude").getAsBoolean());
			TUTTI.add(r);
			CHIUSI[r.ciclo()] |= r.chiude;
		}
	}

	private Ricordi() {
	}

	static List<Ricordo> tutti() {
		return List.copyOf(TUTTI);
	}

	/** What is remembered on a day of the game. */
	static List<Ricordo> di(long day) {
		return TUTTI.stream().filter(r -> r.ciclo() == CityCalendar.cycleDay(day)).toList();
	}

	/** Whether everything of the module is shut on a day. */
	static boolean chiuso(long day) {
		return CHIUSI[CityCalendar.cycleDay(day)];
	}

	static Pagina pagina(long day) {
		List<Ricordo> today = di(day);
		if (today.isEmpty()) {
			return null;
		}
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(T + "titolo"));
		for (Ricordo r : today) {
			w.dato(r.data(), r.luogo.isEmpty() ? Component.translatable(T + "ovunque") : Component.literal(r.luogo));
		}
		return w.testo(Component.translatable(T + (chiuso(day) ? "chiuso" : "aperto"))).piccolo(Component.translatable(T + "memoria")).pagina("ricordi");
	}

	static void register() {
		Pagine.register("ricordi", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Ricordi.pagina(Carte.giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
			}
		});
		Usi.on((p, level, pos, state) -> {
			Pagine.mostra(p, "ricordi:");
			return true;
		}, "leggio_ricordo");
		SetUps.register((day, x0, z0, side) -> {
			List<SetUp> out = new ArrayList<>();
			if (Parte.MODULO.acceso() && !di(day).isEmpty()) {
				List<int[]> doors = porte(x0, z0, side);
				if (doors == null) {
					return null;
				}
				for (int[] at : doors) {
					if (at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side) {
						out.add(new SetUp("ricordo/" + at[0] + "/" + at[1], at[0], at[1], 0, 24, () -> leggio(at)).vicino(4));
					}
				}
			}
			return out;
		});
	}

	/** By which doors a stand is put, two steps to the side: the range, the clays, the three gunsmiths; and the way it looks: out to the street. Null while the map of one of them has not been read. */
	static List<int[]> porte(int x0, int z0, int side) {
		List<int[]> out = new ArrayList<>();
		if (Parte.POLIGONO.acceso()) {
			for (Telaio t : new Telaio[] {Sezione.telaio(), Ventobasso.telaio()}) {
				if (t != null) {
					out.add(new int[] {t.x(4, -2), t.z(4, -2), t.way(2)});
				}
			}
		}
		if (Parte.ARMERIE.acceso()) {
			for (Armerie.Bottega b : Armerie.TUTTE) {
				if (b.x() < x0 - 40 || b.x() >= x0 + side + 40 || b.z() < z0 - 40 || b.z() >= z0 + side + 40) {
					continue;
				}
				int[] at = Armerie.fuori(b);
				if (at == null) {
					return null;
				}
				out.add(at);
			}
		}
		return out;
	}

	private static Map<BlockPos, BlockState> leggio(int[] at) {
		Block b = ArrediInterni.all().get("leggio_ricordo");
		if (b == null) {
			return Map.of();
		}
		BlockState s = b.defaultBlockState();
		return Map.of(new BlockPos(at[0], CityTerrain.standY(at[0], at[1]), at[1]), s.hasProperty(HorizontalDirectionalBlock.FACING) ? s.setValue(HorizontalDirectionalBlock.FACING, Direction.from2DDataValue(at[2] + 2 & 3)) : s);
	}

	/** In the morning, to who has something to do with the module: soberly, where and when, and where to read who. */
	static void avvisa(ServerPlayer p, long day) {
		if (!chiuso(day) || Carte.di(p).carte().isEmpty()) {
			return;
		}
		for (Ricordo r : di(day)) {
			if (r.chiude) {
				PhoneService.notify(p, Component.translatable(T + "mittente"), "caccia", r.luogo.isEmpty() ? Component.translatable(T + "sms.marzo") : Component.translatable(T + "sms", r.data(), r.luogo));
				return;
			}
		}
	}
}
