package it.trapanimafia.world.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Polyline2;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The fixed points one looks at the city from (phase 14 [TF-1]): each is where a photograph with a free licence was taken, on Wikimedia Commons, so that the city that is generated can be put beside the real
 * one at every version. The autotest takes its pictures from here, tools/fedelta.py draws them without the game, {@code /trapani vai vista} brings a player there with the link to the photograph. The
 * photographs are only linked: none is in the mod.
 */
public final class Viste {
	/** A point of view: where the eyes are, where they look, the title of the photograph. */
	public record Vista(String id, String nome, String foto, double x, double y, double z, float yaw, float pitch) {
		public URI link() {
			return URI.create("https://commons.wikimedia.org/wiki/File:" + URLEncoder.encode(foto.replace(' ', '_'), StandardCharsets.UTF_8));
		}
	}

	/** How high the eyes of who takes a photograph are. */
	private static final double OCCHI = 1.7;
	private static List<Vista> all;

	private Viste() {
	}

	public static synchronized List<Vista> tutte() {
		if (all == null) {
			List<Vista> out = new ArrayList<>();
			try (InputStream in = Viste.class.getResourceAsStream("/data/trapani_mafia/viste/viste.json")) {
				for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
					out.add(leggi(e.getAsJsonObject()));
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			all = List.copyOf(out);
		}
		return all;
	}

	public static Vista di(String id) {
		return tutte().stream().filter(v -> v.id.equals(id)).findFirst().orElse(null);
	}

	private static Vista leggi(JsonObject o) {
		JsonArray eye = o.getAsJsonArray("occhio");
		double x = eye.get(0).getAsInt() + 0.5, z = eye.get(1).getAsInt() + 0.5, dx, dz;
		if (o.has("via")) { // along the street, towards that side of the world
			String side = o.get("via").getAsString();
			CityRepository.Loaded city = CityRepository.at((int) x, (int) z);
			CityLocator.StreetHit hit = CityLocator.nearestStreet(city, (int) x, (int) z, 30);
			Polyline2 l = hit.road().line();
			double best = Double.MAX_VALUE, ux = 0, uz = 1;
			for (int k = 1; k < l.size(); k++) {
				double ax = l.x(k - 1) / 10.0, az = l.z(k - 1) / 10.0, bx = l.x(k) / 10.0, bz = l.z(k) / 10.0, len = Math.max(1e-6, Math.hypot(bx - ax, bz - az));
				double t = Math.clamp(((x - ax) * (bx - ax) + (z - az) * (bz - az)) / (len * len), 0, 1), far = Math.hypot(ax + (bx - ax) * t - x, az + (bz - az) * t - z);
				if (far < best && len > 4) {
					best = far;
					ux = (bx - ax) / len;
					uz = (bz - az) / len;
				}
			}
			double way = switch (side) {
				case "E" -> ux;
				case "O" -> -ux;
				case "S" -> uz;
				default -> -uz;
			};
			dx = (way >= 0 ? ux : -ux) * 45;
			dz = (way >= 0 ? uz : -uz) * 45;
		} else {
			dx = o.getAsJsonArray("guarda").get(0).getAsInt() + 0.5 - x;
			dz = o.getAsJsonArray("guarda").get(1).getAsInt() + 0.5 - z;
		}
		double up = o.get("su").getAsDouble();
		return new Vista(o.get("id").getAsString(), o.get("nome").getAsString(), o.get("foto").getAsString(), x, Math.max(CityTerrain.standY(x, z), it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y + 1.2) + OCCHI, z, (float) Math.toDegrees(Math.atan2(-dx, dz)),
				(float) -Math.toDegrees(Math.atan2(up, Math.hypot(dx, dz))));
	}
}
