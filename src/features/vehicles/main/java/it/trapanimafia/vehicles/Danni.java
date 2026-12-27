package it.trapanimafia.vehicles;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Numeri;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Damage, breakdowns and careful driving (phase 16 [NC-71]): a vehicle that runs into something at speed takes a knock, and its state goes down; under
 * sixty in a hundred the engine smokes, under thirty-five it loses its pace and stalls now and then, at nothing it breaks down: the hazard lights blink and the
 * triangle goes behind it. The road assistance is called from the phone and takes it to the nearest garage, where it is mended; the mechanic of a garage
 * mends one brought to the door. Whoever drives a day without a knock and without running anybody over is noticed by the town.
 */
public final class Danni implements DialogueOptions.Provider {
	public static final String SOCCORSO = Numeri.SOCCORSO;
	/** Under these the engine smokes, and is weak. */
	public static final int SMOKES = 60, WEAK = 35;
	/** What the tow costs, and every point of state the garage puts back, in cents. */
	public static final long TOW = 4000, POINT = 150;
	/** How long the tow truck takes to come, in ticks: half an hour of the town. */
	static final int COMING = 500;
	/** Blocks driven in a day without a knock for the town to notice. */
	static final double CAREFUL = 600;

	/** What somebody has driven today. */
	private record Guida(long day, double blocks, boolean knocked, boolean noticed) {
	}

	private static final Map<UUID, Guida> DRIVEN = new HashMap<>();
	private static Set<Long> garages;
	private static Object garagesOf;

	private Danni() {
	}

	static void register() {
		DialogueOptions.register(new Danni());
		Numeri.CALLS.put(SOCCORSO, Danni::call);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> clear());
	}

	/**
	 * The knock of a run into something: nothing when the vehicle was slow or slowed down by itself; more the faster it went. {@code before} and
	 * {@code now} are how far it went in the tick before and in this one, {@code max} the most it goes. Pure.
	 */
	public static int knock(double before, double now, float max) {
		if (before < max * 0.55 || now > before * 0.2) {
			return 0;
		}
		double hard = Math.min(1, (before / max - 0.55) / 0.45);
		return (int) Math.round(8 + 32 * hard);
	}

	/** How much of its pace a vehicle keeps in a state: all of it while it is sound, less and less when it is weak, nothing when broken down. Pure. */
	public static float pace(int state) {
		if (state <= 0) {
			return 0;
		}
		return state >= WEAK ? 1f : 0.6f + 0.4f * state / WEAK;
	}

	/** Every how many ticks the engine lets out a puff of smoke, 0 when it does not smoke. Pure. */
	public static int smoke(int state) {
		return state >= SMOKES ? 0 : 2 + Math.max(0, state) / 6;
	}

	/** Whether the engine stalls in a tick: only a weak one, about once in forty-five seconds of driving, the same on both sides. Pure. */
	public static boolean stalls(int state, int tick, int id) {
		return state > 0 && state < WEAK && Math.floorMod(tick * 31 + id * 7, 900) == 0;
	}

	/** What the garage asks to put a vehicle back as new. Pure. */
	public static long repair(int state) {
		return (100 - Math.clamp(state, 0, 100)) * POINT;
	}

	// ------------------------------------------------------------------ careful driving

	/** A knock or a run-over: the day is no longer clean. */
	static void knocked(ServerPlayer p, long day) {
		Guida g = DRIVEN.get(p.getUUID());
		DRIVEN.put(p.getUUID(), new Guida(day, g == null || g.day != day ? 0 : g.blocks, true, g != null && g.day == day && g.noticed));
	}

	/** Blocks driven: after enough of them without a knock, the town notices it, once a day. */
	static void drove(ServerPlayer p, long day, double blocks) {
		Guida g = DRIVEN.get(p.getUUID());
		if (g == null || g.day != day) {
			g = new Guida(day, 0, false, false);
		}
		g = new Guida(day, g.blocks + blocks, g.knocked, g.noticed);
		if (!g.knocked && !g.noticed && g.blocks >= CAREFUL) {
			g = new Guida(day, g.blocks, false, true);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			p.sendSystemMessage(Component.translatable("trapani_mafia.danni.prudente").withStyle(ChatFormatting.GREEN));
		}
		DRIVEN.put(p.getUUID(), g);
	}

	/** What a can brought to the side of the road costs besides the petrol, in cents; how many litres. */
	private static final long CHIAMATA = 1_500;
	private static final int LITRI = 5;

	/** The tow truck, one for the town, and who waits for it [NC2-20]; what it does for each when their turn comes; the others who have called. */
	private static final it.trapanimafia.core.Coda<UUID> CODA = new it.trapanimafia.core.Coda<>(1);
	private static final Map<UUID, java.util.function.Consumer<net.minecraft.server.MinecraftServer>> ATTESE = new HashMap<>();
	private static final Altri ALTRI = new Altri(1, 700);
	/** How long it is away for a car, after it has come. */
	private static final int LAVORO = 900;

	/** One waits for one's turn, or it comes at once. @return what is said on the phone */
	private static String aspetta(ServerPlayer p, java.util.function.Consumer<net.minecraft.server.MinecraftServer> job, String coming) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		long now = city.getGameTime(), clock = city.getOverworldClockTime();
		if (ATTESE.containsKey(p.getUUID()) || CODA.servito(p.getUUID())) {
			return "trapani_mafia.danni.soccorso.gia";
		}
		ALTRI.vivono(CODA, now, CityCalendar.day(clock), CityCalendar.hour(clock), false);
		ATTESE.put(p.getUUID(), job);
		if (CODA.chiama(p.getUUID(), 0, 700, now)) {
			parte(p.getUUID());
			return coming;
		}
		return "trapani_mafia.danni.soccorso.coda";
	}

	private static void parte(UUID who) {
		java.util.function.Consumer<net.minecraft.server.MinecraftServer> job = ATTESE.remove(who);
		if (job == null) {
			return;
		}
		TrapaniScheduler.later(COMING, job::accept);
		TrapaniScheduler.later(COMING + LAVORO, s -> CODA.libera(who));
	}

	/** Every second: the truck is free, and goes to the next one. */
	static void tick(ServerLevel city) {
		long now = city.getGameTime();
		if (now % 20 != 17 || ATTESE.isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime();
		ATTESE.keySet().removeIf(u -> {
			boolean gone = city.getServer().getPlayerList().getPlayer(u) == null;
			if (gone) {
				CODA.libera(u);
			}
			return gone;
		});
		ALTRI.vivono(CODA, now, CityCalendar.day(clock), CityCalendar.hour(clock), false);
		CODA.avanza(now);
		for (UUID u : List.copyOf(ATTESE.keySet())) {
			if (CODA.servito(u)) {
				parte(u);
				PhoneService.notify(city.getServer().getPlayerList().getPlayer(u), Component.translatable("trapani_mafia.danni.soccorso.mittente"), "soccorso", Component.translatable("trapani_mafia.danni.soccorso.tocca"));
			}
		}
	}

	static void clear() {
		CODA.svuota();
		ATTESE.clear();
		ALTRI.dimentica();
		Soccorso.clear();
		DRIVEN.clear();
		garages = null;
		garagesOf = null;
	}

	// ------------------------------------------------------------------ the road assistance and the garage

	/** The garages of the map, by their reference. */
	private static synchronized Set<Long> garages() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return Set.of();
		}
		if (garagesOf != city.data()) {
			garagesOf = city.data();
			garages = new HashSet<>();
			for (Poi poi : city.data().pois()) {
				if (poi.kind() == PoiKind.CAR_REPAIR) {
					garages.add(poi.osmRef());
				}
			}
		}
		return garages;
	}

	/** The garages that are not on the map, by where one stops before them, {x, z}: those of the towns (see the province). */
	public static final List<int[]> ALTRE = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** The nearest garage to a place, {x, z}, or null: one of the map about there, one of the towns, or else one of the city. */
	private static int[] garage(double x, double z) {
		int[] best = vicina(CityRepository.at((int) x, (int) z), x, z);
		for (int[] o : ALTRE) {
			if (Math.hypot(o[0] - x, o[1] - z) < 6_000 && (best == null || Math.hypot(o[0] - x, o[1] - z) < Math.hypot(best[0] - x, best[1] - z))) {
				best = o;
			}
		}
		return best != null ? best : vicina(CityRepository.get(), x, z);
	}

	private static int[] vicina(CityRepository.Loaded city, double x, double z) {
		int[] best = null;
		if (city != null) {
			for (Poi poi : city.data().pois()) {
				if (poi.kind() == PoiKind.CAR_REPAIR && (best == null || Math.hypot(poi.blockX() - x, poi.blockZ() - z) < Math.hypot(best[0] - x, best[1] - z))) {
					best = new int[] {poi.blockX(), poi.blockZ()};
				}
			}
		}
		return best;
	}

	/** The broken-down vehicle of a player, in the town, or null. */
	private static VehicleEntity broken(ServerPlayer p) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		if (city == null) {
			return null;
		}
		List<VehicleEntity> mine = city.getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(48), v -> p.getUUID().equals(v.owner()) && (v.condition() <= 0 || v.fuel() <= 0));
		return mine.isEmpty() ? null : mine.getFirst();
	}

	/** The phone call: the tow truck comes in half an hour, takes the vehicle to the nearest garage, and it is mended there; paid at the end. */
	private static String call(ServerPlayer p) {
		VehicleEntity v = broken(p);
		if (v == null) {
			return "trapani_mafia.danni.soccorso.nessuno";
		}
		UUID who = p.getUUID(), which = v.getUUID();
		if (v.condition() > 0) { // it is only thirsty: somebody comes with a can
			return aspetta(p, server -> {
				ServerPlayer owner = server.getPlayerList().getPlayer(who);
				ServerLevel city = TrapaniWorld.level(server);
				if (owner == null || city == null || !(city.getEntity(which) instanceof VehicleEntity car) || car.fuel() > 0) {
					return;
				}
				long cost = CHIAMATA + Carburante.cost(LITRI, it.trapanimafia.core.CityCalendar.day(city.getOverworldClockTime()));
				if (!EconomyService.pay(owner, cost, "trapani_mafia.ledger.soccorso_benzina", "trapani_mafia.controparte.officina")) {
					owner.sendSystemMessage(Component.translatable("trapani_mafia.danni.soccorso.soldi_benzina", Money.format(cost)).withStyle(ChatFormatting.RED));
					return;
				}
				car.refuel(LITRI);
				PhoneService.notify(owner, Component.translatable("trapani_mafia.danni.soccorso.mittente"), "soccorso", Component.translatable("trapani_mafia.danni.soccorso.benzina", LITRI, Money.format(cost)));
			}, "trapani_mafia.danni.soccorso.arriva_benzina");
		}
		return aspetta(p, server -> {
			ServerPlayer owner = server.getPlayerList().getPlayer(who);
			ServerLevel city = TrapaniWorld.level(server);
			if (owner == null || city == null || !(city.getEntity(which) instanceof VehicleEntity car) || car.condition() > 0) {
				return;
			}
			int[] g = garage(car.getX(), car.getZ());
			if (g == null) {
				return;
			}
			long cost = TOW + repair(0);
			if (!EconomyService.pay(owner, cost, "trapani_mafia.ledger.soccorso", "trapani_mafia.controparte.officina")) {
				owner.sendSystemMessage(Component.translatable("trapani_mafia.danni.soccorso.soldi", Money.format(cost)).withStyle(ChatFormatting.RED));
				return;
			}
			CityLocator.StreetHit door = CityLocator.nearestStreet(CityRepository.at(g[0], g[1]), g[0], g[1], 60);
			double x = door == null ? g[0] : door.x(), z = door == null ? g[1] : door.z();
			String street = door == null ? "" : door.name();
			Runnable toTheGarage = () -> {
				ServerPlayer still = server.getPlayerList().getPlayer(who);
				car.ejectPassengers();
				car.teleportTo(x + 0.5, CityTerrain.streetStandY(x, z), z + 0.5);
				car.mend();
				Registro.dove(car, Registro.OFFICINA);
				if (still != null) {
					PhoneService.notify(still, Component.translatable("trapani_mafia.danni.soccorso.mittente"), "soccorso",
							Component.translatable("trapani_mafia.danni.soccorso.fatto", street, Money.format(cost)));
				}
			};
			// with somebody near to see it, the tow truck comes along the street and takes the car away; otherwise the car is simply at the garage
			if (!Soccorso.start(city, car, who, toTheGarage)) {
				toTheGarage.run();
			}
		}, "trapani_mafia.danni.soccorso.arriva");
	}

	/** Who looks a vehicle over piece by piece instead of putting it all right at once (phase 32 [AD-20]). @return whether it has seen to it */
	public static volatile java.util.function.BiPredicate<ServerPlayer, VehicleEntity> bancone;

	/** Whether a citizen works at a garage: of the city or of a town. */
	public static boolean meccanico(Resident r) {
		return mechanic(r);
	}

	/** Whether a citizen works at a garage. */
	private static boolean mechanic(Resident r) {
		if (r.work() == null) {
			return false;
		}
		// in the towns too, by the door of the garage where they work [NC3-126]
		return r.work().poiRef() != 0 && garages().contains(r.work().poiRef()) || r.profession() == it.trapanimafia.residents.model.Profession.MECCANICO && r.work().hasPlace() || banco.test(r);
	}

	/** Who else mends what is brought to them, now: the mechanic of a town that has no garage on the map (see the province). */
	public static volatile java.util.function.Predicate<Resident> banco = r -> false;

	/** For who offers to mend: what it costs to put back as new the vehicle of a player that stands near, or -1 when there is none. */
	public static long preventivo(ServerPlayer p) {
		VehicleEntity v = damaged(p);
		return v == null ? -1 : repair(v.condition());
	}

	/** The damaged vehicle of a player at the door of the garage, or null. */
	private static VehicleEntity damaged(ServerPlayer p) {
		List<VehicleEntity> mine = p.level().getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(16), v -> p.getUUID().equals(v.owner()) && v.condition() < 100);
		return mine.isEmpty() ? null : mine.getFirst();
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		VehicleEntity v = mechanic(r) ? damaged(p) : null;
		if (v != null) {
			out.add(new DialogueOptions.Option("officina", Component.translatable("trapani_mafia.danni.officina.chiedi", Money.format(repair(v.condition()))), 45));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"officina".equals(id)) {
			return null;
		}
		VehicleEntity v = damaged(p);
		if (v == null) {
			return new DialogueOptions.Reply(null, true);
		}
		java.util.function.BiPredicate<ServerPlayer, VehicleEntity> who = bancone;
		if (who != null && who.test(p, v)) {
			return new DialogueOptions.Reply(null, true);
		}
		long cost = repair(v.condition());
		if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.riparazione", "trapani_mafia.controparte.officina")) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.danni.soccorso.soldi", Money.format(cost)).withStyle(ChatFormatting.RED));
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "officina_soldi", null).orElse(null));
		}
		v.mend();
		p.sendSystemMessage(Component.translatable("trapani_mafia.danni.officina.fatto", Money.format(cost)).withStyle(ChatFormatting.GREEN));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "officina_fatto", null).orElse(null));
	}

	/** The day of the town, for who counts what has been driven. */
	static long day(ServerLevel level) {
		return CityCalendar.day(level.getOverworldClockTime());
	}
}
