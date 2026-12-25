package it.trapanimafia.provincia.fiera;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.BancoMercato;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.provincia.podere.Campagna;
import it.trapanimafia.provincia.vendita.Quaderni;
import it.trapanimafia.provincia.vendita.Registro;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The fair of the oil and of the wine, while it is there (phase 25 [IT-54]): the stands and who is behind them, the people who go round, one's own table, the jury and its diplomas. Server thread. */
public final class Fiere {
	static final String K = PaginaFiera.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("fiere", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	private static final Map<String, Iscrizione> TUTTE = new HashMap<>();
	/** Who is behind the stands of today, by their number: their names, as long as they are there. */
	private static final Map<Integer, String> NOMI = new HashMap<>();
	private static final List<String> VINI = List.of("trapani_mafia:vino_bianco", "trapani_mafia:vino_rosso", "trapani_mafia:vino_liquoroso"), OLI = List.of("trapani_mafia:olio_nuovo");
	private static final double VICINO = 90;

	private Fiere() {
	}

	private static net.minecraft.network.chat.MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	public static void register() {
		SetUps.register((SetUps.Around) Fiere::cose);
		Paesani.register(Fiere::duty);
		Usi.on(Fiere::stand, "stand_fiera_vino", "stand_fiera_olio", "stand_fiera_terra");
		NewsDesk.addSpecial(day -> Fiera.oggi(day + 1) ? "trapani_mafia.news.special.fiera_domani" : Fiera.oggi(day - 1) ? "trapani_mafia.news.special.fiera_ieri" : null);
		Campagna.voci(p -> Fiera.prossima(giorno(p.level().getServer())) - giorno(p.level().getServer()) <= Tabella.intero("fiera.prenota_giorni") || di(p).giorno >= 0 ? List.of(new Campagna.Voce(PaginaFiera.t("titolo"), "fiera:")) : List.of());
		Pagine.register("fiera", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				MinecraftServer server = p.level().getServer();
				long day = giorno(server), fair = Fiera.prossima(day);
				String town = Fiera.comune(fair);
				Iscrizione i = di(p);
				return town == null ? null : PaginaFiera.di(i, town, fair, day, ora(server), i.giorno == day ? mie(p, i, false) : 0, espositori(fair, town), k -> NOMI.getOrDefault(k, Component.translatable(K + "stand", k + 1).getString()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Fiere.tasto(p, action);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			TUTTE.clear();
			DATI.di(server).forEach((k, one) -> TUTTE.put(k, GSON.fromJson(one, Iscrizione.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TUTTE.clear();
			NOMI.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 23) {
				vive(server);
			}
		});
	}

	static Iscrizione di(ServerPlayer p) {
		return TUTTE.computeIfAbsent(p.getUUID().toString(), k -> new Iscrizione());
	}

	private static long giorno(MinecraftServer server) {
		return CityCalendar.day(server.overworld().getOverworldClockTime());
	}

	private static double ora(MinecraftServer server) {
		return CityCalendar.hour(server.overworld().getOverworldClockTime());
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		TUTTE.forEach((k, i) -> all.put(k, GSON.toJson(i)));
		DATI.salva(server, Map.copyOf(all));
	}

	// ------------------------------------------------------------------ the place

	private static int dx(int way) {
		return way == 1 ? 1 : way == 3 ? -1 : 0;
	}

	private static int dz(int way) {
		return way == 2 ? 1 : way == 0 ? -1 : 0;
	}

	/** The first stands are for who plays and is down for it; the others for who comes from the country. */
	private static List<Fiera.Espositore> espositori(long fair, String town) {
		return Fiera.espositori(fair, (int) TUTTE.values().stream().filter(i -> i.giorno == fair).count(), Fiera.posti(town).size());
	}

	private static List<SetUps.SetUp> cose(long day, int x0, int z0, int side) {
		String town = Fiera.oggi(day) ? Fiera.comune(day) : null;
		if (town == null) {
			return List.of();
		}
		int[] first = Fiera.posti(town).getFirst();
		if (first[0] < x0 - 120 || first[0] >= x0 + side + 120 || first[2] < z0 - 120 || first[2] >= z0 + side + 120) {
			return List.of();
		}
		return Fiera.allestimenti(town, generi(day, town)).stream().filter(s -> s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side).toList();
	}

	private static List<String> generi(long day, String town) {
		List<String> kinds = new ArrayList<>(java.util.Collections.nCopies(Fiera.posti(town).size(), "terra"));
		TUTTE.values().stream().filter(i -> i.giorno == day && i.numero < kinds.size()).forEach(i -> kinds.set(i.numero, i.genere));
		espositori(day, town).forEach(e -> kinds.set(e.posto(), e.genere()));
		return kinds;
	}

	/** Half the town comes, a household at a time, and goes along the stands. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!Fiera.oggi(day) || hour < Fiera.APRE || hour >= Fiera.CHIUDE || r.identity().age() < 5) {
			return null;
		}
		String town = Paesani.town(r.id());
		if (town == null || !town.equals(Fiera.comune(day))) {
			return null;
		}
		List<int[]> all = Fiera.posti(town);
		int[] near = all.getFirst();
		if (Math.hypot(r.home().doorX() - near[0], r.home().doorZ() - near[2]) > 1_500) {
			return null;
		}
		long h = CityHash.mix(r.home().household() * 211L + day * 13);
		double from = Fiera.APRE + Math.floorMod(h >>> 8, 100L) / 100.0 * 8, along = hour - from;
		if (Math.floorMod(h, 100L) >= 52 || along < 0 || along >= 1.8) {
			return null;
		}
		int[] at = all.get((int) Math.floorMod((h >>> 24) + (long) (along * 5), (long) all.size())); // twelve minutes for each stand
		int side = (int) Math.floorMod(r.id().getLeastSignificantBits(), 2L), right = at[3] + 1 & 3;
		return new Programme.Duty(Activity.MARKET, at[0] + dx(at[3]) * 2 + dx(right) * side, at[2] + dz(at[3]) * 2 + dz(right) * side);
	}

	// ------------------------------------------------------------------ one's own table

	private static boolean adatto(String kind, String item) {
		return kind.equals("vino") ? VINI.contains(item) : kind.equals("olio") ? OLI.contains(item) : !VINI.contains(item) && !OLI.contains(item);
	}

	/** How many pieces of one's own one has with them that are fit for the table; with {@code put} they go on it. */
	private static int mie(ServerPlayer p, Iscrizione i, boolean put) {
		Registro book = Quaderni.di(p);
		int room = Tabella.intero("fiera.tiene") - i.sulTavolo(), all = 0;
		for (String item : List.copyOf(book.miei.keySet())) {
			if (!adatto(i.genere, item)) {
				continue;
			}
			Item what = BuiltInRegistries.ITEM.getValue(Identifier.parse(item));
			int n = Math.min(room, Math.min(book.ho(item), p.getInventory().countItem(what)));
			if (n <= 0) {
				continue;
			}
			room -= n;
			all += n;
			if (put) {
				p.getInventory().clearOrCountMatchingItems(s -> s.is(what), false, n, p.inventoryMenu.getCraftSlots());
				i.mostra(item, n);
			}
		}
		return all;
	}

	private static void tasto(ServerPlayer p, String action) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(server), fair = Fiera.prossima(day);
		String town = Fiera.comune(fair);
		Iscrizione i = di(p);
		switch (action) {
			case "genere" -> {
				if (i.giorno < day) {
					i.genere = Fiera.GENERI.get((Fiera.GENERI.indexOf(i.genere) + 1) % Fiera.GENERI.size());
				}
			}
			case "prenota" -> {
				int taken = (int) TUTTE.values().stream().filter(o -> o.giorno == fair).count();
				if (town == null || i.giorno == fair || fair == day || fair - day > Tabella.intero("fiera.prenota_giorni") || taken >= Fiera.posti(town).size() / 2) {
					return;
				}
				if (!EconomyService.pay(p, Tabella.cents("fiera.posto"), "trapani_mafia.ledger.fiera_posto", Comuni.of(town).nome())) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
					return;
				}
				i.prenota(fair, i.genere, taken);
				p.sendSystemMessage(t("msg.prenotato", Comuni.of(town).nome(), taken + 1).withStyle(ChatFormatting.GREEN));
			}
			case "mostra" -> {
				int[] at = i.giorno == day && town != null ? Fiera.posti(town).get(Math.min(i.numero, Fiera.posti(town).size() - 1)) : null;
				if (at == null || Math.hypot(p.getX() - at[0], p.getZ() - at[2]) > 12) {
					p.sendSystemMessage(t("msg.allo_stand").withStyle(ChatFormatting.GRAY));
					return;
				}
				if (ora(server) < Fiera.CHIUDE && mie(p, i, true) > 0) {
					p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.PLAYERS, 0.9f, 1);
				}
			}
			default -> {
				return;
			}
		}
		salva(server);
	}

	/** A stand: one's own, its sheet; that of somebody else, a bottle or a jar of theirs. */
	public static boolean stand(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		long day = giorno(city.getServer());
		String town = Fiera.oggi(day) ? Fiera.comune(day) : null;
		if (town == null) {
			return false;
		}
		List<int[]> all = Fiera.posti(town);
		int k = 0;
		while (k < all.size() && Math.hypot(all.get(k)[0] - pos.getX(), all.get(k)[2] - pos.getZ()) > 1.6) {
			k++;
		}
		Iscrizione i = di(p);
		if (k == all.size() || i.giorno == day && i.numero == k) {
			Pagine.mostra(p, "fiera:");
			return true;
		}
		String kind = generi(day, town).get(k), item = kind.equals("vino") ? VINI.get(k % VINI.size()) : kind.equals("olio") ? OLI.getFirst() : List.of("trapani_mafia:marmellata_arance", "trapani_mafia:capperi", "trapani_mafia:pomodori_secchi").get(k % 3);
		long cents = Math.max(100, it.trapanimafia.economy.shop.ShopCatalog.valore(item));
		ItemStack one = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item)));
		int stand = k;
		it.trapanimafia.core.Scelte.chiedi(p, Component.literal(NOMI.getOrDefault(stand, "")).append(NOMI.containsKey(stand) ? " \u2014 " : "").append(t("genere." + kind)), t("assaggia." + kind), List.of(new it.trapanimafia.core.Scelte.Opzione(t("compra", one.getHoverName(), Money.format(cents)), q -> {
			if (EconomyService.pay(q, cents, "trapani_mafia.ledger.fiera_acquisti", Comuni.of(town).nome())) {
				if (!q.getInventory().add(one.copy())) {
					q.drop(one.copy(), false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
			}
		}), new it.trapanimafia.core.Scelte.Opzione(t("grazie"), q -> {
		})));
		return true;
	}

	// ------------------------------------------------------------------ the day

	private static void vive(MinecraftServer server) {
		long day = giorno(server);
		double hour = ora(server);
		ServerLevel city = TrapaniWorld.level(server);
		boolean changed = false;
		for (Map.Entry<String, Iscrizione> e : TUTTE.entrySet()) { // what was left on a table goes back to who had put it there
			Iscrizione i = e.getValue();
			ServerPlayer p = i.giorno < 0 || i.giorno > day || i.giorno == day && hour < Fiera.CHIUDE ? null : server.getPlayerList().getPlayer(UUID.fromString(e.getKey()));
			if (p != null) {
				chiude(p, i);
				changed = true;
			}
		}
		String town = Fiera.oggi(day) && hour >= Fiera.APRE - 1 && hour < Fiera.CHIUDE ? Fiera.comune(day) : null;
		if (town == null || city == null) {
			if (!NOMI.isEmpty() && !Fiera.oggi(day)) {
				NOMI.clear();
			}
			if (changed) {
				salva(server);
			}
			return;
		}
		List<int[]> all = Fiera.posti(town);
		int[] first = all.getFirst();
		if (city.players().stream().anyMatch(p -> Math.hypot(p.getX() - first[0], p.getZ() - first[2]) < VICINO)) {
			for (Fiera.Espositore x : espositori(day, town)) {
				int[] at = all.get(x.posto());
				int right = at[3] + 1 & 3;
				CittadinoEntity who = InServizio.tiene(city, "fiera/" + x.posto(), at[0] + dx(right) - dx(at[3]), at[2] + dz(right) - dz(at[3]), x.genere().equals("terra") ? null : Abito.CONTADINO, null);
				Resident r = who == null ? null : ResidentsFeature.resident(who.residentId());
				if (r != null) {
					NOMI.put(x.posto(), r.fullName());
					if (CityHash.mix(server.getTickCount() + x.posto() * 31L) % 9 == 0) {
						who.gesture(x.posto() % 2 == 0 ? Gesto.PORGE : Gesto.MOSTRA);
					}
				}
			}
		}
		for (Map.Entry<String, Iscrizione> e : TUTTE.entrySet()) {
			Iscrizione i = e.getValue();
			ServerPlayer p = i.giorno == day ? server.getPlayerList().getPlayer(UUID.fromString(e.getKey())) : null;
			if (p == null) {
				continue;
			}
			int[] at = all.get(Math.min(i.numero, all.size() - 1));
			boolean here = Math.hypot(p.getX() - at[0], p.getZ() - at[2]) < VICINO;
			if (here && !i.merce.isEmpty() && hour >= Fiera.APRE && p.getRandom().nextInt(100) < 24) {
				vende(p, i, town);
				changed = true;
			}
			if (hour >= Fiera.GIURIA && !i.giudicato) {
				giuria(p, i, town, day);
				changed = true;
			}
		}
		if (changed) {
			salva(server);
		}
	}

	/** Somebody stops, tastes, buys. */
	private static void vende(ServerPlayer p, Iscrizione i, String town) {
		List<String> all = List.copyOf(i.merce.keySet());
		String item = all.get(p.getRandom().nextInt(all.size()));
		double more = Tabella.numero("fiera.prezzo_piu") * (i.genere.equals("terra") ? 1 : Quaderni.etichetta(p));
		long cents = Math.max(50, Math.round(BancoMercato.prezzo(item, town, 0) * more));
		i.vende(item, cents);
		Quaderni.vende(p, item, 1, cents);
		p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.4f, 1.4f);
	}

	private static void giuria(ServerPlayer p, Iscrizione i, String town, long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		int marks = Fiera.punti(i.genere, i.mostrati, i.genere.equals("terra") ? 0 : Quaderni.di(p).voto(i.genere.equals("vino"), day), i.generi.size());
		if (marks <= 0) {
			i.giudicato = true;
			p.sendSystemMessage(t("msg.tavolo_vuoto").withStyle(ChatFormatting.GRAY));
			return;
		}
		int place = Fiera.classifica(espositori(day, town), i.genere, marks).stream().filter(r -> r.chi() < 0).findFirst().map(Fiera.Riga::posto).orElse(9);
		i.premio(year, town, place, marks);
		ItemStack diploma = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("trapani_mafia:diploma_cornice")));
		String name = Comuni.of(town).nome();
		diploma.set(DataComponents.CUSTOM_NAME, t("diploma", t("posto." + Math.min(4, place)), t("genere." + i.genere)).withStyle(s -> s.withItalic(false).withColor(place == 1 ? ChatFormatting.GOLD : ChatFormatting.WHITE)));
		diploma.set(DataComponents.LORE, new ItemLore(List.of(t("diploma_dove", name, year + 1, marks).withStyle(ChatFormatting.GRAY))));
		if (!p.getInventory().add(diploma)) {
			p.drop(diploma, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		it.trapanimafia.provincia.vendita.Banchetti.noti(p.getUUID().toString(), Fiera.fama(place));
		Imprese.fama(p.level().getServer(), p.getUUID().toString(), Fiera.fama(place) / 2);
		p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, place == 1 ? 1.2f : 0.9f);
		PhoneService.notify(p, t("mittente"), "campagna", t("sms." + Math.min(4, place), t("genere." + i.genere), marks));
	}

	/** Evening: the money in the pocket or in the till, what is left back in the bag. */
	private static void chiude(ServerPlayer p, Iscrizione i) {
		int left = 0;
		for (Map.Entry<String, Integer> e : List.copyOf(i.merce.entrySet())) {
			ItemStack back = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(e.getKey())), e.getValue());
			left += e.getValue();
			while (!back.isEmpty()) {
				ItemStack some = back.split(back.getMaxStackSize());
				if (!p.getInventory().add(some) || !some.isEmpty()) {
					p.drop(some, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
			}
		}
		i.merce.clear();
		if (i.incasso > 0) {
			p.sendSystemMessage(t("msg.chiusa", i.venduti, Money.format(i.incasso), left).withStyle(ChatFormatting.GREEN));
			Imprese.vende(p, i.incasso, "trapani_mafia.ledger.fiera", "");
		}
		i.incasso = 0;
		i.giorno = -1;
	}
}
