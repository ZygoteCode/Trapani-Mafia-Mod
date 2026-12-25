package it.trapanimafia.missions;

import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionWorld;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Missions feature: deliveries for shopkeepers, the organisation's first pizzino (with a moral alternative),
 * the first patrol for law enforcement, lunch at mum's. State is per player, persistent and synced to the
 * owner for the phone and the HUD waypoint.
 */
public final class MissionsFeature implements ModInitializer {
	public static final AttachmentType<Mission.Log> MISSIONS = AttachmentRegistry.create(TrapaniIds.id("missions"),
			b -> b.persistent(Mission.Log.CODEC).copyOnDeath().syncWith(Mission.Log.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));
	public static Item PACCO, PIZZINO;
	static final int MAX_ACTIVE = 4;
	/** Patrol checkpoints of the first shift (real streets). */
	static final String[] PATROL = {"Corso Vittorio Emanuele", "Piazza Vittorio Emanuele", "Via Ammiraglio Staiti"};

	/** Per-second logic of a mission template contributed by another feature. */
	@FunctionalInterface
	public interface Ticker {
		void tick(ServerLevel city, ServerPlayer player, Mission mission, double distanceSq);
	}

	private static final java.util.Map<String, Ticker> TICKERS = new java.util.concurrent.ConcurrentHashMap<>();

	/** Lets another feature run its own mission templates (stage logic, timers) inside the mission loop. */
	public static void registerTicker(String template, Ticker ticker) {
		TICKERS.put(template, ticker);
	}

	@Override
	public void onInitialize() {
		PACCO = TrapaniItems.register("pacco", Item::new, new Item.Properties().stacksTo(1));
		PIZZINO = TrapaniItems.register("pizzino", PizzinoItem::new, new Item.Properties().stacksTo(1));
		DialogueOptions.register(new MissionOptions());
		it.trapanimafia.phone.Agenda.register((p, from, to, out) -> {
			for (Mission m : p.getAttachedOrElse(MISSIONS, Mission.Log.EMPTY).active()) {
				if (m.deadlineDay() >= from) {
					out.accept(new it.trapanimafia.phone.Agenda.Impegno(m.deadlineDay(), -1, it.trapanimafia.phone.Agenda.Tipo.SCADENZA, net.minecraft.network.chat.Component.translatable("trapani_mafia.agenda.incarico", m.title())));
				}
			}
		});
		TrapaniEvents.ROLE_CHOSEN.register(MissionsFeature::onRoleChosen);
		TrapaniEvents.PLAYER_ARRESTED.register(MissionsFeature::onArrested);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 7) {
				for (ServerPlayer p : level.players()) {
					tick(level, p);
				}
			}
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("missioni").executes(c -> {
			ServerPlayer p = c.getSource().getPlayerOrException();
			Mission.Log log = log(p);
			if (log.active().isEmpty()) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.mission.none").withStyle(ChatFormatting.GRAY));
			}
			for (Mission m : log.active()) {
				p.sendSystemMessage(m.title().withStyle(ChatFormatting.GOLD));
				p.sendSystemMessage(m.stageText().withStyle(ChatFormatting.GRAY));
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.mission.history", log.history().size()));
			return 1;
		})));
	}

	// ------------------------------------------------------------------ state

	public static Mission.Log log(ServerPlayer p) {
		Mission.Log l = p.getAttached(MISSIONS);
		return l == null ? Mission.Log.EMPTY : l;
	}

	static void save(ServerPlayer p, Mission.Log log) {
		p.setAttached(MISSIONS, log);
	}

	public static Mission find(ServerPlayer p, String template) {
		for (Mission m : log(p).active()) {
			if (m.template().equals(template)) {
				return m;
			}
		}
		return null;
	}

	public static String newId(ServerPlayer p) {
		Mission.Log l = log(p);
		save(p, new Mission.Log(l.active(), l.history(), l.nextId() + 1));
		return "m" + l.nextId() + "-" + Long.toHexString(p.getUUID().getLeastSignificantBits() & 0xFFFFL);
	}

	public static void add(ServerPlayer p, Mission m) {
		Mission.Log l = log(p);
		List<Mission> a = new ArrayList<>(l.active());
		a.add(m);
		save(p, new Mission.Log(List.copyOf(a), l.history(), l.nextId()));
		p.sendSystemMessage(Component.translatable("trapani_mafia.mission.new", m.title())
				.withStyle(ChatFormatting.AQUA));
	}

	public static void update(ServerPlayer p, Mission m) {
		Mission.Log l = log(p);
		List<Mission> a = new ArrayList<>();
		for (Mission x : l.active()) {
			a.add(x.id().equals(m.id()) ? m : x);
		}
		save(p, new Mission.Log(List.copyOf(a), l.history(), l.nextId()));
	}

	/** Closes a mission once: pays the reward (idempotent) and records the outcome. */
	public static void finish(ServerPlayer p, Mission m, String outcome, boolean pay) {
		Mission.Log l = log(p);
		List<Mission> a = new ArrayList<>(l.active());
		if (!a.removeIf(x -> x.id().equals(m.id()))) {
			return;
		}
		List<String> h = new ArrayList<>(l.history());
		h.add(m.template() + ":" + outcome);
		save(p, new Mission.Log(List.copyOf(a), List.copyOf(h), l.nextId()));
		if (pay && m.reward() > 0 && EconomyService.claimOnce(p, "mission:" + m.id())) {
			EconomyService.earn(p, m.reward(), false, "trapani_mafia.ledger.reward", m.title().getString());
		}
		boolean failed = "fail".equals(outcome) || "seized".equals(outcome);
		p.sendSystemMessage(Component.translatable("trapani_mafia.mission.outcome." + (failed ? "fail" : "ok"),
				m.title()).withStyle(failed ? ChatFormatting.RED : ChatFormatting.GREEN));
		TrapaniEvents.MISSION_COMPLETED.invoker().onCompleted(p, m.id(), m.template(), !failed);
	}

	public static long day(ServerPlayer p) {
		return RoutinePlanner.day(p.level().getOverworldClockTime());
	}

	public static boolean hasItem(ServerPlayer p, Item item, String missionId) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(item) && PizzinoItem.mission(s).equals(missionId)) {
				return true;
			}
		}
		return false;
	}

	public static void takeItem(ServerPlayer p, Item item, String missionId) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(item) && PizzinoItem.mission(s).equals(missionId)) {
				p.getInventory().removeItem(i, 1);
				return;
			}
		}
	}

	public static int[] street(String name) {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? null : city.streetMidpoint(name);
	}

	// ------------------------------------------------------------------ starts

	private static void onRoleChosen(ServerPlayer p, String role, String factionId) {
		Profile profile = FactionsFeature.profile(p);
		if ("famiglia".equals(role)) {
			startFactionIntro(p, Faction.byId(factionId));
		} else if ("forze_ordine".equals(role)) {
			startPatrol(p);
		}
		if (!profile.family().isEmpty()) {
			startLunch(p, ResidentsFeature.resident(profile.family().getFirst()));
		}
	}

	static void startFactionIntro(ServerPlayer p, Faction f) {
		Resident contact = f == null ? null : FactionWorld.contact(f);
		if (contact == null) {
			it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Nessun contatto per l'organizzazione {}", f);
			return;
		}
		int[] pos = street(f.meetingStreet());
		if (pos == null) {
			// the street is missing from the data: meet in front of the contact's home instead
			pos = new int[]{contact.home().doorX(), contact.home().doorZ()};
		}
		add(p, new Mission(newId(p), "primo_pizzino", List.of(f.meetingStreet(), f.leader(), f.secondStreet()), 0, pos[0], pos[1],
				contact.id().toString(), "", 10_000, day(p) + 3, f.id()));
		PhoneService.message(p, f.leader(), f.id(), "Benvinutu. Ti aspettanu nna " + f.meetingStreet() + ". Unn'arrivari tardu.",
				"Benvenuto. Ti aspettano in " + f.meetingStreet() + ". Non arrivare tardi.");
	}

	static void startPatrol(ServerPlayer p) {
		int[] pos = street(PATROL[0]);
		if (pos == null) {
			return;
		}
		add(p, new Mission(newId(p), "primo_turno", List.of(PATROL[0], PATROL[1], PATROL[2]), 0, pos[0], pos[1], "", "", 12_000,
				day(p) + 2, ""));
		PhoneService.notify(p, Component.literal("Maresciallo Lo Cascio"), "caserma", Component.translatable("trapani_mafia.sms.patrol.start"));
	}

	static void startLunch(ServerPlayer p, Resident mother) {
		if (mother == null || find(p, "pranzo_mamma") != null) {
			return;
		}
		add(p, new Mission(newId(p), "pranzo_mamma", List.of(mother.identity().firstName(), mother.home().street() + " " + mother.home().number()),
				0, mother.home().doorX(), mother.home().doorZ(), mother.id().toString(), mother.id().toString(), 0, day(p) + 1, ""));
	}

	/** Delivery offered by a shopkeeper: bring a parcel to a resident's front door. */
	static Mission startDelivery(ServerPlayer p, Resident giver) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		int gx = giver.work().hasPlace() ? giver.work().x() : giver.home().doorX();
		int gz = giver.work().hasPlace() ? giver.work().z() : giver.home().doorZ();
		List<Resident> candidates = new ArrayList<>();
		for (Resident r : census.residents()) {
			if (!r.alive || r == giver || r.home().street().isEmpty()) {
				continue;
			}
			double d = Math.hypot(r.home().doorX() - gx, r.home().doorZ() - gz);
			if (d >= 60 && d <= 380) {
				candidates.add(r);
			}
		}
		if (candidates.isEmpty()) {
			return null;
		}
		Resident to = candidates.get(p.getRandom().nextInt(candidates.size()));
		double dist = Math.hypot(to.home().doorX() - gx, to.home().doorZ() - gz);
		String id = newId(p);
		Mission m = new Mission(id, "consegna", List.of(to.displayName(), to.home().street() + " " + to.home().number(), giver.displayName()),
				0, to.home().doorX(), to.home().doorZ(), to.id().toString(), giver.id().toString(), 600 + Math.round(dist * 2.5), day(p) + 1, "");
		add(p, m);
		p.getInventory().add(PizzinoItem.create(PACCO, "", "", id));
		return m;
	}

	// ------------------------------------------------------------------ per-second checks

	private static void tick(ServerLevel city, ServerPlayer p) {
		Mission.Log l = log(p);
		if (l.active().isEmpty()) {
			return;
		}
		long today = day(p);
		for (Mission m : List.copyOf(l.active())) {
			if (m.deadlineDay() >= 0 && today > m.deadlineDay()) {
				fail(p, m);
				continue;
			}
			double dx = p.getX() - (m.targetX() + 0.5), dz = p.getZ() - (m.targetZ() + 0.5);
			double d2 = dx * dx + dz * dz;
			switch (m.template()) {
				case "consegna", "pranzo_mamma" -> {
					if (d2 < 9 * 9) {
						appear(city, m.targetResident(), m.targetX(), m.targetZ(), "pranzo_mamma".equals(m.template()) ? "mother_welcome" : null);
					}
				}
				case "primo_pizzino" -> {
					if (d2 < 10 * 10) {
						appear(city, m.targetResident(), m.targetX(), m.targetZ(), null);
					}
				}
				case "primo_turno" -> {
					if (d2 < 9 * 9) {
						advancePatrol(city, p, m);
					}
				}
				default -> {
					Ticker ticker = TICKERS.get(m.template());
					if (ticker != null) {
						ticker.tick(city, p, m, d2);
					}
				}
			}
		}
	}

	public static void appear(ServerLevel city, String residentId, int x, int z, String greeting) {
		if (residentId.isEmpty()) {
			return;
		}
		Resident r = ResidentsFeature.resident(UUID.fromString(residentId));
		if (r == null) {
			return;
		}
		boolean wasVisible = ResidentsFeature.director().entityOf(r.id()) != null;
		CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(x, it.trapanimafia.world.CityTerrain.standY(x, z), z), 1200);
		if (e != null && !wasVisible && greeting != null) {
			it.trapanimafia.dialogue.Dialogue.say(e, r, null, greeting, null);
		}
	}

	private static void advancePatrol(ServerLevel city, ServerPlayer p, Mission m) {
		int next = m.stage() + 1;
		if (next < PATROL.length) {
			int[] pos = street(PATROL[next]);
			if (pos != null) {
				update(p, m.at(next, pos[0], pos[1], ""));
				p.sendOverlayMessage(Component.translatable("trapani_mafia.mission.checkpoint", next, PATROL.length).withStyle(ChatFormatting.AQUA));
			}
		} else if (next == PATROL.length) {
			// the report is for the maresciallo, at his station; without him, the nearest one will do
			Resident chief = ResidentsFeature.role(it.trapanimafia.residents.gen.Ruoli.MARESCIALLO);
			Poi station = nearestPoi(p, PoiKind.POLICE);
			if (chief != null && chief.work().hasPlace() || station != null) {
				boolean his = chief != null && chief.work().hasPlace();
				update(p, m.at(next, his ? chief.work().x() : station.blockX(), his ? chief.work().z() : station.blockZ(), his ? chief.id().toString() : ""));
				p.sendOverlayMessage(Component.translatable("trapani_mafia.mission.back_to_station").withStyle(ChatFormatting.AQUA));
			} else {
				completePatrol(p, m);
			}
		} else {
			Resident chief = m.targetResident().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(m.targetResident()));
			if (chief != null && chief.activity == it.trapanimafia.residents.model.Activity.WORK) {
				// he is in: one reports to him in person
				if (city.getGameTime() % 200 < 20) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.mission.report_to", chief.fullName()).withStyle(ChatFormatting.AQUA));
				}
				return;
			}
			completePatrol(p, m);
		}
	}

	static void completePatrol(ServerPlayer p, Mission m) {
		finish(p, m, "ok", true);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, 5));
		PhoneService.notify(p, Component.literal("Maresciallo Lo Cascio"), "caserma", Component.translatable("trapani_mafia.sms.patrol.done"));
	}

	public static Poi nearestPoi(ServerPlayer p, PoiKind kind) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		Poi best = null;
		double bestD = Double.MAX_VALUE;
		for (Poi poi : city.data().pois()) {
			if (poi.kind() == kind) {
				double d = Math.hypot(poi.blockX() - p.getX(), poi.blockZ() - p.getZ());
				if (d < bestD) {
					bestD = d;
					best = poi;
				}
			}
		}
		return best;
	}

	/** Arrest: the police seize the organisation's note, and the mission is lost. */
	private static void onArrested(ServerPlayer p) {
		for (Mission m : List.copyOf(log(p).active())) {
			if ("primo_pizzino".equals(m.template()) && hasItem(p, PIZZINO, m.id())) {
				takeItem(p, PIZZINO, m.id());
				finish(p, m, "seized", false);
				p.sendSystemMessage(Component.translatable("trapani_mafia.mission.seized").withStyle(ChatFormatting.RED));
			}
		}
	}

	private static void fail(ServerPlayer p, Mission m) {
		finish(p, m, "fail", false);
		Resident giver = m.giverResident().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(m.giverResident()));
		switch (m.template()) {
			case "pranzo_mamma" -> {
				if (giver != null) {
					giver.relation(p.getUUID()).changeAffinity(-10);
					ResidentsFeature.markDirty();
					PhoneService.message(p, PhoneService.inLanguageOf(p, Component.translatable("trapani_mafia.family.mother", giver.identity().firstName())),
							"famiglia", "Ti aspittai e un vinisti. Va beni, un fa nenti...", "Ti ho aspettato e non sei venuto. Va bene, non fa niente...");
				}
			}
			case "favore" -> {
				// the word not kept: remembered (phase 16, Favori in events)
				if (giver != null) {
					Resident.Relation rel = giver.relation(p.getUUID());
					rel.changeTrust(-8);
					rel.changeAffinity(-3);
					rel.remember("parola_mancata");
					ResidentsFeature.markDirty();
					p.sendSystemMessage(Component.translatable("trapani_mafia.favore.mancato", giver.displayName()).withStyle(ChatFormatting.RED));
				}
			}
			case "consegna" -> {
				if (giver != null) {
					giver.relation(p.getUUID()).changeAffinity(-6);
					giver.relation(p.getUUID()).changeTrust(-8);
					ResidentsFeature.markDirty();
				}
				takeItem(p, PACCO, m.id());
			}
			case "primo_pizzino" -> {
				Faction f = Faction.byId(m.faction());
				if (f != null) {
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(f.id(), -15));
					PhoneService.message(p, f.leader(), f.id(), "Ccà a puntualità è rispettu. Ricordatillu.", "Qui la puntualità è rispetto. Ricordatelo.");
				}
				takeItem(p, PIZZINO, m.id());
			}
			default -> {
			}
		}
	}
}
