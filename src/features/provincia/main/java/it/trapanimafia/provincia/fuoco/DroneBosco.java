package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.provincia.fuoco.Evacuazione.Casa;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

/**
 * The drone of the command post at a great fire (phase 26 [VF-48]): it goes up over the fronts with its thermal camera, by itself or piloted by somebody ({@link PilotaDrone}), and comes back while the battery lasts; for a minute one knows
 * how hot each front is and how near its head is to a house, and the teams and the aircraft lose no time. With the maestrale it stays on its pad. The reading is pure.
 */
final class DroneBosco {
	/** How long a flight by itself lasts, when it looks, for how long what it has seen is of use, how long the battery takes, in ticks; how high and how far it goes, in blocks. */
	static final int VOLO = 460, GUARDA = 240, VALE = 60 * 20, CARICA = 80 * 20;
	private static final double QUOTA = 36, LONTANO = 84;

	/** What it has seen of a front: how hot, from 0 (out) to 5; how many blocks its head is from the nearest house, -1 for none. */
	record Lettura(int calore, int casa) {
	}

	private AnimaleEntity corpo;
	private long partito = Long.MIN_VALUE / 2, fino = Long.MIN_VALUE / 2, visto = Long.MIN_VALUE / 2;
	/** What has been read of each front, and when; the houses it has looked at. */
	private final TreeMap<Integer, Lettura> letture = new TreeMap<>();
	private final TreeMap<Integer, Long> quando = new TreeMap<>();
	private final Set<Integer> case_ = new HashSet<>();
	/** Whether somebody pilots it: then it is {@link PilotaDrone} that moves it. */
	private boolean guidato;

	/** How hot a front is, by how many of its patches burn. */
	static int calore(int burning) {
		return burning <= 0 ? 0 : Math.min(5, 1 + burning / 14);
	}

	static Lettura legge(int burning, double hx, double hz, List<Casa> houses) {
		double near = houses.stream().mapToDouble(c -> Math.hypot(c.x() - hx, c.z() - hz)).min().orElse(-1);
		return new Lettura(calore(burning), burning <= 0 ? -1 : (int) Math.round(near));
	}

	/** Which front needs the aircraft most: the hottest, and between two as hot the one nearer to a house; -1 for none. What has not been read is null. */
	static int peggiore(List<Lettura> all) {
		int worst = -1;
		for (int k = 0; k < all.size(); k++) {
			Lettura a = all.get(k), b = worst < 0 ? null : all.get(worst);
			if (a != null && a.calore > 0 && (b == null || a.calore > b.calore || a.calore == b.calore && a.casa >= 0 && (b.casa < 0 || a.casa < b.casa))) {
				worst = k;
			}
		}
		return worst;
	}

	/** How it is now, as the end of a key. */
	String stato(long now, boolean maestrale) {
		return inVolo(now) ? guidato ? "pilotato" : "vola" : maestrale ? "vento" : utile(now) ? "visto" : now - fino < CARICA ? "carica" : "pronto";
	}

	boolean inVolo(long now) {
		return now < fino;
	}

	/** Whether what it has seen is still of use. */
	boolean utile(long now) {
		return now - visto < VALE;
	}

	/** What is known of each front, null for what is not known or is old; nothing at all when it is all old. */
	List<Lettura> letture(long now, int fronts) {
		List<Lettura> out = new ArrayList<>();
		for (int k = 0; k < fronts && utile(now); k++) {
			out.add(lettura(k, now));
		}
		return out;
	}

	Lettura lettura(int front, long now) {
		return now - quando.getOrDefault(front, Long.MIN_VALUE / 2) < VALE ? letture.get(front) : null;
	}

	void letto(int front, Lettura what, long now) {
		letture.put(front, what);
		quando.put(front, now);
		visto = now;
	}

	/** Whether it has looked at a house. */
	boolean casa(int k) {
		return case_.contains(k);
	}

	void vista(int house) {
		case_.add(house);
	}

	boolean parte(long now, boolean maestrale) {
		if (!stato(now, maestrale).equals("pronto")) {
			return false;
		}
		partito = now;
		fino = now + VOLO;
		guidato = false;
		return true;
	}

	/** The same, with somebody at the sticks: until it is on its pad again. */
	boolean parteGuidato(long now, boolean maestrale) {
		if (!parte(now, maestrale)) {
			return false;
		}
		guidato = true;
		fino = Long.MAX_VALUE;
		return true;
	}

	void tornato(long now) {
		guidato = false;
		fino = now;
	}

	private static double dolce(double k) {
		double t = Math.clamp(k, 0, 1);
		return t * t * (3 - 2 * t);
	}

	/** Every tick of a flight by itself: up, over the fire, round it, back. @return whether it has just looked */
	boolean vola(ServerLevel city, int[] pad, double tx, double tz, long now, GrandeEvento.Evento e) {
		if (!inVolo(now)) {
			via();
			return false;
		}
		if (guidato) {
			return false;
		}
		int t = (int) (now - partito);
		double ground = CityTerrain.standY(pad[0], pad[1]), dx = tx - pad[0], dz = tz - pad[1], far = Math.hypot(dx, dz), reach = Math.min(LONTANO, far);
		double up = QUOTA * dolce(Math.min(t / 80.0, (VOLO - t) / 80.0)), out = reach * dolce(Math.min((t - 70) / 120.0, (VOLO - 70 - t) / 120.0)), ux = far < 1 ? 0 : dx / far, uz = far < 1 ? 1 : dz / far, side = t > 170 && t < 300 ? 10 * Math.sin((t - 170) / 20.7) : 0;
		corpo = PilotaDrone.mostra(city, corpo, pad[0] + 0.5 + ux * out - uz * side, ground + 0.1 + up, pad[1] + 0.5 + uz * out + ux * side, (float) Math.toDegrees(Math.atan2(-ux, uz)), t > 170 && t < 300, now);
		if (t != GUARDA) {
			return false;
		}
		for (int k = 0; k < e.fronti.size(); k++) {
			Incendio f = e.fronti.get(k).fuoco;
			double[] h = f.testa();
			letto(k, legge(f.finito() ? 0 : f.accese(), h[0], h[1], e.porte), now);
		}
		return true;
	}

	void via() {
		if (corpo != null) {
			corpo.discard();
			corpo = null;
		}
	}
}
