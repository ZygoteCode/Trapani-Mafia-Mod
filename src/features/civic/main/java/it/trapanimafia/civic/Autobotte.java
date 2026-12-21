package it.trapanimafia.civic;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.vehicles.AutobotteEntity;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The water tanker of the Protezione civile and the queue of the jerrycans (phase 19 [UL-7]): on the days of the turns, in the hours the phone says, the
 * tanker stands by a square of a quarter that has no water that day, the nearest to the players; the neighbours of the quarter come with their jerrycans,
 * wait in line behind it, take twenty litres each — never more — and go home with them, six minutes each. A player takes one jerrycan a day and pours it in
 * the tank of the family home; an old neighbour in the queue may ask for a hand with the stairs, and the help is worth trust, never money. Now and then two
 * neighbours argue about who came first, and the volunteer calms them down.
 */
public final class Autobotte implements DialogueOptions.Provider {
	public static final double[][] HOURS;
	static final int LITRES, QUEUE, ELDERLY;
	static final double MINUTES;

	static {
		JsonObject a;
		try (var in = Autobotte.class.getResourceAsStream(TurniIdrici.FILE)) {
			a = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("autobotte");
		} catch (Exception e) {
			throw new IllegalStateException("acqua.json", e);
		}
		var h = a.getAsJsonArray("orari");
		HOURS = new double[h.size()][];
		for (int k = 0; k < h.size(); k++) {
			HOURS[k] = new double[] {h.get(k).getAsJsonArray().get(0).getAsDouble(), h.get(k).getAsJsonArray().get(1).getAsDouble()};
		}
		LITRES = a.get("litri").getAsInt();
		QUEUE = a.get("fila").getAsInt();
		MINUTES = a.get("minuti").getAsDouble();
		ELDERLY = a.get("anziani_da").getAsInt();
	}

	/** Where the tanker stands today: its square, the street point and the way the street goes. */
	record Posto(PlaceBook.Place square, String quarter, double x, double z, double dx, double dz) {
	}

	/** A tanker that stands in the square of a town of the province today (phase 20 [PV-14]): the town, where, the way the street goes, who comes to it. */
	private static final class Paese {
		final String town;
		final double x, z, dx, dz;
		final List<Resident> people;

		Paese(String town, double x, double z, double dx, double dz, List<Resident> people) {
			this.town = town;
			this.x = x;
			this.z = z;
			this.dx = dx;
			this.dz = dz;
			this.people = people;
		}
	}

	private static final Map<String, Paese> PAESI = new HashMap<>();
	/** How near the tanker of a town one must be to fill a jerrycan. */
	private static final double THERE = 14;

	private static long spotDay = Long.MIN_VALUE;
	private static Posto spot;
	private static List<Resident> people = List.of();
	private static AutobotteEntity truck;
	private static final Map<UUID, Long> TOOK = new HashMap<>(), TOLD = new HashMap<>(), QUARREL = new HashMap<>();
	/** The players carrying the jerrycan of an old neighbour, and whose. */
	private static final Map<UUID, UUID> HELPING = new HashMap<>();

	private Autobotte() {
	}

	// ------------------------------------------------------------------ pure

	/** Which session of the day an hour falls in (0 the morning, 1 the afternoon), or -1 when the tanker is not there. Only on the days of the turns. */
	static int session(long day, double hour) {
		if (TurniIdrici.fase(day) != TurniIdrici.Fase.TURNI) {
			return -1;
		}
		for (int k = 0; k < HOURS.length; k++) {
			if (hour >= HOURS[k][0] && hour < HOURS[k][1]) {
				return k;
			}
		}
		return -1;
	}

	/** The same for a tanker that has come for the day: whatever the city does. */
	public static int sessione(double hour) {
		for (int k = 0; k < HOURS.length; k++) {
			if (hour >= HOURS[k][0] && hour < HOURS[k][1]) {
				return k;
			}
		}
		return -1;
	}

	/** How many come in a session: six minutes each. */
	public static int quanti(int session) {
		return (int) Math.ceil((HOURS[session][1] - HOURS[session][0]) * 60 / MINUTES);
	}

	/** The tanker of a town is there: who queues, in the order they came. The vehicle is looked after by who says so. */
	public static void apri(String town, double x, double z, double dx, double dz, List<Resident> people) {
		PAESI.put(town, new Paese(town, x, z, dx, dz, List.copyOf(people)));
	}

	/** The tankers of the towns that are there are these only. */
	public static void soltanto(java.util.Set<String> towns) {
		PAESI.keySet().retainAll(towns);
	}

	public static boolean aperta(String town) {
		return PAESI.containsKey(town);
	}

	/** Minutes since the session of an hour began. */
	static double minutesOpen(double hour) {
		for (double[] h : HOURS) {
			if (hour >= h[0] && hour < h[1]) {
				return (hour - h[0]) * 60;
			}
		}
		return 0;
	}

	/**
	 * Where the k-th of the queue of a session is after so many minutes: its place in the line (0 at the valve), -1 once served (home with the jerrycan),
	 * -2 not come yet. Six minutes each, in the order they came; never more than the length of the queue waiting.
	 */
	static int slot(int k, double minutes) {
		int served = (int) Math.floor(minutes / MINUTES);
		if (k < served) {
			return -1;
		}
		return k - served < QUEUE ? k - served : -2;
	}

	/** The litres the k-th of the queue takes: the same for everybody, never more than the cap. */
	static int litres(int k) {
		return LITRES;
	}

	/** The neighbours of a quarter who come to the tanker in a session of a day: adults, always the same, as many as six minutes each allow. */
	static List<Resident> queue(Census c, String quarter, long day, int session) {
		int many = (int) Math.ceil((HOURS[session][1] - HOURS[session][0]) * 60 / MINUTES);
		return c.residents().stream().filter(r -> r.alive && r.home() != null && r.identity().age() >= 16 && r.faction.isEmpty()
						&& Rifiuti.quarter(r.home().doorX(), r.home().doorZ()).equals(quarter))
				.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day * 31 + session)))
				.limit(many).toList();
	}

	/** The square of a quarter without water on a day nearest to a point; null when none is dry. */
	static PlaceBook.Place square(List<PlaceBook.Place> squares, long day, double x, double z) {
		PlaceBook.Place best = null;
		double bestD = Double.MAX_VALUE;
		for (PlaceBook.Place s : squares) {
			String q = Rifiuti.quarter(s.x(), s.z());
			double d = Math.hypot(s.x() - x, s.z() - z);
			if (!TurniIdrici.dayWithWater(q, day) && d < bestD) {
				best = s;
				bestD = d;
			}
		}
		return best;
	}

	// ------------------------------------------------------------------ the game

	static void register() {
		DialogueOptions.register(new Autobotte());
		Programme.register(Autobotte::duty);
		it.trapanimafia.residents.sim.Paesani.register(Autobotte::dutyInTown);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 40 == 27) {
				tick(level);
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> hand == InteractionHand.MAIN_HAND && (entity instanceof AutobotteEntity
				|| entity instanceof it.trapanimafia.vehicles.VehicleEntity v && v.kind() == it.trapanimafia.vehicles.VehicleType.CISTERNA && v.isParked())
				&& player instanceof ServerPlayer p && level instanceof ServerLevel city ? take(city, p) : InteractionResult.PASS);
		UseItemCallback.EVENT.register((player, level, hand) -> player instanceof ServerPlayer p && level instanceof ServerLevel city && p.getItemInHand(hand).is(CivicFeature.TANICA_ACQUA)
				? pour(city, p, hand) : InteractionResult.PASS);
	}

	/** Today's place of the tanker, near the players: worked out once a day, the first time somebody is in the town on a day of the turns. */
	private static Posto spot(ServerLevel city, long day) {
		if (spotDay == day) {
			return spot;
		}
		spotDay = day;
		spot = null;
		CityRepository.Loaded data = CityRepository.get();
		if (data == null || city.players().isEmpty() || TurniIdrici.fase(day) != TurniIdrici.Fase.TURNI) {
			return null;
		}
		ServerPlayer p = city.players().getFirst();
		Resident mother = Acqua.mother(p);
		double px = mother == null ? p.getX() : mother.home().doorX(), pz = mother == null ? p.getZ() : mother.home().doorZ();
		PlaceBook.Place s = square(PlaceBook.get().strollSpots, day, px, pz);
		CityLocator.StreetHit hit = s == null ? null : CityLocator.nearestStreet(data, s.x(), s.z(), 40);
		if (hit == null) {
			return null;
		}
		double[] way = direction(hit.road().line(), hit.x(), hit.z());
		spot = new Posto(s, Rifiuti.quarter(s.x(), s.z()), hit.x() + 0.5, hit.z() + 0.5, way[0], way[1]);
		return spot;
	}

	/** The way a street goes at a point: the segment of its line nearest to it (the line is in decimetres). */
	private static double[] direction(Polyline2 line, int x, int z) {
		double best = Double.MAX_VALUE, dx = 1, dz = 0;
		for (int i = 0; i + 1 < line.size(); i++) {
			double ax = line.x(i) / 10.0, az = line.z(i) / 10.0, bx = line.x(i + 1) / 10.0, bz = line.z(i + 1) / 10.0;
			double len = Math.hypot(bx - ax, bz - az);
			if (len < 1e-6) {
				continue;
			}
			double t = Math.clamp(((x - ax) * (bx - ax) + (z - az) * (bz - az)) / (len * len), 0.0, 1.0);
			double d = Math.hypot(ax + (bx - ax) * t - x, az + (bz - az) * t - z);
			if (d < best) {
				best = d;
				dx = (bx - ax) / len;
				dz = (bz - az) / len;
			}
		}
		return new double[] {dx, dz};
	}

	/** Where the k-th place of the line is: behind the tanker along the street, on the side of the pavement. */
	static double[] place(Posto s, int k) {
		return place(s.x(), s.z(), s.dx(), s.dz(), k);
	}

	private static double[] place(double x, double z, double dx, double dz, int k) {
		double back = 6 + 1.3 * k, side = 2.2;
		return new double[] {x - dx * back - dz * side, z - dz * back + dx * side};
	}

	/** Who is in the queue of a town: as those of the city, but the hours are those of that tanker. */
	private static Programme.Duty dutyInTown(Resident r, long day, double hour) {
		if (PAESI.isEmpty() || sessione(hour) < 0) {
			return null;
		}
		for (Paese s : PAESI.values()) {
			int k = s.people.indexOf(r);
			if (k < 0) {
				continue;
			}
			int at = slot(k, minutesOpen(hour));
			if (at == -2) {
				return null;
			}
			if (at == -1) {
				return new Programme.Duty(Activity.ACQUA, r.home().doorX(), r.home().doorZ());
			}
			double[] p = place(s.x, s.z, s.dx, s.dz, at);
			return new Programme.Duty(Activity.ACQUA, (int) Math.floor(p[0]), (int) Math.floor(p[1]));
		}
		return null;
	}

	/** The town whose tanker a player stands by, or null. */
	private static Paese qui(ServerPlayer p) {
		for (Paese s : PAESI.values()) {
			if (Math.hypot(p.getX() - s.x, p.getZ() - s.z) < THERE) {
				return s;
			}
		}
		return null;
	}

	/** Where the tanker stands on a day, as the app says it (the square, or its street), or null when it is not out. */
	static String where(long day) {
		Posto s = spot;
		if (s == null || spotDay != day || TurniIdrici.fase(day) != TurniIdrici.Fase.TURNI) {
			return null;
		}
		return s.square().name() != null && !s.square().name().isBlank() ? s.square().name() : Rifiuti.quarter(s.x(), s.z());
	}

	/** Who is in today's queue goes to it with the jerrycan, waits for the turn, and home again with it. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		Posto s = spot;
		int session = session(day, hour);
		if (s == null || spotDay != day || session < 0) {
			return null;
		}
		int k = people.indexOf(r);
		if (k < 0) {
			return null;
		}
		int at = slot(k, minutesOpen(hour));
		if (at == -2) {
			return null;
		}
		if (at == -1) {
			return new Programme.Duty(Activity.ACQUA, r.home().doorX(), r.home().doorZ());
		}
		double[] p = place(s, at);
		return new Programme.Duty(Activity.ACQUA, (int) Math.floor(p[0]), (int) Math.floor(p[1]));
	}

	private static int peopleSession = -1;
	private static long peopleDay = Long.MIN_VALUE;

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (!PAESI.isEmpty()) {
			for (Paese t : PAESI.values()) {
				if (sessione(hour) >= 0) {
					quarrel(city, t.x, t.z, t.people, day, sessione(hour));
				}
			}
			deliver(city);
		}
		Posto s = spot(city, day);
		if (s == null) {
			return;
		}
		tell(city, s, day, hour);
		int session = session(day, hour);
		Census census = ResidentsFeature.census();
		if (session >= 0 && census != null && (peopleDay != day || peopleSession != session)) {
			peopleDay = day;
			peopleSession = session;
			people = queue(census, s.quarter(), day, session);
		}
		if (session < 0) {
			if (truck != null) {
				truck.discard();
				truck = null;
			}
			return;
		}
		boolean near = false;
		for (ServerPlayer p : city.players()) {
			near |= Math.hypot(p.getX() - s.x(), p.getZ() - s.z()) < 96;
		}
		if (!near || city.getChunkSource().getChunkNow((int) Math.floor(s.x()) >> 4, (int) Math.floor(s.z()) >> 4) == null) {
			return;
		}
		float yaw = (float) Math.toDegrees(Math.atan2(-s.dx(), s.dz()));
		if (truck == null || truck.isRemoved()) {
			truck = VehiclesFeature.AUTOBOTTE.create(city, EntitySpawnReason.EVENT);
			if (truck == null) {
				return;
			}
			truck.keep(s.x(), CityTerrain.streetStandY(s.x(), s.z()), s.z(), yaw);
			city.addFreshEntity(truck);
		}
		truck.keep(s.x(), CityTerrain.streetStandY(s.x(), s.z()), s.z(), yaw);
		truck.open(true);
		if (city.getGameTime() % 200 == 27) {
			city.playSound(null, truck.blockPosition(), SoundEvents.WATER_AMBIENT, SoundSource.NEUTRAL, 0.6f, 1.1f);
		}
		quarrel(city, s.x(), s.z(), people, day, session);
		deliver(city);
	}

	/** The phone says where the tanker is today and when, at eight in the morning, to whoever lives in a quarter without water. */
	private static void tell(ServerLevel city, Posto s, long day, double hour) {
		if (hour < 8 || hour >= HOURS[HOURS.length - 1][1]) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (TOLD.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
				continue;
			}
			TOLD.put(p.getUUID(), day);
			String where = s.square().name() == null || s.square().name().isBlank() ? CityLocator.nearestStreet(CityRepository.get(), s.x(), s.z(), 30).name() : s.square().name();
			PhoneService.notify(p, Component.translatable("trapani_mafia.autobotte.mittente"), "comune", Component.translatable("trapani_mafia.autobotte.oggi", where,
					(int) HOURS[0][0], (int) HOURS[0][1], (int) HOURS[HOURS.length - 1][0], (int) HOURS[HOURS.length - 1][1], LITRES));
		}
	}

	/** Two neighbours of the queue and who did come first, the volunteer in between: once a session, for whoever is near. */
	private static void quarrel(ServerLevel city, double x, double z, List<Resident> people, long day, int session) {
		if (people.size() < 3) {
			return;
		}
		long key = day * 2 + session;
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - x, p.getZ() - z) > 20 || QUARREL.getOrDefault(p.getUUID(), Long.MIN_VALUE) == key) {
				continue;
			}
			QUARREL.put(p.getUUID(), key);
			Resident a = people.get(1), b = people.get(2);
			p.sendSystemMessage(Component.translatable("trapani_mafia.autobotte.lite.0", a.fullName()).withStyle(ChatFormatting.GRAY));
			p.sendSystemMessage(Component.translatable("trapani_mafia.autobotte.lite.1", b.fullName()).withStyle(ChatFormatting.GRAY));
			p.sendSystemMessage(Component.translatable("trapani_mafia.autobotte.lite.2").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		}
	}

	/** A click on the tanker: a jerrycan of twenty litres, one a day. */
	private static InteractionResult take(ServerLevel city, ServerPlayer p) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		double hour = CityCalendar.hour(city.getOverworldClockTime());
		if (qui(p) != null ? sessione(hour) < 0 : session(day, hour) < 0) {
			return InteractionResult.PASS;
		}
		if (TOOK.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.autobotte.una_a_testa", LITRES).withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		TOOK.put(p.getUUID(), day);
		give(p, new ItemStack(CivicFeature.TANICA_ACQUA));
		city.playSound(null, p.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.NEUTRAL, 0.8f, 0.9f);
		p.sendSystemMessage(Component.translatable("trapani_mafia.autobotte.presa", LITRES).withStyle(ChatFormatting.AQUA));
		return InteractionResult.SUCCESS;
	}

	/** The jerrycan used at home goes into the tank of the family home; elsewhere it says to take it home. */
	private static InteractionResult pour(ServerLevel city, ServerPlayer p, InteractionHand hand) {
		ItemStack stack = p.getItemInHand(hand);
		if (stack.has(DataComponents.CUSTOM_DATA)) {
			return InteractionResult.PASS; // the jerrycan of a neighbour: it goes to their door
		}
		Resident mother = Acqua.mother(p);
		if (mother == null || Math.abs(mother.home().doorX() - p.getX()) > 12 || Math.abs(mother.home().doorZ() - p.getZ()) > 12) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.autobotte.a_casa").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		Acqua.pour(city, mother, LITRES);
		stack.shrink(1);
		city.playSound(null, p.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.8f, 1.0f);
		p.sendSystemMessage(Component.translatable("trapani_mafia.autobotte.versata", LITRES).withStyle(ChatFormatting.AQUA));
		return InteractionResult.SUCCESS;
	}

	/** Who carries the jerrycan of an old neighbour, at the door: the thanks, and the trust. */
	private static void deliver(ServerLevel city) {
		HELPING.entrySet().removeIf(e -> {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Resident r = ResidentsFeature.resident(e.getValue());
			if (p == null || r == null || r.home() == null) {
				return true;
			}
			if (Math.abs(r.home().doorX() - p.getX()) > 4 || Math.abs(r.home().doorZ() - p.getZ()) > 4) {
				return false;
			}
			for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
				ItemStack s = p.getInventory().getItem(k);
				if (s.is(CivicFeature.TANICA_ACQUA) && s.has(DataComponents.CUSTOM_DATA)) {
					s.shrink(1);
					break;
				}
			}
			Resident.Relation rel = r.relation(p.getUUID());
			rel.trust += 2;
			rel.remember("tanica_portata");
			ResidentsFeature.markDirty();
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			p.sendSystemMessage(Component.translatable("trapani_mafia.autobotte.grazie", r.fullName()).withStyle(ChatFormatting.GOLD));
			return true;
		});
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	// ------------------------------------------------------------------ an old neighbour asks for a hand

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.identity().age() >= ELDERLY && (people.contains(r) || PAESI.values().stream().anyMatch(t -> t.people.contains(r))) && !HELPING.containsKey(p.getUUID()) && !HELPING.containsValue(r.id())) {
			out.add(new DialogueOptions.Option("autobotte_aiuto", Component.translatable("trapani_mafia.autobotte.aiuto"), 30));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"autobotte_aiuto".equals(id)) {
			return null;
		}
		HELPING.put(p.getUUID(), r.id());
		ItemStack theirs = new ItemStack(CivicFeature.TANICA_ACQUA);
		theirs.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.autobotte.tanica_di", r.fullName()).withStyle(ChatFormatting.WHITE));
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		tag.putString("di", r.id().toString());
		theirs.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
		give(p, theirs);
		String key = "trapani_mafia.autobotte.risposta_aiuto";
		String ital = it.trapanimafia.core.ModLang.text("it_it", key, r.home().street() + " " + r.home().number()),
				eng = it.trapanimafia.core.ModLang.text("en_us", key, r.home().street() + " " + r.home().number()),
				sic = it.trapanimafia.core.ModLang.text("scn_it", key, r.home().street() + " " + r.home().number());
		String main = switch (it.trapanimafia.core.TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new Spoken(main, ital, eng, "comune"));
	}
}
