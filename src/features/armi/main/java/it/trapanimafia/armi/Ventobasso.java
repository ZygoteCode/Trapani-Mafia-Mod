package it.trapanimafia.armi;

import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.city.TerreniNostri;
import it.trapanimafia.world.city.TerreniNostri.Uso;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.monument.CampoPiattelli;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The club of the clays, as who runs it knows it (phase 29 [AR-15]): its places by the columns of its plan ({@link CampoPiattelli}), who is there on a Saturday and on a Sunday, who shoots and who is there for the lunch. Server thread. */
final class Ventobasso {
	private static final double VEDE = 100, LONTANO = 14_000;
	private static int livello = Integer.MIN_VALUE;

	/** Somebody in the club: their part, between which ages, where in the plan, which way they look, what they wear, have and do. */
	record Posto(String parte, int da, int a, double u, double v, int turno, Abito abito, Accessorio testa, Accessorio mano, Gesto gesto) {
	}

	private Ventobasso() {
	}

	static Telaio telaio() {
		TerreniNostri.Terreno t = TerreniNostri.di(Uso.PIATTELLI);
		return t == null ? null : t.telaio();
	}

	/** Where one stands on its level ground. */
	static int livello() {
		if (livello == Integer.MIN_VALUE) {
			Telaio t = telaio();
			livello = CityTerrain.standY(t.x(6, -1), t.z(6, -1));
		}
		return livello;
	}

	static double u(Entity e) {
		return telaio().pu(e.getX(), e.getZ());
	}

	static double v(Entity e) {
		return telaio().pv(e.getX(), e.getZ());
	}

	static boolean dentro(Entity e) {
		TerreniNostri.Terreno t = TerreniNostri.di(Uso.PIATTELLI);
		return t != null && Math.abs(e.getY() - livello()) < 9 && t.dentro(e.getBlockX(), e.getBlockZ());
	}

	/** On the strip of concrete with the five plates. */
	static boolean pedane(Entity e) {
		return dentro(e) && Math.abs(u(e)) < 11 && v(e) > CampoPiattelli.PEDANE_V - 2.6 && v(e) < CampoPiattelli.PEDANE_V + 2.4;
	}

	static boolean vicino(ServerLevel city) {
		Telaio t = telaio();
		return t != null && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - t.px(8, 34), p.getZ() - t.pz(8, 34)) < VEDE);
	}

	static String parte(UUID who) {
		String key = Custodi.chiave(who);
		return key == null || !key.startsWith("circolo/") ? "" : key.substring(8);
	}

	static CittadinoEntity chi(String part) {
		UUID who = Custodi.chi("circolo/" + part);
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	/** Who is there at an hour. Pure. */
	static List<Posto> gente(long day, double hour) {
		List<Posto> out = new ArrayList<>();
		if (!Uffici.piattelli(day, hour)) {
			return out;
		}
		boolean race = Uffici.garaPiattelli(day), lunch = hour >= 12 && hour < 13.5;
		out.add(new Posto("segreteria", 34, 68, CampoPiattelli.SEGRETERIA[0], CampoPiattelli.SEGRETERIA[1], 2, null, null, null, Gesto.TAMBURELLA));
		out.add(new Posto("direttore", 42, 68, 2, 39, 0, Abito.ISTRUTTORE_TIRO, Accessorio.CUFFIE_TIRO, null, Gesto.MANI_DIETRO));
		int shooters = race ? 2 : 1 + (int) Math.floorMod(CityHash.mix(day * 41), 2L);
		for (int k = 0; k < shooters && !lunch; k++) { // the last plates: the first ones are for who plays
			out.add(new Posto("pedana/" + (4 - k), 28, 70, CampoPiattelli.PEDANE_U[4 - k], CampoPiattelli.PEDANE_V, 0, null, Accessorio.CUFFIE_TIRO, null, Gesto.MIRA));
		}
		// the long tables under the olives, the veranda: families, who has shot and who would rather not
		int[][] seats = {{-22, 26, 2}, {-23, 26, 2}, {-23, 24, 0}, {-22, 24, 0}, {-18, 26, 2}, {-19, 24, 0}, {-22, 30, 2}, {-18, 30, 2}, {-19, 28, 0}, {12, 31, 1}, {14, 31, 3}, {24, 31, 3}, {27, 31, 1}};
		int many = lunch ? 11 : race ? 9 : 5;
		for (int k = 0; k < many; k++) {
			int[] s = seats[(k * 5 + (int) Math.floorMod(day, 13)) % seats.length];
			out.add(new Posto("tavola/" + k, k % 3 == 0 ? 60 : 24, k % 3 == 0 ? 78 : 58, s[0], s[1], s[2], null, k % 5 == 0 ? Accessorio.COPPOLA : null, lunch ? null : k % 4 == 1 ? Accessorio.CARTE_SICILIANE : k % 4 == 2 ? Accessorio.TAZZINA : null, lunch ? Gesto.MANGIA : k % 4 == 1 ? Gesto.TIENE_CARTE : k % 4 == 3 ? Gesto.CHIACCHIERA : null));
		}
		return out;
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		if (!Parte.POLIGONO.acceso() || !vicino(city)) {
			return;
		}
		Telaio t = telaio();
		for (Posto p : gente(day, hour)) {
			Custodi.tiene(city, "circolo/" + p.parte, LONTANO, r -> Custodi.ADULTI.test(r) && r.identity().age() >= p.da && r.identity().age() <= p.a, (int) Math.floor(t.px(p.u, p.v)), livello(), (int) Math.floor(t.pz(p.u, p.v)), t.way(p.turno), p.abito, p.testa, p.mano, p.gesto);
		}
	}
}
