package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.vehicles.Opera;
import it.trapanimafia.vehicles.PathDriver;
import it.trapanimafia.vehicles.Precedenza;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.List;

/**
 * The trucks of a call (phase 26 [VF-3, VF-4, VF-5]): they set off one after the other from the first point of the way that nobody has before their eyes, run with their lamps, stop in a row, the first by the place; the ladder goes up, the
 * crane reaches out, the shutters roll up; when all is done they fold it and leave. Server thread.
 */
public final class Convoglio {
	/** One truck. */
	private static final class Mezzo {
		final VehicleType tipo;
		/** How many blocks before the place it stops. */
		final double dietro;
		final PathDriver guida = new PathDriver();
		VehicleEntity v;
		long parte, da;
		boolean partito, fermo, via;

		Mezzo(VehicleType tipo, double dietro) {
			this.tipo = tipo;
			this.dietro = dietro;
		}
	}

	/** How long a truck has to arrive, and to be gone; how many blocks and how many ticks there are between one and the next. */
	private static final int ARRIVO_MASSIMO = 70 * 20, VIA_MASSIMA = 60 * 20, DISTACCO = 80;
	private static final double FILA = 10.5;
	private static final float CORSA = 0.62f, VIE = 0.42f, PASSO = 0.3f, PASSO_VIE = 0.24f;

	private final Posto posto;
	private final Sedi.Sede sede;
	private final List<Mezzo> tutti = new ArrayList<>();
	/** The one a player drives on a shift, the first of them. */
	private VehicleEntity guidato;
	private boolean ripiegano;

	Convoglio(Posto posto, Sedi.Sede sede) {
		this.posto = posto;
		this.sede = sede;
	}

	/** The truck by the place, or null: that of the player on a shift, or the first. */
	/** Those that are there. */
	List<VehicleEntity> presenti() {
		return tutti.stream().map(m -> m.v).filter(v -> v != null && !v.isRemoved()).toList();
	}

	VehicleEntity primo() {
		return guidato != null ? guidato : tutti.isEmpty() ? null : tutti.getFirst().v;
	}

	/** They set off: the first now, the others behind it. @return false where no street can be driven from here: they come on foot from the corner */
	boolean parte(ServerLevel city, long now) {
		for (VehicleType kind : posto.caso().mezzi) {
			tutti.add(new Mezzo(kind, FILA * tutti.size()));
		}
		if (!muove(city, tutti.getFirst(), now)) {
			tutti.clear();
			return false;
		}
		for (int k = 1; k < tutti.size(); k++) {
			tutti.get(k).parte = now + (long) k * DISTACCO;
		}
		return true;
	}

	/** On a shift the player has brought the pumper: the others, if the call needs them, come by themselves. */
	void guidato(VehicleEntity truck, long now) {
		guidato = truck;
		double[] first = sosta(posto, 0);
		// where the pumper has not stopped in it, the first place is of the ladder
		int k = Math.hypot(truck.getX() - first[0], truck.getZ() - first[1]) < 9 ? 1 : 0;
		for (VehicleType kind : posto.caso().mezzi) {
			if (kind != VehicleType.AUTOPOMPA && kind != VehicleType.FURGONE_VVF) {
				Mezzo m = new Mezzo(kind, FILA * k++);
				m.parte = now + (long) DISTACCO * tutti.size() + 40;
				tutti.add(m);
			}
		}
	}

	/** Whether the first has stopped by the place. */
	boolean arrivato() {
		return guidato != null || tutti.isEmpty() || tutti.getFirst().fermo;
	}

	/** Whether a ladder is up, and still. */
	boolean scala() {
		return tutti.stream().anyMatch(m -> m.fermo && m.v != null && m.tipo == VehicleType.AUTOSCALA && !m.v.opera().chiude() && m.v.opera().allunga() > 0);
	}

	/** How many of them have stopped. */
	int fermi() {
		return (guidato != null ? 1 : 0) + (int) tutti.stream().filter(m -> m.fermo).count();
	}

	private static void mette(VehicleEntity v, ServerLevel city, double x, double z, float yaw) {
		v.snapTo(x, CityTerrain.surfaceY(city, x, z), z, yaw, 0f);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
	}

	/** Puts a truck on its way at the first point of it that is loaded and that nobody has before their eyes. */
	private boolean muove(ServerLevel city, Mezzo m, long now) {
		m.partito = true;
		m.da = now;
		List<double[]> way = m.dietro == 0 ? posto.arrivo() : Posto.accorcia(posto.arrivo(), m.dietro);
		for (int k = 0; k < way.size() - 1; k++) {
			double[] a = way.get(k), b = way.get(k + 1);
			double len = Math.max(1e-6, Math.hypot(b[0] - a[0], b[1] - a[1])), ux = (b[0] - a[0]) / len, uz = (b[1] - a[1]) / len;
			for (double s = 0; s < len; s += 8) {
				double x = a[0] + ux * s - uz * posto.corsia(), z = a[1] + uz * s + ux * posto.corsia();
				boolean last = k == way.size() - 2 && s + 8 >= len;
				if (city.getChunkSource().getChunkNow(Mth.floor(x) >> 4, Mth.floor(z) >> 4) == null || !last && city.getNearestPlayer(x, 65, z, 40, false) != null) {
					continue;
				}
				VehicleEntity v = VehiclesFeature.type(m.tipo).create(city, EntitySpawnReason.EVENT);
				if (v == null) {
					return false;
				}
				v.setTraffic(true);
				v.setColor(Flotta.livrea(m.tipo, sede, posto.caso()));
				mette(v, city, x, z, (float) Math.toDegrees(Math.atan2(-ux, uz)));
				if (!city.addFreshEntity(v)) {
					return false;
				}
				List<double[]> rest = new ArrayList<>();
				rest.add(new double[] {a[0] + ux * s, a[1] + uz * s});
				rest.addAll(way.subList(k + 1, way.size()));
				m.guida.urgent = posto.caso().sirena;
				m.guida.lane(posto.corsia());
				m.guida.follow(rest);
				m.v = v;
				Precedenza.accende(v, posto.caso().sirena ? 2 : 1);
				return true;
			}
		}
		return false;
	}

	/** Every tick. */
	void tick(ServerLevel city, long now) {
		for (Mezzo m : tutti) {
			if (!m.partito && !m.via && now >= m.parte && !muove(city, m, now)) {
				m.fermo = true; // it does without
			}
			if (m.v == null) {
				continue;
			}
			if (m.v.isRemoved()) {
				m.v = null;
				m.fermo = true;
				continue;
			}
			if (now % 58 == 0 && Opera.braccio(m.tipo) != null && !m.v.opera().ferma(now)) {
				city.playSound(null, m.v, VehiclesFeature.BRACCIO_IDRAULICO, SoundSource.NEUTRAL, 1f, 1f);
			}
			if (m.fermo && !m.via || m.via && now < m.parte) {
				continue;
			}
			boolean unseen = city.getNearestPlayer(m.v.getX(), m.v.getY(), m.v.getZ(), 120, false) == null;
			boolean there = m.guida.done() || m.guida.step(city, m.v, m.via ? PASSO : CORSA, m.via ? PASSO_VIE : VIE, unseen, false);
			if (!m.via && (there || now - m.da > ARRIVO_MASSIMO)) {
				ferma(city, m, now);
			} else if (m.via && (there || unseen || now - m.parte > VIA_MASSIMA)) {
				m.v.discard();
				m.v = null;
			}
		}
	}

	/** Where the k-th truck of a call stops: x, z, yaw. */
	public static double[] sosta(Posto p, int k) {
		List<double[]> way = k == 0 ? p.arrivo() : Posto.accorcia(p.arrivo(), FILA * k);
		double[] a = way.get(way.size() - 2), b = way.getLast();
		double n = Math.max(1e-6, Math.hypot(b[0] - a[0], b[1] - a[1])), hx = (b[0] - a[0]) / n, hz = (b[1] - a[1]) / n;
		return new double[] {b[0] - hz * p.corsia(), b[1] + hx * p.corsia(), Math.toDegrees(Math.atan2(-hx, hz))};
	}

	/** It has arrived; or something has kept it too long, and it is there already. */
	private void ferma(ServerLevel city, Mezzo m, long now) {
		double[] at = sosta(posto, (int) Math.round(m.dietro / FILA));
		if (Math.hypot(m.v.getX() - at[0], m.v.getZ() - at[1]) > 14) {
			mette(m.v, city, at[0], at[1], (float) at[2]);
		}
		Precedenza.accende(m.v, 1);
		m.fermo = true;
		if (!ripiegano) {
			lavora(m.v, now);
		}
	}

	/** What a truck does with what it carries, once it is there. */
	private void lavora(VehicleEntity v, long now) {
		if (v.kind() == VehicleType.CARRO_SOCCORSO) {
			v.opera(Opera.aperta(now));
			return;
		}
		double[] to = Opera.braccio(v.kind()) == null ? null : Scena.mira(posto);
		if (to != null && Opera.verso(v.kind(), v.getX(), v.getY(), v.getZ(), v.getYRot(), to[0], to[1], to[2], now).allunga() < 1) { // from too far off it stays where it is
			v.opera(Opera.verso(v.kind(), v.getX(), v.getY(), v.getZ(), v.getYRot(), to[0], to[1], to[2], now));
		}
	}

	/** Everything back in its place. @return how many ticks it takes */
	int ripiega(long now) {
		ripiegano = true;
		long last = now;
		for (Mezzo m : tutti) {
			if (m.v != null && !m.v.opera().chiude()) {
				Opera o = m.v.opera().chiudi(now);
				m.v.opera(o);
				last = Math.max(last, o.da() + Opera.TUTTO);
			}
		}
		return (int) (last - now);
	}

	/** They leave, one after the other. */
	void via(long now) {
		guidato = null; // the player drives it on
		for (int k = 0; k < tutti.size(); k++) {
			Mezzo m = tutti.get(k);
			m.via = true;
			m.parte = now + 40L * k;
			if (m.v == null) {
				continue;
			}
			Precedenza.accende(m.v, 0);
			m.guida.urgent = false;
			List<double[]> way = new ArrayList<>();
			way.add(new double[] {m.v.getX(), m.v.getZ()});
			way.addAll(posto.partenza());
			m.guida.follow(way);
		}
	}

	/** Whether none of them is left. */
	boolean spariti() {
		return tutti.stream().allMatch(m -> m.v == null);
	}

	void togli() {
		for (Mezzo m : tutti) {
			if (m.v != null) {
				m.v.discard();
				m.v = null;
			}
		}
		tutti.clear();
		guidato = null;
	}
}
