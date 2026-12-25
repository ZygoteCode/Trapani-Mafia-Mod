package it.trapanimafia.events.porto;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.industria.Capannoni;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The player as a lorry driver of the islands (phase 19 [UL-42], TurnoCamion): in the afternoon the storeman of the wholesaler's depot in the industrial zone
 * gives a load for a shop of Favignana, Levanzo or Marettimo and a lorry; one drives it across the town to the queue before the stern of the evening ferry,
 * minding the ZTL and, in summer, the seafront closed to the heavy vehicles (the ordinances of the civic feature fine the lorry like the others); in the queue
 * the load goes on board and the trip is paid, more if before the boarding starts; after seven the ferry has gone. In the late afternoon a few drivers of the
 * town wait for the ferry at the bar nearest the port.
 */
public final class Camionisti implements DialogueOptions.Provider {
	public static final String DITTA = "Ortofrutta all'ingrosso";
	/** Blocks from the queue before the stern that count as in it; how slow is standing still. */
	static final double QUEUE = 22, STILL = 0.06;
	static final int BAR_MEN = 3;

	/** A trip going on: the lorry, the load, the island, the day. */
	record Viaggio(UUID lorry, String carico, String isola, long day) {
	}

	private static final Map<UUID, Viaggio> TRIPS = new HashMap<>();
	private static UUID storeman;
	private static Object storemanOf;
	private static int[] bar;
	private static Object barOf;

	private Camionisti() {
	}

	public static void register() {
		DialogueOptions.register(new Camionisti());
		Programme.register(Camionisti::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 9) {
				tick(server);
			}
		});
	}

	static synchronized UUID storeman() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (storemanOf != census) {
			storemanOf = census;
			storeman = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.profession() == Profession.OPERAIO && r.identity().age() >= 25)
					.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xCA410L))).map(Resident::id).orElse(null);
		}
		return storeman;
	}

	/** The bar nearest the stern of the ferry, {x, z}. */
	static synchronized int[] bar() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		if (barOf != city.data()) {
			barOf = city.data();
			bar = null;
			double best = Double.MAX_VALUE;
			for (Poi p : city.data().pois()) {
				if (p.kind() == PoiKind.BAR || p.kind() == PoiKind.CAFE) {
					double d = Math.hypot(p.blockX() - PortoMerci.STERN_X, p.blockZ() - PortoMerci.STERN_Z);
					if (d < best && d < 400) {
						best = d;
						bar = new int[] {p.blockX(), p.blockZ()};
					}
				}
			}
		}
		return bar;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (r.id().equals(storeman())) {
			int[] depot = Capannoni.grossista();
			return depot != null && TurnoCamion.offered(hour) ? new Programme.Duty(Activity.WORK, depot[0], depot[1]) : null;
		}
		// three drivers of the town wait for the evening ferry at the bar of the port
		if (r.profession() == Profession.AUTISTA && hour >= 17 && hour < TrafficoPorto.DEPARTS && Math.floorMod(CityHash.mix(r.id().getMostSignificantBits() ^ day), 40L) < BAR_MEN) {
			int[] at = bar();
			return at == null ? null : new Programme.Duty(Activity.BAR, at[0], at[1]);
		}
		return null;
	}

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (r.id().equals(storeman()) && r.activity == Activity.WORK && !TRIPS.containsKey(p.getUUID()) && TurnoCamion.offered(CityCalendar.hour(clock))) {
			long seed = day * 31 + p.getUUID().getLeastSignificantBits();
			out.add(new DialogueOptions.Option("camion_carico", Component.translatable("trapani_mafia.camion.opzione",
					Component.translatable("trapani_mafia.camion.carico." + TurnoCamion.carico(seed)), TurnoCamion.isola(seed)), 10));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("camion_carico") || !r.id().equals(storeman()) || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		if (!Autoscuola.licensed(p, VehicleType.CAMION)) {
			return DialogueOptions.Reply.of(say("trapani_mafia.camion.dice.patente"));
		}
		int[] depot = Capannoni.grossista();
		if (depot == null) {
			return null;
		}
		long day = CityCalendar.day(city.getOverworldClockTime()), seed = day * 31 + p.getUUID().getLeastSignificantBits();
		CityLocator.StreetHit hit = CityLocator.nearestStreet(CityRepository.get(), depot[0] + 0.5, depot[1] + 0.5, 60);
		double[] park = hit == null ? null : RoadWalk.park(hit.road(), depot[0], depot[1]);
		VehicleEntity lorry = park == null ? null : VehiclesFeature.type(VehicleType.CAMION).create(city, EntitySpawnReason.EVENT);
		if (lorry == null) {
			return null;
		}
		lorry.snapTo(park[0], CityTerrain.surfaceY(city, park[0], park[1]), park[1], (float) park[2], 0f);
		lorry.setYBodyRot((float) park[2]);
		lorry.setYHeadRot((float) park[2]);
		lorry.setColor((int) Math.floorMod(CityHash.mix(seed), (long) VehicleType.COLORS));
		VehiclesFeature.affida(lorry, p.getUUID());
		if (!city.addFreshEntity(lorry)) {
			return null;
		}
		String carico = TurnoCamion.carico(seed), isola = TurnoCamion.isola(seed);
		TRIPS.put(p.getUUID(), new Viaggio(lorry.getUUID(), carico, isola, day));
		boolean summer = DailyEvents.summer(day);
		PhoneService.notify(p, Component.literal(DITTA), "comune", Component.translatable(summer ? "trapani_mafia.camion.istruzioni_estate" : "trapani_mafia.camion.istruzioni"));
		// the load said in each language with its own name
		String key = "trapani_mafia.camion.dice.carico", load = "trapani_mafia.camion.carico." + carico;
		return DialogueOptions.Reply.of(new Spoken(ModLang.text(ModLang.SICILIAN, key, ModLang.text(ModLang.SICILIAN, load), isola),
				ModLang.text(ModLang.ITALIAN, key, ModLang.text(ModLang.ITALIAN, load), isola), ModLang.text(ModLang.ENGLISH, key, ModLang.text(ModLang.ENGLISH, load), isola), "comune"));
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (var it = TRIPS.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			Viaggio v = e.getValue();
			Entity found = city.getEntity(v.lorry());
			if (p == null || found == null || found.isRemoved() || v.day() != day) {
				VehiclesFeature.ritira(v.lorry());
				it.remove();
				continue;
			}
			if (TurnoCamion.gone(hour)) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.camion.perso", v.isola()).withStyle(ChatFormatting.RED));
				VehiclesFeature.ritira(v.lorry());
				it.remove();
				continue;
			}
			double queueX = PortoMerci.STERN_X - PortoMerci.AWAY_X * 20, queueZ = PortoMerci.STERN_Z - PortoMerci.AWAY_Z * 20;
			boolean there = Math.hypot(found.getX() - queueX, found.getZ() - queueZ) <= QUEUE && found instanceof VehicleEntity truck && truck.passo() < STILL;
			if (there && p.getVehicle() == found) {
				long pay = TurnoCamion.pay(hour);
				if (pay > 0) {
					EconomyService.earn(p, pay, true, "trapani_mafia.ledger.viaggio_camion", DITTA);
				}
				p.sendSystemMessage(Component.translatable("trapani_mafia.camion.imbarcato", Component.translatable("trapani_mafia.camion.carico." + v.carico()), v.isola(),
						Money.format(pay)).withStyle(ChatFormatting.GREEN));
				VehiclesFeature.ritira(v.lorry());
				it.remove();
				ConsegnaIsola.offri(p, v.isola(), v.carico());
			}
		}
	}
}
