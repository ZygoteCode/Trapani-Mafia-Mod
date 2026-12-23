package it.trapanimafia.viaggi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.core.provincia.Corriere;
import it.trapanimafia.core.provincia.Fermate;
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
 * The trips in the province (phase 12, and since the towns are all there phase 20 [PV-6, PV-8, PV-9]): from the «Provincia» app, who stands at a stop buys the ticket for
 * another place of the lines that go by it ({@link Rotte}): the coaches at the Terminal and in the squares of the towns, the trains at the stations, the boats at the quays.
 * The run leaves at the time of its timetable; who is not there keeps the ticket for the next one, and who plays alone can sit down and wait for it. The way is a page to
 * read with the postcard of the place ({@link Gite}), with a declared jump in time, and at the end of it one gets off there, for real.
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
		pagati = new DelMondo<>("biglietti", Codec.unboundedMap(Codec.STRING, Biglietto.CODEC), Map.of());
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			TICKETS.clear();
			pagati.di(server).forEach((who, b) -> TICKETS.put(UUID.fromString(who), b));
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> TICKETS.clear());
		// who leaves the game on the way gets off where the run was going
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Gite.lost(handler.getPlayer()));
		PayloadTypeRegistry.serverboundPlay().register(Vai.TYPE, Vai.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Vai.TYPE, (v, context) -> go(context.player(), v.id()));
	}

	/** By the shelters of the Terminal, where the coaches of the towns stand. */
	static Vec3 terminal() {
		double x = Linee.TERMINAL_X + 1.5, z = Linee.TERMINAL_Z + 1.5;
		return new Vec3(x, CityTerrain.standY(x, z), z);
	}

	/** Whether from a place one can leave for a comune, or for an island, one of these days. */
	public static boolean canLeave(double x, double z, String id) {
		List<Rotte.Luogo> here = Rotte.qui(x, z);
		return !here.isEmpty() && !Rotte.mete(here, 8).isEmpty() && Rotte.mete(here, 8).contains(id);
	}

	private static void go(ServerPlayer p, String id) {
		List<Rotte.Luogo> here = p.level().dimension() == TrapaniWorld.LEVEL ? Rotte.qui(p.getX(), p.getZ()) : List.of();
		if (here.isEmpty()) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.provincia.lontano"));
			return;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		Biglietto had = TICKETS.get(p.getUUID());
		if (had != null && had.corsa().a().equals(id) && here.contains(had.da())) {
			waits(p, had, clock);
			return;
		}
		Rotte.Prossima next = Rotte.prossima(here, id, day, CityCalendar.hour(clock));
		if (next == null) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.nessuna_corsa", Rotte.nome(id)).withStyle(ChatFormatting.YELLOW));
			return;
		}
		Rotte.Corsa c = next.corsa();
		// what one had paid for another place is lost only when that run was to leave from here
		if (!EconomyService.pay(p, c.prezzo(), "trapani_mafia.ledger.provincia", id)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return;
		}
		mette(p.level().getServer(), p.getUUID(), new Biglietto(next.day(), c, false));
		p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.biglietto." + (next.day() == day ? "oggi" : "poi"), Rotte.nome(id), Money.format(c.prezzo()), mezzo(c), Corriere.ora(c.parte()))
				.withStyle(ChatFormatting.AQUA));
		if (alone(p)) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.puoi_aspettare").withStyle(ChatFormatting.GRAY));
		}
	}

	/** «la corriera C5», «il treno», «la nave»: with the article, for the sentences. */
	static Component mezzo(Rotte.Corsa c) {
		return Component.translatable("trapani_mafia.provincia.mezzo." + c.mezzo().name().toLowerCase(java.util.Locale.ROOT) + (c.mezzo() == Fermate.Mezzo.NAVE && c.minuti() < 120 ? "_veloce" : ""), c.codice());
	}

	static boolean alone(ServerPlayer p) {
		return p.level().getServer().getPlayerList().getPlayerCount() == 1;
	}

	/** Moves the clock of the town on, for who plays alone. */
	static void skip(ServerPlayer p, long ticks) {
		var server = p.level().getServer();
		if (ticks > 0) {
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time add " + ticks);
		}
	}

	/** On the bench of the stop until two minutes before the run leaves: who plays alone need not look at the clock. */
	private static void waits(ServerPlayer p, Biglietto b, long clock) {
		if (!alone(p)) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.non_da_solo", Corriere.ora(b.corsa().parte())).withStyle(ChatFormatting.GRAY));
			return;
		}
		long until = b.day() * 24_000 - 6_000 + Math.round((b.corsa().parte() - 2) * 1000 / 60.0);
		if (until > clock) {
			skip(p, until - clock);
			p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.aspetti", Corriere.ora(b.corsa().parte() - 2)).withStyle(ChatFormatting.GRAY));
		}
	}

	// ------------------------------------------------------------------ the tickets, and the runs at their time

	/** A ticket not used yet: with which run, of which day, and whether one has been told that it is about to leave. */
	record Biglietto(long day, Rotte.Corsa corsa, boolean told) {
		private static final Codec<Rotte.Corsa> CORSA = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("da").forGetter(Rotte.Corsa::da), Codec.STRING.fieldOf("a").forGetter(Rotte.Corsa::a),
				Codec.STRING.xmap(Fermate.Mezzo::valueOf, Fermate.Mezzo::name).fieldOf("mezzo").forGetter(Rotte.Corsa::mezzo), Codec.STRING.fieldOf("codice").forGetter(Rotte.Corsa::codice), Codec.INT.fieldOf("parte").forGetter(Rotte.Corsa::parte),
				Codec.INT.fieldOf("arriva").forGetter(Rotte.Corsa::arriva), Codec.LONG.fieldOf("prezzo").forGetter(Rotte.Corsa::prezzo)).apply(i, Rotte.Corsa::new));
		static final Codec<Biglietto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("giorno").forGetter(Biglietto::day), CORSA.fieldOf("corsa").forGetter(Biglietto::corsa), Codec.BOOL.fieldOf("detto").forGetter(Biglietto::told))
				.apply(i, Biglietto::new));

		Rotte.Luogo da() {
			return new Rotte.Luogo(corsa.da(), corsa.mezzo());
		}
	}

	private static final Map<UUID, Biglietto> TICKETS = new HashMap<>();
	/** The same, saved: what has been paid for is still there tomorrow [NC3-309]. */
	private static DelMondo<Map<String, Biglietto>> pagati;

	private static void mette(net.minecraft.server.MinecraftServer server, UUID who, Biglietto ticket) {
		if (ticket == null) {
			TICKETS.remove(who);
		} else {
			TICKETS.put(who, ticket);
		}
		Map<String, Biglietto> all = new HashMap<>();
		TICKETS.forEach((k, b) -> all.put(k.toString(), b));
		pagati.salva(server, Map.copyOf(all));
	}

	/** Which run a player has a ticket for, or null. */
	static Biglietto ticketOf(UUID player) {
		return TICKETS.get(player);
	}

	/** A ticket sold aboard: the run leaves with who has it. */
	static void sell(ServerPlayer p, long day, Rotte.Corsa c) {
		mette(p.level().getServer(), p.getUUID(), new Biglietto(day, c, true));
	}

	/** How many minutes more a coach takes today, by the roads of the town at the other end; the trains and the boats keep their time. */
	static int late(Rotte.Corsa c) {
		return c.mezzo() != Fermate.Mezzo.CORRIERA ? 0 : Pendolari.ritardo.applyAsInt(c.a().equals(Rotte.TRAPANI) ? c.da() : c.a());
	}

	/** Twice a second: who has a ticket and is at the stop leaves with the run; who is not waits for the next one. */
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
			Rotte.Corsa c = b.corsa();
			boolean time = day > b.day() || day == b.day() && now >= c.parte();
			if (!time) {
				if (!b.told() && day == b.day() && c.parte() - now <= 8) {
					mette(city.getServer(), e.getKey(), new Biglietto(b.day(), c, true));
					p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.tra_poco", mezzo(c), Rotte.nome(c.a())).withStyle(ChatFormatting.AQUA));
				}
				continue;
			}
			// a run missed by hours is not the one that is leaving now
			boolean leaving = day == b.day() && now - c.parte() <= 12;
			if (leaving && p.level() == city && Rotte.qui(p.getX(), p.getZ()).contains(b.da())) {
				mette(city.getServer(), e.getKey(), null);
				int late = late(c);
				p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.si_parte", mezzo(c), Rotte.nome(c.a()), Corriere.ora(c.arriva() + late)).withStyle(ChatFormatting.AQUA));
				if (late > 0) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.si_parte_tardi", late).withStyle(ChatFormatting.YELLOW));
				}
				Gite.parte(p, c, late);
				continue;
			}
			Rotte.Prossima again = Rotte.prossima(List.of(b.da()), c.a(), day, hour);
			if (again == null) {
				mette(city.getServer(), e.getKey(), null);
				continue;
			}
			mette(city.getServer(), e.getKey(), new Biglietto(again.day(), again.corsa(), false));
			p.sendSystemMessage(Component.translatable(again.day() == day ? "trapani_mafia.provincia.persa" : "trapani_mafia.provincia.persa_domani", mezzo(c), Rotte.nome(c.a()), Corriere.ora(again.corsa().parte())).withStyle(ChatFormatting.YELLOW));
		}
	}
}
