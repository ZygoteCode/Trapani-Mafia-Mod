package it.trapanimafia.silvestro.client;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.silvestro.Curva;
import it.trapanimafia.silvestro.Messaggi;
import it.trapanimafia.silvestro.SilvestroSuoni;
import it.trapanimafia.silvestro.Spettacolo;
import it.trapanimafia.silvestro.Spettacolo.Tiro;
import it.trapanimafia.world.client.EffettiClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The night itself on the screen (phase 31 [CB-10, CB-18, CB-41]): the rumble of a town that lets off all it has, the haze that stays in the lanes afterwards, and the show from the sea, that one sees from far away as small as it is from there,
 * and hears a moment later. Client only.
 */
final class Notte {
	/** As far as this things are drawn where they are; what is further is drawn on the same line of sight, nearer and smaller, because the game draws nothing beyond its horizon. */
	private static final double ORIZZONTE = 110;
	private static List<Tiro> tiri = List.of();
	private static int prossimo, passati;
	private static double sx, sy, sz;
	private static Rombo festa, rado;

	private Notte() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Messaggi.Spettacolo.TYPE, (m, context) -> {
			tiri = Spettacolo.di(m.seme());
			passati = m.gia();
			sx = m.x();
			sy = m.y();
			sz = m.z();
			prossimo = 0;
			while (prossimo < tiri.size() && tiri.get(prossimo).parte() < passati) {
				prossimo++;
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
			tiri = List.of();
			festa = rado = null;
		});
		ClientTickEvents.END_CLIENT_TICK.register(Notte::tick);
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || mc.isPaused() || !mc.level.dimension().identifier().getPath().equals("trapani")) {
			return;
		}
		spettacolo(mc);
		long clock = mc.level.getOverworldClockTime(), day = CityCalendar.day(clock);
		double h = SanSilvestro.daMezzanotte(day, CityCalendar.hour(clock));
		if (mc.level.getGameTime() % 10 == 3) {
			rombo(mc, h);
		}
		if (h > 0.04 && h < 1.6 && !Fuochi.poche()) {
			foschia(mc, day, h);
		}
	}

	// ------------------------------------------------------------------ the town, far away

	/** A sound that is all round, louder and softer. */
	private static final class Rombo extends AbstractTickableSoundInstance {
		private float want;

		private Rombo(SoundEvent what) {
			super(what, SoundSource.AMBIENT, RandomSource.create());
			looping = true;
			relative = true;
			attenuation = SoundInstance.Attenuation.NONE;
			volume = 0.01f;
		}

		@Override
		public void tick() {
			volume += (want - volume) * 0.05f;
			if (want <= 0 && volume < 0.004f) {
				stop();
			}
		}
	}

	private static void rombo(Minecraft mc, double h) {
		float loud = (float) Curva.fondo(h, Fuochi.tranquilla()) * Fuochi.gusti().forte(true, EffettiClient.pochi()) * (Fuochi.coperto(mc) ? 0.3f : 0.6f);
		festa = volume(mc, festa, SilvestroSuoni.ROMBO, loud > 0.3f ? loud : 0);
		rado = volume(mc, rado, SilvestroSuoni.ROMBO_RADO, loud > 0.02f && loud <= 0.34f ? 0.12f + loud : 0);
	}

	private static Rombo volume(Minecraft mc, Rombo now, SoundEvent what, float loud) {
		if (now == null || now.isStopped()) {
			if (loud <= 0) {
				return null;
			}
			now = new Rombo(what);
			mc.getSoundManager().play(now);
		}
		now.want = loud;
		return now;
	}

	/** What hangs in the air after midnight: with the maestrale nothing, with the scirocco until one goes to bed. */
	private static void foschia(Minecraft mc, long day, double h) {
		CityWeather.Wind wind = CityWeather.of(day);
		RandomSource r = mc.level.getRandom();
		double thick = Curva.parte(h) * (wind == CityWeather.Wind.MAESTRALE ? 0.15 : wind == CityWeather.Wind.SCIROCCO ? 1.6 : 1);
		if (r.nextDouble() > thick * 0.5) {
			return;
		}
		double a = r.nextDouble() * Math.PI * 2, far = 9 + r.nextDouble() * 26, x = mc.player.getX() + Math.cos(a) * far, z = mc.player.getZ() + Math.sin(a) * far;
		int y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
		if (Math.abs(y - mc.player.getY()) < 5 && mc.level.canSeeSky(BlockPos.containing(x, y + 0.5, z))) {
			Fuochi.fumo(mc, x, y + 0.6 + r.nextDouble() * 1.8, z, 0xC9CCD6, 2.2f + r.nextFloat() * 1.6f, 90, 0.1);
		}
	}

	// ------------------------------------------------------------------ the show

	/** Where a point far away is drawn, and how much smaller: x, y, z, size. */
	private static double[] vista(Minecraft mc, double x, double y, double z) {
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		double far = Math.sqrt(eye.distanceToSqr(x, y, z)), limit = Math.min(ORIZZONTE, mc.options.getEffectiveRenderDistance() * 16 * 0.7), k = far <= limit ? 1 : limit / far;
		return new double[] {eye.x + (x - eye.x) * k, eye.y + (y - eye.y) * k, eye.z + (z - eye.z) * k, k};
	}

	private static void spettacolo(Minecraft mc) {
		if (prossimo >= tiri.size()) {
			return;
		}
		passati++;
		RandomSource r = mc.level.getRandom();
		float quiet = Fuochi.gusti().forte(false, EffettiClient.pochi());
		while (prossimo < tiri.size() && tiri.get(prossimo).parte() <= passati) {
			Tiro t = tiri.get(prossimo++);
			double x = sx + t.x(), y = sy + t.y(), z = sz + t.z(), far = Math.sqrt(mc.gameRenderer.mainCamera().position().distanceToSqr(x, y, z));
			if (far > 1_400) {
				continue;
			}
			for (int k = 0; k < Spettacolo.SALE; k++) { // it climbs
				double q = (k + 1.0) / Spettacolo.SALE, cx = sx + t.x() * (0.35 + 0.65 * q), cy = sy + t.y() * (1 - (1 - q) * (1 - q)), cz = sz + t.z() * q;
				Fuochi.dopo(k + 1, () -> {
					double[] v = vista(mc, cx, cy, cz);
					Volanti.Scintilla s = Volanti.scintilla(v[0], v[1], v[2], 0, -0.02 * v[3], 0, 0xFFE2A0);
					if (s != null) {
						s.vita(9 + r.nextInt(6), (float) (0.1 * v[3]), 0.95f).grande((float) (1.4 * v[3] + 0.2)).sfuma(0xB5702A);
					}
				});
			}
			Fuochi.dopo(Spettacolo.SALE, () -> {
				double[] v = vista(mc, x, y, z);
				Fiori.apre(t.forma(), v[0], v[1], v[2], t.largo(), t.colore(), t.altro(), r.nextLong(), v[3]);
				Fuochi.botto(x, y, z, t.botto());
			});
			if (far < 170) {
				Fuochi.suona(SilvestroSuoni.TONFO, SoundSource.AMBIENT, sx, sy, sz, 1.4f * quiet, 0.8f + r.nextFloat() * 0.2f);
			}
		}
	}
}
