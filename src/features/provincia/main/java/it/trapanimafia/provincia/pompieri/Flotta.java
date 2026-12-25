package it.trapanimafia.provincia.pompieri;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.vehicles.VehicleType;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * The trucks of each station (phase 26 [VF-5]): how many of each kind, with an invented plate; where those that wait outside stand. {@code data/trapani_mafia/pompieri/flotta.json}: what each station really has is still to be verified. Pure.
 */
public final class Flotta {
	/** One of them, and its plate. */
	public record Mezzo(VehicleType tipo, String targa) {
	}

	/** Where one waits in the open: the kind, the place, which way it looks. */
	public record Sosta(VehicleType tipo, double x, double z, float yaw) {
	}

	private static Map<String, List<Mezzo>> all;
	private static Map<String, List<Sosta>> outside;

	private Flotta() {
	}

	private static synchronized void read() {
		if (all != null) {
			return;
		}
		Map<String, List<Mezzo>> found = new TreeMap<>();
		Map<String, List<Sosta>> wait = new TreeMap<>();
		try (InputStream in = Flotta.class.getResourceAsStream("/data/trapani_mafia/pompieri/flotta.json")) {
			JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			int plate = o.get("prima_targa").getAsInt();
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("sedi").entrySet()) {
				List<Mezzo> here = new ArrayList<>();
				for (JsonElement kind : e.getValue().getAsJsonArray()) {
					VehicleType t = VehicleType.valueOf(kind.getAsString().toUpperCase(Locale.ROOT));
					here.add(new Mezzo(t, String.format(Locale.ROOT, "VF %05d", plate)));
					plate += 137;
				}
				found.put(e.getKey(), List.copyOf(here));
			}
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("fuori").entrySet()) {
				List<Sosta> here = new ArrayList<>();
				for (JsonElement one : e.getValue().getAsJsonArray()) {
					JsonArray v = one.getAsJsonArray();
					here.add(new Sosta(VehicleType.valueOf(v.get(0).getAsString().toUpperCase(Locale.ROOT)), v.get(1).getAsDouble(), v.get(2).getAsDouble(), v.get(3).getAsFloat()));
				}
				wait.put(e.getKey(), List.copyOf(here));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		outside = wait;
		all = found;
	}

	public static List<Mezzo> di(Sedi.Sede s) {
		read();
		if (Presidi.presidio(s)) { // a pumper and a pick-up for the fields
			int k = Presidi.tutti().indexOf(s);
			return List.of(new Mezzo(VehicleType.AUTOPOMPA, String.format(Locale.ROOT, "VF %05d", 30_011 + 53 * k)), new Mezzo(VehicleType.FUORISTRADA_VVF, String.format(Locale.ROOT, "VF %05d", 32_017 + 59 * k)));
		}
		return all.getOrDefault(s.id(), List.of());
	}

	/** Those that wait in the open by a station, besides the pumper. */
	public static List<Sosta> fuori(Sedi.Sede s) {
		read();
		return outside.getOrDefault(s.id(), List.of());
	}

	/** What may go in the place of a truck, itself first: instead of the van, or of the truck of the rescues, a pumper with its crew; there is nothing like a ladder or a crane. */
	public static List<VehicleType> vale(VehicleType kind) {
		return switch (kind) {
			case FURGONE_VVF -> List.of(kind, VehicleType.AUTOPOMPA, VehicleType.FUORISTRADA_VVF);
			case CARRO_SOCCORSO -> List.of(kind, VehicleType.AUTOPOMPA);
			case AUTOPOMPA -> List.of(kind, VehicleType.AUTOBOTTEPOMPA);
			default -> List.of(kind);
		};
	}

	/** Which livery a truck has: that of its station; the van says what it is for. */
	public static int livrea(VehicleType kind, Sedi.Sede s, Caso what) {
		if (kind == VehicleType.FURGONE_VVF) {
			return what == Caso.DISPERSO ? 1 : what == Caso.MARE || what == Caso.FONDALE ? 2 : 0; // the van of who leads the dogs, that of the divers
		}
		return Math.floorMod(Sedi.all().indexOf(s), VehicleType.COLORS);
	}
}
