package it.trapanimafia.usi;

import it.trapanimafia.civic.CivicFeature;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Personal goals that come true (phase 16 [NC-29]): the dream a citizen tells ({@link it.trapanimafia.dialogue.Sogni}) can be helped where it is in the
 * player's hands. The degree: the books paid, and four days later the graduation. The place at the Marina: a hand to open it, and six days later it opens,
 * clean. The pitch of the quarter and the grandson far from the wrong company: when a property given back to the town is open for the young. The shop
 * without paying anybody: when the anti-racket committee has at least five shops. The vara with the grandchildren: in the Holy Week. The memory of the
 * quarter: a book written for it. The rest is not in anybody's hands, and the citizen is glad to have been listened to.
 */
final class Sogni implements DialogueOptions.Provider {
	static final String HELPED = "sogno_aiutato:", DONE = "sogno_realizzato", HEARD = "sogno_ascoltato";
	/** What the degree costs in books and fees, and what opening the place takes; in how many days each comes true. */
	static final long BOOKS = 15_000, OPENING = 40_000;
	static final int DEGREE_DAYS = 4, OPENING_DAYS = 6, COMMITTEE = 5;

	static void register() {
		DialogueOptions.register(new Sogni());
	}

	/** What a dream needs from the player: money, a state of the town, a moment, a thing in the hand, or nothing that is in anybody's hands. */
	enum Serve {
		SOLDI, CITTA, MOMENTO, LIBRO, NESSUNO
	}

	static Serve serve(int dream) {
		return switch (dream) {
			case 0, 1 -> Serve.SOLDI;
			case 3, 4, 6 -> Serve.CITTA;
			case 8 -> Serve.MOMENTO;
			case 10 -> Serve.LIBRO;
			default -> Serve.NESSUNO;
		};
	}

	/** The day a helped dream comes true, written in the memory of the citizen, or -1. */
	static long due(Resident.Relation rel) {
		for (String m : rel.memories) {
			if (m.startsWith(HELPED)) {
				try {
					return Long.parseLong(m.substring(HELPED.length()));
				} catch (NumberFormatException e) {
					return -1;
				}
			}
		}
		return -1;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Resident.Relation rel = r.relation(p.getUUID());
		if (r.identity().age() < 14 || rel.affinity < it.trapanimafia.dialogue.Sogni.AFFINITY || rel.memories.contains(DONE) || rel.memories.contains(HEARD)) {
			return;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime()), when = due(rel);
		int dream = it.trapanimafia.dialogue.Sogni.dream(r);
		if (when >= 0) {
			if (day >= when) {
				out.add(new DialogueOptions.Option("sogno_fatto", Component.translatable("trapani_mafia.sogni.com_e_andata"), 34));
			}
			return;
		}
		Component ask = switch (serve(dream)) {
			case SOLDI -> Component.translatable("trapani_mafia.sogni.aiuto.soldi." + dream, Money.format(dream == 0 ? BOOKS : OPENING));
			default -> Component.translatable("trapani_mafia.sogni.aiuto." + serve(dream).name().toLowerCase(java.util.Locale.ROOT));
		};
		out.add(new DialogueOptions.Option("sogno_aiuto", ask, 32));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"sogno_aiuto".equals(id) && !"sogno_fatto".equals(id)) {
			return null;
		}
		Resident.Relation rel = r.relation(p.getUUID());
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		int dream = it.trapanimafia.dialogue.Sogni.dream(r);
		if ("sogno_fatto".equals(id)) {
			come(p, r, rel, dream);
			return say(npc, "trapani_mafia.sogni.fatto." + dream);
		}
		switch (serve(dream)) {
			case SOLDI -> {
				long cost = dream == 0 ? BOOKS : OPENING;
				if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.sogno", "trapani_mafia.controparte.amico")) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.sogni.niente_soldi", Money.format(cost)).withStyle(ChatFormatting.GRAY));
					return new DialogueOptions.Reply(null, true);
				}
				rel.remember(HELPED + (day + (dream == 0 ? DEGREE_DAYS : OPENING_DAYS)));
				ResidentsFeature.markDirty();
				return say(npc, "trapani_mafia.sogni.grazie." + dream);
			}
			case CITTA -> {
				boolean ready = dream == 4 ? CivicFeature.committeeShops(p.level().getServer()).size() >= COMMITTEE
						: CivicFeature.opened(p.level().getServer(), dream == 3 ? List.of("campetto") : CivicFeature.youthServices());
				if (!ready) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.sogni.non_ancora." + dream).withStyle(ChatFormatting.GRAY));
					return say(npc, "trapani_mafia.sogni.speriamo");
				}
				come(p, r, rel, dream);
				return say(npc, "trapani_mafia.sogni.fatto." + dream);
			}
			case MOMENTO -> {
				HolyWeek.Phase phase = HolyWeek.of(day);
				if (phase == null || phase == HolyWeek.Phase.EASTER) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.sogni.non_ancora." + dream).withStyle(ChatFormatting.GRAY));
					return say(npc, "trapani_mafia.sogni.speriamo");
				}
				come(p, r, rel, dream);
				return say(npc, "trapani_mafia.sogni.fatto." + dream);
			}
			case LIBRO -> {
				if (!p.getMainHandItem().has(DataComponents.WRITTEN_BOOK_CONTENT)) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.sogni.non_ancora." + dream).withStyle(ChatFormatting.GRAY));
					return say(npc, "trapani_mafia.sogni.speriamo");
				}
				come(p, r, rel, dream);
				return say(npc, "trapani_mafia.sogni.fatto." + dream);
			}
			default -> {
				rel.remember(HEARD);
				rel.changeAffinity(2);
				ResidentsFeature.markDirty();
				return say(npc, "trapani_mafia.sogni.ascoltato");
			}
		}
	}

	/** The dream comes true: the friendship, the town that knows it, the message on the phone. */
	private static void come(ServerPlayer p, Resident r, Resident.Relation rel, int dream) {
		rel.memories.removeIf(m -> m.startsWith(HELPED));
		rel.remember(DONE);
		rel.changeAffinity(15);
		ResidentsFeature.markDirty();
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
		PhoneService.notify(p, Component.literal(r.identity().firstName()), "sogno", Component.translatable("trapani_mafia.sogni.telefono." + dream));
	}

	private static DialogueOptions.Reply say(CittadinoEntity npc, String key) {
		String ital = it.trapanimafia.core.ModLang.text("it_it", key), eng = it.trapanimafia.core.ModLang.text("en_us", key), sic = it.trapanimafia.core.ModLang.text("scn_it", key);
		String main = switch (it.trapanimafia.core.TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new it.trapanimafia.dialogue.Spoken(main, ital, eng, "comune"));
	}
}
