package it.trapanimafia.justice;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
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
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pickpockets to stop (phase 16 [NC-81]): in the crowds of the Thursday market morning and of the Saturday walk on the Corso two young men of the town
 * look for distracted pockets. A bump, and the cash is lighter: the one who did it shines for a moment in the crowd and walks away fast. Who catches
 * him and talks to him in time gets the money back, and the patrol takes him; who serves in the police can also stop him before.
 */
final class Borseggi implements DialogueOptions.Provider {
	static final int THIEVES = 2, CATCH_SECONDS = 90;
	static final long MIN_CENTS = 500, MAX_CENTS = 2_500;
	static final String[] STREETS = {"Corso Vittorio Emanuele", "Via Giovanbattista Fardella"};

	/** A theft not yet put right: from whom, how much, when (game ticks). */
	record Furto(UUID player, long cents, long at) {
	}

	private static final Map<UUID, Furto> THEFTS = new HashMap<>();
	private static final Map<UUID, Long> ROBBED = new HashMap<>();
	/** Who shines in the crowd now, and since when. */
	private static final Map<CittadinoEntity, Long> SHINING = new HashMap<>();
	private static List<UUID> thieves = List.of();
	private static Object thievesOf;

	static void register() {
		DialogueOptions.register(new Borseggi());
		Programme.register(Borseggi::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 29) {
				tick(server);
			}
		});
	}

	/** When the crowds are there: Thursday morning at the market, Saturday at the evening walk. */
	static boolean crowded(long day, double hour) {
		int w = CityCalendar.weekday(day);
		return w == 3 && hour >= 9 && hour < 12.5 || w == 5 && hour >= 17.5 && hour < 20.5;
	}

	/** The amount a pocket loses: some of the cash, between five and twenty-five euros. */
	static long taken(long cash, long seed) {
		if (cash < MIN_CENTS) {
			return 0;
		}
		return Math.min(cash, MIN_CENTS + Math.floorMod(seed, MAX_CENTS - MIN_CENTS + 1) / 100 * 100);
	}

	private static synchronized List<UUID> thieves() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (thievesOf != census) {
			thievesOf = census;
			thieves = census.residents().stream()
					.filter(r -> r.alive && r.faction.isEmpty() && r.profession() == Profession.DISOCCUPATO && r.identity().age() >= 18 && r.identity().age() <= 32)
					.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xB0125EL))).limit(THIEVES).map(Resident::id).toList();
		}
		return thieves;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		int i = thieves().indexOf(r.id());
		if (i < 0 || !crowded(day, hour)) {
			return null;
		}
		CityRepository.Loaded city = CityRepository.get();
		int[] at = city == null ? null : city.streetMidpoint(STREETS[i % STREETS.length]);
		if (at == null) {
			return null;
		}
		// wandering in the crowd: a different spot every quarter of an hour
		long h = CityHash.mix(r.id().getMostSignificantBits() ^ (long) (hour * 4) ^ day);
		return new Programme.Duty(Activity.PASSEGGIATA, at[0] + (int) Math.floorMod(h, 41L) - 20, at[1] + (int) Math.floorMod(h >>> 12, 21L) - 10);
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null || thieves().isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		THEFTS.values().removeIf(f -> now - f.at() > CATCH_SECONDS * 20L);
		// the shine lasts a few seconds
		SHINING.entrySet().removeIf(s -> {
			if (s.getKey().isRemoved() || now - s.getValue() > 160 || !THEFTS.containsKey(s.getKey().residentId())) {
				s.getKey().setGlowingTag(false);
				return true;
			}
			return false;
		});
		if (!crowded(day, CityCalendar.hour(clock))) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			String role = FactionsFeature.profile(p).role();
			if ("forze_ordine".equals(role) || ROBBED.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
				continue;
			}
			for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(1.6), x -> thieves().contains(x.residentId()))) {
				if (THEFTS.containsKey(e.residentId()) || p.getRandom().nextInt(4) != 0) {
					continue;
				}
				long cents = taken(EconomyService.wallet(p).cash(), p.getRandom().nextLong());
				if (cents <= 0 || !EconomyService.pay(p, cents, "trapani_mafia.ledger.borseggio", "")) {
					continue;
				}
				ROBBED.put(p.getUUID(), day);
				THEFTS.put(e.residentId(), new Furto(p.getUUID(), cents, now));
				e.setGlowingTag(true);
				SHINING.put(e, now);
				p.sendSystemMessage(Component.translatable("trapani_mafia.borseggio.urto", Money.format(cents)).withStyle(ChatFormatting.RED));
				it.trapanimafia.dialogue.Voci.nasce("trapani_mafia.voce.borseggio", p.getX(), p.getZ(), day, it.trapanimafia.dialogue.Voci.street(p.getX(), p.getZ()));
				break;
			}
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Furto f = THEFTS.get(r.id());
		boolean police = "forze_ordine".equals(FactionsFeature.profile(p).role());
		if (f != null && (f.player().equals(p.getUUID()) || police) || police && thieves().contains(r.id())) {
			out.add(new DialogueOptions.Option("borseggio_ferma", Component.translatable(police ? "trapani_mafia.borseggio.documenti" : "trapani_mafia.borseggio.ridammi"), 5));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"borseggio_ferma".equals(id)) {
			return null;
		}
		Furto f = THEFTS.remove(r.id());
		npc.setGlowingTag(false);
		if (f == null) {
			// stopped by the police before he tries: identified, and the crowd is safe for today
			p.sendSystemMessage(Component.translatable("trapani_mafia.borseggio.identificato", r.fullName()).withStyle(ChatFormatting.AQUA));
			return DialogueOptions.Reply.of(it.trapanimafia.dialogue.Dialogue.say(npc, r, p, "borseggio_preso", null).orElse(null));
		}
		ServerPlayer victim = p.level().getServer().getPlayerList().getPlayer(f.player());
		if (victim != null) {
			EconomyService.earn(victim, f.cents(), false, "trapani_mafia.ledger.borseggio_reso", "");
			victim.sendSystemMessage(Component.translatable("trapani_mafia.borseggio.reso", Money.format(f.cents())).withStyle(ChatFormatting.GREEN));
		}
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
		JusticeFeature.requestPatrol(p);
		return DialogueOptions.Reply.of(it.trapanimafia.dialogue.Dialogue.say(npc, r, p, "borseggio_preso", null).orElse(null));
	}
}
