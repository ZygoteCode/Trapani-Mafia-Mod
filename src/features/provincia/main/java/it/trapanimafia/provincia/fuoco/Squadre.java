package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.fuoco.Fuochi.Rogo;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who goes to a fire on the ground (phase 20 [PV-15], phase 26 [VF-15]): some time after the call the volunteers and the foresters with their pick-ups, in teams that beat out the
 * flames along the edge; and a player, with a beater in the hands: three blows for a patch, out of the smoke when it gets too hot.
 */
final class Squadre implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.fuoco.";
	static final SoundEvent COLPO = it.trapanimafia.core.TrapaniSounds.register("flabello_colpo");
	/** How many steps after the call each team is there; how many patches a team puts out in a step; how many blows a patch takes from a player. */
	private static final int[] ARRIVO = {6, 15, 28};
	static final int CHIAZZE = GrandeIncendio.CHIAZZE, COLPI = 3;
	private static final double REACH = 5.5;

	/** A team at work: where it is now. */
	private static final class Squadra {
		double x = Double.NaN, z;
	}

	private static final Map<Integer, Squadra[]> TEAMS = new HashMap<>();
	private static final Map<Integer, List<VehicleEntity>> MEZZI = new HashMap<>();
	private static final Map<UUID, Integer> BLOWS = new HashMap<>();
	private static final Map<UUID, Long> LAST = new HashMap<>();

	private Squadre() {
	}

	static void register() {
		DialogueOptions.register(new Squadre());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 6) {
				tick(level);
			}
		});
		UseItemCallback.EVENT.register((player, level, hand) -> batte(player, level, hand));
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> batte(player, level, hand));
	}

	/** Which teams are there: one more after a while when there is much to put out. */
	private static int quante(Rogo r) {
		int since = r.fuoco.passi - r.allarme, n = 0;
		for (int k = 0; k < ARRIVO.length; k++) {
			n += since >= (r.evento != null ? GrandeIncendio.SQUADRE : ARRIVO)[k] && (k < 2 || r.fuoco.accese() + r.fuoco.bruciate() > 150) ? 1 : 0;
		}
		return n;
	}

	/** A step of their work: each team puts out what burns nearest to it, and moves along the edge. */
	static void lavorano(ServerLevel city, Rogo r) {
		int n = quante(r);
		Squadra[] teams = TEAMS.computeIfAbsent(r.fuoco.id, k -> new Squadra[] {new Squadra(), new Squadra(), new Squadra()});
		double[] heart = r.fuoco.cuore();
		for (int k = 0; k < n && !r.fuoco.finito(); k++) {
			Squadra t = teams[k];
			if (Double.isNaN(t.x)) {
				// they begin from three sides
				double a = k * 2.1 + r.fuoco.id;
				t.x = heart[0] + Math.cos(a) * 200;
				t.z = heart[1] + Math.sin(a) * 200;
			}
			for (int j = 0; j < CHIAZZE + (r.evento != null && r.evento.visto(city.getGameTime()) ? 1 : 0) && !r.fuoco.finito(); j++) { // who is told from a height where it goes loses no time
				double[] m = r.fuoco.middle(r.fuoco.vicina(t.x, t.z));
				r.fuoco.bagna(m[0], m[1], 4, 16);
				// they stand on the side away from the flames
				double dx = m[0] - heart[0], dz = m[1] - heart[1], d = Math.max(1, Math.hypot(dx, dz));
				t.x = m[0] + dx / d * 6;
				t.z = m[1] + dz / d * 6;
			}
		}
	}

	/** Every second: the bodies of the teams where a player can see them, the pick-ups on the nearest road, who stands in the flames. */
	private static void tick(ServerLevel city) {
		Set<String> now = new HashSet<>();
		for (Rogo r : Fuochi.ATTIVI) {
			if (r.allarme < 0) {
				continue;
			}
			Squadra[] teams = TEAMS.get(r.fuoco.id);
			int n = teams == null ? 0 : quante(r);
			for (int k = 0; k < n; k++) {
				Squadra t = teams[k];
				if (Double.isNaN(t.x)) {
					continue;
				}
				String key = "fuoco/" + r.fuoco.id + "/" + k;
				now.add(key);
				int x = (int) Math.floor(t.x), z = (int) Math.floor(t.z);
				Volontari.tiene(city, key, x, z, 3, true, (e, j) -> {
					if (e.distanceToSqr(x + 0.5, e.getY(), z + 0.5) > 5 * 5) {
						e.setTarget(x + j - 1, z + (j == 1 ? 2 : 0), e.activity(), 1);
					}
					Volontari.veste(e, Accessorio.ELMETTO_CANTIERE, j == 2 ? null : Accessorio.FLABELLO, j == 2 ? Gesto.CHIACCHIERA : Gesto.SPALA);
				});
			}
			if (n > 0) {
				mezzi(city, r, n);
			}
		}
		Volontari.soltanto("fuoco/", now);
		for (ServerPlayer p : city.players()) {
			for (Rogo r : Fuochi.ATTIVI) {
				int cell = r.fuoco.cell(p.getX(), p.getZ());
				if (cell >= 0 && r.fuoco.state[cell] == Incendio.ACCESA && !p.getAbilities().invulnerable && Math.abs(p.getY() - CityTerrain.terrainY(p.getBlockX(), p.getBlockZ()) - 1) < 4) {
					p.hurtServer(city, city.damageSources().inFire(), 1.5f);
					p.sendOverlayMessage(Component.translatable(KEY + "scotta").withStyle(ChatFormatting.RED));
				}
			}
		}
	}

	/** The pick-ups of the teams by the side of the nearest road: put there while nobody is near enough to see them come. */
	private static void mezzi(ServerLevel city, Rogo r, int n) {
		List<VehicleEntity> there = MEZZI.computeIfAbsent(r.fuoco.id, k -> new ArrayList<>());
		there.removeIf(v -> v.isRemoved());
		if (there.size() >= Math.min(2, n)) {
			return;
		}
		double[] at = r.fuoco.cuore();
		CityRepository.Loaded data = CityRepository.ready((int) at[0], (int) at[1]);
		CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, at[0], at[1], 420);
		double[] park = hit == null ? null : RoadWalk.park(hit.road(), hit.x() + 11 * there.size(), hit.z() + 11 * there.size());
		if (park == null || city.getChunkSource().getChunkNow((int) Math.floor(park[0]) >> 4, (int) Math.floor(park[1]) >> 4) == null
				|| there.stream().anyMatch(v -> Math.hypot(v.getX() - park[0], v.getZ() - park[1]) < 6)) {
			return;
		}
		VehicleEntity v = VehiclesFeature.type(VehicleType.FUORISTRADA).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return;
		}
		v.setParked(true);
		v.setColor(there.size());
		v.snapTo(park[0], CityTerrain.surfaceY(city, park[0], park[1]), park[1], (float) park[2], 0f);
		v.setYBodyRot((float) park[2]);
		v.setYHeadRot((float) park[2]);
		if (city.addFreshEntity(v)) {
			there.add(v);
		}
	}

	/** It is over: they go home. */
	static void via(Rogo r) {
		TEAMS.remove(r.fuoco.id);
		List<VehicleEntity> there = MEZZI.remove(r.fuoco.id);
		if (there != null) {
			there.forEach(v -> VehiclesFeature.RECALLED.add(v.getUUID()));
		}
	}

	// ------------------------------------------------------------------ a player with a beater

	private static InteractionResult batte(net.minecraft.world.entity.player.Player player, net.minecraft.world.level.Level level, InteractionHand hand) {
		if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL || !p.getItemInHand(hand).is(PersonaggiFeature.item(Accessorio.FLABELLO))) {
			return InteractionResult.PASS;
		}
		long now = city.getGameTime();
		if (now - LAST.getOrDefault(p.getUUID(), 0L) < 8) {
			return InteractionResult.PASS;
		}
		var look = p.getLookAngle();
		double x = p.getX() + look.x * 2, z = p.getZ() + look.z * 2;
		for (Rogo r : Fuochi.ATTIVI) {
			int cell = r.fuoco.vicina(x, z);
			double[] m = cell < 0 ? null : r.fuoco.middle(cell);
			if (m == null || Math.hypot(m[0] - x, m[1] - z) > REACH) {
				continue;
			}
			LAST.put(p.getUUID(), now);
			p.swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
			city.playSound(null, p.blockPosition(), COLPO, SoundSource.PLAYERS, 0.9f, 0.9f + city.getRandom().nextFloat() * 0.2f);
			p.causeFoodExhaustion(0.25f);
			if (BLOWS.merge(p.getUUID(), 1, Integer::sum) >= COLPI) {
				BLOWS.remove(p.getUUID());
				int out = r.fuoco.bagna(m[0], m[1], 3, 14);
				r.spente.merge(p.getUUID(), out, Integer::sum);
				Fuochi.subito(city, r);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Volontari.posto("fuoco/", r.id()) != null) {
			out.add(new DialogueOptions.Option("fuoco_mano", Component.translatable(KEY + "opzione"), 5));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("fuoco_mano")) {
			return null;
		}
		boolean has = p.getInventory().contains(s -> s.is(PersonaggiFeature.item(Accessorio.FLABELLO)));
		if (!has && !p.getInventory().add(new ItemStack(PersonaggiFeature.item(Accessorio.FLABELLO)))) {
			has = true;
		}
		String key = KEY + (has ? "risposta.gia" : "risposta." + r.identity().age() % 2);
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
