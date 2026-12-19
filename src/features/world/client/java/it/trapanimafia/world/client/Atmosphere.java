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
