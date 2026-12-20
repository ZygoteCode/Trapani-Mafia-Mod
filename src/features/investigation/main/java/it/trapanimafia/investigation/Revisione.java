package it.trapanimafia.investigation;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Ruolo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * The false collaborator (phase 13 [12-14]): once a cycle a man in the Casa circondariale writes to whoever works for justice or tells the news: he was
 * convicted years ago on the word of a collaborator who lied. The case is reopened by finding what was never looked for: the file at the clerk's office of
 * the Tribunale, two people who remember where he really was that night, the request for revision to the prosecutor; two days later the Court of Appeal
 * revises the sentence and acquits him, and the collaborator who lied loses his benefits. Everybody is invented: the man, the collaborator, the witnesses
 * (citizens of the town who remember a feast, a night shift).
 */
final class Revisione implements DialogueOptions.Provider {
	static final String TEMPLATE = "revisione", DONE = "revisione_ciclo:";
	/** The day of the cycle the letter comes, the hour, the days the Court takes. */
	static final int DAY = 16, COURT_DAYS = 2;
	static final double HOUR = 10;
	private static volatile long acquitted = Long.MIN_VALUE;

	private Revisione() {
	}

	static void register() {
		DialogueOptions.register(new Revisione());
		NewsDesk.addSpecial(day -> acquitted == day ? "trapani_mafia.news.special.revisione" : null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 23) {
				tick(server);
			}
		});
	}

	/** Who receives the letter: a journalist, who works for the law, or whoever is trusted by justice. */
	static boolean addressee(Profile profile) {
		return profile.faction().isEmpty() && ("giornalista".equals(profile.role()) || "forze_ordine".equals(profile.role()) || profile.reputation().getOrDefault(Profile.JUSTICE, 0) >= 15);
	}

	/** The two witnesses of a cycle: grown-ups of the town, in no organisation, always the same for that cycle. Pure. */
	static List<Resident> witnesses(Census census, long cycle) {
		List<Resident> out = new ArrayList<>();
		List<Resident> pool = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.identity().age() >= 40 && r.identity().age() <= 80 && r.home() != null).toList();
		if (pool.size() < 2) {
			return out;
		}
		// two places of the list that are surely different (a hash of 0 would give the same one again and again)
		long h = CityHash.mix(cycle * 0x5E7151L + 0x9E3779B97F4A7C15L);
		int a = (int) Math.floorMod(h, (long) pool.size()), b = (int) ((a + 1 + Math.floorMod(h >>> 21, (long) pool.size() - 1)) % pool.size());
		out.add(pool.get(a));
		out.add(pool.get(b));
		return out;
	}

	/** The man in prison: invented, not of the census; his name and how many years he has served. Pure. */
	static String[] convicted(long cycle) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(cycle ^ 0xC0DA7L));
		return new String[] {NameBank.firstName(false, 50, rng) + " " + NameBank.surname(rng), Integer.toString(6 + rng.nextInt(9))};
	}

	private static void tick(MinecraftServer server) {
		var city = it.trapanimafia.world.TrapaniWorld.level(server);
		Census census = ResidentsFeature.census();
		if (city == null || census == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), cycle = day / CityCalendar.CYCLE;
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Mission m = MissionsFeature.find(p, TEMPLATE);
			// the Court of Appeal: two days after the request, the acquittal
			if (m != null && m.stage() == 4 && day >= m.deadlineDay()) {
				MissionsFeature.finish(p, m, "ok", false);
				Profile profile = FactionsFeature.profile(p).withReputation(Profile.JUSTICE, 10).withReputation(Profile.CITY, 5);
				FactionsFeature.setProfile(p, profile);
				acquitted = day;
				PhoneService.notify(p, Component.literal(m.args().get(0)), "revisione", Component.translatable("trapani_mafia.revisione.libero", m.args().get(1)));
				continue;
			}
			Profile profile = FactionsFeature.profile(p);
			if (m != null || CityCalendar.cycleDay(day) != DAY || CityCalendar.hour(clock) < HOUR || !addressee(profile) || profile.has(DONE + cycle)) {
				continue;
			}
			List<Resident> w = witnesses(census, cycle);
			if (w.size() < 2) {
				continue;
			}
			String[] man = convicted(cycle);
			FactionsFeature.setProfile(p, profile.withFlag(DONE + cycle));
			var court = MissionsFeature.nearestPoi(p, it.trapanimafia.world.city.CityEnums.PoiKind.COURTHOUSE);
			int cx = court == null ? w.get(0).home().doorX() : court.blockX(), cz = court == null ? w.get(0).home().doorZ() : court.blockZ();
			MissionsFeature.add(p, new Mission(MissionsFeature.newId(p), TEMPLATE,
					List.of(man[0], man[1], w.get(0).displayName(), w.get(0).home().street() + " " + w.get(0).home().number(), w.get(1).displayName(),
							w.get(1).home().street() + " " + w.get(1).home().number(), w.get(0).id().toString(), w.get(1).id().toString()),
					0, cx, cz, "", "", 0, day + 3 * CityCalendar.CYCLE, ""));
			PhoneService.notify(p, Component.translatable("trapani_mafia.revisione.mittente"), "revisione", Component.translatable("trapani_mafia.revisione.lettera", man[0], man[1]));
		}
	}

	private static boolean role(Resident r, String key) {
		return key.equals(Ruolo.of.apply(r.id()));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Mission m = MissionsFeature.find(p, TEMPLATE);
		if (m == null) {
			return;
		}
		String id = r.id().toString();
		if (m.stage() == 0 && role(r, "trapani_mafia.ruolo.cancelliere")) {
			out.add(new DialogueOptions.Option("revisione_fascicolo", Component.translatable("trapani_mafia.revisione.chiedi_fascicolo", m.args().get(0)), 85));
		} else if (m.stage() == 1 && id.equals(m.args().get(6)) || m.stage() == 2 && id.equals(m.args().get(7))) {
			out.add(new DialogueOptions.Option("revisione_ricordo", Component.translatable("trapani_mafia.revisione.chiedi_ricordo", m.args().get(0)), 85));
		} else if (m.stage() == 3 && role(r, "trapani_mafia.ruolo.pm")) {
			out.add(new DialogueOptions.Option("revisione_istanza", Component.translatable("trapani_mafia.revisione.chiedi_istanza"), 85));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Mission m = MissionsFeature.find(p, TEMPLATE);
		if (m == null || !id.startsWith("revisione_")) {
			return null;
		}
		long day = MissionsFeature.day(p);
		String line;
		switch (id) {
			case "revisione_fascicolo" -> {
				Resident w = ResidentsFeature.resident(UUID.fromString(m.args().get(6)));
				MissionsFeature.update(p, w == null ? m.at(1, m.targetX(), m.targetZ(), "") : m.at(1, w.home().doorX(), w.home().doorZ(), w.id().toString()));
				line = "trapani_mafia.revisione.fascicolo";
			}
			case "revisione_ricordo" -> {
				boolean first = m.stage() == 1;
				Resident next = first ? ResidentsFeature.resident(UUID.fromString(m.args().get(7))) : null;
				var court = MissionsFeature.nearestPoi(p, it.trapanimafia.world.city.CityEnums.PoiKind.COURTHOUSE);
				MissionsFeature.update(p, first && next != null ? m.at(2, next.home().doorX(), next.home().doorZ(), next.id().toString())
						: m.at(3, court == null ? m.targetX() : court.blockX(), court == null ? m.targetZ() : court.blockZ(), ""));
				r.relation(p.getUUID()).changeAffinity(4);
				ResidentsFeature.markDirty();
				line = first ? "trapani_mafia.revisione.ricordo_festa" : "trapani_mafia.revisione.ricordo_turno";
			}
			case "revisione_istanza" -> {
				Mission waiting = new Mission(m.id(), m.template(), m.args(), 4, m.targetX(), m.targetZ(), "", "", 0, day + COURT_DAYS, m.faction());
				MissionsFeature.update(p, waiting);
				p.sendSystemMessage(Component.translatable("trapani_mafia.revisione.istanza", COURT_DAYS).withStyle(ChatFormatting.AQUA));
				line = "trapani_mafia.revisione.pm";
			}
			default -> {
				return null;
			}
		}
		String ital = it.trapanimafia.core.ModLang.text("it_it", line, m.args().get(0)), eng = it.trapanimafia.core.ModLang.text("en_us", line, m.args().get(0)),
				sic = it.trapanimafia.core.ModLang.text("scn_it", line, m.args().get(0));
		String main = switch (it.trapanimafia.core.TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new Spoken(main, ital, eng, "comune"));
	}
}
