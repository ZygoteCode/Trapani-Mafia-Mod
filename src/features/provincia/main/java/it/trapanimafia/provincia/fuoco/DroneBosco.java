package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.provincia.fuoco.Evacuazione.Casa;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.List;

/**
 * The drone of the command post at a great fire (phase 26 [VF-48]): it goes up over the fronts with its thermal camera, and comes back while the battery lasts; for a minute one knows how hot each front is and how near its head is to a
 * house, and the teams and the aircraft lose no time. With the maestrale it stays on its pad. The reading is pure.
 */
final class DroneBosco {
	/** How long a flight lasts, when it looks, for how long what it has seen is of use, how long the battery takes, in ticks; how high and how far it goes, in blocks. */
	static final int VOLO = 460, GUARDA = 240, VALE = 60 * 20, CARICA = 80 * 20;
	private static final double QUOTA = 36, LONTANO = 84;

	/** What it has seen of a front: how hot, from 0 (out) to 5; how many blocks its head is from the nearest house, -1 for none. */
	record Lettura(int calore, int casa) {
	}

	private AnimaleEntity corpo;
	private long partito = Long.MIN_VALUE / 2, visto = Long.MIN_VALUE / 2;
	private List<Lettura> letture = List.of();

	/** How hot a front is, by how many of its patches burn. */
	static int calore(int burning) {
		return burning <= 0 ? 0 : Math.min(5, 1 + burning / 14);
	}

	static Lettura legge(int burning, double hx, double hz, List<Casa> houses) {
		double near = houses.stream().mapToDouble(c -> Math.hypot(c.x() - hx, c.z() - hz)).min().orElse(-1);
		return new Lettura(calore(burning), burning <= 0 ? -1 : (int) Math.round(near));
	}

	/** Which front needs the aircraft most: the hottest, and between two as hot the one nearer to a house; -1 for none. */
	static int peggiore(List<Lettura> all) {
		int worst = -1;
		for (int k = 0; k < all.size(); k++) {
			Lettura a = all.get(k), b = worst < 0 ? null : all.get(worst);
			if (a.calore > 0 && (b == null || a.calore > b.calore || a.calore == b.calore && a.casa >= 0 && (b.casa < 0 || a.casa < b.casa))) {
				worst = k;
			}
		}
		return worst;
	}

	/** How it is now, as the end of a key. */
	String stato(long now, boolean maestrale) {
		return now - partito < VOLO ? "vola" : maestrale ? "vento" : now - visto < VALE ? "visto" : now - partito < VOLO + CARICA ? "carica" : "pronto";
	}

	boolean inVolo(long now) {
		return now - partito < VOLO;
	}

	/** Whether what it has seen is still of use. */
	boolean utile(long now) {
		return now - visto < VALE;
	}

	List<Lettura> letture(long now) {
		return utile(now) ? letture : List.of();
	}

	boolean parte(long now, boolean maestrale) {
		if (!stato(now, maestrale).equals("pronto")) {
			return false;
		}
		partito = now;
		return true;
	}

	private static double dolce(double k) {
		double t = Math.clamp(k, 0, 1);
		return t * t * (3 - 2 * t);
	}

	/** Every tick: up, over the fire, round it, back. @return whether it has just looked */
	boolean vola(ServerLevel city, int[] pad, double tx, double tz, long now, GrandeEvento.Evento e) {
		int t = (int) Math.min(VOLO + 1, now - partito);
		if (t > VOLO) {
			via();
			return false;
		}
		double y = CityTerrain.standY(pad[0], pad[1]), dx = tx - pad[0], dz = tz - pad[1], far = Math.hypot(dx, dz), reach = Math.min(LONTANO, far);
		double up = QUOTA * dolce(Math.min(t / 80.0, (VOLO - t) / 80.0)), out = reach * dolce(Math.min((t - 70) / 120.0, (VOLO - 70 - t) / 120.0)), ux = far < 1 ? 0 : dx / far, uz = far < 1 ? 1 : dz / far, side = t > 170 && t < 300 ? 10 * Math.sin((t - 170) / 20.7) : 0;
		double x = pad[0] + 0.5 + ux * out - uz * side, z = pad[1] + 0.5 + uz * out + ux * side;
		if (corpo == null || corpo.isRemoved()) {
			corpo = PersonaggiFeature.DRONE.create(city, EntitySpawnReason.EVENT);
			if (corpo == null) {
				return false;
			}
			corpo.snapTo(x, y, z, 0, 0);
			city.addFreshEntity(corpo);
		}
		corpo.keep(x, y + 0.1 + up, z, (float) Math.toDegrees(Math.atan2(-ux, uz)), 9);
		corpo.act(t > 170 && t < 300 ? Atto.BRUCA : Atto.RIPOSO);
		if (t % 8 == 0) {
			city.playSound(null, corpo.blockPosition(), SoundEvents.BEE_LOOP, SoundSource.NEUTRAL, 0.5f, 1.7f);
		}
		if (t != GUARDA) {
			return false;
		}
		visto = now;
		List<Lettura> all = new ArrayList<>();
		for (Fuochi.Rogo r : e.fronti) {
			double[] h = r.fuoco.testa();
			all.add(legge(r.fuoco.finito() ? 0 : r.fuoco.accese(), h[0], h[1], e.porte));
		}
		letture = List.copyOf(all);
		return true;
	}

	void via() {
		if (corpo != null) {
			corpo.discard();
			corpo = null;
		}
	}
}
