package it.trapanimafia.armi;

import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.city.TerreniNostri;
import it.trapanimafia.world.city.TerreniNostri.Uso;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.monument.SezioneTiro;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The section where one shoots at paper, as who works there knows it (phase 29 [AR-8, AR-11, AR-13, AR-16]): its rooms by the columns of its plan ({@link SezioneTiro}), and who is in them: at the desk, on the line, at the table of the
 * commission, at the desks of the classroom, in the room of the members. Always the same people for the same place. Server thread.
 */
final class Sezione {
	private static final double VEDE = 90, LONTANO = 9_000;
	private static int livello = Integer.MIN_VALUE;

	private Sezione() {
	}

	/** Its frame, or null where the place is not on the map. */
	static Telaio telaio() {
		TerreniNostri.Terreno t = TerreniNostri.di(Uso.TIRO);
		return t == null ? null : t.telaio();
	}

	/** Where one stands on its floors. */
	static int livello() {
		if (livello == Integer.MIN_VALUE) {
			Telaio t = telaio();
			livello = CityTerrain.standY(t.x(0, -1), t.z(0, -1));
		}
		return livello;
	}

	private static double u(Entity e) {
		return telaio().pu(e.getX(), e.getZ());
	}

	private static double v(Entity e) {
		return telaio().pv(e.getX(), e.getZ());
	}

	private static boolean piano(Entity e) {
		return telaio() != null && Math.abs(e.getY() - livello()) < 5;
	}

	/** In the house, or on the lanes behind it. */
	static boolean dentro(Entity e) {
		return piano(e) && Math.abs(u(e)) <= SezioneTiro.CASA_U && v(e) > SezioneTiro.CASA_V0 - 0.5 && v(e) < SezioneTiro.MURO_V;
	}

	/** On the benches or beyond them. */
	static boolean linea(Entity e) {
		return dentro(e) && SezioneTiro.corsie((int) Math.round(u(e)), (int) Math.round(v(e)));
	}

	static boolean aula(Entity e) {
		return dentro(e) && u(e) < -7 && v(e) < SezioneTiro.CASA_V1;
	}

	static boolean vicino(ServerLevel city) {
		Telaio t = telaio();
		return t != null && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - t.px(0, 40), p.getZ() - t.pz(0, 40)) < VEDE);
	}

	static CittadinoEntity tiene(ServerLevel city, String key, Predicate<Resident> fit, int u, int v, int turn, Abito dress, Accessorio head, Accessorio hand, Gesto habit) {
		Telaio t = telaio();
		return Custodi.tiene(city, "tiro/" + key, LONTANO, fit, t.x(u, v), livello(), t.z(u, v), t.way(turn), dress, head, hand, habit);
	}

	private static Predicate<Resident> anni(int from, int to) {
		return r -> Custodi.ADULTI.test(r) && r.identity().age() >= from && r.identity().age() <= to;
	}

	/** Who has a part there now, or null. */
	static CittadinoEntity chi(String key) {
		UUID who = Custodi.chi("tiro/" + key);
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	/** The part of somebody: "segreteria", "direttore", "commissione/0"…; nothing for who has none. */
	static String parte(UUID who) {
		String key = Custodi.chiave(who);
		return key == null || !key.startsWith("tiro/") ? "" : key.substring(5);
	}

	/** Somebody in the section: their part, between which ages, on which column, which way they look, what they wear, have and do. */
	record Posto(String parte, int da, int a, int u, int v, int turno, Abito abito, Accessorio testa, Accessorio mano, Gesto gesto) {
	}

	/** Who is there at an hour; {@code course} whether somebody is being taught. Pure. */
	static List<Posto> gente(long day, double hour, boolean course) {
		List<Posto> out = new ArrayList<>();
		boolean exam = Uffici.esame(day, hour), open = Uffici.sezione(day, hour);
		boolean race = Uffici.gara(day, hour);
		if (exam || open || race) {
			out.add(new Posto("segreteria", 34, 66, SezioneTiro.SEGRETERIA[0], SezioneTiro.SEGRETERIA[1], 2, null, null, null, Gesto.TAMBURELLA));
		}
		if (exam) {
			int[][] seats = SezioneTiro.COMMISSIONE;
			out.add(new Posto("commissione/0", 46, 68, seats[0][0], seats[0][1], 1, Abito.ABITO_SCURO, null, Accessorio.FASCICOLO, null));
			out.add(new Posto("commissione/1", 36, 62, seats[1][0], seats[1][1], 1, null, null, Accessorio.TACCUINO, Gesto.SCRIVE));
			out.add(new Posto("commissione/2", 30, 60, seats[2][0], seats[2][1], 1, Abito.GUARDIA_VENATORIA, null, null, null));
			for (int k = 0; k < candidati(day); k++) {
				int[] at = banco(day, k);
				out.add(new Posto("candidato/" + k, 20, 60, at[0], at[1], 3, null, null, Accessorio.PENNA, Gesto.SCRIVE));
			}
		}
		if (open || race) { // the members on their lanes: those in the middle are left for who plays
			int[] lanes = race ? new int[] {0, 1, 4, 5} : Math.floorMod(CityHash.mix(day * 53), 2L) == 0 ? new int[] {0, 5} : new int[] {1, 4, 5};
			for (int k : lanes) {
				out.add(new Posto("linea/" + k, 26, 72, SezioneTiro.CORSIA_U + SezioneTiro.CORSIA_PASSO * k, SezioneTiro.BANCO_V - 1, 0, null, Accessorio.CUFFIE_TIRO, null, Gesto.MIRA));
			}
		}
		if (race) { // whoever has come to watch, behind the glass and on the benches
			out.add(new Posto("direttore", 44, 68, 0, 44, 0, Abito.ISTRUTTORE_TIRO, Accessorio.CUFFIE_TIRO, null, Gesto.MANI_DIETRO));
			int[][] seats = {{6, 42, 0}, {7, 42, 0}, {11, 42, 0}, {1, 39, 0}, {3, 39, 0}, {-6, 28, 1}, {-6, 31, 1}};
			for (int k = 0; k < seats.length; k++) {
				out.add(new Posto("pubblico/" + k, k % 3 == 1 ? 62 : 24, k % 3 == 1 ? 80 : 60, seats[k][0], seats[k][1], seats[k][2], null, k < 3 ? Accessorio.CUFFIE_TIRO : null, null, k == 3 ? Gesto.BRACCIA_CONSERTE : k == 4 ? Gesto.CHIACCHIERA : null));
			}
		}
		if (open) {
			boolean lesson = course && Uffici.corso(day, hour);
			int[] at = lesson ? SezioneTiro.CATTEDRA : new int[] {0, 44};
			out.add(new Posto("direttore", 44, 68, at[0], at[1], lesson ? 1 : 0, Abito.ISTRUTTORE_TIRO, lesson ? null : Accessorio.CUFFIE_TIRO, null, lesson ? null : Gesto.MANI_DIETRO));
			for (int k = 0; k < 4; k++) { // the members, round their tables
				if (Math.floorMod(CityHash.mix(day * 31 + k), 4L) != 0) {
					out.add(new Posto("socio/" + k, 28, 74, k < 2 ? 10 + 2 * k : 16 + 2 * (k - 2), 28, k % 2 == 0 ? 1 : 3, null, null, k == 1 ? Accessorio.TAZZINA : k == 2 ? Accessorio.GIORNALE : null, k == 2 ? Gesto.LEGGE : null));
				}
			}
		}
		return out;
	}

	/** Whether a player stands in the lane of a bench. */
	private static boolean occupata(ServerLevel city, int bench) {
		return city.players().stream().anyMatch(p -> linea(p) && Math.abs(u(p) - bench) < 1.6 && Math.abs(v(p) - SezioneTiro.BANCO_V) < 3);
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		if (!vicino(city)) {
			return;
		}
		for (Posto p : gente(day, hour, Corso.qualcuno())) {
			if (p.parte.startsWith("linea/") && occupata(city, p.u)) {
				Custodi.lascia("tiro/" + p.parte); // somebody who plays has taken that lane
				continue;
			}
			boolean hunting = p.parte.startsWith("commissione") || p.parte.startsWith("candidato");
			if (p.parte.equals("segreteria") ? Parte.CACCIA.acceso() || Parte.POLIGONO.acceso() : hunting ? Parte.CACCIA.acceso() : Parte.POLIGONO.acceso()) {
				tiene(city, p.parte, anni(p.da, p.a), p.u, p.v, p.turno, p.abito, p.testa, p.mano, p.gesto);
			}
		}
	}

	/** How many sit for the exam on a day besides the players. */
	static int candidati(long day) {
		return 3 + (int) Math.floorMod(CityHash.mix(day * 7919), 5L);
	}

	/** The desk of the k-th of them: not in order, and never the one in front of the president. */
	static int[] banco(long day, int k) {
		int turn = (int) Math.floorMod(CityHash.mix(day), 14L), n = (k * 5 + turn) % 14;
		return new int[] {SezioneTiro.BANCHI_U[n % 3], SezioneTiro.BANCHI_V[n / 3]};
	}

	/** Whether a player is sitting in the classroom. */
	static boolean seduto(ServerPlayer p) {
		return p.isPassenger() && aula(p);
	}
}
