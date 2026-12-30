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
 * On the way (phase 9 [2], phase 12 [AE 23-25], phase 20): once the hydrofoil is out of the harbour, or a coach, a train, a ferry has left with somebody ({@link Rotte}),
 * the place one goes to is told on a page with its postcard, and when one closes it one is there, on the quay, at the stop, before the station, with the postcard in the
 * pocket. Who plays alone finds the clock where the run gets there; with others online it does not move for anybody. From the feasts of the province one comes home as
 * before, in the evening, to the station of Trapani.
 */
public final class Gite {
	public static final List<String> ISLANDS = List.of("favignana", "levanzo", "marettimo");
	/** Where else one spends a day without the map having it yet: Marsala, at the end of the train. */
	public static final String MARSALA = "marsala";
	/** Who is on the islands now, and since which day. */
	private static final Map<UUID, Long> AWAY = new HashMap<>();
	/** Where who is away is. */
	private static final Map<UUID, String> WHERE = new HashMap<>();

	/** A run somebody is on, and how many minutes late it is. */
	private record InViaggio(Rotte.Corsa corsa, int late) {
	}

	private static final Map<UUID, InViaggio> ON_THE_WAY = new HashMap<>();

	/**
	 * One is on the way: the screen with the page and the postcard of a place.
	 *
	 * @param verso where one gets off, when the screen is closed; empty when one comes home to Trapani from a feast
	 */
	public record Gita(String island, String verso) implements CustomPacketPayload {
		public static final Type<Gita> TYPE = new Type<>(TrapaniIds.id("gita_egadi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Gita> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Gita::island, ByteBufCodecs.STRING_UTF8, Gita::verso, Gita::new);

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
		ServerPlayNetworking.registerGlobalReceiver(Ritorno.TYPE, (r, context) -> {
			if (!arrives(context.player())) {
				back(context.player(), r.island());
			}
		});
	}

	static void clear() {
		AWAY.clear();
		WHERE.clear();
		ON_THE_WAY.clear();
	}

	// ------------------------------------------------------------------ the runs of the province: one gets off where they go

	/** A run leaves with a player: the page of the place, to read on the way. */
	static void parte(ServerPlayer p, Rotte.Corsa c, int late) {
		p.stopRiding();
		ON_THE_WAY.put(p.getUUID(), new InViaggio(c, late));
		Arrivi.prepara(p, c.a(), c.mezzo());
		ServerPlayNetworking.send(p, new Gita(Rotte.pagina(c.a().equals(Rotte.TRAPANI) ? c.da() : c.a()), c.a()));
	}

	/** The end of the way: the clock where the run gets there, for who plays alone; the player at the stop, on the quay, before the station. */
	private static boolean arrives(ServerPlayer p) {
		InViaggio v = ON_THE_WAY.remove(p.getUUID());
		if (v == null) {
			return false;
		}
		if (Provincia.alone(p)) {
			Provincia.skip(p, Math.round((v.corsa.minuti() + v.late) * 1000 / 60.0));
		}
		lands(p, v.corsa.a(), v.corsa.mezzo());
		return true;
	}

	/** Who left the game on the way: there, without the clock. */
	static void lost(ServerPlayer p) {
		InViaggio v = ON_THE_WAY.remove(p.getUUID());
		if (v != null) {
			Arrivi.porta(p, v.corsa.a(), v.corsa.mezzo());
		}
	}

	/** In a place, with its postcard in the pocket the first time, and the runs to come home by. */
	private static void lands(ServerPlayer p, String place, it.trapanimafia.core.provincia.Fermate.Mezzo mezzo) {
		String stop = Arrivi.porta(p, place, mezzo);
		var card = BuiltInRegistries.ITEM.getOptional(TrapaniIds.id("cartolina_" + place));
		if (card.isPresent() && !place.equals(Rotte.TRAPANI) && !p.getInventory().hasAnyMatching(s -> s.is(card.get()))) {
			ItemStack one = new ItemStack(card.get());
			if (!p.getInventory().add(one)) {
				p.drop(one, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.arrivo", Rotte.nome(place), stop).withStyle(ChatFormatting.AQUA));
		if (place.equals(Rotte.TRAPANI)) {
			return;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		Rotte.Prossima home = Rotte.prossima(Arrivi.qui(place, mezzo), Rotte.TRAPANI, day, CityCalendar.hour(clock));
		if (home != null) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.provincia.per_tornare." + (home.day() == day ? "oggi" : "poi"), Provincia.mezzo(home.corsa()), it.trapanimafia.core.provincia.Corriere.ora(home.corsa().parte()))
					.withStyle(ChatFormatting.GRAY));
		}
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
			ServerPlayNetworking.send(p, new Gita(place, ISLANDS.contains(place) || place.equals(MARSALA) ? place : ""));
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
		boolean feast = Feste.PLACES.contains(island), there = ISLANDS.contains(island) || island.equals(MARSALA);
		if (AWAY.remove(p.getUUID()) == null || !there && !feast) {
			return;
		}
		WHERE.remove(p.getUUID());
		if (there) {
			// with the hydrofoil that has left the harbour, or with the train of Marsala: the rest of the way, and one is there
			p.stopRiding();
			if (Provincia.alone(p)) {
				Provincia.skip(p, island.equals(MARSALA) ? 400 : island.equals("marettimo") ? 1100 : 450);
			}
			lands(p, island, island.equals(MARSALA) ? it.trapanimafia.core.provincia.Fermate.Mezzo.TRENO : it.trapanimafia.core.provincia.Fermate.Mezzo.NAVE);
			return;
		}
		p.stopRiding();
		var server = p.level().getServer();
		boolean alone = server.getPlayerList().getPlayerCount() == 1;
		if (alone) {
			// the evening coach or train home at its hour
			double now = CityCalendar.hour(server.overworld().getOverworldClockTime());
			Provincia.skip(p, Math.max(2000, (long) (((Feste.home(island) - now + 24) % 24) * 1000)));
		}
		Vec3 at = station();
		p.teleportTo(TrapaniWorld.level(server), at.x, at.y, at.z, Set.of(), 90f, 0f, true);
		ItemStack card = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("cartolina_" + island)));
		if (!p.getInventory().add(card)) {
			p.drop(card, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.feste.ritorno", Component.translatable("trapani_mafia.egadi.isola." + island)).withStyle(ChatFormatting.AQUA));
	}
}
