package it.trapanimafia.silvestro;

import it.trapanimafia.silvestro.Catalogo.Prodotto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/**
 * What one sees and hears of each thing, moment by moment, from when its fuse has gone (phase 31 [CB-7, CB-8, CB-41]): the same for everybody who looks, because it follows from the thing and from a number. The screen draws it, the town
 * is startled by it, the tests read it. Pure.
 */
public final class Regia {
	public enum Cosa {
		/** Sparks that well up, for so long: {@code forza} is how high. */
		GETTO,
		/** Sparks that fly round, from something that turns. */
		GIRO,
		/** A bang: {@code forza} from 1 to 5. */
		BOTTO,
		/** The dull knock with which something leaves the ground. */
		TONFO,
		/** A light on the walls: {@code forza} up to 15. Never more than three in a second. */
		LAMPO,
		/** A ball of light that goes up: {@code forza} is how far, {@code dura} how long it takes. */
		PALLA,
		/** A flower in the sky: {@code forza} is how wide. */
		FIORE,
		/** Smoke: {@code forza} from 1 to 3; of its colour, when it has one. */
		FUMO,
		/** A whistle that goes up, and the frying of the sparks. */
		SIBILO, SFRIGOLIO,
		CORIANDOLI,
		/** A small light that rolls on the ground. */
		LUME
	}

	/** Something that happens: at which tick, where from the place it stands, of which colour, how much, for how long. */
	public record Evento(int tick, Cosa cosa, double x, double y, double z, int colore, double forza, int dura) {
	}

	/** Two flashes are never nearer than this: less than three in a second, for whoever cannot stand them [CB-12]. */
	static final int TRA_LAMPI = 7;

	private Regia() {
	}

	private static int tick(double seconds) {
		return (int) Math.round(seconds * 20);
	}

	private static int colore(Prodotto p, int k) {
		return p.colori().get(Math.floorMod(k, p.colori().size()));
	}

	/** How long it all lasts, from the first light to the last. */
	public static int dura(Prodotto p) {
		return di(p, 0).stream().mapToInt(e -> e.tick + Math.max(1, e.dura)).max().orElse(1);
	}

	/** All that happens, in its order. */
	public static List<Evento> di(Prodotto p, long seme) {
		List<Evento> out = new ArrayList<>();
		SplittableRandom r = new SplittableRandom(seme * 31 + p.id().hashCode());
		int end = tick(p.dura());
		switch (p.famiglia()) {
			case STELLINA, BENGALA, PIOGGIA -> {
				for (int k = 0; k < p.colori().size(); k++) { // one colour after the other
					int from = end * k / p.colori().size();
					out.add(new Evento(from, Cosa.GETTO, 0, 0, 0, colore(p, k), p.famiglia() == Catalogo.Famiglia.PIOGGIA ? 1 : 0.5, end * (k + 1) / p.colori().size() - from));
				}
				out.add(new Evento(0, Cosa.SFRIGOLIO, 0, 0, 0, 0, 0.4, end));
				fumo(out, p, end, 40);
			}
			case FONTANA -> {
				int parts = Math.max(3, p.colori().size() * 2);
				for (int k = 0; k < parts; k++) { // it swells, stays, and sinks
					int from = end * k / parts;
					double high = p.alto() * (k == 0 ? 0.6 : k == parts - 1 ? 0.45 : 1);
					out.add(new Evento(from, Cosa.GETTO, 0, 0.3, 0, colore(p, k), high, end * (k + 1) / parts - from));
				}
				out.add(new Evento(0, Cosa.SFRIGOLIO, 0, 0.3, 0, 0, 0.5 + p.alto() * 0.1, end));
				fumo(out, p, end, 30);
			}
			case TROTTOLA, GIRANDOLA -> {
				double y = p.famiglia() == Catalogo.Famiglia.GIRANDOLA ? 1.5 : 0.1;
				for (int k = 0; k < p.colori().size(); k++) {
					int from = end * k / p.colori().size();
					out.add(new Evento(from, Cosa.GIRO, 0, y, 0, colore(p, k), y > 1 ? 1 : 0.6, end * (k + 1) / p.colori().size() - from));
				}
				out.add(new Evento(0, Cosa.SFRIGOLIO, 0, y, 0, 0, 0.7, end));
				fumo(out, p, end, 40);
			}
			case PALLINE -> {
				for (int k = 0; k < p.pezzi(); k++) {
					double a = k * Math.PI * 2 / p.pezzi() + r.nextDouble();
					out.add(new Evento(k * 3, Cosa.LUME, Math.cos(a), 0.1, Math.sin(a), colore(p, k), 0.8 + r.nextDouble(), end - k * 3));
				}
			}
			case GRILLI -> out.add(new Evento(0, Cosa.BOTTO, 0, 0.05, 0, colore(p, 0), 1, 0));
			case CORIANDOLI -> {
				out.add(new Evento(0, Cosa.BOTTO, 0, 1.2, 0, 0, 1, 0));
				for (int k = 0; k < p.colori().size(); k++) {
					out.add(new Evento(0, Cosa.CORIANDOLI, 0, 1.2, 0, colore(p, k), p.alto(), 40));
				}
			}
			case FUMO -> out.add(new Evento(0, Cosa.FUMO, 0, 0.3, 0, colore(p, 0), p.fumo(), end));
			case SALTARELLO -> {
				double x = 0, z = 0;
				for (int k = 0; k < p.colpi(); k++) { // it goes where it likes, but never far
					x = Math.clamp(x + r.nextDouble(-0.9, 0.9), -1.6, 1.6);
					z = Math.clamp(z + r.nextDouble(-0.9, 0.9), -1.6, 1.6);
					int at = tick(k * p.ogni());
					out.add(new Evento(at, Cosa.BOTTO, x, 0.3, z, colore(p, k), p.botto(), 0));
					out.add(new Evento(at, Cosa.GETTO, x, 0.1, z, colore(p, k), 0.6, 4));
				}
				lampi(out, p);
			}
			case RAFFICA -> {
				for (int k = 0; k < p.colpi(); k++) {
					double along = (k / (double) p.colpi() - 0.5) * 1.4;
					out.add(new Evento(tick(k * p.ogni()), Cosa.BOTTO, along, 0.1, r.nextDouble(-0.15, 0.15), colore(p, k), k == p.colpi() - 1 ? p.botto() + 1 : p.botto(), 0));
				}
				lampi(out, p);
				fumo(out, p, tick(p.colpi() * p.ogni()), 12);
			}
			case PETARDO -> {
				out.add(new Evento(0, Cosa.BOTTO, 0, 0.2, 0, colore(p, 0), p.botto(), 0));
				lampi(out, p);
				out.add(new Evento(1, Cosa.FUMO, 0, 0.4, 0, 0xE6E4DE, p.fumo(), 10 + 6 * p.fumo()));
			}
			case MOSCONE -> {
				out.add(new Evento(0, Cosa.SIBILO, 0, 0.2, 0, 0, 0.7, end));
				out.add(new Evento(0, Cosa.PALLA, 0, 0.2, 0, colore(p, 0), p.alto(), end));
				out.add(new Evento(0, Cosa.GIRO, 0, 0.2, 0, colore(p, 1), 0.5, end));
				out.add(new Evento(end, Cosa.FIORE, 0, p.alto(), 0, colore(p, 1), 1.2, 16));
			}
			case CANDELA -> {
				for (int k = 0; k < p.colpi(); k++) {
					colpo(out, p, tick(k * p.ogni()), k, r.nextDouble(-0.6, 0.6), r.nextDouble(-0.6, 0.6), 16, 1.4, p.botto(), r);
				}
				fumo(out, p, tick(p.colpi() * p.ogni()), 50);
			}
			case RAZZO -> {
				int up = 14 + p.alto() / 2;
				out.add(new Evento(0, Cosa.SIBILO, 0, 0.6, 0, 0, 1, up));
				colpo(out, p, 0, 0, r.nextDouble(-2, 2), r.nextDouble(-2, 2), up, 2.4 + p.botto(), p.botto(), r);
				lampi(out, p);
			}
			case BATTERIA -> {
				for (int k = 0; k < p.colpi(); k++) {
					// from left to right and back, a little wider as it goes on; the last row all together
					boolean last = k >= p.colpi() - 5;
					int at = tick((last ? p.colpi() - 5 : k) * p.ogni()) + (last ? 2 * (k - p.colpi() + 5) : 0);
					double way = Math.sin(k * 0.9) * (2 + 3.0 * k / p.colpi()) + (last ? (k - p.colpi() + 3) * 2.2 : 0);
					colpo(out, p, at, k, way, r.nextDouble(-1.5, 1.5), 16 + p.alto() / 6, 2.6 + p.botto() * 0.7 + (last ? 1 : 0), Math.max(1, p.botto() - (last ? 0 : 1)), r);
				}
				lampi(out, p);
				fumo(out, p, tick(p.colpi() * p.ogni()), 24);
			}
		}
		out.sort(Comparator.comparingInt(Evento::tick));
		return List.copyOf(out);
	}

	/** One shot: the knock on the ground, the light that goes up, the flower; and its bang, when it has one. */
	private static void colpo(List<Evento> out, Prodotto p, int at, int k, double x, double z, int up, double wide, int bang, SplittableRandom r) {
		double high = p.alto() * r.nextDouble(0.88, 1.04);
		out.add(new Evento(at, Cosa.TONFO, 0, 0.4, 0, 0, p.famiglia() == Catalogo.Famiglia.BATTERIA ? 1 : 0.5, 0));
		out.add(new Evento(at, Cosa.PALLA, x, 0.4, z, colore(p, k), high, up));
		out.add(new Evento(at + up, Cosa.FIORE, x, high, z, colore(p, k), wide, 24));
		if (bang > 0) {
			out.add(new Evento(at + up, Cosa.BOTTO, x, high, z, colore(p, k), bang, 0));
		}
	}

	/** The smoke it leaves while it goes. */
	private static void fumo(List<Evento> out, Prodotto p, int end, int every) {
		for (int t = every / 2; p.fumo() > 0 && t < end; t += every) {
			out.add(new Evento(t, Cosa.FUMO, 0, 0.5, 0, 0xE6E4DE, p.fumo(), every));
		}
	}

	/** A light on the walls with every bang, but never two too near one another. */
	private static void lampi(List<Evento> out, Prodotto p) {
		List<Evento> bangs = out.stream().filter(e -> e.cosa == Cosa.BOTTO).sorted(Comparator.comparingInt(Evento::tick)).toList();
		int last = Integer.MIN_VALUE / 2;
		for (Evento e : bangs) {
			if (e.tick - last >= TRA_LAMPI) {
				last = e.tick;
				out.add(new Evento(e.tick, Cosa.LAMPO, e.x, e.y, e.z, e.colore, p.luce(), 3));
			}
		}
	}

	/** How many cardboard tubes and scraps it leaves on the ground [CB-34]: none is of those one holds. */
	public static int resti(Prodotto p) {
		return switch (p.famiglia()) {
			case STELLINA, BENGALA, PIOGGIA, GRILLI, PALLINE -> 0;
			case BATTERIA -> 2 + p.colpi() / 20;
			case CORIANDOLI, RAFFICA -> 2;
			default -> 1;
		};
	}
}
