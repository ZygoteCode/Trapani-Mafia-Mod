package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionWorld;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Radio Tramontana (phase 10 [12]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.12), the neighbourhood radio of the game, invented: two young hosts on the air every evening
 * from six to eight, the news of the quarter and the satire of the bosses (always the invented ones, always with a counter-voice: the committee, the help desk).
 * The player may go on the air once a day against the organisation of the quarter. Laughing at them makes the shopkeepers bolder: for a week the envelope is
 * refused more often. The risk is the risk of the real ones: a damaged aerial, a message on the shutter, never violence shown; the town pays for the repair.
 */
public final class Radio implements DialogueOptions.Provider {
	/** Pieces about something else than the organisation of the quarter: by day, the satire and the line of service after it, two keys, or null (phase 30 [DD-41]). */
	public static final List<java.util.function.LongFunction<String[]>> PEZZI = new java.util.concurrent.CopyOnWriteArrayList<>();
	static final String NAME = "Radio Tramontana";
	static final double FROM = 18, TO = 20;
	/** The days of the week that count for the courage, and how much a day on the air adds, in hundredths. */
	static final int WEEK = 7, COURAGE_PER_DAY = 6, COURAGE_MAX = 30;
	static final long REPAIR_CENTS = 4_000;

	/** The register: the days with a player on the air (the last week), until when the aerial is broken, the last threat. */
	record Data(List<Long> onAir, long brokenUntil, long threat) {
		static final Data EMPTY = new Data(List.of(), Long.MIN_VALUE, Long.MIN_VALUE);
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.listOf().optionalFieldOf("on_air", List.of()).forGetter(Data::onAir),
				Codec.LONG.optionalFieldOf("broken_until", Long.MIN_VALUE).forGetter(Data::brokenUntil),
				Codec.LONG.optionalFieldOf("threat", Long.MIN_VALUE).forGetter(Data::threat)
		).apply(i, Data::new));

		Data aired(long day) {
			List<Long> l = new ArrayList<>();
			for (long d : onAir) {
				if (d > day - WEEK && d != day) {
					l.add(d);
				}
			}
			l.add(day);
			return new Data(List.copyOf(l), brokenUntil, threat);
		}

		boolean broken(long day) {
			return brokenUntil != Long.MIN_VALUE && day < brokenUntil;
		}

		/** In hundredths, how much bolder the shopkeepers are today. */
		int courage(long day) {
			int n = 0;
			for (long d : onAir) {
				if (d > day - WEEK && d <= day) {
					n++;
				}
			}
			return Math.min(COURAGE_MAX, n * COURAGE_PER_DAY);
		}
	}

	/** What a day on the air brings: nothing, a message on the shutter, the aerial broken (only from the second day of the week on). */
	static int risk(long day, int daysThisWeek) {
		if (daysThisWeek < 2) {
			return 0;
		}
		int roll = (int) Math.floorMod(CityHash.mix(day * 0x9E3779B97F4A7C15L ^ 0x7AD10L), 8L);
		return roll == 0 ? 2 : roll <= 2 ? 1 : 0;
	}

	private static long brokenDay = Long.MIN_VALUE, threatDay = Long.MIN_VALUE;
	private static List<UUID> hosts = List.of();
	private static Object hostsOf;

	static void register() {
		DialogueOptions.register(new Radio());
		Programme.register(Radio::duty);
		it.trapanimafia.core.Coraggio.radio = () -> {
			MinecraftServer server = CivicFeature.server();
			return server == null ? 0 : data(server).courage(CityCalendar.day(server.overworld().getOverworldClockTime()));
		};
		NewsDesk.addSpecial(day -> day == brokenDay ? "trapani_mafia.news.special.radio_antenna"
				: day == threatDay ? "trapani_mafia.news.special.radio_minacce"
				: CityCalendar.cycleDay(day) == 6 ? "trapani_mafia.news.special.radio" : null);
	}

	static Data data(MinecraftServer server) {
		Data d = server.overworld().getAttached(CivicFeature.RADIO);
		return d == null ? Data.EMPTY : d;
	}

	private static void save(MinecraftServer server, Data d) {
		server.overworld().setAttached(CivicFeature.RADIO, d);
	}

	/** Where the radio is: a ground floor of the new town that the map knows of no business in. */
	static OurPlaces.Place place() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		for (OurPlaces.Place p : OurPlaces.all(city.data(), city.index())) {
			if (NAME.equals(p.name())) {
				return p;
			}
		}
		return null;
	}

	/** The two hosts: young people who study or look for work, the same every time. */
	static synchronized List<UUID> hosts() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (hostsOf != census) {
			hostsOf = census;
			hosts = census.residents().stream()
					.filter(r -> r.alive && (r.profession() == Profession.STUDENTE || r.profession() == Profession.DISOCCUPATO) && r.identity().age() >= 19 && r.identity().age() <= 34)
					.sorted(Comparator.comparingLong((Resident r) -> CityHash.mix(r.id().getMostSignificantBits() ^ 0x5AD10L)))
					.limit(2).map(Resident::id).toList();
		}
		return hosts;
	}

	/** On the air every evening, the hosts at the door of the radio from half past five. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		int at = hosts().indexOf(r.id());
		OurPlaces.Place place = at < 0 || hour < FROM - 0.5 || hour >= TO ? null : place();
		return place == null ? null : new Programme.Duty(Activity.WORK, place.doorX() + at, place.doorZ());
	}

	private static long day(ServerPlayer p) {
		return CityCalendar.day(p.level().getOverworldClockTime());
	}

	private static boolean onAirNow(ServerPlayer p) {
		double hour = CityCalendar.hour(p.level().getOverworldClockTime());
		return hour >= FROM && hour < TO;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!hosts().contains(r.id()) || npc.distanceTo(p) > 8) {
			return;
		}
		Data d = data(p.level().getServer());
		long day = day(p);
		if (d.broken(day)) {
			out.add(new DialogueOptions.Option("radio_antenna", Component.translatable("trapani_mafia.radio.opzione_antenna",
					it.trapanimafia.economy.Money.format(REPAIR_CENTS)), 45));
		} else if (onAirNow(p) && !d.onAir().contains(day)) {
			out.add(new DialogueOptions.Option("radio_onda", Component.translatable("trapani_mafia.radio.opzione_onda"), 45));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		MinecraftServer server = p.level().getServer();
		Data d = data(server);
		long day = day(p);
		if ("radio_antenna".equals(id)) {
			if (!EconomyService.pay(p, REPAIR_CENTS, "trapani_mafia.ledger.radio", NAME)) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
				return null;
			}
			save(server, new Data(d.onAir(), day + 1, d.threat()));
			r.relation(p.getUUID()).changeAffinity(6);
			ResidentsFeature.markDirty();
			p.sendSystemMessage(Component.translatable("trapani_mafia.radio.riparata").withStyle(ChatFormatting.GREEN));
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "radio_antenna_grazie", null).orElse(null));
		}
		if (!"radio_onda".equals(id) || !onAirNow(p) || d.broken(day)) {
			return null;
		}
		// the satire goes to the organisation of the quarter, with its counter-voice
		Faction f = FactionWorld.district(p.getBlockX(), p.getBlockZ());
		if (f == null) {
			f = Faction.values()[(int) Math.floorMod(day, (long) Faction.values().length)];
		}
		int piece = (int) Math.floorMod(day, 3L);
		Data next = d.aired(day);
		p.sendSystemMessage(Component.translatable("trapani_mafia.radio.in_onda", NAME).withStyle(ChatFormatting.GOLD));
		String[] other = PEZZI.stream().map(o -> o.apply(day)).filter(java.util.Objects::nonNull).findFirst().orElse(null);
		p.sendSystemMessage(Component.translatable(other == null ? "trapani_mafia.radio.satira." + f.id() + "." + piece : other[0]).withStyle(ChatFormatting.WHITE));
		p.sendSystemMessage(Component.translatable(other == null ? "trapani_mafia.radio.controvoce." + piece : other[1]).withStyle(ChatFormatting.AQUA));
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2).withReputation(f.id(), -5));
		r.relation(p.getUUID()).changeAffinity(4);
		r.relation(p.getUUID()).remember("radio");
		ResidentsFeature.markDirty();
		switch (risk(day, next.courage(day) / COURAGE_PER_DAY)) {
			case 2 -> {
				next = new Data(next.onAir(), day + 2, next.threat());
				brokenDay = day + 1;
			}
			case 1 -> {
				next = new Data(next.onAir(), next.brokenUntil(), day);
				threatDay = day + 1;
			}
			default -> {
			}
		}
		save(server, next);
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "radio_conduttore", null).orElse(null));
	}

	/** Every so often, in the evening, those near the door hear a piece of the programme. */
	static void tick(ServerLevel city) {
		double hour = CityCalendar.hour(city.getOverworldClockTime());
		long day = CityCalendar.day(city.getOverworldClockTime());
		OurPlaces.Place place = hour >= FROM && hour < TO ? place() : null;
		if (place == null || data(city.getServer()).broken(day)) {
			return;
		}
		int line = (int) Math.floorMod(city.getGameTime() / 600, 6L);
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - place.doorX(), p.getZ() - place.doorZ()) < 30) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.radio.ascolto." + line, NAME).withStyle(ChatFormatting.YELLOW));
			}
		}
	}
}
