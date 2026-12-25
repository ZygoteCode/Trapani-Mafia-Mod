package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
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
 * The volunteer camp on a confiscated estate (phase 10 [4]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.4): the great olive grove east of the town, taken from an organisation
 * of the game and given to an invented cooperative, «Terra Ritrovata». Twice a year young people of the town go and work there for two days, in June for the wheat
 * and in November for the olives, with whoever of the cooperative leads them. The player may join them for a morning: what they get is the thanks of those they worked
 * with, never money.
 */
final class Campo implements DialogueOptions.Provider {
	static final String COOPERATIVE = "Cooperativa «Terra Ritrovata»";
	/** The days of the camp in the cycle of the town: the wheat in June, the olives in November. */
	private static final int[] DAYS = {12, 13, 23, 24};
	private static final double MORNING = 7.8, NOON = 12.6, AFTERNOON = 16, EVENING = 19;
	/** How long one has to work among them for the morning to count, in ticks. */
	private static final int SHIFT = 2400;
	private static int[] middle;
	private static Object of;
	/** Who is working at the camp today: player, ticks spent there; and who has had the thanks. */
	private static final Map<UUID, Integer> WORKING = new HashMap<>();
	private static final Map<UUID, Long> THANKED = new HashMap<>();

	static void register() {
		DialogueOptions.register(new Campo());
		Programme.register(Campo::duty);
		SetUps.register(Campo::setUps);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 20 == 7) {
				tick(level);
			}
		});
	}

	static boolean today(long day) {
		int cycle = CityCalendar.cycleDay(day);
		for (int d : DAYS) {
			if (d == cycle) {
				return true;
			}
		}
		return false;
	}

	private static boolean working(double hour) {
		return hour >= MORNING && hour < NOON || hour >= AFTERNOON && hour < EVENING;
	}

	/** The middle of the largest olive grove of the map: the estate. */
	static synchronized int[] middle() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || of == city.data()) {
			return middle;
		}
		of = city.data();
		middle = null;
		double best = 0;
		for (Area a : city.data().areas()) {
			if (a.kind() == AreaKind.ORCHARD && a.shape().areaSquareMetres() > best) {
				best = a.shape().areaSquareMetres();
				double[] c = a.shape().centroid();
				middle = new int[] {(int) Math.floor(c[0] / 10), (int) Math.floor(c[1] / 10)};
			}
		}
		return middle;
	}

	/** The young of the town who give two days, one in twenty of those who study or look for work; the one of the cooperative who leads them. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!today(day) || !working(hour)) {
			return null;
		}
		int[] m = middle();
		if (m == null) {
			return null;
		}
		int age = r.identity().age();
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ 0xCA3B0L);
		boolean young = age >= 18 && age <= 32 && (r.profession() == Profession.STUDENTE || r.profession() == Profession.DISOCCUPATO);
		boolean leads = age >= 35 && age <= 62 && r.profession() == Profession.DISOCCUPATO && Math.floorMod(h, 400L) == 0;
		if (!leads && !(young && Math.floorMod(h, 20L) == 0)) {
			return null;
		}
		int k = (int) Math.floorMod(h >>> 8, 24L);
		return new Programme.Duty(Activity.WORK, m[0] + (k % 6) * 4 - 10, m[1] + (k / 6) * 4 - 6);
	}

	/** The tent of the cooperative, the long table with the water, the crates, the notice board with the programme. */
	private static List<SetUps.SetUp> setUps(long day) {
		int[] m = middle();
		if (!today(day) || m == null) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		int x = m[0], z = m[1] + 10;
		out.add(new SetUps.SetUp("campo/tenda", x, z, 6.5, 20, () -> {
			int y = CityTerrain.streetY(x, z) + 1;
			return new Pieces().add("ombrellone_mercato_bianco", x, y, z, 0).add("ombrellone_mercato_bianco", x + 4, y, z, 0)
					.add("tavolo_lungo", x + 1, y, z + 1, 0).add("cassa_legno", x - 2, y, z + 2, 0).add("cassa_legno", x - 2, y + 1, z + 2, 0)
					.add("cassa_legno", x + 6, y, z + 2, 0).add("bacheca", x + 2, y, z - 2, 2).blocks();
		}).vicino(18)); // among the olive trees, where there is room for it
		return out;
	}

	/** Whether somebody is one of the camp today: the dialogue offers to lend a hand. */
	private static boolean ofCamp(Resident r, long day, double hour) {
		Programme.Duty d = duty(r, day, hour);
		return d != null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (ofCamp(r, day, CityCalendar.hour(clock)) && !WORKING.containsKey(p.getUUID()) && THANKED.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			out.add(new DialogueOptions.Option("campo", Component.translatable("trapani_mafia.campo.option"), 30));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"campo".equals(id)) {
			return null;
		}
		WORKING.put(p.getUUID(), 0);
		p.sendSystemMessage(Component.translatable("trapani_mafia.campo.started", COOPERATIVE).withStyle(ChatFormatting.GREEN));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "campo_volontari", null).orElse(null));
	}

	/** Every second: who works among them, in the hours of work, near the grove; at the end of the shift, the thanks. */
	private static void tick(ServerLevel level) {
		if (WORKING.isEmpty()) {
			return;
		}
		long clock = level.getOverworldClockTime(), day = CityCalendar.day(clock);
		int[] m = middle();
		for (ServerPlayer p : level.players()) {
			Integer done = WORKING.get(p.getUUID());
			if (done == null || m == null) {
				continue;
			}
			if (!today(day)) {
				WORKING.remove(p.getUUID());
				continue;
			}
			if (working(CityCalendar.hour(clock)) && Math.hypot(p.getX() - m[0], p.getZ() - m[1]) < 70) {
				done += 20;
				WORKING.put(p.getUUID(), done);
			}
			if (done >= SHIFT) {
				WORKING.remove(p.getUUID());
				THANKED.put(p.getUUID(), day);
				thank(level, p, m);
			}
		}
	}

	/** The thanks: of each one who worked beside them, of the town, of the cooperative; no money, not one euro. */
	private static void thank(ServerLevel level, ServerPlayer p, int[] m) {
		int friends = 0;
		for (CittadinoEntity e : ResidentsFeature.director().activeEntities()) {
			Resident r = ResidentsFeature.resident(e.residentId());
			if (r != null && e.distanceTo(p) < 60 && ofCamp(r, CityCalendar.day(level.getOverworldClockTime()), CityCalendar.hour(level.getOverworldClockTime()))) {
				r.relation(p.getUUID()).changeAffinity(8);
				r.relation(p.getUUID()).remember("campo_volontariato");
				friends++;
			}
		}
		ResidentsFeature.markDirty();
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
		boolean olives = CityCalendar.cycleDay(CityCalendar.day(level.getOverworldClockTime())) >= 23;
		p.sendSystemMessage(Component.translatable("trapani_mafia.campo.done", friends).withStyle(ChatFormatting.GREEN));
		PhoneService.notify(p, Component.literal(COOPERATIVE), "campo", Component.translatable(olives ? "trapani_mafia.campo.thanks_olive" : "trapani_mafia.campo.thanks_grano"));
	}
}
