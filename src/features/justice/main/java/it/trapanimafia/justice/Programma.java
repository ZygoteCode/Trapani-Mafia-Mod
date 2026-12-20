package it.trapanimafia.justice;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The collaborator of justice (phase 10 [10]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.10): who leaves an organisation and speaks has the sentence cut by two thirds, but
 * the programme has its rules. Within three days they must tell everything to a magistrate, in the record of the collaboration; for two cycles they may not go
 * back to the streets where they met the organisation, nor commit anything, nor join anybody: who lies, or does not keep the rules, loses the benefits, and the part
 * of the sentence that had been forgiven comes back as a new charge. Meanwhile hostile messages arrive, never more than words, and the programme gives a name to
 * use with them. Everything kept in the flags of the profile, so that it survives the server.
 */
public final class Programma implements DialogueOptions.Provider {
	/** How long the programme lasts, in days of the town: two cycles. */
	static final int DAYS = 2 * CityCalendar.CYCLE;
	/** Days to give the record of the collaboration. */
	static final int RECORD_DAYS = 3;
	/** Seconds one may spend in the streets of the organisation, all together, before the programme is lost. */
	static final int NEAR_LIMIT = 180;
	private static final String SINCE = "programma_dal:", FROM = "programma_da:", COVER = "programma_nome:", RECORD = "verbale_da_rendere",
			RECORDED = "verbale_reso", REVOKED = "benefici_revocati", WARNED = "programma_avvisato:";
	/** The Central Commission (phase 13 [21-23]): the day it decides, that it has, the family that follows or stays, the visit to who stayed. */
	static final String COMMISSION = "commissione_il:", DECIDED = "commissione_decisa", PRESSED = "famiglia_cercata";
	public static final String FOLLOWS = "famiglia_segue", STAYS = "famiglia_resta";
	/** Days from the record to the decision of the Commission; days after it the family that stayed is looked for; the sum to start again at the end. */
	static final int DECIDES_AFTER = 2, LOOKED_FOR_AFTER = 3;
	static final long CAPITAL = 200_000;
	/** The names the programme gives: common surnames, nobody in particular. */
	private static final String[] NAMES = {"Ferrara", "Lombardo", "Marino", "Bruno", "Gallo", "Conti", "Costa", "Rizzo", "Fontana", "Caruso", "Leone", "Serra"};
	/** Seconds spent in the old streets, by player (not saved: a restart forgives a little). */
	private static final Map<UUID, Integer> NEAR = new HashMap<>();

	static void register() {
		DialogueOptions.register(new Programma());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 41) {
				tick(server);
			}
		});
	}

	/** The start, when the court accepts the collaboration. */
	static void start(ServerPlayer p, Faction from, long day) {
		Profile profile = FactionsFeature.profile(p);
		String name = NAMES[Math.floorMod(p.getUUID().hashCode(), NAMES.length)];
		profile = without(profile, SINCE, FROM, COVER, WARNED).withFlag(SINCE + day).withFlag(COVER + name).withFlag(RECORD);
		profile = without(profile, RECORDED, REVOKED);
		if (from != null) {
			profile = profile.withFlag(FROM + from.id());
		}
		FactionsFeature.setProfile(p, profile);
		it.trapanimafia.core.Collaboratori.lastSpoke = day; // the old cases may open again
		FactionsFeature.setProfile(p, without(FactionsFeature.profile(p), COMMISSION, DECIDED, FOLLOWS, STAYS, PRESSED));
		PhoneService.notify(p, Component.translatable("trapani_mafia.justice.prosecutor_office"), "procura",
				Component.translatable("trapani_mafia.programma.regole", name, RECORD_DAYS));
		PhoneService.addContact(p, "servizio_protezione", "Servizio centrale di protezione", "trapani_mafia.programma.referente");
	}

	/** A new offence while in the programme: the benefits are lost. */
	static void onReport(ServerPlayer p) {
		if (in(FactionsFeature.profile(p)) >= 0) {
			revoke(p, "trapani_mafia.programma.revoca.reato");
		}
	}

	/** The day the programme began, or -1 for who is not in one (or lost it). */
	static long in(Profile profile) {
		if (profile.has(REVOKED)) {
			return -1;
		}
		for (String f : profile.flags()) {
			if (f.startsWith(SINCE)) {
				try {
					return Long.parseLong(f.substring(SINCE.length()));
				} catch (NumberFormatException e) {
					return -1;
				}
			}
		}
		return -1;
	}

	private static String value(Profile profile, String prefix) {
		for (String f : profile.flags()) {
			if (f.startsWith(prefix)) {
				return f.substring(prefix.length());
			}
		}
		return "";
	}

	private static Profile without(Profile profile, String... prefixes) {
		Profile out = profile;
		for (String f : List.copyOf(profile.flags())) {
			for (String prefix : prefixes) {
				if (f.startsWith(prefix)) {
					out = out.withoutFlag(f);
				}
			}
		}
		return out;
	}

	/** A number written in a flag, or -1. */
	private static long number(Profile profile, String prefix) {
		String v = value(profile, prefix);
		try {
			return v.isEmpty() ? -1 : Long.parseLong(v);
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	/** The family follows into the protected place: the mother writes from there, and no longer waits for Sunday lunch in Trapani. */
	private static void follows(ServerPlayer p) {
		Profile profile = FactionsFeature.profile(p);
		if (profile.has(FOLLOWS) || profile.has(STAYS)) {
			return;
		}
		FactionsFeature.setProfile(p, profile.withFlag(FOLLOWS));
		p.sendSystemMessage(Component.translatable("trapani_mafia.programma.famiglia.segue_fatto").withStyle(ChatFormatting.AQUA));
	}

	/** The family stays in Trapani: it is their choice, and the town knows them. */
	private static void stays(ServerPlayer p) {
		Profile profile = FactionsFeature.profile(p);
		if (profile.has(FOLLOWS) || profile.has(STAYS)) {
			return;
		}
		FactionsFeature.setProfile(p, profile.withFlag(STAYS));
		p.sendSystemMessage(Component.translatable("trapani_mafia.programma.famiglia.resta_fatto").withStyle(ChatFormatting.GOLD));
	}

	/** The rules broken: the part of the sentence that had been forgiven comes back as a charge, and the programme is over. */
	private static void revoke(ServerPlayer p, String why) {
		Profile profile = FactionsFeature.profile(p);
		FactionsFeature.setProfile(p, without(profile, SINCE, RECORD, WARNED).withFlag(REVOKED).withReputation(Profile.JUSTICE, -25));
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		JusticeFeature.save(p, JusticeFeature.data(p).add(CrimeKind.INOTTEMPERANZA.id(), 3, 1, day));
		NEAR.remove(p.getUUID());
		PhoneService.notify(p, Component.translatable("trapani_mafia.justice.prosecutor_office"), "procura", Component.translatable(why));
		p.sendSystemMessage(Component.translatable("trapani_mafia.programma.revocato").withStyle(ChatFormatting.RED));
	}

	/** Every five seconds: the deadline of the record, the old streets, the messages, the end. */
	private static void tick(MinecraftServer server) {
		CityRepository.Loaded city = CityRepository.get();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Profile profile = FactionsFeature.profile(p);
			long since = in(profile);
			if (since < 0) {
				continue;
			}
			long day = CityCalendar.day(p.level().getOverworldClockTime());
			if (day >= since + DAYS) {
				FactionsFeature.setProfile(p, without(profile, SINCE, FROM, COVER, RECORD, WARNED, COMMISSION).withReputation(Profile.JUSTICE, 10));
				NEAR.remove(p.getUUID());
				PhoneService.notify(p, Component.translatable("trapani_mafia.justice.prosecutor_office"), "procura",
						Component.translatable("trapani_mafia.programma.finito"));
				// the review of the Commission: the rules kept, the sum to start a life again
				if (profile.has(DECIDED)) {
					it.trapanimafia.economy.EconomyService.earn(p, CAPITAL, true, "trapani_mafia.ledger.capitalizzazione", "trapani_mafia.controparte.commissione");
					PhoneService.notify(p, Component.translatable("trapani_mafia.programma.commissione"), "commissione",
							Component.translatable("trapani_mafia.programma.revisione", it.trapanimafia.economy.Money.format(CAPITAL)));
				}
				continue;
			}
			// the Central Commission decides on the programme two days after the record, and asks about the family
			long decides = number(profile, COMMISSION);
			if (decides >= 0 && day >= decides && !profile.has(DECIDED)) {
				FactionsFeature.setProfile(p, profile = profile.withFlag(DECIDED));
				PhoneService.notify(p, Component.translatable("trapani_mafia.programma.commissione"), "commissione",
						Component.translatable("trapani_mafia.programma.approvato", value(profile, COVER)));
				it.trapanimafia.core.Scelte.chiedi(p, Component.translatable("trapani_mafia.programma.famiglia.titolo"), Component.translatable("trapani_mafia.programma.famiglia.domanda"),
						List.of(new it.trapanimafia.core.Scelte.Opzione(Component.translatable("trapani_mafia.programma.famiglia.segue"), Programma::follows),
								new it.trapanimafia.core.Scelte.Opzione(Component.translatable("trapani_mafia.programma.famiglia.resta"), Programma::stays)));
			}
			// the family that stayed is looked for, once: words, a knock on the door, nothing more
			if (profile.has(STAYS) && !profile.has(PRESSED) && decides >= 0 && day >= decides + LOOKED_FOR_AFTER) {
				FactionsFeature.setProfile(p, profile = profile.withFlag(PRESSED));
				PhoneService.message(p, PhoneService.inLanguageOf(p, Component.translatable("trapani_mafia.family.role.mother")), "famiglia",
						"Vinniru a spiari di tia. Nun ci dissi nenti. Stamu boni, nun ti preoccupari.", "Sono venuti a chiedere di te. Non ho detto niente. Stiamo bene, non preoccuparti.");
			}
			if (profile.has(RECORD) && day > since + RECORD_DAYS) {
				revoke(p, "trapani_mafia.programma.revoca.verbale");
				continue;
			}
			if (!profile.faction().isEmpty()) {
				revoke(p, "trapani_mafia.programma.revoca.organizzazione");
				continue;
			}
			// the hostile messages: words, three times, on the first, third and sixth day
			long after = day - since;
			if ((after == 1 || after == 3 || after == 6) && !profile.has(WARNED + after)) {
				FactionsFeature.setProfile(p, profile = profile.withFlag(WARNED + after));
				int line = (int) (after == 1 ? 0 : after == 3 ? 1 : 2);
				PhoneService.message(p, PhoneService.inLanguageOf(p, Component.translatable("trapani_mafia.justice.unknown_number")), "anonimo",
						HOSTILE[line][0], HOSTILE[line][1]);
			}
			// the old streets
			Faction from = Faction.byId(value(profile, FROM));
			if (from != null && city != null) {
				CityLocator.StreetHit hit = CityLocator.nearestStreet(city, p.getX(), p.getZ(), 30);
				if (hit != null && hit.name() != null && (hit.name().equals(from.meetingStreet()) || hit.name().equals(from.secondStreet()))) {
					int seconds = NEAR.merge(p.getUUID(), 5, Integer::sum);
					if (seconds == 5) {
						p.sendSystemMessage(Component.translatable("trapani_mafia.programma.lontano", hit.name()).withStyle(ChatFormatting.GOLD));
					}
					if (seconds >= NEAR_LIMIT) {
						revoke(p, "trapani_mafia.programma.revoca.luoghi");
					}
				}
			}
		}
	}

	/** In Sicilian and in Italian: hostile, never a threat of blood. */
	private static final String[][] HOSTILE = {
			{"A lingua longa ti la purtasti appressu. Ccà nun ti voli cchiù nuddu.", "La lingua lunga te la sei portata dietro. Qui non ti vuole più nessuno."},
			{"Ti canuscemu, macari cû nomu novu.", "Ti conosciamo, anche col nome nuovo."},
			{"Cu parra cû sbirru, sulu resta.", "Chi parla con lo sbirro, solo resta."}};

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() == Profession.MAGISTRATO && npc.distanceTo(p) < 6 && FactionsFeature.profile(p).has(RECORD) && in(FactionsFeature.profile(p)) >= 0) {
			out.add(new DialogueOptions.Option("verbale", Component.translatable("trapani_mafia.programma.opzione"), 80));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"verbale".equals(id)) {
			return null;
		}
		Profile profile = FactionsFeature.profile(p);
		if (!profile.has(RECORD)) {
			return null;
		}
		JusticeData d = JusticeFeature.data(p);
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		FactionsFeature.setProfile(p, profile.withoutFlag(RECORD).withFlag(RECORDED).withFlag(COMMISSION + (day + DECIDES_AFTER)).withReputation(Profile.JUSTICE, 5));
		p.sendSystemMessage(Component.translatable("trapani_mafia.programma.verbale", d.record().size(), r.fullName()).withStyle(ChatFormatting.AQUA));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "verbale_collaborazione", null).orElse(null));
	}
}
