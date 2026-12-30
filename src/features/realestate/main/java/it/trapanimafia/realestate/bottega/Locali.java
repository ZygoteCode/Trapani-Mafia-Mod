package it.trapanimafia.realestate.bottega;

import com.mojang.serialization.Codec;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.bottega.Contratto.Inizio;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.LotLife;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The shops without a name: the boards on them ({@link Serrande}), and the ones a player rents to open their own (phase 22 [CO-49, CO-50], rules in {@link Contratto}).
 * The board «to let» answers to a touch. A rented shop is a business as those one buys, with its register on the phone; only it pays its rent each morning. Server thread, but for the search of the
 * fronts and {@link Serrande}.
 */
public final class Locali {
	private static final String K = "trapani_mafia.locale.";
	private static final DelMondo<Map<String, Contratto>> CONTRATTI = new DelMondo<>("contratti_locali", Codec.unboundedMap(Codec.STRING, Contratto.CODEC), Map.of());
	/** How much the traders and the town have stood together, year by year, in hundredths. */
	private static final DelMondo<Map<String, Integer>> INSIEME = new DelMondo<>("commercio_insieme", Codec.unboundedMap(Codec.STRING, Codec.INT), Map.of());

	private static final int TENUTI = 60;
	private static final Map<Long, List<Fronte>> FRONTI = java.util.Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, List<Fronte>> eldest) {
			return size() > TENUTI;
		}
	});
	private static final Set<Long> CHIESTI = ConcurrentHashMap.newKeySet();

	private Locali() {
	}

	public static void register() {
		LotLife.anonime = new Serrande();
		SetUps.register((SetUps.Around) Locali::intorno);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Serrande.insieme = anni(INSIEME.di(server));
			dichiara(server);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Serrande.insieme = Map.of();
			Serrande.affittati = Map.of();
		});
		Tocco.on((p, city, pos, state) -> apre(p, pos.getX(), pos.getZ()), "cartello_casa_affittasi");
		Pagine.register("locale", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Fronte f = fronte(about);
				return f == null ? null : offerta(p, f);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Fronte f = fronte(about);
				if (f != null && action.startsWith("apri:")) {
					chiede(p, f, action.substring(5));
				}
			}
		});
		Pagine.register("contratto_locale", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Contratto c = di(p.level().getServer(), about);
				return c == null || !c.chi().equals(p.getUUID().toString()) ? null : contratto(c, giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Contratto c = di(p.level().getServer(), about);
				if (c != null && c.chi().equals(p.getUUID().toString()) && action.equals("lascia") && c.disdetta() < 0) {
					salva(p.level().getServer(), c.lascia(giorno(p)));
					p.sendSystemMessage(t("lasci", c.nome(), Contratto.SEI_MESI).withStyle(ChatFormatting.GOLD));
				}
			}
		});
		Botteghe.altro(K + "tasto.contratto", "contratto_locale", (server, key) -> di(server, key) != null);
	}

	private static MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	// ------------------------------------------------------------------ over the years

	private static Map<Long, Integer> anni(Map<String, Integer> saved) {
		Map<Long, Integer> out = new HashMap<>();
		saved.forEach((y, n) -> out.put(Long.parseLong(y), n));
		return Map.copyOf(out);
	}

	/** Remembers how much the traders and the town have stood together in the year of a day, from 0 to 100: the more, the fewer shops shut the next year. */
	public static void insieme(MinecraftServer server, long day, int hundredths) {
		Map<String, Integer> all = new HashMap<>(INSIEME.di(server));
		all.merge(String.valueOf(Math.floorDiv(day, (long) CityCalendar.CYCLE) + 1), Math.clamp(hundredths, 0, 100), Math::max);
		INSIEME.salva(server, Map.copyOf(all));
		Serrande.insieme = anni(all);
	}

	// ------------------------------------------------------------------ the boards

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (data == null) {
			return null;
		}
		long key = (long) x0 << 32 | z0 & 0xFFFFFFFFL;
		List<Fronte> fronts = FRONTI.get(key);
		if (fronts == null) {
			if (CHIESTI.add(key)) {
				Util.backgroundExecutor().execute(() -> {
					List<Fronte> found = List.of();
					try {
						found = Serrande.vetrine(data, x0, z0, side);
					} catch (RuntimeException e) {
						TrapaniMafiaMod.LOGGER.warn("Locali: {} {}", x0, z0, e);
					}
					FRONTI.put(key, found);
					CHIESTI.remove(key);
				});
			}
			return null;
		}
		return Serrande.cose(fronts, day);
	}

	/** The fronts of those shops within so many blocks of a point, among the squares already looked at: nobody waits for the others. */
	public static List<Fronte> vicine(double x, double z, double within) {
		List<Fronte> out = new ArrayList<>();
		synchronized (FRONTI) {
			FRONTI.values().forEach(l -> l.stream().filter(f -> Math.hypot(f.davanti()[0] - x, f.davanti()[1] - z) <= within).forEach(out::add));
		}
		out.sort(Comparator.comparingDouble(f -> Math.hypot(f.davanti()[0] - x, f.davanti()[1] - z)));
		return out;
	}

	// ------------------------------------------------------------------ to let

	private static boolean apre(ServerPlayer p, int x, int z) {
		Pagine.mostra(p, "locale:" + x + "," + z);
		return true;
	}

	/** The shop to let of a board: "x,z" of where the board hangs. */
	private static Fronte fronte(String about) {
		String[] w = about.split(",");
		if (w.length != 2 || !w[0].matches("-?\\d{1,6}") || !w[1].matches("-?\\d{1,6}")) {
			return null;
		}
		int x = Integer.parseInt(w[0]), z = Integer.parseInt(w[1]);
		CityRepository.Loaded data = CityRepository.ready(x, z);
		return data == null ? null : Serrande.vetrine(data, x - 10, z - 10, 21).stream().filter(f -> !Serrande.occupati.containsKey(f.id()) && !Serrande.affittati.containsKey(f.id()))
				.min(Comparator.comparingDouble(f -> Math.hypot(f.ingresso().x() - x, f.ingresso().z() - z))).orElse(null);
	}

	private static double tariffa(Fronte f, long day) {
		String street = f.via().replaceAll(" \\d+\\S*$", "");
		boolean sea = street.startsWith("Lungomare") || street.equals("Via Ammiraglio Staiti") || street.equals("Viale Regina Elena");
		return Contratto.tariffa(street, !f.paese().equals("trapani"), f.seme(), sea, day);
	}

	private static Pagina offerta(ServerPlayer p, Fronte f) {
		long day = giorno(p);
		int metres = Contratto.metri(f.metri(), f.alto());
		double rate = tariffa(f, day);
		long rent = Contratto.canone(metres, rate);
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).testo(Component.literal(f.via()));
		w.dato(t("metri"), Component.literal(metres + " m²")).dato(t("tariffa"), t("al_metro", String.format(java.util.Locale.ITALY, "%.1f", rate)));
		w.dato(t("canone"), t("al_giorno", Money.format(rent))).dato(t("deposito"), Component.literal(Money.format(rent * Contratto.TRE_MESI)));
		w.piccolo(t("regole", Contratto.ANNI, Contratto.DURATA, Contratto.SEI_MESI, Contratto.TRE_MESI));
		w.riga().titolo(t("che_ci_apri"));
		for (Inizio m : Contratto.MESTIERI) {
			w.tasto(t("mestiere", Component.translatable("trapani_mafia.poi." + m.mestiere().name().toLowerCase(java.util.Locale.ROOT)), Money.format(m.cent() + rent * Contratto.TRE_MESI)), "locale:apri:" + m.mestiere().name());
		}
		return w.pagina("locale");
	}

	private static void chiede(ServerPlayer p, Fronte f, String trade) {
		Inizio start = Contratto.MESTIERI.stream().filter(m -> m.mestiere().name().equals(trade)).findFirst().orElse(null);
		if (start == null || p.distanceToSqr(f.ingresso().x() + 0.5, p.getY(), f.ingresso().z() + 0.5) > 400) {
			p.sendSystemMessage(t("vieni_qui").withStyle(ChatFormatting.GRAY));
			return;
		}
		Scelte.chiedi(p, t("titolo"), t("firmi", f.via(), Contratto.ANNI), List.of(new Scelte.Opzione(t("firmo"), q -> firma(q, f, start)), Scelte.Opzione.esce(t("ci_penso"), q -> {
		})));
	}

	private static void firma(ServerPlayer p, Fronte f, Inizio start) {
		MinecraftServer server = p.level().getServer();
		if (Serrande.affittati.containsKey(f.id())) {
			return;
		}
		long day = giorno(p), number = Serrande.numero(f.id());
		int metres = Contratto.metri(f.metri(), f.alto());
		double rate = tariffa(f, day);
		long rent = Contratto.canone(metres, rate), deposit = rent * Contratto.TRE_MESI;
		String trade = ModLang.text(ModLang.ITALIAN, "trapani_mafia.poi." + start.mestiere().name().toLowerCase(java.util.Locale.ROOT));
		String name = Character.toUpperCase(trade.charAt(0)) + trade.substring(1) + " di " + p.getGameProfile().name();
		if (!EconomyService.pay(p, start.cent() + deposit, "trapani_mafia.ledger.locale", f.via())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(start.cent() + deposit)).withStyle(ChatFormatting.RED));
			return;
		}
		Contratto c = new Contratto(number, p.getUUID().toString(), f.id(), start.mestiere(), name, rent, day, day + Contratto.DURATA, deposit, 0, metres, f.ingresso().x(), f.ingresso().z(), f.via(), -1);
		RealEstateService.apreLocale(server, c, Contratto.passaggio(rate));
		Botteghe.nuova(server, c.chiave(), Contratto.CLIENTI_NUOVI);
		salva(server, c);
		p.sendSystemMessage(t("aperto", c.nome(), c.via()).withStyle(ChatFormatting.GREEN));
		SetUps.again();
	}

	private static Pagina contratto(Contratto c, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(c.nome())).testo(Component.literal(c.via()));
		w.dato(t("canone"), t("al_giorno", Money.format(c.canone()))).dato(t("deposito"), Component.literal(Money.format(c.deposito())));
		w.dato(t("scade"), t("tra_giorni", Math.max(0, c.al() - day)));
		if (c.insoluti() > 0) {
			w.male(t("insoluti", c.insoluti(), Contratto.TRE_MESI));
		}
		if (c.nonRinnova() && c.al() - day <= Contratto.UN_ANNO) {
			w.avviso(t("non_rinnova", Money.format(c.canone() * Contratto.DICIOTTO_MESI)));
		}
		if (c.disdetta() >= 0) {
			w.avviso(t("te_ne_vai", c.disdetta() - day));
		} else {
			w.riga().piccolo(t("lascia.come", Contratto.SEI_MESI)).tasto(t("tasto.lascia"), "contratto_locale:lascia");
		}
		return w.pagina("contratto_locale");
	}

	// ------------------------------------------------------------------ the mornings

	public static Contratto di(MinecraftServer server, String key) {
		return CONTRATTI.di(server).get(key);
	}

	private static void salva(MinecraftServer server, Contratto c) {
		Map<String, Contratto> all = new HashMap<>(CONTRATTI.di(server));
		all.put(c.chiave(), c);
		CONTRATTI.salva(server, Map.copyOf(all));
		dichiara(server);
	}

	private static void chiude(MinecraftServer server, Contratto c) {
		Map<String, Contratto> all = new HashMap<>(CONTRATTI.di(server));
		all.remove(c.chiave());
		CONTRATTI.salva(server, Map.copyOf(all));
		dichiara(server);
		SetUps.again();
	}

	private static void dichiara(MinecraftServer server) {
		Map<String, Contratto> out = new HashMap<>();
		CONTRATTI.di(server).values().forEach(c -> out.put(c.fronte(), c));
		Serrande.affittati = Map.copyOf(out);
	}

	/** The rent of a morning; whether the shop is still one's own afterwards. */
	public static boolean mattina(ServerPlayer owner, String key, long day) {
		MinecraftServer server = owner.level().getServer();
		Contratto c = di(server, key);
		if (c == null) {
			return true;
		}
		if (EconomyService.pay(owner, c.canone(), "trapani_mafia.ledger.locale_canone", c.via())) {
			c = c.pagato();
		} else {
			c = c.nonPagato();
			owner.sendSystemMessage(t("non_pagato", c.nome(), c.insoluti(), Contratto.TRE_MESI).withStyle(ChatFormatting.RED));
			it.trapanimafia.core.Antiusura.behind.accept(owner, c.nome());
		}
		switch (c.fatto(day)) {
			case SFRATTO -> {
				chiude(server, c);
				owner.sendSystemMessage(t("sfratto", c.nome()).withStyle(ChatFormatting.RED));
				return false;
			}
			case FINE_MIA -> {
				chiude(server, c);
				EconomyService.earn(owner, c.deposito(), true, "trapani_mafia.ledger.locale", c.via());
				owner.sendSystemMessage(t("consegnato", c.nome(), Money.format(c.deposito())).withStyle(ChatFormatting.GOLD));
				return false;
			}
			case FINE_LOCATORE -> {
				chiude(server, c);
				long back = c.deposito() + c.canone() * Contratto.DICIOTTO_MESI;
				EconomyService.earn(owner, back, true, "trapani_mafia.ledger.locale", c.via());
				owner.sendSystemMessage(t("ripreso", c.nome(), Money.format(back)).withStyle(ChatFormatting.GOLD));
				return false;
			}
			case RINNOVO -> {
				c = c.rinnovato();
				owner.sendSystemMessage(t("rinnovato", c.nome(), Contratto.ANNI).withStyle(ChatFormatting.GREEN));
			}
			case AVVISO_DISDETTA -> owner.sendSystemMessage(t("non_rinnova", Money.format(c.canone() * Contratto.DICIOTTO_MESI)).withStyle(ChatFormatting.GOLD));
			default -> {
			}
		}
		salva(server, c);
		return true;
	}
}
