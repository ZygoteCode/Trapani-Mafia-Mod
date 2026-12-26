package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The bookings (phase 27 [OS-35]): what can be booked, how long one waits for it by the letter the doctor has written, where, at what price; the private surgery, which is sooner and costs more. The days are
 * those of the game, much shorter than the true ones. The numbers are in {@code sanita/territorio.json}. Pure.
 */
public final class Cup {
	/** How soon: at once, soon, when there is a place, some day. */
	public enum Classe {
		U, B, D, P;

		public String key() {
			return "trapani_mafia.cup.classe." + name().toLowerCase(Locale.ROOT);
		}

		int[] giorni() {
			JsonArray a = Territorio.di("cup").getAsJsonObject("classi").getAsJsonArray(name());
			return new int[] {a.get(0).getAsInt(), a.get(1).getAsInt()};
		}

		static Classe di(String s) {
			for (Classe c : values()) {
				if (c.name().equals(s)) {
					return c;
				}
			}
			return P;
		}
	}

	/** Something one can book: for which kinds of trouble it is the check afterwards, in which hospitals it is done, how much longer than the others one waits for it. */
	public record Servizio(String id, List<String> reti, List<String> presidi, int attesa) {
		public String key() {
			return "trapani_mafia.cup.servizio." + id;
		}

		boolean esame() {
			return id.equals("ecografia");
		}
	}

	/** What the doctor has written: what for, how soon, when. */
	public record Impegnativa(String servizio, String classe, long giorno) {
		public static final Codec<Impegnativa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("servizio").forGetter(Impegnativa::servizio), Codec.STRING.fieldOf("classe").forGetter(Impegnativa::classe), Codec.LONG.fieldOf("giorno").forGetter(Impegnativa::giorno)).apply(i, Impegnativa::new));
	}

	/** A place that has been booked; {@code presidio} empty for the private surgery; {@code detto} how many reminders have been given. */
	public record Prenotazione(String servizio, String presidio, long giorno, double ora, int detto) {
		public static final Codec<Prenotazione> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("servizio").forGetter(Prenotazione::servizio), Codec.STRING.fieldOf("presidio").forGetter(Prenotazione::presidio), Codec.LONG.fieldOf("giorno").forGetter(Prenotazione::giorno),
				Codec.DOUBLE.fieldOf("ora").forGetter(Prenotazione::ora), Codec.INT.optionalFieldOf("detto", 0).forGetter(Prenotazione::detto)).apply(i, Prenotazione::new));

		public boolean privata() {
			return presidio.isEmpty();
		}

		/** How many hours are left; less than nothing when it has passed. */
		double manca(long day, double hour) {
			return (giorno - day) * 24 + ora - hour;
		}
	}

	/** What the clerk offers: where, when, for how much. */
	public record Offerta(String presidio, long giorno, double ora, long prezzo) {
	}

	private static List<Servizio> all;

	private Cup() {
	}

	private static List<String> parole(JsonArray a) {
		List<String> out = new ArrayList<>();
		a.forEach(e -> out.add(e.getAsString()));
		return List.copyOf(out);
	}

	public static synchronized List<Servizio> servizi() {
		if (all == null) {
			List<Servizio> out = new ArrayList<>();
			for (JsonElement e : Territorio.di("cup").getAsJsonArray("servizi")) {
				JsonObject o = e.getAsJsonObject();
				out.add(new Servizio(o.get("id").getAsString(), parole(o.getAsJsonArray("reti")), parole(o.getAsJsonArray("presidi")), o.get("attesa").getAsInt()));
			}
			all = List.copyOf(out);
		}
		return all;
	}

	public static Servizio servizio(String id) {
		return servizi().stream().filter(s -> s.id.equals(id)).findFirst().orElse(null);
	}

	/** Which check follows a trouble that has been looked after; null when none does. */
	public static Servizio controllo(Condizione c) {
		return c == null || c.livello() > 3 ? null : servizi().stream().filter(s -> s.reti.contains(c.rete())).findFirst().orElse(null);
	}

	/** The first day with a place, from tomorrow on: never on a holiday, never later than the letter allows but for who has let one go by without a word. */
	static long primo(Servizio s, Classe c, String presidio, long day, int saltate) {
		int[] span = c.giorni();
		long week = Math.floorDiv(day, 3);
		int wide = span[1] - span[0] + 1, wait = span[0] + (int) Math.floorMod(CityHash.mix((s.id + presidio + c).hashCode() * 31L + week), (long) wide) + (c == Classe.D || c == Classe.P ? s.attesa : 0);
		long out = day + Math.min(wait, span[1] + (c == Classe.D || c == Classe.P ? s.attesa : 0)) + 2L * Math.min(3, saltate);
		while (!Territorio.feriale(out)) {
			out++;
		}
		return out;
	}

	private static double ora(Servizio s, String presidio, long day) {
		return 8.5 + 0.5 * Math.floorMod(CityHash.mix((s.id + presidio).hashCode() * 17L + day), 9L);
	}

	public static long ticket() {
		return Territorio.di("cup").get("ticket").getAsLong();
	}

	/** Whether who has so little does not pay. */
	public static boolean esente(long cents) {
		return cents < Territorio.di("cup").get("esente_sotto").getAsLong();
	}

	/** What the clerk says: the nearest hospital that does it, another where it is sooner, the private surgery. */
	public static List<Offerta> offerte(Servizio s, Classe c, double x, double z, long day, int saltate, boolean free) {
		List<Offerta> out = new ArrayList<>();
		List<Presidio> there = Presidio.tutti().stream().filter(p -> s.presidi.contains(p.id())).sorted(Comparator.comparingDouble(p -> Math.hypot(p.x() - x, p.z() - z))).toList();
		long price = free ? 0 : ticket();
		for (Presidio p : there) {
			long when = primo(s, c, p.id(), day, saltate);
			if (out.isEmpty() || out.size() == 1 && when < out.getFirst().giorno) {
				out.add(new Offerta(p.id(), when, ora(s, p.id(), when), price));
			}
		}
		if (!s.esame()) {
			long next = day + 1;
			while (!Territorio.feriale(next)) {
				next++;
			}
			out.add(new Offerta("", next, 16 + 0.5 * Math.floorMod(CityHash.mix(s.id.hashCode() + day), 5L), Territorio.di("cup").get("privato").getAsLong()));
		}
		return List.copyOf(out);
	}

	/** Whether it is time to be there: from a couple of hours before to a little after. */
	static boolean adesso(Prenotazione p, long day, double hour) {
		double left = p.manca(day, hour);
		return left <= Territorio.numero("cup", "anticipo") && left >= -Territorio.numero("cup", "ritardo");
	}

	static boolean persa(Prenotazione p, long day, double hour) {
		return p.manca(day, hour) < -Territorio.numero("cup", "ritardo");
	}

	/** Which of the surgeries of the ground floor a service has, from 0. */
	static int stanza(String servizio) {
		for (int k = 0; k < servizi().size(); k++) {
			if (servizi().get(k).id.equals(servizio)) {
				return k;
			}
		}
		return 0;
	}
}
