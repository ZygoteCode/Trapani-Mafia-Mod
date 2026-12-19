package it.trapanimafia.events.processioni;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the vare of a procession are, tick by tick. The real Misteri walk for eighteen hours along five kilometres: at the clock of the game
 * nobody could follow them on foot. So where nobody sees them they are where the timetable wants them; where somebody does, they walk at the
 * pace of who carries a ton on the shoulders, stop, are put down and lifted again at the strokes of the clapper, turn to thank a shop of their
 * guild; and they make up for the time when one is gone. No vara ever passes the one before it, and none appears before somebody's eyes.
 * Pure: the world asks it, and does what it says.
 */
public final class Corteo {
	/** What a vara is doing. */
	public enum Stato {
		/** Still in church, or back in it. */
		CHIESA,
		/** Walks, swaying. */
		PASSO,
		/** Put down on its trestles for a while. */
		SOSTA,
		/** Turned to a shop of its guild, swaying where it is. */
		VUTATA,
		/** Put down for the night, or for a prayer. */
		RIPOSO
	}

	/** Who could see a point of the way, and the point beyond which a vara that nobody sees must not jump. */
	@FunctionalInterface
	public interface Vista {
		boolean sees(double x, double z);
	}

	/** What is heard from a vara in a tick. */
	public enum Segno {
		/** A stroke of the clapper: down, or under the poles. */
		COLPO,
		/** The second stroke: it is lifted. */
		AISATA
	}

	/** How fast one walks under a vara, in blocks to the tick, and how much faster when they are late. */
	public static final double PACE = 0.05, LATE = 0.085;
	/** From one vara to the next, walking and resting. */
	public static final double GAP = 19, CLOSE = 9;
	private static final int STOP = 220, TURN = 260;
	/** What is left of a stop when they get under the poles, and when they lift it. */
	private static final int UNDER = 56, LIFT = 26;

	/** One of them. */
	public static final class Vara {
		public final Gruppo gruppo;
		private final int number;
		private final List<Percorso.Saluto> saluti;
		private double way = -1;
		private Stato stato = Stato.CHIESA;
		private int left, greeted;
		private double next;
		private boolean seen, home;
		private Segno segno;

		private Vara(Gruppo gruppo, int number, List<Percorso.Saluto> saluti) {
			this.gruppo = gruppo;
			this.number = number;
			this.saluti = saluti;
			next = stretch();
		}

		/** How far it goes before it is put down: not the same for all, nor every time. */
		private double stretch() {
			long h = (number * 0x9E3779B97F4A7C15L ^ (long) (Math.max(0, way) * 4)) * 0xBF58476D1CE4E5B9L;
			return Math.max(0, way) + 34 + Math.floorMod(h >>> 17, 30L);
		}

		public int number() {
			return number;
		}

		/** Blocks from the start. */
		public double way() {
			return way;
		}

		public Stato stato() {
			return stato;
		}

		/** Whether it is in the streets. */
		public boolean out() {
			return stato != Stato.CHIESA;
		}

		public boolean home() {
			return home;
		}

		/** Whether somebody could see it in the last tick. */
		public boolean seen() {
			return seen;
		}

		/** Lifted on the shoulders, and not on its trestles. */
		public boolean lifted() {
			return stato == Stato.PASSO || stato == Stato.VUTATA || stato == Stato.SOSTA && left <= LIFT;
		}

		/** Who carries it is under the poles. */
		public boolean manned() {
			return lifted() || stato == Stato.SOSTA && left <= UNDER;
		}

		/** The shop it is turned to, or null. */
		public Percorso.Saluto greets() {
			return stato == Stato.VUTATA ? saluti.get(greeted) : null;
		}

		/** How far it has turned to it, 0 to 1 and back. */
		public double turned() {
			int gone = TURN - left;
			return stato != Stato.VUTATA ? 0 : smooth(Math.min(1, Math.min(gone, left) / 50.0));
		}

		/** What is heard from it now, once. */
		public Segno segno() {
			Segno s = segno;
			segno = null;
			return s;
		}
	}

	private static double smooth(double t) {
		return t * t * (3 - 2 * t);
	}

	private final Percorso percorso;
	private final Orario orario;
	private final List<Vara> vare = new ArrayList<>();

	public Corteo(Percorso percorso, Orario orario, List<Gruppo> gruppi, java.util.function.Function<Gruppo, List<Percorso.Saluto>> saluti) {
		this.percorso = percorso;
		this.orario = orario;
		for (Gruppo g : gruppi) {
			vare.add(new Vara(g, vare.size(), saluti.apply(g)));
		}
	}

	public List<Vara> vare() {
		return vare;
	}

	public Percorso percorso() {
		return percorso;
	}

	public Orario orario() {
		return orario;
	}

	private double due(Vara v, double hour) {
		return orario.due(v.number, hour, percorso.length(), percorso.rest(), CLOSE);
	}

	/** Puts every vara where the timetable wants it, whoever is looking: at the beginning, and when the clock has jumped. */
	public void place(double hour) {
		for (Vara v : vare) {
			double due = due(v, hour);
			v.way = due;
			v.home = due >= percorso.length() - 0.01;
			v.stato = due < 0 || v.home ? Stato.CHIESA : orario.resting(v.number, hour) && due >= rest(v) - 0.5 ? Stato.RIPOSO : Stato.PASSO;
			v.left = 0;
			v.segno = null;
			v.greeted = 0;
			while (v.greeted < v.saluti.size() && v.saluti.get(v.greeted).way() <= v.way) {
				v.greeted++;
			}
			v.next = v.stretch();
		}
	}

	private double rest(Vara v) {
		return percorso.rest() < 0 ? Double.MAX_VALUE : Math.max(0, percorso.rest() - v.number * CLOSE);
	}

	/** Whether the last vara is back in church. */
	public boolean over() {
		for (Vara v : vare) {
			if (!v.home) {
				return false;
			}
		}
		return true;
	}

	/** One tick. The hour is counted from the midnight of the day on which it left. */
	public void tick(double hour, long now, Vista vista) {
		Vara before = null;
		for (Vara v : vare) {
			double limit = before == null || before.home ? percorso.length() : before.stato == Stato.CHIESA ? -1 : before.way - (orario.resting(v.number, hour) || before.stato == Stato.RIPOSO ? CLOSE : GAP);
			if (!v.home) {
				double due = due(v, hour);
				double[] at = percorso.point(Math.max(0, v.way), 0);
				v.seen = v.out() && vista.sees(at[0], at[1]);
				if (v.seen) {
					walk(v, limit, due, hour);
				} else if ((now + v.number) % 10 == 0) {
					jump(v, limit, due, hour, vista);
				}
			}
			before = v;
		}
	}

	/** Somebody sees it: it goes at the pace of who carries it. */
	private void walk(Vara v, double limit, double due, double hour) {
		double length = percorso.length(), late = due - v.way;
		switch (v.stato) {
			case SOSTA -> {
				v.left--;
				if (v.left == UNDER) {
					v.segno = Segno.COLPO;
				} else if (v.left == LIFT) {
					v.segno = Segno.AISATA;
				} else if (v.left <= 0) {
					v.stato = Stato.PASSO;
					v.next = v.stretch();
				}
			}
			case VUTATA -> {
				if (--v.left <= 0) {
					v.stato = Stato.PASSO;
					v.greeted++;
				}
			}
			case RIPOSO -> {
				if (!orario.resting(v.number, hour)) {
					v.stato = Stato.SOSTA; // up again, at the two strokes
					v.left = UNDER + 1;
				}
			}
			case PASSO -> {
				// the others walk on: one that is far ahead of its hour waits for it
				double pace = late > 90 ? LATE : PACE;
				double to = Math.min(v.way + pace, limit);
				if (v.way < rest(v) && to >= rest(v) && orario.resting(v.number, hour)) {
					v.way = rest(v);
					rests(v, Stato.RIPOSO, 0);
					return;
				}
				if (v.greeted < v.saluti.size() && to >= v.saluti.get(v.greeted).way() && v.way <= v.saluti.get(v.greeted).way() + 1) {
					v.stato = Stato.VUTATA;
					v.left = TURN;
					return;
				}
				if (to >= length) {
					v.way = length;
					v.home = true;
					v.stato = Stato.CHIESA;
					return;
				}
				boolean blocked = to <= v.way + 1e-9;
				// it is put down now and then, and when the one before has stopped; not at the door of the church
				if ((v.way >= v.next && late < 200 || blocked) && v.way > 12 && v.way < length - 14) {
					rests(v, Stato.SOSTA, STOP + Math.floorMod(v.number * 37 + (int) v.way, 80));
					return;
				}
				v.way = Math.max(v.way, to);
				while (v.greeted < v.saluti.size() && v.saluti.get(v.greeted).way() < v.way - 1) {
					v.greeted++;
				}
			}
			default -> {
			}
		}
	}

	private static void rests(Vara v, Stato how, int ticks) {
		v.stato = how;
		v.left = ticks;
		v.segno = Segno.COLPO;
	}

	/** Nobody sees it: it goes where the timetable wants it, and no further than where somebody would see it come. */
	private void jump(Vara v, double limit, double due, double hour, Vista vista) {
		double to = Math.min(due, limit), length = percorso.length();
		if (to < 0 || to <= v.way) {
			if (v.out() && orario.resting(v.number, hour) && v.way >= rest(v) - 0.5) {
				v.stato = Stato.RIPOSO;
			}
			return;
		}
		if (!v.out()) {
			v.way = 0;
			v.stato = Stato.PASSO;
		}
		while (v.way < to) {
			v.way = Math.min(to, v.way + 4);
			double[] p = percorso.point(v.way, 0);
			if (vista.sees(p[0], p[1])) {
				break;
			}
		}
		while (v.greeted < v.saluti.size() && v.saluti.get(v.greeted).way() < v.way - 1) {
			v.greeted++;
		}
		v.next = v.stretch();
		v.home = v.way >= length - 0.01;
		v.stato = v.home ? Stato.CHIESA : orario.resting(v.number, hour) && v.way >= rest(v) - 0.5 ? Stato.RIPOSO : Stato.PASSO;
	}
}
