package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionWorld;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The young of the town between the organisations and the alternatives (phase 10 [14, 15]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.14 and 6.15).
 * <p>
 * Recruiting: once a cycle each organisation with fewer than ten members looks for a young man or woman of eighteen to twenty-four, out of work or of school, in its
 * district. Where there are services for the young (an after-school club, a library or a youth centre in a confiscated building, a gym of the map) it finds fewer;
 * whoever took part in the memory project of the school, none at all if a player helped. The Comune app shows the risk quarter by quarter.
 * <p>
 * The school that does memory: in spring (days 8 of the cycle) a final-year class goes with its teacher to a confiscated building given back to the town, or to the
 * help desk against the racket where there is none yet: they ask, they write, they listen. A player may tell them what that place was.
 */
final class Giovani implements DialogueOptions.Provider {
	/** The day of the cycle of the memory project, and its hours. */
	static final int PROJECT_DAY = 8, RECRUIT_DAY = 20;
	static final double PROJECT_FROM = 9.5, PROJECT_TO = 12.5;
	static final int CLASS_SIZE = 12, FULL = 10;
	/** The uses of a confiscated building that are a service for the young. */
	static final List<String> SERVICES = List.of("doposcuola", "biblioteca", "centro_giovanile", "palestra", "campetto", "laboratorio_arco");

	/** The register: who took part in the project (1, or 2 with a player's help), the last recruit and where. */
	record Data(Map<String, Integer> memory, long recruited, String quarter) {
		static final Data EMPTY = new Data(Map.of(), Long.MIN_VALUE, "");
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("memory", Map.of()).forGetter(Data::memory),
				Codec.LONG.optionalFieldOf("recruited", Long.MIN_VALUE).forGetter(Data::recruited),
				Codec.STRING.optionalFieldOf("quarter", "").forGetter(Data::quarter)
		).apply(i, Data::new));

		Data took(List<UUID> who, int level) {
			Map<String, Integer> m = new HashMap<>(memory);
			for (UUID u : who) {
				m.merge(u.toString(), level, Math::max);
			}
			return new Data(Map.copyOf(m), recruited, quarter);
		}
	}

	/** How likely, in hundredths, a young person of a quarter is to be approached: work is scarce, services are few. */
	static int risk(Quartiere q, int services) {
		int base = (int) Math.round((1.25 - q.work) * 100);
		return Math.clamp(base - 12 * services, 3, 60);
	}

	/** High, middle or low, as the Comune app says it. */
	static String level(int risk) {
		return risk >= 35 ? "alto" : risk >= 20 ? "medio" : "basso";
	}

	/** The weight of a candidate: the risk of the quarter, a fifth for who took part in the project, nothing with a player's help. */
	static int weight(int risk, int memory) {
		return memory >= 2 ? 0 : memory == 1 ? risk / 5 : risk;
	}

	private static long recruitDay = Long.MIN_VALUE, projectDay = Long.MIN_VALUE;

	static void register() {
		DialogueOptions.register(new Giovani());
		Programme.register(Giovani::duty);
		NewsDesk.addSpecial(day -> day == recruitDay ? "trapani_mafia.news.special.reclutamento"
				: day == projectDay ? "trapani_mafia.news.special.scuola_memoria" : null);
	}

	static Data data(MinecraftServer server) {
		Data d = server.overworld().getAttached(CivicFeature.GIOVANI);
		return d == null ? Data.EMPTY : d;
	}

	private static void save(MinecraftServer server, Data d) {
		server.overworld().setAttached(CivicFeature.GIOVANI, d);
	}

	/** Services for the young, quarter by quarter: open confiscated buildings for them, gyms and sports centres of the map. */
	static Map<Quartiere, Integer> services(MinecraftServer server, long day) {
		Map<Quartiere, Integer> out = new EnumMap<>(Quartiere.class);
		for (CivicData.Confiscation c : CivicFeature.data(server).confiscations()) {
			if (CivicData.Phase.of(c, day) == CivicData.Phase.OPEN && SERVICES.contains(c.use())) {
				out.merge(Quartiere.at(c.x(), c.z()), 1, Integer::sum);
			}
		}
		CityRepository.Loaded city = CityRepository.get();
		if (city != null) {
			for (var p : city.data().pois()) {
				if (p.kind() == PoiKind.GYM || p.kind() == PoiKind.SPORTS_CENTRE) {
					out.merge(Quartiere.at(p.blockX(), p.blockZ()), 1, Integer::sum);
				}
			}
		}
		return out;
	}

	/** Every five seconds: the recruiting of the cycle, the end of the project. */
	static void tick(MinecraftServer server, long day, double hour) {
		Data d = data(server);
		if (CityCalendar.cycleDay(day) == RECRUIT_DAY && hour >= 21 && d.recruited() < day) {
			save(server, d = recruit(server, d, day));
		}
		if (CityCalendar.cycleDay(day) == PROJECT_DAY && hour >= PROJECT_TO - 0.1 && projectDone != day) {
			projectDone = day;
			List<UUID> pupils = new ArrayList<>(pupils());
			if (!pupils.isEmpty()) {
				save(server, d.took(pupils, 1));
				projectDay = day + 1;
			}
		}
	}

	private static long projectDone = Long.MIN_VALUE;

	/** Each organisation short of members looks for one young person in its district, where the services are few. */
	private static Data recruit(MinecraftServer server, Data d, long day) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return new Data(d.memory(), day, d.quarter());
		}
		Map<Quartiere, Integer> services = services(server, day);
		String where = d.quarter();
		boolean any = false;
		for (Faction f : Faction.values()) {
			long members = census.residents().stream().filter(r -> r.alive && f.id().equals(r.faction)).count();
			if (members >= FULL) {
				continue;
			}
			List<Resident> pool = new ArrayList<>();
			List<Integer> weights = new ArrayList<>();
			int total = 0;
			for (Resident r : census.residents()) {
				int age = r.identity().age();
				if (!r.alive || !r.faction.isEmpty() || age < 18 || age > 24 || (r.profession() != Profession.DISOCCUPATO && r.profession() != Profession.STUDENTE)
						|| FactionWorld.district(r.home().doorX(), r.home().doorZ()) != f) {
					continue;
				}
				Quartiere q = Quartiere.at(r.home().doorX(), r.home().doorZ());
				int w = weight(risk(q, services.getOrDefault(q, 0)), d.memory().getOrDefault(r.id().toString(), 0));
				if (w > 0) {
					pool.add(r);
					weights.add(w);
					total += w;
				}
			}
			// a roll for the organisation: where the risk is low, often nobody at all
			long h = CityHash.mix(day * 0x9E3779B97F4A7C15L ^ f.ordinal() * 0x51ED27L);
			if (pool.isEmpty() || Math.floorMod(h, 100L) >= Math.min(90, total / Math.max(1, pool.size()) * 2)) {
				continue;
			}
			long pick = Math.floorMod(h >>> 16, (long) total);
			for (int i = 0; i < pool.size(); i++) {
				pick -= weights.get(i);
				if (pick < 0) {
					Resident r = pool.get(i);
					r.faction = f.id();
					r.factionRank = 0;
					where = Quartiere.at(r.home().doorX(), r.home().doorZ()).key();
					any = true;
					break;
				}
			}
		}
		if (any) {
			ResidentsFeature.markDirty();
			recruitDay = day + 1;
		}
		return new Data(d.memory(), day, where);
	}

	// ------------------------------------------------------------------ the memory project

	/** Where the class goes: the first confiscated building open for the town, else the help desk against the racket. */
	static int[] destination() {
		MinecraftServer server = CivicFeature.server();
		if (server != null) {
			long day = CityCalendar.day(server.overworld().getOverworldClockTime());
			for (CivicData.Confiscation c : CivicFeature.data(server).confiscations()) {
				if (CivicData.Phase.of(c, day) == CivicData.Phase.OPEN) {
					return new int[] {c.x(), c.z()};
				}
			}
		}
		CityRepository.Loaded city = CityRepository.get();
		if (city != null) {
			for (OurPlaces.Place p : OurPlaces.all(city.data(), city.index())) {
				if (p.trade() == it.trapanimafia.world.gen.interior.Trade.ANTIRACKET) {
					return new int[] {p.doorX(), p.doorZ()};
				}
			}
		}
		return null;
	}

	private static List<UUID> pupils = List.of();
	private static UUID teacher;
	private static Object pupilsOf;
	private static int[] pupilsFor;

	/** The class: final-year students of the quarter of the place, and a teacher of the town. */
	static synchronized List<UUID> pupils() {
		Census census = ResidentsFeature.census();
		int[] at = destination();
		if (census == null || at == null) {
			return List.of();
		}
		if (pupilsOf != census || pupilsFor == null || pupilsFor[0] != at[0] || pupilsFor[1] != at[1]) {
			pupilsOf = census;
			pupilsFor = at;
			Quartiere q = Quartiere.at(at[0], at[1]);
			Comparator<Resident> near = Comparator.comparingDouble(r -> Math.hypot(r.home().doorX() - at[0], r.home().doorZ() - at[1]));
			pupils = census.residents().stream()
					.filter(r -> r.alive && r.profession() == Profession.STUDENTE && r.identity().age() >= 17 && r.identity().age() <= 19)
					.sorted(Comparator.comparing((Resident r) -> Quartiere.at(r.home().doorX(), r.home().doorZ()) != q).thenComparing(near))
					.limit(CLASS_SIZE).map(Resident::id).toList();
			teacher = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.INSEGNANTE).min(near).map(Resident::id).orElse(null);
		}
		return pupils;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (CityCalendar.cycleDay(day) != PROJECT_DAY || hour < PROJECT_FROM || hour >= PROJECT_TO || CityCalendar.weekday(day) >= 5) {
			return null;
		}
		List<UUID> cls = pupils();
		int at = cls.indexOf(r.id());
		boolean leads = r.id().equals(teacher);
		if (at < 0 && !leads) {
			return null;
		}
		int[] to = destination();
		if (to == null) {
			return null;
		}
		// a half circle before the door, the teacher in the middle
		double angle = Math.PI * (at + 0.5) / Math.max(1, cls.size());
		int x = leads ? to[0] : to[0] + (int) Math.round(Math.cos(angle) * 4), z = leads ? to[1] + 1 : to[1] + 1 + (int) Math.round(Math.sin(angle) * 4);
		return new Programme.Duty(Activity.VISIT, x, z);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (r.id().equals(teacher) && npc.distanceTo(p) < 8 && CityCalendar.cycleDay(day) == PROJECT_DAY && hour >= PROJECT_FROM && hour < PROJECT_TO
				&& helped != day) {
			out.add(new DialogueOptions.Option("scuola_memoria", Component.translatable("trapani_mafia.giovani.opzione_racconto"), 45));
		}
	}

	private static long helped = Long.MIN_VALUE;

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"scuola_memoria".equals(id)) {
			return null;
		}
		MinecraftServer server = p.level().getServer();
		helped = CityCalendar.day(p.level().getOverworldClockTime());
		save(server, data(server).took(pupils(), 2));
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
		r.relation(p.getUUID()).changeAffinity(6);
		r.relation(p.getUUID()).remember("progetto_memoria");
		ResidentsFeature.markDirty();
		p.sendSystemMessage(Component.translatable("trapani_mafia.giovani.raccontato", pupils().size()).withStyle(ChatFormatting.GREEN));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "scuola_memoria", null).orElse(null));
	}
}
