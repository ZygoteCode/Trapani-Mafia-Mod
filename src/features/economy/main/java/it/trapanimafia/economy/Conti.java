package it.trapanimafia.economy;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.economy.shop.Conto;
import it.trapanimafia.phone.PhoneService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The exercise books of the shops (phase 22 [CO-46]): who owes what to whom, and the reminder. Server thread. */
final class Conti {
	private static final DelMondo<Map<String, List<Conto>>> LIBRO = new DelMondo<>("conti_botteghe", Codec.unboundedMap(Codec.STRING, Conto.CODEC.listOf()), Map.of());

	private Conti() {
	}

	static void register() {
		Riparo.server(server -> {
			if (server.getTickCount() % 600 == 377 && CityCalendar.hour(server.overworld().getOverworldClockTime()) >= 9 && CityCalendar.hour(server.overworld().getOverworldClockTime()) < 20) {
				server.getPlayerList().getPlayers().forEach(Conti::ricorda);
				server.getPlayerList().getPlayers().forEach(Debiti::riscuote);
			}
		});
	}

	static Conto di(ServerPlayer p, long ref) {
		return LIBRO.di(p.level().getServer()).getOrDefault(p.getUUID().toString(), List.of()).stream().filter(c -> c.ref() == ref).findFirst().orElse(null);
	}

	/** Writes down how things stand with a shop; null when all is paid. */
	static void salva(ServerPlayer p, long ref, Conto now) {
		MinecraftServer server = p.level().getServer();
		Map<String, List<Conto>> all = new HashMap<>(LIBRO.di(server));
		List<Conto> mine = new ArrayList<>(all.getOrDefault(p.getUUID().toString(), List.of()));
		mine.removeIf(c -> c.ref() == ref);
		if (now != null) {
			mine.add(now);
		}
		if (mine.isEmpty()) {
			all.remove(p.getUUID().toString());
		} else {
			all.put(p.getUUID().toString(), List.copyOf(mine));
		}
		LIBRO.salva(server, Map.copyOf(all));
	}

	private static void ricorda(ServerPlayer p) {
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		for (Conto c : LIBRO.di(p.level().getServer()).getOrDefault(p.getUUID().toString(), List.of())) {
			if (c.daRicordare(day)) {
				salva(p, c.ref(), c.ricorda());
				PhoneService.notify(p, Component.literal(c.bottega()), "bottega", Component.translatable("trapani_mafia.conto.sms", Money.format(c.cents())));
				return;
			}
		}
	}
}
