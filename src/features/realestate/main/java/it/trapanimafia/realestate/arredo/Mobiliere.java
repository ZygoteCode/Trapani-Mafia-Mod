package it.trapanimafia.realestate.arredo;

import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.abitare.Abitare;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Who sells the furniture (phase 21 [CI-12]): the catalogue on the phone, the basket, the two men who ring in the morning. The rules are in {@link Catalogo} and {@link Ordine}. Server thread. */
public final class Mobiliere {
	private static final String K = "trapani_mafia.arredo.";
	private static final DelMondo<Map<String, Ordine>> ORDINI = new DelMondo<>("ordini_mobili", Codec.unboundedMap(Codec.STRING, Ordine.CODEC), Map.of());
	private static final double PORTONE = 14;
	/** What each has put in the basket and which room they are looking at, until they order. */
	private static final Map<UUID, List<String>> CESTI = new HashMap<>();
	private static final Map<UUID, String> STANZA = new HashMap<>();

	private Mobiliere() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			CESTI.clear();
			STANZA.clear();
		});
		Pagine.register("arredo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Ownership o = mia(p, about);
				MinecraftServer server = p.level().getServer();
				return o == null ? null : scheda(o.label(), Abitare.metri(server, about), di(server, about), CESTI.getOrDefault(p.getUUID(), List.of()), STANZA.get(p.getUUID()), giorno(server));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Mobiliere.tasto(p, about, action);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 60 == 37) {
				passa(server);
			}
		});
	}

	private static long giorno(MinecraftServer server) {
		return CityCalendar.day(server.overworld().getOverworldClockTime());
	}

	private static Ordine di(MinecraftServer server, String key) {
		return ORDINI.di(server).getOrDefault(key, Ordine.NIENTE);
	}

	private static void salva(MinecraftServer server, String key, Ordine o) {
		Map<String, Ordine> all = new HashMap<>(ORDINI.di(server));
		if (o == null) {
			all.remove(key);
		} else {
			all.put(key, o);
		}
		ORDINI.salva(server, Map.copyOf(all));
	}

	/** Forgets a home that is of the player no more. */
	public static void lascia(MinecraftServer server, String key) {
		if (ORDINI.di(server).containsKey(key)) {
			salva(server, key, null);
		}
	}

	private static Ownership mia(ServerPlayer p, String key) {
		Ownership o = RealEstateService.proprieta(p.level().getServer(), key);
		return o != null && o.ownedBy(p.getUUID()) && RealEstateService.casa(o) ? o : null;
	}

	/** The name of a thing of the catalogue, as the piece itself is called. */
	static Component nome(String id) {
		var block = ArrediInterni.all().get(id);
		return block == null ? Component.translatable("block.trapani_mafia." + id) : block.getName();
	}

	private static MutableComponent t(String what, Object... args) {
		return Component.translatable(K + what, args);
	}

	private static String metri(int hundredths) {
		return String.format(java.util.Locale.ITALY, "%.1f", hundredths / 100.0);
	}

	static Pagina scheda(String label, int metres, Ordine order, List<String> basket, String room, long day) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo")).testo(Component.literal(label));
		int free = Catalogo.libero(metres, order.occupa() + (order.inViaggio() ? Catalogo.posto(order.pezzi()) : 0) + Catalogo.posto(basket));
		w.dato(t("posto"), t("metri", metri(Math.max(0, free))));
		if (order.inViaggio()) {
			w.buono(t("in_viaggio", order.pezzi().size(), order.giorno() <= day ? t("oggi") : t("tra_giorni", order.giorno() - day)));
		}
		if (!basket.isEmpty()) {
			Map<String, Integer> count = new LinkedHashMap<>();
			basket.forEach(id -> count.merge(id, 1, Integer::sum));
			w.riga().titolo(t("cesto"));
			count.forEach((id, n) -> w.tasto(t("togli", nome(id), n), "arredo:togli:" + id));
			if (free < 0) {
				w.male(t("non_ci_sta"));
			}
			if (!order.inViaggio()) {
				w.tasto(t("ordina", Money.format(Catalogo.costa(basket))), "arredo:ordina");
			} else {
				w.piccolo(t("uno_per_volta"));
			}
		}
		w.riga();
		for (Map.Entry<String, List<Catalogo.Mobile>> r : Catalogo.stanze().entrySet()) {
			if (r.getKey().equals(room)) {
				w.titolo(t("stanza." + r.getKey()));
				for (Catalogo.Mobile m : r.getValue()) {
					w.tasto(t("prendi", nome(m.id()), Money.format(m.cent())), "arredo:prendi:" + m.id());
				}
			} else {
				w.tasto(t("stanza." + r.getKey()), "arredo:stanza:" + r.getKey());
			}
		}
		return w.riga().piccolo(t("tempi")).tasto(Component.translatable("trapani_mafia.abitare.tasto.torna"), "arredo:torna").pagina("arredo");
	}

	private static void tasto(ServerPlayer p, String key, String action) {
		Ownership o = mia(p, key);
		if (o == null) {
			return;
		}
		MinecraftServer server = p.level().getServer();
		String[] w = action.split(":");
		String what = w.length > 1 ? w[1] : "";
		List<String> basket = new ArrayList<>(CESTI.getOrDefault(p.getUUID(), List.of()));
		switch (w[0]) {
			case "torna" -> Pagine.apri(p, "casa:" + key);
			case "stanza" -> {
				if (Catalogo.stanze().containsKey(what)) {
					STANZA.put(p.getUUID(), what);
				}
			}
			case "prendi" -> {
				if (Catalogo.di(what) != null && basket.size() < Ordine.MASSIMO) {
					basket.add(what);
				}
			}
			case "togli" -> basket.remove(what);
			case "ordina" -> {
				Ordine order = di(server, key);
				if (basket.isEmpty() || order.inViaggio()) {
					return;
				}
				long cost = Catalogo.costa(basket);
				if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.arredo", o.label())) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cost)).withStyle(ChatFormatting.RED));
					return;
				}
				order = order.ordina(basket, key, giorno(server));
				salva(server, key, order);
				basket.clear();
				p.sendSystemMessage(t("ordinato", order.giorno() - giorno(server)).withStyle(ChatFormatting.GREEN));
				if (Abitare.bonus(server, key, cost, giorno(server))) {
					p.sendSystemMessage(t("bonus", Money.format(cost / 2)).withStyle(ChatFormatting.GREEN));
				}
			}
			default -> {
			}
		}
		CESTI.put(p.getUUID(), basket);
	}

	/** The two men ring between half past nine and half past twelve. */
	private static void passa(MinecraftServer server) {
		long day = giorno(server);
		double hour = CityCalendar.hour(server.overworld().getOverworldClockTime());
		ServerLevel city = TrapaniWorld.level(server);
		for (Map.Entry<String, Ordine> e : List.copyOf(ORDINI.di(server).entrySet())) {
			Ordine order = e.getValue();
			Ownership o = RealEstateService.proprieta(server, e.getKey());
			if (o == null || !order.inViaggio() || day < order.giorno()) {
				continue;
			}
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(o.owner()));
			if (p == null) {
				continue;
			}
			if (day > order.giorno() || hour >= Ordine.ALLE) {
				order = new Ordine(order.pezzi(), day, order.giri(), order.occupa()).ripassa();
				salva(server, e.getKey(), order);
				PhoneService.notify(p, t("mittente"), "mobiliere", t("sms.a_vuoto", order.giorno() - day));
				continue;
			}
			if (hour < Ordine.DALLE || city == null) {
				continue;
			}
			InServizio.tiene(city, "mobiliere/" + e.getKey() + "/0", o.x() + 1, o.z(), Abito.MURATORE, Accessorio.SCATOLA_TRASLOCO);
			InServizio.tiene(city, "mobiliere/" + e.getKey() + "/1", o.x(), o.z() + 1, Abito.MURATORE, null);
			if (p.level() == city && Math.hypot(p.getX() - o.x(), p.getZ() - o.z()) < PORTONE) {
				for (String id : order.pezzi()) {
					var block = ArrediInterni.all().get(id);
					if (block != null) {
						p.getInventory().placeItemBackInInventory(new ItemStack(block), Prediction.SERVER_ONLY);
					}
				}
				salva(server, e.getKey(), order.consegnato());
				city.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.BARREL_CLOSE, SoundSource.PLAYERS, 1f, 0.8f);
				p.sendSystemMessage(t("consegnato", order.pezzi().size()).withStyle(ChatFormatting.GREEN));
			}
		}
	}
}
