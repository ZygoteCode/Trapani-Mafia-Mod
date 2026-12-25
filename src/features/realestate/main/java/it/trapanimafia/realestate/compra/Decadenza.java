package it.trapanimafia.realestate.compra;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.RealEstateService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

/**
 * Who sells within five years the home bought with the tax of the first one, and buys no other within a year, pays the difference and something more (phase 21 [CI-50]). A year is a cycle. The
 * figures are those of {@link Imposte}, with the surcharge of three tenths of the law. Server thread.
 */
public final class Decadenza {
	private static final String K = "trapani_mafia.compra.";
	/** Within how many days from the purchase it counts, and within how many from the sale one may buy again. */
	public static final int CINQUE_ANNI = 5 * CityCalendar.CYCLE, UN_ANNO = CityCalendar.CYCLE;

	/** A sale made too early: on which day, how much there is to pay if no other home is bought. */
	private record Caso(long giorno, long dovuto) {
		static final Codec<Caso> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("giorno").forGetter(Caso::giorno), Codec.LONG.fieldOf("dovuto").forGetter(Caso::dovuto)).apply(i, Caso::new));
	}

	private static final DelMondo<Map<String, Long>> PRIME = new DelMondo<>("prime_case", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
	private static final DelMondo<Map<String, Caso>> CASI = new DelMondo<>("prime_case_vendute", Codec.unboundedMap(Codec.STRING, Caso.CODEC), Map.of());

	private Decadenza() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 117) {
				passa(server);
			}
		});
	}

	/** A home has been bought with the tax of the first one. */
	static void agevolata(MinecraftServer server, String key, long price) {
		Map<String, Long> all = new HashMap<>(PRIME.di(server));
		all.put(key, price);
		PRIME.salva(server, Map.copyOf(all));
	}

	/** A home has been sold. */
	public static void venduta(ServerPlayer p, String key, long since) {
		MinecraftServer server = p.level().getServer();
		Long price = PRIME.di(server).get(key);
		if (price == null) {
			return;
		}
		Map<String, Long> all = new HashMap<>(PRIME.di(server));
		all.remove(key);
		PRIME.salva(server, Map.copyOf(all));
		long day = CityCalendar.day(server.overworld().getOverworldClockTime()), due = Imposte.decadenza(price);
		if (day - since < CINQUE_ANNI && due > 0) {
			Map<String, Caso> cases = new HashMap<>(CASI.di(server));
			cases.put(p.getUUID().toString(), new Caso(day, due));
			CASI.salva(server, Map.copyOf(cases));
			PhoneService.notify(p, Component.translatable(K + "agenzia_entrate"), "fisco", Component.translatable(K + "sms.decadenza", UN_ANNO, Money.format(due)));
		}
	}

	private static void passa(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			String who = p.getUUID().toString();
			Caso c = CASI.di(server).get(who);
			if (c == null) {
				continue;
			}
			boolean again = RealEstateService.holdings(server, p.getUUID()).stream().anyMatch(e -> RealEstateService.posseduta(e.getValue()) && e.getValue().since() >= c.giorno);
			if (!again && day <= c.giorno + UN_ANNO) {
				continue;
			}
			if (!again && !EconomyService.pay(p, c.dovuto, "trapani_mafia.ledger.casa_decadenza", p.getName().getString())) {
				continue; // they wait, and they do not forget
			}
			Map<String, Caso> left = new HashMap<>(CASI.di(server));
			left.remove(who);
			CASI.salva(server, Map.copyOf(left));
			PhoneService.notify(p, Component.translatable(K + "agenzia_entrate"), "fisco", Component.translatable(K + (again ? "sms.decadenza_salva" : "sms.decadenza_pagata"), Money.format(c.dovuto)));
		}
	}
}
