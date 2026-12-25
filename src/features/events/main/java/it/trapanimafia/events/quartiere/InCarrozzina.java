package it.trapanimafia.events.quartiere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Carrozzine;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who goes about in a wheelchair (phase 19 [UL-39], {@link Carrozzine}) gets a hand up a slope: the old ones often have a grandchild, a child or a volunteer of the parish behind them; the others go by themselves, and when a player asks whether
 * they want a push they may say yes. One takes the handles and walks to where they were going. No money and no pity: they know every hole of the street, and say so.
 */
public final class InCarrozzina implements DialogueOptions.Provider {
	/** From which age somebody comes along; how far one pushes at most; how near the place it is done. */
	static final int ACCOMPAGNATO = 74;
	static final double LONTANO = 420, ARRIVO = 7, PERSO = 5;
	private static final int GRAZIE = 5;

	private record Spinta(UUID chi, int x, int z, long from) {
	}

	private static final Map<UUID, Spinta> SPINTE = new HashMap<>();
	/** Who is behind whom, among those of the town. */
	private static final Map<UUID, UUID> DIETRO = new HashMap<>();
	private static final it.trapanimafia.core.Oggi RINGRAZIATO = new it.trapanimafia.core.Oggi("carrozzina");

	private InCarrozzina() {
	}

	public static void register() {
		DialogueOptions.register(new InCarrozzina());
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			SPINTE.clear();
			DIETRO.clear();
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != TrapaniWorld.LEVEL || ResidentsFeature.director() == null) {
				return;
			}
			if (!SPINTE.isEmpty()) {
				spinge(level);
			}
			if (!DIETRO.isEmpty()) {
				dietro(level);
			}
			if (level.getGameTime() % 40 == 21) {
				accompagna(level);
			}
		});
	}

	// ------------------------------------------------------------------ a player at the handles

	/** Where they were going, when it is far enough to be worth it, or home: {x, z}; null when they are there already. */
	private static int[] dove(CittadinoEntity e, Resident r) {
		int[] to = {r.targetX, r.targetZ};
		double d = Math.hypot(e.getX() - to[0], e.getZ() - to[1]);
		if (d < 14 || d > LONTANO) {
			to = new int[] {r.home().doorX(), r.home().doorZ()};
			d = Math.hypot(e.getX() - to[0], e.getZ() - to[1]);
		}
		return d < 14 || d > LONTANO ? null : to;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.carrozzina() && npc.spinta() == null && !npc.isPassenger() && !DIETRO.containsKey(r.id()) && !SPINTE.containsKey(p.getUUID()) && !p.isPassenger() && dove(npc, r) != null) {
			out.add(new DialogueOptions.Option("carrozzina_spinge", Component.translatable("trapani_mafia.carrozzina.opzione"), 14));
		}
	}

	private static Spoken say(String key) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune");
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		int[] to = id.equals("carrozzina_spinge") && npc.carrozzina() ? dove(npc, r) : null;
		if (to == null) {
			return null;
		}
		SPINTE.put(p.getUUID(), new Spinta(r.id(), to[0], to[1], p.level().getGameTime()));
		npc.pinnedUntil = Math.max(npc.pinnedUntil, p.level().getGameTime() + 6_000);
		p.sendSystemMessage(Component.translatable("trapani_mafia.carrozzina.come").withStyle(ChatFormatting.GRAY));
		return DialogueOptions.Reply.of(say("trapani_mafia.carrozzina.dice." + Math.floorMod(r.identity().index(), 3)));
	}

	private static void spinge(ServerLevel city) {
		for (Iterator<Map.Entry<UUID, Spinta>> i = SPINTE.entrySet().iterator(); i.hasNext(); ) {
			var entry = i.next();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(entry.getKey());
			Spinta s = entry.getValue();
			CittadinoEntity e = ResidentsFeature.director().entityOf(s.chi);
			boolean lost = p == null || p.level() != city || p.isPassenger() || p.isShiftKeyDown() || e == null || e.distanceTo(p) > PERSO && city.getGameTime() - s.from > 40;
			if (lost) {
				i.remove();
				if (e != null) {
					e.lascia();
					e.pinnedUntil = city.getGameTime() + 100;
				}
				continue;
			}
			double d = Math.hypot(e.getX() - s.x, e.getZ() - s.z);
			if (d < ARRIVO) {
				i.remove();
				e.lascia();
				e.pinnedUntil = city.getGameTime() + 200;
				grazie(p, e);
				continue;
			}
			e.spinge(p, 10);
			if (city.getGameTime() % 20 == 0) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.carrozzina.metri", Math.round(d)).withStyle(ChatFormatting.GRAY));
			}
		}
	}

	private static void grazie(ServerPlayer p, CittadinoEntity e) {
		Resident r = e.resident();
		if (r == null) {
			return;
		}
		e.face(p, 80);
		String key = "trapani_mafia.carrozzina.grazie." + Math.floorMod(r.identity().index() + (int) CityCalendar.day(p.level().getOverworldClockTime()), GRAZIE);
		String ital = ModLang.text(ModLang.ITALIAN, key), eng = ModLang.text(ModLang.ENGLISH, key);
		e.say(switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> ModLang.text(ModLang.SICILIAN, key);
		}, ital, eng, 140);
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (RINGRAZIATO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			RINGRAZIATO.put(p.getUUID(), day);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		}
		Resident.Relation rel = r.relation(p.getUUID());
		rel.changeAffinity(5);
		rel.remember("spinta");
		ResidentsFeature.markDirty();
	}

	// ------------------------------------------------------------------ those of the town

	/** Somebody of the family who can come along now, or a volunteer of the parish: grown up, on their feet, not about already. */
	static Resident compagno(it.trapanimafia.residents.model.Census census, Resident r) {
		Resident other = null;
		for (Resident f : census.residents()) {
			if (!f.alive || f == r || f.identity().age() < 16 || f.identity().age() > 66 || Carrozzine.usa(f) || !f.faction.isEmpty()) {
				continue;
			}
			if (r.family().isRelative(f.id()) && f.activity != Activity.WORK && f.activity != Activity.SCHOOL) {
				return f;
			}
			if (other == null && Math.floorMod(f.id().getLeastSignificantBits() >>> 5, 40L) == Math.floorMod(r.id().getLeastSignificantBits() >>> 9, 40L) && f.activity != Activity.WORK && f.activity != Activity.SCHOOL) {
				other = f;
			}
		}
		return other;
	}

	private static void accompagna(ServerLevel city) {
		var director = ResidentsFeature.director();
		var census = ResidentsFeature.census();
		if (census == null) {
			return;
		}
		for (CittadinoEntity e : List.copyOf(director.activeEntities())) {
			Resident r = e.carrozzina() ? e.resident() : null;
			if (r == null || r.identity().age() < ACCOMPAGNATO || DIETRO.containsKey(r.id()) || e.isPassenger() || e.spinta() != null || e.getNavigation().isDone() || SPINTE.values().stream().anyMatch(s -> s.chi.equals(r.id()))) {
				continue;
			}
			Resident with = compagno(census, r);
			if (with == null || director.entityOf(with.id()) != null) {
				continue;
			}
			double yaw = Math.toRadians(e.getYRot());
			CittadinoEntity c = director.materializeAt(city, with, BlockPos.containing(e.getX() + Math.sin(yaw) * 1.3, e.getY(), e.getZ() - Math.cos(yaw) * 1.3), 400);
			if (c != null) {
				DIETRO.put(r.id(), with.id());
				CitizenAccessories.part(c, null, null, null, null, Gesto.PORTA);
			}
		}
	}

	/** Behind the chair, a step from it, the hands on the handles, as long as it goes about. */
	private static void dietro(ServerLevel city) {
		var director = ResidentsFeature.director();
		for (Iterator<Map.Entry<UUID, UUID>> i = DIETRO.entrySet().iterator(); i.hasNext(); ) {
			var pair = i.next();
			CittadinoEntity e = director.entityOf(pair.getKey()), c = director.entityOf(pair.getValue());
			if (e == null || c == null || e.isPassenger() || e.arrived() && e.getNavigation().isDone() && city.getGameTime() % 200 == 0) {
				i.remove();
				if (c != null) {
					c.setNoAi(false);
					c.habit(null);
					CitizenAccessories.release(c);
					c.pinnedUntil = Long.MIN_VALUE;
				}
				continue;
			}
			long now = city.getGameTime();
			c.pinnedUntil = Math.max(c.pinnedUntil, now + 200);
			e.pinnedUntil = Math.max(e.pinnedUntil, now + 100);
			c.setNoAi(true);
			double yaw = Math.toRadians(e.yBodyRot), x = e.getX() + Math.sin(yaw) * 1.12, z = e.getZ() - Math.cos(yaw) * 1.12;
			c.walkAnimation.setSpeed((float) Math.min(1, e.getDeltaMovement().horizontalDistance() * 6));
			c.setPos(x, it.trapanimafia.world.CityTerrain.surfaceY(city, x, z), z);
			c.setYRot(e.yBodyRot);
			c.setYBodyRot(e.yBodyRot);
			c.setYHeadRot(e.yBodyRot);
		}
	}
}
