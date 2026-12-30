package it.trapanimafia.events.porto;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The load of the islands taken to its shop (phase 19 [UL-42]): once the lorry is in the hold, who drove it may go with it. The night of the crossing is a declared jump; in the morning one is on the quay of Favignana, of Levanzo or of
 * Marettimo, with the paper of the delivery, and a shop of the island waits for the load until one in the afternoon. The shopkeeper signs, the firm pays the delivery and the ticket home.
 */
public final class ConsegnaIsola {
	/** Cents for the delivery, and for the hydrofoil back. */
	static final long CONSEGNA = 2_800, RITORNO = 1_300;
	/** When one lands, until when the shop waits, how near its door one has to be. */
	static final double SBARCO = 7.25, FINO = 13;
	static final double ALLA_PORTA = 6;

	record Consegna(String isola, String carico, String negozio, int x, int z, long day) {
		static final Codec<Consegna> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("isola").forGetter(Consegna::isola), Codec.STRING.fieldOf("carico").forGetter(Consegna::carico),
				Codec.STRING.fieldOf("negozio").forGetter(Consegna::negozio), Codec.INT.fieldOf("x").forGetter(Consegna::x), Codec.INT.fieldOf("z").forGetter(Consegna::z), Codec.LONG.fieldOf("day").forGetter(Consegna::day))
				.apply(i, Consegna::new));
	}

	private static DelMondo<Map<String, Consegna>> consegne;

	private ConsegnaIsola() {
	}

	public static void register() {
		consegne = new DelMondo<>("consegne_isole", Codec.unboundedMap(Codec.STRING, Consegna.CODEC), Map.of());
		Riparo.server(server -> {
			if (server.getTickCount() % 20 == 3) {
				tick(server);
			}
		});
	}

	/** The shop a load goes to on an island: the nearest to the quay among those that would buy it, or any shop; null when the island has none on the map. */
	static Poi negozio(String isola, String carico) {
		Fermate.Fermata quay = Fermate.of(isola.toLowerCase(Locale.ROOT), Fermate.Mezzo.NAVE);
		CityRepository.Loaded data = quay == null ? null : CityRepository.at(quay.x(), quay.z());
		if (data == null) {
			return null;
		}
		Set<PoiKind> wanted = switch (carico) {
			case "frutta" -> Set.of(PoiKind.GREENGROCER, PoiKind.SUPERMARKET, PoiKind.CONVENIENCE);
			case "acqua" -> Set.of(PoiKind.BAR, PoiKind.CAFE, PoiKind.SUPERMARKET, PoiKind.CONVENIENCE, PoiKind.RESTAURANT);
			default -> Set.of(PoiKind.HARDWARE, PoiKind.HOTEL, PoiKind.SUPERMARKET, PoiKind.CONVENIENCE);
		};
		Poi best = null, any = null;
		double bestD = 1_600, anyD = 1_600;
		for (Poi p : data.data().pois()) {
			double d = Math.hypot(p.blockX() - quay.x(), p.blockZ() - quay.z());
			if (d < bestD && wanted.contains(p.kind())) {
				best = p;
				bestD = d;
			}
			if (d < anyD && (p.kind() == PoiKind.BAR || p.kind() == PoiKind.CAFE || p.kind() == PoiKind.RESTAURANT || p.kind() == PoiKind.CONVENIENCE || p.kind() == PoiKind.SUPERMARKET)) {
				any = p;
				anyD = d;
			}
		}
		return best != null ? best : any;
	}

	/** The load is in the hold: does one go with it? */
	static void offri(ServerPlayer p, String isola, String carico) {
		if (negozio(isola, carico) == null) {
			return;
		}
		Fermate.Fermata quay = Fermate.of(isola.toLowerCase(Locale.ROOT), Fermate.Mezzo.NAVE);
		ServerLevel level = TrapaniWorld.level(p.level().getServer());
		if (quay != null && level != null) {
			it.trapanimafia.world.Arrivo.prepara(level, quay.x(), quay.z()); // while one thinks about it
		}
		Scelte.chiedi(p, Component.translatable("trapani_mafia.isola.titolo"), Component.translatable("trapani_mafia.isola.chiede", isola), List.of(
				new Scelte.Opzione(Component.translatable("trapani_mafia.isola.sale"), q -> parte(q, isola, carico)), Scelte.Opzione.esce(Component.translatable("trapani_mafia.isola.resta"), q -> {
				})));
	}

	private static void parte(ServerPlayer p, String isola, String carico) {
		MinecraftServer server = p.level().getServer();
		ServerLevel city = TrapaniWorld.level(server);
		Fermate.Fermata quay = Fermate.of(isola.toLowerCase(Locale.ROOT), Fermate.Mezzo.NAVE);
		Poi shop = negozio(isola, carico);
		if (city == null || quay == null || shop == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		p.stopRiding();
		if (server.getPlayerList().getPlayerCount() == 1) {
			long wait = Math.round((24 - CityCalendar.hour(clock) + SBARCO) * 1000);
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time add " + wait);
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				city.getChunk((quay.x() >> 4) + dx, (quay.z() >> 4) + dz);
			}
		}
		BlockPos at = it.trapanimafia.residents.sim.PopulationDirector.walkableNear(city, new BlockPos(quay.x(), CityTerrain.standY(quay.x(), quay.z()), quay.z()));
		at = at == null ? new BlockPos(quay.x(), CityTerrain.standY(quay.x(), quay.z()), quay.z()) : at;
		p.teleportTo(city, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), quay.yaw(), 0f, true);
		String name = name(shop);
		int[] door = porta(shop);
		Map<String, Consegna> all = new HashMap<>(consegne.di(server));
		all.put(p.getUUID().toString(), new Consegna(isola, carico, name, door[0], door[1], day + 1));
		consegne.salva(server, Map.copyOf(all));
		p.sendSystemMessage(Component.translatable("trapani_mafia.isola.arrivo", isola, Component.translatable("trapani_mafia.camion.carico." + carico), name.isEmpty() ? Component.translatable("trapani_mafia.isola.negozio") : Component.literal(name))
				.withStyle(ChatFormatting.AQUA));
		UUID who = p.getUUID();
		TrapaniScheduler.later(20, s -> {
			ServerPlayer q = s.getPlayerList().getPlayer(who);
			if (q != null) {
				pin(q, door);
			}
		});
	}

	private static String name(Poi shop) {
		CityRepository.Loaded data = CityRepository.at(shop.blockX(), shop.blockZ());
		String n = data == null ? null : data.data().string(shop.name());
		return n == null ? "" : n;
	}

	/** The door of the shop, or the shop itself. */
	private static int[] porta(Poi shop) {
		return CityLocator.porta(CityRepository.at(shop.blockX(), shop.blockZ()), shop.blockX(), shop.blockZ());
	}

	private static void pin(ServerPlayer p, int[] at) {
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			ServerPlayNetworking.send(p, at == null ? new Autisti.Meta(0, 0, "", 0) : new Autisti.Meta(at[0], at[1], "trapani_mafia.isola.meta", 0xFF2E8B57));
		}
	}

	private static void tick(MinecraftServer server) {
		Map<String, Consegna> all = consegne.di(server);
		ServerLevel city = all.isEmpty() ? null : TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Map.Entry<String, Consegna> e : List.copyOf(all.entrySet())) {
			Consegna c = e.getValue();
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(e.getKey()));
			boolean late = day > c.day || day == c.day && hour >= FINO;
			boolean there = p != null && p.level() == city && Math.hypot(p.getX() - c.x - 0.5, p.getZ() - c.z - 0.5) < ALLA_PORTA;
			if (!late && !there) {
				continue;
			}
			Map<String, Consegna> left = new HashMap<>(consegne.di(server));
			left.remove(e.getKey());
			consegne.salva(server, Map.copyOf(left));
			if (p == null) {
				continue;
			}
			pin(p, null);
			if (late) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.isola.tardi", c.isola).withStyle(ChatFormatting.YELLOW));
				continue;
			}
			EconomyService.earn(p, CONSEGNA + RITORNO, true, "trapani_mafia.ledger.viaggio_camion", Camionisti.DITTA);
			p.sendSystemMessage(Component.translatable("trapani_mafia.isola.firmata", c.negozio.isEmpty() ? Component.translatable("trapani_mafia.isola.negozio") : Component.literal(c.negozio), Money.format(CONSEGNA), Money.format(RITORNO))
					.withStyle(ChatFormatting.GREEN));
		}
	}
}
