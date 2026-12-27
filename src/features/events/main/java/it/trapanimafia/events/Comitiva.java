package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Going out «in comitiva» (phase 16 [NC-31]): in the evening one asks a friend whether to go out together; the friend calls one or two of theirs and they
 * meet at the stroll place nearest to where one is. When the player gets there the comitiva walks with them, talking with the hands, and now and then
 * somebody says something; by a bar the player may stand a round of granite; at half past eleven, or when the player says goodnight, they go home, a bit
 * more friends than before.
 */
public final class Comitiva implements DialogueOptions.Provider {
	/** From when to when one goes out; how much a friend must like the player; the ages of who goes out. */
	static final double FROM = 18.5, LAST_ASK = 22.5, HOME = 23.5;
	static final int AFFINITY = 30, YOUNGEST = 16, OLDEST = 50, FRIENDS = 2, LINES = 8;
	/** A round of granite for each, in cents; how near a bar must be for the round; how often somebody says something, in ticks. */
	static final long ROUND = 250;
	static final double BAR = 14, MET = 10, LOST = 64;
	static final int TALK = 900;

	/** An evening out: where they meet, who comes, since when they walk with the player, until when; whether the round has been stood. */
	private static final class Uscita {
		final int x, z;
		final String place;
		final List<UUID> members;
		final long day;
		long walking = -1, lost = -1;
		boolean round;

		Uscita(int x, int z, String place, List<UUID> members, long day) {
			this.x = x;
			this.z = z;
			this.place = place;
			this.members = members;
			this.day = day;
		}
	}

	private static final Map<UUID, Uscita> OUT = new HashMap<>();
	/** Who of the town goes where tonight: the duty of the meeting. */
	private static final Map<UUID, int[]> MEETING = new HashMap<>();
	private static final Map<UUID, Long> ASKED = new HashMap<>();

	private Comitiva() {
	}

	/** Who is walking with a player now, when they are out together; nobody otherwise (phase 30 [DD-7]). */
	public static List<UUID> con(ServerPlayer p) {
		Uscita u = OUT.get(p.getUUID());
		return u == null || u.walking < 0 ? List.of() : List.copyOf(u.members);
	}

	static void register() {
		DialogueOptions.register(new Comitiva());
		Programme.register(Comitiva::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 13) {
				tick(server);
			}
		});
	}

	/** Whether somebody of the town goes out in the evening: of the right age, alive, of no organisation, not at work at that hour. */
	static boolean goesOut(Resident r) {
		int age = r.identity().age();
		return r.alive && r.faction.isEmpty() && age >= YOUNGEST && age <= OLDEST && r.home() != null;
	}

	/**
	 * Who comes along when a friend is asked: their friends first, then neighbours of about their age, at most two, of those who go out in the evening;
	 * always the same ones on a day. Pure.
	 */
	static List<Resident> companions(Census census, Resident friend, long day) {
		List<Resident> out = new ArrayList<>();
		for (UUID id : friend.family().friends()) {
			Resident r = census.get(id);
			if (r != null && r != friend && goesOut(r) && !out.contains(r) && out.size() < FRIENDS) {
				out.add(r);
			}
		}
		if (out.size() < FRIENDS) {
			List<Resident> near = new ArrayList<>();
			for (Resident r : census.residents()) {
				if (r != friend && goesOut(r) && !out.contains(r) && Math.abs(r.identity().age() - friend.identity().age()) <= 6
						&& Math.hypot(r.home().doorX() - friend.home().doorX(), r.home().doorZ() - friend.home().doorZ()) <= 120) {
					near.add(r);
				}
			}
			near.sort(java.util.Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0xC0E1L)));
			for (Resident r : near) {
				if (out.size() >= FRIENDS) {
					break;
				}
				out.add(r);
			}
		}
		return out;
	}

	/** Those who are coming go to the meeting place, and wait there for the player. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		int[] at = MEETING.get(r.id());
		if (at == null || at[2] != (int) day || hour < FROM || hour >= HOME) {
			return null;
		}
		return new Programme.Duty(Activity.PASSEGGIATA, at[0] + (int) Math.floorMod(r.id().getLeastSignificantBits(), 3L) - 1, at[1] + (int) Math.floorMod(r.id().getMostSignificantBits(), 3L) - 1);
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null || OUT.isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		var director = ResidentsFeature.director();
		var it = OUT.entrySet().iterator();
		while (it.hasNext()) {
			var e = it.next();
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			Uscita u = e.getValue();
			if (p == null || u.day != day || hour >= HOME || hour < FROM - 1) {
				end(p, u, director, true);
				it.remove();
				continue;
			}
			List<CittadinoEntity> here = new ArrayList<>();
			for (UUID id : u.members) {
				CittadinoEntity c = director == null ? null : director.entityOf(id);
				if (c != null && !c.isRemoved()) {
					here.add(c);
				}
			}
			if (u.walking < 0) {
				// the meeting: the player at the place, and at least one of them there
				if (Math.hypot(p.getX() - u.x, p.getZ() - u.z) <= MET && here.stream().anyMatch(c -> c.distanceTo(p) <= 16)) {
					u.walking = now;
					for (CittadinoEntity c : here) {
						c.face(p, 60);
						c.habit(Gesto.CHIACCHIERA);
					}
					if (!here.isEmpty()) {
						say(here.getFirst(), "trapani_mafia.comitiva.ciao");
					}
				}
				continue;
			}
			boolean near = false;
			for (CittadinoEntity c : here) {
				if (now % 200 < 20 || c.following() == null) {
					c.follow(p, 1.0, 240);
				}
				near |= c.distanceTo(p) <= LOST;
			}
			if (!near) {
				u.lost = u.lost < 0 ? now : u.lost;
				if (now - u.lost > 1200) {
					end(p, u, director, false);
					it.remove();
				}
				continue;
			}
			u.lost = -1;
			if ((now - u.walking) % TALK < 20 && now - u.walking > 100 && !here.isEmpty()) {
				CittadinoEntity c = here.get((int) Math.floorMod(now / TALK, (long) here.size()));
				say(c, "trapani_mafia.comitiva.battuta." + Math.floorMod(now / TALK + c.getId(), (long) LINES));
			}
		}
	}

	/** The evening is over: the goodbye, and the friendship that grows for whoever walked together. */
	private static void end(ServerPlayer p, Uscita u, it.trapanimafia.residents.sim.PopulationDirector director, boolean late) {
		for (UUID id : u.members) {
			MEETING.remove(id);
			CittadinoEntity c = director == null ? null : director.entityOf(id);
			if (c != null) {
				c.stopFollowing();
				c.habit(null);
			}
			Resident r = ResidentsFeature.resident(id);
			if (r != null && p != null && u.walking >= 0) {
				Resident.Relation rel = r.relation(p.getUUID());
				rel.changeAffinity(3);
				rel.remember("comitiva");
			}
		}
		ResidentsFeature.markDirty();
		if (p != null && u.walking >= 0) {
			CittadinoEntity c = director == null || u.members.isEmpty() ? null : director.entityOf(u.members.getFirst());
			if (c != null) {
				say(c, late ? "trapani_mafia.comitiva.tardi" : "trapani_mafia.comitiva.persi");
			}
			p.sendOverlayMessage(Component.translatable("trapani_mafia.comitiva.finita").withStyle(ChatFormatting.GOLD));
		}
	}

	private static String text(String code, String key, Object... args) {
		return ModLang.text(code, key, args);
	}

	private static void say(CittadinoEntity c, String key, Object... args) {
		String ital = text("it_it", key, args), eng = text("en_us", key, args), sic = text("scn_it", key, args);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		c.say(main, ital, eng, 120);
	}

	private static DialogueOptions.Reply reply(String key, Object... args) {
		String ital = text("it_it", key, args), eng = text("en_us", key, args), sic = text("scn_it", key, args);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new Spoken(main, ital, eng, "comune"));
	}

	private static boolean nearBar(ServerPlayer p) {
		for (var kind : new it.trapanimafia.world.city.CityEnums.PoiKind[] {it.trapanimafia.world.city.CityEnums.PoiKind.BAR, it.trapanimafia.world.city.CityEnums.PoiKind.CAFE,
				it.trapanimafia.world.city.CityEnums.PoiKind.ICE_CREAM, it.trapanimafia.world.city.CityEnums.PoiKind.PASTRY}) {
			var poi = it.trapanimafia.missions.MissionsFeature.nearestPoi(p, kind);
			if (poi != null && Math.hypot(poi.blockX() - p.getX(), poi.blockZ() - p.getZ()) <= BAR) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Uscita u = OUT.get(p.getUUID());
		if (u != null) {
			if (u.walking >= 0 && u.members.contains(r.id())) {
				if (!u.round && nearBar(p)) {
					out.add(new DialogueOptions.Option("comitiva_giro", Component.translatable("trapani_mafia.comitiva.offro"), 60));
				}
				out.add(new DialogueOptions.Option("comitiva_notte", Component.translatable("trapani_mafia.comitiva.buonanotte"), 30));
			}
			return;
		}
		if (hour >= FROM && hour < LAST_ASK && goesOut(r) && r.relation(p.getUUID()).affinity >= AFFINITY && ASKED.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			out.add(new DialogueOptions.Option("comitiva_usciamo", Component.translatable("trapani_mafia.comitiva.usciamo"), 45));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("comitiva_")) {
			return null;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		switch (id) {
			case "comitiva_usciamo" -> {
				ASKED.put(p.getUUID(), day);
				Census census = ResidentsFeature.census();
				// one time in four the friend cannot: work early tomorrow
				if (census == null || Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day), 4L) == 0) {
					return reply("trapani_mafia.comitiva.non_posso");
				}
				PlaceBook.Place spot = PlaceBook.nearest(PlaceBook.get().strollSpots, p.getBlockX(), p.getBlockZ());
				int x = spot == null ? p.getBlockX() : spot.x(), z = spot == null ? p.getBlockZ() : spot.z();
				String place = spot == null || spot.name() == null || spot.name().isEmpty()
						? it.trapanimafia.world.CityPlaces.describe(it.trapanimafia.world.CityRepository.get(), x, z).street() : spot.name();
				place = place == null ? "Trapani" : place;
				List<UUID> members = new ArrayList<>();
				members.add(r.id());
				List<Resident> others = companions(census, r, day);
				others.forEach(o -> members.add(o.id()));
				for (UUID m : members) {
					MEETING.put(m, new int[] {x, z, (int) day});
				}
				OUT.put(p.getUUID(), new Uscita(x, z, place, members, day));
				p.sendSystemMessage(Component.translatable("trapani_mafia.comitiva.appuntamento", place).withStyle(ChatFormatting.GOLD));
				return others.isEmpty() ? reply("trapani_mafia.comitiva.si_solo", place) : reply("trapani_mafia.comitiva.si", place, others.getFirst().identity().firstName());
			}
			case "comitiva_giro" -> {
				Uscita u = OUT.get(p.getUUID());
				if (u == null || u.round) {
					return null;
				}
				long cost = ROUND * (u.members.size() + 1);
				if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.granite", r.displayName())) {
					return reply("trapani_mafia.comitiva.niente_soldi");
				}
				u.round = true;
				for (UUID m : u.members) {
					Resident f = ResidentsFeature.resident(m);
					if (f != null) {
						f.relation(p.getUUID()).changeAffinity(4);
					}
				}
				ResidentsFeature.markDirty();
				return reply("trapani_mafia.comitiva.grazie_giro");
			}
			case "comitiva_notte" -> {
				Uscita u = OUT.remove(p.getUUID());
				if (u == null) {
					return null;
				}
				end(p, u, ResidentsFeature.director(), true);
				return reply("trapani_mafia.comitiva.bona_sirata");
			}
			default -> {
				return null;
			}
		}
	}
}
