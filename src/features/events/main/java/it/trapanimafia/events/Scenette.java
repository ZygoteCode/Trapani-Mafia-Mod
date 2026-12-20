package it.trapanimafia.events;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Little scenes of the neighbourhood (phase 16 [NC-30, NC-31]): two neighbours who meet near a player act a short scene in four lines, with the speech
 * bubbles: the washing that drips on the balcony below, the scooter in front of the door, the cat and the sardines, who carries the vara this year, the
 * radio too loud. When a third neighbour stands by, the scene is for three voices, in six lines: the car in double file, the parcel left with the wrong
 * neighbour, the match of the Granata, the scirocco and the washing, the prices of the market, the dog of the third floor. Now and then, never twice in a
 * row for the same pair.
 */
final class Scenette {
	static final int SCENES = 5, LINES = 4, GAP = 60, PAIR = 4, NEIGHBOURS = 20, AROUND = 24;
	/** The scenes for three voices: who says each of the six lines, A and B the two who met, C the one who joins. */
	static final String[] VOICES = {"ACBABC", "ABCACB", "ABCBAC", "ABCBAC", "ABCACB", "ABCABC"};
	static final int TRIO_LINES = 6;

	/** A scene being acted: the two, the scene, the next line, when. */
	static final class Recita {
		final CittadinoEntity a, b;
		/** The third voice, or null for a scene of two. */
		final CittadinoEntity c;
		final int scene;
		int line;
		long next;

		Recita(CittadinoEntity a, CittadinoEntity b, CittadinoEntity c, int scene, long next) {
			this.a = a;
			this.b = b;
			this.c = c;
			this.scene = scene;
			this.next = next;
		}

		int lines() {
			return c == null ? LINES : TRIO_LINES;
		}

		CittadinoEntity speaker() {
			return c == null ? (line % 2 == 0 ? a : b) : switch (voice(scene, line)) {
				case 'A' -> a;
				case 'B' -> b;
				default -> c;
			};
		}

		String key() {
			return (c == null ? "trapani_mafia.scenette." : "trapani_mafia.scenette3.") + scene + "." + line;
		}
	}

	/** Who says a line of a scene for three: A, B or C. */
	static char voice(int scene, int line) {
		return VOICES[scene].charAt(line);
	}

	private static final List<Recita> ON = new ArrayList<>();
	private static final Map<UUID, Long> LAST = new HashMap<>();

	private Scenette() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Scenette::tick);
	}

	/** Whether two residents are neighbours: their doors near each other. */
	static boolean neighbours(Resident a, Resident b) {
		return a != b && a.home() != null && b.home() != null && Math.hypot(a.home().doorX() - b.home().doorX(), a.home().doorZ() - b.home().doorZ()) <= NEIGHBOURS;
	}

	private static void say(CittadinoEntity npc, String key) {
		String it = ModLang.text("it_it", key), en = ModLang.text("en_us", key), scn = ModLang.text("scn_it", key);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> it;
			case "en" -> en;
			default -> scn;
		};
		npc.say(main, it, en, GAP + 30);
	}

	/** A neighbour of one of the two who stands near them, or null. */
	private static CittadinoEntity third(List<CittadinoEntity> near, CittadinoEntity a, CittadinoEntity b) {
		for (CittadinoEntity c : near) {
			if (c != a && c != b && Math.min(c.distanceTo(a), c.distanceTo(b)) <= PAIR && (neighbours(a.resident(), c.resident()) || neighbours(b.resident(), c.resident()))) {
				return c;
			}
		}
		return null;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long now = city.getGameTime();
		ON.removeIf(r -> {
			if (r.a.isRemoved() || r.b.isRemoved() || r.c != null && r.c.isRemoved() || r.line >= r.lines()) {
				return true;
			}
			if (now >= r.next) {
				say(r.speaker(), r.key());
				r.line++;
				r.next = now + GAP;
			}
			return false;
		});
		if (server.getTickCount() % 600 != 211 || ON.size() >= 2) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (city.getRandom().nextInt(3) != 0) {
				continue;
			}
			List<CittadinoEntity> near = city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(AROUND), e -> e.resident() != null);
			for (int i = 0; i < near.size() && ON.size() < 2; i++) {
				for (int j = i + 1; j < near.size(); j++) {
					CittadinoEntity a = near.get(i), b = near.get(j);
					if (a.distanceTo(b) > PAIR || !neighbours(a.resident(), b.resident())) {
						continue;
					}
					long key = a.resident().id().getLeastSignificantBits() ^ b.resident().id().getLeastSignificantBits();
					UUID pair = new UUID(key, 0);
					if (now - LAST.getOrDefault(pair, Long.MIN_VALUE / 2) < 24000) {
						continue;
					}
					LAST.put(pair, now);
					CittadinoEntity c = third(near, a, b);
					if (c != null) {
						// a neighbour who stands by joins in
						long trio = key ^ c.resident().id().getLeastSignificantBits();
						ON.add(new Recita(a, b, c, (int) Math.floorMod(trio ^ now / 24000, (long) VOICES.length), now + 20));
						c.face(a, 300);
						a.face(c, 300);
						b.face(a, 300);
					} else {
						ON.add(new Recita(a, b, null, (int) Math.floorMod(key ^ now / 24000, (long) SCENES), now + 20));
						a.face(b, 200);
						b.face(a, 200);
					}
					return;
				}
			}
		}
	}
}
