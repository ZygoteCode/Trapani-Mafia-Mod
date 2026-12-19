package it.trapanimafia.investigation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The inquiry in instalments (phase 10 [11]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.11): the journalist rebuilds an imaginary public contract won by an invented firm,
 * the front of an organisation of the game, from public records and human sources, with two confirmations before each instalment goes to print. Three instalments:
 * the tender with one bidder, the subcontracts to the friends, the school roof that leaks. The risks: anonymous calls, a reckless lawsuit that keeps the next
 * instalment waiting, the advertisers who withdraw; the help: a lawyer, the colleagues who take the story up when the town trusts the journalist. After the third,
 * the Prefecture sends the inspectors (the contract's price, phase 10 [16]).
 */
final class Inchiesta implements DialogueOptions.Provider {
	/** The contracts: what, which firm, whose front. All invented. */
	record Subject(String what, String firm, Faction behind) {
	}

	static final List<Subject> SUBJECTS = List.of(
			new Subject("la manutenzione delle scuole", "Edilcoppola Srl", Faction.COPPOLA_STORTA),
			new Subject("la raccolta dei rifiuti", "Cannolo Servizi Ambientali", Faction.CANNOLO_SOVRANO),
			new Subject("il parcheggio di scambio", "Ventilatori & Figli Costruzioni", Faction.COMPARI),
			new Subject("le mense scolastiche", "Bustarella Ristorazione", Faction.BUSTA));
	static final int INSTALMENTS = 3, CONFIRMATIONS = 2;
	static final long PAY_CENTS = 15_000;
	/** Days the lawsuit keeps the next instalment waiting, with and without a lawyer; the lawyer's fee. */
	static final int LAWSUIT_WITH_LAWYER = 2, LAWSUIT_ALONE = 6;
	static final long LAWYER_CENTS = 30_000;
	/** The town's trust in the journalist from which the colleagues take the story up. */
	static final int RELAUNCH = 25;

	/** Who confirms, instalment by instalment: those who were on the site, those who trade with the firm, those who see the school. */
	static final List<Set<Profession>> SOURCES = List.of(
			Set.of(Profession.MURATORE, Profession.OPERAIO),
			Set.of(Profession.COMMERCIANTE, Profession.ARTIGIANO, Profession.AUTISTA),
			Set.of(Profession.INSEGNANTE, Profession.CASALINGO));

	/**
	 * A player's inquiry: which subject (-1 none), how many instalments are out, the record found for the next, who confirmed it, the day of the last, the
	 * lawsuit (the day it ends, or none) and the lawyer, whether the advertisers withdrew.
	 */
	record Data(int subject, int out, boolean record, List<String> sources, long last, long lawsuitEnds, boolean lawyer, boolean adsGone) {
		static final Data NONE = new Data(-1, 0, false, List.of(), Long.MIN_VALUE, Long.MIN_VALUE, false, false);
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.optionalFieldOf("subject", -1).forGetter(Data::subject),
				Codec.INT.optionalFieldOf("out", 0).forGetter(Data::out),
				Codec.BOOL.optionalFieldOf("record", false).forGetter(Data::record),
				Codec.STRING.listOf().optionalFieldOf("sources", List.of()).forGetter(Data::sources),
				Codec.LONG.optionalFieldOf("last", Long.MIN_VALUE).forGetter(Data::last),
				Codec.LONG.optionalFieldOf("lawsuit_ends", Long.MIN_VALUE).forGetter(Data::lawsuitEnds),
				Codec.BOOL.optionalFieldOf("lawyer", false).forGetter(Data::lawyer),
				Codec.BOOL.optionalFieldOf("ads_gone", false).forGetter(Data::adsGone)
		).apply(i, Data::new));

		boolean active() {
			return subject >= 0 && out < INSTALMENTS;
		}

		/** Ready for print: the record and two confirmations. */
		boolean ready() {
			return active() && record && sources.size() >= CONFIRMATIONS;
		}

		boolean waiting(long day) {
			return lawsuitEnds != Long.MIN_VALUE && day < lawsuitEnds;
		}

		Data withRecord() {
			return new Data(subject, out, true, sources, last, lawsuitEnds, lawyer, adsGone);
		}

		Data confirmedBy(String resident) {
			if (sources.contains(resident)) {
				return this;
			}
			List<String> l = new ArrayList<>(sources);
			l.add(resident);
			return new Data(subject, out, record, List.copyOf(l), last, lawsuitEnds, lawyer, adsGone);
		}

		Data printed(long day) {
			return new Data(subject, out + 1, false, List.of(), day, lawsuitEnds, lawyer, adsGone);
		}

		Data sued(long ends) {
			return new Data(subject, out, record, sources, last, ends, false, adsGone);
		}

		Data defended(long ends) {
			return new Data(subject, out, record, sources, last, ends, true, adsGone);
		}

		Data ads(boolean gone) {
			return new Data(subject, out, record, sources, last, lawsuitEnds, lawyer, gone);
		}
	}

	/** The headline of the day, if an instalment came out: subject, instalment. */
	private static long printedDay = Long.MIN_VALUE;
	private static String printedKey;

	static void register() {
		DialogueOptions.register(new Inchiesta());
		NewsDesk.addSpecial(day -> day == printedDay ? printedKey : null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 77) {
				tick(server);
			}
		});
	}

	static Data data(ServerPlayer p) {
		Data d = p.getAttached(InvestigationFeature.INCHIESTA);
		return d == null ? Data.NONE : d;
	}

	private static void save(ServerPlayer p, Data d) {
		p.setAttached(InvestigationFeature.INCHIESTA, d);
	}

	private static long day(ServerPlayer p) {
		return CityCalendar.day(p.level().getOverworldClockTime());
	}

	/** The lawsuit dropped, when its day comes. */
	private static void tick(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Data d = data(p);
			if (d.lawsuitEnds() != Long.MIN_VALUE && day(p) >= d.lawsuitEnds()) {
				save(p, new Data(d.subject(), d.out(), d.record(), d.sources(), d.last(), Long.MIN_VALUE, false, d.adsGone()));
				PhoneService.notify(p, Component.literal("Gazzetta della Falce"), "gazzetta", Component.translatable("trapani_mafia.inchiesta.querela_archiviata"));
			}
		}
	}

	private static boolean journalist(ServerPlayer p) {
		return InvestigationService.journalist(p);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!journalist(p) || npc.distanceTo(p) > 8) {
			return;
		}
		Data d = data(p);
		long day = day(p);
		if (r.profession() == Profession.GIORNALISTA) {
			if (!d.active() && d.out() == 0) {
				out.add(new DialogueOptions.Option("inchiesta_inizia", Component.translatable("trapani_mafia.inchiesta.opzione_inizia"), 45));
			} else if (d.ready() && !d.waiting(day)) {
				out.add(new DialogueOptions.Option("inchiesta_pubblica", Component.translatable("trapani_mafia.inchiesta.opzione_pubblica", d.out() + 1), 60));
				// the clerk who reported to ANAC is among the sources: the paper may be tempted to name them (phase 13 [35])
				out.add(new DialogueOptions.Option("inchiesta_pubblica_nome", Component.translatable("trapani_mafia.inchiesta.opzione_pubblica_nome"), 61));
			} else if (d.active()) {
				out.add(new DialogueOptions.Option("inchiesta_punto", Component.translatable("trapani_mafia.inchiesta.opzione_punto"), 30));
			}
			return;
		}
		if (!d.active()) {
			return;
		}
		Subject s = SUBJECTS.get(d.subject());
		if (r.profession() == Profession.IMPIEGATO && !d.record()) {
			out.add(new DialogueOptions.Option("inchiesta_atti", Component.translatable("trapani_mafia.inchiesta.opzione_atti." + d.out(), s.what()), 50));
		}
		if (SOURCES.get(d.out()).contains(r.profession()) && !d.sources().contains(r.id().toString()) && d.sources().size() < CONFIRMATIONS) {
			out.add(new DialogueOptions.Option("inchiesta_fonte", Component.translatable("trapani_mafia.inchiesta.opzione_fonte", s.firm()), 50));
		}
		if (r.profession() == Profession.AVVOCATO && d.waiting(day) && !d.lawyer()) {
			out.add(new DialogueOptions.Option("inchiesta_avvocato", Component.translatable("trapani_mafia.inchiesta.opzione_avvocato",
					it.trapanimafia.economy.Money.format(LAWYER_CENTS)), 55));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Data d = data(p);
		long day = day(p);
		switch (id) {
			case "inchiesta_inizia" -> {
				int subject = Math.floorMod(p.getUUID().hashCode() + (int) (day / CityCalendar.CYCLE), SUBJECTS.size());
				Subject s = SUBJECTS.get(subject);
				save(p, new Data(subject, 0, false, List.of(), Long.MIN_VALUE, Long.MIN_VALUE, false, false));
				p.sendSystemMessage(Component.translatable("trapani_mafia.inchiesta.inizio", s.what(), s.firm()).withStyle(ChatFormatting.GOLD));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "inchiesta_redazione", null).orElse(null));
			}
			case "inchiesta_punto" -> {
				Subject s = SUBJECTS.get(d.subject());
				p.sendSystemMessage(Component.translatable(d.waiting(day) ? "trapani_mafia.inchiesta.punto_querela" : "trapani_mafia.inchiesta.punto",
						d.out() + 1, d.record() ? 1 : 0, d.sources().size(), CONFIRMATIONS, s.firm()).withStyle(ChatFormatting.GRAY));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "inchiesta_redazione", null).orElse(null));
			}
			case "inchiesta_atti" -> {
				save(p, d.withRecord());
				p.sendSystemMessage(Component.translatable("trapani_mafia.inchiesta.atti." + d.out(), SUBJECTS.get(d.subject()).firm()).withStyle(ChatFormatting.AQUA));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "inchiesta_atti", null).orElse(null));
			}
			case "inchiesta_fonte" -> {
				Resident.Relation rel = r.relation(p.getUUID());
				if (!confirms(rel.affinity, rel.trust)) {
					rel.changeAffinity(1);
					ResidentsFeature.markDirty();
					return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "inchiesta_fonte_no", null).orElse(null));
				}
				save(p, d = d.confirmedBy(r.id().toString()));
				rel.remember("fonte_inchiesta");
				ResidentsFeature.markDirty();
				p.sendSystemMessage(Component.translatable("trapani_mafia.inchiesta.conferma", d.sources().size(), CONFIRMATIONS).withStyle(ChatFormatting.AQUA));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "inchiesta_fonte_si", null).orElse(null));
			}
			case "inchiesta_avvocato" -> {
				if (!EconomyService.pay(p, LAWYER_CENTS, "trapani_mafia.ledger.lawyer", r.fullName())) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
					return null;
				}
				save(p, d.defended(Math.min(d.lawsuitEnds(), day + LAWSUIT_WITH_LAWYER)));
				p.sendSystemMessage(Component.translatable("trapani_mafia.inchiesta.difesa", r.fullName()).withStyle(ChatFormatting.GREEN));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "inchiesta_avvocato", null).orElse(null));
			}
			case "inchiesta_pubblica_nome" -> {
				// the duty of confidentiality broken: the source is exposed, the town trusts the paper less, and the clerk is moved to another office
				Resident.Relation rel = r.relation(p.getUUID());
				rel.changeAffinity(-10);
				rel.remember("fonte_esposta");
				ResidentsFeature.markDirty();
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, -6));
				p.sendSystemMessage(Component.translatable("trapani_mafia.inchiesta.fonte_esposta").withStyle(ChatFormatting.RED));
				return DialogueOptions.Reply.of(print(p, npc, r, d, day));
			}
			case "inchiesta_pubblica" -> {
				return DialogueOptions.Reply.of(print(p, npc, r, d, day));
			}
			default -> {
				return null;
			}
		}
	}

	/** Whether a source confirms: who likes the journalist enough, or trusts them. */
	static boolean confirms(int affinity, int trust) {
		return affinity >= 20 || trust >= 10;
	}

	/** The instalment goes to print: the pay, the headline, the anger of the organisation, then the risks and the help. */
	private static it.trapanimafia.dialogue.Spoken print(ServerPlayer p, CittadinoEntity npc, Resident r, Data d, long day) {
		Subject s = SUBJECTS.get(d.subject());
		int n = d.out() + 1;
		Data next = d.printed(day);
		EconomyService.earn(p, d.adsGone() ? PAY_CENTS / 2 : PAY_CENTS, false, "trapani_mafia.ledger.inchiesta", "Gazzetta della Falce");
		Profile profile = FactionsFeature.profile(p).withReputation(Profile.CITY, 3).withReputation(s.behind().id(), -10);
		FactionsFeature.setProfile(p, profile);
		printedDay = day;
		printedKey = "trapani_mafia.news.special.inchiesta." + d.subject() + "." + d.out();
		p.sendSystemMessage(Component.translatable("trapani_mafia.inchiesta.uscita", n, INSTALMENTS, s.firm()).withStyle(ChatFormatting.GOLD));
		boolean relaunched = profile.rep(Profile.CITY) >= RELAUNCH;
		switch (n) {
			case 1 -> PhoneService.message(p, PhoneService.inLanguageOf(p, Component.translatable("trapani_mafia.justice.unknown_number")), "anonimo",
					"Scrivi bonu. Scrivi assai. Ma talìa unni metti i pedi.", "Scrivi bene. Scrivi tanto. Ma guarda dove metti i piedi.");
			case 2 -> {
				next = next.sued(day + LAWSUIT_ALONE);
				PhoneService.notify(p, Component.literal(s.firm()), "querela", Component.translatable("trapani_mafia.inchiesta.querela", s.firm()));
				if (relaunched) {
					PhoneService.notify(p, Component.literal("Gazzetta della Falce"), "gazzetta", Component.translatable("trapani_mafia.inchiesta.rilancio"));
				} else {
					next = next.ads(true);
					PhoneService.notify(p, Component.literal("Gazzetta della Falce"), "gazzetta", Component.translatable("trapani_mafia.inchiesta.pubblicita"));
				}
			}
			case 3 -> {
				// the Prefecture reads the paper: the inspectors go to the Comune
				it.trapanimafia.core.Prefettura.report(s.behind().id(), day);
				PhoneService.notify(p, Component.literal("Gazzetta della Falce"), "gazzetta", Component.translatable("trapani_mafia.inchiesta.prefettura", s.what()));
			}
			default -> {
			}
		}
		save(p, next);
		return Dialogue.say(npc, r, p, "inchiesta_pubblicata", null).orElse(null);
	}
}
