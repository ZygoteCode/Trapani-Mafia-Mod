package it.trapanimafia.silvestro.client;

import it.trapanimafia.silvestro.SilvestroFeature;
import net.fabricmc.fabric.api.client.particle.v1.FabricSpriteSet;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ParticleStatus;

import java.util.function.Consumer;

/**
 * What flies about on the last night of the year (phase 31 [CB-10, CB-41]): sparks that fall and leave a trail, glows that last an instant, smoke that goes with the wind, little pieces of paper. Never more than a screen can bear: each kind
 * is counted, and when there are too many the new ones are not made.
 */
final class Volanti {
	/** So many alive at most: as the game comes, and with few effects. */
	static final int MOLTE = 6_000, POCHE = 1_200;
	/** Half the side of what one sees as some points of a screen, at a distance of one block: the light is only the middle of the picture. */
	private static final double PUNTO = 0.004;
	private static SpriteSet scintille, bagliori, fumi, coriandoli;
	private static int vive;

	private Volanti() {
	}

	static void register() {
		sprites(SilvestroFeature.SCINTILLA, s -> scintille = s);
		sprites(SilvestroFeature.BAGLIORE, s -> bagliori = s);
		sprites(SilvestroFeature.FUMO, s -> fumi = s);
		sprites(SilvestroFeature.CORIANDOLO, s -> coriandoli = s);
	}

	/** The pictures of a kind; whoever asks for one by its name, with a command, has a plain one. */
	private static void sprites(SimpleParticleType type, Consumer<FabricSpriteSet> keep) {
		ParticleProviderRegistry.getInstance().register(type, set -> {
			keep.accept(set);
			return (options, level, x, y, z, dx, dy, dz, random) -> new Scintilla(level, x, y, z, dx, dy, dz, 0xFFFFFF, set);
		});
	}

	/** How many are made of those that are asked for: less with the option of the game for fewer particles. */
	static double parte() {
		ParticleStatus how = Minecraft.getInstance().options.particles().get();
		return how == ParticleStatus.ALL ? 1 : how == ParticleStatus.DECREASED ? 0.5 : 0.2;
	}

	private static boolean posto(boolean few) {
		return scintille != null && Minecraft.getInstance().level != null && vive < (few ? POCHE : MOLTE);
	}

	static void vuota() {
		vive = 0;
	}

	/** A spark; null when there are too many already. */
	static Scintilla scintilla(double x, double y, double z, double dx, double dy, double dz, int rgb) {
		if (!posto(Fuochi.poche())) {
			return null;
		}
		Scintilla s = new Scintilla(Minecraft.getInstance().level, x, y, z, dx, dy, dz, rgb, scintille);
		Minecraft.getInstance().particleEngine.add(s);
		return s;
	}

	/** A light that is there for an instant. */
	static void bagliore(double x, double y, double z, int rgb, float size, int ticks, float strong) {
		if (posto(false)) {
			Minecraft.getInstance().particleEngine.add(new Bagliore(Minecraft.getInstance().level, x, y, z, rgb, size, ticks, strong, bagliori));
		}
	}

	/** A puff of smoke that goes with the wind and thins. */
	static void fumo(double x, double y, double z, double dx, double dy, double dz, int rgb, float size, int ticks) {
		if (posto(Fuochi.poche())) {
			Minecraft.getInstance().particleEngine.add(new Sbuffo(Minecraft.getInstance().level, x, y, z, dx, dy, dz, rgb, size, ticks, fumi));
		}
	}

	static void coriandolo(double x, double y, double z, double dx, double dy, double dz, int rgb) {
		if (posto(Fuochi.poche())) {
			Minecraft.getInstance().particleEngine.add(new Carta(Minecraft.getInstance().level, x, y, z, dx, dy, dz, rgb, coriandoli));
		}
	}

	/** Something small that burns: it falls, slows down in the air, turns to another colour, leaves others behind it, or winks. */
	static final class Scintilla extends SimpleAnimatedParticle {
		private boolean scia, occhio, contata = true;
		/** How large it must be at least to be seen from where one looks: a spark a quarter of a kilometre away is a point of light, not nothing. */
		private float visibile;

		Scintilla(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, int rgb, SpriteSet sprites) {
			super(level, x, y, z, sprites, 0.1f);
			vive++;
			xd = dx;
			yd = dy;
			zd = dz;
			quadSize *= 0.75f;
			lifetime = 24 + random.nextInt(12);
			hasPhysics = false;
			setColor(rgb);
			setSpriteFromAge(sprites);
		}

		/** For how long, how heavy, how much the air holds it back. */
		Scintilla vita(int ticks, float weight, float air) {
			lifetime = Math.max(2, ticks);
			gravity = weight;
			friction = air;
			return this;
		}

		Scintilla grande(float times) {
			quadSize *= times;
			return this;
		}

		Scintilla sfuma(int rgb) {
			setFadeColor(rgb);
			return this;
		}

		Scintilla scia() {
			scia = true;
			return this;
		}

		Scintilla occhio() {
			occhio = true;
			return this;
		}

		/** One that stops where the ground is. */
		Scintilla cade() {
			hasPhysics = true;
			return this;
		}

		@Override
		public void tick() {
			super.tick();
			if (scia && age < lifetime / 2 && age % 2 == 0) {
				Scintilla after = scintilla(x, y, z, 0, 0, 0, 0xFFFFFF);
				if (after != null) {
					after.vita(lifetime / 3, 0.05f, 0.9f).grande(0.8f);
					after.rCol = rCol;
					after.gCol = gCol;
					after.bCol = bCol;
				}
			}
		}

		@Override
		public float getQuadSize(float partial) {
			return Math.max(super.getQuadSize(partial), visibile);
		}

		@Override
		public void extract(QuadParticleRenderState out, Camera camera, float partial) {
			visibile = (float) (camera.position().distanceTo(new net.minecraft.world.phys.Vec3(x, y, z)) * PUNTO);
			if (!occhio || age < lifetime / 3 || (age + lifetime) / 3 % 2 == 0) {
				super.extract(out, camera, partial);
			}
		}

		@Override
		public void remove() {
			super.remove();
			if (contata) {
				contata = false;
				vive--;
			}
		}
	}

	/** A round light on the eye, gone at once. */
	static final class Bagliore extends SingleQuadParticle {
		private final float most, strong;

		Bagliore(ClientLevel level, double x, double y, double z, int rgb, float size, int ticks, float strong, SpriteSet sprites) {
			super(level, x, y, z, sprites.first());
			most = size;
			this.strong = strong;
			lifetime = Math.max(1, ticks);
			hasPhysics = false;
			gravity = 0;
			setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
			setAlpha(strong);
		}

		@Override
		public float getQuadSize(float partial) {
			float q = (age + partial) / lifetime;
			return most * (0.55f + 0.45f * Math.min(1, q * 3));
		}

		@Override
		public void tick() {
			super.tick();
			setAlpha(strong * Math.max(0, 1 - (float) age / lifetime));
		}

		@Override
		protected Layer getLayer() {
			return Layer.TRANSLUCENT;
		}

		@Override
		public int getLightCoords(float partial) {
			return 0xF000F0;
		}
	}

	/** Smoke: it opens, it thins, and the wind takes it. */
	static final class Sbuffo extends SingleQuadParticle {
		private final SpriteSet sprites;
		private final float most;
		private boolean contato = true;

		Sbuffo(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, int rgb, float size, int ticks, SpriteSet sprites) {
			super(level, x, y, z, sprites.first());
			vive++;
			this.sprites = sprites;
			most = size;
			xd = dx;
			yd = dy;
			zd = dz;
			lifetime = Math.max(6, ticks);
			gravity = 0;
			friction = 0.985f;
			hasPhysics = false;
			roll = oRoll = random.nextFloat() * 6.28f;
			float tone = 0.88f + random.nextFloat() * 0.12f;
			setColor((rgb >> 16 & 255) / 255f * tone, (rgb >> 8 & 255) / 255f * tone, (rgb & 255) / 255f * tone);
			setAlpha(0.7f);
		}

		@Override
		public float getQuadSize(float partial) {
			float q = (age + partial) / lifetime;
			return most * (0.35f + 0.65f * (float) Math.sqrt(q));
		}

		@Override
		public void tick() {
			super.tick();
			setSpriteFromAge(sprites);
			float q = (float) age / lifetime;
			setAlpha(0.7f * Math.min(1, q * 8) * (1 - q * q));
		}

		@Override
		protected Layer getLayer() {
			return Layer.TRANSLUCENT;
		}

		@Override
		public void remove() {
			super.remove();
			if (contato) {
				contato = false;
				vive--;
			}
		}
	}

	/** A little piece of paper: up at once, down in its own time, and there it lies. */
	static final class Carta extends SingleQuadParticle {
		private final float spin;
		private boolean contata = true;

		Carta(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, int rgb, SpriteSet sprites) {
			super(level, x, y, z, sprites.get(level.getRandom()));
			vive++;
			xd = dx;
			yd = dy;
			zd = dz;
			quadSize = 0.07f + random.nextFloat() * 0.03f;
			lifetime = 90 + random.nextInt(110);
			gravity = 0.16f;
			friction = 0.88f;
			hasPhysics = true;
			spin = (random.nextFloat() - 0.5f) * 0.7f;
			roll = oRoll = random.nextFloat() * 6.28f;
			setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
		}

		@Override
		public void tick() {
			super.tick();
			oRoll = roll;
			if (!onGround) {
				roll += spin;
				xd += Math.sin(age * 0.4 + spin * 9) * 0.0035;
				zd += Math.cos(age * 0.35 + spin * 7) * 0.0035;
			}
			if (age > lifetime - 20) {
				setAlpha((lifetime - age) / 20f);
			}
		}

		@Override
		protected Layer getLayer() {
			return Layer.TRANSLUCENT;
		}

		@Override
		public void remove() {
			super.remove();
			if (contata) {
				contata = false;
				vive--;
			}
		}
	}
}
