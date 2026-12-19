package it.trapanimafia.world.client;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * What the town sounds like (phase 9 [26, 27]), heard by whoever is near: the waves of the maestrale against the Mura di Tramontana and the spray over them, the sails
 * of the mills of the salt pans creaking in the wind, the stadium of Casa Santa on the afternoon of a Sunday. The sirens of the ships and the hydrofoils are in
 * NaviRenderer, the opera in the Villa is sung from the stage, the rollers of the cableway are in FuniviaRenderer.
 */
public final class Paesaggio {
	private static final SoundEvent WAVES = sound("onde_mura"), MILL = sound("mulino_pale"), STADIUM = sound("stadio_cori");
	/** The pitch of the Stadio Polisportivo Provinciale. */
	private static final double STADIUM_X = 2860, STADIUM_Z = -1165;
	/** The old town looks north on the sea between these columns: the Mura di Tramontana. */
	private static final double WALLS_WEST = -700, WALLS_EAST = 380;
	private static List<double[]> mills;
	private static Object of;

	private Paesaggio() {
	}

	private static SoundEvent sound(String name) {
		return SoundEvent.createVariableRangeEvent(TrapaniIds.id(name));
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Paesaggio::tick);
	}

	private static List<double[]> mills() {
		CityRepository.Loaded city = CityRepository.get();
		if (city != null && of != city.data()) {
			of = city.data();
			mills = new ArrayList<>();
			for (Poi p : city.data().pois()) {
				if (p.kind() == PoiKind.WINDMILL) {
					mills.add(new double[] {p.blockX() + 0.5, p.blockZ() + 0.5});
				}
			}
		}
		return mills == null ? List.of() : mills;
	}

	private static void tick(Minecraft mc) {
		LocalPlayer me = mc.player;
		ClientLevel level = mc.level;
		if (me == null || level == null || level.dimension() != TrapaniWorld.LEVEL || mc.isPaused()) {
			return;
		}
		long tick = level.getGameTime(), clock = level.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		CityWeather.Wind wind = CityWeather.of(day);
		RandomSource random = level.getRandom();
		if (wind == CityWeather.Wind.MAESTRALE && tick % 9 == 0 && me.getX() > WALLS_WEST && me.getX() < WALLS_EAST) {
			waves(level, me, random, tick);
		}
		if (tick % 70 == 11) {
			for (double[] m : mills()) {
				double far = Math.hypot(m[0] - me.getX(), m[1] - me.getZ());
				if (far < 36 && (wind != CityWeather.Wind.CALMO || random.nextInt(3) == 0)) {
					level.playLocalSound(m[0], me.getY() + 4, m[1], MILL, SoundSource.AMBIENT, wind == CityWeather.Wind.CALMO ? 0.4f : 0.8f, 0.9f + random.nextFloat() * 0.2f, false);
				}
			}
		}
		// the curva sings when the granata play at home
		boolean match = it.trapanimafia.core.Granata.matchDay(day) && it.trapanimafia.core.Granata.of(day).home() && hour >= 15 && hour < 16.9;
		if (match && tick % 300 == 17 && Math.hypot(STADIUM_X - me.getX(), STADIUM_Z - me.getZ()) < 380) {
			level.playLocalSound(STADIUM_X, me.getY() + 6, STADIUM_Z, STADIUM, SoundSource.AMBIENT, 1.4f, 1f, false);
		}
	}

	/** Where the sea meets the walls north of the player: the spray over the parapet, and now and then the blow of a wave. */
	private static void waves(ClientLevel level, LocalPlayer me, RandomSource random, long tick) {
		int sea = TrapaniGrid.SEA_SURFACE_Y;
		int x = (int) Math.floor(me.getX()) + random.nextInt(41) - 20;
		for (int dz = 0; dz < 48; dz++) {
			int z = (int) Math.floor(me.getZ()) - dz;
			BlockPos water = new BlockPos(x, sea, z);
			if (level.getBlockState(water).is(Blocks.WATER) && !level.getBlockState(water.south()).is(Blocks.WATER)) {
				double y = sea + 1;
				for (int k = 0; k < 14; k++) {
					level.addParticle(k % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SPLASH, x + random.nextDouble(), y + random.nextDouble() * 2.5, z + 0.8 + random.nextDouble() * 0.6,
							(random.nextDouble() - 0.5) * 0.1, 0.25 + random.nextDouble() * 0.3, 0.05 + random.nextDouble() * 0.1);
				}
				if (tick % 45 == 0) {
					level.playLocalSound(x + 0.5, y, z + 0.5, WAVES, SoundSource.AMBIENT, 1f, 0.85f + random.nextFloat() * 0.3f, false);
				}
				return;
			}
		}
	}
}
