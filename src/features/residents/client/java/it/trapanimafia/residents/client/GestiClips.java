package it.trapanimafia.residents.client;

import it.trapanimafia.residents.model.Gesto;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

/**
 * The gestures of the citizens as they are in art/blockbench/personaggi/cittadino.bbmodel: a clip each, on the player's shape.
 * Written by tools/gen_cittadino.py: change them there.
 */
public final class GestiClips {
	private GestiClips() {
	}

	private static Keyframe key(float time, float x, float y, float z) {
		return new Keyframe(time, KeyframeAnimations.degreeVec(x, y, z), AnimationChannel.Interpolations.LINEAR);
	}

	/** The turns of a bone in a clip, along a curve or held. */
	private static AnimationChannel turn(boolean curve, Keyframe... keys) {
		if (curve) {
			for (int k = 0; k < keys.length; k++) {
				keys[k] = new Keyframe(keys[k].timestamp(), keys[k].postTarget(), it.trapanimafia.client.mesh.Curva.DOLCE);
			}
		}
		return new AnimationChannel(AnimationChannel.Targets.ROTATION, keys);
	}

	/** The way a bone goes in a clip: time, x, y, z, in pixels. */
	private static AnimationChannel shift(float[]... keys) {
		Keyframe[] out = new Keyframe[keys.length];
		for (int k = 0; k < keys.length; k++) {
			out[k] = new Keyframe(keys[k][0], KeyframeAnimations.posVec(keys[k][1], keys[k][2], keys[k][3]), AnimationChannel.Interpolations.LINEAR);
		}
		return new AnimationChannel(AnimationChannel.Targets.POSITION, out);
	}

	public static final AnimationDefinition GESTO_SALUTA = AnimationDefinition.Builder.withLength(1.8f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -160f, 0f, -8f), key(0.55f, -160f, 0f, -34f), key(0.8f, -160f, 0f, -8f), key(1.05f, -160f, 0f, -34f), key(1.3f, -160f, 0f, -8f), key(1.8f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -3f, 0f, 5f), key(1.3f, -3f, 0f, 5f), key(1.8f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SALUTA_COPPOLA = AnimationDefinition.Builder.withLength(1.6f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -150f, -30f, 0f), key(0.9f, -150f, -30f, 0f), key(1.2f, -128f, 6f, 0f), key(1.6f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 14f, 0f, 0f), key(0.9f, 14f, 0f, 0f), key(1.3f, -2f, 0f, 0f), key(1.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_STRETTA_DI_MANO = AnimationDefinition.Builder.withLength(1.8f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.35f, -74f, -8f, 0f), key(0.6f, -84f, -8f, 0f), key(0.8f, -68f, -8f, 0f), key(1f, -84f, -8f, 0f), key(1.2f, -68f, -8f, 0f), key(1.4f, -76f, -8f, 0f), key(1.8f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 8f, 0f, 0f), key(1.3f, 4f, 0f, 0f), key(1.8f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_NZU = AnimationDefinition.Builder.withLength(1.4f)
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, -24f, 0f, 0f), key(0.7f, -24f, 0f, 0f), key(0.9f, -12f, 0f, 0f), key(1.05f, -22f, 0f, 0f), key(1.4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_MANO_A_CARCIOFO = AnimationDefinition.Builder.withLength(2f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -74f, -12f, 0f), key(0.55f, -94f, -12f, 0f), key(0.8f, -74f, -12f, 0f), key(1.05f, -94f, -12f, 0f), key(1.3f, -74f, -12f, 0f), key(1.55f, -94f, -12f, 0f), key(2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -5f, 0f, 7f), key(1.5f, -5f, 0f, 7f), key(2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_CHIACCHIERA = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -34f, -10f, 0f), key(0.5f, -64f, -16f, 0f), key(1f, -38f, -4f, 0f), key(1.6f, -70f, 6f, 0f), key(2.1f, -40f, -14f, 0f), key(2.8f, -28f, -6f, 0f), key(3.4f, -58f, -18f, 0f), key(4f, -34f, -10f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -12f, 6f, 0f), key(0.8f, -20f, 10f, 0f), key(1.6f, -52f, -8f, 0f), key(2.2f, -24f, 12f, 0f), key(2.9f, -60f, 16f, 0f), key(3.5f, -30f, 4f, 0f), key(4f, -12f, 6f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(1f, -3f, -4f, 2f), key(2f, 3f, 4f, -2f), key(3f, -2f, -3f, 2f), key(4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_MANI_DIETRO = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("right_arm", turn(false, key(0f, 34f, -34f, 6f)))
			.addAnimation("left_arm", turn(false, key(0f, 34f, 34f, -6f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(2f, 4f, 0f, 0f), key(4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_BRACCIA_CONSERTE = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -58f, -50f, 0f), key(2f, -60f, -50f, 0f), key(4f, -58f, -50f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -54f, 56f, 0f), key(2f, -56f, 56f, 0f), key(4f, -54f, 56f, 0f))).build();
	public static final AnimationDefinition GESTO_RIDE = AnimationDefinition.Builder.withLength(1.8f)
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -16f, 0f, 0f), key(0.5f, -10f, 0f, 0f), key(0.7f, -18f, 0f, 0f), key(0.9f, -10f, 0f, 0f), key(1.1f, -18f, 0f, 0f), key(1.3f, -10f, 0f, 0f), key(1.8f, 0f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -40f, -40f, 0f), key(1.3f, -40f, -40f, 0f), key(1.8f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -40f, 40f, 0f), key(1.3f, -40f, 40f, 0f), key(1.8f, 0f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.15f, 0f, 0.4f, 0f}, new float[] {0.3f, 0f, 0f, 0f}, new float[] {0.45f, 0f, 0.4f, 0f}, new float[] {0.6f, 0f, 0f, 0f}, new float[] {0.75f, 0f, 0.4f, 0f}, new float[] {0.9f, 0f, 0f, 0f}, new float[] {1.05f, 0f, 0.4f, 0f}, new float[] {1.2f, 0f, 0f, 0f}, new float[] {1.35f, 0f, 0.4f, 0f}, new float[] {1.5f, 0f, 0f, 0f}, new float[] {1.65f, 0f, 0.4f, 0f}, new float[] {1.8f, 0f, 0f, 0f})).build();
	public static final AnimationDefinition GESTO_APPLAUDE = AnimationDefinition.Builder.withLength(0.8f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -80f, -12f, 0f), key(0.2f, -80f, -32f, 0f), key(0.4f, -80f, -12f, 0f), key(0.6f, -80f, -32f, 0f), key(0.8f, -80f, -12f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -80f, 12f, 0f), key(0.2f, -80f, 32f, 0f), key(0.4f, -80f, 12f, 0f), key(0.6f, -80f, 32f, 0f), key(0.8f, -80f, 12f, 0f))).build();
	public static final AnimationDefinition GESTO_INDICA = AnimationDefinition.Builder.withLength(2f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.35f, -92f, 14f, 0f), key(1.5f, -92f, 14f, 0f), key(2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.35f, -2f, 14f, 0f), key(1.5f, -2f, 14f, 0f), key(2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_GINOCCHIA = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("right_arm", turn(false, key(0f, -50f, -4f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -50f, 4f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(2f, 3f, -5f, 0f), key(4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_ABBANNIA = AnimationDefinition.Builder.withLength(2.6f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -126f, -24f, 0f), key(2.1f, -126f, -24f, 0f), key(2.6f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -126f, 24f, 0f), key(2.1f, -126f, 24f, 0f), key(2.6f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -22f, 0f, 0f), key(0.8f, -17f, 0f, 0f), key(1.2f, -24f, 0f, 0f), key(1.7f, -17f, 0f, 0f), key(2.1f, -22f, 0f, 0f), key(2.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_MOSTRA = AnimationDefinition.Builder.withLength(2f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -112f, 10f, 0f), key(0.7f, -118f, 10f, 0f), key(1.1f, -108f, 10f, 0f), key(1.5f, -116f, 10f, 0f), key(2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -6f, 8f, 0f), key(1.5f, -6f, 8f, 0f), key(2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_QUANTO_ERA_GRANDE = AnimationDefinition.Builder.withLength(3.6f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -78f, -16f, 0f), key(1f, -78f, -10f, 0f), key(1.4f, -80f, 6f, 0f), key(1.9f, -80f, 6f, 0f), key(2.3f, -82f, 34f, 0f), key(3.1f, -82f, 38f, 0f), key(3.6f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -78f, 16f, 0f), key(1f, -78f, 10f, 0f), key(1.4f, -80f, -6f, 0f), key(1.9f, -80f, -6f, 0f), key(2.3f, -82f, -34f, 0f), key(3.1f, -82f, -38f, 0f), key(3.6f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(1f, 4f, 0f, 0f), key(2.4f, -6f, 0f, 0f), key(3.1f, -6f, 0f, 0f), key(3.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_RAMMENDA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -40f, -26f, 0f), key(0.5f, -48f, -30f, 0f), key(1f, -78f, 0f, 0f), key(1.2f, -78f, 0f, 0f), key(1.6f, -40f, -26f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -44f, 24f, 0f), key(0.8f, -48f, 26f, 0f), key(1.6f, -44f, 24f, 0f)))
			.addAnimation("head", turn(true, key(0f, 26f, -6f, 0f), key(0.8f, 24f, 0f, 0f), key(1.6f, 26f, -6f, 0f))).build();
	public static final AnimationDefinition GESTO_SPALA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("body", turn(true, key(0f, 26f, 0f, 0f), key(0.5f, 32f, 0f, 0f), key(1f, 12f, 0f, 0f), key(1.4f, 14f, 0f, 0f), key(2f, 26f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -1.214f, -5.26f}, new float[] {0.5f, 0f, -1.823f, -6.359f}, new float[] {1f, 0f, -0.262f, -2.495f}, new float[] {1.4f, 0f, -0.356f, -2.903f}, new float[] {2f, 0f, -1.214f, -5.26f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -1.214f, -5.26f}, new float[] {0.5f, 0f, -1.823f, -6.359f}, new float[] {1f, 0f, -0.262f, -2.495f}, new float[] {1.4f, 0f, -0.356f, -2.903f}, new float[] {2f, 0f, -1.214f, -5.26f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -1.214f, -5.26f}, new float[] {0.5f, 0f, -1.823f, -6.359f}, new float[] {1f, 0f, -0.262f, -2.495f}, new float[] {1.4f, 0f, -0.356f, -2.903f}, new float[] {2f, 0f, -1.214f, -5.26f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -1.214f, -5.26f}, new float[] {0.5f, 0f, -1.823f, -6.359f}, new float[] {1f, 0f, -0.262f, -2.495f}, new float[] {1.4f, 0f, -0.356f, -2.903f}, new float[] {2f, 0f, -1.214f, -5.26f}))
			.addAnimation("right_arm", turn(true, key(0f, -44f, -20f, 0f), key(0.5f, -36f, -20f, 0f), key(1f, -88f, -16f, 0f), key(1.4f, -92f, 26f, 0f), key(2f, -44f, -20f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -58f, 14f, 0f), key(0.5f, -52f, 14f, 0f), key(1f, -96f, 20f, 0f), key(1.4f, -98f, 54f, 0f), key(2f, -58f, 14f, 0f)))
			.addAnimation("head", turn(true, key(0f, 16f, 0f, 0f), key(1f, 4f, 0f, 0f), key(1.4f, 2f, -26f, 0f), key(2f, 16f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_IN_SPALLA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("right_arm", turn(false, key(0f, -176f, 0f, 14f)))
			.addAnimation("head", turn(false, key(0f, 4f, -8f, 8f)))
			.addAnimation("left_arm", turn(false, key(0f, -10f, 0f, -6f))).build();
	public static final AnimationDefinition GESTO_BATTE_FILTRO = AnimationDefinition.Builder.withLength(1.6f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, -76f, -14f, 0f), key(0.45f, -46f, -14f, 0f), key(0.65f, -74f, -14f, 0f), key(0.85f, -46f, -14f, 0f), key(1.05f, -74f, -14f, 0f), key(1.2f, -46f, -14f, 0f), key(1.6f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, -44f, 14f, 0f), key(1.2f, -44f, 14f, 0f), key(1.6f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 18f, 0f, 0f), key(1.2f, 18f, 0f, 0f), key(1.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SERVE = AnimationDefinition.Builder.withLength(1.8f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -66f, -8f, 0f), key(0.8f, -58f, -4f, 0f), key(1.1f, -58f, -4f, 0f), key(1.8f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, 12f, 0f, 0f), key(1f, 8f, 0f, 0f), key(1.3f, -6f, 0f, 0f), key(1.8f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_ASCIUGA = AnimationDefinition.Builder.withLength(1.2f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -58f, -30f, 0f), key(0.3f, -66f, -22f, 0f), key(0.6f, -58f, -30f, 0f), key(0.9f, -66f, -22f, 0f), key(1.2f, -58f, -30f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -56f, 30f, 0f)))
			.addAnimation("head", turn(true, key(0f, 10f, -8f, 0f), key(0.6f, 8f, -2f, 0f), key(1.2f, 10f, -8f, 0f))).build();
	public static final AnimationDefinition GESTO_PORGE = AnimationDefinition.Builder.withLength(2.4f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -66f, -12f, 0f), key(1.8f, -70f, -12f, 0f), key(2.4f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -66f, 12f, 0f), key(1.8f, -70f, 12f, 0f), key(2.4f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 6f, 0f, 6f), key(1.8f, 2f, 0f, 6f), key(2.4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_TIMBRA = AnimationDefinition.Builder.withLength(0.8f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -72f, -10f, 0f), key(0.2f, -44f, -10f, 0f), key(0.4f, -72f, -10f, 0f), key(0.8f, -72f, -10f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -72f, 10f, 0f), key(0.4f, -72f, 10f, 0f), key(0.6f, -44f, 10f, 0f), key(0.8f, -72f, 10f, 0f)))
			.addAnimation("head", turn(true, key(0f, 20f, 5f, 0f), key(0.4f, 20f, -5f, 0f), key(0.8f, 20f, 5f, 0f))).build();
	public static final AnimationDefinition GESTO_SCRIVE = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("left_arm", turn(false, key(0f, -62f, 26f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, -66f, -30f, 0f), key(0.2f, -69f, -27f, 0f), key(0.4f, -65f, -25f, 0f), key(0.6f, -68f, -22f, 0f), key(0.8f, -64f, -20f, 0f), key(1f, -67f, -18f, 0f), key(1.3f, -70f, -26f, 0f), key(1.6f, -66f, -30f, 0f)))
			.addAnimation("head", turn(true, key(0f, 22f, 0f, 0f), key(1f, 22f, 3f, 0f), key(1.3f, -4f, 0f, 0f), key(1.6f, 22f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_BATTE_A_MACCHINA = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -60f, -12f, 0f), key(0.25f, -54f, -10f, 0f), key(0.5f, -60f, -12f, 0f), key(0.75f, -54f, -10f, 0f), key(1f, -60f, -12f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -54f, 10f, 0f), key(0.25f, -60f, 12f, 0f), key(0.5f, -54f, 10f, 0f), key(0.75f, -60f, 12f, 0f), key(1f, -54f, 10f, 0f)))
			.addAnimation("head", turn(false, key(0f, 12f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_LEGGE = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -56f, -16f, 0f), key(2.5f, -58f, -16f, 0f), key(5f, -56f, -16f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -56f, 22f, 0f), key(2.5f, -58f, 22f, 0f), key(5f, -56f, 22f, 0f)))
			.addAnimation("head", turn(true, key(0f, 14f, -8f, 0f), key(1.2f, 14f, 8f, 0f), key(1.3f, 17f, -8f, 0f), key(2.5f, 17f, 8f, 0f), key(2.6f, 20f, -8f, 0f), key(3.9f, 20f, 8f, 0f), key(4.1f, 14f, -8f, 0f), key(5f, 14f, -8f, 0f))).build();
	public static final AnimationDefinition GESTO_SVENTOLA = AnimationDefinition.Builder.withLength(0.8f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -80f, -20f, 0f), key(0.2f, -92f, -30f, 0f), key(0.4f, -80f, -20f, 0f), key(0.6f, -92f, -30f, 0f), key(0.8f, -80f, -20f, 0f)))
			.addAnimation("head", turn(false, key(0f, -4f, -6f, 0f))).build();
	public static final AnimationDefinition GESTO_TELEFONO = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -64f, -22f, 0f), key(1.5f, -66f, -20f, 0f), key(3f, -64f, -22f, 0f)))
			.addAnimation("head", turn(false, key(0f, 24f, 4f, 0f))).build();
	public static final AnimationDefinition GESTO_GUARDA_OROLOGIO = AnimationDefinition.Builder.withLength(2f)
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -78f, 46f, 0f), key(1.4f, -78f, 46f, 0f), key(2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, 20f, -14f, 0f), key(1.2f, 20f, -14f, 0f), key(1.6f, -4f, 0f, 0f), key(2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_FOTOGRAFA = AnimationDefinition.Builder.withLength(2.2f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -96f, -26f, 0f), key(1.7f, -96f, -26f, 0f), key(2.2f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -94f, 32f, 0f), key(1.7f, -94f, 32f, 0f), key(2.2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, 3f, 0f, 4f), key(1.7f, 3f, 0f, 4f), key(2.2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_GIOCA_CARTA = AnimationDefinition.Builder.withLength(1.6f)
			.addAnimation("right_arm", turn(true, key(0f, -52f, -18f, 0f), key(0.35f, -138f, -4f, 0f), key(0.6f, -138f, -4f, 0f), key(0.75f, -48f, -8f, 0f), key(1.2f, -48f, -8f, 0f), key(1.6f, -52f, -18f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -62f, 24f, 0f)))
			.addAnimation("head", turn(true, key(0f, 12f, 0f, 0f), key(0.5f, -6f, 0f, 0f), key(0.8f, -2f, 0f, 0f), key(1.6f, 12f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_TIENE_CARTE = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("left_arm", turn(true, key(0f, -64f, 22f, 0f), key(2f, -66f, 22f, 0f), key(4f, -64f, 22f, 0f)))
			.addAnimation("right_arm", turn(false, key(0f, -48f, -16f, 0f)))
			.addAnimation("head", turn(true, key(0f, 16f, -10f, 0f), key(1.8f, 16f, -10f, 0f), key(2.1f, 0f, 14f, 0f), key(2.8f, 0f, 14f, 0f), key(3.1f, 16f, -10f, 0f), key(4f, 16f, -10f, 0f))).build();
	public static final AnimationDefinition GESTO_ALT = AnimationDefinition.Builder.withLength(3f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -176f, 0f, 0f), key(2.6f, -176f, 0f, 0f), key(3f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, 0f, 0f, -86f), key(2.6f, 0f, 0f, -86f), key(3f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -4f, 0f, 0f), key(2.6f, -4f, 0f, 0f), key(3f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_AVANTI = AnimationDefinition.Builder.withLength(3f)
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, 0f, 0f, -84f), key(2.6f, 0f, 0f, -84f), key(3f, 0f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -92f, 70f, 0f), key(0.7f, -96f, -30f, 0f), key(1.1f, -92f, 70f, 0f), key(1.5f, -96f, -30f, 0f), key(1.9f, -92f, 70f, 0f), key(2.3f, -96f, -30f, 0f), key(3f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, 0f, 26f, 0f), key(2.4f, 0f, 26f, 0f), key(3f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_FISCHIA = AnimationDefinition.Builder.withLength(1.2f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.2f, -122f, -30f, 0f), key(0.9f, -122f, -30f, 0f), key(1.2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, -8f, 0f, 0f), key(0.9f, -8f, 0f, 0f), key(1.2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_TAMBURELLA = AnimationDefinition.Builder.withLength(2.4f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -54f, -16f, 0f), key(0.15f, -57f, -16f, 0f), key(0.3f, -54f, -16f, 0f), key(0.45f, -57f, -16f, 0f), key(0.6f, -54f, -16f, 0f), key(2.4f, -54f, -16f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -50f, 20f, 0f)))
			.addAnimation("head", turn(true, key(0f, -2f, 0f, 0f), key(1.2f, -4f, -6f, 0f), key(2.4f, -2f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_LEVA_OCCHIALI = AnimationDefinition.Builder.withLength(3f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, -126f, -32f, 0f), key(0.9f, -126f, -32f, 0f), key(1.4f, -70f, -10f, 0f), key(2.4f, -70f, -10f, 0f), key(3f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 8f, 0f, 0f), key(1.2f, -4f, 0f, 0f), key(2.4f, -4f, 0f, 0f), key(3f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_TROMBA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -88f, -22f, 0f), key(0.5f, -92f, -22f, 0f), key(1f, -88f, -22f, 0f), key(1.5f, -92f, -22f, 0f), key(2f, -88f, -22f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -84f, 32f, 0f), key(0.25f, -86f, 30f, 0f), key(0.5f, -84f, 32f, 0f), key(0.75f, -86f, 30f, 0f), key(1f, -84f, 32f, 0f), key(1.25f, -86f, 30f, 0f), key(1.5f, -84f, 32f, 0f), key(1.75f, -86f, 30f, 0f), key(2f, -84f, 32f, 0f)))
			.addAnimation("head", turn(true, key(0f, -4f, 0f, 0f), key(1f, -8f, 0f, 0f), key(2f, -4f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_CLARINETTO = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -50f, -24f, 0f), key(0.25f, -53f, -24f, 0f), key(0.5f, -50f, -24f, 0f), key(0.75f, -53f, -24f, 0f), key(1f, -50f, -24f, 0f), key(1.25f, -53f, -24f, 0f), key(1.5f, -50f, -24f, 0f), key(1.75f, -53f, -24f, 0f), key(2f, -50f, -24f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -62f, 26f, 0f), key(0.25f, -60f, 26f, 0f), key(0.5f, -62f, 26f, 0f), key(0.75f, -60f, 26f, 0f), key(1f, -62f, 26f, 0f), key(1.25f, -60f, 26f, 0f), key(1.5f, -62f, 26f, 0f), key(1.75f, -60f, 26f, 0f), key(2f, -62f, 26f, 0f)))
			.addAnimation("head", turn(true, key(0f, 10f, -4f, 0f), key(1f, 10f, 4f, 0f), key(2f, 10f, -4f, 0f))).build();
	public static final AnimationDefinition GESTO_GRANCASSA = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -46f, 30f, 0f), key(0.25f, -54f, -20f, 0f), key(0.5f, -46f, 30f, 0f), key(1f, -46f, 30f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -44f, -18f, 0f))).build();
	public static final AnimationDefinition GESTO_TIRA_CORDA = AnimationDefinition.Builder.withLength(1.2f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -84f, -10f, 0f), key(0.6f, -48f, -10f, 0f), key(1.2f, -84f, -10f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -48f, 10f, 0f), key(0.6f, -84f, 10f, 0f), key(1.2f, -48f, 10f, 0f)))
			.addAnimation("head", turn(false, key(0f, 34f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_PIZZICA_GUANCIA = AnimationDefinition.Builder.withLength(1.8f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -88f, -6f, 0f), key(0.6f, -88f, -14f, 0f), key(0.8f, -88f, 0f, 0f), key(1f, -88f, -14f, 0f), key(1.2f, -88f, 0f, 0f), key(1.8f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, 0f, 0f, 10f), key(1.2f, 0f, 0f, -8f), key(1.8f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_DIPINGE = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -120f, -4f, 0f), key(0.8f, -66f, -4f, 0f), key(1.6f, -120f, -4f, 0f)))
			.addAnimation("head", turn(true, key(0f, -12f, 0f, 0f), key(0.8f, 8f, 0f, 0f), key(1.6f, -12f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_PORTA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -62f, -12f, 0f), key(1f, -64f, -12f, 0f), key(2f, -62f, -12f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -62f, 12f, 0f), key(1f, -64f, 12f, 0f), key(2f, -62f, 12f, 0f))).build();
	public static final AnimationDefinition GESTO_REGGE = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -176f, 0f, -3f), key(1.5f, -172f, 0f, -6f), key(3f, -176f, 0f, -3f)))
			.addAnimation("left_arm", turn(true, key(0f, -6f, 0f, -2f), key(1.5f, -8f, 0f, -3f), key(3f, -6f, 0f, -2f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 1.4f), key(1.5f, 0f, 0f, -1.4f), key(3f, 0f, 0f, 1.4f)))
			.addAnimation("head", turn(true, key(0f, -2f, -12f, 0f), key(1.5f, 2f, -16f, 0f), key(3f, -2f, -12f, 0f))).build();
	public static final AnimationDefinition GESTO_INCHINO = AnimationDefinition.Builder.withLength(3.2f)
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.8f, 46f, 0f, 0f), key(1.6f, 46f, 0f, 0f), key(2.3f, 0f, 0f, 0f), key(3.2f, 0f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.8f, 0f, -3.664f, -8.632f}, new float[] {1.6f, 0f, -3.664f, -8.632f}, new float[] {2.3f, 0f, 0f, 0f}, new float[] {3.2f, 0f, 0f, 0f}))
			.addAnimation("head", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.8f, 0f, -3.664f, -8.632f}, new float[] {1.6f, 0f, -3.664f, -8.632f}, new float[] {2.3f, 0f, 0f, 0f}, new float[] {3.2f, 0f, 0f, 0f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.8f, 0f, -3.664f, -8.632f}, new float[] {1.6f, 0f, -3.664f, -8.632f}, new float[] {2.3f, 0f, 0f, 0f}, new float[] {3.2f, 0f, 0f, 0f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.8f, 0f, -3.664f, -8.632f}, new float[] {1.6f, 0f, -3.664f, -8.632f}, new float[] {2.3f, 0f, 0f, 0f}, new float[] {3.2f, 0f, 0f, 0f}))
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.8f, -62f, -8f, 0f), key(1.2f, -40f, -8f, 0f), key(1.6f, -62f, -8f, 0f), key(2.3f, -30f, 0f, 0f), key(3.2f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.8f, 30f, -30f, 0f), key(1.8f, 30f, -30f, 0f), key(3.2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.8f, -10f, 0f, 0f), key(1.6f, -26f, 0f, 0f), key(2.5f, -10f, 0f, 0f), key(3.2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SOFFIA = AnimationDefinition.Builder.withLength(2.6f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -92f, -26f, 0f), key(2.1f, -92f, -26f, 0f), key(2.6f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -12f, 0f, 0f), key(0.8f, -14f, 0f, 0f), key(1.1f, 8f, 0f, 0f), key(1.9f, 8f, 0f, 0f), key(2.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_BAULE = AnimationDefinition.Builder.withLength(2.8f)
			.addAnimation("right_arm", turn(true, key(0f, -30f, -10f, 0f), key(0.5f, -98f, -10f, 0f), key(1.2f, -98f, -10f, 0f), key(1.35f, -30f, -10f, 0f), key(2.8f, -30f, -10f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -44f, 16f, 0f)))
			.addAnimation("head", turn(true, key(0f, 18f, 0f, 0f), key(0.8f, 24f, 0f, 0f), key(1.35f, -2f, -40f, 0f), key(1.8f, -2f, 40f, 0f), key(2.3f, -2f, -30f, 0f), key(2.8f, 18f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_AGGIUDICATO = AnimationDefinition.Builder.withLength(2.2f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -134f, -6f, 0f), key(0.5f, -62f, -6f, 0f), key(0.75f, -126f, -6f, 0f), key(0.95f, -62f, -6f, 0f), key(1.3f, -62f, -6f, 0f), key(2.2f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(1f, 0f, 0f, -20f), key(1.2f, -94f, -18f, 0f), key(1.8f, -94f, -18f, 0f), key(2.2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.9f, 6f, 0f, 0f), key(1.2f, -6f, -14f, 0f), key(1.8f, -6f, -14f, 0f), key(2.2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SILENZIO = AnimationDefinition.Builder.withLength(2.8f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -124f, -34f, 0f), key(1.4f, -124f, -34f, 0f), key(1.9f, 0f, 0f, 0f), key(2.8f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, 2f, 0f, 0f), key(1.3f, 2f, 0f, 0f), key(1.7f, -6f, -64f, 0f), key(2.4f, -6f, -64f, 0f), key(2.8f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_STECCA = AnimationDefinition.Builder.withLength(2.6f)
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 40f, 0f, 0f), key(1.9f, 40f, 0f, 0f), key(2.6f, 0f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.5f, 0f, -2.807f, -7.713f}, new float[] {1.9f, 0f, -2.807f, -7.713f}, new float[] {2.6f, 0f, 0f, 0f}))
			.addAnimation("head", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.5f, 0f, -2.807f, -7.713f}, new float[] {1.9f, 0f, -2.807f, -7.713f}, new float[] {2.6f, 0f, 0f, 0f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.5f, 0f, -2.807f, -7.713f}, new float[] {1.9f, 0f, -2.807f, -7.713f}, new float[] {2.6f, 0f, 0f, 0f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.5f, 0f, -2.807f, -7.713f}, new float[] {1.9f, 0f, -2.807f, -7.713f}, new float[] {2.6f, 0f, 0f, 0f}))
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, -62f, -6f, 0f), key(0.85f, -48f, -6f, 0f), key(1.1f, -64f, -6f, 0f), key(1.4f, -44f, -6f, 0f), key(1.55f, -84f, -6f, 0f), key(1.9f, -84f, -6f, 0f), key(2.6f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, -108f, -16f, 0f), key(1.9f, -108f, -16f, 0f), key(2.6f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, -22f, 0f, 0f), key(1.9f, -22f, 0f, 0f), key(2.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_INCOCCIA = AnimationDefinition.Builder.withLength(1.4f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -52f, -30f, 0f), key(0.35f, -64f, -16f, 0f), key(0.7f, -52f, -2f, 0f), key(1.05f, -40f, -16f, 0f), key(1.4f, -52f, -30f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -54f, 26f, 0f)))
			.addAnimation("head", turn(true, key(0f, 26f, -4f, 0f), key(0.7f, 26f, 4f, 0f), key(1.4f, 26f, -4f, 0f))).build();
	public static final AnimationDefinition GESTO_ASTA_DESTRA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -168f, 0f, 10f), key(1f, -172f, 0f, 10f), key(2f, -168f, 0f, 10f)))
			.addAnimation("left_arm", turn(true, key(0f, -64f, -8f, 0f), key(1f, -60f, -8f, 0f), key(2f, -64f, -8f, 0f)))
			.addAnimation("head", turn(true, key(0f, 12f, 4f, -13f), key(1f, 9f, 4f, -13f), key(2f, 12f, 4f, -13f))).build();
	public static final AnimationDefinition GESTO_ASTA_SINISTRA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("left_arm", turn(true, key(0f, -168f, 0f, -10f), key(1f, -172f, 0f, -10f), key(2f, -168f, 0f, -10f)))
			.addAnimation("right_arm", turn(true, key(0f, -64f, 8f, 0f), key(1f, -60f, 8f, 0f), key(2f, -64f, 8f, 0f)))
			.addAnimation("head", turn(true, key(0f, 12f, -4f, 13f), key(1f, 9f, -4f, 13f), key(2f, 12f, -4f, 13f))).build();
	public static final AnimationDefinition GESTO_CIACCULA = AnimationDefinition.Builder.withLength(1.2f)
			.addAnimation("right_arm", turn(true, key(0f, -40f, -6f, 0f), key(0.3f, -132f, -10f, 0f), key(0.42f, -66f, -14f, 0f), key(0.5f, -74f, -14f, 0f), key(0.9f, -66f, -14f, 0f), key(1.2f, -40f, -6f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -30f, 10f, 0f), key(0.3f, -70f, 26f, 0f), key(0.9f, -70f, 26f, 0f), key(1.2f, -30f, 10f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -6f, 0f, 0f), key(0.5f, 6f, 0f, 0f), key(1.2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_CERO = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -58f, -16f, 0f), key(1.5f, -60f, -16f, 0f), key(3f, -58f, -16f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -46f, 30f, 0f), key(1.5f, -48f, 30f, 0f), key(3f, -46f, 30f, 0f)))
			.addAnimation("head", turn(true, key(0f, 10f, 0f, 0f), key(1.5f, 7f, 0f, 0f), key(3f, 10f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_STENDARDO = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -78f, -20f, 0f), key(1.5f, -76f, -20f, 0f), key(3f, -78f, -20f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -44f, 32f, 0f), key(1.5f, -42f, 32f, 0f), key(3f, -44f, 32f, 0f)))
			.addAnimation("head", turn(false, key(0f, -2f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_TAMBURO = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -44f, -10f, 0f), key(0.2f, -70f, -10f, 0f), key(0.3f, -42f, -10f, 0f), key(1f, -44f, -10f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -44f, 10f, 0f), key(0.5f, -44f, 10f, 0f), key(0.7f, -70f, 10f, 0f), key(0.8f, -42f, 10f, 0f), key(1f, -44f, 10f, 0f)))
			.addAnimation("head", turn(false, key(0f, 4f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_MANGIA = AnimationDefinition.Builder.withLength(4.4f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -52f, -14f, 0f), key(0.5f, -112f, -30f, 0f), key(0.95f, -114f, -30f, 0f), key(1.45f, -54f, -14f, 0f), key(2.6f, -50f, -12f, 0f), key(3.7f, -52f, -14f, 0f), key(4.4f, -52f, -14f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 12f, 0f, 0f), key(0.95f, 4f, 0f, 0f), key(1.3f, -2f, 0f, 0f), key(1.6f, 3f, -6f, 0f), key(1.9f, -2f, -8f, 0f), key(2.2f, 3f, -6f, 0f), key(2.5f, -2f, 4f, 0f), key(3.2f, 2f, 8f, 0f), key(4.4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_BEVE = AnimationDefinition.Builder.withLength(4.8f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -48f, -12f, 0f), key(0.6f, -116f, -26f, 0f), key(1f, -124f, -26f, 0f), key(1.6f, -126f, -26f, 0f), key(2.1f, -50f, -12f, 0f), key(3.6f, -46f, -10f, 0f), key(4.8f, -48f, -12f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.6f, -4f, 0f, 0f), key(1f, -16f, 0f, 0f), key(1.6f, -18f, 0f, 0f), key(2.1f, 0f, 0f, 0f), key(3.2f, 3f, -10f, 0f), key(4.8f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_BRINDA = AnimationDefinition.Builder.withLength(3f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.45f, -108f, 14f, 0f), key(1f, -112f, 14f, 0f), key(1.5f, -118f, -26f, 0f), key(2.1f, -124f, -26f, 0f), key(2.6f, -50f, -12f, 0f), key(3f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.45f, -6f, 8f, 0f), key(1f, -6f, 8f, 0f), key(1.6f, -14f, 0f, 0f), key(2.1f, -16f, 0f, 0f), key(3f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SOCCORRE = AnimationDefinition.Builder.withLength(3.2f).looping()
			.addAnimation("body", turn(true, key(0f, 50f, 0f, 0f), key(1f, 56f, 0f, 0f), key(1.9f, 52f, 0f, 0f), key(3.2f, 50f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -4.287f, -9.193f}, new float[] {1f, 0f, -5.29f, -9.948f}, new float[] {1.9f, 0f, -4.612f, -9.456f}, new float[] {3.2f, 0f, -4.287f, -9.193f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -4.287f, -9.193f}, new float[] {1f, 0f, -5.29f, -9.948f}, new float[] {1.9f, 0f, -4.612f, -9.456f}, new float[] {3.2f, 0f, -4.287f, -9.193f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -4.287f, -9.193f}, new float[] {1f, 0f, -5.29f, -9.948f}, new float[] {1.9f, 0f, -4.612f, -9.456f}, new float[] {3.2f, 0f, -4.287f, -9.193f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -4.287f, -9.193f}, new float[] {1f, 0f, -5.29f, -9.948f}, new float[] {1.9f, 0f, -4.612f, -9.456f}, new float[] {3.2f, 0f, -4.287f, -9.193f}))
			.addAnimation("right_arm", turn(true, key(0f, -62f, -14f, 0f), key(0.6f, -74f, -22f, 0f), key(1.2f, -70f, -6f, 0f), key(1.9f, -58f, -12f, 0f), key(3.2f, -62f, -14f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -66f, 16f, 0f), key(0.8f, -60f, 24f, 0f), key(1.6f, -76f, 10f, 0f), key(2.4f, -66f, 18f, 0f), key(3.2f, -66f, 16f, 0f)))
			.addAnimation("head", turn(true, key(0f, 26f, 0f, 0f), key(0.9f, 20f, -12f, 0f), key(1.9f, 30f, 10f, 0f), key(3.2f, 26f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SPINGE = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("body", turn(true, key(0f, 8f, 0f, 0f), key(1f, 10f, 0f, 0f), key(2f, 8f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {1f, 0f, -0.182f, -2.084f}, new float[] {2f, 0f, -0.117f, -1.67f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {1f, 0f, -0.182f, -2.084f}, new float[] {2f, 0f, -0.117f, -1.67f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {1f, 0f, -0.182f, -2.084f}, new float[] {2f, 0f, -0.117f, -1.67f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {1f, 0f, -0.182f, -2.084f}, new float[] {2f, 0f, -0.117f, -1.67f}))
			.addAnimation("right_arm", turn(true, key(0f, -52f, -4f, 0f), key(1f, -54f, -4f, 0f), key(2f, -52f, -4f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -52f, 4f, 0f), key(1f, -54f, 4f, 0f), key(2f, -52f, 4f, 0f))).build();
	public static final AnimationDefinition GESTO_SALUTO_MILITARE = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -140f, -42f, 0f), key(2f, -142f, -42f, 0f), key(4f, -140f, -42f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, 0f, 0f, 2f)))
			.addAnimation("head", turn(false, key(0f, -4f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SULL_ATTENTI = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("right_arm", turn(false, key(0f, 0f, 0f, -1f)))
			.addAnimation("left_arm", turn(false, key(0f, 0f, 0f, 1f)))
			.addAnimation("head", turn(true, key(0f, -5f, 0f, 0f), key(2f, -6f, 0f, 0f), key(4f, -5f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_GINNASTICA = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 10f), key(0.25f, 0f, 0f, 158f), key(0.5f, 0f, 0f, 10f), key(0.75f, 0f, 0f, 158f), key(1f, 0f, 0f, 10f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, -10f), key(0.25f, 0f, 0f, -158f), key(0.5f, 0f, 0f, -10f), key(0.75f, 0f, 0f, -158f), key(1f, 0f, 0f, -10f)))
			.addAnimation("right_leg", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, 0f, 14f), key(0.5f, 0f, 0f, 0f), key(0.75f, 0f, 0f, 14f), key(1f, 0f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, 0f, -14f), key(0.5f, 0f, 0f, 0f), key(0.75f, 0f, 0f, -14f), key(1f, 0f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.25f, 0f, 1.2f, 0f}, new float[] {0.5f, 0f, 0f, 0f}, new float[] {0.75f, 0f, 1.2f, 0f}, new float[] {1f, 0f, 0f, 0f}))
			.addAnimation("head", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.25f, 0f, 1.2f, 0f}, new float[] {0.5f, 0f, 0f, 0f}, new float[] {0.75f, 0f, 1.2f, 0f}, new float[] {1f, 0f, 0f, 0f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.25f, 0f, 1.2f, 0f}, new float[] {0.5f, 0f, 0f, 0f}, new float[] {0.75f, 0f, 1.2f, 0f}, new float[] {1f, 0f, 0f, 0f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.25f, 0f, 1.2f, 0f}, new float[] {0.5f, 0f, 0f, 0f}, new float[] {0.75f, 0f, 1.2f, 0f}, new float[] {1f, 0f, 0f, 0f})).build();
	public static final AnimationDefinition GESTO_TROMBONE = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -84f, -10f, 0f), key(0.4f, -76f, 2f, 0f), key(0.8f, -86f, -14f, 0f), key(1.2f, -72f, 4f, 0f), key(1.6f, -84f, -10f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -96f, 30f, 0f)))
			.addAnimation("head", turn(true, key(0f, -4f, 0f, 0f), key(0.8f, -7f, 0f, 0f), key(1.6f, -4f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_FLICORNO = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -60f, -24f, 0f), key(0.4f, -62f, -25f, 0f), key(0.8f, -60f, -24f, 0f), key(1.6f, -60f, -24f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -56f, 38f, 0f)))
			.addAnimation("head", turn(true, key(0f, -3f, 0f, 0f), key(0.8f, -6f, 0f, 0f), key(1.6f, -3f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_MIRA = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("body", turn(true, key(0f, 6f, 0f, 0f), key(2f, 7f, 0f, 0f), key(4f, 6f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.066f, -1.254f}, new float[] {2f, 0f, -0.089f, -1.462f}, new float[] {4f, 0f, -0.066f, -1.254f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.066f, -1.254f}, new float[] {2f, 0f, -0.089f, -1.462f}, new float[] {4f, 0f, -0.066f, -1.254f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.066f, -1.254f}, new float[] {2f, 0f, -0.089f, -1.462f}, new float[] {4f, 0f, -0.066f, -1.254f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.066f, -1.254f}, new float[] {2f, 0f, -0.089f, -1.462f}, new float[] {4f, 0f, -0.066f, -1.254f}))
			.addAnimation("right_arm", turn(true, key(0f, -102f, -18f, 0f), key(2f, -104f, -18f, 0f), key(4f, -102f, -18f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -99f, 36f, 0f), key(2f, -101f, 36f, 0f), key(4f, -99f, 36f, 0f)))
			.addAnimation("head", turn(true, key(0f, 8f, -16f, 14f), key(2f, 7f, -16f, 14f), key(4f, 8f, -16f, 14f))).build();
	public static final AnimationDefinition GESTO_AGITA = AnimationDefinition.Builder.withLength(1.2f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -156f, 0f, -4f), key(0.3f, -152f, 0f, -34f), key(0.6f, -156f, 0f, -4f), key(0.9f, -152f, 0f, -34f), key(1.2f, -156f, 0f, -4f)))
			.addAnimation("head", turn(false, key(0f, -4f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_LAVORA_AL_BANCO = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("body", turn(true, key(0f, 14f, 0f, 0f), key(0.8f, 18f, 0f, 0f), key(1.6f, 14f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.356f, -2.903f}, new float[] {0.8f, 0f, -0.587f, -3.708f}, new float[] {1.6f, 0f, -0.356f, -2.903f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.356f, -2.903f}, new float[] {0.8f, 0f, -0.587f, -3.708f}, new float[] {1.6f, 0f, -0.356f, -2.903f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.356f, -2.903f}, new float[] {0.8f, 0f, -0.587f, -3.708f}, new float[] {1.6f, 0f, -0.356f, -2.903f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.356f, -2.903f}, new float[] {0.8f, 0f, -0.587f, -3.708f}, new float[] {1.6f, 0f, -0.356f, -2.903f}))
			.addAnimation("right_arm", turn(true, key(0f, -62f, -18f, 0f), key(0.3f, -48f, -14f, 0f), key(0.6f, -64f, -20f, 0f), key(0.9f, -48f, -14f, 0f), key(1.2f, -62f, -8f, 0f), key(1.6f, -62f, -18f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -52f, 18f, 0f), key(0.8f, -56f, 12f, 0f), key(1.6f, -52f, 18f, 0f)))
			.addAnimation("head", turn(true, key(0f, 20f, 0f, 0f), key(0.8f, 24f, -5f, 0f), key(1.6f, 20f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_CERCHIO_LUCE = AnimationDefinition.Builder.withLength(1.2f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -112f, 4f, 0f), key(0.15f, -106.1f, -10.1f, 0f), key(0.3f, -92f, -16f, 0f), key(0.45f, -77.9f, -10.1f, 0f), key(0.6f, -72f, 4f, 0f), key(0.75f, -77.9f, 18.1f, 0f), key(0.9f, -92f, 24f, 0f), key(1.05f, -106.1f, 18.1f, 0f), key(1.2f, -112f, 4f, 0f)))
			.addAnimation("head", turn(true, key(0f, -8f, 4f, 0f), key(0.6f, -4f, -4f, 0f), key(1.2f, -8f, 4f, 0f))).build();
	public static final AnimationDefinition GESTO_SPAZZA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("body", turn(true, key(0f, 14f, 0f, 0f), key(0.8f, 20f, 0f, 0f), key(1.6f, 14f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.356f, -2.903f}, new float[] {0.8f, 0f, -0.724f, -4.104f}, new float[] {1.6f, 0f, -0.356f, -2.903f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.356f, -2.903f}, new float[] {0.8f, 0f, -0.724f, -4.104f}, new float[] {1.6f, 0f, -0.356f, -2.903f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.356f, -2.903f}, new float[] {0.8f, 0f, -0.724f, -4.104f}, new float[] {1.6f, 0f, -0.356f, -2.903f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.356f, -2.903f}, new float[] {0.8f, 0f, -0.724f, -4.104f}, new float[] {1.6f, 0f, -0.356f, -2.903f}))
			.addAnimation("right_arm", turn(true, key(0f, -48f, -24f, 0f), key(0.5f, -56f, 6f, 0f), key(0.9f, -52f, 18f, 0f), key(1.6f, -48f, -24f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -60f, 4f, 0f), key(0.5f, -66f, 34f, 0f), key(0.9f, -62f, 44f, 0f), key(1.6f, -60f, 4f, 0f)))
			.addAnimation("head", turn(true, key(0f, 16f, -4f, 0f), key(0.8f, 20f, 6f, 0f), key(1.6f, 16f, -4f, 0f))).build();
	public static final AnimationDefinition GESTO_ABBRACCIA = AnimationDefinition.Builder.withLength(2.6f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, -74f, 34f, 0f), key(1f, -82f, -34f, 0f), key(2f, -80f, -34f, 0f), key(2.6f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, -74f, -34f, 0f), key(1f, -78f, 34f, 0f), key(2f, -76f, 34f, 0f), key(2.6f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.6f, -4f, 0f, 0f), key(1.1f, 6f, 0f, 9f), key(2f, 6f, 0f, 9f), key(2.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_PALLEGGIA = AnimationDefinition.Builder.withLength(0.45f).looping()
			.addAnimation("body", turn(false, key(0f, 14f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.356f, -2.903f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.356f, -2.903f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.356f, -2.903f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.356f, -2.903f}))
			.addAnimation("right_arm", turn(true, key(0f, -30f, 4f, 6f), key(0.22f, -58f, 4f, 6f), key(0.45f, -30f, 4f, 6f)))
			.addAnimation("left_arm", turn(false, key(0f, -26f, 14f, -16f)))
			.addAnimation("head", turn(false, key(0f, -8f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_TIRA_A_CANESTRO = AnimationDefinition.Builder.withLength(1.2f)
			.addAnimation("right_arm", turn(true, key(0f, -60f, -18f, 0f), key(0.2f, -112f, -22f, 0f), key(0.36f, -146f, -12f, 0f), key(0.5f, -176f, 0f, 0f), key(0.9f, -166f, 0f, 0f), key(1.2f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -56f, 26f, 0f), key(0.2f, -108f, 28f, 0f), key(0.36f, -138f, 20f, 0f), key(0.5f, -150f, 4f, -8f), key(0.8f, -120f, 0f, -8f), key(1.2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -16f, 0f, 0f), key(0.9f, -16f, 0f, 0f), key(1.2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_DIFENDE = AnimationDefinition.Builder.withLength(0.8f).looping()
			.addAnimation("body", turn(false, key(0f, 16f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.465f, -3.308f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.465f, -3.308f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.465f, -3.308f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.465f, -3.308f}))
			.addAnimation("right_arm", turn(true, key(0f, -26f, 0f, 58f), key(0.2f, -34f, 0f, 74f), key(0.4f, -26f, 0f, 58f), key(0.6f, -34f, 0f, 74f), key(0.8f, -26f, 0f, 58f)))
			.addAnimation("left_arm", turn(true, key(0f, -34f, 0f, -74f), key(0.2f, -26f, 0f, -58f), key(0.4f, -34f, 0f, -74f), key(0.6f, -26f, 0f, -58f), key(0.8f, -34f, 0f, -74f)))
			.addAnimation("head", turn(false, key(0f, -12f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SALTA_A_MURO = AnimationDefinition.Builder.withLength(0.8f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.18f, -172f, 0f, 5f), key(0.5f, -174f, 0f, 5f), key(0.8f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.18f, -172f, 0f, -5f), key(0.5f, -174f, 0f, -5f), key(0.8f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.2f, -20f, 0f, 0f), key(0.8f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_BAGHER = AnimationDefinition.Builder.withLength(0.7f)
			.addAnimation("body", turn(true, key(0f, 10f, 0f, 0f), key(0.15f, 26f, 0f, 0f), key(0.3f, 16f, 0f, 0f), key(0.7f, 0f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.182f, -2.084f}, new float[] {0.15f, 0f, -1.214f, -5.26f}, new float[] {0.3f, 0f, -0.465f, -3.308f}, new float[] {0.7f, 0f, 0f, 0f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.182f, -2.084f}, new float[] {0.15f, 0f, -1.214f, -5.26f}, new float[] {0.3f, 0f, -0.465f, -3.308f}, new float[] {0.7f, 0f, 0f, 0f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.182f, -2.084f}, new float[] {0.15f, 0f, -1.214f, -5.26f}, new float[] {0.3f, 0f, -0.465f, -3.308f}, new float[] {0.7f, 0f, 0f, 0f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.182f, -2.084f}, new float[] {0.15f, 0f, -1.214f, -5.26f}, new float[] {0.3f, 0f, -0.465f, -3.308f}, new float[] {0.7f, 0f, 0f, 0f}))
			.addAnimation("right_arm", turn(true, key(0f, -30f, -14f, 0f), key(0.12f, -36f, -24f, 0f), key(0.25f, -66f, -25f, 0f), key(0.4f, -86f, -25f, 0f), key(0.7f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -30f, 14f, 0f), key(0.12f, -36f, 24f, 0f), key(0.25f, -66f, 25f, 0f), key(0.4f, -86f, 25f, 0f), key(0.7f, 0f, 0f, 0f)))
			.addAnimation("head", turn(false, key(0f, -14f, 0f, 0f), key(0.7f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_PALLEGGIO_ALTO = AnimationDefinition.Builder.withLength(0.6f)
			.addAnimation("right_arm", turn(true, key(0f, -120f, -30f, 0f), key(0.1f, -132f, -30f, 0f), key(0.2f, -152f, -24f, 0f), key(0.32f, -172f, -8f, 0f), key(0.6f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -120f, 30f, 0f), key(0.1f, -132f, 30f, 0f), key(0.2f, -152f, 24f, 0f), key(0.32f, -172f, 8f, 0f), key(0.6f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, -26f, 0f, 0f), key(0.3f, -30f, 0f, 0f), key(0.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SCHIACCIATA = AnimationDefinition.Builder.withLength(1.2f)
			.addAnimation("right_arm", turn(true, key(0f, -20f, 0f, 8f), key(0.16f, -150f, 0f, 24f), key(0.28f, -206f, 0f, 18f), key(0.4f, -168f, 0f, 0f), key(0.54f, -64f, -14f, 0f), key(0.8f, -30f, -10f, 0f), key(1.2f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -20f, 0f, -8f), key(0.2f, -158f, 0f, -10f), key(0.4f, -90f, 0f, -14f), key(0.6f, -10f, 0f, -10f), key(1.2f, 0f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.28f, -8f, 0f, 0f), key(0.5f, 12f, 0f, 0f), key(1.2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, -24f, 0f, 0f), key(0.4f, -18f, 0f, 0f), key(0.7f, 6f, 0f, 0f), key(1.2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_BATTUTA = AnimationDefinition.Builder.withLength(0.9f)
			.addAnimation("right_arm", turn(true, key(0f, -70f, 20f, 0f), key(0.17f, -204f, 0f, 16f), key(0.3f, -170f, 0f, 0f), key(0.44f, -60f, -16f, 0f), key(0.65f, -24f, -10f, 0f), key(0.9f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -140f, 0f, -4f), key(0.2f, -120f, 0f, -8f), key(0.4f, -30f, 0f, -10f), key(0.9f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, -26f, 0f, 0f), key(0.3f, -18f, 0f, 0f), key(0.9f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_DRITTO = AnimationDefinition.Builder.withLength(0.6f)
			.addAnimation("right_arm", turn(true, key(0f, -54f, 62f, 0f), key(0.09f, -70f, 86f, 0f), key(0.2f, -84f, 14f, 0f), key(0.33f, -104f, -46f, 0f), key(0.6f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -60f, -10f, 0f), key(0.2f, -40f, 0f, -20f), key(0.6f, 0f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, -22f, 0f), key(0.09f, 0f, -26f, 0f), key(0.33f, 0f, 22f, 0f), key(0.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_ROVESCIO = AnimationDefinition.Builder.withLength(0.6f)
			.addAnimation("right_arm", turn(true, key(0f, -56f, -48f, 0f), key(0.09f, -66f, -60f, 0f), key(0.2f, -82f, -8f, 0f), key(0.33f, -96f, 62f, 0f), key(0.6f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -56f, 30f, 0f), key(0.2f, -24f, 0f, -26f), key(0.6f, 0f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 22f, 0f), key(0.09f, 0f, 26f, 0f), key(0.33f, 0f, -20f, 0f), key(0.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_VOLEE = AnimationDefinition.Builder.withLength(0.45f)
			.addAnimation("right_arm", turn(true, key(0f, -96f, 36f, 0f), key(0.15f, -98f, -4f, 0f), key(0.25f, -92f, -16f, 0f), key(0.45f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -60f, 20f, 0f), key(0.45f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SMASH = AnimationDefinition.Builder.withLength(0.8f)
			.addAnimation("right_arm", turn(true, key(0f, -120f, 20f, 0f), key(0.16f, -206f, 0f, 16f), key(0.3f, -170f, 0f, 0f), key(0.42f, -58f, -16f, 0f), key(0.8f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -150f, 0f, -10f), key(0.25f, -130f, 0f, -10f), key(0.45f, -20f, 0f, -8f), key(0.8f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, -28f, 0f, 0f), key(0.3f, -16f, 0f, 0f), key(0.8f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_CALCIA = AnimationDefinition.Builder.withLength(0.5f)
			.addAnimation("right_leg", turn(true, key(0f, 0f, 0f, 0f), key(0.08f, 46f, 0f, 0f), key(0.15f, -6f, 0f, 0f), key(0.25f, -64f, 0f, 0f), key(0.5f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.08f, -44f, 0f, -16f), key(0.25f, 30f, 0f, -20f), key(0.5f, 0f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.08f, 30f, 0f, 20f), key(0.25f, -36f, 0f, 16f), key(0.5f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_PARA = AnimationDefinition.Builder.withLength(0.9f)
			.addAnimation("right_arm", turn(true, key(0f, -50f, 0f, 30f), key(0.15f, -150f, 0f, 44f), key(0.5f, -150f, 0f, 44f), key(0.9f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -50f, 0f, -30f), key(0.15f, -150f, 0f, 10f), key(0.5f, -150f, 0f, 10f), key(0.9f, 0f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.18f, 0f, 0f, 16f), key(0.5f, 0f, 0f, 14f), key(0.9f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_PRESA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("body", turn(true, key(0f, 10f, 0f, 0f), key(0.8f, 13f, 0f, 0f), key(1.6f, 10f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.182f, -2.084f}, new float[] {0.8f, 0f, -0.308f, -2.699f}, new float[] {1.6f, 0f, -0.182f, -2.084f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.182f, -2.084f}, new float[] {0.8f, 0f, -0.308f, -2.699f}, new float[] {1.6f, 0f, -0.182f, -2.084f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.182f, -2.084f}, new float[] {0.8f, 0f, -0.308f, -2.699f}, new float[] {1.6f, 0f, -0.182f, -2.084f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.182f, -2.084f}, new float[] {0.8f, 0f, -0.308f, -2.699f}, new float[] {1.6f, 0f, -0.182f, -2.084f}))
			.addAnimation("right_arm", turn(true, key(0f, -80f, -10f, 0f), key(0.5f, -72f, -14f, 0f), key(0.9f, -84f, -8f, 0f), key(1.6f, -80f, -10f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -70f, 12f, 0f), key(0.6f, -78f, 8f, 0f), key(1.1f, -66f, 14f, 0f), key(1.6f, -70f, 12f, 0f))).build();
	public static final AnimationDefinition GESTO_PROIETTA = AnimationDefinition.Builder.withLength(1.3f)
			.addAnimation("body", turn(true, key(0f, 8f, 0f, 0f), key(0.3f, 30f, 0f, 0f), key(0.6f, 62f, 0f, 0f), key(0.85f, 50f, 0f, 0f), key(1.3f, 0f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {0.3f, 0f, -1.608f, -6f}, new float[] {0.6f, 0f, -6.366f, -10.595f}, new float[] {0.85f, 0f, -4.287f, -9.193f}, new float[] {1.3f, 0f, 0f, 0f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {0.3f, 0f, -1.608f, -6f}, new float[] {0.6f, 0f, -6.366f, -10.595f}, new float[] {0.85f, 0f, -4.287f, -9.193f}, new float[] {1.3f, 0f, 0f, 0f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {0.3f, 0f, -1.608f, -6f}, new float[] {0.6f, 0f, -6.366f, -10.595f}, new float[] {0.85f, 0f, -4.287f, -9.193f}, new float[] {1.3f, 0f, 0f, 0f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {0.3f, 0f, -1.608f, -6f}, new float[] {0.6f, 0f, -6.366f, -10.595f}, new float[] {0.85f, 0f, -4.287f, -9.193f}, new float[] {1.3f, 0f, 0f, 0f}))
			.addAnimation("right_arm", turn(true, key(0f, -84f, -10f, 0f), key(0.3f, -110f, -40f, 0f), key(0.6f, -56f, -50f, 0f), key(0.9f, -40f, -30f, 0f), key(1.3f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -76f, 10f, 0f), key(0.3f, -96f, 46f, 0f), key(0.6f, -48f, 50f, 0f), key(0.9f, -36f, 20f, 0f), key(1.3f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_CADE = AnimationDefinition.Builder.withLength(2f)
			.addAnimation("right_arm", turn(true, key(0f, -70f, 0f, 0f), key(0.2f, -60f, 0f, 60f), key(0.3f, -4f, 0f, 66f), key(1.2f, -4f, 0f, 60f), key(1.6f, -50f, 0f, 20f), key(2f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -70f, 0f, 0f), key(0.2f, -60f, 0f, -60f), key(0.3f, -4f, 0f, -66f), key(1.2f, -4f, 0f, -60f), key(1.6f, -50f, 0f, -20f), key(2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.2f, 34f, 0f, 0f), key(1.2f, 30f, 0f, 0f), key(2f, 0f, 0f, 0f)))
			.addAnimation("right_leg", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, -46f, 0f, 0f), key(1.1f, -40f, 0f, 0f), key(2f, 0f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, -34f, 0f, 0f), key(1.1f, -30f, 0f, 0f), key(2f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_VOGA = AnimationDefinition.Builder.withLength(2.1f)
			.addAnimation("body", turn(true, key(0f, 24f, 0f, 0f), key(0.25f, 26f, 0f, 0f), key(0.95f, -12f, 0f, 0f), key(1.4f, 4f, 0f, 0f), key(2.1f, 0f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -1.037f, -4.881f}, new float[] {0.25f, 0f, -1.214f, -5.26f}, new float[] {0.95f, 0f, -0.262f, 2.495f}, new float[] {1.4f, 0f, -0.029f, -0.837f}, new float[] {2.1f, 0f, 0f, 0f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -1.037f, -4.881f}, new float[] {0.25f, 0f, -1.214f, -5.26f}, new float[] {0.95f, 0f, -0.262f, 2.495f}, new float[] {1.4f, 0f, -0.029f, -0.837f}, new float[] {2.1f, 0f, 0f, 0f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -1.037f, -4.881f}, new float[] {0.25f, 0f, -1.214f, -5.26f}, new float[] {0.95f, 0f, -0.262f, 2.495f}, new float[] {1.4f, 0f, -0.029f, -0.837f}, new float[] {2.1f, 0f, 0f, 0f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -1.037f, -4.881f}, new float[] {0.25f, 0f, -1.214f, -5.26f}, new float[] {0.95f, 0f, -0.262f, 2.495f}, new float[] {1.4f, 0f, -0.029f, -0.837f}, new float[] {2.1f, 0f, 0f, 0f}))
			.addAnimation("right_arm", turn(true, key(0f, -92f, -8f, 0f), key(0.25f, -94f, -8f, 0f), key(0.95f, -46f, -16f, 0f), key(1.5f, -66f, -8f, 0f), key(2.1f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -92f, 8f, 0f), key(0.25f, -94f, 8f, 0f), key(0.95f, -46f, 16f, 0f), key(1.5f, -66f, 8f, 0f), key(2.1f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 8f, 0f, 0f), key(0.95f, -10f, 0f, 0f), key(2.1f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_SALUTO_TATAMI = AnimationDefinition.Builder.withLength(1.8f)
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 32f, 0f, 0f), key(1.1f, 32f, 0f, 0f), key(1.8f, 0f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.5f, 0f, -1.823f, -6.359f}, new float[] {1.1f, 0f, -1.823f, -6.359f}, new float[] {1.8f, 0f, 0f, 0f}))
			.addAnimation("head", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.5f, 0f, -1.823f, -6.359f}, new float[] {1.1f, 0f, -1.823f, -6.359f}, new float[] {1.8f, 0f, 0f, 0f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.5f, 0f, -1.823f, -6.359f}, new float[] {1.1f, 0f, -1.823f, -6.359f}, new float[] {1.8f, 0f, 0f, 0f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.5f, 0f, -1.823f, -6.359f}, new float[] {1.1f, 0f, -1.823f, -6.359f}, new float[] {1.8f, 0f, 0f, 0f}))
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, -26f, -4f, 0f), key(1.1f, -26f, -4f, 0f), key(1.8f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, -26f, 4f, 0f), key(1.1f, -26f, 4f, 0f), key(1.8f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_LANCIA_BOCCIA = AnimationDefinition.Builder.withLength(1.1f)
			.addAnimation("body", turn(true, key(0f, 8f, 0f, 0f), key(0.3f, 26f, 0f, 0f), key(0.45f, 22f, 0f, 0f), key(0.7f, 12f, 0f, 0f), key(1.1f, 0f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {0.3f, 0f, -1.214f, -5.26f}, new float[] {0.45f, 0f, -0.874f, -4.495f}, new float[] {0.7f, 0f, -0.262f, -2.495f}, new float[] {1.1f, 0f, 0f, 0f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {0.3f, 0f, -1.214f, -5.26f}, new float[] {0.45f, 0f, -0.874f, -4.495f}, new float[] {0.7f, 0f, -0.262f, -2.495f}, new float[] {1.1f, 0f, 0f, 0f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {0.3f, 0f, -1.214f, -5.26f}, new float[] {0.45f, 0f, -0.874f, -4.495f}, new float[] {0.7f, 0f, -0.262f, -2.495f}, new float[] {1.1f, 0f, 0f, 0f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.117f, -1.67f}, new float[] {0.3f, 0f, -1.214f, -5.26f}, new float[] {0.45f, 0f, -0.874f, -4.495f}, new float[] {0.7f, 0f, -0.262f, -2.495f}, new float[] {1.1f, 0f, 0f, 0f}))
			.addAnimation("right_arm", turn(true, key(0f, -30f, 0f, 0f), key(0.26f, 48f, 0f, 4f), key(0.45f, -50f, 0f, 0f), key(0.62f, -98f, -4f, 0f), key(1.1f, 0f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, -24f, 0f, -24f), key(1.1f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, -8f, 0f, 0f), key(0.6f, -14f, 0f, 0f), key(1.1f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_MISURA = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("body", turn(true, key(0f, 54f, 0f, 0f), key(1.5f, 57f, 0f, 0f), key(3f, 54f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -4.947f, -9.708f}, new float[] {1.5f, 0f, -5.464f, -10.064f}, new float[] {3f, 0f, -4.947f, -9.708f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -4.947f, -9.708f}, new float[] {1.5f, 0f, -5.464f, -10.064f}, new float[] {3f, 0f, -4.947f, -9.708f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -4.947f, -9.708f}, new float[] {1.5f, 0f, -5.464f, -10.064f}, new float[] {3f, 0f, -4.947f, -9.708f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -4.947f, -9.708f}, new float[] {1.5f, 0f, -5.464f, -10.064f}, new float[] {3f, 0f, -4.947f, -9.708f}))
			.addAnimation("right_arm", turn(true, key(0f, -62f, 16f, 0f), key(1.5f, -60f, 20f, 0f), key(3f, -62f, 16f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -62f, -16f, 0f), key(1.5f, -60f, -20f, 0f), key(3f, -62f, -16f, 0f)))
			.addAnimation("head", turn(true, key(0f, 20f, -8f, 0f), key(1.5f, 20f, 8f, 0f), key(3f, 20f, -8f, 0f))).build();
	public static final AnimationDefinition GESTO_PESCA = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -60f, -14f, 0f), key(2.5f, -63f, -14f, 0f), key(5f, -60f, -14f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -48f, 30f, 0f), key(2.5f, -50f, 30f, 0f), key(5f, -48f, 30f, 0f)))
			.addAnimation("head", turn(true, key(0f, 8f, 0f, 0f), key(2f, 10f, -5f, 0f), key(3.5f, 6f, 6f, 0f), key(5f, 8f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_TIRA_RETE = AnimationDefinition.Builder.withLength(1.8f).looping()
			.addAnimation("body", turn(true, key(0f, 30f, 0f, 0f), key(0.5f, 12f, 0f, 0f), key(0.9f, -4f, 0f, 0f), key(1.3f, 14f, 0f, 0f), key(1.8f, 30f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -1.608f, -6f}, new float[] {0.5f, 0f, -0.262f, -2.495f}, new float[] {0.9f, 0f, -0.029f, 0.837f}, new float[] {1.3f, 0f, -0.356f, -2.903f}, new float[] {1.8f, 0f, -1.608f, -6f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -1.608f, -6f}, new float[] {0.5f, 0f, -0.262f, -2.495f}, new float[] {0.9f, 0f, -0.029f, 0.837f}, new float[] {1.3f, 0f, -0.356f, -2.903f}, new float[] {1.8f, 0f, -1.608f, -6f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -1.608f, -6f}, new float[] {0.5f, 0f, -0.262f, -2.495f}, new float[] {0.9f, 0f, -0.029f, 0.837f}, new float[] {1.3f, 0f, -0.356f, -2.903f}, new float[] {1.8f, 0f, -1.608f, -6f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -1.608f, -6f}, new float[] {0.5f, 0f, -0.262f, -2.495f}, new float[] {0.9f, 0f, -0.029f, 0.837f}, new float[] {1.3f, 0f, -0.356f, -2.903f}, new float[] {1.8f, 0f, -1.608f, -6f}))
			.addAnimation("right_arm", turn(true, key(0f, -92f, -8f, 0f), key(0.6f, -60f, -8f, 0f), key(0.9f, -48f, -8f, 0f), key(1.8f, -92f, -8f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -86f, 8f, 0f), key(0.6f, -56f, 8f, 0f), key(0.9f, -44f, 8f, 0f), key(1.8f, -86f, 8f, 0f)))
			.addAnimation("head", turn(true, key(0f, 10f, 0f, 0f), key(0.9f, -14f, 0f, 0f), key(1.8f, 10f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_EROGA = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -44f, 10f, 0f), key(1.5f, -46f, 10f, 0f), key(3f, -44f, 10f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -6f, 0f, -4f)))
			.addAnimation("head", turn(true, key(0f, -4f, 34f, 0f), key(1.6f, -4f, 34f, 0f), key(2.1f, 14f, 8f, 0f), key(3f, -4f, 34f, 0f))).build();
	public static final AnimationDefinition GESTO_PULISCE_VETRO = AnimationDefinition.Builder.withLength(1.2f).looping()
			.addAnimation("body", turn(false, key(0f, 12f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.262f, -2.495f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.262f, -2.495f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.262f, -2.495f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.262f, -2.495f}))
			.addAnimation("right_arm", turn(true, key(0f, -104f, 34f, 0f), key(0.6f, -100f, -34f, 0f), key(1.2f, -104f, 34f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -52f, 10f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, -10f, 0f), key(0.6f, 0f, 10f, 0f), key(1.2f, 0f, -10f, 0f))).build();
	public static final AnimationDefinition GESTO_CONTA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("body", turn(false, key(0f, 12f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.262f, -2.495f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -0.262f, -2.495f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -0.262f, -2.495f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -0.262f, -2.495f}))
			.addAnimation("right_arm", turn(false, key(0f, -126f, -46f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -126f, 46f, 0f)))
			.addAnimation("head", turn(true, key(0f, 20f, 0f, 0f), key(0.5f, 16f, 0f, 0f), key(1f, 20f, 0f, 0f), key(1.5f, 16f, 0f, 0f), key(2f, 20f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_BALLA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -54f, 0f, 20f), key(0.4f, -80f, -10f, 12f), key(0.8f, -54f, 0f, 26f), key(1.2f, -30f, -6f, 12f), key(1.6f, -54f, 0f, 20f)))
			.addAnimation("left_arm", turn(true, key(0f, -54f, 0f, -20f), key(0.4f, -30f, 6f, -12f), key(0.8f, -54f, 0f, -26f), key(1.2f, -80f, 10f, -12f), key(1.6f, -54f, 0f, -20f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 4f), key(0.4f, 0f, -8f, 0f), key(0.8f, 0f, 0f, -4f), key(1.2f, 0f, 8f, 0f), key(1.6f, 0f, 0f, 4f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, -5f), key(0.4f, -4f, 0f, 0f), key(0.8f, 0f, 0f, 5f), key(1.2f, -4f, 0f, 0f), key(1.6f, 0f, 0f, -5f)))
			.addAnimation("right_leg", turn(true, key(0f, -12f, 0f, 0f), key(0.4f, 0f, 0f, 0f), key(0.8f, 8f, 0f, 0f), key(1.6f, -12f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, 8f, 0f, 0f), key(0.4f, 0f, 0f, 0f), key(0.8f, -12f, 0f, 0f), key(1.6f, 8f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_CANTA = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -112f, -34f, 0f), key(1.5f, -116f, -34f, 0f), key(3f, -112f, -34f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -20f, 0f, -20f), key(0.8f, -62f, 0f, -40f), key(1.6f, -40f, 0f, -22f), key(2.4f, -80f, 0f, -30f), key(3f, -20f, 0f, -20f)))
			.addAnimation("head", turn(true, key(0f, -8f, 0f, 0f), key(1f, -14f, -6f, 0f), key(2f, -10f, 6f, 0f), key(3f, -8f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_CHITARRA = AnimationDefinition.Builder.withLength(1.2f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -44f, -38f, 0f), key(0.2f, -52f, -30f, 0f), key(0.4f, -44f, -38f, 0f), key(0.6f, -52f, -30f, 0f), key(0.8f, -44f, -38f, 0f), key(1f, -52f, -30f, 0f), key(1.2f, -44f, -38f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -62f, -14f, -10f), key(0.6f, -66f, -20f, -10f), key(1.2f, -62f, -14f, -10f)))
			.addAnimation("head", turn(true, key(0f, 12f, -14f, 0f), key(0.6f, 8f, -8f, 0f), key(1.2f, 12f, -14f, 0f))).build();
	public static final AnimationDefinition GESTO_ACCAREZZA = AnimationDefinition.Builder.withLength(1.8f).looping()
			.addAnimation("body", turn(true, key(0f, 46f, 0f, 0f), key(0.9f, 50f, 0f, 0f), key(1.8f, 46f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -3.664f, -8.632f}, new float[] {0.9f, 0f, -4.287f, -9.193f}, new float[] {1.8f, 0f, -3.664f, -8.632f}))
			.addAnimation("head", shift(new float[] {0f, 0f, -3.664f, -8.632f}, new float[] {0.9f, 0f, -4.287f, -9.193f}, new float[] {1.8f, 0f, -3.664f, -8.632f}))
			.addAnimation("right_arm", shift(new float[] {0f, 0f, -3.664f, -8.632f}, new float[] {0.9f, 0f, -4.287f, -9.193f}, new float[] {1.8f, 0f, -3.664f, -8.632f}))
			.addAnimation("left_arm", shift(new float[] {0f, 0f, -3.664f, -8.632f}, new float[] {0.9f, 0f, -4.287f, -9.193f}, new float[] {1.8f, 0f, -3.664f, -8.632f}))
			.addAnimation("right_arm", turn(true, key(0f, -66f, 0f, 0f), key(0.6f, -46f, -10f, 0f), key(1.2f, -60f, -18f, 0f), key(1.8f, -66f, 0f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -24f, 10f, 0f)))
			.addAnimation("head", turn(true, key(0f, 6f, 0f, 0f), key(0.9f, 10f, -6f, 0f), key(1.8f, 6f, 0f, 0f))).build();
	public static final AnimationDefinition GESTO_ALZA_LA_MANO = AnimationDefinition.Builder.withLength(2.2f)
			.addAnimation("right_arm", turn(true, key(0f, 0f, 0f, 0f), key(0.35f, -172f, 0f, 6f), key(0.9f, -168f, 0f, 10f), key(1.4f, -174f, 0f, 4f), key(2.2f, 0f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -6f, 0f, 0f), key(1.6f, -6f, 0f, 0f), key(2.2f, 0f, 0f, 0f))).build();

	/** The clip of a gesture. */
	public static AnimationDefinition of(Gesto gesture) {
		return switch (gesture) {
			case SALUTA -> GESTO_SALUTA;
			case SALUTA_COPPOLA -> GESTO_SALUTA_COPPOLA;
			case STRETTA_DI_MANO -> GESTO_STRETTA_DI_MANO;
			case NZU -> GESTO_NZU;
			case MANO_A_CARCIOFO -> GESTO_MANO_A_CARCIOFO;
			case CHIACCHIERA -> GESTO_CHIACCHIERA;
			case MANI_DIETRO -> GESTO_MANI_DIETRO;
			case BRACCIA_CONSERTE -> GESTO_BRACCIA_CONSERTE;
			case RIDE -> GESTO_RIDE;
			case APPLAUDE -> GESTO_APPLAUDE;
			case INDICA -> GESTO_INDICA;
			case GINOCCHIA -> GESTO_GINOCCHIA;
			case ABBANNIA -> GESTO_ABBANNIA;
			case MOSTRA -> GESTO_MOSTRA;
			case QUANTO_ERA_GRANDE -> GESTO_QUANTO_ERA_GRANDE;
			case RAMMENDA -> GESTO_RAMMENDA;
			case SPALA -> GESTO_SPALA;
			case IN_SPALLA -> GESTO_IN_SPALLA;
			case BATTE_FILTRO -> GESTO_BATTE_FILTRO;
			case SERVE -> GESTO_SERVE;
			case ASCIUGA -> GESTO_ASCIUGA;
			case PORGE -> GESTO_PORGE;
			case TIMBRA -> GESTO_TIMBRA;
			case SCRIVE -> GESTO_SCRIVE;
			case BATTE_A_MACCHINA -> GESTO_BATTE_A_MACCHINA;
			case LEGGE -> GESTO_LEGGE;
			case SVENTOLA -> GESTO_SVENTOLA;
			case TELEFONO -> GESTO_TELEFONO;
			case GUARDA_OROLOGIO -> GESTO_GUARDA_OROLOGIO;
			case FOTOGRAFA -> GESTO_FOTOGRAFA;
			case GIOCA_CARTA -> GESTO_GIOCA_CARTA;
			case TIENE_CARTE -> GESTO_TIENE_CARTE;
			case ALT -> GESTO_ALT;
			case AVANTI -> GESTO_AVANTI;
			case FISCHIA -> GESTO_FISCHIA;
			case TAMBURELLA -> GESTO_TAMBURELLA;
			case LEVA_OCCHIALI -> GESTO_LEVA_OCCHIALI;
			case TROMBA -> GESTO_TROMBA;
			case CLARINETTO -> GESTO_CLARINETTO;
			case GRANCASSA -> GESTO_GRANCASSA;
			case TIRA_CORDA -> GESTO_TIRA_CORDA;
			case PIZZICA_GUANCIA -> GESTO_PIZZICA_GUANCIA;
			case DIPINGE -> GESTO_DIPINGE;
			case PORTA -> GESTO_PORTA;
			case REGGE -> GESTO_REGGE;
			case INCHINO -> GESTO_INCHINO;
			case SOFFIA -> GESTO_SOFFIA;
			case BAULE -> GESTO_BAULE;
			case AGGIUDICATO -> GESTO_AGGIUDICATO;
			case SILENZIO -> GESTO_SILENZIO;
			case STECCA -> GESTO_STECCA;
			case INCOCCIA -> GESTO_INCOCCIA;
			case ASTA_DESTRA -> GESTO_ASTA_DESTRA;
			case ASTA_SINISTRA -> GESTO_ASTA_SINISTRA;
			case CIACCULA -> GESTO_CIACCULA;
			case CERO -> GESTO_CERO;
			case STENDARDO -> GESTO_STENDARDO;
			case TAMBURO -> GESTO_TAMBURO;
			case MANGIA -> GESTO_MANGIA;
			case BEVE -> GESTO_BEVE;
			case BRINDA -> GESTO_BRINDA;
			case SOCCORRE -> GESTO_SOCCORRE;
			case SPINGE -> GESTO_SPINGE;
			case SALUTO_MILITARE -> GESTO_SALUTO_MILITARE;
			case SULL_ATTENTI -> GESTO_SULL_ATTENTI;
			case GINNASTICA -> GESTO_GINNASTICA;
			case TROMBONE -> GESTO_TROMBONE;
			case FLICORNO -> GESTO_FLICORNO;
			case MIRA -> GESTO_MIRA;
			case AGITA -> GESTO_AGITA;
			case LAVORA_AL_BANCO -> GESTO_LAVORA_AL_BANCO;
			case CERCHIO_LUCE -> GESTO_CERCHIO_LUCE;
			case SPAZZA -> GESTO_SPAZZA;
			case ABBRACCIA -> GESTO_ABBRACCIA;
			case PALLEGGIA -> GESTO_PALLEGGIA;
			case TIRA_A_CANESTRO -> GESTO_TIRA_A_CANESTRO;
			case DIFENDE -> GESTO_DIFENDE;
			case SALTA_A_MURO -> GESTO_SALTA_A_MURO;
			case BAGHER -> GESTO_BAGHER;
			case PALLEGGIO_ALTO -> GESTO_PALLEGGIO_ALTO;
			case SCHIACCIATA -> GESTO_SCHIACCIATA;
			case BATTUTA -> GESTO_BATTUTA;
			case DRITTO -> GESTO_DRITTO;
			case ROVESCIO -> GESTO_ROVESCIO;
			case VOLEE -> GESTO_VOLEE;
			case SMASH -> GESTO_SMASH;
			case CALCIA -> GESTO_CALCIA;
			case PARA -> GESTO_PARA;
			case PRESA -> GESTO_PRESA;
			case PROIETTA -> GESTO_PROIETTA;
			case CADE -> GESTO_CADE;
			case VOGA -> GESTO_VOGA;
			case SALUTO_TATAMI -> GESTO_SALUTO_TATAMI;
			case LANCIA_BOCCIA -> GESTO_LANCIA_BOCCIA;
			case MISURA -> GESTO_MISURA;
			case PESCA -> GESTO_PESCA;
			case TIRA_RETE -> GESTO_TIRA_RETE;
			case EROGA -> GESTO_EROGA;
			case PULISCE_VETRO -> GESTO_PULISCE_VETRO;
			case CONTA -> GESTO_CONTA;
			case BALLA -> GESTO_BALLA;
			case CANTA -> GESTO_CANTA;
			case CHITARRA -> GESTO_CHITARRA;
			case ACCAREZZA -> GESTO_ACCAREZZA;
			case ALZA_LA_MANO -> GESTO_ALZA_LA_MANO;
		};
	}
}
