package it.trapanimafia.realestate.uso;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Who has a home left to them (phase 21 [CI-46]): the letter, the yes and the no. The rules are in {@link Eredita}. Server thread. */
public final class Eredi {
	private static final DelMondo<Map<String, Eredita>> LETTERE = new DelMondo<>("eredita", Codec.unboundedMap(Codec.STRING, Eredita.CODEC), Map.of());

	private Eredi() {
	}

	public static void register() {
		Pagine.register("eredita", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Eredita e = di(p);
				return e == null ? null : Eredita.pagina(e, giorno(p.level().getServer()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				risponde(p, action.equals("accetta"));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 151) {
				server.getPlayerList().getPlayers().forEach(p -> guarda(server, p));
			}
		});
	}

	private static long giorno(MinecraftServer server) {
		return CityCalendar.day(server.overworld().getOverworldClockTime());
	}

	/** The letter a player has to answer, or null. */
	public static Eredita di(ServerPlayer p) {
		Eredita e = LETTERE.di(p.level().getServer()).get(p.getUUID().toString());
		return e == null || e.key().isEmpty() ? null : e;
	}

	private static void salva(MinecraftServer server, String who, Eredita e) {
		Map<String, Eredita> all = new HashMap<>(LETTERE.di(server));
		all.put(who, e);
		LETTERE.salva(server, Map.copyOf(all));
	}

	private static void guarda(MinecraftServer server, ServerPlayer p) {
		String who = p.getUUID().toString();
		long day = giorno(server);
		Eredita e = LETTERE.di(server).get(who);
		if (e == null) {
			double hour = CityCalendar.hour(server.overworld().getOverworldClockTime());
			long known = p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) / 24_000;
			if (hour < 9 || hour > 13 || !Eredita.arriva(who, known, day) || RealEstateService.haTroppeCase(server, p.getUUID())) {
				return;
			}
			List<RealEstateService.Offer> near = RealEstateService.offers(p);
			if (!near.isEmpty()) {
				RealEstateService.Offer o = near.getLast();
				e = Eredita.di(o.key(), o.label(), o.x(), o.z(), o.priceCents(), day);
				salva(server, who, e);
				PhoneService.notify(p, Component.translatable("trapani_mafia.eredita.mittente"), "notaio", Component.translatable("trapani_mafia.eredita.sms", o.label()));
			}
		} else if (!e.key().isEmpty() && (day > e.scade() || !RealEstateService.libera(server, e.key()))) {
			salva(server, who, Eredita.FATTA);
			p.sendSystemMessage(Component.translatable("trapani_mafia.eredita.msg.scaduta").withStyle(ChatFormatting.GRAY));
		}
	}

	private static void risponde(ServerPlayer p, boolean yes) {
		MinecraftServer server = p.level().getServer();
		Eredita e = di(p);
		if (e == null) {
			return;
		}
		if (yes) {
			if (!RealEstateService.libera(server, e.key()) || RealEstateService.haTroppeCase(server, p.getUUID())) {
				return;
			}
			if (!EconomyService.pay(p, e.costa(), "trapani_mafia.ledger.eredita", e.label())) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(e.costa())).withStyle(ChatFormatting.RED));
				return;
			}
			RealEstateService.compra(p, e.key(), e.label(), e.x(), e.z(), e.pagata(), null);
		}
		salva(server, p.getUUID().toString(), Eredita.FATTA);
		p.sendSystemMessage(Component.translatable("trapani_mafia.eredita.msg." + (yes ? "accettata" : "rinunciata"), e.label()).withStyle(yes ? ChatFormatting.GREEN : ChatFormatting.GRAY));
	}
}
