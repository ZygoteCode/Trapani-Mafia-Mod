package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The yards of the wineries and of the oil mills (phase 20 [PV-20, PV-21]): the tanks, the weighbridge, the board; in the season the bins of grapes and of olives, the tractors that wait along
 * the road, who weighs, who unloads, the growers who argue about the price. The winery closes at seven, the mill works into the night, because the olives do not wait.
 */
public final class Opifici implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.opifici.";

	private Opifici() {
	}

	static void register() {
		SetUps.register((SetUps.Around) Opifici::cose);
		Paesani.register(Opifici::turno);
		DialogueOptions.register(new Opifici());
		Soste.register(Opifici::coda);
	}

	/** The tractors that wait along the road before each, on a day of the season. */
	public static List<Soste.Sosta> coda(long day) {
		List<Soste.Sosta> out = new ArrayList<>();
		for (Opificio o : Opificio.tutti()) {
			if (raccoglie(o, day)) {
				// three behind the stop, each in its own hours: the queue moves on
				for (int k = 0; k < o.coda().size(); k++) {
					Opificio.Posto at = o.coda().get(k);
					int h = CityHash.at(o.x() + k, o.z(), (int) (0x7AC + day));
					double from = 8 + k * 1.4 + h % 60 / 60.0;
					out.add(new Soste.Sosta(VehicleType.TRATTORE, h % VehicleType.COLORS, at.x(), at.z(), at.yaw(), false, "", from, from + 2.6));
					out.add(new Soste.Sosta(VehicleType.TRATTORE, (h >> 4) % VehicleType.COLORS, at.x(), at.z(), at.yaw(), false, "", from + 7, from + 9.4));
				}
			}
		}
		return out;
	}

	static Filiera filiera(Opificio o) {
		return Filiera.di(o.cosa().equals("cantina") ? "vino" : o.cosa().equals("segheria") ? "marmo" : "olio");
	}

	/** From when to when it is open in its season. */
	public static double chiude(Opificio o) {
		return o.cosa().equals("cantina") ? 19 : o.cosa().equals("segheria") ? 16.5 : 23.5;
	}

	/** Whether what it works is being gathered on a day: only then there are loads to bring. Both sides. */
	public static boolean raccoglie(Opificio o, long day) {
		return !o.cosa().equals("segheria") && filiera(o).alLavoro(day);
	}

	/** Whether loads are taken now. Both sides. */
	public static boolean aperto(Opificio o, long day, double hour) {
		return (o.cosa().equals("segheria") ? CityCalendar.weekday(day) < 5 : filiera(o).lavora(day)) && CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && hour >= 7.5 && hour < chiude(o);
	}

	// ------------------------------------------------------------------ the yard

	/** What stands in the yards of a square of the world. */
	public static List<SetUps.SetUp> cose(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Opificio o : Opificio.tutti()) {
			if (o.x() >= x0 && o.x() < x0 + side && o.z() >= z0 && o.z() < z0 + side) {
				out.addAll(cortile(o, day));
			}
		}
		return out;
	}

	/** What stands in one: the large things first, each where it finds room. */
	public static List<SetUps.SetUp> cortile(Opificio o, long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		if (o.cosa().equals("segheria")) { // the same all the year round
			// the saw and the blocks at one end, then the easel with room about it, the rack and the skip at the other: of the length of the yard, in hundredths
			String[] pieces = {"telaio_multilame", "blocco_marmo", "blocco_marmo", "rastrelliera_lastre", Marmo.CAVALLETTO, "cassone_scarti", "insegna_segheria", "cartello_dpi"};
			int[][] where = {{0, 20}, {24, 46}, {24, 46}, {82, 92}, {56, 64}, {82, 92}, {70, 100}, {40, 60}};
			for (int n = 0; n < pieces.length; n++) {
				out.add(uno(o, pieces[n], n, 0, 24, where[n][0], where[n][1]));
			}
			return out;
		}
		boolean wine = o.cosa().equals("cantina"), season = filiera(o).alLavoro(day);
		String[] always = wine ? new String[] {"tino_inox", "tino_inox", "insegna_cantina"} : new String[] {"macina_frantoio", "insegna_frantoio", "pressa_frantoio", "fusto_olio"};
		String[] now = wine ? new String[] {"pesa_ponte", "colonnina_pesa", "cassone_uva_bianca", "cassone_uva_nera", "cassone_uva_bianca", "cassetta_vendemmia_bianca", "cassetta_vendemmia_nera", "cassetta_vendemmia_bianca"}
				: new String[] {"colonnina_pesa", "fusto_olio", "cassetta_olive", "cassetta_olive", "cassetta_olive", "cassetta_olive", "faro_cortile", "faro_cortile"};
		int n = 0;
		for (String piece : always) {
			out.add(uno(o, piece, n++, 0, 24));
		}
		for (String piece : season ? now : new String[0]) {
			out.add(uno(o, piece, n++, 6.5, chiude(o) + 0.3));
		}
		return out;
	}

	private static SetUps.SetUp uno(Opificio o, String piece, int n, double from, double to) {
		return uno(o, piece, n, from, to, 0, 100);
	}

	/** One piece, between two hundredths of the longer side of the yard; anywhere, when there it does not fit. */
	private static SetUps.SetUp uno(Opificio o, String piece, int n, double from, double to, int first, int last) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		// the board looks at the road; the rest where it fits, always tried in the same order
		boolean board = piece.startsWith("insegna");
		int toRoad = Math.abs(o.arrivoX() - o.x() - o.largo() / 2.0) > Math.abs(o.arrivoZ() - o.z() - o.lungo() / 2.0) ? o.arrivoX() > o.x() + o.largo() / 2.0 ? 1 : 3 : o.arrivoZ() > o.z() + o.lungo() / 2.0 ? 2 : 0;
		for (int k = 0; k < 46; k++) {
			boolean along = o.lungo() >= o.largo();
			int a = k < 34 ? first : 0, b = k < 34 ? last : 100, side = along ? o.lungo() : o.largo(), low = side * a / 100, room = Math.max(1, side * b / 100 - low);
			int h = CityHash.at(o.x() + n * 13, o.z() + k, 0x0F1), x = o.x() + (along ? h % o.largo() : low + h % room), z = o.z() + (along ? low + (h >> 7) % room : (h >> 7) % o.lungo()), way = board ? toRoad : h >> 14 & 3;
			places.add(() -> new Pieces().add(piece, x, CityTerrain.streetY(x, z) + 1, z, way).blocks());
		}
		return new SetUps.SetUp(SetUps.FAR + "opificio/" + o.comune() + "/" + o.cosa() + "/" + n, o.x(), o.z(), from, to, places.getFirst(), places.subList(1, places.size()));
	}

	// ------------------------------------------------------------------ who is there

	/** Three of the town work there in the season, the workmen who live nearest; and the farmers come with what they have picked. */
	private static Programme.Duty turno(Resident r, long day, double hour) {
		boolean hand = r.profession() == Profession.OPERAIO || r.profession() == Profession.DISOCCUPATO, farmer = r.profession() == Profession.CONTADINO;
		if (!hand && !farmer || hour < 7.5 || hour >= 23.5) {
			return null;
		}
		String town = Paesani.town(r.id());
		if (town == null) {
			return null;
		}
		for (String what : new String[] {"cantina", "frantoio", "segheria"}) {
			Opificio o = Opificio.di(town, what);
			if (what.equals("segheria") && farmer || o == null || !aperto(o, day, hour)) {
				continue;
			}
			long roll = Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ o.x()), 1000L);
			int cx = o.lavoroX(), cz = o.lavoroZ();
			if (hand && roll < 45 && Math.hypot(r.home().doorX() - cx, r.home().doorZ() - cz) < 4_000) {
				return new Programme.Duty(Activity.WORK, cx, cz);
			}
			double at = (what.equals("cantina") ? 10.4 : 17) + Math.floorMod(CityHash.mix(r.id().getMostSignificantBits() ^ day * 31), 100L) / 100.0 * 4;
			if (farmer && Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 97), 100L) < 34 && hour >= at && hour < at + 1.2) {
				return new Programme.Duty(Activity.MARKET, cx, cz);
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ what they say of the year

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String town = Paesani.town(r.id());
		if (town != null && r.profession() == Profession.CONTADINO && npc.distanceTo(p) <= 8 && !Filiera.del(town).isEmpty()) {
			out.add(new DialogueOptions.Option("annata", Component.translatable(KEY + "opzione"), 32));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String town = id.equals("annata") ? Paesani.town(r.id()) : null;
		if (town == null) {
			return null;
		}
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		// of what is being gathered now, or of what the town lives on most
		Filiera f = Filiera.del(town).stream().filter(q -> q.alLavoro(day)).findFirst().orElse(Filiera.del(town).getFirst());
		double year = f.annata(day);
		String key = KEY + "annata." + (year > 1.08 ? "buona" : year < 0.92 ? "magra" : "giusta") + "." + r.identity().index() % 3;
		String price = String.format(java.util.Locale.ITALY, "%.2f €", f.quota(day) / 100.0);
		return DialogueOptions.Reply.of(new Spoken(ModLang.text(ModLang.SICILIAN, key, ModLang.text(ModLang.SICILIAN, KEY + "cosa." + f.id()), price), ModLang.text(ModLang.ITALIAN, key, ModLang.text(ModLang.ITALIAN, KEY + "cosa." + f.id()), price),
				ModLang.text(ModLang.ENGLISH, key, ModLang.text(ModLang.ENGLISH, KEY + "cosa." + f.id()), price), "comune"));
	}

	/** The towns that gather something on a day, for the words of the papers. */
	static List<Comuni.Profilo> paesi(Filiera f) {
		return f.comuni().keySet().stream().map(Comuni::of).toList();
	}
}
