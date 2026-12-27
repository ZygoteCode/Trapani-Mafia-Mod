package it.trapanimafia.armi;

import it.trapanimafia.forze.CerimoniaGente.Uno;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.city.Telaio;

import java.util.ArrayList;
import java.util.List;

/** Who is about the places of the licences, for the pictures without the game: TRAPANI_CERIMONIA="sezione", "corso_tiro" or "licenze" in GenteAnteprimaTest. */
public final class ArmiGente {
	/** Those of them who sit. */
	public static final java.util.Set<Uno> SEDUTI = new java.util.HashSet<>();

	private ArmiGente() {
	}

	/** {@code what} may be more than one of them, with a semicolon between. */
	public static List<Uno> di(String asked, long day, double hour) {
		List<Uno> out = new ArrayList<>();
		for (String what : asked.split(";")) {
			uno(what, day, hour, out);
		}
		return out;
	}

	private static void uno(String what, long day, double hour, List<Uno> out) {
		if (what.equals("sezione") || what.equals("corso_tiro")) {
			Telaio t = Sezione.telaio();
			for (Sezione.Posto p : Sezione.gente(day, hour, what.equals("corso_tiro"))) {
				boolean chair = !p.parte().equals("segreteria") && !p.parte().equals("direttore") && !p.parte().startsWith("linea/") && !p.parte().equals("pubblico/3") && !p.parte().equals("pubblico/4");
				Uno one = new Uno(t.x(p.u(), p.v()) + 0.5, Sezione.livello() + (chair ? 0.2 : 0), t.z(p.u(), p.v()) + 0.5, t.yaw(p.turno()), p.abito(), p.testa(), p.mano(), null, chair ? null : p.gesto(), p.da(), p.a(), false);
				out.add(one);
				if (chair) {
					SEDUTI.add(one);
				}
			}
		}
		if (what.startsWith("uscita/")) { // the friends at the bar, "uscita/salemi"
			Uscite.Meta m = Uscite.mete().stream().filter(x -> x.id().equals(what.substring(7))).findFirst().orElseThrow();
			List<int[]> at = Largo.di(m.barX(), m.barZ(), 4, 26, (x, y, z) -> true);
			for (int k = 0; k < 3; k++) {
				int[] p = at.get(k);
				out.add(new Uno(p[0] + 0.5, p[1], p[2] + 0.5, p[3] * 90f - 180f, Abito.CACCIATORE, k == 1 ? Accessorio.BERRETTO_LANA : Accessorio.COPPOLA, Accessorio.TAZZINA, null, k == 2 ? Gesto.CHIACCHIERA : null, k == 0 ? 58 : 34, k == 0 ? 72 : 60, false));
			}
		}
		if (what.startsWith("posta/")) { // one who waits, "posta/x/z/way"
			String[] w = what.split("/");
			int x = Integer.parseInt(w[1]), z = Integer.parseInt(w[2]);
			out.add(new Uno(x + 0.5, it.trapanimafia.world.CityTerrain.standY(x, z), z + 0.5, Integer.parseInt(w[3]) * 90f - 180f, Abito.CACCIATORE, Accessorio.COPPOLA, Accessorio.DOPPIETTA_APERTA, null, null, 50, 66, false));
		}
		if (what.startsWith("guardie/")) { // two wardens, "guardie/x/z/way"
			String[] w = what.split("/");
			for (int k = 0; k < 2; k++) {
				int x = Integer.parseInt(w[1]) + k, z = Integer.parseInt(w[2]) + k;
				out.add(new Uno(x + 0.5, it.trapanimafia.world.CityTerrain.standY(x, z), z + 0.5, Integer.parseInt(w[3]) * 90f - 180f, Abito.FORESTALE, null, k == 0 ? null : Accessorio.TACCUINO, null, k == 0 ? null : Gesto.SCRIVE, 30, 50, false));
			}
		}
		if (what.startsWith("porta/")) { // the door of a bank with who stands at it and who comes up to it, "porta/x/z/way", the pavement before the leaf
			String[] w = what.split("/");
			int x = Integer.parseInt(w[1]), z = Integer.parseInt(w[2]), way = Integer.parseInt(w[3]), dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 2 ? 1 : way == 0 ? -1 : 0;
			Giurata.Uscio u = new Giurata.Uscio(1, x - dx, z - dz, x, z, way);
			Porta.Caso c = Porta.casi().stream().filter(k -> k.id().equals(w.length > 4 ? w[4] : "amico")).findFirst().orElseThrow();
			int[] a = u.fianco((i, j) -> it.trapanimafia.world.CityTerrain.standY(i, j)), b = u.davanti();
			out.add(new Uno(a[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(a[0], a[1]), a[1] + 0.5, way * 90f - 180f + 30, Abito.GUARDIA_GIURATA, Accessorio.BERRETTO_GUARDIA, null, null, Gesto.MANI_DIETRO, 30, 55, false));
			out.add(new Uno(b[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(b[0], b[1]), b[1] + 0.5, way * 90f, c.abito(), c.testa(), c.mano(), null, c.gesto(), c.da(), c.a(), false));
		}
		if (what.equals("tavolo")) { // the two associations before the town hall
			for (Tavolo.Posto p : Tavolo.gente()) {
				int[] at = Tavolo.punto(p.u(), p.v());
				boolean town = p.parte().equals("comune"), alba = p.parte().equals("alba"), zampa = p.parte().equals("zampa");
				out.add(new Uno(at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0], at[1]), at[1] + 0.5, (Tavolo.soglia()[2] + p.turno() & 3) * 90f - 180f, town ? Abito.ABITO_SCURO : null, alba ? Accessorio.COPPOLA : null, town ? Accessorio.FASCICOLO : zampa ? Accessorio.TACCUINO : null, null,
						alba ? Gesto.MANO_A_CARCIOFO : town || zampa ? null : at[0] % 2 == 0 ? Gesto.BRACCIA_CONSERTE : null, alba ? 55 : 26, alba ? 72 : 60, false));
			}
		}
		if (what.startsWith("sala/")) { // the room of the young, "sala/x/z" by the column of its door: who teaches, those behind the lines, those at the tables
			String[] w = what.split("/");
			var city = it.trapanimafia.world.CityRepository.get();
			var plan = it.trapanimafia.world.live.Restituiti.plan(city.data(), city.index(), it.trapanimafia.world.live.Restituiti.of(city.data(), city.index(), Integer.parseInt(w[1]), Integer.parseInt(w[2]), it.trapanimafia.world.gen.interior.Trade.RAGAZZI));
			Sala.Stanza s = Sala.legge(plan);
			System.out.println("corsie " + s.corsie() + "\nposti " + s.gente() + "\nroba " + Sala.posti(s));
			s.gente().posts().forEach(p -> out.add(new Uno(p.x() + 0.5, p.y(), p.z() + 0.5, p.yaw(), null, null, null, null, Gesto.INDICA, 40, 60, false)));
			int k = 0;
			for (var p : s.gente().guests()) {
				if (k++ > 8) {
					break;
				}
				Uno one = new Uno(p.x() + 0.5, p.y() + (p.seat() ? 0.2 : 0), p.z() + 0.5, p.yaw(), null, null, null, null, p.seat() ? null : k % 2 == 0 ? Gesto.BRACCIA_CONSERTE : null, k == 1 ? 19 : 10, k == 1 ? 23 : 16, false);
				out.add(one);
				if (p.seat()) {
					SEDUTI.add(one);
				}
			}
		}
		if (what.startsWith("verdura/")) { // who waves at the helicopter, "verdura/x/z/yaw"
			String[] w = what.split("/");
			int x = Integer.parseInt(w[1]), z = Integer.parseInt(w[2]);
			out.add(new Uno(x + 0.5, it.trapanimafia.world.CityTerrain.standY(x, z), z + 0.5, Float.parseFloat(w[3]), Abito.CONTADINO, Accessorio.CAPPELLO_PAGLIA, Accessorio.PANARU, null, Gesto.SALUTA, 52, 78, false));
		}
		if (what.startsWith("rilascio/")) { // "rilascio/<day>": the members, and who opens a crate
			long on = Long.parseLong(what.substring(9));
			Uscite.Meta m = Associazioni.dove(on);
			for (int k = 0; k < 3; k++) {
				int x = m.postaX() - 3 + 4 * k, z = m.postaZ() - 4 - k % 2;
				out.add(new Uno(x + 0.5, it.trapanimafia.world.CityTerrain.standY(x, z), z + 0.5, 0, Abito.CACCIATORE, Accessorio.COPPOLA, k == 1 ? Accessorio.TACCUINO : null, null, k == 0 ? Gesto.BRACCIA_CONSERTE : null, 40, 70, false));
			}
			int[] c = Rilascio.cassa(on, 1);
			out.add(new Uno(c[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(c[0], c[1] - 1), c[1] - 0.6, 0, null, Accessorio.CAPPELLO_PAGLIA, null, null, Gesto.PORGE, 24, 40, false));
		}
		if (what.startsWith("battuta/")) { // "battuta/salemi"
			Uscite.Terreno t = Uscite.terreni().stream().filter(x -> x.id().equals(what.substring(8))).findFirst().orElseThrow();
			for (Squadra.Posto p : Squadra.schiera(t, Battuta.fase(hour), hour)) {
				int x = (int) Math.floor(p.x()), z = (int) Math.floor(p.z());
				out.add(new Uno(x + 0.5, it.trapanimafia.world.CityTerrain.standY(x, z), z + 0.5, p.way() * 90f - 180f, Abito.CACCIATORE, Accessorio.CAPPELLINO_ARANCIO, p.mano(), null, p.gesto(), p.da(), p.a(), false));
			}
		}
		if (what.equals("circolo")) {
			Telaio t = Ventobasso.telaio();
			for (Ventobasso.Posto p : Ventobasso.gente(day, hour)) {
				boolean chair = p.parte().startsWith("tavola/");
				Uno one = new Uno(t.px(p.u(), p.v()), Ventobasso.livello() + (chair ? 0.2 : 0), t.pz(p.u(), p.v()), t.yaw(p.turno()), p.abito(), p.testa(), p.mano(), null, chair ? null : p.gesto(), p.da(), p.a(), false);
				out.add(one);
				if (chair) {
					SEDUTI.add(one);
				}
			}
		}
		if (what.equals("armeria")) {
			var l = it.trapanimafia.world.CityRepository.get();
			for (var o : it.trapanimafia.world.gen.OurPlaces.all(l.data(), l.index())) {
				if (o.trade() == it.trapanimafia.world.gen.interior.Trade.ARMERIA) {
					var s = it.trapanimafia.world.signals.Premises.at(o.doorX(), o.doorZ(), Runnable::run).posts().getFirst();
					out.add(new Uno(s.x() + 0.5, s.y(), s.z() + 0.5, s.yaw(), Abito.ARMIERE, null, null, null, Gesto.TAMBURELLA, 48, 64, false));
					out.add(new Uno(s.x() + 0.5 + 3 * s.dx() + s.dz(), s.y(), s.z() + 0.5 + 3 * s.dz() + s.dx(), s.yaw() + 180, null, null, Accessorio.FASCICOLO, null, null, 26, 44, false));
				}
			}
		}
		if (what.equals("licenze")) {
			var at = Licenze.posto();
			out.add(new Uno(at.x() + 0.5, at.y(), at.z() + 0.5, at.yaw(), null, null, Accessorio.TIMBRO, null, null, 40, 60, false));
			out.add(new Uno(at.x() + 0.5, at.y(), at.z() + 3.5, 180, null, null, Accessorio.FASCICOLO, null, null, 26, 44, false));
			out.add(new Uno(at.x() - 1.5, at.y(), at.z() + 5.4, 210, null, null, Accessorio.GIORNALE, null, Gesto.LEGGE, 60, 74, false));
			out.add(new Uno(at.x() + 3.5, at.y(), at.z() + 2.5, 0, Abito.POLIZIA, Accessorio.BERRETTO_POLIZIA, null, null, Gesto.BRACCIA_CONSERTE, 30, 50, false));
		}
	}
}
