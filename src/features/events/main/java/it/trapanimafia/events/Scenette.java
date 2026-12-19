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
 * radio too loud. Now and then, never twice in a row for the same pair.
 */
final class Scenette {
	static final int SCENES = 5, LINES = 4, GAP = 60, PAIR = 4, NEIGHBOURS = 20, AROUND = 24;

	/** A scene being acted: the two, the scene, the next line, when. */
	static final class Recita {
		final CittadinoEntity a, b;
		final int scene;
		int line;
		long next;

		Recita(CittadinoEntity a, CittadinoEntity b, int scene, long next) {
			this.a = a;
			this.b = b;
			this.scene = scene;
			this.next = next;
		}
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

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long now = city.getGameTime();
		ON.removeIf(r -> {
			if (r.a.isRemoved() || r.b.isRemoved() || r.line >= LINES) {
				return true;
			}
			if (now >= r.next) {
				say(r.line % 2 == 0 ? r.a : r.b, "trapani_mafia.scenette." + r.scene + "." + r.line);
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
					ON.add(new Recita(a, b, (int) Math.floorMod(key ^ now / 24000, (long) SCENES), now + 20));
					a.face(b, 200);
					b.face(a, 200);
					return;
				}
			}
		}
	}
}
