package it.trapanimafia.events.quartiere;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionWorld;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.guide.Bottega;
import it.trapanimafia.world.route.RouteFinder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * When two organisations are at odds the quarter between them pays for it (leftover of the fifth phase): the shutters come down at half past seven, in the evening people stay at home. Nothing is
 * seen of the quarrel: one sees what it costs. After some days the quarter has had enough: everybody goes out for a walk together, with a light in the hand, and whoever is there walks with them;
 * the next day the shutters are up again.
 */
public final class Tensione {
	/** How bad things must be between two of them, how good before it is over; the hours of the evening one stays in; after how many days the quarter goes out, and at what hour. */
	static final int SOGLIA = -45, PASSATA = -20, GIORNI = 3, RIPOSO = 6;
	static final double SERA = 20, NOTTE = 24, DALLE = 19.5, ALLE = 21.2;
	/** How long one has to walk with them, in seconds, and how near. */
	static final int INSIEME = 40;
	static final double VICINO = 22;
	/** How many walk, at the most. */
	static final int GENTE = 70;

	/** What is going on: which two, whose quarter, since when, the evening of the walk (-1 when it is not decided), since when it is quiet. */
	record Dati(String coppia, String quartiere, long da, long passeggiata, long quieta) {
		static final Dati CALMA = new Dati("", "", -1, -1, Long.MIN_VALUE / 2);
		static final Codec<Dati> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("coppia").forGetter(Dati::coppia), Codec.STRING.fieldOf("quartiere").forGetter(Dati::quartiere),
				Codec.LONG.fieldOf("da").forGetter(Dati::da), Codec.LONG.fieldOf("passeggiata").forGetter(Dati::passeggiata), Codec.LONG.fieldOf("quieta").forGetter(Dati::quieta)).apply(i, Dati::new));

		boolean tesa() {
			return !quartiere.isEmpty();
		}
	}

	/** Server -> client: the shops that shut early, for the shutters and the map. */
	public record Presto(List<Long> botteghe) implements CustomPacketPayload {
		public static final Type<Presto> TYPE = new Type<>(TrapaniIds.id("serrande_presto"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Presto> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list(2_000)), Presto::botteghe, Presto::new);

		@Override
		public Type<Presto> type() {
			return TYPE;
		}
	}

	private static DelMondo<Dati> dati;
	private static long giorno = Long.MIN_VALUE;
	private static List<double[]> via = List.of();
	private static String viaDi = "";
	private static final Map<UUID, Integer> CON_LORO = new HashMap<>();

	private Tensione() {
	}

	public static void register() {
		dati = new DelMondo<>("tensione", Dati.CODEC, Dati.CALMA);
		PayloadTypeRegistry.clientboundPlay().register(Presto.TYPE, Presto.CODEC);
		Programme.register(Tensione::duty);
		NewsDesk.addSpecial(day -> {
			Dati d = dati.noto();
			return d.tesa() && d.da() == day ? "trapani_mafia.news.special.tensione." + d.quartiere() : d.passeggiata() == day - 1 ? "trapani_mafia.news.special.passeggiata" : null;
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> dichiara(server, dati.di(server)));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Bottega.presto(Set.of());
			giorno = Long.MIN_VALUE;
			viaDi = "";
			CON_LORO.clear();
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerPlayNetworking.send(handler.player, new Presto(botteghe(dati.di(server)))));
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 3) {
				tick(level);
			}
		});
	}

	// ------------------------------------------------------------------ how things stand

	/** What becomes of it on a day, as the organisations get on; {@code rel} by the key of the pair. Pure. */
	static Dati passa(Dati d, Map<String, Integer> rel, long day) {
		if (d.tesa()) {
			if (d.passeggiata() >= 0 && day > d.passeggiata() || rel.getOrDefault(d.coppia(), 0) > PASSATA) {
				return new Dati("", "", -1, d.passeggiata(), day);
			}
			if (d.passeggiata() < 0 && day - d.da() >= GIORNI && !CityCalendar.quiet(day + 1) && !CityCalendar.solemn(day + 1)) {
				return new Dati(d.coppia(), d.quartiere(), d.da(), day + 1, d.quieta());
			}
			return d;
		}
		if (day - d.quieta() < RIPOSO || CityCalendar.quiet(day)) {
			return d;
		}
		Faction a = null, b = null;
		int worst = SOGLIA + 1;
		for (Faction x : Faction.values()) {
			for (Faction y : Faction.values()) {
				int now = x.ordinal() < y.ordinal() ? rel.getOrDefault(FactionWorld.key(x, y), 0) : 0;
				if (now < worst) {
					worst = now;
					a = x;
					b = y;
				}
			}
		}
		return a == null ? d : new Dati(FactionWorld.key(a, b), (CityHash.mix(day * 31L + a.ordinal()) & 1) == 0 ? a.id() : b.id(), day, -1, d.quieta());
	}

	/** Whether the air of the quarter of a place is heavy now. */
	public static boolean tesa(int x, int z) {
		Dati d = dati == null ? Dati.CALMA : dati.noto();
		return d.tesa() && FactionWorld.district(x, z).id().equals(d.quartiere());
	}

	private static List<Long> botteghe(Dati d) {
		CityRepository.Loaded city = CityRepository.get();
		List<Long> out = new ArrayList<>();
		if (d.tesa() && city != null) {
			for (Poi p : city.data().pois()) {
				if (out.size() < 2_000 && FactionWorld.district(p.blockX(), p.blockZ()).id().equals(d.quartiere())) {
					out.add(p.osmRef());
				}
			}
		}
		return out;
	}

	private static void dichiara(MinecraftServer server, Dati d) {
		List<Long> shops = botteghe(d);
		Bottega.presto(new HashSet<>(shops));
		server.getPlayerList().getPlayers().forEach(p -> ServerPlayNetworking.send(p, new Presto(shops)));
	}

	private static void tick(ServerLevel city) {
		MinecraftServer server = city.getServer();
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Dati d = dati.di(server);
		if (day != giorno && hour >= 6) {
			giorno = day;
			Dati now = TrapaniConfig.get().gameplay.schoolMode ? Dati.CALMA : passa(d, FactionsFeature.relations(server), day);
			if (!now.equals(d)) {
				dati.salva(server, now);
				dichiara(server, now);
				racconta(server, d, now);
				d = now;
			}
			CON_LORO.clear();
		}
		if (d.tesa() && d.passeggiata() == day && hour >= DALLE && hour < ALLE) {
			insieme(city, d, hour);
		}
	}

	private static void racconta(MinecraftServer server, Dati before, Dati now) {
		String key = !before.tesa() && now.tesa() ? "comincia" : now.tesa() && now.passeggiata() >= 0 ? "invito" : before.tesa() && !now.tesa() ? before.passeggiata() >= 0 && now.quieta() > before.passeggiata() ? "riaperto" : "passata" : null;
		if (key == null) {
			return;
		}
		Component quarter = Component.translatable("trapani_mafia.tensione.quartiere." + (now.tesa() ? now : before).quartiere());
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.translatable("trapani_mafia.tensione.mittente"), "quartiere", Component.translatable("trapani_mafia.tensione." + key, quarter));
			if (key.equals("invito")) {
				it.trapanimafia.phone.Agenda.segna(p, now.passeggiata(), DALLE, "trapani_mafia.tensione.agenda", "trapani_mafia.tensione.quartiere." + now.quartiere());
			}
		}
	}

	// ------------------------------------------------------------------ the evenings

	/** The streets of a quarter with the most doors of shops and offices, the liveliest first: those one goes for a walk along. */
	private static List<String> strade(CityRepository.Loaded city, Faction f) {
		Map<String, Integer> doors = new HashMap<>();
		for (Poi p : city.data().pois()) {
			if (p.kind() == PoiKind.BENCH || p.kind() == PoiKind.BUS_STOP || p.kind() == PoiKind.TRAFFIC_SIGNALS || Math.hypot(p.blockX() - 1_400, p.blockZ() - 100) > 3_200 || FactionWorld.district(p.blockX(), p.blockZ()) != f) {
				continue;
			}
			CityLocator.StreetHit hit = CityLocator.nearestStreet(city, p.blockX() + 0.5, p.blockZ() + 0.5, 30);
			if (hit != null && !hit.name().isEmpty()) {
				doors.merge(hit.name(), 1, Integer::sum);
			}
		}
		return doors.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).limit(6).toList();
	}

	/** The street of a quarter the walk goes along: the longest stretch of the liveliest, up and down. */
	private static List<double[]> via(String quarter) {
		if (quarter.equals(viaDi)) {
			return via;
		}
		viaDi = quarter;
		via = List.of();
		CityRepository.Loaded city = CityRepository.get();
		Faction f = Faction.byId(quarter);
		if (city == null || f == null) {
			return via;
		}
		for (String street : strade(city, f)) {
			int[] from = null, to = null;
			double most = 0;
			List<int[]> points = new ArrayList<>();
			for (Road r : city.data().roads()) {
				if (street.equals(city.data().string(r.name()))) {
					Polyline2 l = r.line();
					for (int k = 0; k < l.size(); k++) {
						int x = Math.floorDiv(l.x(k), 10), z = Math.floorDiv(l.z(k), 10);
						if (FactionWorld.district(x, z) == f && Math.hypot(x - 1_400, z - 100) < 3_200) {
							points.add(new int[] {x, z});
						}
					}
				}
			}
			for (int[] a : points) {
				for (int[] b : points) {
					double far = Math.hypot(a[0] - b[0], a[1] - b[1]);
					if (far > most && far < 420) {
						most = far;
						from = a;
						to = b;
					}
				}
			}
			if (from != null && most > 80) {
				List<double[]> route = RouteFinder.route(city.data(), city.index(), List.of(from, to));
				if (route.size() > 4) {
					via = route;
					return via;
				}
			}
		}
		return via;
	}

	/** Where the walk is at an hour: from one end to the other and back. Pure but for the way. */
	static double[] punto(List<double[]> way, double hour, double behind) {
		double t = Math.clamp((hour - DALLE) / (ALLE - DALLE) - behind, 0, 1);
		double there = t < 0.5 ? t * 2 : 2 - t * 2;
		double at = there * (way.size() - 1);
		int k = (int) Math.min(way.size() - 2, Math.floor(at));
		double u = at - k;
		return new double[] {way.get(k)[0] * (1 - u) + way.get(k + 1)[0] * u, way.get(k)[1] * (1 - u) + way.get(k + 1)[1] * u};
	}

	private static boolean esce(Resident r) {
		return r.identity().age() >= 6 && r.faction.isEmpty() && Math.floorMod(r.id().getLeastSignificantBits() >>> 7, 100L) < 34;
	}

	/** On the evening of the walk they go out; on the others, half of who lives there stays in. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		Dati d = dati.noto();
		if (!d.tesa() || hour < DALLE - 0.3 || r.home() == null || !FactionWorld.district(r.home().doorX(), r.home().doorZ()).id().equals(d.quartiere())) {
			return null;
		}
		if (d.passeggiata() == day) {
			if (hour < ALLE && esce(r) && r.profession().schedule() != Profession.Schedule.SHIFT) {
				List<double[]> way = via(d.quartiere());
				if (!way.isEmpty() && Math.hypot(way.getFirst()[0] - r.home().doorX(), way.getFirst()[1] - r.home().doorZ()) < 900) {
					double[] at = punto(way, hour, Math.floorMod(r.id().getMostSignificantBits(), 100L) / 1_400.0);
					int side = (int) Math.floorMod(r.id().getMostSignificantBits() >>> 9, 5L) - 2;
					return new Programme.Duty(Activity.PASSEGGIATA, (int) Math.round(at[0] + side), (int) Math.round(at[1] + side * 0.4));
				}
			}
			return null;
		}
		boolean out = r.profession().works() && r.profession().schedule() != Profession.Schedule.OFFICE;
		return hour >= SERA && hour < NOTTE && !out && r.faction.isEmpty() && Math.floorMod(r.id().getLeastSignificantBits() >>> 11, 100L) < 58 ? new Programme.Duty(Activity.HOME, r.home().doorX(), r.home().doorZ()) : null;
	}

	/** The evening of the walk: a light in every hand, and who walks with them for a while has made peace between two who would not hear of it. */
	private static void insieme(ServerLevel city, Dati d, double hour) {
		List<double[]> way = via(d.quartiere());
		if (way.isEmpty()) {
			return;
		}
		double[] head = punto(way, hour, 0.03);
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - head[0], p.getZ() - head[1]) > 90) {
				continue;
			}
			int lights = 0;
			for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(48), e -> e.resident() != null && e.activity() == Activity.PASSEGGIATA && esce(e.resident()))) {
				if (lights++ < GENTE) {
					CitizenAccessories.part(e, null, null, Accessorio.CERO, null, Gesto.CERO);
				}
			}
			if (lights >= 5 && Math.hypot(p.getX() - head[0], p.getZ() - head[1]) < VICINO + 12) {
				int now = CON_LORO.merge(p.getUUID(), 1, Integer::sum);
				if (now == 5) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.tensione.cammini"));
				} else if (now == INSIEME) {
					for (Faction x : Faction.values()) {
						for (Faction y : Faction.values()) {
							if (x.ordinal() < y.ordinal() && FactionWorld.key(x, y).equals(d.coppia())) {
								FactionsFeature.changeRelation(city.getServer(), x, y, 28);
							}
						}
					}
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
					p.sendSystemMessage(Component.translatable("trapani_mafia.tensione.insieme").withStyle(ChatFormatting.GOLD));
				}
			}
		}
	}

	/** For the previews: the street of the walk of a quarter. */
	public static String strada(String quarter) {
		CityRepository.Loaded city = CityRepository.get();
		return strade(city, Faction.byId(quarter)).toString();
	}

	/** For the previews: where the walk of a quarter is at an hour, or null. */
	public static double[] dove(String quarter, double hour) {
		List<double[]> way = via(quarter);
		return way.isEmpty() ? null : punto(way, hour, 0);
	}
}
