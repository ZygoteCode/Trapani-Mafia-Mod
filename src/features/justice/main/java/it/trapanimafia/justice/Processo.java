package it.trapanimafia.justice;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.justice.net.JusticePayloads;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The long trial of the crimes of the organisations (phase 13 [1-6]; docs/studi/STATO_ANTIMAFIA_E_PROCESSI.md): eighteen days of the game, declared, instead of
 * the quick trial. The arrest validated by the judge of the preliminary investigations, the Riesame, the notice that the investigation is over, the preliminary
 * hearing where one chooses between the abbreviated rite, the plea bargain and the full trial; two hearings of the trial at the Palace of Justice, called on the
 * phone, never on the afternoon of the Misteri nor on Sant'Alberto; the sentence of the first degree; then, if one appeals, the Court of Appeal in Palermo and
 * the Cassation in Rome, off the map, told by the phone. The sentence that becomes final is served as the quick ones are.
 */
final class Processo {
	/** The steps, and the day of each from the arrest: the first degree within the year, the appeal the year after, Rome towards the end of that one [MP 17]. */
	enum Fase {
		CONVALIDA(0), RIESAME(2), AVVISO(5), GUP(8), DIBATTIMENTO_1(11), DIBATTIMENTO_2(14), SENTENZA(17), APPELLO(33), CASSAZIONE(50), DEFINITIVA(51);

		final int day;

		Fase(int day) {
			this.day = day;
		}
	}

	static final double HEARING_FROM = 9, HEARING_TO = 12.5;

	/**
	 * A trial: when it began, the step it is at, how heavy the charges and the evidence are, the previous convictions, whether there is a lawyer of one's choice,
	 * the rite, how many hearings one attended or briefs were filed, the points of the sentence of the first degree (-1 acquitted, -2 not yet), whether one appealed.
	 */
	record Data(long start, int step, int severity, int witnesses, int priors, boolean lawyer, String rite, int defence, int points, boolean appeal) {
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("start").forGetter(Data::start),
				Codec.INT.fieldOf("step").forGetter(Data::step),
				Codec.INT.fieldOf("severity").forGetter(Data::severity),
				Codec.INT.fieldOf("witnesses").forGetter(Data::witnesses),
				Codec.INT.optionalFieldOf("priors", 0).forGetter(Data::priors),
				Codec.BOOL.optionalFieldOf("lawyer", false).forGetter(Data::lawyer),
				Codec.STRING.optionalFieldOf("rite", "").forGetter(Data::rite),
				Codec.INT.optionalFieldOf("defence", 0).forGetter(Data::defence),
				Codec.INT.optionalFieldOf("points", -2).forGetter(Data::points),
				Codec.BOOL.optionalFieldOf("appeal", false).forGetter(Data::appeal)
		).apply(i, Data::new));

		Fase fase() {
			return Fase.values()[Math.min(step, Fase.values().length - 1)];
		}

		Data next() {
			return new Data(start, step + 1, severity, witnesses, priors, lawyer, rite, defence, points, appeal);
		}

		Data to(Fase f) {
			return new Data(start, f.ordinal(), severity, witnesses, priors, lawyer, rite, defence, points, appeal);
		}

		Data rite(String r) {
			return new Data(start, step, severity, witnesses, priors, lawyer, r, defence, points, appeal);
		}

		Data defended() {
			return new Data(start, step, severity, witnesses, priors, lawyer, rite, defence + 1, points, appeal);
		}

		Data judged(int p) {
			return new Data(start, step, severity, witnesses, priors, lawyer, rite, defence, p, appeal);
		}

		/** The hearing is put off: everything that comes after it too. */
		Data rinvia(int days) {
			return new Data(start + days, step, severity, witnesses, priors, lawyer, rite, defence, points, appeal);
		}

		Data appealed() {
			return new Data(start, step, severity, witnesses, priors, lawyer, rite, defence, points, true);
		}
	}

	/** How many days a hearing is put off, and the reasons there are for it (trapani_mafia.processo.rinvio.*). */
	static final int GIORNI_RINVIO = 2, MOTIVI_RINVIO = 5;

	/** Why a hearing of the trial is put off, one time in five: a number of the reasons, or -1 when it is held. Always the same for the same trial. Pure. */
	static int rinviata(long start, Fase f) {
		if (f != Fase.DIBATTIMENTO_1 && f != Fase.DIBATTIMENTO_2) {
			return -1;
		}
		long h = it.trapanimafia.world.gen.CityHash.mix(start * 0x9E3779B97F4A7C15L ^ f.ordinal() * 7_919L);
		return Math.floorMod(h, 5L) == 0 ? (int) Math.floorMod(h >>> 9, (long) MOTIVI_RINVIO) : -1;
	}

	/** The day a step falls on: its day from the arrest, moved on past the days of the whole town and the afternoon of the Misteri. */
	static long when(long start, Fase f) {
		long day = start + f.day;
		while (CityCalendar.solemn(day) || CityCalendar.cycleDay(day) == CityCalendar.MISTERI_DAY) {
			day++;
		}
		return day;
	}

	/**
	 * The points of the sentence of the first degree, -1 for an acquittal: the full trial weighs the evidence and the defence; the abbreviated rite takes a third off
	 * a conviction; the plea bargain is a conviction with a third off, agreed.
	 */
	static int judge(Data d, long seed) {
		Court.Case c = new Court.Case(d.severity(), d.witnesses(), d.priors(), d.lawyer());
		double acquittal = Math.clamp(Court.acquittalChance(c) + 0.05 * d.defence(), 0.05, 0.9);
		SplittableRandom r = new SplittableRandom(seed);
		if (!d.rite().equals("patteggiamento") && r.nextDouble() < acquittal) {
			return -1;
		}
		double factor = d.rite().equals("ordinario") ? 1.0 : 2.0 / 3.0;
		if (d.priors() > 0) {
			factor *= 1.25;
		}
		return Math.max(1, (int) Math.round(Math.clamp(d.severity(), 1, 15) * factor));
	}

	/** The Court of Appeal: with a lawyer a third of the time a step less, now and then an acquittal; else the same. */
	static int appeal(Data d, long seed) {
		SplittableRandom r = new SplittableRandom(seed ^ 0xA99E11L);
		double roll = r.nextDouble();
		if (d.points() > 0 && roll < (d.lawyer() ? 0.08 : 0.03)) {
			return -1;
		}
		return d.points() > 1 && roll < (d.lawyer() ? 0.4 : 0.15) ? d.points() - 1 : d.points();
	}

	static void register() {
		it.trapanimafia.phone.Agenda.register(Processo::agenda);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 59) {
				tick(server);
			}
		});
	}

	static Data data(ServerPlayer p) {
		return p.getAttached(JusticeFeature.PROCESSO);
	}

	private static void save(ServerPlayer p, Data d) {
		if (d == null) {
			p.removeAttached(JusticeFeature.PROCESSO);
		} else {
			p.setAttached(JusticeFeature.PROCESSO, d);
		}
	}

	/** The arrest is validated: the charges go to the long trial, and the defendant goes home. */
	static void start(ServerPlayer p, JusticeData charges, boolean lawyer) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Data d = new Data(day, 0, charges.pendingSeverity(), charges.pendingWitnesses(), charges.convictions(), lawyer, "", 0, -2, false);
		JusticeFeature.save(p, charges.resolvePending(Offence.IN_TRIAL, "processo"));
		save(p, d);
		JusticeService.setHeat(p, 0);
		tell(p, "convalida", when(day, Fase.RIESAME) - day);
	}

	/** For the diary of the phone: the next step of the trial, at nine at the Palace of Justice when one has to be there. */
	static void agenda(ServerPlayer p, long from, long to, java.util.function.Consumer<it.trapanimafia.phone.Agenda.Impegno> out) {
		Data d = data(p);
		if (d == null) {
			return;
		}
		Fase f = d.fase();
		boolean there = f == Fase.GUP || f == Fase.DIBATTIMENTO_1 || f == Fase.DIBATTIMENTO_2 || f == Fase.SENTENZA;
		out.accept(new it.trapanimafia.phone.Agenda.Impegno(when(d.start(), f), there ? HEARING_FROM : -1, there ? it.trapanimafia.phone.Agenda.Tipo.IMPEGNO : it.trapanimafia.phone.Agenda.Tipo.SCADENZA,
				Component.translatable("trapani_mafia.agenda.udienza", Component.translatable("trapani_mafia.processo.fase." + f.name().toLowerCase(java.util.Locale.ROOT)))));
	}

	private static void tell(ServerPlayer p, String what, Object... args) {
		PhoneService.notify(p, Component.translatable("trapani_mafia.processo.tribunale"), "tribunale", Component.translatable("trapani_mafia.processo." + what, args));
	}

	private static Poi court(ServerPlayer p) {
		return Places.nearest(PoiKind.COURTHOUSE, p.getX(), p.getZ());
	}

	/** Every five seconds: the steps that fall due, the hearings for who is at the Palace of Justice. */
	private static void tick(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Data d = data(p);
			if (d == null || JusticeService.inProcedure(p)) {
				continue;
			}
			long day = CityCalendar.day(p.level().getOverworldClockTime());
			double hour = CityCalendar.hour(p.level().getOverworldClockTime());
			Fase f = d.fase();
			if (f == Fase.CONVALIDA) {
				save(p, d.next());
				continue;
			}
			long due = when(d.start(), f);
			if (day < due) {
				continue;
			}
			switch (f) {
				case RIESAME -> {
					tell(p, d.lawyer() ? "riesame_accolto" : "riesame_respinto");
					save(p, d.next());
				}
				case AVVISO -> {
					// the notice of the end of the investigation: the lawyer files a brief, who has none is heard if they ask
					tell(p, d.lawyer() ? "avviso_memoria" : "avviso", when(d.start(), Fase.GUP) - day);
					// and the paper by hand, from the court clerk (phase 16)
					Notifica.send(p, "avviso_415bis", when(d.start(), Fase.GUP) - day);
					save(p, (d.lawyer() ? d.defended() : d).next());
				}
				case GUP, DIBATTIMENTO_1, DIBATTIMENTO_2 -> hearing(p, d, f, day, hour);
				case SENTENZA -> {
					int points = judge(d, d.start() * 31 + p.getUUID().getLeastSignificantBits());
					Data judged = d.judged(points).to(Fase.SENTENZA).next();
					save(p, judged);
					tell(p, points < 0 ? "sentenza_assolto" : "sentenza_condanna", points);
					if (points < 0) {
						definitive(p, judged);
					} else {
						offerAppeal(p, judged);
					}
				}
				case APPELLO -> {
					if (!d.appeal()) {
						definitive(p, d);
					} else {
						int points = appeal(d, d.start() * 17 + p.getUUID().getMostSignificantBits());
						Data after = d.judged(points).next();
						save(p, after);
						tell(p, points < 0 ? "appello_assolto" : points < d.points() ? "appello_ridotta" : "appello_confermata", points);
						if (points < 0) {
							definitive(p, after);
						}
					}
				}
				case CASSAZIONE -> {
					tell(p, "cassazione");
					definitive(p, d);
				}
				default -> {
				}
			}
		}
	}

	/** A hearing: the defendant is called on the phone in the morning; who is at the Palace of Justice in the hours of the hearing takes part. */
	private static void hearing(ServerPlayer p, Data d, Fase f, long day, double hour) {
		if (hour >= HEARING_TO) {
			// the hearing is over: who did not come was tried in absentia
			Data next = f == Fase.GUP && d.rite().isEmpty() ? d.rite("ordinario") : d;
			tell(p, f == Fase.GUP ? "gup_assente" : "dibattimento_assente");
			save(p, next.next());
			return;
		}
		Poi court = court(p);
		if (court == null) {
			return;
		}
		int why = hour >= 7 && hour < HEARING_FROM ? rinviata(d.start(), f) : -1;
		if (why >= 0) {
			tell(p, "rinvio_udienza", Component.translatable("trapani_mafia.processo.rinvio." + why), GIORNI_RINVIO);
			save(p, d.rinvia(GIORNI_RINVIO));
			return;
		}
		if (hour < HEARING_FROM) {
			if (hour >= 7 && hour < 7.1) {
				tell(p, f == Fase.GUP ? "gup_oggi" : "dibattimento_oggi", Places.name(court));
			}
			return;
		}
		if (Math.hypot(court.blockX() - p.getX(), court.blockZ() - p.getZ()) > 28) {
			return;
		}
		List<Component> lines = new ArrayList<>();
		List<JusticePayloads.Opt> opts = new ArrayList<>();
		if (f == Fase.GUP) {
			lines.add(Component.translatable("trapani_mafia.processo.gup.testo"));
			opts.add(new JusticePayloads.Opt("abbreviato", Component.translatable("trapani_mafia.processo.gup.abbreviato")));
			opts.add(new JusticePayloads.Opt("patteggiamento", Component.translatable("trapani_mafia.processo.gup.patteggiamento")));
			opts.add(new JusticePayloads.Opt("ordinario", Component.translatable("trapani_mafia.processo.gup.ordinario")));
		} else {
			lines.add(Component.translatable(f == Fase.DIBATTIMENTO_1 ? "trapani_mafia.processo.dib.testimoni" : "trapani_mafia.processo.dib.difesa"));
			opts.add(new JusticePayloads.Opt("presente", Component.translatable("trapani_mafia.processo.dib.presente")));
		}
		ServerPlayNetworking.send(p, new JusticePayloads.View("proc_" + f.name().toLowerCase(java.util.Locale.ROOT),
				Component.translatable("trapani_mafia.processo.titolo." + f.name().toLowerCase(java.util.Locale.ROOT)), lines, opts, false));
	}

	/** What the defendant chooses at a hearing. */
	static void choose(ServerPlayer p, String stage, String option) {
		Data d = data(p);
		if (d == null) {
			return;
		}
		Fase f = d.fase();
		if (!stage.equals("proc_" + f.name().toLowerCase(java.util.Locale.ROOT))) {
			if (stage.equals("proc_appello") && d.points() > 0 && f == Fase.APPELLO) {
				save(p, option.equals("appello") ? d.appealed() : d);
				ServerPlayNetworking.send(p, JusticePayloads.View.closing());
				if (!option.equals("appello")) {
					definitive(p, d);
				}
			}
			return;
		}
		switch (f) {
			case GUP -> {
				String rite = option.equals("abbreviato") || option.equals("patteggiamento") ? option : "ordinario";
				Data chosen = d.rite(rite);
				if (!rite.equals("ordinario")) {
					// the special rites end at the preliminary hearing: the judge decides today
					int points = judge(chosen, chosen.start() * 31 + p.getUUID().getLeastSignificantBits());
					Data judged = chosen.judged(points).to(Fase.APPELLO);
					save(p, judged);
					tell(p, points < 0 ? "sentenza_assolto" : "sentenza_condanna", points);
					ServerPlayNetworking.send(p, JusticePayloads.View.closing());
					if (points < 0 || rite.equals("patteggiamento")) {
						definitive(p, judged); // the plea bargain is not appealed
					} else {
						offerAppeal(p, judged);
					}
					return;
				}
				save(p, chosen.next());
				tell(p, "rinvio", when(d.start(), Fase.DIBATTIMENTO_1) - CityCalendar.day(p.level().getOverworldClockTime()));
			}
			case DIBATTIMENTO_1, DIBATTIMENTO_2 -> {
				save(p, d.defended().next());
				p.sendSystemMessage(Component.translatable("trapani_mafia.processo.dib.ascoltato").withStyle(ChatFormatting.GRAY));
			}
			default -> {
			}
		}
		ServerPlayNetworking.send(p, JusticePayloads.View.closing());
	}

	private static void offerAppeal(ServerPlayer p, Data d) {
		List<JusticePayloads.Opt> opts = List.of(new JusticePayloads.Opt("appello", Component.translatable("trapani_mafia.processo.appello.si")),
				new JusticePayloads.Opt("accetto", Component.translatable("trapani_mafia.processo.appello.no")));
		ServerPlayNetworking.send(p, new JusticePayloads.View("proc_appello", Component.translatable("trapani_mafia.processo.titolo.appello"),
				List.of(Component.translatable("trapani_mafia.processo.appello.testo", d.points())), opts, false));
	}

	/** The sentence is final: served as the quick ones are, at the Palace of Justice. */
	private static void definitive(ServerPlayer p, Data d) {
		save(p, null);
		JusticeFeature.save(p, JusticeFeature.data(p).reopenTrial());
		// the points are those of the judges: the penalty that goes with them, without a further reduction
		Court.Verdict v = d.points() < 0 ? Court.Verdict.ACQUITTAL : penalty(d.points(), d.lawyer(), TrapaniConfigs.of());
		if (d.points() > 0) {
			damages(p, d);
			Sorveglianza.impose(p, CityCalendar.day(p.level().getOverworldClockTime()));
		}
		JusticeService.sentence(p, v, Component.translatable(assise(d) ? "trapani_mafia.processo.assise" : "trapani_mafia.processo.collegio"));
	}

	/** The damages to the civil parties (the Comune, the anti-racket association, the victims): as much as the defendant can pay, up to the points of the penalty. */
	static long damages(Data d) {
		return Math.max(0, d.points()) * 2_000L;
	}

	private static void damages(ServerPlayer p, Data d) {
		long owed = damages(d), paid = Math.min(owed, Math.max(0, it.trapanimafia.economy.EconomyService.wallet(p).total()));
		if (paid > 0 && it.trapanimafia.economy.EconomyService.pay(p, paid, "trapani_mafia.ledger.risarcimento", "trapani_mafia.controparte.parti_civili")) {
			long day = CityCalendar.day(p.level().getOverworldClockTime());
			long restarted = it.trapanimafia.core.Risarcimenti.paid.applyAsLong(paid, day);
			tell(p, restarted > 0 ? "risarcimento_bene" : "risarcimento", it.trapanimafia.economy.Money.format(paid), it.trapanimafia.core.Risarcimenti.lastBuilding);
		}
	}

	/** The most serious charges go before the Corte d'Assise, with six popular judges drawn from the adults of the town. */
	static boolean assise(Data d) {
		return d.severity() >= 10;
	}

	/** The penalty that goes with the points of a final sentence, as the court gives it. */
	static Court.Verdict penalty(int points, boolean lawyer, TrapaniConfigs config) {
		if (points <= 2) {
			return new Court.Verdict(true, Court.Penalty.FINE, points, points * config.finePerPoint(), 0, 0);
		}
		if (points <= 4) {
			return new Court.Verdict(true, Court.Penalty.COMMUNITY_SERVICE, points, 0, 30 * points, 0);
		}
		if (points <= (lawyer ? 8 : 7)) {
			return new Court.Verdict(true, Court.Penalty.SUSPENDED, points, 0, 0, 0);
		}
		return new Court.Verdict(true, Court.Penalty.DETENTION, points, 0, points * config.detentionPerPoint(), points * 3L * config.finePerPoint());
	}

	/** The figures of the justice of the server's configuration. */
	record TrapaniConfigs(long finePerPoint, int detentionPerPoint) {
		static TrapaniConfigs of() {
			var cfg = it.trapanimafia.core.TrapaniConfig.get().justice;
			return new TrapaniConfigs(cfg.fineCentsPerPoint, cfg.detentionSecondsPerPoint);
		}
	}
}
