package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.DailyEvents.Event;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.world.live.Concert;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * The events that change a day in town ({@link DailyEvents}, NC-19): the Gazzetta announces them, the citizens talk about them, and the
 * concert is heard. What they change in the streets is elsewhere: the buses and the taxis (vehicles), the stage, the road works, the
 * stalls (world/live), who goes where (residents/Programme).
 */
final class DayEvents {
	/**
	 * A tarantella of our own, six quavers to the bar, the pitches of the note blocks (0 is F sharp, 12 an octave over it, -1 a rest): two
	 * parts of eight bars, the first in A minor, the second that goes to the major and comes back.
	 */
	private static final int[] FIRST = {
			10, 15, 15, 17, 18, 17, 15, 14, 15, 17, -1, -1, 10, 17, 17, 18, 20, 18, 17, 15, 17, 18, -1, -1,
			22, 20, 18, 20, 18, 17, 18, 17, 15, 17, 15, 14, 15, 17, 18, 17, 14, 10, 15, -1, 15, 15, -1, -1};
	private static final int[] SECOND = {
			18, -1, 18, 18, 20, 22, 23, 22, 20, 22, -1, -1, 20, -1, 20, 20, 22, 23, 22, 20, 18, 20, -1, -1,
			22, 18, 22, 20, 17, 20, 18, 15, 18, 17, 14, 10, 15, 17, 18, 17, 14, 10, 15, -1, 15, 15, -1, -1};
	/** The bass, two notes a bar. */
	private static final int[] UNDER = {3, 10, 10, 10, 10, 2, 3, 3, 3, 8, 3, 10, 3, 10, 3, 3}, OVER = {6, 6, 8, 6, 8, 8, 6, 1, 6, 1, 3, 10, 3, 10, 3, 3};
	private static final int QUAVER = 3;

	private static long announced = -1;

	private DayEvents() {
	}

	static void register() {
		NewsDesk.addSpecial(day -> {
			Event e = DailyEvents.of(day);
			return e == Event.NONE ? null : "trapani_mafia.news.special." + e.key();
		});
		// what one has to know the day before
		NewsDesk.addSpecial(day -> {
			Event e = DailyEvents.of(day + 1);
			return e == Event.SCIOPERO || e == Event.CONCERTO ? "trapani_mafia.news.special." + e.key() + "_domani" : null;
		});
		NewsDesk.addSpecial(day -> DailyEvents.market(day) ? "trapani_mafia.news.special.mercato" : DailyEvents.christmas(day) ? "trapani_mafia.news.special.natale" : null);
		TalkOfTheTown.register(day -> {
			Event e = DailyEvents.of(day);
			return e == Event.NONE ? null : "evento_" + e.key();
		});
		TalkOfTheTown.register(day -> DailyEvents.market(day) ? "evento_mercato" : DailyEvents.christmas(day) ? "evento_natale" : null);
	}

	/** Every tick. */
	static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (DailyEvents.of(day) != Event.CONCERTO) {
			return;
		}
		if (announced != day && hour >= 20.5 && hour < 21.5 && !city.players().isEmpty()) {
			announced = day;
			for (ServerPlayer p : city.players()) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.event.concerto.announce").withStyle(ChatFormatting.YELLOW));
			}
		}
		if (Concert.playing(day, hour) && SetUps.up("concerto/palco") && city.getGameTime() % QUAVER == 0) {
			play(city, city.getGameTime() / QUAVER);
		}
	}

	/** One quaver of the tune: the pipe, the guitar under it, the tambourine; every fourth time a rest, for the applause. */
	private static void play(ServerLevel city, long quaver) {
		int round = FIRST.length * 2 + SECOND.length * 2;
		long time = Math.floorMod(quaver, (long) round * 3 + 24);
		double[] from = Concert.source();
		BlockPos at = BlockPos.containing(from[0], from[1], from[2]);
		if (time >= round * 3L) {
			return; // a breath between one tune and the next
		}
		int t = (int) (time % round), part = t / FIRST.length, q = t % FIRST.length;
		int[] tune = part < 2 ? FIRST : SECOND, bass = part < 2 ? UNDER : OVER;
		if (tune[q] >= 0) {
			sound(city, at, SoundEvents.NOTE_BLOCK_FLUTE, tune[q], 2.2f);
			if (q % 6 == 0) {
				city.sendParticles(ParticleTypes.NOTE, from[0], from[1], from[2], 1, 2.5, 0.4, 0.4, 1);
			}
		}
		if (q % 3 == 0) {
			int low = bass[q / 3];
			sound(city, at, SoundEvents.NOTE_BLOCK_BASS, low, 1.8f);
			sound(city, at, SoundEvents.NOTE_BLOCK_BASEDRUM, 8, 1.2f);
		} else {
			// the chord off the beat, and the jingles
			int low = bass[q / 3];
			sound(city, at, SoundEvents.NOTE_BLOCK_GUITAR, Math.min(24, low + (q % 3 == 1 ? 7 : 12)), 1.1f);
			sound(city, at, SoundEvents.NOTE_BLOCK_HAT, 16, 0.8f);
		}
	}

	private static void sound(ServerLevel city, BlockPos at, Holder<SoundEvent> instrument, int note, float volume) {
		city.playSound(null, at, instrument.value(), SoundSource.RECORDS, volume, (float) Math.pow(2, (note - 12) / 12.0));
	}

	/** Makes today a day of that kind, or a day like the others. @return false for a name that is none of them */
	static boolean force(ServerLevel city, String name) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (name.equals("normale")) {
			DailyEvents.force(day, Event.NONE);
			SetUps.again();
			return true;
		}
		for (Event e : Event.values()) {
			if (e != Event.NONE && e.key().equals(name)) {
				if (e != Event.SCIOPERO && CityWeather.of(day) == CityWeather.Wind.MAESTRALE) {
					CityWeather.force(day, CityWeather.Wind.CALMO);
				}
				DailyEvents.force(day, e);
				SetUps.again();
				return true;
			}
		}
		return false;
	}
}
