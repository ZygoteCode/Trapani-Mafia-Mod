package it.trapanimafia.events;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/**
 * What the wind of the day looks like near the players: on scirocco days sand from the Sahara hangs in the air in the
 * hot hours (fine sandy dust drifting slowly), on maestrale days gusts sweep from the north-west.
 */
public final class WindWeather {
	/** The colour of the scirocco haze: dusty sand. */
	static final int SAND = 0xD8B878;
	public static long puffs;

	private WindWeather() {
	}

	static void tick(ServerLevel city) {
		if (city.getGameTime() % 4 != 1) {
			return;
		}
		long clock = city.getOverworldClockTime();
		long day = RoutinePlanner.day(clock);
		double hour = RoutinePlanner.hour(clock);
		CityWeather.Wind wind = CityWeather.of(day);
		if (wind == CityWeather.Wind.CALMO || hour < 8 || hour >= 20) {
			return;
		}
		// the scirocco is a dry wind: no rain on its days, unless it brings the one with the sand in it
		if (it.trapanimafia.core.provincia.Allerte.piove(day, hour) > 0) {
			return;
		}
		if (wind == CityWeather.Wind.SCIROCCO && city.getGameTime() % 200 == 1 && (city.isRaining() || city.getServer().overworld().isRaining())) {
			var server = city.getServer();
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "weather clear 12000");
		}
		RandomSource rng = city.getRandom();
		for (ServerPlayer p : city.players()) {
			if (city.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()) > p.getEyeY()) {
				continue; // indoors: shutters closed
			}
			if (wind == CityWeather.Wind.SCIROCCO) {
				for (int i = 0; i < 26; i++) {
					// fine grains, never right in front of the eyes: a haze rather than a few big specks
					double r = 4 + rng.nextDouble() * rng.nextDouble() * 20, a = rng.nextDouble() * Math.PI * 2;
					double x = p.getX() + Math.cos(a) * r, z = p.getZ() + Math.sin(a) * r;
					double y = p.getY() + rng.nextDouble() * 8 - 0.5;
					city.sendParticles(p, new DustParticleOptions(SAND, 1.3f), false, false, x, y, z, 1, 0.8, 0.3, 0.8, 0.02);
				}
				puffs++;
			} else if (rng.nextInt(3) == 0) {
				// a gust from the north-west, towards the south-east
				double x = p.getX() - 10 + rng.nextDouble() * 6, z = p.getZ() - 10 + rng.nextDouble() * 6;
				city.sendParticles(p, ParticleTypes.CLOUD, false, false, x, p.getY() + 1 + rng.nextDouble() * 3, z, 0, 0.5, 0.0, 0.5, 0.35);
				puffs++;
			}
		}
	}
}
