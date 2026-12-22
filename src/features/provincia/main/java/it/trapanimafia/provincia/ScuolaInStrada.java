package it.trapanimafia.provincia;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.provincia.ScuolaPlan.Giro;
import it.trapanimafia.provincia.ScuolaPlan.Muro;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * «Hands off our school» (phase 20 [PV-29]): in the first days of lessons, where two years have to share a classroom, the parents hang a sheet on the wall of the school and put three desks
 * in the street before it. Whoever passes may sign; with the signatures of a town, and those of who plays, the next September the classes stay whole.
 */
public final class ScuolaInStrada {
	private static final String KEY = "trapani_mafia.scuola_in_strada.";
	/** The days of the cycle it is there, and its hours. */
	private static final List<Integer> GIORNI = List.of(21, 22, 24);
	static final double DALLE = 8, ALLE = 13.2;
	private static final Map<UUID, Long> FIRMATO = new HashMap<>();

	private ScuolaInStrada() {
	}

	static void register() {
		SetUps.register(day -> {
			List<SetUps.SetUp> out = new ArrayList<>();
			StatoProvincia s = ProvinciaServer.seen;
			for (Comuni.Profilo c : s == null ? List.<Comuni.Profilo>of() : Comuni.all()) {
				if (protesta(s, c, day)) {
					Giro g = ScuolaPlan.di(c.id());
					if (g != null && !g.muri().isEmpty()) {
						out.add(cosa(g));
					}
				}
			}
			return out;
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 23) {
				tick(level);
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
				return InteractionResult.PASS;
			}
			BlockState there = city.getBlockState(hit.getBlockPos());
			return there.is(ArrediInterni.all().get("striscione_scuola")) || there.is(ArrediInterni.all().get("banco_scuola")) && !p.isShiftKeyDown() ? firma(city, p, hit.getBlockPos()) : InteractionResult.PASS;
		});
	}

	/** Whether the parents of a town are before the school on a day. */
	static boolean protesta(StatoProvincia s, Comuni.Profilo c, long day) {
		Demografia.Vita v = Demografia.di(s, c.id());
		return GIORNI.contains(CityCalendar.cycleDay(day)) && !c.id().equals("trapani") && (v.pluriclassi > 0 || v.deroghe > 1);
	}

	/** The sheet on the wall with the desks under it, at the first place that has room. */
	public static SetUps.SetUp cosa(Giro g) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (Muro m : g.muri()) {
			places.add(() -> {
				int y = CityTerrain.streetY(m.x(), m.z()) + 1, dx = m.verso() == 0 ? 1 : m.verso() == 2 ? -1 : 0, dz = m.verso() == 1 ? 1 : m.verso() == 3 ? -1 : 0;
				Pieces p = new Pieces();
				for (int k = 0; k < 3; k++) {
					p.add("banco_scuola", m.x() + dx * k, y, m.z() + dz * k, m.verso());
				}
				return p.add("striscione_scuola", m.x(), y + 1, m.z(), m.verso()).blocks();
			});
		}
		Muro first = g.muri().getFirst();
		return new SetUps.SetUp("scuola/" + g.comune(), first.x(), first.z(), DALLE - 0.3, ALLE, places.getFirst(), places.subList(1, places.size()));
	}

	/** Parents, children and a teacher stand there. */
	private static void tick(ServerLevel city) {
		StatoProvincia s = ProvinciaServer.seen;
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (s == null || !GIORNI.contains(CityCalendar.cycleDay(day))) {
			Volontari.soltanto("scuola/", java.util.Set.of());
			return;
		}
		for (Comuni.Profilo c : Comuni.all()) {
			Giro g = protesta(s, c, day) ? ScuolaPlan.di(c.id()) : null;
			if (g != null && !g.muri().isEmpty()) {
				SetUps.add(cosa(g)); // the first time the school was still being looked for when the day began
				Muro m = g.muri().getFirst();
				Volontari.tiene(city, "scuola/" + c.id(), m.x(), m.z(), 5, hour >= DALLE && hour < ALLE && SetUps.up("scuola/" + c.id()), (e, k) -> {
				});
			}
		}
	}

	private static InteractionResult firma(ServerLevel city, ServerPlayer p, BlockPos at) {
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		long day = CityCalendar.day(city.getOverworldClockTime());
		Comuni.Profilo c = Comuni.at(at.getX(), at.getZ());
		if (c == null || !protesta(s, c, day) || !SetUps.up("scuola/" + c.id())) {
			return InteractionResult.PASS;
		}
		Demografia.Vita v = Demografia.di(s, c.id());
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		if (FIRMATO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == year * 100 + Comuni.IDS.indexOf(c.id())) {
			p.sendOverlayMessage(Component.translatable(KEY + "gia", c.nome()).withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		FIRMATO.put(p.getUUID(), year * 100 + Comuni.IDS.indexOf(c.id()));
		v.firme = Math.max(v.firme, v.abitanti / 5 + (int) Math.floorMod(day * 37, 60L)) + 1;
		s.muovi(c.id(), Problema.SPOPOLAMENTO, 0.6);
		ProvinciaServer.save(city.getServer());
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		city.playSound(null, at, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1f);
		p.sendSystemMessage(Component.translatable(KEY + "firmato", c.nome(), v.firme).withStyle(ChatFormatting.GREEN));
		return InteractionResult.SUCCESS;
	}
}
