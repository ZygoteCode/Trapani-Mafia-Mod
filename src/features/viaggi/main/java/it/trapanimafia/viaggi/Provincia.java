package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/**
 * The province by stages (phase 12): every comune beyond the map is a day trip with a declared jump in time, as the Egadi already are. From the «Provincia» app,
 * who stands where the trip leaves (the coaches and the trains beside the station, the night ferry for Pantelleria at the port) buys the ticket and goes; the day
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

	private Provincia() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Vai.TYPE, Vai.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Vai.TYPE, (v, context) -> go(context.player(), v.id()));
	}

	/** Where a trip leaves from: the station for coaches and trains, the port for the ferry. */
	public static Vec3 departure(Meta m) {
		return m.travel().equals("ferry") ? Gite.quay(it.trapanimafia.world.live.mare.Navigazione.HYDROFOIL_B) : Gite.station();
	}

	/** Whether a player at a place can leave for a comune now. */
	public static boolean canLeave(double x, double z, String id) {
		Meta m = TRIPS.get(id);
		if (m == null || !m.byTicket()) {
			return false;
		}
		Vec3 at = departure(m);
		return Math.hypot(at.x - x, at.z - z) < 48;
	}

	private static void go(ServerPlayer p, String id) {
		Meta m = TRIPS.get(id);
		if (m == null || !canLeave(p.getX(), p.getZ(), id)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.provincia.lontano"));
			return;
		}
		if (!EconomyService.pay(p, m.price(), "trapani_mafia.ledger.provincia", id)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.partenza." + m.travel(), Money.format(m.price())).withStyle(ChatFormatting.AQUA));
		Gite.begin(p, CityCalendar.day(p.level().getOverworldClockTime()), id);
	}
}
