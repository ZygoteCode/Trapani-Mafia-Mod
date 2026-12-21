package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.core.provincia.Corriere;
import it.trapanimafia.core.provincia.Pendolari;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.signals.Linee;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.Map;

/**
 * The province by stages (phase 12): every comune beyond the map is a day trip with a declared jump in time, as the Egadi already are. From the «Provincia» app,
 * who stands where the trip leaves (the coaches at the Terminal, the trains at the station, the night ferry for Pantelleria at the port) buys the ticket; the
 * coaches leave at the time of their timetable (phase 20 [PV-6]): one waits at the Terminal, and who is not there keeps the ticket for the next run. The day
 * is told by the page of the comune and its postcard; one comes back in the evening (from Pantelleria, the next morning). The comuni already on the map are
 * reached on foot, by car or by the cableway, and the islands of the Egadi with the hydrofoil, as before.
 */
public final class Provincia {
	/** A comune beyond the map: its name, how one gets there, in how long. */
	public record Meta(String name, String travel, int minutes) {
		/** The ticket, in cents. */
		public long price() {
			return switch (travel) {
				case "train" -> 500;
				case "ferry" -> 4_500;
				case "hydrofoil" -> 2_500;
				default -> 600;
			};
		}

		/** Whether one leaves from here with a ticket bought in the app: coaches, trains and the night ferry. */
		public boolean byTicket() {
			return travel.equals("bus") || travel.equals("train") || travel.equals("ferry");
		}
	}

	/** The comuni beyond the map, from the pages of the studies (assets/trapani_mafia/memoria/provincia_*.json). */
	public static final Map<String, Meta> TRIPS = Map.ofEntries(
			// TRIPS-BEGIN
			Map.entry("custonaci", new Meta("Custonaci", "bus", 30)),
			Map.entry("buseto_palizzolo", new Meta("Buseto Palizzolo", "bus", 40)),
			Map.entry("san_vito_lo_capo", new Meta("San Vito Lo Capo", "bus", 85)),
			Map.entry("alcamo", new Meta("Alcamo", "bus", 55)),
			Map.entry("castellammare_del_golfo", new Meta("Castellammare del Golfo", "bus", 56)),
			Map.entry("calatafimi_segesta", new Meta("Calatafimi-Segesta", "bus", 43)),
			Map.entry("vita", new Meta("Vita", "bus", 43)),
			Map.entry("salemi", new Meta("Salemi", "bus", 50)),
			Map.entry("gibellina", new Meta("Gibellina", "bus", 59)),
			Map.entry("santa_ninfa", new Meta("Santa Ninfa", "bus", 66)),
			Map.entry("partanna", new Meta("Partanna", "bus", 75)),
			Map.entry("poggioreale", new Meta("Poggioreale", "bus", 75)),
			Map.entry("salaparuta", new Meta("Salaparuta", "bus", 79)),
			Map.entry("petrosino", new Meta("Petrosino", "train", 49)),
			Map.entry("mazara_del_vallo", new Meta("Mazara del Vallo", "train", 60)),
			Map.entry("campobello_di_mazara", new Meta("Campobello di Mazara", "train", 74)),
			Map.entry("castelvetrano", new Meta("Castelvetrano", "train", 90)),
			Map.entry("pantelleria", new Meta("Pantelleria", "ferry", 450))
			// TRIPS-END
	);

	/** Client -> server: the player leaves for a comune. */
	public record Vai(String id) implements CustomPacketPayload {
		public static final Type<Vai> TYPE = new Type<>(TrapaniIds.id("provincia_vai"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Vai> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Vai::id, Vai::new);

		@Override
		public Type<Vai> type() {
			return TYPE;
		}
	}

	/** Whether the boat for a comune sails on a day: set by the province that lives, which knows the sea [PV-9]. */
	public static volatile java.util.function.BiPredicate<String, Long> sails = (comune, day) -> true;

	private Provincia() {
	}

	static void register() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 10 == 3) {
				tick(level);
			}
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> TICKETS.clear());
		PayloadTypeRegistry.serverboundPlay().register(Vai.TYPE, Vai.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Vai.TYPE, (v, context) -> go(context.player(), v.id()));
	}

	/** Where a trip leaves from: the Terminal for the coaches, the station for the trains, the port for the ferry. */
	public static Vec3 departure(Meta m) {
		return m.travel().equals("ferry") ? Gite.quay(it.trapanimafia.world.live.mare.Navigazione.HYDROFOIL_B) : m.travel().equals("bus") ? terminal() : Gite.station();
	}

	/** By the shelters of the Terminal, where the coaches of the towns stand. */
	static Vec3 terminal() {
		double x = Linee.TERMINAL_X + 1.5, z = Linee.TERMINAL_Z + 1.5;
		return new Vec3(x, CityTerrain.standY(x, z), z);
	}

	/** Whether a player at a place can leave for a comune now. */
	public static boolean canLeave(double x, double z, String id) {
		Meta m = TRIPS.get(id);
		if (m == null || !m.byTicket()) {
			return false;
		}
		Vec3 at = departure(m);
		return Math.hypot(at.x - x, at.z - z) < HERE;
	}

	private static void go(ServerPlayer p, String id) {
		Meta m = TRIPS.get(id);
		if (m == null || !canLeave(p.getX(), p.getZ(), id)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.provincia.lontano"));
			return;
		}
		if (m.travel().equals("bus")) {
			ticket(p, id, m);
			return;
		}
		if (m.travel().equals("ferry") && !sails.test(id, CityCalendar.day(p.level().getOverworldClockTime()))) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.mare_grosso", m.name()).withStyle(ChatFormatting.YELLOW));
			return;
		}
		if (!EconomyService.pay(p, m.price(), "trapani_mafia.ledger.provincia", id)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.partenza." + m.travel(), Money.format(m.price())).withStyle(ChatFormatting.AQUA));
		Gite.begin(p, CityCalendar.day(p.level().getOverworldClockTime()), id);
	}

	// ------------------------------------------------------------------ the coaches, at their time

	/** A ticket not used yet: for where, with which run, of which day. */
	record Biglietto(String comune, Corriere.Corsa corsa, long day, boolean told) {
	}

	private static final Map<UUID, Biglietto> TICKETS = new HashMap<>();
	/** How far from the shelters one may be when the coach leaves. */
	private static final double HERE = 48;

	/** The next run for a comune from a moment on, today or on one of the next days: {day, run}; null when no coach goes there. */
	static Map.Entry<Long, Corriere.Corsa> next(String comune, long day, double hour, int late) {
		int now = (int) Math.floor(hour * 60);
		for (long d = day; d < day + 4; d++) {
			for (Corriere.Corsa c : Corriere.andata(comune, d)) {
				if (d > day || c.parte() + late > now) {
					return Map.entry(d, c);
				}
			}
		}
		return null;
	}

	/** Which run a player has a ticket for, or null. */
	public static Biglietto ticketOf(UUID player) {
		return TICKETS.get(player);
	}

	private static void ticket(ServerPlayer p, String id, Meta m) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (Linee.sciopero(day)) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.sciopero").withStyle(ChatFormatting.YELLOW));
			return;
		}
		Map.Entry<Long, Corriere.Corsa> run = next(id, day, CityCalendar.hour(clock), 0);
		if (run == null) {
			return;
		}
		Corriere.Corsa c = run.getValue();
		if (run.getKey() != day) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.corse_finite", m.name(), c.linea().codice(), Corriere.ora(c.parte())).withStyle(ChatFormatting.YELLOW));
			return;
		}
		Biglietto had = TICKETS.get(p.getUUID());
		if (had == null || !had.comune().equals(id)) {
			if (!EconomyService.pay(p, c.tappa().prezzo(), "trapani_mafia.ledger.provincia", id)) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
				return;
			}
		}
		TICKETS.put(p.getUUID(), new Biglietto(id, c, day, false));
		p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.biglietto", m.name(), Money.format(c.tappa().prezzo()), c.linea().codice(), Corriere.ora(c.parte())).withStyle(ChatFormatting.AQUA));
	}

	/** Twice a second: who has a ticket and is there leaves with the coach; who is not waits for the next one. */
	static void tick(ServerLevel city) {
		if (TICKETS.isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		int now = (int) Math.floor(hour * 60);
		for (Map.Entry<UUID, Biglietto> e : List.copyOf(TICKETS.entrySet())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Biglietto b = e.getValue();
			if (p == null) {
				continue;
			}
			boolean time = day > b.day() || day == b.day() && now >= b.corsa().parte();
			if (!time) {
				if (!b.told() && day == b.day() && b.corsa().parte() - now <= 8) {
					TICKETS.put(e.getKey(), new Biglietto(b.comune(), b.corsa(), b.day(), true));
					p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.tra_poco", b.corsa().linea().codice(), TRIPS.get(b.comune()).name()).withStyle(ChatFormatting.AQUA));
				}
				continue;
			}
			Vec3 at = terminal();
			if (p.level() == city && Math.hypot(p.getX() - at.x, p.getZ() - at.z) < HERE) {
				TICKETS.remove(e.getKey());
				p.stopRiding();
				int late = Pendolari.ritardo.applyAsInt(b.comune());
				p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.si_parte", b.corsa().linea().codice(), TRIPS.get(b.comune()).name(), Corriere.ora(b.corsa().arriva() + late)).withStyle(ChatFormatting.AQUA));
				if (late > 0) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.si_parte_tardi", late).withStyle(ChatFormatting.YELLOW));
				}
				Gite.begin(p, day, b.comune());
				continue;
			}
			Map.Entry<Long, Corriere.Corsa> again = next(b.comune(), day, hour, 0);
			if (again == null) {
				TICKETS.remove(e.getKey());
				continue;
			}
			TICKETS.put(e.getKey(), new Biglietto(b.comune(), again.getValue(), again.getKey(), false));
			p.sendSystemMessage(Component.translatable(again.getKey() == day ? "trapani_mafia.provincia.persa" : "trapani_mafia.provincia.persa_domani", TRIPS.get(b.comune()).name(), Corriere.ora(again.getValue().parte())).withStyle(ChatFormatting.YELLOW));
		}
	}
}
