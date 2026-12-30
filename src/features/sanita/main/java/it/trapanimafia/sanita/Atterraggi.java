package it.trapanimafia.sanita;

import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.GeneratoreCasi.Caso;
import it.trapanimafia.sanita.MissioneSoccorso.Mezzo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The helicopter that comes for somebody else (phase 27 [OS-25]): whoever is near the pad when it comes in sees it, hears it long before, feels the wind of it; two people keep everybody back, a stretcher
 * goes to the door, and after a while it lifts off again. When nobody is there nothing is drawn. Server thread.
 */
final class Atterraggi {
	/** One of them. */
	private static final class Uno {
		final Piazzola pad;
		final long quando;
		VoloEntity volo;
		int passo;
		long da;

		Uno(Piazzola pad, long when) {
			this.pad = pad;
			this.quando = when;
		}
	}

	private static final List<Uno> TUTTI = new ArrayList<>();
	/** How near one must be; from how far it comes into sight; how long it stands there. */
	private static final double VICINO = 260, LONTANO = 520, QUOTA = 56;
	private static final int SOSTA = 640;
	/** The sea ambulance at its quay of Favignana, and until when it is out with somebody. */
	private static VoloEntity barca;
	private static long fuori;

	private Atterraggi() {
	}

	static void clear() {
		TUTTI.clear();
		barca = null;
		fuori = 0;
	}

	/** It has gone out: for so long its place at the quay is empty. */
	static void esce(long until) {
		if (barca != null) {
			barca.discard();
			barca = null;
		}
		fuori = until;
	}

	/** Whoever walks along the harbour of Favignana finds it at its place, ready. */
	private static void ormeggio(ServerLevel city, long now) {
		Piazzola.Molo m = Piazzola.molo("favignana");
		if (m == null || now < fuori) {
			return;
		}
		double x = m.mare()[0] + 0.5, z = m.mare()[1] + 0.5;
		if (barca != null && barca.isRemoved()) {
			barca = null;
		}
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < 190)) {
			return; // nobody keeps it any more: it goes by itself
		}
		if (barca == null) {
			if (city.getChunkSource().getChunkNow(m.mare()[0] >> 4, m.mare()[1] >> 4) == null) {
				return;
			}
			barca = VoloEntity.BARCA.create(city, EntitySpawnReason.EVENT);
			if (barca == null) {
				return;
			}
			barca.snapTo(x, Trasferta.MARE, z, Trasferta.prua(m), 0);
			if (!city.addFreshEntity(barca)) {
				barca = null;
				return;
			}
		}
		barca.resta();
	}

	/** A case of the day that a helicopter is sent for: it will be at the pad of the hospital after a while. */
	static void parte(ServerLevel city, Caso c, long day, double hour) {
		Presidio to = Destinazione.scegli(c.cosa(), c.x(), c.z(), day).verso();
		MissioneSoccorso m = MissioneSoccorso.per(c.cosa(), c.x(), c.z(), to, day, hour);
		if (m.mezzo() == Mezzo.ELICOTTERO) {
			chiama(m.a(), city.getGameTime() + 700);
		}
	}

	static void chiama(Piazzola pad, long when) {
		if (TUTTI.stream().noneMatch(u -> u.pad == pad)) {
			TUTTI.add(new Uno(pad, when));
		}
	}

	private static double[] mezzo(Piazzola p) {
		return new double[] {p.x() + 0.5, p.z() + 0.5};
	}

	/** Every tick. */
	static void tick(ServerLevel city) {
		long now = city.getGameTime();
		if (now % 20 == 11) {
			ormeggio(city, now);
		}
		for (Iterator<Uno> i = TUTTI.iterator(); i.hasNext(); ) {
			Uno u = i.next();
			if (now >= u.quando && va(city, u, now)) {
				Volontari.congeda("volo/" + u.pad.id());
				if (u.volo != null) {
					u.volo.discard();
				}
				i.remove();
			}
		}
	}

	private static boolean va(ServerLevel city, Uno u, long now) {
		double[] at = mezzo(u.pad), from = Trasferta.via(at, u.pad.id().equals("abate") ? new double[] {-900, 2_600} : new double[] {at[0] + 300, at[1] - 700}, LONTANO);
		double y = Trasferta.suolo(at);
		boolean near = city.players().stream().anyMatch(p -> Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < VICINO + (u.volo == null ? 0 : 120));
		if (!near || u.volo != null && u.volo.isRemoved()) {
			return true;
		}
		if (u.volo != null) {
			u.volo.resta();
		}
		float yaw = u.pad.way() * 90f - 180f;
		switch (u.passo) {
			case 0 -> {
				double[] far = from;
				for (double d = LONTANO; d > 90 && city.getChunkSource().getChunkNow((int) Math.floor(from[0]) >> 4, (int) Math.floor(from[1]) >> 4) == null; ) {
					from = Trasferta.via(at, far, d -= 30); // as far as the world is there
				}
				u.volo = VoloEntity.ELICOTTERO.create(city, EntitySpawnReason.EVENT);
				if (u.volo == null) {
					return true;
				}
				u.volo.snapTo(from[0], y + QUOTA, from[1], yaw, 0);
				if (!city.addFreshEntity(u.volo)) {
					return true;
				}
				u.volo.segue(new Rotta(false, from[0], y + 8, from[1], at[0], y, at[1], QUOTA, now, 0, yaw, false, true));
				u.passo = 1;
			}
			case 1 -> {
				if (u.volo.manca() == 0) {
					u.volo.apre(true);
					u.passo = 2;
					u.da = now;
				}
			}
			case 2 -> {
				if (now - u.da > SOSTA) {
					u.volo.apre(false);
					u.volo.segue(new Rotta(false, at[0], y, at[1], from[0], y + 8, from[1], QUOTA, now + 30, yaw, 0, true, false));
					u.passo = 3;
				}
			}
			default -> {
				if (u.volo.manca() < 4) {
					return true;
				}
			}
		}
		if (now % 40 == 7) { // who keeps the others back
			int[] by = {u.pad.x() + (u.pad.way() == 1 ? -9 : 9), u.pad.z() + 4};
			Volontari.tiene(city, "volo/" + u.pad.id(), by[0], by[1], 2, u.passo < 3, (e, k) -> {
				CitizenAccessories.part(e, Abito.SOCCORRITORE, null, null, null, k == 0 ? Gesto.ALT : Gesto.BRACCIA_CONSERTE);
				e.getLookControl().setLookAt(at[0], y + 2, at[1]);
			});
		}
		return false;
	}
}
