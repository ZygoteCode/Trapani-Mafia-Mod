package it.trapanimafia.armi;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.guide.Guida;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Never on New Year's Eve (phase 29 [AR-34]): what goes up comes down, and every year the towns say so on a stand in the square. An idea always comes to somebody, on the phone, towards eight; one says no, and the next morning the neighbours know. Whoever does
 * it all the same hears nothing at all, and has a patrol under the balcony before the toast. Pure rules; the rest on the server thread.
 */
final class Capodanno {
	private static final String T = "trapani_mafia.armi.capodanno.";
	/** For how long the licences sleep afterwards. */
	static final int DORME = 2 * CityCalendar.CYCLE;
	private static final Oggi COMUNE = new Oggi("armi_capodanno_comune"), IDEA = new Oggi("armi_capodanno_idea"), NO = new Oggi("armi_capodanno_no"), GRAZIE = new Oggi("armi_capodanno_grazie");

	private Capodanno() {
	}

	/** From ten in the evening of the last day to two in the morning of the first. Pure. */
	static boolean notte(long day, double hour) {
		int c = CityCalendar.cycleDay(day);
		return c == CityCalendar.CYCLE - 1 && hour >= 22 || c == 0 && hour < 2;
	}

	static boolean adesso(ServerPlayer p) {
		return notte(Carte.giorno(p), Carte.ora(p));
	}

	/** On which days the towns put out their stand. */
	static boolean avvisi(long day) {
		int c = CityCalendar.cycleDay(day);
		return c >= CityCalendar.CYCLE - 2 || c == 0;
	}

	static Pagina avviso() {
		return new Pagina.Penna().titolo(Component.translatable(T + "avviso")).testo(Component.translatable(T + "avviso.testo")).piccolo(Component.translatable(T + "avviso.nota")).pagina("capodanno/avviso");
	}

	/** Somebody has had an idea. {@code said} once one has answered. */
	static Pagina idea(String friend, boolean said) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(T + "idea")).testo(Component.translatable(T + "idea.testo", friend));
		if (said) {
			return w.buono(Component.translatable(T + "idea.detto")).pagina("capodanno/idea");
		}
		return w.tasto(Component.translatable(T + "idea.no"), "capodanno:no").tasto(Component.translatable(T + "idea.boh"), "capodanno:boh").pagina("capodanno/idea");
	}

	static void register() {
		NewsDesk.addSpecial(day -> Parte.MODULO.acceso() && CityCalendar.cycleDay(day) == CityCalendar.CYCLE - 1 ? "trapani_mafia.news.special.capodanno_colpi" : null);
		Usi.on((p, level, pos, state) -> {
			Pagine.mostra(p, "capodanno:avviso");
			return true;
		}, "avviso_capodanno");
		Pagine.register("capodanno", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return about.equals("avviso") ? avviso() : idea(amico(p), NO.getOrDefault(p.getUUID(), -1L) == Carte.giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				long day = Carte.giorno(p);
				if (about.equals("avviso") || NO.getOrDefault(p.getUUID(), -1L) == day) {
					return;
				}
				if (action.equals("no")) {
					NO.put(p.getUUID(), day);
				} else if (action.equals("boh")) {
					Pagine.chiudi(p);
					p.sendSystemMessage(Component.translatable(T + "idea.boh.dopo").withStyle(ChatFormatting.YELLOW));
				}
			}
		});
		SetUps.register((day, x0, z0, side) -> {
			List<SetUp> out = new ArrayList<>();
			if (Parte.MODULO.acceso() && avvisi(day)) {
				for (Comuni.Profilo town : Comuni.all()) {
					int[] middle = Piazze.centro(town.id());
					if (middle == null || middle[0] < x0 - MUNICIPIO || middle[0] >= x0 + side + MUNICIPIO || middle[1] < z0 - MUNICIPIO || middle[1] >= z0 + side + MUNICIPIO) {
						continue;
					}
					int[] at = municipio(middle);
					if (at == null) {
						return null;
					}
					if (at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side) {
						out.add(new SetUp("capodanno/" + town.id(), at[0], at[1], 0, 24, () -> cavalletto(at[0], at[1])).vicino(9));
					}
				}
			}
			return out;
		});
	}

	/** How far from the middle of a town its town hall may be. */
	private static final int MUNICIPIO = 900;

	/** Before the door of the town hall, a few steps to the side; the middle of the town where the map has none; null while that map has not been read. */
	static int[] municipio(int[] middle) {
		CityRepository.Loaded l = CityRepository.ready(middle[0], middle[1]);
		if (l == null) {
			return null;
		}
		return it.trapanimafia.world.guide.Luoghi.vicini(l, middle[0], middle[1], MUNICIPIO, k -> k == PoiKind.TOWNHALL).stream().findFirst().map(p -> {
			int[] door = Guida.door(l, p);
			return new int[] {door[0] + 3, door[1] + 1};
		}).orElse(middle);
	}

	private static Map<BlockPos, BlockState> cavalletto(int x, int z) {
		Map<BlockPos, BlockState> out = new LinkedHashMap<>();
		if (ArrediInterni.all().get("avviso_capodanno") instanceof MultiArredoBlock m) {
			BlockPos foot = new BlockPos(x, CityTerrain.standY(x, z), z);
			for (int part = 0; part < m.parts(); part++) {
				out.put(m.partPos(foot, Direction.SOUTH, part), m.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH).setValue(m.partProperty(), part));
			}
		}
		return out;
	}

	/** Who has the idea: a friend who takes things lightly, or a cousin one does not have. */
	private static String amico(ServerPlayer p) {
		var census = ResidentsFeature.census();
		Resident r = census == null ? null : census.residents().stream().filter(x -> x.alive && x.identity().age() >= 24 && x.relationOrNull(p.getUUID()) != null && x.relationOrNull(p.getUUID()).knowsName && x.relationOrNull(p.getUUID()).affinity >= 10
				&& !x.identity().traits().contains("ONESTO")).min(Comparator.comparingInt(x -> -x.relationOrNull(p.getUUID()).affinity)).orElse(null);
		return r == null ? "Totò" : r.identity().firstName();
	}

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p, long day, double hour) {
		if (!Parte.MODULO.acceso()) {
			return;
		}
		int c = CityCalendar.cycleDay(day);
		if (c == CityCalendar.CYCLE - 2 && hour >= 18 && hour < 22 && COMUNE.getOrDefault(p.getUUID(), -1L) != day) {
			COMUNE.put(p.getUUID(), day);
			PhoneService.notify(p, Component.translatable(T + "comune"), "comune", Component.translatable(T + "sms.comune"));
		} else if (c == CityCalendar.CYCLE - 1 && hour >= 20 && hour < 23.5 && !Carte.di(p).armi().isEmpty() && IDEA.getOrDefault(p.getUUID(), -1L) != day) {
			IDEA.put(p.getUUID(), day);
			PhoneService.notify(p, Component.literal(amico(p)), "amici", Component.translatable(T + "sms.idea"));
			Pagine.mostra(p, "capodanno:idea");
		} else if (c == 0 && hour >= 9 && hour < 14 && NO.getOrDefault(p.getUUID(), -1L) == day - 1 && GRAZIE.getOrDefault(p.getUUID(), -1L) != day) {
			GRAZIE.put(p.getUUID(), day);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
			PhoneService.notify(p, Component.translatable(T + "condominio"), "vicini", Component.translatable(T + "sms.grazie"));
		}
	}

	/** Somebody has let go in a town on that night: thirty telephones at once. */
	static void sparo(ServerPlayer p) {
		long day = Carte.giorno(p);
		JusticeService.report(p, CrimeKind.SPARO_VIETATO.id(), CrimeKind.SPARO_VIETATO.severity(), 6, false);
		Carte.salva(p, Carte.di(p).sospendi(day + DORME));
		p.sendSystemMessage(Component.translatable(T + "sparo").withStyle(ChatFormatting.RED));
	}
}
