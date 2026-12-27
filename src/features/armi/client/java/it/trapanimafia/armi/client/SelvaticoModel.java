package it.trapanimafia.armi.client;

import it.trapanimafia.armi.SelvaticoEntity.Atto;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * How the animals of the country move (phase 29 [AR-23]): the bones are those of tools/gen_selvatici.py, what they do is worked out here, passing gently from one thing to the next. A bird beats its wings as fast as its size asks for, tucks its legs, folds
 * the wings when it is down; what has fur trots, or hops, sits up to look, sleeps on nobody's screen.
 */
final class SelvaticoModel extends EntityModel<SelvaticoStato> {
	private final ModelPart body, head, tail;
	/** Of a bird. */
	private ModelPart folded, rightWing, rightTip, leftWing, leftTip, rightLeg, leftLeg;
	/** Of the others. */
	private ModelPart fr, fl, br, bl, rightEar, leftEar;
	/** How high its middle is, in pixels; how fast it beats its wings and how much; how it runs. */
	private final float alto, battito, ampio;
	private final boolean salta, sfarfalla, cane;
	private final float falcata;

	SelvaticoModel(ModelPart root, String id, boolean bird) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		tail = body.getChild("tail");
		alto = 24 - body.getInitialPose().y();
		if (bird) {
			folded = body.getChild("folded");
			rightWing = body.getChild("right_wing");
			rightTip = rightWing.getChild("right_tip");
			leftWing = body.getChild("left_wing");
			leftTip = leftWing.getChild("left_tip");
			rightLeg = body.getChild("right_leg");
			leftLeg = body.getChild("left_leg");
		} else {
			fr = body.getChild("fr");
			fl = body.getChild("fl");
			br = body.getChild("br");
			bl = body.getChild("bl");
			rightEar = head.getChild("ear_right");
			leftEar = head.getChild("ear_left");
		}
		battito = switch (id) {
			case "poiana" -> 0.62f;
			case "barbagianni" -> 0.8f;
			case "gheppio", "pellegrino" -> 1.25f;
			case "colombaccio", "gazza" -> 1.45f;
			case "upupa" -> 1.1f;
			case "quaglia", "coturnice" -> 2.3f;
			default -> 1.9f;
		};
		ampio = id.equals("poiana") ? 0.6f : id.equals("quaglia") || id.equals("coturnice") ? 0.75f : 0.95f;
		sfarfalla = id.equals("cardellino") || id.equals("pettirosso") || id.equals("merlo") || id.equals("tordo");
		salta = id.equals("coniglio") || id.equals("lepre_italica");
		cane = id.equals("cirneco") || id.equals("pastore");
		falcata = switch (id) {
			case "lepre_italica" -> 2.1f;
			case "coniglio" -> 1.35f;
			case "volpe" -> 1.5f;
			case "cirneco", "pastore" -> 2.0f;
			case "cinghiale" -> 1.3f;
			case "istrice" -> 0.6f;
			default -> 0.24f;
		};
	}

	/** Where it looks now: one way for a while, then another, quickly. */
	private static float sguardo(float t, float every, int seed) {
		float k = t / every;
		int n = Mth.floor(k);
		float in = Math.clamp((k - n) * every / 4, 0f, 1f);
		return Mth.lerp(in * in * (3 - 2 * in), caso(n - 1 + seed), caso(n + seed));
	}

	private static float caso(int n) {
		float v = Mth.sin(n * 12.9898f) * 43758.547f;
		return 2 * (v - Mth.floor(v)) - 1;
	}

	@Override
	public void setupAnim(SelvaticoStato s) {
		super.setupAnim(s);
		if (folded != null) {
			boolean open = s.atto.aria() || s.atto == Atto.CADE;
			folded.visible = !open;
			rightWing.visible = leftWing.visible = open;
			uccello(s, s.prima, 1 - s.passaggio);
			uccello(s, s.atto, s.passaggio);
			if (!open && s.andatura > 0.02f) { // small hops, or steps
				float a = s.passi * 14;
				body.y -= s.andatura * Math.abs(Mth.sin(a)) * alto * 0.12f;
				rightLeg.xRot += s.andatura * 0.6f * Mth.sin(a);
				leftLeg.xRot -= s.andatura * 0.6f * Mth.sin(a);
				head.z += s.andatura * 0.12f * alto * Mth.sin(a * 2);
			}
		} else {
			boolean ball = s.atto == Atto.CHIUSO && s.id.equals("riccio");
			fr.visible = fl.visible = br.visible = bl.visible = head.visible = !ball;
			if (cane) {
				cane(s, s.prima, 1 - s.passaggio);
				cane(s, s.atto, s.passaggio);
			} else {
				peloso(s, s.prima, 1 - s.passaggio);
				peloso(s, s.atto, s.passaggio);
			}
			cammina(s);
		}
	}

	// ------------------------------------------------------------------ the birds

	private void ali(float raise, float tip, float w) {
		rightWing.zRot += raise * w;
		leftWing.zRot -= raise * w;
		rightTip.zRot += tip * w;
		leftTip.zRot -= tip * w;
	}

	private void gambe(float back, float w) {
		rightLeg.xRot += back * w;
		leftLeg.xRot += back * w;
	}

	private void uccello(SelvaticoStato s, Atto act, float w) {
		if (w <= 0) {
			return;
		}
		float t = s.tempo;
		int seed = s.id.hashCode() % 97;
		switch (act) {
			case FERMO -> {
				head.yRot += w * 0.8f * sguardo(t, 34, seed);
				head.xRot += w * 0.16f * sguardo(t + 13, 47, seed + 5);
				float flick = Math.max(0, Mth.sin(t * 0.11f) - 0.93f) * 6;
				tail.xRot += w * flick;
				body.y += w * 0.02f * alto * Mth.sin(t * 0.17f);
			}
			case MANGIA -> {
				float k = Mth.frac(t / 27), peck = k > 0.32f && k < 0.62f ? Mth.sin((k - 0.32f) / 0.3f * Mth.PI) * (0.8f + 0.2f * Mth.sin(t * 1.9f)) : 0;
				float lean = 0.32f + 0.34f * peck;
				body.xRot += w * lean;
				gambe(-lean, w);
				head.xRot += w * (0.35f + 0.55f * peck);
				tail.xRot -= w * 0.1f;
			}
			case ALLERTA, CHIUSO -> {
				body.xRot -= w * 0.3f;
				gambe(0.3f, w);
				head.xRot += w * 0.26f;
				head.y -= w * 0.11f * alto;
				head.yRot += w * 0.35f * sguardo(t, 18, seed);
			}
			case VOLA -> {
				boolean rest = sfarfalla && Mth.sin(t * 0.33f) > 0.45f; // the small ones shut their wings between one burst and the next
				float a = Mth.sin(t * battito) * ampio;
				ali(rest ? -1.1f : a + 0.12f, rest ? -0.9f : Mth.sin(t * battito - 0.95f) * ampio * 0.6f, w);
				body.xRot -= w * 0.1f;
				body.y -= w * 0.05f * alto * Mth.sin(t * battito + 1.2f);
				gambe(1.35f, w);
				head.xRot += w * 0.08f;
			}
			case PLANA -> {
				ali(0.14f + 0.03f * Mth.sin(t * 0.21f), 0.1f + 0.05f * Mth.sin(t * 0.37f), w);
				gambe(1.35f, w);
				head.xRot += w * 0.2f;
				head.yRot += w * 0.4f * sguardo(t, 40, seed);
			}
			case SOSPESO -> { // still over one spot, its head as if nailed to the air
				ali(0.34f + 0.32f * Mth.sin(t * 2.3f), 0.2f * Mth.sin(t * 2.3f - 0.9f), w);
				body.xRot -= w * 0.62f;
				tail.xRot -= w * (0.5f + 0.08f * Mth.sin(t * 0.5f));
				head.xRot += w * 0.95f;
				gambe(1.2f, w);
			}
			case CADE -> {
				ali(0.95f, 0.5f, w);
				body.xRot += w * 0.5f;
				gambe(0.9f, w);
			}
			case GIACE -> {
				body.zRot += w * 1.45f;
				body.y += w * alto * 0.62f;
				head.xRot += w * 0.35f;
				head.yRot += w * 0.3f;
				gambe(0.5f, w);
			}
			default -> {
			}
		}
	}

	// ------------------------------------------------------------------ the others

	private void orecchie(float back, float w) {
		rightEar.xRot += back * w;
		leftEar.xRot += back * w;
	}

	/** The dog [AR-25]: it wags, it follows a track with its nose on the ground, it stops with a paw in the air when it has found somebody, it sits. */
	private void cane(SelvaticoStato s, Atto act, float w) {
		if (w <= 0) {
			return;
		}
		float t = s.tempo;
		switch (act) {
			case MANGIA -> {
				head.xRot += w * (0.86f + 0.05f * Mth.sin(t * 1.7f));
				head.yRot += w * 0.34f * Mth.sin(t * 0.31f);
				body.xRot += w * 0.1f;
				tail.yRot += w * 0.55f * Mth.sin(t * 0.9f);
				orecchie(-0.12f, w);
			}
			case ALLERTA -> { // not a hair moves but the end of the tail
				head.xRot += w * 0.16f;
				head.z -= w * 0.05f * alto;
				fr.xRot -= w * 0.92f;
				fr.y -= w * 0.03f * alto;
				body.xRot += w * 0.05f;
				tail.xRot += w * 0.42f;
				tail.yRot += w * 0.03f * Mth.sin(t * 2.2f);
				orecchie(0.16f, w);
			}
			case CHIUSO -> {
				body.xRot -= w * 0.62f;
				body.y += w * 0.2f * alto;
				br.xRot += w * (0.62f - 1.25f);
				bl.xRot += w * (0.62f - 1.25f);
				fr.xRot += w * 0.6f;
				fl.xRot += w * 0.6f;
				head.xRot += w * 0.55f;
				head.yRot += w * 0.45f * sguardo(t, 40, 7);
				tail.xRot += w * 0.5f;
				tail.yRot += w * 0.4f * Mth.sin(t * 0.7f);
			}
			case CORRE -> {
				orecchie(-0.55f, w);
				head.xRot -= w * 0.1f;
				tail.xRot += w * 0.25f;
			}
			default -> {
				head.yRot += w * 0.5f * sguardo(t, 38, 3);
				rightEar.yRot += w * 0.25f * sguardo(t + 7, 23, 3);
				leftEar.yRot += w * 0.25f * sguardo(t + 19, 29, 3);
				tail.yRot += w * 0.6f * Mth.sin(t * 0.62f);
				body.y += w * 0.01f * alto * Mth.sin(t * 0.22f);
			}
		}
	}

	private void peloso(SelvaticoStato s, Atto act, float w) {
		if (w <= 0) {
			return;
		}
		float t = s.tempo;
		int seed = s.id.hashCode() % 89;
		boolean boar = s.id.equals("cinghiale");
		switch (act) {
			case FERMO -> {
				head.yRot += w * 0.5f * sguardo(t, 46, seed);
				rightEar.yRot += w * 0.35f * sguardo(t + 7, 23, seed);
				leftEar.yRot += w * 0.35f * sguardo(t + 19, 29, seed);
				tail.yRot += w * 0.3f * Mth.sin(t * 0.12f);
				body.y += w * 0.012f * alto * Mth.sin(t * 0.2f);
			}
			case MANGIA -> {
				head.xRot += w * ((boar ? 0.42f : 0.62f) + 0.09f * Mth.sin(t * (salta ? 1.3f : 0.5f)));
				head.z += boar ? w * 0.1f * alto * Mth.sin(t * 0.34f) : 0;
				tail.yRot += w * 0.5f * Mth.sin(t * 0.25f);
				orecchie(-0.1f, w);
			}
			case ALLERTA -> {
				if (salta) { // it sits up
					body.xRot -= w * 0.82f;
					body.y -= w * 0.16f * alto;
					head.xRot += w * 0.72f;
					fr.xRot += w * 0.9f;
					fl.xRot += w * 0.9f;
					br.xRot += w * 0.82f;
					bl.xRot += w * 0.82f;
				} else {
					head.xRot -= w * 0.22f;
				}
				head.yRot += w * 0.35f * sguardo(t, 24, seed);
				orecchie(0.12f, w);
			}
			case CORRE -> {
				orecchie(salta ? -1.05f : -0.45f, w);
				head.xRot -= w * 0.12f;
				tail.xRot += w * (s.id.equals("volpe") ? 0.35f : 0.1f);
			}
			case CHIUSO -> {
				if (s.id.equals("riccio")) {
					body.y += w * (alto * 0.36f + 0.04f * alto * Mth.sin(t * 0.8f));
				} else {
					head.xRot += w * 0.5f;
					tail.yRot += w * 0.5f * Mth.sin(t * 2.6f);
					body.xRot += w * 0.12f;
				}
			}
			case CADE, GIACE -> {
				body.zRot += w * 1.5f;
				body.y += w * alto * 0.6f;
				head.xRot += w * 0.2f;
				fr.xRot -= w * 0.35f;
				fl.xRot -= w * 0.2f;
				br.xRot += w * 0.3f;
				bl.xRot += w * 0.45f;
				orecchie(-0.6f, w);
			}
			default -> {
			}
		}
	}

	/** The legs, by the way it has gone. */
	private void cammina(SelvaticoStato s) {
		float w = s.andatura;
		if (w < 0.02f || s.atto == Atto.GIACE || s.atto == Atto.CADE) {
			return;
		}
		float a = s.passi / falcata * Mth.TWO_PI, one = Mth.sin(a);
		if (salta) {
			body.xRot += w * 0.34f * Mth.cos(a);
			body.y -= w * 0.42f * alto * Math.max(0, one);
			fr.xRot -= w * 1.0f * one;
			fl.xRot -= w * 1.0f * Mth.sin(a - 0.35f);
			br.xRot += w * 1.05f * Mth.sin(a + 0.25f);
			bl.xRot += w * 1.05f * Mth.sin(a + 0.25f);
			head.xRot -= w * 0.24f * Mth.cos(a);
			return;
		}
		boolean run = s.atto == Atto.CORRE;
		float much = run ? 0.95f : 0.55f;
		if (run && !s.id.equals("istrice") && !s.id.equals("riccio")) { // the fore ones together, then the hind ones
			fr.xRot -= w * much * one;
			fl.xRot -= w * much * Mth.sin(a - 0.5f);
			br.xRot += w * much * Mth.sin(a + 0.5f);
			bl.xRot += w * much * one;
			body.xRot += w * 0.13f * Mth.cos(a);
			body.y -= w * 0.08f * alto * Math.max(0, one);
		} else {
			fr.xRot -= w * much * one;
			bl.xRot -= w * much * one;
			fl.xRot += w * much * one;
			br.xRot += w * much * one;
			body.zRot += w * 0.05f * one;
		}
	}
}
