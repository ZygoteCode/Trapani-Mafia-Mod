package it.trapanimafia.justice;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.net.JusticePayloads;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server side of public order: crimes and witnesses, wanted level, chase, arrest, the procedure at the police
 * station and in court, penalties. Everything runs on the server thread; the client only shows the steps and
 * sends the chosen option, which is validated against the options offered.
 */
public final class JusticeService {
	private static final Map<UUID, Session> SESSIONS = new HashMap<>();
	private static final Map<String, Long> RECENT = new HashMap<>();

	private JusticeService() {
	}

	/** State of an open procedure (police station, hearing, sentence). */
	static final class Session {
		String stage = "fermo";
		final List<String> options = new ArrayList<>();
		String station = "";
		Component officer = Component.empty();
		String lawyerId = "";
		String lawyerName = "";
		Component judge = Component.empty();
		Component prosecutor = Component.empty();
		String courthouse = "";
		String note = "";
		boolean surrendered;
		Court.Verdict verdict;
		Court.Plea plea;
	}

	// ------------------------------------------------------------------ wanted level

	public static int heat(ServerPlayer p) {
		return FactionsFeature.profile(p).heat();
	}

	static void setHeat(ServerPlayer p, int heat) {
		Profile profile = FactionsFeature.profile(p);
		int h = Math.clamp(heat, 0, 5);
		if (profile.heat() != h) {
			FactionsFeature.setProfile(p, profile.withHeat(h));
			if (h > 0 && profile.heat() == 0 && p.level() instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL) {
				centrali(p, city);
			}
		}
	}

	/** The stations somebody who is wanted may be taken to are asked for in advance: at the arrest nobody waits for them (phase 33). */
	private static void centrali(ServerPlayer p, ServerLevel city) {
		for (Profession corps : new Profession[] {Profession.POLIZIOTTO, Profession.CARABINIERE}) {
			Poi station = Places.custodia(p.getX(), p.getZ(), corps);
			if (station != null) {
				it.trapanimafia.world.Arrivo.prepara(city, station.blockX(), station.blockZ());
			}
		}
	}

	public static boolean inProcedure(ServerPlayer p) {
		return SESSIONS.containsKey(p.getUUID());
	}

	static Component stars(int heat) {
		return Component.literal("★".repeat(Math.max(0, heat)) + "☆".repeat(Math.max(0, 5 - heat)));
	}

	// ------------------------------------------------------------------ crimes and witnesses

	/** Somebody has been hurt by a player: who takes care of them, and what is written of it (phase 27 [OS-46]). Set by the health service. */
	public interface Refertato {
		void vittima(ServerPlayer by, String kind, UUID victim);
	}

	public static volatile Refertato refertato = (by, kind, victim) -> {
	};

	/** A crime in Trapani: citizens and officers who saw it may report it. */
	public static void onCrime(ServerPlayer p, String kind, int severity, BlockPos where, UUID victim) {
		TrapaniConfig.Justice cfg = TrapaniConfig.get().justice;
		if (!cfg.enabled || p.level().dimension() != TrapaniWorld.LEVEL || JusticeFeature.data(p).detained() || inProcedure(p)) {
			return;
		}
		long now = p.level().getGameTime();
		String key = p.getUUID() + "|" + kind + "|" + victim;
		Long last = RECENT.get(key);
		if (last != null && now - last < 200) {
			return; // the same incident (several hits in a row)
		}
		RECENT.put(key, now);
		if (victim != null) {
			refertato.vittima(p, kind, victim);
		}
		RECENT.values().removeIf(t -> now - t > 2400);
		int officers = 0, civilians = 0;
		double r2 = (double) cfg.witnessRadius * cfg.witnessRadius;
		RandomSource rng = p.getRandom();
		for (CittadinoEntity e : ResidentsFeature.director().activeEntities()) {
			Resident r = e.resident();
			if (r == null || !r.alive || e.distanceToSqr(p) > r2 || !e.hasLineOfSight(p)) {
				continue;
			}
			if (r.profession().lawEnforcement()) {
				officers++;
			} else if (r.id().equals(victim) ? reportsAsVictim(r, p, rng) : reportsAsWitness(r, p, rng)) {
				civilians++;
			}
		}
		if (officers > 0) {
			report(p, kind, severity, officers + civilians, true);
		} else if (civilians > 0) {
			int witnesses = civilians;
			UUID id = p.getUUID();
			TrapaniScheduler.later(100 + rng.nextInt(200), server -> {
				ServerPlayer q = server.getPlayerList().getPlayer(id);
				if (q != null && !JusticeFeature.data(q).detained() && !inProcedure(q)) {
					report(q, kind, severity, witnesses, false);
				}
			});
		}
	}

	/** Members of the organisations never call the police; fear, friendship and opportunism make others hesitate. */
	static boolean reportsAsWitness(Resident r, ServerPlayer p, RandomSource rng) {
		if (!r.faction.isEmpty()) {
			return false;
		}
		double chance = 0.6;
		List<String> traits = r.identity().traits();
		if (traits.contains("ONESTO")) {
			chance += 0.25;
		}
		if (traits.contains("PETTEGOLO")) {
			chance += 0.1;
		}
		if (traits.contains("PAUROSO")) {
			chance -= 0.3;
		}
		if (traits.contains("OPPORTUNISTA")) {
			chance -= 0.2;
		}
		if (traits.contains("DIFFIDENTE")) {
			chance -= 0.1;
		}
		Resident.Relation rel = r.relationOrNull(p.getUUID());
		if (rel != null && rel.affinity >= 40) {
			chance -= 0.4;
		}
		return rng.nextDouble() < Math.clamp(chance, 0.05, 0.95);
	}

	static boolean reportsAsVictim(Resident r, ServerPlayer p, RandomSource rng) {
		if (!r.faction.isEmpty()) {
			return false;
		}
		Resident.Relation rel = r.relationOrNull(p.getUUID());
		double chance = rel != null && rel.affinity >= 60 ? 0.3 : 0.9;
		return rng.nextDouble() < chance;
	}

	/** More evidence against who has been arrested: what was found on them. */
	public static void prove(ServerPlayer p, int more) {
		JusticeFeature.save(p, JusticeFeature.data(p).withEvidence(more));
	}

	/** A charge without an arrest (phase 29 [AR-28]): it is written in the record and nobody looks for anybody; a judge decides on paper ({@link #decreto}), or with everything else when there is a trial first. @return its number in the record */
	public static int denuncia(ServerPlayer p, String kind, int severity, int witnesses) {
		JusticeData d = JusticeFeature.data(p);
		JusticeFeature.save(p, d.add(kind, Math.clamp(severity, 1, 5), Math.max(1, witnesses), RoutinePlanner.day(p.level().getServer().overworld().getOverworldClockTime())));
		Programma.onReport(p);
		return d.nextId();
	}

	/** Decided on paper: a fine and a conviction. @return whether the charge was still open; if not there is nothing to pay */
	public static boolean decreto(ServerPlayer p, int number, long cents) {
		JusticeData d = JusticeFeature.data(p);
		if (d.record().stream().noneMatch(o -> o.id() == number && Offence.REPORTED.equals(o.status()))) {
			return false;
		}
		JusticeFeature.save(p, d.with(number, Offence.CONVICTED, "multa:" + cents).withConviction());
		return true;
	}

	/** Records the offence and raises the wanted level. */
	public static void report(ServerPlayer p, String kind, int severity, int witnesses, boolean byOfficer) {
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		JusticeFeature.save(p, JusticeFeature.data(p).add(kind, Math.clamp(severity, 1, 5), Math.max(1, witnesses), day));
		// who collaborates and commits something new has lied to the prosecutors
		Programma.onReport(p);
		int next = Math.min(5, Math.max(heat(p) + 1, severity));
		setHeat(p, next);
		Pursuit.markSeen(p);
		p.sendSystemMessage(Component.translatable(byOfficer ? "trapani_mafia.justice.seen_by_police" : "trapani_mafia.justice.reported",
				Component.translatable(CrimeKind.keyOf(kind))).withStyle(ChatFormatting.RED));
		p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.wanted", stars(next)).withStyle(ChatFormatting.RED));
	}

	/** Whoever has something to say before somebody is stopped (phase 29 [AR-33]): the officer is in front of the player. */
	public interface Fermo {
		/** @return whether the officer waits, or whether this has been seen to: then nobody is arrested now */
		boolean ferma(ServerPlayer p, Resident officer);
	}

	public static final List<Fermo> FERMI = new java.util.concurrent.CopyOnWriteArrayList<>();

	// ------------------------------------------------------------------ every second

	static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		TrapaniConfig.Justice cfg = TrapaniConfig.get().justice;
		for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
			if (JusticeFeature.data(p).detained()) {
				Custody.tick(p);
				continue;
			}
			if (!cfg.enabled || city == null || inProcedure(p) || p.level() != city) {
				continue;
			}
			int heat = heat(p);
			if (heat <= 0) {
				continue;
			}
			if (city.getGameTime() % 100 < 20) {
				centrali(p, city);
			}
			Resident officer = Pursuit.tick(city, p, heat);
			if (officer != null && FERMI.stream().anyMatch(f -> f.ferma(p, officer))) {
				continue; // they are still talking
			}
			if (officer != null) {
				arrest(p, title(officer), false, officer.profession());
				continue;
			}
			if (city.getGameTime() - Pursuit.lastSeen(p) > cfg.heatDecaySeconds * 20L) {
				int next = heat - 1;
				setHeat(p, next);
				Pursuit.markSeen(p);
				if (next == 0) {
					Pursuit.release(p);
					p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.lost_track").withStyle(ChatFormatting.GREEN));
				} else {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.wanted", stars(next)).withStyle(ChatFormatting.GOLD));
				}
			}
		}
	}

	// ------------------------------------------------------------------ arrest

	/** Takes the player to the nearest police station and opens the procedure. */
	public static void arrest(ServerPlayer p, Component officerName, boolean surrendered) {
		arrest(p, officerName, surrendered, Profession.POLIZIOTTO);
	}

	/** @param corps of whom the one who makes the arrest is: one is taken to their station */
	public static void arrest(ServerPlayer p, Component officerName, boolean surrendered, Profession corps) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		if (city == null || inProcedure(p) || JusticeFeature.data(p).detained()) {
			return;
		}
		Pursuit.release(p);
		setHeat(p, 0);
		JusticeData d = JusticeFeature.data(p).charge();
		JusticeFeature.save(p, d);
		TrapaniEvents.PLAYER_ARRESTED.invoker().onArrested(p);
		Session s = new Session();
		s.officer = officerName;
		s.surrendered = surrendered;
		Poi station = Places.custodia(p.getX(), p.getZ(), corps);
		if (station != null) {
			s.station = Places.name(station);
			BlockPos at = Places.arrival(city, station.blockX(), station.blockZ());
			p.teleportTo(city, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), p.getYRot(), 0f, true);
		}
		Poi court = Places.nearest(PoiKind.COURTHOUSE, p.getX(), p.getZ()), prison = Places.nearest(PoiKind.PRISON, 0, 0);
		for (Poi next : new Poi[] {court, prison}) { // where one may have to go next
			if (next != null) {
				it.trapanimafia.world.Arrivo.prepara(city, next.blockX(), next.blockZ());
				Traduzione.prepara(city, next.blockX(), next.blockZ());
			}
		}
		if (d.pending().isEmpty()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.justice.nothing_to_charge").withStyle(ChatFormatting.GRAY));
			return;
		}
		SESSIONS.put(p.getUUID(), s);
		p.sendSystemMessage(Component.translatable("trapani_mafia.justice.arrested", officerName).withStyle(ChatFormatting.RED));
		sendStation(p, s);
	}

	/** After a reconnection with charges still open, the procedure starts again at the police station. */
	static void resume(ServerPlayer p) {
		JusticeData d = JusticeFeature.data(p);
		if (!d.detained() && !inProcedure(p) && d.pending().stream().anyMatch(o -> Offence.CHARGED.equals(o.status()))) {
			arrest(p, Component.translatable("trapani_mafia.justice.officer.duty"), false);
		}
	}

	static void forget(ServerPlayer p) {
		SESSIONS.remove(p.getUUID());
		Pursuit.forget(p.getUUID());
	}

	// ------------------------------------------------------------------ procedure

	static void choose(ServerPlayer p, String stage, String option) {
		if (stage.startsWith("proc_")) {
			Processo.choose(p, stage, option);
			return;
		}
		Session s = SESSIONS.get(p.getUUID());
		if (s == null || !s.stage.equals(stage) || !s.options.contains(option)) {
			return;
		}
		switch (stage + ":" + option) {
			case "fermo:avvocato" -> {
				hireLawyer(p, s);
				sendStation(p, s);
			}
			case "fermo:oblazione" -> settle(p, s);
			case "fermo:processo" -> {
				// the crimes of the organisations go to the long trial: the arrest is validated and the defendant goes home to wait for it
				if (organised(JusticeFeature.data(p))) {
					Processo.start(p, JusticeFeature.data(p), !s.lawyerId.isEmpty());
					close(p);
				} else {
					startHearing(p, s);
				}
			}
			case "udienza:ammetto" -> decide(p, s, Court.Plea.GUILTY);
			case "udienza:innocente" -> decide(p, s, Court.Plea.NOT_GUILTY);
			case "udienza:collaboro" -> decide(p, s, Court.Plea.COLLABORATE);
			case "sentenza:esci" -> closeCase(p, s);
			case "sentenza:paga" -> payFine(p, s);
			case "sentenza:lavori" -> communityService(p, s);
			case "sentenza:sconta" -> detention(p, s);
			case "sentenza:cauzione" -> bail(p, s);
			default -> {
			}
		}
	}

	private static void hireLawyer(ServerPlayer p, Session s) {
		long fee = TrapaniConfig.get().justice.lawyerFeeCents;
		Resident lawyer = pick(Profession.AVVOCATO, p, null);
		if (lawyer == null) {
			s.note = "trapani_mafia.justice.no_lawyer";
			return;
		}
		if (!EconomyService.pay(p, fee, "trapani_mafia.ledger.lawyer", lawyer.fullName())) {
			s.note = "trapani_mafia.justice.no_money";
			return;
		}
		s.lawyerId = lawyer.id().toString();
		s.lawyerName = lawyer.fullName();
		s.note = "";
		PhoneService.addContact(p, s.lawyerId, s.lawyerName, Profession.AVVOCATO.key());
		PhoneService.notify(p, Component.translatable("trapani_mafia.justice.lawyer_sender", s.lawyerName), s.lawyerId,
				Component.translatable("trapani_mafia.justice.lawyer_message"));
	}

	private static void settle(ServerPlayer p, Session s) {
		JusticeData d = JusticeFeature.data(p);
		long amount = effectiveSeverity(d, s) * TrapaniConfig.get().justice.fineCentsPerPoint;
		if (!EconomyService.pay(p, amount, "trapani_mafia.ledger.settlement", s.station)) {
			s.note = "trapani_mafia.justice.no_money";
			sendStation(p, s);
			return;
		}
		JusticeFeature.save(p, d.resolvePending(Offence.SETTLED, "oblazione:" + amount));
		p.sendSystemMessage(Component.translatable("trapani_mafia.justice.settled_pace", Money.format(amount), Places.pace(p.getX(), p.getZ())).withStyle(ChatFormatting.GREEN));
		close(p);
	}

	private static void startHearing(ServerPlayer p, Session s) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		Resident judge = pick(Profession.MAGISTRATO, p, null);
		Resident prosecutor = pick(Profession.MAGISTRATO, p, judge);
		s.judge = judge == null ? Component.translatable("trapani_mafia.justice.court") : title(judge);
		s.prosecutor = prosecutor == null ? Component.translatable("trapani_mafia.justice.prosecutor_office") : title(prosecutor);
		Poi court = Places.nearest(PoiKind.COURTHOUSE, p.getX(), p.getZ());
		if (court != null && city != null) {
			// the name of the place and the street of the Tribunale, as the summons writes them: «Palazzo di Giustizia, Via XXX Gennaio»
			s.courthouse = court.osmRef() == 713765710L ? Sedi.address(Places.name(court), Sedi.of("tribunale")) : Places.name(court);
			BlockPos at = Places.arrival(city, court.blockX(), court.blockZ());
			p.teleportTo(city, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), p.getYRot(), 0f, true);
		}
		s.stage = "udienza";
		s.note = "";
		sendHearing(p, s);
	}

	private static void decide(ServerPlayer p, Session s, Court.Plea plea) {
		JusticeData d = JusticeFeature.data(p);
		TrapaniConfig.Justice cfg = TrapaniConfig.get().justice;
		Court.Case c = new Court.Case(effectiveSeverity(d, s), d.pendingWitnesses(), d.convictions(), !s.lawyerId.isEmpty());
		long seed = p.getUUID().getLeastSignificantBits() ^ (d.nextId() * 0x9E3779B97F4A7C15L) ^ p.level().getGameTime();
		s.plea = plea;
		s.verdict = Court.decide(c, plea, seed, cfg.fineCentsPerPoint, cfg.detentionSecondsPerPoint);
		if (plea == Court.Plea.COLLABORATE) {
			collaborate(p);
		}
		s.stage = "sentenza";
		s.note = "";
		sendSentence(p, s);
	}

	/** A member of an organisation collaborates with justice: expelled, protected, threatened. */
	private static void collaborate(ServerPlayer p) {
		Profile profile = FactionsFeature.profile(p);
		Faction f = profile.factionEnum();
		Profile next = profile.withFaction("", 0).withReputation(Profile.JUSTICE, 30).withFlag("collaboratore_giustizia");
		if (f != null) {
			next = next.withReputation(f.id(), -60);
		}
		FactionsFeature.setProfile(p, next);
		PhoneService.detta(p, PhoneService.inLanguageOf(p, Component.translatable("trapani_mafia.justice.unknown_number")), "anonimo", "trapani_mafia.detta.parra_assai");
		PhoneService.notify(p, Component.translatable("trapani_mafia.justice.prosecutor_office"), "procura",
				Component.translatable("trapani_mafia.justice.protection_message"));
		// the programme and its rules: the record within three days, far from the old streets, nothing more
		Programma.start(p, f, RoutinePlanner.day(p.level().getOverworldClockTime()));
	}

	private static void payFine(ServerPlayer p, Session s) {
		long amount = s.verdict.fineCents();
		if (!EconomyService.pay(p, amount, "trapani_mafia.ledger.fine", Component.translatable("trapani_mafia.justice.court").getString())) {
			s.note = "trapani_mafia.justice.fine_converted";
			communityService(p, s);
			return;
		}
		convict(p, s, "multa:" + amount);
		p.sendSystemMessage(Component.translatable("trapani_mafia.justice.fine_paid", Money.format(amount)).withStyle(ChatFormatting.GOLD));
		close(p);
	}

	private static void communityService(ServerPlayer p, Session s) {
		int seconds = s.verdict.seconds() > 0 ? s.verdict.seconds() : 30 * Math.max(1, s.verdict.points());
		int[] place = serviceSite(p);
		String placeName = place == null ? "" : CityRepositoryNames.areaName(place[2]);
		convict(p, s, "lavori:" + seconds);
		if (place != null) {
			// a key of the mod as argument: the client shows it in its own language (Mission#argComponents)
			Mission m = new Mission(MissionsFeature.newId(p), "lavori_utilita", List.of(placeName.isEmpty()
					? "trapani_mafia.justice.service_site" : placeName, Integer.toString(seconds), "0"),
					0, place[0], place[1], "", "", 0, MissionsFeature.day(p) + 2, "");
			MissionsFeature.add(p, m);
		}
		close(p);
	}

	private static void detention(ServerPlayer p, Session s) {
		convict(p, s, "detenzione:" + s.verdict.seconds());
		close(p);
		Custody.detain(p, s.verdict.seconds());
	}

	private static void bail(ServerPlayer p, Session s) {
		long amount = s.verdict.bailCents();
		if (!EconomyService.pay(p, amount, "trapani_mafia.ledger.bail", Component.translatable("trapani_mafia.justice.court").getString())) {
			s.note = "trapani_mafia.justice.no_money";
			sendSentence(p, s);
			return;
		}
		convict(p, s, "cauzione:" + amount);
		Poi station = Places.nearest(PoiKind.POLICE, p.getX(), p.getZ());
		if (station != null) {
			String name = Places.name(station);
			MissionsFeature.add(p, new Mission(MissionsFeature.newId(p), "obbligo_firma",
					List.of(name.isEmpty() ? "trapani_mafia.justice.station.default" : name),
					0, station.blockX(), station.blockZ(), "", "", 0, MissionsFeature.day(p) + 1, ""));
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.justice.bail_paid", Money.format(amount)).withStyle(ChatFormatting.GOLD));
		close(p);
	}

	/** The final sentence of the long trial (phase 13): the same reading and the same ways of serving as a quick trial. */
	static void sentence(ServerPlayer p, Court.Verdict verdict, Component judge) {
		Session s = new Session();
		s.verdict = verdict;
		s.judge = judge;
		s.stage = "sentenza";
		SESSIONS.put(p.getUUID(), s);
		sendSentence(p, s);
	}

	/** Whether the charges of an arrest go to the long trial: those of the organisations, the envelope and the bribe. */
	static boolean organised(JusticeData d) {
		return d.pending().stream().anyMatch(o -> o.kind().equals(CrimeKind.ESTORSIONE.id()) || o.kind().equals(CrimeKind.CORRUZIONE.id()));
	}

	private static void closeCase(ServerPlayer p, Session s) {
		if (s.verdict == null || !s.verdict.convicted()) {
			JusticeFeature.save(p, JusticeFeature.data(p).resolvePending(Offence.ACQUITTED, "assolto"));
			p.sendSystemMessage(Component.translatable("trapani_mafia.justice.acquitted_free").withStyle(ChatFormatting.GREEN));
		} else {
			convict(p, s, "sospesa");
			p.sendSystemMessage(Component.translatable("trapani_mafia.justice.suspended_free").withStyle(ChatFormatting.GOLD));
		}
		close(p);
	}

	private static void convict(ServerPlayer p, Session s, String outcome) {
		JusticeFeature.save(p, JusticeFeature.data(p).resolvePending(Offence.CONVICTED, outcome).withConviction());
		int points = s.verdict == null ? 1 : s.verdict.points();
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, -2 * points));
	}

	private static void close(ServerPlayer p) {
		SESSIONS.remove(p.getUUID());
		ServerPlayNetworking.send(p, JusticePayloads.View.closing());
	}

	// ------------------------------------------------------------------ views

	private static void sendStation(ServerPlayer p, Session s) {
		JusticeData d = JusticeFeature.data(p);
		TrapaniConfig.Justice cfg = TrapaniConfig.get().justice;
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("trapani_mafia.justice.station.intro",
				s.station.isEmpty() ? Component.translatable("trapani_mafia.justice.station.default") : Component.literal(s.station), s.officer));
		if (s.surrendered) {
			lines.add(Component.translatable("trapani_mafia.justice.surrendered"));
		}
		addCharges(lines, d);
		lines.add(defence(s));
		if (!s.note.isEmpty()) {
			lines.add(Component.translatable(s.note).withStyle(ChatFormatting.RED));
		}
		List<JusticePayloads.Opt> opts = new ArrayList<>();
		s.options.clear();
		if (s.lawyerId.isEmpty() && pick(Profession.AVVOCATO, p, null) != null) {
			option(s, opts, "avvocato", Component.translatable("trapani_mafia.justice.option.lawyer", Money.format(cfg.lawyerFeeCents)));
		}
		int severity = effectiveSeverity(d, s);
		if (severity <= 2 && d.convictions() == 0) {
			option(s, opts, "oblazione", Component.translatable("trapani_mafia.justice.option.settle", Money.format(severity * cfg.fineCentsPerPoint)));
		}
		option(s, opts, "processo", Component.translatable("trapani_mafia.justice.option.trial"));
		ServerPlayNetworking.send(p, new JusticePayloads.View("fermo", Component.translatable("trapani_mafia.justice.station.title"),
				lines, opts, false));
	}

	private static void sendHearing(ServerPlayer p, Session s) {
		JusticeData d = JusticeFeature.data(p);
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("trapani_mafia.justice.hearing.place",
				s.courthouse.isEmpty() ? Component.translatable("trapani_mafia.justice.court") : Component.literal(s.courthouse)));
		lines.add(Component.translatable("trapani_mafia.justice.hearing.judge", s.judge));
		lines.add(Component.translatable("trapani_mafia.justice.hearing.prosecutor", s.prosecutor));
		lines.add(defence(s));
		addCharges(lines, d);
		lines.add(Component.translatable("trapani_mafia.justice.hearing.question").withStyle(ChatFormatting.ITALIC));
		List<JusticePayloads.Opt> opts = new ArrayList<>();
		s.options.clear();
		option(s, opts, "ammetto", Component.translatable("trapani_mafia.justice.option.guilty"));
		option(s, opts, "innocente", Component.translatable("trapani_mafia.justice.option.not_guilty"));
		if (!FactionsFeature.profile(p).faction().isEmpty()) {
			option(s, opts, "collaboro", Component.translatable("trapani_mafia.justice.option.collaborate"));
		}
		ServerPlayNetworking.send(p, new JusticePayloads.View("udienza", Component.translatable("trapani_mafia.justice.hearing.title"),
				lines, opts, false));
	}

	private static void sendSentence(ServerPlayer p, Session s) {
		Court.Verdict v = s.verdict;
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("trapani_mafia.justice.sentence.reading", s.judge));
		List<JusticePayloads.Opt> opts = new ArrayList<>();
		s.options.clear();
		switch (v.penalty()) {
			case NONE -> {
				lines.add(Component.translatable("trapani_mafia.justice.sentence.acquitted").withStyle(ChatFormatting.GREEN));
				option(s, opts, "esci", Component.translatable("trapani_mafia.justice.option.leave"));
			}
			case FINE -> {
				lines.add(Component.translatable("trapani_mafia.justice.sentence.fine", Money.format(v.fineCents())).withStyle(ChatFormatting.GOLD));
				if (EconomyService.wallet(p).total() >= v.fineCents()) {
					option(s, opts, "paga", Component.translatable("trapani_mafia.justice.option.pay", Money.format(v.fineCents())));
				} else {
					lines.add(Component.translatable("trapani_mafia.justice.sentence.cannot_pay"));
				}
				option(s, opts, "lavori", Component.translatable("trapani_mafia.justice.option.service_instead"));
			}
			case COMMUNITY_SERVICE -> {
				lines.add(Component.translatable("trapani_mafia.justice.sentence.service", v.seconds()).withStyle(ChatFormatting.GOLD));
				option(s, opts, "lavori", Component.translatable("trapani_mafia.justice.option.accept_service"));
			}
			case SUSPENDED -> {
				lines.add(Component.translatable("trapani_mafia.justice.sentence.suspended").withStyle(ChatFormatting.GOLD));
				option(s, opts, "esci", Component.translatable("trapani_mafia.justice.option.leave"));
			}
			case DETENTION -> {
				lines.add(Component.translatable("trapani_mafia.justice.sentence.detention", v.seconds() / 60, v.seconds() % 60)
						.withStyle(ChatFormatting.RED));
				option(s, opts, "sconta", Component.translatable("trapani_mafia.justice.option.serve"));
				if (v.bailCents() > 0) {
					option(s, opts, "cauzione", Component.translatable("trapani_mafia.justice.option.bail", Money.format(v.bailCents())));
				}
			}
		}
		if (s.plea == Court.Plea.COLLABORATE) {
			lines.add(Component.translatable("trapani_mafia.justice.sentence.collaborator").withStyle(ChatFormatting.AQUA));
		}
		if (!s.note.isEmpty()) {
			lines.add(Component.translatable(s.note).withStyle(ChatFormatting.RED));
		}
		ServerPlayNetworking.send(p, new JusticePayloads.View("sentenza", Component.translatable("trapani_mafia.justice.sentence.title"),
				lines, opts, false));
	}

	private static void addCharges(List<Component> lines, JusticeData d) {
		for (Offence o : d.pending()) {
			lines.add(Component.translatable("trapani_mafia.justice.charge", Component.translatable(CrimeKind.keyOf(o.kind())),
					o.severity(), o.witnesses()));
		}
		if (d.convictions() > 0) {
			lines.add(Component.translatable("trapani_mafia.justice.priors", d.convictions()));
		}
	}

	/** Surrendering spontaneously makes the charges weigh one point less. */
	private static int effectiveSeverity(JusticeData d, Session s) {
		return Math.max(1, d.pendingSeverity() - (s.surrendered ? 1 : 0));
	}

	private static Component defence(Session s) {
		return s.lawyerId.isEmpty() ? Component.translatable("trapani_mafia.justice.defence.public")
				: Component.translatable("trapani_mafia.justice.defence.lawyer", s.lawyerName);
	}

	private static void option(Session s, List<JusticePayloads.Opt> opts, String id, Component label) {
		s.options.add(id);
		opts.add(new JusticePayloads.Opt(id, label));
	}

	// ------------------------------------------------------------------ helpers

	/** How an official is named in the procedure: rank and surname for officers, "dott." for magistrates. */
	public static Component title(Resident r) {
		boolean f = r.identity().female();
		return switch (r.profession()) {
			case POLIZIOTTO -> Component.translatable("trapani_mafia.justice.title.police", r.identity().lastName());
			case CARABINIERE -> Component.translatable(f ? "trapani_mafia.justice.title.carabiniera" : "trapani_mafia.justice.title.carabiniere",
					r.identity().lastName());
			case VIGILE, FINANZIERE, GUARDIA_COSTIERA -> Component.translatable("trapani_mafia.justice.title.police", r.identity().lastName());
			case MAGISTRATO -> Component.translatable(f ? "trapani_mafia.justice.title.magistrate_f" : "trapani_mafia.justice.title.magistrate_m",
					r.fullName());
			default -> Component.literal(r.fullName());
		};
	}

	/** A resident with that job, preferring one the player knows; deterministic for the day otherwise. */
	private static Resident pick(Profession job, ServerPlayer p, Resident not) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		List<Resident> all = new ArrayList<>();
		for (Resident r : census.residents()) {
			if (r.alive && r.profession() == job && r != not) {
				Resident.Relation rel = r.relationOrNull(p.getUUID());
				if (rel != null && rel.knowsName) {
					return r;
				}
				all.add(r);
			}
		}
		if (all.isEmpty()) {
			return null;
		}
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		return all.get((int) Math.floorMod(day * 31 + p.getUUID().hashCode(), (long) all.size()));
	}

	/** A public beach or park near the courthouse where community service takes place: {x, z, areaIndex}. */
	private static int[] serviceSite(ServerPlayer p) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		int[] best = null;
		double bestD = Double.MAX_VALUE;
		List<Area> areas = city.data().areas();
		for (int i = 0; i < areas.size(); i++) {
			Area a = areas.get(i);
			if (a.kind() != AreaKind.BEACH && a.kind() != AreaKind.PARK) {
				continue;
			}
			double[] c = a.shape().centroid();
			int x = (int) Math.floor(c[0] / 10.0), z = (int) Math.floor(c[1] / 10.0);
			double d = Math.hypot(x - p.getX(), z - p.getZ());
			if (d < bestD) {
				bestD = d;
				best = new int[]{x, z, i};
			}
		}
		return best;
	}

	/** Names of dataset areas (kept apart so that the service does not depend on dataset internals). */
	static final class CityRepositoryNames {
		private CityRepositoryNames() {
		}

		static String areaName(int index) {
			CityRepository.Loaded city = CityRepository.get();
			if (city == null || index < 0 || index >= city.data().areas().size()) {
				return "";
			}
			String n = city.data().string(city.data().areas().get(index).name());
			return n == null ? "" : n;
		}
	}
}
