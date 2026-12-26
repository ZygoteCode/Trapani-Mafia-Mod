package it.trapanimafia.sanita;

import it.trapanimafia.vehicles.Opera;
import it.trapanimafia.vehicles.PathDriver;
import it.trapanimafia.vehicles.Precedenza;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.List;

/**
 * A vehicle of the rescues on the streets (phase 27 [OS-4]): it comes into the world at the first point of its way that nobody has before their eyes, runs with its lamps, stops where it must, goes on. Server thread.
 */
final class Corsa {
	/** How long it has to arrive; how long to be gone. */
	private static final int ARRIVO_MASSIMO = 70 * 20, VIA_MASSIMA = 45 * 20;
	/** Blocks a tick: with the siren, without; on the short stretches between a corner and the next. */
	private static final float CORSA = 0.68f, VIE = 0.46f, PASSO = 0.42f, PASSO_VIE = 0.32f;

	final VehicleType tipo;
	final int livrea;
	private final PathDriver guida = new PathDriver();
	private VehicleEntity v;
	private boolean sirena, via;
	private long da;

	Corsa(VehicleType tipo, int livrea) {
		this.tipo = tipo;
		this.livrea = livrea;
	}

	VehicleEntity mezzo() {
		return v == null || v.isRemoved() ? null : v;
	}

	private static void mette(VehicleEntity v, ServerLevel city, double x, double z, float yaw) {
		v.snapTo(x, CityTerrain.surfaceY(city, x, z), z, yaw, 0f);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
	}

	/**
	 * Sets off along a way.
	 *
	 * @param visto how near somebody may be to where it comes into the world; 0 when nobody can see it anyway
	 * @param crew  who is aboard: {@link VehicleEntity#sign}
	 * @return false where no point of the way is loaded
	 */
	boolean parte(ServerLevel city, List<double[]> way, double lane, boolean siren, String crew, double visto) {
		for (int k = 0; k < way.size() - 1; k++) {
			double[] a = way.get(k), b = way.get(k + 1);
			double len = Math.max(1e-6, Math.hypot(b[0] - a[0], b[1] - a[1])), ux = (b[0] - a[0]) / len, uz = (b[1] - a[1]) / len;
			for (double s = 0; s < len; s += 8) {
				double x = a[0] + ux * s - uz * lane, z = a[1] + uz * s + ux * lane;
				boolean last = k == way.size() - 2 && s + 8 >= len;
				if (city.getChunkSource().getChunkNow(Mth.floor(x) >> 4, Mth.floor(z) >> 4) == null || !last && visto > 0 && city.getNearestPlayer(x, 65, z, visto, false) != null) {
					continue;
				}
				VehicleEntity made = VehiclesFeature.type(tipo).create(city, EntitySpawnReason.EVENT);
				if (made == null) {
					return false;
				}
				made.setTraffic(true);
				made.setColor(livrea);
				made.setSign(crew);
				mette(made, city, x, z, (float) Math.toDegrees(Math.atan2(-ux, uz)));
				if (!city.addFreshEntity(made)) {
					return false;
				}
				v = made;
				List<double[]> rest = new ArrayList<>();
				rest.add(new double[] {a[0] + ux * s, a[1] + uz * s});
				rest.addAll(way.subList(k + 1, way.size()));
				segue(city, rest, lane, siren);
				return true;
			}
		}
		return false;
	}

	/** It goes along another way from where it is. */
	void riparte(ServerLevel city, List<double[]> way, double lane, boolean siren) {
		if (mezzo() == null) {
			return;
		}
		List<double[]> all = new ArrayList<>();
		all.add(new double[] {v.getX(), v.getZ()});
		all.addAll(way);
		segue(city, all, lane, siren);
	}

	private void segue(ServerLevel city, List<double[]> way, double lane, boolean siren) {
		sirena = siren;
		guida.urgent = siren;
		guida.lane(lane);
		guida.follow(way);
		da = city.getGameTime();
		Precedenza.accende(v, siren ? 2 : 0);
	}

	/** Every tick while it goes. @return whether it is there, or has been under way for too long */
	boolean avanza(ServerLevel city) {
		if (mezzo() == null) {
			return true;
		}
		boolean unseen = city.getNearestPlayer(v.getX(), v.getY(), v.getZ(), 120, false) == null;
		boolean there = guida.done() || guida.step(city, v, sirena ? CORSA : PASSO, sirena ? VIE : PASSO_VIE, unseen, false);
		long gone = city.getGameTime() - da;
		if (via && (there || unseen || gone > VIA_MASSIMA)) {
			togli();
			return true;
		}
		return there || gone > ARRIVO_MASSIMO && !via && v.getPassengers().isEmpty();
	}

	/** It has arrived: it stands where it must, whatever has kept it on the way. */
	void ferma(ServerLevel city, double[] stop, boolean lamps) {
		if (mezzo() == null) {
			return;
		}
		if (Math.hypot(v.getX() - stop[0], v.getZ() - stop[1]) > 10) {
			mette(v, city, stop[0], stop[1], (float) stop[2]);
		}
		Precedenza.accende(v, lamps ? 1 : 0);
	}

	/** Opens the doors behind, or shuts them. */
	void porte(ServerLevel city, boolean open) {
		if (mezzo() == null || v.opera().chiude() != open) {
			return;
		}
		long now = city.getGameTime();
		v.opera(Opera.porte(open, now));
		city.playSound(null, v, SanitaSuoni.PORTELLONI, net.minecraft.sounds.SoundSource.NEUTRAL, 0.9f, 1f);
	}

	void equipaggio(String crew) {
		if (mezzo() != null) {
			v.setSign(crew);
		}
	}

	/** It leaves: once out of sight it is gone. */
	void via(ServerLevel city, List<double[]> way, double lane) {
		via = true;
		riparte(city, way, lane, false);
	}

	boolean sparita() {
		return mezzo() == null;
	}

	void togli() {
		if (v != null) {
			Precedenza.accende(v, 0);
			v.ejectPassengers();
			v.discard();
			v = null;
		}
	}
}
