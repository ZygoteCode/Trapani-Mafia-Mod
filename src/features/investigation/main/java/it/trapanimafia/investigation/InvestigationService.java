package it.trapanimafia.investigation;

import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.factions.ProvinceWorld;
import it.trapanimafia.factions.ProvincialGroup;
import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Server side of investigations: opening cases, the mission that guides the player from lead to lead, witness
 * statements, the accusation and its outcome (an arrest for law enforcement, an article for journalists).
 */
public final class InvestigationService {
	public static final String MISSION = "indagine";
	static final long POLICE_REWARD = 30_000;
	static final long PRESS_REWARD = 25_000;
	static final long DEFAMATION_FINE = 20_000;
	/** A network of the province brought to light: the informativa for the DDA, the inquiry for the Gazzetta. */
	static final long POLICE_NETWORK_REWARD = 50_000, PRESS_NETWORK_REWARD = 40_000;
	/** Who may be offered a network: investigators with this many cases solved, at most once in this many days. */
	static final int NETWORK_AFTER_SOLVED = 2, NETWORK_EVERY_DAYS = 7;
	/** Senders of the phone messages about cases (proper names: the same in every language). */
	private static final String GAZZETTA = "Gazzetta della Falce", MARESCIALLO = "Maresciallo Lo Cascio";
	private static final Set<Profession> SHOPKEEPERS = EnumSet.of(Profession.BARISTA, Profession.COMMERCIANTE, Profession.PANETTIERE,
			Profession.PASTICCERE, Profession.PESCIVENDOLO, Profession.MACELLAIO, Profession.FRUTTIVENDOLO, Profession.TABACCAIO,
			Profession.FARMACISTA, Profession.RISTORATORE, Profession.PARRUCCHIERE);
	private static final Map<UUID, String> BAR_STREETS = new HashMap<>();

	private InvestigationService() {
	}

	public static InvestigationData data(ServerPlayer p) {
		InvestigationData d = p.getAttached(InvestigationFeature.INVESTIGATION);
		return d == null ? InvestigationData.EMPTY : d;
	}

	static void save(ServerPlayer p, InvestigationData d) {
		p.setAttached(InvestigationFeature.INVESTIGATION, d);
	}

	static boolean journalist(ServerPlayer p) {
		return "giornalista".equals(FactionsFeature.profile(p).role());
	}

	static boolean investigator(ServerPlayer p) {
		String role = FactionsFeature.profile(p).role();
		return "forze_ordine".equals(role) || "giornalista".equals(role);
	}

	/** The title of a case, its place translated when it is a key of the mod (the name of a network). */
	public static Component title(InvestigationCase c) {
		Object place = c.place().startsWith("trapani_mafia.") ? Component.translatable(c.place()) : c.place();
		return Component.translatable(CaseGenerator.titleKey(c.kind()), place);
	}

	// ------------------------------------------------------------------ opening

	/** Opens a new case: null if the player already has one, has no investigating role, or no case can be built. */
	public static InvestigationCase open(ServerPlayer p) {
		InvestigationData d = data(p);
		if (!investigator(p) || d.active().isPresent()) {
			return null;
		}
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		List<CaseGenerator.Person> people = people(p, census);
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		long seed = p.getUUID().getMostSignificantBits() ^ census.seed ^ (d.nextId() * 0x9E3779B97F4A7C15L);
		String[] kinds = journalist(p) ? new String[]{"busta", "truffa", "furto"} : CaseGenerator.KINDS;
		int start = (int) Math.floorMod(seed, (long) kinds.length);
		InvestigationCase c = null;
		for (int k = 0; k < kinds.length && c == null; k++) {
			String id = "c" + d.nextId() + "-" + Long.toHexString(p.getUUID().getLeastSignificantBits() & 0xFFFFL);
			c = CaseGenerator.generate(id, kinds[(start + k) % kinds.length], people, seed + k, day);
		}
		if (c == null) {
			return null;
		}
		save(p, d.opened(c, day));
		Lead first = nearestOpen(c, p.getX(), p.getZ());
		MissionsFeature.add(p, new Mission(MissionsFeature.newId(p), MISSION, List.of(c.place(), "0", "", ""), 0,
				first == null ? c.sceneX() : first.x(), first == null ? c.sceneZ() : first.z(), "", "", 0, day + 4, ""));
		p.sendSystemMessage(Component.translatable("trapani_mafia.case.opened", title(c)).withStyle(ChatFormatting.AQUA));
		if (journalist(p)) {
			PhoneService.notify(p, Component.literal(GAZZETTA), "redazione", Component.translatable("trapani_mafia.sms.case.press", c.place()));
		} else {
			PhoneService.notify(p, Component.literal(MARESCIALLO), "caserma", Component.translatable("trapani_mafia.sms.case.police", c.place()));
		}
		return c;
	}

	/** A morning offer: a network of the province for an experienced investigator, once a week; else an ordinary case. */
	static InvestigationCase offer(ServerPlayer p, long day) {
		InvestigationData d = data(p);
		if (d.solved() >= NETWORK_AFTER_SOLVED && day - d.lastNetworkDay() >= NETWORK_EVERY_DAYS) {
			InvestigationCase c = openNetwork(p);
			if (c != null) {
				return c;
			}
		}
		return open(p);
	}

	/**
	 * Opens a case on a network of the province ({@link NetworkCaseGenerator}): the strongest network with two members
	 * or more. Null if the player cannot investigate, already has a case, or no network is standing.
	 */
	public static InvestigationCase openNetwork(ServerPlayer p) {
		InvestigationData d = data(p);
		Census census = ResidentsFeature.census();
		net.minecraft.server.MinecraftServer server = p.level().getServer();
		if (!investigator(p) || d.active().isPresent() || census == null || server == null) {
			return null;
		}
		ProvinceWorld.State province = FactionsFeature.province(server);
		ProvincialGroup.Network target = null;
		int best = -1;
		for (ProvincialGroup.Network n : ProvincialGroup.Network.values()) {
			List<ProvincialGroup> members = ProvinceWorld.members(province, n);
			int total = 0;
			for (ProvincialGroup g : members) {
				total += province.strength().getOrDefault(g.id(), 0);
			}
			if (members.size() >= 2 && total > best) {
				best = total;
				target = n;
			}
		}
		if (target == null) {
			return null;
		}
		List<String> members = new ArrayList<>();
		for (ProvincialGroup g : ProvinceWorld.members(province, target)) {
			members.add(g.id());
		}
		List<InvestigationCase.Suspect> cards = NetworkCaseGenerator.provinceCards(province.strength());
		List<NetworkCaseGenerator.Place> places = new ArrayList<>();
		addPlace(places, NetworkCaseGenerator.RECORDS, PoiKind.COURTHOUSE);
		addPlace(places, NetworkCaseGenerator.REGISTER, PoiKind.FERRY_TERMINAL, PoiKind.MARINA);
		addPlace(places, NetworkCaseGenerator.COMPANIES, PoiKind.TOWNHALL);
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		long seed = p.getUUID().getMostSignificantBits() ^ census.seed ^ (d.nextId() * 0x9E3779B97F4A7C15L) ^ day;
		String id = "c" + d.nextId() + "-" + Long.toHexString(p.getUUID().getLeastSignificantBits() & 0xFFFFL);
		InvestigationCase c = NetworkCaseGenerator.generate(id, target.id(), target.nameKey(), members,
				target.partner() == null ? "" : target.partner().id(), cards, people(p, census), places, seed, day);
		if (c == null) {
			return null;
		}
		save(p, d.opened(c, day));
		Lead first = nearestOpen(c, p.getX(), p.getZ());
		MissionsFeature.add(p, new Mission(MissionsFeature.newId(p), MISSION, List.of(c.place(), "0", "", ""), 0,
				first == null ? c.sceneX() : first.x(), first == null ? c.sceneZ() : first.z(), "", "", 0, day + 5, ""));
		p.sendSystemMessage(Component.translatable("trapani_mafia.case.opened", title(c)).withStyle(ChatFormatting.AQUA));
		if (journalist(p)) {
			PhoneService.notify(p, Component.literal(GAZZETTA), "redazione", Component.translatable("trapani_mafia.sms.network.press"));
		} else {
			PhoneService.notify(p, Component.literal(MARESCIALLO), "caserma", Component.translatable("trapani_mafia.sms.network.police"));
		}
		return c;
	}

	/** The public place of this kind nearest to the historic centre, as where a clue waits. */
	private static void addPlace(List<NetworkCaseGenerator.Place> out, String source, PoiKind... kinds) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return;
		}
		for (PoiKind kind : kinds) {
			Poi best = null;
			double bestD = Double.MAX_VALUE;
			for (Poi poi : city.data().pois()) {
				if (poi.kind() == kind) {
					double d = Math.hypot(poi.blockX() + 500, poi.blockZ() - 300);
					if (d < bestD) {
						bestD = d;
						best = poi;
					}
				}
			}
			if (best != null) {
				out.add(new NetworkCaseGenerator.Place(source, best.blockX(), best.blockZ()));
				return;
			}
		}
	}

	// ------------------------------------------------------------------ the mission, every second

	static void tick(ServerLevel city, ServerPlayer p, Mission m, double distanceSq) {
		InvestigationData d = data(p);
		Optional<InvestigationCase> active = d.active();
		if (active.isEmpty()) {
			MissionsFeature.finish(p, m, "fail", false);
			return;
		}
		InvestigationCase c = active.get();
		if (InvestigationCase.CHARGED.equals(c.status())) {
			Resident culprit = ResidentsFeature.resident(UUID.fromString(c.culprit()));
			if (culprit == null) {
				return;
			}
			if (m.stage() != 1 || m.targetX() != culprit.targetX || m.targetZ() != culprit.targetZ) {
				MissionsFeature.update(p, withArgs(m, 1, culprit.targetX, culprit.targetZ, c, culprit));
			}
			if (distanceSq < 14 * 14) {
				ResidentsFeature.director().materializeAt(city, culprit, new BlockPos(culprit.targetX, it.trapanimafia.world.CityTerrain.standY(culprit.targetX, culprit.targetZ), culprit.targetZ), 1200);
			}
			return;
		}
		Lead next = nearestOpen(c, p.getX(), p.getZ());
		if (next == null) {
			return;
		}
		if (m.targetX() != next.x() || m.targetZ() != next.z() || !m.args().get(1).equals(Integer.toString(c.found()))) {
			MissionsFeature.update(p, withArgs(m, 0, next.x(), next.z(), c, null));
		}
		double dx = p.getX() - (next.x() + 0.5), dz = p.getZ() - (next.z() + 0.5);
		double d2 = dx * dx + dz * dz;
		if (Lead.CLUE.equals(next.type()) && d2 < 5 * 5) {
			discover(p, c, next);
		} else if (Lead.WITNESS.equals(next.type()) && d2 < 14 * 14) {
			Resident w = ResidentsFeature.resident(UUID.fromString(next.witness()));
			if (w != null) {
				ResidentsFeature.director().materializeAt(city, w, new BlockPos(next.x(), it.trapanimafia.world.CityTerrain.standY(next.x(), next.z()), next.z()), 1200);
			}
		}
	}

	private static Mission withArgs(Mission m, int stage, int x, int z, InvestigationCase c, Resident culprit) {
		String street = culprit == null ? "" : streetAt(culprit.targetX, culprit.targetZ);
		return new Mission(m.id(), m.template(), List.of(c.place(), Integer.toString(c.found()),
				culprit == null ? "" : culprit.fullName(), street), stage, x, z, m.targetResident(), m.giverResident(), m.reward(),
				m.deadlineDay(), m.faction());
	}

	static Lead nearestOpen(InvestigationCase c, double x, double z) {
		Lead best = null;
		double bestD = Double.MAX_VALUE;
		for (Lead l : c.leads()) {
			if (!l.found()) {
				double d = Math.hypot(l.x() - x, l.z() - z);
				if (d < bestD) {
					bestD = d;
					best = l;
				}
			}
		}
		return best;
	}

	/** A lead is found: saved, told in the chat (translated on the client), shown on the board. */
	static void discover(ServerPlayer p, InvestigationCase c, Lead lead) {
		InvestigationCase next = c.withLead(lead.discovered());
		save(p, data(p).withCase(next));
		Component what = describe(lead, c.kind());
		p.sendSystemMessage(Component.translatable(Lead.WITNESS.equals(lead.type()) ? "trapani_mafia.case.statement" : "trapani_mafia.case.clue_found",
				lead.witnessName(), what).withStyle(ChatFormatting.AQUA));
		p.sendOverlayMessage(Component.translatable("trapani_mafia.case.progress", next.found(), next.leads().size()).withStyle(ChatFormatting.AQUA));
		if (next.found() == InvestigationCase.DECREE_AT && c.found() < InvestigationCase.DECREE_AT && "forze_ordine".equals(FactionsFeature.profile(p).role())) {
			Decreto.issue(p, next);
		}
	}

	/**
	 * What a lead says, as a component translated by each client. Online frauds (Polizia Postale) have their own
	 * wording: the voice on the phone, the account the money went to, the bar whose network was used.
	 */
	public static Component describe(Lead lead, String kind) {
		if (NetworkCaseGenerator.KIND.equals(kind)) {
			return describeNetwork(lead);
		}
		String v = lead.value();
		String suffix = "online".equals(kind) ? ".online" : "";
		return switch (lead.attribute()) {
			case Lead.SEX_AGE -> {
				String[] parts = v.split(":", 2);
				yield Component.translatable("trapani_mafia.case.lead.sesso_eta" + suffix,
						Component.translatable("F".equals(parts[0]) ? "trapani_mafia.case.sex.f" : "trapani_mafia.case.sex.m"),
						parts.length > 1 ? parts[1] : "?");
			}
			case Lead.JOB -> Component.translatable("trapani_mafia.case.lead.mestiere" + suffix, Component.translatable(v));
			case Lead.HOME -> Component.translatable("trapani_mafia.case.lead.via_casa" + suffix, v);
			case Lead.INITIALS -> Component.translatable("trapani_mafia.case.lead.iniziali" + suffix, v);
			case Lead.BAR -> Component.translatable("trapani_mafia.case.lead.bar" + suffix, v);
			default -> Component.literal(v);
		};
	}

	/** A lead of a network case: the groups' names in place, worded by its source. */
	static Component describeNetwork(Lead lead) {
		String[] said = NetworkCaseGenerator.statement(lead);
		Component a = Component.translatable("trapani_mafia.group." + said[1]);
		Component b = said[2].startsWith("f:") ? Component.translatable("trapani_mafia.faction." + said[2].substring(2) + ".short")
				: Component.translatable("trapani_mafia.group." + said[2]);
		return Component.translatable("trapani_mafia.case.lead." + said[0] + "." + NetworkCaseGenerator.source(lead), a, b);
	}

	// ------------------------------------------------------------------ witnesses and arrests (dialogue)

	static Lead witnessLead(ServerPlayer p, Resident r) {
		Optional<InvestigationCase> c = data(p).active();
		if (c.isEmpty() || !InvestigationCase.OPEN.equals(c.get().status())) {
			return null;
		}
		String id = r.id().toString();
		for (Lead l : c.get().leads()) {
			if (!l.found() && Lead.WITNESS.equals(l.type()) && l.witness().equals(id)) {
				return l;
			}
		}
		return null;
	}

	static boolean isCulpritToArrest(ServerPlayer p, Resident r) {
		Optional<InvestigationCase> c = data(p).active();
		return c.isPresent() && InvestigationCase.CHARGED.equals(c.get().status()) && c.get().culprit().equals(r.id().toString()) && !journalist(p);
	}

	static void hearWitness(ServerPlayer p, Resident witness) {
		Lead lead = witnessLead(p, witness);
		if (lead == null) {
			return;
		}
		witness.relation(p.getUUID()).remember("testimonianza:" + data(p).active().map(InvestigationCase::id).orElse(""));
		ResidentsFeature.markDirty();
		discover(p, data(p).active().orElseThrow(), lead);
	}

	/** Who wants to know when an inquiry has come to the right name, by the hand of a player: the summons as a witness (phase 15). */
	public static final List<java.util.function.BiConsumer<ServerPlayer, InvestigationCase>> RISOLTI = new java.util.concurrent.CopyOnWriteArrayList<>();

	private static void risolto(ServerPlayer p, InvestigationCase c) {
		RISOLTI.forEach(who -> who.accept(p, c));
	}

	/** The officer arrests the culprit named in the warrant: case solved. */
	static void arrestCulprit(ServerPlayer p, CittadinoEntity npc, Resident culprit) {
		Optional<InvestigationCase> active = data(p).active();
		if (active.isEmpty() || !isCulpritToArrest(p, culprit)) {
			return;
		}
		InvestigationCase c = active.get().withStatus(InvestigationCase.SOLVED);
		save(p, data(p).closed(c, true));
		finishMission(p, true);
		EconomyService.earn(p, POLICE_REWARD, false, "trapani_mafia.ledger.case_reward", c.place());
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, 10));
		culprit.relation(p.getUUID()).remember("arrestato");
		culprit.relation(p.getUUID()).changeAffinity(-30);
		ResidentsFeature.markDirty();
		npc.pinnedUntil = Long.MIN_VALUE;
		risolto(p, c);
		p.sendSystemMessage(Component.translatable("trapani_mafia.case.solved_police", culprit.fullName()).withStyle(ChatFormatting.GREEN));
		PhoneService.notify(p, Component.literal(MARESCIALLO), "caserma", Component.translatable("trapani_mafia.sms.case.solved"));
		it.trapanimafia.core.TrapaniEvents.CULPRIT_ARRESTED.invoker().onCulpritArrested(p, culprit.id(), culprit.faction == null ? "" : culprit.faction,
				culprit.home().doorX(), culprit.home().doorZ());
	}

	// ------------------------------------------------------------------ accusation

	static void accuse(ServerPlayer p, String caseId, String suspectId) {
		Optional<InvestigationCase> active = data(p).active();
		if (active.isEmpty() || !active.get().id().equals(caseId) || !InvestigationCase.OPEN.equals(active.get().status())) {
			return;
		}
		InvestigationCase c = active.get();
		if (NetworkCaseGenerator.KIND.equals(c.kind())) {
			accuseNetwork(p, c, suspectId);
			return;
		}
		InvestigationCase.Suspect s = c.suspect(suspectId);
		if (s == null || c.found() < 3) {
			return;
		}
		boolean right = c.culprit().equals(suspectId);
		boolean press = journalist(p);
		if (right && !press) {
			save(p, data(p).withCase(c.withStatus(InvestigationCase.CHARGED)));
			p.sendSystemMessage(Component.translatable("trapani_mafia.case.warrant", s.name()).withStyle(ChatFormatting.GOLD));
			Resident accused = ResidentsFeature.resident(UUID.fromString(c.culprit()));
			if (accused != null && !accused.faction.isEmpty()) {
				// the culprit belongs to an organisation: the offence is aggravated and the file goes to the district anti-mafia office (phase 13 [9])
				PhoneService.notify(p, Component.translatable("trapani_mafia.case.dda"), "procura", Component.translatable("trapani_mafia.case.dda.passa", s.name()));
			} else {
				PhoneService.notify(p, Component.translatable("trapani_mafia.justice.prosecutor_office"), "procura",
						Component.translatable("trapani_mafia.sms.case.warrant"));
			}
		} else if (right) {
			InvestigationCase solved = c.withStatus(InvestigationCase.SOLVED);
			save(p, data(p).closed(solved, true));
			finishMission(p, true);
			EconomyService.earn(p, PRESS_REWARD, false, "trapani_mafia.ledger.article", c.place());
			Profile profile = FactionsFeature.profile(p).withReputation(Profile.CITY, 5);
			Resident culprit = ResidentsFeature.resident(UUID.fromString(c.culprit()));
			Faction f = culprit == null ? null : Faction.byId(culprit.faction);
			if (f != null) {
				profile = profile.withReputation(f.id(), -15);
				PhoneService.message(p, PhoneService.inLanguageOf(p, Component.translatable("trapani_mafia.justice.unknown_number")), "anonimo",
						"Scrivi bene, picciottu. Ma talìa cu cu ti metti.", "Scrivi bene, ragazzo. Ma guarda con chi ti metti.");
			}
			FactionsFeature.setProfile(p, profile);
			p.sendSystemMessage(Component.translatable("trapani_mafia.case.published", s.name()).withStyle(ChatFormatting.GREEN));
			PhoneService.notify(p, Component.literal(GAZZETTA), "redazione", Component.translatable("trapani_mafia.sms.case.published", c.place()));
			risolto(p, solved);
		} else {
			InvestigationCase failed = c.withStatus(InvestigationCase.FAILED);
			save(p, data(p).closed(failed, false));
			Archivio.file(p, failed); // slow, but not closed: it may open again
			finishMission(p, false);
			if (press) {
				EconomyService.pay(p, DEFAMATION_FINE, "trapani_mafia.ledger.defamation", s.name());
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, -5));
				p.sendSystemMessage(Component.translatable("trapani_mafia.case.wrong_press", s.name()).withStyle(ChatFormatting.RED));
			} else {
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, -5));
				p.sendSystemMessage(Component.translatable("trapani_mafia.case.wrong_police", s.name()).withStyle(ChatFormatting.RED));
			}
		}
	}

	/**
	 * The player names the members of a network ({@code selection}: the indexes of the cards, comma separated). Right,
	 * the informativa reaches the DDA and an operation hits the network, or the Gazzetta publishes the inquiry and
	 * its members start distrusting each other; wrong, the DDA sends it back, or the newspaper pays for defamation.
	 */
	static void accuseNetwork(ServerPlayer p, InvestigationCase c, String selection) {
		if (c.found() < 3) {
			return;
		}
		Set<String> chosen = new HashSet<>();
		for (String part : selection.split(",")) {
			try {
				int i = Integer.parseInt(part.trim());
				if (i >= 0 && i < c.suspects().size()) {
					chosen.add(c.suspects().get(i).id());
				}
			} catch (NumberFormatException ignored) {
				// not an index: ignored
			}
		}
		if (chosen.size() < 2) {
			return;
		}
		boolean right = chosen.equals(NetworkCaseGenerator.members(c));
		boolean press = journalist(p);
		net.minecraft.server.MinecraftServer server = p.level().getServer();
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		ProvincialGroup.Network network = ProvincialGroup.Network.byId(c.victimName());
		Component name = Component.translatable(c.place());
		if (right) {
			save(p, data(p).closed(c.withStatus(InvestigationCase.SOLVED), true));
			finishMission(p, true);
			if (press) {
				EconomyService.earn(p, PRESS_NETWORK_REWARD, false, "trapani_mafia.ledger.article", name.getString());
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 5));
				if (server != null && network != null) {
					FactionsFeature.setProvince(server, ProvinceWorld.exposed(FactionsFeature.province(server), day, network));
				}
				p.sendSystemMessage(Component.translatable("trapani_mafia.case.network.published", name).withStyle(ChatFormatting.GREEN));
				PhoneService.notify(p, Component.literal(GAZZETTA), "redazione", Component.translatable("trapani_mafia.sms.network.published"));
				PhoneService.message(p, PhoneService.inLanguageOf(p, Component.translatable("trapani_mafia.justice.unknown_number")), "anonimo",
						"Scrivi bene, picciottu. Ma talìa cu cu ti metti.", "Scrivi bene, ragazzo. Ma guarda con chi ti metti.");
			} else {
				EconomyService.earn(p, POLICE_NETWORK_REWARD, false, "trapani_mafia.ledger.case_reward", name.getString());
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, 15));
				if (server != null && network != null) {
					FactionsFeature.setProvince(server, ProvinceWorld.operationAgainst(FactionsFeature.province(server), day, network, "operation_board"));
				}
				p.sendSystemMessage(Component.translatable("trapani_mafia.case.network.sent", name).withStyle(ChatFormatting.GREEN));
				PhoneService.notify(p, Component.translatable("trapani_mafia.justice.prosecutor_office"), "procura",
						Component.translatable("trapani_mafia.sms.network.sent"));
			}
			return;
		}
		save(p, data(p).closed(c.withStatus(InvestigationCase.FAILED), false));
		finishMission(p, false);
		if (press) {
			EconomyService.pay(p, DEFAMATION_FINE, "trapani_mafia.ledger.defamation", name.getString());
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, -5));
			p.sendSystemMessage(Component.translatable("trapani_mafia.case.network.wrong_press", name).withStyle(ChatFormatting.RED));
		} else {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, -5));
			p.sendSystemMessage(Component.translatable("trapani_mafia.case.network.wrong_police", name).withStyle(ChatFormatting.RED));
		}
	}

	private static void finishMission(ServerPlayer p, boolean success) {
		Mission m = MissionsFeature.find(p, MISSION);
		if (m != null) {
			MissionsFeature.finish(p, m, success ? "ok" : "fail", false);
		}
	}

	// ------------------------------------------------------------------ population as the generator sees it

	static List<CaseGenerator.Person> people(ServerPlayer p, Census census) {
		Set<UUID> family = new HashSet<>(FactionsFeature.profile(p).family());
		List<CaseGenerator.Person> out = new ArrayList<>(census.size());
		for (Resident r : census.residents()) {
			if (!r.alive) {
				continue;
			}
			Profession job = r.profession();
			boolean excluded = job.lawEnforcement() || job == Profession.MAGISTRATO || family.contains(r.id()) || r.identity().age() < 16;
			Resident.Work w = r.work();
			boolean hasWork = w.hasPlace();
			out.add(new CaseGenerator.Person(r.id().toString(), r.displayName(), r.fullName(), r.identity().age(), r.identity().female(),
					job.key(), SHOPKEEPERS.contains(job), job == Profession.PENSIONATO, r.home().street(), r.home().doorX(), r.home().doorZ(),
					w.placeName(), hasWork ? w.x() : r.home().doorX(), hasWork ? w.z() : r.home().doorZ(), hasWork,
					excluded ? "" : barStreet(r), r.habits().barX(), r.habits().barZ(), !r.faction.isEmpty(), excluded));
		}
		return out;
	}

	private static String barStreet(Resident r) {
		return BAR_STREETS.computeIfAbsent(r.id(), id -> streetAt(r.habits().barX(), r.habits().barZ()));
	}

	static String streetAt(int x, int z) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return "";
		}
		CityLocator.StreetHit hit = CityLocator.nearestStreet(city, x + 0.5, z + 0.5, 48);
		return hit == null || hit.name() == null ? "" : hit.name();
	}
}
