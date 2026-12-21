package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.live.mare.Viaggio;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A day on the Egadi (phase 9 [2], phase 12 [AE 23-25]): the islands are not built, so once the hydrofoil is out of the harbour the day is told, as it is written in
 * docs/studi/PROVINCIA_AGRO_ERICINO.md, on a postcard one chooses (Favignana, Levanzo, Marettimo), and one comes back to the quay of Trapani with the postcard in the
 * pocket. Who plays alone comes back with the hydrofoil of the evening: the clock goes on to it; with others online it does not move for anybody.
 */
public final class Gite {
	public static final List<String> ISLANDS = List.of("favignana", "levanzo", "marettimo");
	/** Where else one spends a day without the map having it yet: Marsala, at the end of the train. */
	public static final String MARSALA = "marsala";
	/** Who is on the islands now, and since which day. */
	private static final Map<UUID, Long> AWAY = new HashMap<>();
	/** Where who is away is. */
	private static final Map<UUID, String> WHERE = new HashMap<>();

	/** The day begins: the screen of the islands. */
	public record Gita(String island) implements CustomPacketPayload {
		public static final Type<Gita> TYPE = new Type<>(TrapaniIds.id("gita_egadi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Gita> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Gita::island, Gita::new);

		@Override
		public Type<Gita> type() {
			return TYPE;
		}
	}

	/** The way back, from the island the player spent the day on. */
	public record Ritorno(String island) implements CustomPacketPayload {
		public static final Type<Ritorno> TYPE = new Type<>(TrapaniIds.id("ritorno_egadi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Ritorno> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Ritorno::island, Ritorno::new);

		@Override
		public Type<Ritorno> type() {
			return TYPE;
		}
	}

	private Gite() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Gita.TYPE, Gita.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Ritorno.TYPE, Ritorno.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Ritorno.TYPE, (r, context) -> back(context.player(), r.island()));
	}

	static void clear() {
		AWAY.clear();
	}

	/** Where one stands on the pier beside a berth of the hydrofoils. */
	static Vec3 quay(Viaggio.Ormeggio berth) {
		double x = berth == Navigazione.HYDROFOIL_A ? -91.5 : -127.5, z = berth.z() - 4;
		return new Vec3(x, CityTerrain.standY(x, z), z);
	}

	/** On the platform of the station of Trapani, beside where the trains stop. */
	static Vec3 station() {
		double[] p = it.trapanimafia.world.live.treno.Ferrovia.at(it.trapanimafia.world.live.treno.Treni.TRAPANI);
		double x = p[0] - p[3] * 3.2, z = p[1] + p[2] * 3.2;
		return new Vec3(x, CityTerrain.standY(x, z), z);
	}

	/** Out of the harbour with a player aboard: once a trip. */
	static void begin(ServerPlayer p, long day) {
		begin(p, day, ISLANDS.getFirst());
	}

	/** The day begins somewhere: the islands, or Marsala. */
	static void begin(ServerPlayer p, long day, String place) {
		if (AWAY.putIfAbsent(p.getUUID(), day) == null) {
			WHERE.put(p.getUUID(), place);
			ServerPlayNetworking.send(p, new Gita(place));
		}
	}

	/** Whether a player is away at a place now. */
	static boolean away(ServerPlayer p, String place) {
		return AWAY.containsKey(p.getUUID()) && place.equals(WHERE.get(p.getUUID()));
	}

	/** Back from a feast of the province, after the contest. */
	static void homeFrom(ServerPlayer p, String place) {
		back(p, place);
	}

	/** Back to the quay of Trapani: from the screen of the islands, or because the hydrofoil went out of sight with them still aboard. */
	static void home(ServerPlayer p) {
		if (AWAY.containsKey(p.getUUID())) {
			back(p, ISLANDS.getFirst());
		}
	}

	private static void back(ServerPlayer p, String island) {
		Provincia.Meta comune = Provincia.TRIPS.get(island);
		boolean feast = Feste.PLACES.contains(island) && (comune == null || island.equals(Feste.of(CityCalendar.day(p.level().getOverworldClockTime()))));
		comune = feast ? null : comune;
		if (AWAY.remove(p.getUUID()) == null || !ISLANDS.contains(island) && !island.equals(MARSALA) && !feast && comune == null) {
			return;
		}
		WHERE.remove(p.getUUID());
		p.stopRiding();
		var server = p.level().getServer();
		boolean alone = server.getPlayerList().getPlayerCount() == 1;
		if (alone) {
			// the evening hydrofoil: the clock goes on to it, who plays alone has spent the day away
			long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
			double home = Navigazione.clock(day, 17.85) + 200;
			long target = (long) (home > clock + 2000 ? home : clock + 6000);
			if (feast || comune != null) {
				// the evening coach or train home at its hour; from Pantelleria the night ferry, in the morning
				double now = CityCalendar.hour(clock), back = feast ? Feste.home(island) : comune.travel().equals("ferry") ? 8 : 19.5;
				target = clock + Math.max(2000, (long) (((back - now + 24) % 24) * 1000));
			}
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time add " + (target - clock));
		}
		Vec3 at = comune != null ? Provincia.departure(comune) : island.equals(MARSALA) || feast ? station() : quay(Navigazione.HYDROFOIL_A);
		p.teleportTo(TrapaniWorld.level(server), at.x, at.y, at.z, Set.of(), 90f, 0f, true);
		ItemStack card = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("cartolina_" + island)));
		if (!p.getInventory().add(card)) {
			p.drop(card, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		p.sendSystemMessage(comune != null ? Component.translatable("trapani_mafia.provincia.ritorno." + comune.travel(), comune.name()).withStyle(ChatFormatting.AQUA)
				: Component.translatable(feast ? "trapani_mafia.feste.ritorno" : island.equals(MARSALA) ? "trapani_mafia.treno.ritorno" : alone ? "trapani_mafia.egadi.ritorno_sera" : "trapani_mafia.egadi.ritorno", Component.translatable("trapani_mafia.egadi.isola." + island))
				.withStyle(ChatFormatting.AQUA));
	}
}
