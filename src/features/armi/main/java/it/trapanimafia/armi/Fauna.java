package it.trapanimafia.armi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.realestate.compra.Disegno;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The animals of the country as the module knows them (phase 29 [AR-8, AR-23]): which may be hunted, which only in a team, which nobody touches; where they live and when they are about; their plate, drawn by us. Pure. */
final class Fauna {
	enum Stato {
		CACCIABILE, SQUADRA, TUTELATA;

		boolean siCaccia() {
			return this != TUTELATA;
		}

		String key() {
			return "trapani_mafia.armi.fauna.stato." + name().toLowerCase(Locale.ROOT);
		}
	}

	/** How one lives: on the ground, on the trees, in the sky, on four legs; those of the salt pans are there already. */
	enum Vita {
		TERRA, ALBERO, CIELO, PELO, ALTROVE
	}

	/** @param da the months it is about, {@code a} the last of them; {@code pochi} how many together, {@code tanti} at the most; {@code fuga} how near one gets; {@code verso} its voice, or nothing */
	record Specie(String id, boolean uccello, Stato stato, List<String> habitat, String ore, int da, int a, int pochi, int tanti, double fuga, Vita vita, String verso) {
		/** Whether it is about in a month. */
		boolean ora(int month) {
			return da <= a ? month >= da && month <= a : month >= da || month <= a;
		}

		/** How much it is about at an hour, 0 to 1. */
		double momento(double hour) {
			double dawn = Math.max(0, 1 - Math.abs(hour - 6.6) / 2.4), dusk = Math.max(0, 1 - Math.abs(hour - 17.4) / 1.8), day = hour > 6.5 && hour < 17.8 ? 1 : 0, night = hour > 19.2 || hour < 5 ? 1 : 0;
			return switch (ore) {
				case "alba" -> Math.max(Math.max(dawn, dusk * 0.8), day * 0.25);
				case "mattina" -> Math.max(dawn, hour > 6.5 && hour < 11.5 ? 1 : day * 0.45);
				case "notte" -> night;
				default -> day;
			};
		}

		String key() {
			return "trapani_mafia.armi.fauna." + id;
		}

		Component nome() {
			return Component.translatable(key());
		}
	}

	/** A coloured shape of a plate. */
	private record Pezzo(int colore, int[] punti) {
	}

	/** How wide and how high a plate is. */
	static final int LARGA, ALTA;
	private static final Map<String, Specie> SPECIE = new LinkedHashMap<>();
	private static final Map<String, List<Pezzo>> TAVOLE = new LinkedHashMap<>();

	static {
		for (JsonElement e : Dati.leggi("fauna").getAsJsonArray("specie")) {
			JsonObject o = e.getAsJsonObject();
			List<String> where = new ArrayList<>();
			o.getAsJsonArray("habitat").forEach(h -> where.add(h.getAsString()));
			String id = o.get("id").getAsString();
			SPECIE.put(id, new Specie(id, o.get("classe").getAsString().equals("uccello"), Stato.valueOf(o.get("stato").getAsString().toUpperCase(Locale.ROOT)), List.copyOf(where), o.get("ore").getAsString(),
					o.getAsJsonArray("mesi").get(0).getAsInt(), o.getAsJsonArray("mesi").get(1).getAsInt(), o.getAsJsonArray("gruppo").get(0).getAsInt(), o.getAsJsonArray("gruppo").get(1).getAsInt(), o.get("fuga").getAsDouble(),
					Vita.valueOf(o.get("vita").getAsString().toUpperCase(Locale.ROOT)), o.get("verso").getAsString()));
		}
		JsonObject plates = Dati.leggi("tavole");
		LARGA = plates.get("larga").getAsInt();
		ALTA = plates.get("alta").getAsInt();
		plates.getAsJsonObject("specie").entrySet().forEach(e -> {
			List<Pezzo> all = new ArrayList<>();
			for (JsonElement one : e.getValue().getAsJsonArray()) {
				JsonArray points = one.getAsJsonArray().get(1).getAsJsonArray();
				int[] p = new int[points.size()];
				for (int k = 0; k < p.length; k++) {
					p[k] = points.get(k).getAsInt();
				}
				all.add(new Pezzo(Integer.parseInt(one.getAsJsonArray().get(0).getAsString(), 16), p));
			}
			TAVOLE.put(e.getKey(), List.copyOf(all));
		});
	}

	private Fauna() {
	}

	static List<Specie> tutte() {
		return List.copyOf(SPECIE.values());
	}

	static Specie di(String id) {
		return SPECIE.get(id);
	}

	/** The plate of a species as a drawing for a page; {@code ombra} only its outline, all of one colour. */
	static Disegno tavola(String id, boolean shadow) {
		Disegno d = new Disegno(ALTA + 8);
		int x0 = (Disegno.LARGO - LARGA) / 2, y0 = 4;
		d.pieno(x0 - 6, 0, x0 + LARGA + 6, ALTA + 8, 0xF8F4E8).cornice(x0 - 6, 0, x0 + LARGA + 5, ALTA + 7, 0xB9AE92);
		for (Pezzo p : TAVOLE.getOrDefault(id, List.of())) {
			int[] moved = p.punti.clone();
			for (int k = 0; k < moved.length; k++) {
				moved[k] += k % 2 == 0 ? x0 : y0;
			}
			d.poligono(shadow ? 0x2E2A24 : p.colore, moved);
		}
		return d;
	}
}
