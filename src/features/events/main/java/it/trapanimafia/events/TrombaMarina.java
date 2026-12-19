package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Trombe;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.UUID;

/**
 * The folklore of the wind (phase 11 [27]; docs/studi/CULTURA_SICILIANA.md, 7.27): when a waterspout stands at sea north of the walls, the oldest fisherman of the
 * town comes to the walls, faces it and «cuts» it, as the old men of the sea did, with the sign of the cross and the words one learns on Christmas night; and the
 * waterspout breaks. A belief shown with respect, as the people tell it.
 */
final class TrombaMarina {
	private static UUID fisherman;
	private static Object fishermanOf;
	private static long told = Long.MIN_VALUE, seen = Long.MIN_VALUE;

	private TrombaMarina() {
	}

	static void register() {
		Programme.register(TrombaMarina::duty);
		NewsDesk.addSpecial(day -> day == seen + 1 ? "trapani_mafia.news.special.tromba" : null);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 40 == 13) {
				tick(level);
			}
		});
	}

	/** The oldest fisherman of the town: who knows the words. */
	static synchronized UUID fisherman() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (fishermanOf != census) {
			fishermanOf = census;
			fisherman = census.residents().stream().filter(r -> r.alive && r.identity().age() >= 60
							&& (r.profession() == Profession.PESCATORE || r.profession() == Profession.PENSIONATO && !r.identity().female() && r.home().doorX() < 400))
					.max(Comparator.comparingInt((Resident r) -> r.identity().age()).thenComparing(r -> r.profession() == Profession.PESCATORE))
					.map(Resident::id).orElse(null);
		}
		return fisherman;
	}

	/** Where to stand on the walls to face it: the first land south of the waterspout, two blocks in. */
	static int[] shore(double x) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		int sx = (int) Math.round(Math.clamp(x, -650, 330));
		for (int z = -1500; z <= 600; z += 2) {
			if (city.data().landMask().isLand(sx, z)) {
				return new int[] {sx, z + 2};
			}
		}
		return null;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		Trombe.Tromba t = Trombe.of(day);
		if (t == null || !r.id().equals(fisherman()) || hour < t.cut() - 0.35 || hour >= t.to() + 0.1) {
			return null;
		}
		int[] at = shore(t.at(t.cut())[0]);
		return at == null ? null : new Programme.Duty(Activity.PASSEGGIATA, at[0], at[1]);
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Trombe.Tromba t = Trombe.of(day);
		if (t == null || !t.on(hour)) {
			return;
		}
		seen = day;
		UUID id = fisherman();
		CittadinoEntity e = id == null ? null : ResidentsFeature.director().entityOf(id);
		if (e == null || hour < t.cut()) {
			return;
		}
		// facing the waterspout: the cross in the air, and the words
		double[] foot = t.at(hour);
		e.getLookControl().setLookAt(foot[0], e.getY() + 6, foot[1]);
		if (city.getGameTime() % 120 == 13) {
			e.gesture(Gesto.INDICA);
		}
		if (told != day) {
			told = day;
			Resident r = ResidentsFeature.resident(id);
			for (ServerPlayer p : city.players()) {
				if (p.distanceTo(e) < 48) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.tromba.taglia", r == null ? "" : r.fullName()).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
					p.sendSystemMessage(Component.translatable("trapani_mafia.tromba.parole").withStyle(ChatFormatting.ITALIC, ChatFormatting.AQUA));
				}
			}
		}
	}
}
