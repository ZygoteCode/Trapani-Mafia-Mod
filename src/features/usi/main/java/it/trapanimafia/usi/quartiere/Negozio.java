package it.trapanimafia.usi.quartiere;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * One of the shops of the quarter (phase 22), as {@code commercio/quartiere.json} says it: who keeps it, what stands before it, on which day it rests, what it sells, what it does to order. Pure.
 *
 * @param pezzo what stands beside the door, {@code altro} something more a step farther, or nothing
 */
public record Negozio(String id, String nome, String chi, int x, int z, String pezzo, String altro, int riposo, List<Merce> vende, List<Servizio> servizi) {
	public record Merce(String cosa, long cent) {
	}

	/** @param porta what one has to bring: a garment, shoes, a watch, a postcard, an armchair, or nothing; {@code prove} how many times one has to come and try it on */
	public record Servizio(String id, long cent, int giorni, String porta, int prove) {
	}

	private static volatile List<Negozio> tutti;

	public static List<Negozio> tutti() {
		List<Negozio> known = tutti;
		if (known != null) {
			return known;
		}
		try (var in = new InputStreamReader(Negozio.class.getResourceAsStream("/data/trapani_mafia/commercio/quartiere.json"), StandardCharsets.UTF_8)) {
			List<Negozio> out = new ArrayList<>();
			for (JsonElement e : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("botteghe")) {
				JsonObject o = e.getAsJsonObject();
				List<Merce> goods = new ArrayList<>();
				List<Servizio> jobs = new ArrayList<>();
				o.getAsJsonArray("vende").forEach(v -> goods.add(new Merce(v.getAsJsonObject().get("cosa").getAsString(), v.getAsJsonObject().get("cent").getAsLong())));
				for (JsonElement s : o.getAsJsonArray("servizi")) {
					JsonObject j = s.getAsJsonObject();
					String brings = j.get("porta").getAsJsonPrimitive().isString() ? j.get("porta").getAsString() : "";
					jobs.add(new Servizio(j.get("id").getAsString(), j.get("cent").getAsLong(), j.get("giorni").getAsInt(), brings, j.get("prove").getAsInt()));
				}
				out.add(new Negozio(o.get("id").getAsString(), o.get("nome").getAsString(), o.get("chi").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("pezzo").getAsString(), o.get("altro").getAsString(),
						o.get("riposo").getAsInt(), List.copyOf(goods), List.copyOf(jobs)));
			}
			return tutti = List.copyOf(out);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public static Negozio di(String id) {
		return tutti().stream().filter(n -> n.id.equals(id)).findFirst().orElse(null);
	}

	public Servizio servizio(String what) {
		return servizi.stream().filter(s -> s.id.equals(what)).findFirst().orElse(null);
	}

	/** Nine to one, four to half past seven; never on a Sunday nor on its own day of rest. */
	public boolean aperto(long day, double hour) {
		int w = CityCalendar.weekday(day);
		return w != 6 && w != riposo && !CityCalendar.holiday(day) && (hour >= 9 && hour < 13 || hour >= 16 && hour < 19.5);
	}

	/** The first day something is ready, for who asks for it on a day: only the days it is open count. */
	public long pronta(Servizio s, long day) {
		long d = day;
		for (int left = s.giorni; left > 0; ) {
			d++;
			left -= aperto(d, 10) ? 1 : 0;
		}
		return d;
	}

	/** Where each stands: the nearest shop without a name to its place, no two within fourteen blocks. Any thread. */
	public static List<Fronte> cerca(CityRepository.Loaded city) {
		List<Fronte> out = new ArrayList<>();
		for (Negozio n : tutti()) {
			Fronte best = null;
			for (int reach = 130; best == null && reach <= 390; reach += 130) {
				best = Facciate.del(city, (px, pz) -> "trapani", n.x - reach, n.z - reach, 2 * reach).stream().filter(f -> f.luogo() == null && !f.saracinesche().isEmpty() && f.vicine(1).size() >= 2
						&& out.stream().allMatch(o -> Math.hypot(o.ingresso().x() - f.ingresso().x(), o.ingresso().z() - f.ingresso().z()) > 14))
						.min(Comparator.comparingDouble(f -> Math.hypot(f.ingresso().x() - n.x, f.ingresso().z() - n.z))).orElse(null);
			}
			if (best == null) {
				throw new IllegalStateException("no shop for " + n.id);
			}
			out.add(best);
		}
		return List.copyOf(out);
	}

	/** From when to when it is open on a day. */
	public double[] ore(long day) {
		return aperto(day, 10) ? new double[] {9, 13, 16, 19.5} : new double[0];
	}

	private SetUps.SetUp insegna(Fronte f, int high) {
		return f.allestisce("quartiere/" + id + "/insegna", 1, (at, y) -> new Pieces().add("insegna_bandiera_" + id, at.x(), y + high, at.z(), f.verso()));
	}

	/** The sign over the street, the windows while it is open, what stands beside the door, one thing more. */
	public List<SetUps.SetUp> cose(Fronte f, long day) {
		List<SetUps.SetUp> out = new ArrayList<>(it.trapanimafia.realestate.bottega.Serrande.vetrina("quartiere/" + id + "/aperta", f, id, ore(day)));
		boolean hung = pezzo.startsWith("quadro_");
		out.add(f.allestisce("quartiere/" + id, 1, (at, y) -> new Pieces().add(pezzo, at.x(), hung ? y + 1 : y, at.z(), f.verso())));
		out.add(insegna(f, 2).oppure(insegna(f, 3))); // over the lamp, where beside the door there is no room
		if (!altro.isEmpty()) {
			out.add(f.allestisce("quartiere/" + id + "/altro", 2, (at, y) -> new Pieces().add(altro, at.x(), y, at.z(), f.verso())));
		}
		return out;
	}
}
