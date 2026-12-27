package it.trapanimafia.quotidiano;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.UUID;

/** The few things every part of the phase needs: what time it is for a player, who says what, what one is told. Server thread. */
public final class Vita {
	private Vita() {
	}

	public static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	public static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** An hour as one reads it on a clock. */
	public static String orologio(double hour) {
		return CityCalendar.clock(hour);
	}

	/** Over what one is looking at, for some seconds. */
	public static void sotto(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendOverlayMessage(Component.translatable("trapani_mafia." + key, args).withStyle(colour));
	}

	/** In the chat, to be read again. */
	public static void scrive(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable("trapani_mafia." + key, args).withStyle(colour));
	}

	/** Somebody says a line of the lang files, with the bubble over the head. */
	public static void dice(CittadinoEntity e, String key, Object... args) {
		if (e != null) {
			Spoken line = Spoken.key("trapani_mafia." + key, args);
			e.say(line.main(), line.it(), line.en(), 70);
		}
	}

	public static void suona(ServerPlayer p, SoundEvent what, float loud, float pitch) {
		p.level().playSound(null, p.blockPosition(), what, SoundSource.PLAYERS, loud, pitch);
	}

	/** Who is at a place of ours, or null. */
	public static CittadinoEntity al(String key) {
		UUID who = Custodi.chi(key);
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	/** Somebody likes a player a little more, or a little less. */
	public static void affetto(ServerPlayer p, Resident r, int by) {
		if (r != null) {
			r.relation(p.getUUID()).changeAffinity(by);
			ResidentsFeature.markDirty();
		}
	}
}
