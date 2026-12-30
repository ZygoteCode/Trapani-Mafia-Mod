package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The lands of the cooperative (phase 16 [NC-49]; docs/studi/IMPRESA_TERRA_LAVORO.md [IT-51]): the estate of «Terra Ritrovata», the great olive grove taken from an
 * organisation ({@link Campo#middle()}), is worked every working morning by a few members of the cooperative. A player who asks one of them becomes a working member
 * too: a shift is a morning among them on the land, paid the same to everybody and by contract. The cooperative pays its members and makes nobody rich; what the land
 * gives goes to its shop. Whoever is in an organisation is not taken, and a member who joins one is paid no more. On the days of the volunteer camp the members lead
 * the young ({@link Campo}), and the shift is not paid: those mornings are given.
 */
final class Terre implements DialogueOptions.Provider {
	static final String FLAG = "socio_terra";
	/** The hours of the shift. */
	static final double FROM = 7, TO = 12.5;
	/** How long one works among them for the shift to count, in ticks; the social wage of a shift, in cents. */
	static final int SHIFT = 2400;
	static final long WAGE = 3500;
	/** How near the middle of the estate one works, in blocks. */
	private static final double ON_LAND = 70;
	/** What is done on the land in each part of the cycle: the last day of each and its name. */
	private static final int[] UNTIL = {4, 9, 15, 20, 22, 27};
	private static final String[] SEASONS = {"potatura", "orto", "grano", "orto_estate", "vendemmia", "olive"};

	/** The shift of a member today: how long they have worked; whether it is paid. */
	private record Turno(long day, int ticks, boolean paid) {
	}

	private static final Map<UUID, Turno> SHIFTS = new HashMap<>();
	/** Who has had the wage of a day: written with the world. */
	private static final it.trapanimafia.core.Oggi PAGATI = new it.trapanimafia.core.Oggi("terre");

	private Terre() {
	}

	static void register() {
		DialogueOptions.register(new Terre());
		Programme.register(Terre::duty);
		SetUps.register(Terre::setUps);
		Riparo.mondo(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 20 == 11) {
				tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SHIFTS.clear());
	}

	/** Whether the land is worked: the mornings of the working days, not on feasts. Pure. */
	static boolean open(long day, double hour) {
		return !CityCalendar.holiday(day) && CityCalendar.weekday(day) <= 5 && hour >= FROM && hour < TO;
	}

	/** What is done on the land on a day, by the part of the year: pruning, the garden, the wheat, the summer garden, the grapes, the olives. Pure. */
	static String season(long day) {
		int d = Math.floorMod(CityCalendar.cycleDay(day), CityCalendar.CYCLE);
		for (int k = 0; k < UNTIL.length; k++) {
			if (d <= UNTIL[k]) {
				return SEASONS[k];
			}
		}
		return SEASONS[SEASONS.length - 1];
	}

	/** Whether a citizen is a member of the cooperative who works its land: out of the organisations, without work elsewhere, always the same ones. Pure. */
	static boolean member(Resident r) {
		int age = r.identity().age();
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ 0x7E44EL);
		return r.faction.isEmpty() && age >= 22 && age <= 64 && r.profession() == Profession.DISOCCUPATO && Math.floorMod(h, 120L) == 0;
	}

	/** The members on the land in the hours of the shift, each in a row of the grove, a different one every day. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!open(day, hour) || Campo.today(day) || !member(r)) {
			return null;
		}
		int[] m = Campo.middle();
		if (m == null) {
			return null;
		}
		int k = (int) Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x51L), 16L);
		return new Programme.Duty(Activity.WORK, m[0] + (k % 4) * 5 - 8, m[1] + (k / 4) * 5 - 8);
	}

	/** The crates of the morning at the edge of the grove, and the long table with the water. */
	private static List<SetUps.SetUp> setUps(long day) {
		int[] m = Campo.middle();
		if (m == null || Campo.today(day) || CityCalendar.holiday(day) || CityCalendar.weekday(day) > 5) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		int x = m[0] - 6, z = m[1] - 12;
		out.add(new SetUps.SetUp("terre/cassette", x, z, FROM - 0.5, TO + 0.5, () -> {
			int y = CityTerrain.streetY(x, z) + 1;
			Pieces all = new Pieces().add("cassa_legno", x, y, z, 0).add("cassa_legno", x + 1, y, z, 0).add("cassa_legno", x, y + 1, z, 0)
					.add("cassa_legno", x + 3, y, z + 1, 1).add("tavolo_lungo", x + 5, y, z, 0);
			// with every piece of land that is won there are more of them (phase 25 [IT-51])
			int[][] more = {{1, 1, 0}, {4, 0, 1}, {3, 1, 1}, {-1, 0, 0}, {-1, 1, 0}, {-2, 0, 0}, {4, 1, 1}, {-2, 1, 0}};
			for (int k = 0; k < Math.min(more.length, it.trapanimafia.core.TerraRitrovata.casse.getAsInt() - 4); k++) {
				all.add("cassa_legno", x + more[k][0], y + more[k][1], z + more[k][2], 0);
			}
			if (it.trapanimafia.core.TerraRitrovata.ripianta.getAsBoolean()) {
				for (int k = 0; k < 4; k++) {
					all.add("piantina_limone", x + 7 + k, CityTerrain.streetY(x + 7 + k, z + 2) + 1, z + 2, k);
				}
			}
			return all.blocks();
		}));
		return out;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (member(r) && !FactionsFeature.profile(p).has(FLAG)) {
			out.add(new DialogueOptions.Option("terre_socio", Component.translatable("trapani_mafia.terre.option"), 35));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"terre_socio".equals(id)) {
			return null;
		}
		Profile profile = FactionsFeature.profile(p);
		if (!profile.faction().isEmpty()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.terre.no").withStyle(ChatFormatting.RED));
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "terre_no", null).orElse(null));
		}
		FactionsFeature.setProfile(p, profile.withFlag(FLAG));
		p.sendSystemMessage(Component.translatable("trapani_mafia.terre.socio", Money.format(WAGE)).withStyle(ChatFormatting.GREEN));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "terre_socio", null).orElse(null));
	}

	/** Every second: the members on the land in the hours of the shift; at the end of it, the wage. */
	private static void tick(ServerLevel level) {
		long clock = level.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		int[] m = Campo.middle();
		if (m == null || !open(day, hour) || Campo.today(day)) {
			return;
		}
		for (ServerPlayer p : level.players()) {
			Profile profile = FactionsFeature.profile(p);
			if (!profile.has(FLAG) && it.trapanimafia.core.TerraRitrovata.quota.applyAsInt(p) == 0 || Math.hypot(p.getX() - m[0], p.getZ() - m[1]) >= ON_LAND) {
				continue;
			}
			Turno t = SHIFTS.get(p.getUUID());
			if (t == null || t.day != day) {
				t = new Turno(day, 0, PAGATI.getOrDefault(p.getUUID(), -1) == day);
				if (t.paid) {
					SHIFTS.put(p.getUUID(), t);
					continue;
				}
				p.sendSystemMessage(Component.translatable("trapani_mafia.terre.inizio", Component.translatable("trapani_mafia.terre.stagione." + season(day)))
						.withStyle(ChatFormatting.GREEN));
			}
			if (t.paid) {
				continue;
			}
			t = new Turno(day, t.ticks + 20, false);
			if (t.ticks >= SHIFT) {
				t = new Turno(day, t.ticks, true);
				SHIFTS.put(p.getUUID(), t);
				PAGATI.put(p.getUUID(), day);
				pay(level, p, profile);
			}
			SHIFTS.put(p.getUUID(), t);
		}
	}

	/** The wage of the shift, the same for everybody, into the bank; the thanks of who worked beside; nothing for who is in an organisation. */
	private static void pay(ServerLevel level, ServerPlayer p, Profile profile) {
		if (!profile.faction().isEmpty()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.terre.no").withStyle(ChatFormatting.RED));
			return;
		}
		int share = it.trapanimafia.core.TerraRitrovata.quota.applyAsInt(p);
		long wage = share > 0 ? WAGE * share / 100 : WAGE; // whoever is learning again how one gets up in the morning (phase 30 [DD-24])
		EconomyService.earn(p, wage, true, "trapani_mafia.ledger.turno_terre", "trapani_mafia.controparte.cooperativa");
		long day = CityCalendar.day(level.getOverworldClockTime());
		it.trapanimafia.core.TerraRitrovata.turno.accept(p, day);
		if (ResidentsFeature.director() != null) {
			for (CittadinoEntity e : ResidentsFeature.director().activeEntities()) {
				Resident r = ResidentsFeature.resident(e.residentId());
				if (r != null && member(r) && e.distanceTo(p) < 40) {
					r.relation(p.getUUID()).changeAffinity(3);
				}
			}
			ResidentsFeature.markDirty();
		}
		FactionsFeature.setProfile(p, profile.withReputation(Profile.CITY, 1));
		p.sendSystemMessage(Component.translatable("trapani_mafia.terre.fine", Money.format(wage)).withStyle(ChatFormatting.GREEN));
		PhoneService.notify(p, Component.literal(Campo.COOPERATIVE), "terre", Component.translatable("trapani_mafia.terre.grazie." + season(day)));
	}
}
