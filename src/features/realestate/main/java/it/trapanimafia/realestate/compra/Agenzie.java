package it.trapanimafia.realestate.compra;

import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The agencies of the city (phase 21 [CI-37]): five, all invented, some that tell you everything and some that forget to. Each has a window with its homes on a street of the new city, somebody at
 * the door in the hours it is open, and the votes of who has bought from it; who has bought gives one too. Server thread, but for the search of the places.
 */
public final class Agenzie {
	private static final String K = "trapani_mafia.agenzia.";

	/** @param onesta from 0 to 100: how much it says of what is wrong with a home; {@code presso} the place of the city near which it is */
	public record Agenzia(String nome, String chi, int onesta, int x, int z) {
	}

	/** Which they are, when they are open, where they stand: all that needs no server. */
	public static final class Elenco {
		private Elenco() {
		}

		/** In the order of {@link Immobile#AGENZIE}. */
		public static final List<Agenzia> TUTTE = List.of(new Agenzia(Immobile.AGENZIE.get(0), "Loredana", 92, 620, -190), new Agenzia(Immobile.AGENZIE.get(1), "Gaspare", 64, 1_180, 140),
				new Agenzia(Immobile.AGENZIE.get(2), "Nuccia", 81, 1_650, -130), new Agenzia(Immobile.AGENZIE.get(3), "Totuccio", 27, 330, 220), new Agenzia(Immobile.AGENZIE.get(4), "Enza", 48, 1_350, -560));

		/** Nine to one and four to half past seven, never on a Sunday. Pure. */
		public static boolean aperta(long day, double hour) {
			return CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && (hour >= 9 && hour < 13 || hour >= 16 && hour < 19.5);
		}

		public static SetUps.SetUp vetrina(int n, Fronte f) {
			return f.allestisce("agenzia/" + n, 1, (at, y) -> new Pieces().add("vetrina_annunci", at.x(), y, at.z(), f.verso()));
		}

		/** The nearest front to each place with a shop nobody knows the name of, or with nothing at all: never where the map has a business. Any thread. */
		public static List<Fronte> cerca(CityRepository.Loaded city) {
			List<Fronte> out = new ArrayList<>();
			for (Agenzia a : TUTTE) {
				Facciate.del(city, (x, z) -> "trapani", a.x - 150, a.z - 150, 300).stream().filter(f -> f.luogo() == null && !f.vicine(1).isEmpty())
						.min(Comparator.comparingDouble(f -> Math.hypot(f.ingresso().x() - a.x, f.ingresso().z() - a.z) + (f.bottega() ? 0 : 90))).ifPresent(out::add);
			}
			return List.copyOf(out);
		}

		/** The average of its votes, from one to five: what people say of it, with the votes of the players. Pure. */
		public static double voto(int n, List<Integer> players) {
			double sum = (1.6 + TUTTE.get(n).onesta * 0.032) * 24;
			for (int v : players) {
				sum += v * 3;
			}
			return sum / (24 + 3 * players.size());
		}
	}

	private static final DelMondo<Map<String, List<Integer>>> VOTI = new DelMondo<>("voti_agenzie", Codec.unboundedMap(Codec.STRING, Codec.INT.listOf()), Map.of());
	/** Who may still give a vote, and to which. */
	private static final DelMondo<Map<String, String>> DA_VOTARE = new DelMondo<>("voti_agenzie_da_dare", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static volatile List<Fronte> sedi;
	private static volatile boolean chieste;

	private Agenzie() {
	}

	static void register() {
		SetUps.register(day -> {
			List<SetUps.SetUp> out = new ArrayList<>();
			List<Fronte> at = sedi();
			for (int n = 0; n < at.size(); n++) {
				out.add(Elenco.vetrina(n, at.get(n)));
			}
			return out;
		});
		Tocco.on((p, city, pos, state) -> {
			int n = vicina(pos.getX(), pos.getZ());
			if (n >= 0) {
				Pagine.mostra(p, "agenzia:" + n);
			}
			return n >= 0;
		}, "vetrina_annunci");
		Pagine.register("agenzia", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return about.matches("[0-4]") ? scheda(p, Integer.parseInt(about)) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.startsWith("scheda:")) {
					Acquisti.scheda(p, action.substring(7));
					Pagine.apri(p, "compra");
				} else if (action.matches("voto:[1-5]") && about.matches("[0-4]")) {
					vota(p, Integer.parseInt(about), action.charAt(5) - '0');
				}
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 13) {
				long clock = level.getOverworldClockTime();
				List<Fronte> at = Elenco.aperta(CityCalendar.day(clock), CityCalendar.hour(clock)) ? sedi() : List.of();
				for (int n = 0; n < at.size(); n++) {
					InServizio.tiene(level, "agenzia/" + n, at.get(n).ingresso().x(), at.get(n).ingresso().z(), Abito.ABITO_SCURO, Accessorio.FASCICOLO);
				}
			}
		});
	}

	/** The front of each; empty while they are looked for, which takes a moment and is done aside. */
	private static List<Fronte> sedi() {
		List<Fronte> known = sedi;
		CityRepository.Loaded city = CityRepository.get();
		if (known == null && city != null && !chieste) {
			chieste = true;
			Util.backgroundExecutor().execute(() -> {
				try {
					sedi = Elenco.cerca(city);
				} catch (RuntimeException e) {
					TrapaniMafiaMod.LOGGER.warn("Agenzie immobiliari", e);
				}
			});
		}
		return known == null ? List.of() : known;
	}

	private static int vicina(int x, int z) {
		List<Fronte> at = sedi();
		for (int n = 0; n < at.size(); n++) {
			if (Math.hypot(at.get(n).ingresso().x() - x, at.get(n).ingresso().z() - z) < 12) {
				return n;
			}
		}
		return -1;
	}

	/** Which one a name is of, or -1. */
	static int di(String name) {
		return name.isEmpty() ? -1 : Immobile.AGENZIE.indexOf(name);
	}

	static String stelle(double vote) {
		int full = (int) Math.round(vote);
		return "★".repeat(full) + "☆".repeat(5 - full) + String.format(java.util.Locale.ITALY, " %.1f", vote);
	}

	/** What is said beside the name of an agency on the sheet of a home; null for who sells alone. */
	static String stelle(MinecraftServer server, String name) {
		int n = di(name);
		return n < 0 ? null : stelle(Elenco.voto(n, VOTI.di(server).getOrDefault(String.valueOf(n), List.of())));
	}

	/** Who has bought a home from an agency may say how it went. */
	static void comprata(ServerPlayer p, String name) {
		int n = di(name);
		if (n >= 0) {
			Map<String, String> all = new HashMap<>(DA_VOTARE.di(p.level().getServer()));
			all.put(p.getUUID().toString(), String.valueOf(n));
			DA_VOTARE.salva(p.level().getServer(), Map.copyOf(all));
			p.sendSystemMessage(Component.translatable(K + "vota", name).withStyle(ChatFormatting.GRAY));
		}
	}

	private static void vota(ServerPlayer p, int n, int vote) {
		MinecraftServer server = p.level().getServer();
		if (!String.valueOf(n).equals(DA_VOTARE.di(server).get(p.getUUID().toString()))) {
			return;
		}
		Map<String, String> left = new HashMap<>(DA_VOTARE.di(server));
		left.remove(p.getUUID().toString());
		DA_VOTARE.salva(server, Map.copyOf(left));
		Map<String, List<Integer>> all = new HashMap<>(VOTI.di(server));
		List<Integer> mine = new ArrayList<>(all.getOrDefault(String.valueOf(n), List.of()));
		mine.add(vote);
		all.put(String.valueOf(n), List.copyOf(mine));
		VOTI.salva(server, Map.copyOf(all));
		p.sendSystemMessage(Component.translatable(K + (vote >= 4 ? "votato_bene" : "votato_male"), Elenco.TUTTE.get(n).chi).withStyle(ChatFormatting.GREEN));
	}

	private static Pagina scheda(ServerPlayer p, int n) {
		MinecraftServer server = p.level().getServer();
		Agenzia a = Elenco.TUTTE.get(n);
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		List<Integer> votes = VOTI.di(server).getOrDefault(String.valueOf(n), List.of());
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(a.nome)).testo(Component.translatable(K + "titolare", a.chi)).piccolo(Component.translatable(K + "orario"));
		w.dato(Component.translatable(K + "voti"), Component.literal(stelle(Elenco.voto(n, votes)) + " (" + (24 + votes.size()) + ")"));
		for (int k = 0; k < 3; k++) { // three of what people have written, by how honest it is
			long roll = Math.floorMod(CityHash.mix(n * 7_919L + Math.floorDiv(day, 7L) * 31 + k * 104_729L), 100L);
			String how = roll < a.onesta - 8 ? "bene" : roll < a.onesta + 14 ? "cosi" : "male";
			w.piccolo(Component.translatable(K + "voce." + how + "." + Math.floorMod(CityHash.mix(n + k * 31 + Math.floorDiv(day, 7L)), 4L)));
		}
		if (String.valueOf(n).equals(DA_VOTARE.di(server).get(p.getUUID().toString()))) {
			w.riga().titolo(Component.translatable(K + "come_andata"));
			for (int v = 5; v >= 1; v--) {
				w.tasto(Component.literal("★".repeat(v)), "agenzia:voto:" + v);
			}
		}
		w.riga().titolo(Component.translatable(K + "in_vetrina"));
		int shown = 0;
		for (RealEstateService.Offer o : RealEstateService.offerte(p, 60)) {
			Immobile h = Immobile.di(o.key(), o.areaM2(), o.priceCents(), o.levels(), o.historic(), day);
			if (h.agenzia().equals(a.nome) && shown < 5) {
				w.testo(Component.translatable(K + "annuncio", o.label(), h.metri(), Money.format(h.prezzo())));
				if (a.onesta >= 75 && !h.visibili().isEmpty()) {
					w.avviso(Component.translatable(K + "onesta", Component.translatable("trapani_mafia.compra.difetto." + h.visibili().getFirst().name().toLowerCase(java.util.Locale.ROOT))));
				}
				w.tasto(Component.translatable(K + "tasto.scheda"), "agenzia:scheda:" + o.key());
				shown++;
			}
		}
		if (shown == 0) {
			w.piccolo(Component.translatable(K + "vuota"));
		}
		return w.pagina("agenzia");
	}
}
