package it.trapanimafia.forze;

import com.google.gson.Gson;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.live.SetUps;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Who is at a ceremony, runs in the band or visits the open yard at an hour, for the pictures without the game: TRAPANI_CERIMONIA="piazza", "fanfara" or "aperta" in GenteAnteprimaTest. */
public final class CerimoniaGente {
	/** Somebody: where, the way they look in degrees, what they wear, have and do, and between which ages they are. */
	public record Uno(double x, double y, double z, double yaw, Abito abito, Accessorio testa, Accessorio destra, Accessorio sinistra, Gesto gesto, int da, int a, boolean corre) {
	}

	private CerimoniaGente() {
	}

	/** What is put up on a day, for CityPreviewTest. */
	public static List<SetUps.SetUp> cose(long day) {
		List<SetUps.SetUp> out = new ArrayList<>(InPiazza.cose(day));
		out.addAll(CasermeAperte.cose(day));
		out.addAll(Civili.cose(day));
		out.addAll(ProtezioneCivile.cose(day));
		if ("giuramento".equals(System.getenv("TRAPANI_CERIMONIA"))) {
			Zona z = ZoneMilitari.di(CasermeAperte.ZONA);
			out.addAll(Giuramento.cose(z, CityTerrain.standY(z.varco()[0], z.varco()[1])));
		}
		return out;
	}

	public static List<Uno> di(String what, long day, double hour) {
		return what.equals("piazza") ? piazza(day, hour) : what.equals("fanfara") ? fanfara(hour) : what.equals("giuramento") ? giuramento() : what.equals("partenza") ? partenza(day, hour) : what.equals("civile") ? civile(hour) : what.equals("campo") ? campo(day) : aperta(hour);
	}

	/** In the two camps of the volunteers. */
	private static List<Uno> campo(long day) {
		List<Uno> out = new ArrayList<>();
		for (CampoMobile c : List.of(ProtezioneCivile.prova(), ProtezioneCivile.accoglienza())) {
			List<CampoMobile.Ruolo> all = new ArrayList<>(CampoMobile.GENTE);
			if (c == ProtezioneCivile.prova()) {
				all.addAll(CampoMobile.STAZIONI);
			}
			for (CampoMobile.Ruolo r : all) {
				int x = c.x(r.destra(), r.avanti()), z = c.z(r.destra(), r.avanti());
				boolean tent = r.id().startsWith("tenda");
				out.add(new Uno(x + 0.5, CityTerrain.standY(x, z), z + 0.5, yaw(c.way(r.verso())), Abito.PROTEZIONE_CIVILE, null, tent ? Accessorio.MARTELLETTO : r.id().equals("segreteria") ? Accessorio.TACCUINO : null, null, tent ? Gesto.BATTE_FILTRO : r.id().equals("capo") ? Gesto.MANI_DIETRO : null, 20, 62,
						false));
			}
		}
		return out;
	}

	/** At the eight desks of the civil service. */
	private static List<Uno> civile(double hour) {
		List<Uno> out = new ArrayList<>();
		for (Enti.Ente e : Enti.tutti()) {
			double y = e.y();
			out.add(new Uno(e.x(0, -1) + 0.5, y, e.z(0, -1) + 0.5, yaw(e.way()), null, null, null, null, null, 38, 60, false));
			for (int k = 0; k < Civili.GIOVANI; k++) {
				int[] at = Civili.giovane(e, k);
				out.add(new Uno(at[0] + 0.5, y, at[1] + 0.5, yaw(at[2]), Abito.SERVIZIO_CIVILE, null, null, null, null, 18, 27, false));
			}
			if (e.numero() == 1) {
				out.add(new Uno(e.x(-3, 0) + 0.5, y, e.z(-3, 0) + 0.5, yaw(e.way()), null, null, null, null, null, 76, 88, false));
			} else if (e.numero() == 5 && hour >= 15.5) {
				out.add(new Uno(e.x(-3, 1) + 0.5, y, e.z(-3, 1) + 0.5, yaw(e.way(2)), null, null, null, null, null, 7, 11, false));
				out.add(new Uno(e.x(-1, 2) + 0.5, y, e.z(-1, 2) + 0.5, yaw(e.way(2)), null, null, null, null, null, 7, 11, false));
			}
		}
		return out;
	}

	private static double yaw(int way) {
		return (way * 90 + 180) % 360;
	}

	private static List<Uno> piazza(long day, double hour) {
		List<Uno> out = new ArrayList<>();
		Cerimonia.Quale q = Cerimonia.quale(day);
		Cerimonia.Momento m = Cerimonia.momento(day, hour);
		for (Cerimonia.Parte p : Cerimonia.Parte.values()) {
			for (int k = 0; k < p.di(q); k++) {
				Cerimonia.Posto at = Cerimonia.posto(q, m, hour, p, k);
				Accessorio[] hands = Cerimonia.mani(q, m, hour, p, k);
				int[] ages = switch (p) {
					case CLASSE -> new int[] {7, 12};
					case LETTORI -> new int[] {17, 20};
					case CONGEDATI -> new int[] {60, 84};
					case AUTORITA -> new int[] {46, 66};
					case PICCHETTO, PORTATORI -> new int[] {20, 34};
					case MAESTRA -> new int[] {32, 60};
					default -> new int[] {24, 74};
				};
				out.add(new Uno(at.x() + 0.5, CityTerrain.standY(at.x(), at.z()), at.z() + 0.5, yaw(at.verso()), Cerimonia.abito(p, k), Cerimonia.testa(p, k), hands[0], hands[1], Cerimonia.gesto(q, m, hour, p, k), ages[0], ages[1], false));
			}
		}
		drappo("piazza", Cerimonia.ASTA[0], CityTerrain.standY(Cerimonia.ASTA[0], Cerimonia.ASTA[1]), Cerimonia.ASTA[1], Cerimonia.bandiera(day, hour));
		return out;
	}

	private static List<Uno> fanfara(double hour) {
		List<Uno> out = new ArrayList<>();
		Fanfara f = Fanfara.di(CityRepository.get());
		for (int k = 0; k < Fanfara.PERSONE; k++) {
			double[] at = f.fila(hour, k / Fanfara.PER_FILA);
			double right = (k % Fanfara.PER_FILA - 1) * Schiera.ACCANTO, a = Math.toRadians(at[2]);
			double x = at[0] - Math.cos(a) * right, z = at[1] - Math.sin(a) * right;
			out.add(new Uno(x, CityTerrain.standY(x, z), z, at[2], Abito.BERSAGLIERE, Accessorio.CAPPELLO_PIUMATO, Fanfara.strumento(k), null, Fanfara.gesto(k), 20, 36, f.corre(hour)));
		}
		double[] band = f.fila(hour, 0);
		for (int k = 0; k < f.pubblico().size(); k++) {
			int[] at = f.pubblico().get(k);
			double[] road = f.via().point(f.via().nearest(at[0], at[1], f.via().length() * (k + 0.5) / f.pubblico().size()), 0);
			boolean near = Math.hypot(band[0] - at[0], band[1] - at[1]) < 17, child = k % 5 == 2, flag = child || k % 3 != 1;
			double[] to = near ? band : road;
			out.add(new Uno(at[0] + 0.5, CityTerrain.standY(at[0], at[1]), at[1] + 0.5, Math.toDegrees(Math.atan2(-(to[0] - at[0] - 0.5), to[1] - at[1] - 0.5)), null, null, flag ? Accessorio.BANDIERINA_CARTA : null, null, near ? flag ? Gesto.AGITA : Gesto.APPLAUDE : null, child ? 5 : 16,
					child ? 12 : 82, false));
		}
		return out;
	}

	private static List<Uno> giuramento() {
		List<Uno> out = new ArrayList<>();
		Zona z = ZoneMilitari.di(CasermeAperte.ZONA);
		double y = CityTerrain.standY(z.varco()[0], z.varco()[1]);
		for (int k = 0; k <= Giuramento.RECLUTE; k++) {
			int[] at = k == Giuramento.RECLUTE ? Giuramento.MIO : Giuramento.recluta(k);
			out.add(uno(z, y, at[0], at[1], 0, Abito.MIMETICA, Accessorio.FEZ_BERSAGLIERE, Gesto.SULL_ATTENTI, 18, 25));
		}
		for (int k = 0; k < Giuramento.SEDIE; k++) {
			int[] at = Giuramento.sedia(k);
			Uno u = uno(z, y, at[0], at[1], 3, null, null, k % 2 == 0 ? Gesto.APPLAUDE : null, k % 6 == 4 ? 5 : 40, k % 6 == 4 ? 12 : 80);
			out.add(u);
		}
		out.add(uno(z, y, Giuramento.COMANDA[0], Giuramento.COMANDA[1], 2, Abito.BERSAGLIERE, Accessorio.CAPPELLO_PIUMATO, null, 48, 60));
		drappo("giuramento", z.x(0, 30), y, z.z(0, 30), 1);
		return out;
	}

	private static List<Uno> partenza(long day, double hour) {
		List<Uno> out = new ArrayList<>();
		int m = Partenze.momento(day, hour);
		for (int k = 0; k < Partenze.QUANTI; k++) {
			int[] at = Partenze.soldato(k, day, hour);
			if (at != null) {
				out.add(new Uno(at[0] + 0.5, CityTerrain.streetStandY(at[0], at[1]), at[1] + 0.5, yaw(at == Partenze.PORTA ? 3 : 1), Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, Accessorio.SACCO_MARINARO, null, m == 4 ? Gesto.CHIACCHIERA : null, 21, 44, false));
			}
		}
		for (int k = 0; k < Partenze.FAMIGLIE; k++) {
			int[] at = Partenze.famiglia(k);
			boolean child = k % 5 == 3;
			out.add(new Uno(at[0] + 0.5, CityTerrain.streetStandY(at[0], at[1]) + 1, at[1] + 0.5, yaw(3), null, null, k == 3 ? Accessorio.CARTELLO_TORNA : null, null, k == 3 ? Gesto.STENDARDO : m == 1 && k % 2 == 0 ? Gesto.AGITA : null, child ? 6 : 24, child ? 11 : 74, false));
		}
		for (int k = 0; k < Partenze.BANDA; k++) {
			int[] at = Partenze.banda(k);
			out.add(new Uno(at[0] + 0.5, CityTerrain.streetStandY(at[0], at[1]), at[1] + 0.5, yaw(1), Abito.BANDISTA, Accessorio.BERRETTO_BANDA, k == 0 ? Accessorio.TROMBA : k == 1 ? Accessorio.CLARINETTO : k == 2 ? Accessorio.FLICORNO_BASSO : Accessorio.BACCHETTA, k == 3 ? Accessorio.TAMBURO : null,
					k == 0 ? Gesto.TROMBA : k == 1 ? Gesto.CLARINETTO : k == 2 ? Gesto.FLICORNO : Gesto.TAMBURO, 24, 66, false));
		}
		return out;
	}

	private static List<Uno> aperta(double hour) {
		List<Uno> out = new ArrayList<>();
		Zona z = ZoneMilitari.di(CasermeAperte.ZONA);
		double y = CityTerrain.standY(z.varco()[0], z.varco()[1]);
		for (int k = 0; k < 6; k++) {
			Posti.Posto p = CasermeAperte.servizio(k);
			if (p != null) {
				out.add(uno(z, y, p.u(), p.v(), p.verso(), Abito.MIMETICA, Accessorio.FEZ_BERSAGLIERE, Gesto.MANI_DIETRO, 22, 50));
			}
		}
		out.add(uno(z, y, 5, 2, 2, Abito.MIMETICA, Accessorio.FEZ_BERSAGLIERE, Gesto.MANI_DIETRO, 20, 34));
		int[][] club = {{-16, 23}, {-16, 24}, {-16, 25}, {16, 24}};
		for (int k = 0; k < club.length; k++) {
			out.add(uno(z, y, club[k][0], club[k][1], k == 3 ? 3 : 1, null, k == 2 ? null : Accessorio.COPPOLA, k == 3 ? Gesto.MANI_DIETRO : Gesto.CHIACCHIERA, 60, 84));
		}
		out.add(uno(z, y, -16, 17, 1, Abito.SERVIZIO_CIVILE, null, null, 18, 27));
		for (int k = 0; k < CasermeAperte.VISITE; k++) {
			int[] at = CasermeAperte.visita(k, hour);
			if (at != null) {
				out.add(uno(z, y, at[0], at[1], at[2], null, null, k % 4 == 0 ? Gesto.CHIACCHIERA : k % 4 == 2 ? Gesto.BRACCIA_CONSERTE : null, k % 3 == 1 ? 5 : 26, k % 3 == 1 ? 12 : 80));
			}
		}
		drappo("aperta", z.x(0, 30), y, z.z(0, 30), 1);
		return out;
	}

	private static Uno uno(Zona z, double y, int u, int v, int turn, Abito dress, Accessorio head, Gesto habit, int from, int to) {
		return new Uno(z.x(u, v) + 0.5, y, z.z(u, v) + 0.5, yaw(z.way(turn)), dress, head, null, null, habit, from, to, false);
	}

	private static void drappo(String name, int px, double y, int pz, double high) {
		List<Object> faces = new ArrayList<>();
		if (high > 0) {
			for (Drappo.Faccia f : Drappo.disegno(px + 0.5, y, pz + 0.5, high, 31.7, CityWeather.Wind.MAESTRALE)) {
				faces.add(List.of(f.punti(), String.format("#%06x", f.colore())));
			}
		}
		try {
			Path out = Path.of("build", "anteprime-gente", name + "-bandiera.json");
			Files.createDirectories(out.getParent());
			Files.writeString(out, new Gson().toJson(List.of(Map.of("at", new double[] {px + 0.5, y + 5, pz + 0.5}, "drappo", faces))));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
