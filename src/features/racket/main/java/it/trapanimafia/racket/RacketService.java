package it.trapanimafia.racket;

import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionWorld;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.personaggi.capi.Capi;
import it.trapanimafia.personaggi.giornale.Foto;
import it.trapanimafia.personaggi.giornale.Gazzetta;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The organisation's career, as satire and in the abstract: collecting "la busta" from shopkeepers (who may pay,
 * refuse and report, or be spared by the player paying out of their own pocket), then four steps up the ranks
 * (the tender, the meeting of the families, the rumours, the crossroads) with three different endings.
 * Nothing here describes how real extortion or corruption work.
 */
public final class RacketService {
	public static final String BUSTA = "busta";
	public static final String APPALTO = "appalto";
	public static final String RIUNIONE = "riunione";
	public static final String VOCI = "voci";
	public static final String BIVIO = "bivio";
	public static final List<String> TEMPLATES = List.of(BUSTA, APPALTO, RIUNIONE, VOCI, BIVIO);
	static final long ENVELOPE_CENTS = 30_000;
	static final long CUT_CENTS = 3_000;
	static final Set<Profession> SHOPKEEPERS = EnumSet.of(Profession.BARISTA, Profession.COMMERCIANTE, Profession.PANETTIERE,
			Profession.PASTICCERE, Profession.PESCIVENDOLO, Profession.MACELLAIO, Profession.FRUTTIVENDOLO, Profession.TABACCAIO,
			Profession.RISTORATORE, Profession.PARRUCCHIERE);

	private RacketService() {
	}

	static RacketData data(ServerPlayer p) {
		RacketData d = p.getAttached(RacketFeature.RACKET);
		return d == null ? RacketData.EMPTY : d;
	}

	static void save(ServerPlayer p, RacketData d) {
		p.setAttached(RacketFeature.RACKET, d);
	}

	public static Mission active(ServerPlayer p) {
		for (Mission m : MissionsFeature.log(p).active()) {
			if (TEMPLATES.contains(m.template())) {
				return m;
			}
		}
		return null;
	}

	static long day(ServerPlayer p) {
		return RoutinePlanner.day(p.level().getOverworldClockTime());
	}

	/** What the organisation asks next, by rank: envelopes first, then one step of the career. */
	static String next(ServerPlayer p) {
		Profile profile = FactionsFeature.profile(p);
		RacketData d = data(p);
		if (profile.factionEnum() == null || profile.rank() < 1 || !d.ending().isEmpty()) {
			return null;
		}
		return switch (profile.rank()) {
			case 1 -> d.envelopes() >= 2 ? APPALTO : BUSTA;
			case 2 -> RIUNIONE;
			case 3 -> VOCI;
			case 4 -> BIVIO;
			default -> BUSTA;
		};
	}

	/** Starts a mission of the career. @return the mission, or null if nothing suitable is available */
	public static Mission start(ServerPlayer p, String template) {
		Profile profile = FactionsFeature.profile(p);
		Faction f = profile.factionEnum();
		if (f == null || active(p) != null) {
			return null;
		}
		Resident referente = FactionWorld.referente(f);
		if (referente == null) {
			return null;
		}
		long day = day(p);
		Mission m = switch (template) {
			case BUSTA -> {
				Resident shop = shopkeeper(p, f);
				yield shop == null ? null : new Mission(MissionsFeature.newId(p), BUSTA, List.of(place(shop), shop.displayName(), f.leader(),
						referente.displayName()), 0, shop.work().x(), shop.work().z(), shop.id().toString(), referente.id().toString(),
						CUT_CENTS, day + 1, f.id());
			}
			case APPALTO -> {
				Resident official = official(p);
				yield official == null ? null : new Mission(MissionsFeature.newId(p), APPALTO, List.of(official.fullName(), place(official),
						f.leader(), ""), 0, official.work().x(), official.work().z(), official.id().toString(), "", 50_000, day + 2, f.id());
			}
			case RIUNIONE -> {
				int[] at = MissionsFeature.street("Lungomare Dante Alighieri");
				yield at == null ? null : new Mission(MissionsFeature.newId(p), RIUNIONE, List.of("Lungomare Dante Alighieri", f.leader(), "", ""),
						0, at[0], at[1], "", "", 0, day + 2, f.id());
			}
			case VOCI -> {
				Resident suspect = suspect(f);
				yield suspect == null ? null : new Mission(MissionsFeature.newId(p), VOCI, List.of(suspect.displayName(), suspect.home().street(),
						f.leader(), ""), 0, suspect.targetX, suspect.targetZ, suspect.id().toString(), "", 0, day + 2, f.id());
			}
			case BIVIO -> {
				int[] at = MissionsFeature.street(f.meetingStreet());
				yield at == null ? null : new Mission(MissionsFeature.newId(p), BIVIO, List.of(f.meetingStreet(), f.leader(), referente.displayName(), ""),
						0, at[0], at[1], referente.id().toString(), "", 0, day + 3, f.id());
			}
			default -> null;
		};
		if (m == null) {
			return null;
		}
		MissionsFeature.add(p, m);
		save(p, data(p).offeredOn(day));
		String[] text = switch (template) {
			case BUSTA -> new String[]{"Passa di " + m.args().get(0) + ". " + m.args().get(1) + " sapi zoccu havi a fari.",
					"Passa da " + m.args().get(0) + ". " + m.args().get(1) + " sa cosa deve fare."};
			case APPALTO -> new String[]{"C'è na busta pi l'ufficiu tecnicu. Talìa ca è cosa dilicata.",
					"C'è una busta per l'ufficio tecnico. Attento, è una cosa delicata."};
			case RIUNIONE -> new String[]{"Dumani sira i famigghi s'arriunisciunu ô lungumari. Tu parri pi nuatri.",
					"Domani sera le famiglie si riuniscono sul lungomare. Tu parli per noi."};
			case VOCI -> new String[]{"Si dici ca " + m.args().get(0) + " parra assai. Vai a sentiri.",
					"Si dice che " + m.args().get(0) + " parli troppo. Vai a sentire."};
			default -> new String[]{"È arrivatu u mumentu. Ti aspettu nna " + m.args().get(0) + ".",
					"È arrivato il momento. Ti aspetto in " + m.args().get(0) + "."};
		};
		PhoneService.message(p, f.leader(), f.id(), text[0], text[1]);
		return m;
	}

	/**
	 * Where the shop is, for the envelope: never the name of the real shop, only its street, so that no real business is seen paying or refusing to pay an
	 * organisation (docs/ROADMAP.md, phase 10).
	 */
	private static String place(Resident r) {
		it.trapanimafia.world.CityRepository.Loaded city = it.trapanimafia.world.CityRepository.get();
		it.trapanimafia.world.CityLocator.StreetHit street = city == null || !r.work().hasPlace() ? null : it.trapanimafia.world.CityLocator.nearestStreet(city, r.work().x(), r.work().z(), 40);
		return street != null && street.name() != null ? street.name() : r.home().street();
	}

	/** A shopkeeper at work in the organisation's district, the nearest one not visited today. */
	private static Resident shopkeeper(ServerPlayer p, Faction f) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		long day = day(p);
		Resident best = null;
		double bestD = Double.MAX_VALUE;
		for (Resident r : census.residents()) {
			if (!r.alive || !SHOPKEEPERS.contains(r.profession()) || !r.work().hasPlace() || !r.faction.isEmpty()
					|| FactionWorld.district(r.work().x(), r.work().z()) != f || r.relation(p.getUUID()).memories.contains("busta:" + day)) {
				continue;
			}
			double d = Math.hypot(r.work().x() - p.getX(), r.work().z() - p.getZ());
			if (d < bestD) {
				bestD = d;
				best = r;
			}
		}
		return best;
	}

	private static Resident official(ServerPlayer p) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		Poi hall = MissionsFeature.nearestPoi(p, PoiKind.TOWNHALL);
		Resident best = null;
		double bestD = Double.MAX_VALUE;
		for (Resident r : census.residents()) {
			if (!r.alive || r.profession() != Profession.IMPIEGATO || !r.work().hasPlace() || !r.faction.isEmpty()) {
				continue;
			}
			double d = hall == null ? Math.hypot(r.work().x() - p.getX(), r.work().z() - p.getZ())
					: Math.hypot(r.work().x() - hall.blockX(), r.work().z() - hall.blockZ());
			if (d < bestD) {
				bestD = d;
				best = r;
			}
		}
		return best;
	}

	/** A low-ranking member of the organisation (never the contact or the referente). */
	private static Resident suspect(Faction f) {
		Census census = ResidentsFeature.census();
		Resident contact = FactionWorld.contact(f), referente = FactionWorld.referente(f);
		if (census == null) {
			return null;
		}
		for (Resident r : census.residents()) {
			if (r.alive && f.id().equals(r.faction) && r != contact && r != referente) {
				return r;
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ every second (mission tickers)

	static void tick(ServerLevel city, ServerPlayer p, Mission m, double distanceSq) {
		switch (m.template()) {
			case BUSTA -> {
				if (m.stage() == 1) {
					Resident referente = m.giverResident().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(m.giverResident()));
					if (referente != null && (m.targetX() != referente.targetX || m.targetZ() != referente.targetZ)) {
						MissionsFeature.update(p, m.at(1, referente.targetX, referente.targetZ, referente.id().toString()));
					}
				}
				if (distanceSq < 10 * 10) {
					MissionsFeature.appear(city, m.targetResident(), m.targetX(), m.targetZ(), null);
				}
			}
			case APPALTO, VOCI, BIVIO -> {
				if (distanceSq < 10 * 10) {
					MissionsFeature.appear(city, m.targetResident(), m.targetX(), m.targetZ(), null);
				}
				// at the crossroads the boss is there in person
				Faction mine = Faction.byId(m.faction());
				if (m.template().equals(BIVIO) && mine != null && distanceSq < 40 * 40) {
					Capi.appear(city, mine.capo(), m.targetX() + 2.5, m.targetZ() + 1.5, m.targetX(), m.targetZ(), 100);
				}
			}
			case RIUNIONE -> {
				if (distanceSq < 48 * 48) {
					Capi.meet(city, m.targetX(), m.targetZ() - 3, 20 * 20); // the four of them about nothing, while the others wait behind
				}
				if (distanceSq < 12 * 12) {
					Faction mine = Faction.byId(m.faction());
					int k = 0;
					for (Faction other : Faction.values()) {
						if (other == mine || k >= 2) {
							continue;
						}
						Resident rep = FactionWorld.referente(other);
						if (rep != null) {
							MissionsFeature.appear(city, rep.id().toString(), m.targetX() + (k == 0 ? 3 : -3), m.targetZ() + 2, null);
							k++;
						}
					}
				}
			}
			default -> {
			}
		}
	}

	// ------------------------------------------------------------------ outcomes

	/** The shopkeeper decides: pays, or refuses and calls the police. @return true if they paid */
	static boolean ask(ServerPlayer p, Mission m, Resident shop) {
		List<String> traits = shop.identity().traits();
		Resident.Relation rel = shop.relation(p.getUUID());
		long day = day(p);
		rel.remember("busta:" + day);
		// a shop of the neighbourhood committee never pays (its sticker is on the door)
		boolean committee = shop.work().hasPlace() && it.trapanimafia.core.ShopCommittee.member(shop.work().poiRef());
		boolean refuses = committee || rel.memories.contains("comitato") || traits.contains("ONESTO") || traits.contains("TESTARDO")
				|| (traits.contains("IRACONDO") && p.getRandom().nextBoolean())
				// the radio that laughs at the bosses makes the shopkeepers bolder
				|| p.getRandom().nextInt(100) < it.trapanimafia.core.Coraggio.radio.getAsInt();
		if (refuses) {
			rel.remember("comitato");
			rel.changeAffinity(-30);
			ResidentsFeature.markDirty();
			save(p, data(p).wasRefused());
			MissionsFeature.finish(p, m, "rifiutato", false);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(m.faction(), -5));
			TrapaniEvents.CRIME_COMMITTED.invoker().onCrime(p, "estorsione", 3, p.blockPosition(), shop.id());
			Faction f = Faction.byId(m.faction());
			if (f != null) {
				PhoneService.message(p, f.leader(), f.id(), "Ah, unn'ha vulutu? Va beni. Ci pinsamu nuatri, cu carma.",
						"Ah, non ha voluto? Va bene. Ci pensiamo noi, con calma.");
			}
			return false;
		}
		rel.changeAffinity(-15);
		rel.changeTrust(-10);
		ResidentsFeature.markDirty();
		Resident referente = m.giverResident().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(m.giverResident()));
		MissionsFeature.update(p, referente == null ? m.at(1, m.targetX(), m.targetZ(), "")
				: m.at(1, referente.targetX, referente.targetZ, referente.id().toString()));
		return true;
	}

	/** The player pays the envelope out of their own pocket, sparing the shopkeeper. */
	static boolean payInstead(ServerPlayer p, Mission m, Resident shop) {
		if (!EconomyService.pay(p, ENVELOPE_CENTS, "trapani_mafia.ledger.envelope", shop.displayName())) {
			return false;
		}
		Resident.Relation rel = shop.relation(p.getUUID());
		rel.remember("busta:" + day(p));
		rel.remember("aiutato_busta");
		rel.changeAffinity(25);
		rel.changeTrust(15);
		ResidentsFeature.markDirty();
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
		Resident referente = m.giverResident().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(m.giverResident()));
		MissionsFeature.update(p, referente == null ? m.at(1, m.targetX(), m.targetZ(), "")
				: m.at(1, referente.targetX, referente.targetZ, referente.id().toString()));
		return true;
	}

	static void deliver(ServerPlayer p, Mission m) {
		save(p, data(p).delivered());
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(m.faction(), 8));
		MissionsFeature.finish(p, m, "ok", true);
	}

	/** Reporting the racket to an officer: as with the first note, the organisation is over for the player. */
	static void report(ServerPlayer p, Mission m) {
		Profile profile = FactionsFeature.profile(p);
		FactionsFeature.setProfile(p, profile.withFaction("", 0).withReputation(m.faction(), -60).withReputation(Profile.JUSTICE, 35)
				.withFlag("collaboratore_giustizia"));
		if (!m.targetResident().isEmpty()) {
			Resident shop = ResidentsFeature.resident(UUID.fromString(m.targetResident()));
			if (shop != null) {
				shop.relation(p.getUUID()).changeAffinity(20);
				shop.relation(p.getUUID()).remember("difeso");
				ResidentsFeature.markDirty();
			}
		}
		MissionsFeature.finish(p, m, "denounced", false);
		PhoneService.notify(p, Component.literal("Maresciallo Lo Cascio"), "caserma", Component.translatable("trapani_mafia.sms.racket.reported"));
	}

	static void tender(ServerPlayer p, Mission m, Resident official, boolean deliver) {
		Faction f = Faction.byId(m.faction());
		if (!deliver) {
			MissionsFeature.finish(p, m, "rinuncia", false);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(m.faction(), -15).withReputation(Profile.JUSTICE, 5));
			if (f != null) {
				PhoneService.message(p, f.leader(), f.id(), "Unni c'è fiducia, unn'è cosa. Ricordatillu.", "Dove non c'è fiducia, non va bene. Ricordatelo.");
			}
			return;
		}
		List<String> traits = official.identity().traits();
		// under the anti-mafia interdiction nobody signs anything for the organisation's firm
		boolean accepts = !it.trapanimafia.core.Prefettura.interdicted.test(m.faction()) && (traits.contains("OPPORTUNISTA") || traits.contains("AMBIZIOSO")
				|| (!traits.contains("ONESTO") && p.getRandom().nextInt(10) < 4));
		if (accepts) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withRank(2).withReputation(m.faction(), 15));
			MissionsFeature.finish(p, m, "ok", true);
			if (f != null) {
				PhoneService.message(p, f.leader(), f.id(), "Bravu. Ora sì ca si un referenti.", "Bravo. Ora sì che sei un referente.");
			}
		} else {
			MissionsFeature.finish(p, m, "rifiutato", false);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(m.faction(), -10));
			TrapaniEvents.CRIME_COMMITTED.invoker().onCrime(p, "corruzione", 3, p.blockPosition(), official.id());
		}
	}

	/** The meeting of the families: truce, respect or giving ground. */
	static void meeting(ServerPlayer p, Mission m, String choice) {
		Faction mine = Faction.byId(m.faction());
		int relation, rep, city;
		switch (choice) {
			case "tregua" -> {
				relation = 15;
				rep = 5;
				city = 2;
			}
			case "rispetto" -> {
				relation = -15;
				rep = 15;
				city = -5;
			}
			default -> {
				relation = 25;
				rep = -10;
				city = 3;
			}
		}
		int k = 0;
		for (Faction other : Faction.values()) {
			if (other != mine && k < 2) {
				FactionsFeature.changeRelation(p.level().getServer(), mine, other, relation);
				k++;
			}
		}
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withRank(3).withReputation(m.faction(), rep).withReputation(Profile.CITY, city));
		MissionsFeature.finish(p, m, choice, false);
	}

	/** The rumours about a member: cover him, report him to the bosses, or take him to the Carabinieri. */
	static void rumours(ServerPlayer p, Mission m, Resident suspect, String choice) {
		Profile profile = FactionsFeature.profile(p).withRank(4);
		switch (choice) {
			case "proteggi" -> {
				suspect.relation(p.getUUID()).changeAffinity(30);
				profile = profile.withReputation(m.faction(), -5);
			}
			case "riferisci" -> {
				suspect.faction = "";
				suspect.factionRank = 0;
				suspect.relation(p.getUUID()).changeAffinity(-40);
				suspect.relation(p.getUUID()).remember("allontanato");
				profile = profile.withReputation(m.faction(), 10);
			}
			default -> {
				suspect.faction = "";
				suspect.factionRank = 0;
				suspect.relation(p.getUUID()).changeAffinity(40);
				suspect.relation(p.getUUID()).remember("accompagnato_carabinieri");
				profile = profile.withReputation(m.faction(), -30).withReputation(Profile.JUSTICE, 20);
			}
		}
		ResidentsFeature.markDirty();
		FactionsFeature.setProfile(p, profile);
		MissionsFeature.finish(p, m, choice, false);
	}

	/** The crossroads: take command, collaborate with justice, or leave everything. Three endings. */
	static void crossroads(ServerPlayer p, Mission m, String choice) {
		Profile profile = FactionsFeature.profile(p);
		String titleKey;
		switch (choice) {
			case "comando" -> {
				profile = profile.withRank(5).withReputation(m.faction(), 30).withReputation(Profile.CITY, -20).withReputation(Profile.JUSTICE, -20);
				titleKey = "trapani_mafia.racket.ending.boss";
			}
			case "collabora" -> {
				profile = profile.withFaction("", 0).withReputation(m.faction(), -100).withReputation(Profile.JUSTICE, 40).withFlag("collaboratore_giustizia");
				titleKey = "trapani_mafia.racket.ending.witness";
			}
			default -> {
				profile = profile.withFaction("", 0).withReputation(m.faction(), -30).withReputation(Profile.CITY, 10);
				titleKey = "trapani_mafia.racket.ending.new_life";
			}
		}
		Faction left = Faction.byId(m.faction());
		if (left != null) {
			Capi.epilogue(p.level(), left.capo(), m.targetX() + 2.5, m.targetZ() + 1.5, p, choice);
		}
		FactionsFeature.setProfile(p, profile);
		save(p, data(p).ended(choice));
		MissionsFeature.finish(p, m, choice, false);
		p.connection.send(new ClientboundSetTitlesAnimationPacket(20, 120, 40));
		p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(titleKey).withStyle(ChatFormatting.GOLD)));
		p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(titleKey + ".subtitle")));
		p.sendSystemMessage(Component.translatable(titleKey + ".epilogue").withStyle(ChatFormatting.ITALIC));
		// the next morning it is on the front page
		String photo = switch (choice) {
			case "comando" -> left == null || it.trapanimafia.core.TrapaniConfig.get().gameplay.schoolMode ? "comitato" : Foto.of(left.capo());
			case "collabora" -> "tribunale";
			default -> "vita_nuova";
		};
		String page = "trapani_mafia.gazzetta.finale." + (choice.equals("comando") || choice.equals("collabora") ? choice : "lascia"), family = left == null ? "=" : left.nameKey();
		java.util.UUID reader = p.getUUID();
		it.trapanimafia.core.TrapaniScheduler.later(260, server -> {
			ServerPlayer there = server.getPlayerList().getPlayer(reader);
			if (there != null) {
				Gazzetta.print(there, page + ".title", page + ".text|" + family, photo);
			}
		});
	}

	static boolean isOfficerOnDuty(Resident r) {
		return r.profession().lawEnforcement() && r.activity == Activity.WORK;
	}
}
