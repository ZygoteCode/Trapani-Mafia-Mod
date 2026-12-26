package it.trapanimafia.forze;

import com.google.gson.Gson;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.OspedaleGente.Uno;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.ZonaMilitare;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Who is in a military zone at an hour, and the flag on its pole, for the pictures without the game (TRAPANI_FORZE in GenteAnteprimaTest). */
public final class CasermaGente {
	private CasermaGente() {
	}

	public static List<Uno> di(String id, long day, double hour) {
		Zona z = ZoneMilitari.di(id);
		List<Uno> out = new ArrayList<>();
		int gx = z.varco()[0], gz = z.varco()[1];
		double y = CityTerrain.standY(gx, gz);
		boolean air = z.tipo() == ZoneMilitari.Tipo.AEROPORTO;
		out.add(new Uno(z.x(5, 2) + 0.5, y, z.z(5, 2) + 0.5, z.way(2), false, air ? Abito.AVIERE : Abito.MIMETICA, air ? Accessorio.BUSTINA_AVIERE : Accessorio.FEZ_BERSAGLIERE, Gesto.MANI_DIETRO, 20, 34));
		int n = air ? 11 : z.tipo() == ZoneMilitari.Tipo.REGGIMENTO ? 26 : 6;
		for (int k = 0; k < n; k++) {
			Posti.Posto p = Posti.di(k, n, day, hour);
			if (p != null) {
				out.add(new Uno(z.x(p.u(), p.v()) + 0.5, y + p.piano() * ZonaMilitare.PIANO, z.z(p.u(), p.v()) + 0.5, z.way(p.verso()), p.siede(), p.cosa() == Posti.Cosa.CUCINA ? Abito.CUOCO : air ? Abito.AVIERE : Abito.MIMETICA, Posti.testa(p, air, n > 20), Posti.gesto(p, day, hour), k == 0 ? 46 : k < 7 ? 28 : 19, k == 0 ? 60 : k < 7 ? 50 : 32));
			}
		}
		bandiera(z, y, day, hour);
		return out;
	}

	/** The cloth of the flag, for tools/preview_strada.py: build/anteprime-gente/<zone>-bandiera.json. */
	private static void bandiera(Zona z, double y, long day, double hour) {
		double high = Orario.bandiera(day, hour);
		int px = z.x(0, ZonaMilitare.ASTA_V), pz = z.z(0, ZonaMilitare.ASTA_V);
		List<Object> faces = new ArrayList<>();
		if (high > 0) {
			for (Drappo.Faccia f : Drappo.disegno(px + 0.5, y, pz + 0.5, high, 31.7, CityWeather.Wind.MAESTRALE)) {
				faces.add(List.of(f.punti(), String.format("#%06x", f.colore())));
			}
		}
		try {
			Path out = Path.of("build", "anteprime-gente", z.id() + "-bandiera.json");
			Files.createDirectories(out.getParent());
			Files.writeString(out, new Gson().toJson(List.of(Map.of("at", new double[] {px + 0.5, y + 5, pz + 0.5}, "drappo", faces))));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
