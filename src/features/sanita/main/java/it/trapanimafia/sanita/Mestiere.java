package it.trapanimafia.sanita;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One of the trades of the health service that a player may take up (phase 27 [OS-39…OS-42]): what one must have done before, whether there is an examination, what a shift is worth. Nothing in them asks for, or teaches, any medicine:
 * one keeps company, takes people from here to there, drives, decides who goes to the hospital. Kept in {@code sanita/mestieri.json}. Pure.
 *
 * @param dopo    the trades one comes from, with how many shifts: any one of them will do
 * @param lezioni the days of study, or the trial landings, before the first shift
 * @param paga    for a shift done well, in cents
 * @param quanti  how many things there are to do in a shift
 */
public record Mestiere(String id, Map<String, Integer> dopo, boolean esame, int lezioni, boolean certificato, boolean patente, long paga, int quanti, double dalle, double alle) {
	/** The three of the public service for the addictions (phase 30 [DD-32]). */
	public static final String ACCOGLIENZA = "accoglienza", EDUCATORE = "educatore", REFERENTE = "referente";
	public static final String OSS = "oss", INFERMIERE = "infermiere", SOCCORRITORE = "soccorritore", MEDICO = "medico", CHIRURGO = "chirurgo", BORDO = "bordo", PILOTA = "pilota";

	private static List<Mestiere> all;

	public static synchronized List<Mestiere> tutti() {
		if (all == null) {
			List<Mestiere> out = new ArrayList<>();
			for (JsonElement e : Dati.leggi("mestieri").getAsJsonArray("mestieri")) {
				JsonObject o = e.getAsJsonObject();
				Map<String, Integer> from = new LinkedHashMap<>();
				o.getAsJsonObject("dopo").entrySet().forEach(v -> from.put(v.getKey(), v.getValue().getAsInt()));
				out.add(new Mestiere(o.get("id").getAsString(), Map.copyOf(from), o.get("esame").getAsBoolean(), o.get("lezioni").getAsInt(), o.get("certificato").getAsBoolean(), o.get("patente").getAsBoolean(), o.get("paga").getAsLong(), o.get("quanti").getAsInt(),
						o.get("dalle").getAsDouble(), o.get("alle").getAsDouble()));
			}
			all = List.copyOf(out);
		}
		return all;
	}

	public static Mestiere di(String id) {
		return tutti().stream().filter(m -> m.id.equals(id)).findFirst().orElse(null);
	}

	static int regola(String name) {
		return Dati.leggi("mestieri").get(name).getAsInt();
	}

	public String key() {
		return "trapani_mafia.mestiere." + id;
	}

	/** Whether it is done in the wards; at the wheel; on the helicopter. */
	public boolean corsia() {
		return id.equals(OSS) || id.equals(INFERMIERE);
	}

	public boolean strada() {
		return id.equals(SOCCORRITORE) || id.equals(MEDICO);
	}

	public boolean volo() {
		return id.equals(BORDO) || id.equals(PILOTA);
	}

	/** Whether one listens to people at the public service for the addictions. */
	public boolean servizio() {
		return id.equals(ACCOGLIENZA) || id.equals(EDUCATORE) || id.equals(REFERENTE);
	}

	/** What a shift is paid by how it went, from 0 to 100: a little less than the whole of it when badly, a little more when well. */
	public long paga(int voto) {
		return Math.round(paga * (0.7 + 0.4 * Math.clamp(voto, 0, 100) / 100.0));
	}
}
