package it.trapanimafia.provincia;

import it.trapanimafia.civic.Autobotte;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Piazze.Largo;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * A tanker for a town without water (phase 20 [PV-14]): on a dry day of the turns, where nobody has been found to drive it, a player with the licence takes the tank lorry of
 * the Protezione civile in Trapani and drives it on the real roads to the square of that town; there the neighbours come with their jerrycans, and the lorry stays with them
 * till the evening. The petrol is paid back, the rest is esteem.
 */
public final class GiroAutobotte {
	private static final String KEY = "trapani_mafia.giro_autobotte.";
	/** Client -> server: from the page of a comune, «I drive the tanker there». */
	public record Prendi(String comune) implements CustomPacketPayload {
		public static final Type<Prendi> TYPE = new Type<>(TrapaniIds.id("autobotte_prendi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Prendi> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Prendi::comune, Prendi::new);

		@Override
		public Type<Prendi> type() {
			return TYPE;
		}
	}

	/** Until when one can set out, how near the square counts as there, how slow is standing still, what the petrol is worth in cents. */
	public static final double ULTIMA = 16;
	private static final double QUI = 26, STILL = 0.06, SERA = 18.6;
	private static final long BENZINA = 2_000;

	private record Viaggio(UUID truck, String comune, long day) {
	}

	private record Arrivo(UUID truck, long day) {
	}

	private static final Map<UUID, Viaggio> VIAGGI = new HashMap<>();
	private static final Map<String, Arrivo> ARRIVI = new HashMap<>();
	/** When somebody last brought the water to a town: written with the world, the lorry in the square is not. */
	private static final it.trapanimafia.core.Oggi PORTATA = new it.trapanimafia.core.Oggi("giro_autobotte");

	private GiroAutobotte() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Prendi.TYPE, Prendi.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Prendi.TYPE, (c, context) -> prendi(context.player(), c.comune()));
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 14) {
				tick(level);
			}
		});
	}

	static void clear() {
		VIAGGI.clear();
		ARRIVI.clear();
	}

	/** Whether a player has brought the tanker to a town today. */
	static boolean arrivata(String comune, long day) {
		Arrivo a = ARRIVI.get(comune);
		return a != null && a.day() == day || PORTATA.getOrDefault(comune, -1) == day;
	}

	/** Whether a town waits for somebody to drive the tanker there: a dry day of the turns with no tanker of its own. Both sides. */
	public static boolean serve(StatoProvincia s, String comune, long day, double hour) {
		return Acquedotto.secco(s, comune, day) && !Acquedotto.autobotte(s, comune, day) && hour >= 6 && hour < ULTIMA && !Comuni.of(comune).isola();
	}

	private static void prendi(ServerPlayer p, String comune) {
		if (!(p.level() instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL || !Comuni.IDS.contains(comune)) {
			return;
		}
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		String why = !serve(s, comune, day, CityCalendar.hour(clock)) || arrivata(comune, day) ? "non_serve" : VIAGGI.containsKey(p.getUUID()) ? "gia" : !Autoscuola.licensed(p, VehicleType.CISTERNA) ? "patente"
				: AcquaInPaese.paese(p.getX(), p.getZ()) != null || !CityRepository.get().data().inRegion((int) p.getX(), (int) p.getZ()) ? "da_trapani" : null;
		if (why == null && Piazze.di(comune) == null) {
			why = "un_momento";
		}
		CityLocator.StreetHit hit = why != null ? null : CityLocator.nearestStreet(CityRepository.get(), p.getX(), p.getZ(), 60);
		double[] park = hit == null ? null : RoadWalk.park(hit.road(), p.getBlockX(), p.getBlockZ());
		VehicleEntity truck = park == null ? null : VehiclesFeature.type(VehicleType.CISTERNA).create(city, EntitySpawnReason.EVENT);
		if (truck == null) {
			p.sendSystemMessage(Component.translatable(KEY + (why == null ? "niente_strada" : why), Comuni.of(comune).nome()).withStyle(ChatFormatting.GRAY));
			return;
		}
		truck.snapTo(park[0], CityTerrain.surfaceY(city, park[0], park[1]), park[1], (float) park[2], 0f);
		truck.setYBodyRot((float) park[2]);
		truck.setYHeadRot((float) park[2]);
		truck.setColor(0);
		VehiclesFeature.affida(truck, p.getUUID());
		if (!city.addFreshEntity(truck)) {
			return;
		}
		VIAGGI.put(p.getUUID(), new Viaggio(truck.getUUID(), comune, day));
		Largo to = Piazze.di(comune);
		meta(p, to.x(), to.z(), Comuni.of(comune).nome());
		PhoneService.notify(p, Component.translatable("trapani_mafia.allerta.mittente"), "comune", Component.translatable(KEY + "partenza", Comuni.of(comune).nome(), CityCalendar.clock(SERA - 0.6)));
	}

	private static void meta(ServerPlayer p, int x, int z, String label) {
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			ServerPlayNetworking.send(p, new Autisti.Meta(x, z, label, 0xFF1F4E9C));
		}
	}

	private static void tick(ServerLevel city) {
		if (VIAGGI.isEmpty() && ARRIVI.isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Iterator<Map.Entry<UUID, Viaggio>> i = VIAGGI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Viaggio> e = i.next();
			Viaggio v = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Entity found = city.getEntity(v.truck());
			Largo to = Piazze.di(v.comune());
			if (p == null || found == null && p.getVehicle() == null && hour >= SERA || v.day() != day || hour >= SERA || to == null) {
				if (p != null) {
					meta(p, 0, 0, "");
					p.sendSystemMessage(Component.translatable(KEY + "tardi", Comuni.of(v.comune()).nome()).withStyle(ChatFormatting.GRAY));
				}
				VehiclesFeature.ritira(v.truck());
				i.remove();
				continue;
			}
			if (found instanceof VehicleEntity truck && p.getVehicle() == truck && Math.hypot(truck.getX() - to.x(), truck.getZ() - to.z()) <= QUI && truck.passo() < STILL) {
				arriva(city, p, truck, v.comune(), to, day, hour);
				i.remove();
			}
		}
		// in the evening the lorry goes home, when nobody looks
		ARRIVI.entrySet().removeIf(e -> {
			Entity truck = city.getEntity(e.getValue().truck());
			boolean over = e.getValue().day() != day || hour >= SERA;
			if (over && truck != null && city.players().stream().allMatch(p -> p.distanceTo(truck) > 40)) {
				truck.discard();
				return true;
			}
			return over && truck == null && e.getValue().day() != day;
		});
	}

	/** In the square: the lorry stands at the kerb, the neighbours come. */
	private static void arriva(ServerLevel city, ServerPlayer p, VehicleEntity truck, String comune, Largo to, long day, double hour) {
		p.stopRiding();
		double[] at = to.accosto();
		truck.snapTo(at[0], CityTerrain.surfaceY(city, at[0], at[1]), at[1], to.yaw(), 0f);
		truck.setYBodyRot(to.yaw());
		truck.setYHeadRot(to.yaw());
		truck.setOwner(null);
		truck.setParked(true);
		ARRIVI.put(comune, new Arrivo(truck.getUUID(), day));
		PORTATA.put(comune, day);
		meta(p, 0, 0, "");
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		s.fatto(day, comune, "acqua_volontario");
		s.paesi.get(comune).sposta(Comuni.Problema.ACQUA, 2);
		ProvinciaServer.save(city.getServer());
		EconomyService.earn(p, BENZINA, true, "trapani_mafia.ledger.giro_autobotte", "Protezione civile");
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
		String when = Autobotte.sessione(hour) >= 0 ? "arrivata" : "arrivata_presto";
		p.sendSystemMessage(Component.translatable(KEY + when, Comuni.of(comune).nome(), Money.format(BENZINA), CityCalendar.clock(Autobotte.HOURS[1][0])).withStyle(ChatFormatting.GREEN));
	}
}
