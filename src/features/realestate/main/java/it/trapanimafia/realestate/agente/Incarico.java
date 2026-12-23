package it.trapanimafia.realestate.agente;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.realestate.compra.Acquisto.Casa;
import it.trapanimafia.realestate.compra.Immobile;
import it.trapanimafia.realestate.compra.Immobile.Difetto;
import it.trapanimafia.realestate.compra.Immobile.Stato;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * One home to be sold for somebody (phase 21 [CI-35, CI-36]): one goes and looks at it, says a price, chooses to whom to show it, tells them what is wrong or does not, and meets them before the door.
 * Pure.
 *
 * @param stima   the price one has put on it, in cents
 * @param cliente which of the three, from 0, or -1
 * @param sincero whether one has told them what is wrong with it
 */
public record Incarico(Casa casa, Fase fase, long preso, long stima, int cliente, boolean sincero, double visita, int visite) {
	public enum Fase {
		SOPRALLUOGO, STIMA, CLIENTE, VISITA
	}

	/** What somebody looks for. */
	public enum Voglia {
		/** Room for the children. */
		SPAZIO,
		/** No stairs. */
		PIANO_BASSO,
		/** Bills that are not frightening. */
		CLASSE,
		/** To move in tomorrow. */
		PRONTA,
		/** To sleep at night. */
		SILENZIO,
		/** Something to mend, with little money. */
		OCCASIONE;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Somebody who looks for a home: the number of the name, the money, the two things they want. */
	public record Cliente(int nome, long budget, Voglia prima, Voglia seconda) {
	}

	public enum Esito {
		COMPRA, CI_PENSA, TROPPO_CARA, NON_FA_PER_ME
	}

	static final Codec<Incarico> CODEC = RecordCodecBuilder.create(i -> i.group(Casa.CODEC.fieldOf("casa").forGetter(Incarico::casa), Codec.STRING.xmap(Fase::valueOf, Fase::name).fieldOf("fase").forGetter(Incarico::fase), Codec.LONG.fieldOf("preso").forGetter(Incarico::preso),
			Codec.LONG.optionalFieldOf("stima", 0L).forGetter(Incarico::stima), Codec.INT.optionalFieldOf("cliente", -1).forGetter(Incarico::cliente), Codec.BOOL.optionalFieldOf("sincero", true).forGetter(Incarico::sincero),
			Codec.DOUBLE.optionalFieldOf("visita", 0.0).forGetter(Incarico::visita), Codec.INT.optionalFieldOf("visite", 0).forGetter(Incarico::visite)).apply(i, Incarico::new));

	/** Within how many days a home is to be sold; the share of the agent, in hundredths; the prices to choose from, in hundredths of the right one, in an order that changes. */
	public static final int DURATA = 12, PROVVIGIONE = 3;
	private static final int[] PREZZI = {78, 90, 101, 118};
	static final int NOMI = 12;

	public static Incarico nuovo(Casa home, long day) {
		return new Incarico(home, Fase.SOPRALLUOGO, day, 0, -1, true, 0, 0);
	}

	public Immobile immobile() {
		return casa.immobile();
	}

	private SplittableRandom rng(int salt) {
		return new SplittableRandom(CityHash.mix(casa.key().hashCode() * 0x5DEECE66DL ^ casa.giorno() * 7_919L ^ salt));
	}

	/** What a home of the right price would cost, the faults that one sees counted. */
	public long giusto() {
		Immobile h = immobile();
		double k = 1;
		for (Difetto d : h.visibili()) {
			k -= d.sconto;
		}
		return Math.round(h.prezzo() * k / 1_000) * 1_000;
	}

	/** The four prices one may say. */
	public List<Long> prezzi() {
		List<Integer> left = new ArrayList<>(List.of(0, 1, 2, 3));
		SplittableRandom r = rng(1);
		List<Long> out = new ArrayList<>();
		while (!left.isEmpty()) {
			out.add(Math.round(giusto() * PREZZI[left.remove(r.nextInt(left.size()))] / 100.0 / 1_000) * 1_000);
		}
		return out;
	}

	/** How far the price one has said is from the right one, in hundredths, more or less. */
	public int scarto() {
		return (int) Math.round((stima - giusto()) * 100.0 / giusto());
	}

	/** Who is looking for a home these days; one of them, at least, for this one. */
	public List<Cliente> clienti() {
		SplittableRandom r = rng(2);
		List<Cliente> out = new ArrayList<>();
		int right = r.nextInt(3), first = r.nextInt(NOMI);
		List<Voglia> good = new ArrayList<>(), bad = new ArrayList<>();
		for (Voglia v : Voglia.values()) {
			(piace(v) ? good : bad).add(v);
		}
		for (int k = 0; k < 3; k++) {
			List<Voglia> from = new ArrayList<>(k == right && !good.isEmpty() ? good : r.nextInt(3) == 0 || bad.size() < 2 ? List.of(Voglia.values()) : bad);
			Voglia a = from.remove(r.nextInt(from.size())), b = from.isEmpty() ? a : from.get(r.nextInt(from.size()));
			double money = k == right ? 1.04 + r.nextInt(14) / 100.0 : 0.8 + r.nextInt(50) / 100.0;
			out.add(new Cliente((first + k * 5) % NOMI, Math.round(giusto() * money / 10_000) * 10_000, a, b));
		}
		return out;
	}

	/** Whether the home gives somebody what they look for. */
	public boolean piace(Voglia v) {
		Immobile h = immobile();
		return switch (v) {
			case SPAZIO -> h.metri() >= 85;
			case PIANO_BASSO -> h.piano() <= 1;
			case CLASSE -> h.classe() <= 'D';
			case PRONTA -> h.stato() == Stato.RISTRUTTURATO || h.stato() == Stato.BUONO && h.visibili().isEmpty();
			case SILENZIO -> !h.difetti().contains(Difetto.RUMORE);
			case OCCASIONE -> h.stato() == Stato.DA_RISTRUTTURARE || h.stato() == Stato.ABITABILE;
		};
	}

	public Incarico visto() {
		return new Incarico(casa, Fase.STIMA, preso, 0, -1, true, 0, visite);
	}

	public Incarico stima(long price) {
		return new Incarico(casa, Fase.CLIENTE, preso, price, -1, true, 0, visite);
	}

	/** Chooses to whom to show it, and what to tell; the visit is at the next hour there is. */
	public Incarico mostra(int who, boolean honest, double when) {
		return new Incarico(casa, Fase.VISITA, preso, stima, who, honest, when, visite + 1);
	}

	/** Nothing came of it: another client. */
	public Incarico ancora() {
		return new Incarico(casa, Fase.CLIENTE, preso, stima, -1, true, 0, visite);
	}

	public boolean attende(double now) {
		return fase == Fase.VISITA && now >= visita - 0.25 && now < visita + 2.5;
	}

	/** How the visit goes. Who is told the truth asks for a little less, and buys; who is not told buys more easily, and comes to know afterwards. */
	public Esito esito() {
		Cliente c = clienti().get(cliente);
		boolean faults = !immobile().visibili().isEmpty();
		long price = finale();
		if (price > c.budget) {
			return Esito.TROPPO_CARA;
		}
		int good = (piace(c.prima) ? 2 : 0) + (piace(c.seconda) ? 1 : 0) + (scarto() <= 3 ? 1 : 0) - (scarto() > 10 ? 2 : 0) - (faults && !sincero ? -1 : 0);
		return good >= 3 ? Esito.COMPRA : good == 2 ? Esito.CI_PENSA : Esito.NON_FA_PER_ME;
	}

	/** What it is sold for: with the faults on the table, four hundredths less. */
	public long finale() {
		return Math.round(stima * (sincero && !immobile().visibili().isEmpty() ? 0.96 : 1) / 1_000) * 1_000;
	}

	public long provvigione() {
		return finale() * PROVVIGIONE / 100;
	}

	/** What the city thinks of the agent after a sale: a home sold for what it is worth, the truth told. */
	public int stimaCitta() {
		int d = 4;
		if (!sincero && !immobile().visibili().isEmpty()) {
			d -= 14;
		}
		int off = Math.abs(scarto());
		return d - (off > 15 ? 5 : off > 6 ? 2 : -1);
	}
}
