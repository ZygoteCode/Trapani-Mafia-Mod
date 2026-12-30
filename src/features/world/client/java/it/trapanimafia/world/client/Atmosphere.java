package it.trapanimafia.world.client;

import it.trapanimafia.world.Nebbia;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * What the air of Trapani adds to the sky and the fog of the game (TF-23, and the place for TF-25): layers of the
 * environment attributes that depend on where one stands, on top of those of the dimension, the hour and the weather.
 */
public final class Atmosphere {
	/** How far one sees in the thick of the cloud, in blocks. */
	private static final double THICK = 34;

	private Atmosphere() {
	}

	/** Called while the level is built, by {@code mixin.ClientLevelMixin}. */
	public static void addLayers(ClientLevel level, EnvironmentAttributeSystem.Builder builder) {
		if (level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		shorter(level, builder, EnvironmentAttributes.FOG_END_DISTANCE, THICK);
		shorter(level, builder, EnvironmentAttributes.SKY_FOG_END_DISTANCE, THICK);
		shorter(level, builder, EnvironmentAttributes.CLOUD_FOG_END_DISTANCE, THICK * 1.5);
		builder.addPositionalLayer(EnvironmentAttributes.FOG_COLOR, (colour, at, interpolator) -> grey(colour, fog(level, at)));
		// the season, and the wind that sweeps the sky (phase 14 [TF-25])
		builder.addPositionalLayer(EnvironmentAttributes.SKY_COLOR, (colour, at, interpolator) -> season(level, colour, 1));
		builder.addPositionalLayer(EnvironmentAttributes.FOG_COLOR, (colour, at, interpolator) -> season(level, colour, 0.5f));
		// up in Erice the clouds are still over one's head, and not white slabs lying on the plain
		builder.addPositionalLayer(EnvironmentAttributes.CLOUD_HEIGHT, (value, at, interpolator) -> Float.valueOf((float) Math.max(value, at.y + 130)));
		// the rain by day (phase 33): the game turns a storm at noon into night; here the sky is of lead and one sees where one walks
		builder.addPositionalLayer(EnvironmentAttributes.SKY_LIGHT_FACTOR, (value, at, interpolator) -> {
			double wet = piove(level);
			return wet <= 0 || value >= PIOGGIA_LUCE ? value : Float.valueOf((float) (value + (PIOGGIA_LUCE - value) * wet));
		});
		builder.addPositionalLayer(EnvironmentAttributes.SKY_LIGHT_COLOR, (colour, at, interpolator) -> piombo(colour, 0.93f, 0.96f, 1f, piove(level) * 0.9));
		builder.addPositionalLayer(EnvironmentAttributes.SKY_COLOR, (colour, at, interpolator) -> piombo(colour, 0.50f, 0.54f, 0.59f, piove(level) * 0.85));
		builder.addPositionalLayer(EnvironmentAttributes.FOG_COLOR, (colour, at, interpolator) -> piombo(colour, 0.60f, 0.64f, 0.69f, piove(level) * 0.85));
		// the scirocco (phase 11 [3]): the sand of Africa in the air, the horizon gone, the sky the colour of milk and ochre
		hazy(level, builder, EnvironmentAttributes.FOG_END_DISTANCE, HAZE);
		hazy(level, builder, EnvironmentAttributes.SKY_FOG_END_DISTANCE, HAZE * 1.4);
		hazy(level, builder, EnvironmentAttributes.CLOUD_FOG_END_DISTANCE, HAZE * 2);
		builder.addPositionalLayer(EnvironmentAttributes.FOG_COLOR, (colour, at, interpolator) -> sand(colour, haze(level)));
		builder.addPositionalLayer(EnvironmentAttributes.SKY_COLOR, (colour, at, interpolator) -> sand(colour, haze(level) * 0.75));
		// indoors, where something burns: last, over everything else
		smoky(builder, EnvironmentAttributes.FOG_START_DISTANCE, 0.08);
		smoky(builder, EnvironmentAttributes.FOG_END_DISTANCE, 1);
		smoky(builder, EnvironmentAttributes.SKY_FOG_END_DISTANCE, 1);
		smoky(builder, EnvironmentAttributes.CLOUD_FOG_END_DISTANCE, 1);
		builder.addPositionalLayer(EnvironmentAttributes.FOG_COLOR, (colour, at, interpolator) -> soot(colour, fumo.applyAsDouble(at)));
	}

	/** How light the light of the sky is at noon in the rain, of 1. */
	private static final double PIOGGIA_LUCE = 0.84;

	/** How much it rains and how much it is day, from 0 to 1 together: at night the rain is as dark as the game makes it. */
	private static double piove(ClientLevel level) {
		float rain = level.getRainLevel(1);
		return rain <= 0 ? 0 : rain * giorno(it.trapanimafia.core.CityCalendar.hour(level.getOverworldClockTime()));
	}

	/** Whether it is day, from 0 to 1, with an hour and a half of dawn and as much of dusk. */
	static double giorno(double hour) {
		return Math.clamp(Math.min(hour - 5.8, 18.7 - hour) / 1.5, 0, 1);
	}

	private static Vector3fc piombo(Vector3fc colour, float r, float g, float b, double part) {
		return part <= 0 ? colour : new Vector3f(colour).lerp(new Vector3f(r, g, b), (float) part);
	}

	private static Vector3fc season(ClientLevel level, Vector3fc colour, float part) {
		float[] f = it.trapanimafia.world.Stagioni.cielo(it.trapanimafia.core.CityCalendar.day(level.getOverworldClockTime()));
		return new Vector3f(tinge(colour.x(), f[0], part), tinge(colour.y(), f[1], part), tinge(colour.z(), f[2], part));
	}

	private static float tinge(float value, float factor, float part) {
		return Math.min(1, value * (1 + (factor - 1) * part));
	}

	/** How thick the smoke of a fire is at a point, from 0 to 1 (phase 26 [VF-20]): who draws the fires says it. */
	public static volatile java.util.function.ToDoubleFunction<Vec3> fumo = at -> 0;

	private static void smoky(EnvironmentAttributeSystem.Builder builder, EnvironmentAttribute<Float> distance, double part) {
		builder.addPositionalLayer(distance, (value, at, interpolator) -> {
			double smoke = fumo.applyAsDouble(at);
			return smoke <= 0 ? value : Float.valueOf((float) Math.min(value, Nebbia.nelFumo(smoke) * part));
		});
	}

	/** The colour of the air turns to the grey of soot. */
	private static Vector3fc soot(Vector3fc colour, double smoke) {
		return smoke <= 0 ? colour : new Vector3f(colour).lerp(new Vector3f(0.115f, 0.108f, 0.1f), (float) Math.min(1, smoke * 1.6));
	}

	/** How far one sees at the thickest of the scirocco, in blocks: the Egadi and Erice are gone. */
	private static final double HAZE = 150;

	/** How much sand is in the air now, from 0 to 1: with the scirocco it rises in the morning, is thickest in the afternoon, settles at night. */
	public static double haze(ClientLevel level) {
		long clock = level.getOverworldClockTime();
		if (it.trapanimafia.core.CityWeather.of(it.trapanimafia.core.CityCalendar.day(clock)) != it.trapanimafia.core.CityWeather.Wind.SCIROCCO) {
			return 0;
		}
		double h = haze(it.trapanimafia.core.CityCalendar.hour(clock));
		// fewer effects for who asks for them (accessibility): a veil, not a wall
		return it.trapanimafia.core.TrapaniConfig.get().accessibility.reduceEffects ? h * 0.3 : h;
	}

	/** The shape of the day of scirocco, by the hour. */
	static double haze(double hour) {
		if (hour < 6 || hour >= 23) {
			return 0.25;
		}
		double peak = Math.exp(-Math.pow((hour - 15) / 5.0, 2));
		return Math.clamp(0.3 + 0.7 * peak, 0, 1);
	}

	private static void hazy(ClientLevel level, EnvironmentAttributeSystem.Builder builder, EnvironmentAttribute<Float> distance, double least) {
		builder.addPositionalLayer(distance, (value, at, interpolator) -> {
			double haze = haze(level);
			return haze <= 0 || value <= least ? value : Float.valueOf((float) (value * Math.pow(least / value, haze)));
		});
	}

	/** The colour of the air turns to the milky ochre of the sand. */
	private static Vector3fc sand(Vector3fc colour, double haze) {
		if (haze <= 0) {
			return colour;
		}
		float light = Math.max(0.18f, Math.max(colour.x(), Math.max(colour.y(), colour.z())));
		return new Vector3f(colour).lerp(new Vector3f(light * 0.95f, light * 0.82f, light * 0.6f), (float) (haze * 0.8));
	}

	private static double fog(ClientLevel level, Vec3 at) {
		return Nebbia.density(at.x, at.y, at.z, level.getOverworldClockTime(), level.getRainLevel(1));
	}

	/** A distance that shrinks with the fog, by the same part for each step: so it closes in at an even pace. */
	private static void shorter(ClientLevel level, EnvironmentAttributeSystem.Builder builder, EnvironmentAttribute<Float> distance, double least) {
		builder.addPositionalLayer(distance, (value, at, interpolator) -> {
			double fog = fog(level, at);
			return fog <= 0 || value <= least ? value : Float.valueOf((float) (value * Math.pow(least / value, fog)));
		});
	}

	/** The colour of the air turns to the pale grey of a cloud, as light as the hour allows. */
	private static Vector3fc grey(Vector3fc colour, double fog) {
		if (fog <= 0) {
			return colour;
		}
		float light = 0.94f * Math.max(colour.x(), Math.max(colour.y(), colour.z()));
		return new Vector3f(colour).lerp(new Vector3f(light * 0.97f, light * 0.99f, light), (float) fog);
	}
}
