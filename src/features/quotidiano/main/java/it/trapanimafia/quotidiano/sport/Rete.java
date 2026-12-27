package it.trapanimafia.quotidiano.sport;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Whatever is played over a net (phase 32 [NC3-102, NC3-107, NC3-109]): beach volleyball two against two, tennis one against one, padel two against two with the ball that stays alive off the glass. One motor and three rules
 * ({@link Regole}). A ball that comes has an appointment: where and when it will be at the right height for a gesture; whoever presses so that the hand gets there at that moment hits it well, and looks where it should go. The others are
 * moved by {@link #pensa}, who arrive late as often as they are not good. The net is at {@code u = 0}, each side has its own sign. Pure.
 */
public final class Rete {
	public enum Tipo {
		VOLLEY, TENNIS, PADEL
	}

	/**
	 * What changes from one to the other.
	 *
	 * @param mezzo   from the net to the end line, {@code largo} from the middle to the side line
	 * @param rete    how high the net is
	 * @param uomini  how many on each side
	 * @param tocchi  how many times a side may touch the ball before it goes over; nobody twice in a row
	 * @param rimbalzo whether the ball may touch the ground once; {@code sponde} whether it stays alive off the walls behind and beside, after that
	 * @param giochi  0: to {@link #PUNTI} points; otherwise so many games of fifteen, thirty, forty
	 */
	public record Regole(Tipo tipo, double mezzo, double largo, double rete, int uomini, int tocchi, boolean rimbalzo, boolean sponde, int giochi) {
		/** Those of a game on a court as large as it is, and not larger than the rules say. */
		public static Regole di(Tipo what, double mezzo, double largo) {
			return switch (what) {
				case VOLLEY -> new Regole(what, Math.min(8, mezzo), Math.min(4, largo), 2.3, 2, 3, false, false, 0);
				case TENNIS -> new Regole(what, Math.min(11.885, mezzo), Math.min(4.115, largo), 0.95, 1, 1, true, false, 2);
				case PADEL -> new Regole(what, Math.min(10, mezzo), Math.min(5, largo), 0.9, 2, 1, true, true, 2);
			};
		}
	}

	/** The points of a set of volleyball; one more than the other by two, or so many at the most. */
	public static final int PUNTI = 11, TETTO = 15;

	/** A way of hitting: how long it lasts, at which tick the hand is there, at which height the ball should be. */
	public enum Gesto {
		BAGHER(14, 5, 0.9), PALLEGGIO(12, 4, 2.0), SCHIACCIATA(24, 8, 2.75), BATTUTA(18, 6, 2.5), DRITTO(12, 4, 0.95), VOLEE(9, 3, 1.35), SMASH(16, 6, 2.35);

		public final int dura, contatto;
		public final double alta;

		Gesto(int dura, int contatto, double alta) {
			this.dura = dura;
			this.contatto = contatto;
			this.alta = alta;
		}
	}

	public enum Cosa {
		LANCIO, TOCCO, RIMBALZO, SPONDA, RETE, PUNTO, FALLO, FUORI, GIOCO, FISCHIO, A_VUOTO
	}

	/** Something that has happened: to whom (the number of an athlete, or of a side for the points), how well in hundredths. */
	public record Fatto(Cosa cosa, int chi, int quanto) {
	}

	public static final class Atleta {
		/** Which side, −1 or 1; which of the two of a side. */
		public final int lato, posto;
		public double u, v;
		public boolean persona;
		public double grado = 0.5;
		/** The gesture under way and when it began; whether its hand has already passed. */
		public Gesto gesto;
		public long da = -1;
		boolean dato;
		public double mu, mv;
		/** Whether they mean to send it high, over who is at the net. */
		public boolean alto;
		/** When the others mean to press: worked out once for each ball. */
		long preme = -1, perPalla = -1;
		/** When the ball was going to be at the right height, as it was when they swung; below nought when nobody knew. */
		double quando = -1;
		Gesto vuole;

		Atleta(int lato, int posto) {
			this.lato = lato;
			this.posto = posto;
		}

		public boolean occupato(long now) {
			return gesto != null && now - da < gesto.dura;
		}
	}

	public final Regole regole;
	public final List<Atleta> atleti = new ArrayList<>();
	private final SplittableRandom caso;
	private final double vento, ventoV;
	private final List<Fatto> fatti = new ArrayList<>();
	public Volo volo;
	/** Who serves, whether the ball has been thrown up for it, whether it is the second one. */
	public int batte;
	private long lanciata = -1, fermi = 30;
	public boolean seconda;
	private int ultimo = -1, tocchi, rimbalzi, latoPalla, chiSerie;
	private long palle;
	private boolean inBattuta;
	/** Points of the two sides (0 for −1, 1 for 1), games, touches of this exchange, exchanges and touches of the whole match. */
	public final int[] punti = {0, 0}, giochi = {0, 0};
	public int scambio, scambi, toccati;
	public int vince = -1;

	/** @param vento how much the wind pushes along the court, {@code ventoV} across it: blocks for every second in the air, squared */
	public Rete(Regole rules, long seed, double vento, double ventoV) {
		regole = rules;
		caso = new SplittableRandom(seed);
		this.vento = vento;
		this.ventoV = ventoV;
		for (int side : new int[] {-1, 1}) {
			for (int k = 0; k < rules.uomini; k++) {
				Atleta a = new Atleta(side, k);
				atleti.add(a);
				casa(a);
			}
		}
		batte = caso.nextInt(2) * rules.uomini;
		chiSerie = atleti.get(batte).lato;
		preparaBattuta(0);
	}

	private void dice(Cosa what, int who, int much) {
		fatti.add(new Fatto(what, who, much));
	}

	public List<Fatto> fatti() {
		List<Fatto> out = List.copyOf(fatti);
		fatti.clear();
		return out;
	}

	private int lato(int side) {
		return side < 0 ? 0 : 1;
	}

	/** Where one waits: in the middle, or one each side; volleyball a little nearer to the net than to the line. */
	private double[] attesa(Atleta a) {
		double deep = regole.tipo == Tipo.VOLLEY ? a.posto == 0 ? 0.42 : 0.66 : regole.tipo == Tipo.PADEL ? 0.62 : 0.9;
		double wide = regole.uomini == 1 ? 0 : (a.posto == 0 ? -1 : 1) * a.lato * regole.largo * 0.5;
		return new double[] {a.lato * regole.mezzo * deep, wide};
	}

	private void casa(Atleta a) {
		double[] at = attesa(a);
		a.u = at[0];
		a.v = at[1];
	}

	private void preparaBattuta(long now) {
		Atleta b = atleti.get(batte);
		inBattuta = true;
		volo = null;
		lanciata = -1;
		ultimo = -1;
		tocchi = rimbalzi = scambio = 0;
		fermi = now + 34;
		for (Atleta a : atleti) {
			a.gesto = null;
			a.preme = a.perPalla = -1;
			if (!a.persona) {
				casa(a);
			}
		}
		if (!b.persona) {
			b.u = b.lato * (regole.mezzo + 0.3);
			b.v = regole.uomini == 1 ? (somma() % 2 == 0 ? 1 : -1) * b.lato * regole.largo * 0.35 : b.v;
		}
	}

	private int somma() {
		return punti[0] + punti[1];
	}

	/** The first serve from this tick on. */
	public void comincia(long now) {
		preparaBattuta(now);
	}

	/** Whether the ball is, or will be, for this one to hit: not of the other side alone, not twice in a row. */
	public boolean tocca(int who) {
		Atleta a = atleti.get(who);
		boolean ofMine = ultimo >= 0 && atleti.get(ultimo).lato == a.lato;
		return !inBattuta && volo != null && !(ultimo == who && regole.tocchi > 1) && !(regole.tocchi == 1 && ofMine);
	}

	/** Whether a person has to serve now. */
	public boolean devoBattere(int who, long now) {
		return inBattuta && batte == who && now >= fermi && volo == null;
	}

	/** Since when the ball has been thrown up for a serve; -1 when it has not. */
	public long lanciata() {
		return lanciata;
	}

	/** After how many ticks from the throw the hand should be there. */
	public static final int BATTI = 17;

	// ------------------------------------------------------------------ the appointment

	/** Which gesture suits a ball that comes to somebody, and when it is at its height: {gesture, tick, u, v}; null when none does. */
	public Object[] appuntamento(Atleta a, long now) {
		if (volo == null || inBattuta && lanciata >= 0) {
			return null;
		}
		Gesto[] ways = regole.tipo == Tipo.VOLLEY ? tocchi >= 1 && ultimo >= 0 && atleti.get(ultimo).lato == a.lato ? new Gesto[] {Gesto.SCHIACCIATA, Gesto.PALLEGGIO, Gesto.BAGHER} : new Gesto[] {Gesto.BAGHER, Gesto.PALLEGGIO}
				: Math.abs(a.u) < regole.mezzo * 0.45 ? new Gesto[] {Gesto.SMASH, Gesto.VOLEE} : new Gesto[0]; // from the back one lets it bounce
		for (Gesto g : ways) {
			if (g == Gesto.SCHIACCIATA && (tocchi < 2 || volo.cima() < 2.9)) {
				continue;
			}
			double when = volo.scende(g.alta);
			if (when > now + g.contatto * 0.4) {
				double[] p = volo.a(when);
				if (Math.signum(p[0]) == a.lato && (g != Gesto.SMASH || volo.cima() > 2.6) && (!regole.rimbalzo || Math.hypot(p[0] - a.u, p[2] - a.v) < 0.22 * (when - now) + 1.3)) {
					return new Object[] {g, when, p[0], p[2]};
				}
			}
		}
		return regole.rimbalzo ? poi(a, now) : null;
	}

	/** How far behind the line there is still room to run. */
	private static final double DIETRO = 2.9;

	/** Where and when a ball that touches the ground can be hit: followed tick by tick, off the ground and off the glass, as it will really go. The first time one can be there; or the last there is, to run to. */
	private Object[] poi(Atleta a, long now) {
		Volo f = volo;
		int bounces = rimbalzi;
		Object[] last = null, soon = null;
		double before = f.a(now)[1];
		for (long t = now + 1; t < now + 150; t++) {
			double[] p = f.a(t);
			if (regole.sponde && bounces >= 1 && p[1] < 3.6 && (Math.abs(p[0]) > regole.mezzo || Math.abs(p[2]) > regole.largo)) {
				f = vetro(f, p, t);
				before = p[1];
				continue;
			}
			if (p[1] <= 0.07 && f.velocita(t)[1] < 0) {
				if (bounces >= 1 || Math.signum(p[0]) != a.lato || Math.abs(p[0]) > regole.mezzo + 0.07 || Math.abs(p[2]) > regole.largo + 0.07) {
					break;
				}
				bounces++;
				f = f.rimbalza(t, su(), avanti());
				before = 0;
				continue;
			}
			double hand = Math.min(Gesto.DRITTO.alta, f.cima() - 0.03);
			if (bounces == 1 && Math.signum(p[0]) == a.lato && Math.abs(p[0]) < regole.mezzo + DIETRO) {
				boolean there = Math.hypot(p[0] - a.u, p[2] - a.v) < 0.22 * (t - now) + 1.3;
				if (before > hand && p[1] <= hand) { // it comes down through the height of the hand: the best there is
					last = new Object[] {Gesto.DRITTO, (double) t, p[0], p[2]};
					if (there) {
						return last;
					}
				} else if (there && Math.abs(p[1] - hand) < 0.4) { // or on its way up, when it would be too far by then
					soon = new Object[] {Gesto.DRITTO, (double) t, p[0], p[2]};
				}
			}
			before = p[1];
		}
		return soon != null ? soon : last;
	}

	/** Off the glass behind, or beside. */
	private Volo vetro(Volo f, double[] p, long t) {
		boolean back = Math.abs(p[0]) > regole.mezzo;
		Volo g = f.sponda(t, back ? -Math.signum(p[0]) : 0, back ? 0 : -Math.signum(p[2]), 0.72);
		double[] n = g.a(t);
		return new Volo(Math.clamp(n[0], -regole.mezzo + 0.05, regole.mezzo - 0.05), n[1], Math.clamp(n[2], -regole.largo + 0.05, regole.largo - 0.05), g.vx(), g.vy(), g.vz(), g.g(), t);
	}

	private double su() {
		return regole.tipo == Tipo.PADEL ? 0.72 : 0.66;
	}

	private double avanti() {
		return regole.tipo == Tipo.PADEL ? 0.62 : 0.66;
	}

	// ------------------------------------------------------------------ what one does

	public void sta(int who, double u, double v) {
		Atleta a = atleti.get(who);
		a.persona = true;
		a.u = u;
		a.v = v;
	}

	/** One swings: the hand is there some ticks later. {@code (mu, mv)} is where one would like the ball to go, in the measures of the court. */
	public void colpisce(int who, double mu, double mv, long now) {
		colpisce(who, mu, mv, false, now);
	}

	public void colpisce(int who, double mu, double mv, boolean alto, long now) {
		Atleta a = atleti.get(who);
		if (vince >= 0 || a.occupato(now)) {
			return;
		}
		a.mu = mu;
		a.mv = mv;
		a.alto = alto;
		if (inBattuta) {
			if (batte != who || now < fermi) {
				return;
			}
			if (lanciata < 0) {
				lanciata = now;
				volo = new Volo(a.u, 1.5, a.v, 0, 0.215, 0, Volo.G, now);
				dice(Cosa.LANCIO, who, 0);
				return;
			}
			a.gesto = Gesto.BATTUTA;
			a.da = now;
			a.dato = false;
			return;
		}
		Object[] meet = appuntamento(a, now);
		a.gesto = meet == null ? regole.tipo == Tipo.VOLLEY ? Gesto.BAGHER : Gesto.DRITTO : (Gesto) meet[0];
		a.quando = meet == null ? -1 : (Double) meet[1];
		a.da = now;
		a.dato = false;
	}

	/** How much breath there is left: a long exchange ends because somebody is tired of it. */
	private double fiato() {
		return Math.clamp(1 - (regole.tipo == Tipo.VOLLEY ? 0.045 : 0.05) * Math.max(0, scambio - (regole.tipo == Tipo.TENNIS ? 4 : 5)), 0.15, 1);
	}

	/** The hand is there: whether the ball is too, and how well it is taken. */
	private void contatto(int who, long now) {
		Atleta a = atleti.get(who);
		a.dato = true;
		if (a.gesto == Gesto.BATTUTA) {
			if (lanciata >= 0) {
				double good = Tempismo.di(now - lanciata - BATTI, 7);
				lanciata = -1;
				inBattuta = false;
				manda(who, good, true, now);
			}
			return;
		}
		if (volo == null || inBattuta) {
			return;
		}
		double[] p = volo.a(now);
		double far = 99, high = Math.abs(p[1] - a.gesto.alta);
		for (int t = -3; t <= 3; t++) { // how near its way passes: too soon or too late is a bad stroke, not a stroke at nothing
			double[] q = volo.a(Math.max(volo.da(), now + t));
			far = Math.min(far, Math.hypot(q[0] - a.u, q[2] - a.v));
		}
		boolean mine = Math.signum(p[0]) == a.lato || Math.abs(p[0]) < 0.3;
		boolean again = ultimo == who && regole.tocchi > 1;
		if (!mine || again || far > 1.75 * (a.persona ? 1 + 0.25 * Tempismo.largo() - 0.25 : 1) || high > 1.15 || ultimo >= 0 && regole.tocchi == 1 && atleti.get(ultimo).lato == a.lato) {
			dice(Cosa.A_VUOTO, who, !mine ? 4 : again ? 5 : far > 1.75 ? 1 : p[1] > a.gesto.alta ? 2 : 3); // too far, too early, too late, not theirs, twice in a row
			return;
		}
		double good = Tempismo.di(a.quando < 0 ? high * 6.2 : Math.max(Math.abs(now - a.quando), (high - 0.45) * 6.2), 7) * Math.clamp(1.25 - far * 0.42, 0.45, 1);
		good *= fiato();
		if (regole.tipo == Tipo.VOLLEY) { // what comes hard is hard to keep up
			good *= Math.clamp(1.42 - Math.hypot(volo.vx(), volo.vz()) * 1.35, 0.25, 1);
		}
		manda(who, Math.max(0.06, good), false, now);
	}

	/** How likely a ball so taken goes wrong: a little for everybody, more the worse one is and the worse it was taken. */
	private double sbaglia(Atleta a, double good) {
		boolean sand = regole.tipo == Tipo.VOLLEY;
		return Math.clamp((a.persona ? 0.02 : 0.02 + 0.09 * (1 - a.grado)) + Math.max(0, (sand ? 0.45 : 0.62) - good) * (sand ? 0.7 : 1.15), 0, 0.75);
	}

	/** The ball goes: to a companion, or over the net, as well as it was taken. */
	private void manda(int who, double good, boolean serve, long now) {
		Atleta a = atleti.get(who);
		double[] p = volo == null ? new double[] {a.u, 2.3, a.v} : volo.a(now);
		boolean same = ultimo >= 0 && atleti.get(ultimo).lato == a.lato;
		tocchi = same ? tocchi + 1 : 1;
		rimbalzi = 0;
		ultimo = who;
		scambio++;
		toccati++;
		dice(Cosa.TOCCO, who, (int) Math.round(good * 100));
		boolean over = serve || tocchi >= regole.tocchi || a.gesto == Gesto.SCHIACCIATA;
		double wild = (1 - good) * (serve ? 1.9 : regole.tipo == Tipo.VOLLEY ? 2.8 : 1.9), eu = (caso.nextDouble() * 2 - 1) * wild, ev = (caso.nextDouble() * 2 - 1) * wild * 0.8;
		if (!over) { // up, for the companion: near the net for the second, wherever it can for a bad one
			Atleta mate = atleti.stream().filter(o -> o.lato == a.lato && o != a).findFirst().orElse(a);
			double tu = a.lato * (tocchi == 1 ? 2.6 : 1.5), tv = tocchi == 1 ? mate.v * 0.55 : mate.v * 0.8;
			volo = vento(Volo.arco(p[0], Math.max(0.3, p[1]), p[2], tu + eu * 0.8, 1, tv + ev, tocchi == 1 ? 2.3 : 2.6, Volo.G, now), a);
			return;
		}
		double aimU = Math.clamp(Math.abs(a.mu), regole.mezzo * 0.3, regole.mezzo * 0.93) * -a.lato, aimV = Math.clamp(a.mv, -regole.largo * 0.9, regole.largo * 0.9);
		if (serve && regole.rimbalzo) { // into the box across
			aimU = -a.lato * regole.mezzo * 0.44;
			aimV = -Math.signum(a.v == 0 ? 1 : a.v) * regole.largo * 0.45;
			eu *= 0.8;
		}
		if (regole.rimbalzo && !serve) { // a ball badly taken goes to the middle, short and slow: there somebody waits for it
			double quanto = Math.clamp(good * 1.25, 0, 1);
			aimV *= 0.15 + 0.85 * quanto;
			aimU *= 0.72 + 0.28 * quanto;
		}
		double tu = aimU + eu, tv = aimV + ev, netHigh = regole.rete + 0.25;
		if (!serve && caso.nextDouble() < sbaglia(a, good)) { // it goes where it should not: into the net, or over a line
			if (caso.nextInt(5) < 2) {
				volo = vento(Volo.teso(p[0], Math.max(0.25, p[1]), p[2], a.lato * 0.05, regole.rete * (0.45 + 0.4 * caso.nextDouble()), p[2] + (tv - p[2]) * 0.5, Math.max(6, Math.abs(p[0]) / 0.5), Volo.G, now), a);
				palle++;
				return;
			}
			if (caso.nextBoolean()) {
				tu = -a.lato * (regole.mezzo + 0.5 + 1.4 * caso.nextDouble());
			} else {
				tv = Math.signum(tv == 0 ? 1 : tv) * (regole.largo + 0.4 + caso.nextDouble());
			}
		}
		boolean hard = a.gesto == Gesto.SCHIACCIATA || a.gesto == Gesto.SMASH;
		Volo flat = Volo.teso(p[0], Math.max(0.25, p[1]), p[2], tu, 0.1, tv, Math.hypot(tu - p[0], tv - p[2]) / (hard ? regole.tipo == Tipo.VOLLEY ? 0.74 + 0.24 * good : 0.62 + 0.16 * good : regole.tipo == Tipo.VOLLEY ? 0.34 : regole.tipo == Tipo.TENNIS ? 0.5 + 0.26 * good : 0.38 + 0.2 * good), Volo.G, now);
		if (a.alto && !serve) {
			flat = Volo.arco(p[0], Math.max(0.25, p[1]), p[2], tu, 0.1, tv, 3.4 + caso.nextDouble() * 0.8, Volo.G, now);
		}
		double cross = flat.passaX(0), need = netHigh;
		if (cross > 0 && flat.a(cross)[1] < need) { // over the net it has to go, or nearly
			double high = 0.3 + caso.nextDouble() * 0.5;
			for (int k = 0; k < 14; k++, high += 0.35) {
				flat = Volo.arco(p[0], Math.max(0.25, p[1]), p[2], tu, 0.1, tv, high, Volo.G, now);
				if (flat.a(flat.passaX(0))[1] >= need) {
					break;
				}
			}
		}
		volo = vento(flat, a);
		palle++;
	}

	/** The wind takes it a little: more, the longer it is up. Whoever plays has felt it on their face, and has aimed for some of it. */
	private Volo vento(Volo f, Atleta by) {
		if (vento == 0 && ventoV == 0) {
			return f;
		}
		double t = Math.max(1, f.scende(0.1) - f.da()), s = t / 20, left = by.persona ? 0.45 : 0.4 * (1 - by.grado);
		return new Volo(f.x(), f.y(), f.z(), f.vx() + vento * left * s * s / t, f.vy(), f.vz() + ventoV * left * s * s / t, f.g(), f.da());
	}

	/** Where there is nobody on the other side: how far beyond the net and how far to the side. The better one is, the better one sees it. */
	private double[] vuoto(Atleta a) {
		double best = -1;
		double[] out = {regole.mezzo * 0.6, 0};
		for (double deep : new double[] {0.42, 0.62, 0.84}) {
			for (double wide : new double[] {-1, -0.5, 0, 0.5, 1}) {
				double u = -a.lato * regole.mezzo * deep, v = regole.largo * wide * (regole.tipo == Tipo.VOLLEY ? 0.8 : 0.4 + 0.42 * a.grado), near = 99;
				for (Atleta o : atleti) {
					if (o.lato != a.lato) {
						near = Math.min(near, Math.hypot(o.u - u, o.v - v));
					}
				}
				near += caso.nextDouble() * (1 - a.grado) * (regole.tipo == Tipo.VOLLEY ? 3 : 9) - (Math.abs(wide) > 0.9 ? 0.5 : 0);
				if (near > best) {
					best = near;
					out = new double[] {regole.mezzo * deep, v};
				}
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ a tick of it

	public void tick(long now) {
		if (vince >= 0) {
			return;
		}
		for (int k = 0; k < atleti.size(); k++) {
			Atleta a = atleti.get(k);
			if (!a.persona) {
				pensa(k, now);
			}
			if (a.gesto != null && !a.dato && now - a.da >= a.gesto.contatto) {
				contatto(k, now);
			}
		}
		if (volo == null) {
			return;
		}
		if (inBattuta) {
			if (lanciata >= 0 && volo.a(now)[1] < 1.1) { // thrown up and let down: once more
				lanciata = -1;
				volo = null;
				sbagliaBattuta(now);
			}
			return;
		}
		double[] p = volo.a(now), q = volo.a(now - 1);
		if (Math.signum(q[0]) != Math.signum(p[0]) && now > volo.da() + 1) { // over the net, or into it
			double[] at = volo.a(volo.passaX(0));
			if (at[1] < regole.rete && Math.abs(at[2]) < regole.largo + 0.6) {
				dice(Cosa.RETE, ultimo, 0);
				perde(atleti.get(ultimo).lato, now);
				return;
			}
			tocchi = 0;
			rimbalzi = 0;
		}
		if (regole.sponde && rimbalzi >= 1) {
			boolean back = Math.abs(p[0]) > regole.mezzo, side = Math.abs(p[2]) > regole.largo;
			if ((back || side) && p[1] < 3.6) {
				volo = vetro(volo, p, now);
				dice(Cosa.SPONDA, ultimo, 0);
				return;
			}
		}
		if (p[1] <= 0.07 && volo.velocita(now)[1] < 0) {
			aTerra(p, now);
		}
	}

	private void aTerra(double[] p, long now) {
		int side = p[0] < 0 ? -1 : 1, from = atleti.get(ultimo).lato;
		boolean in = Math.abs(p[0]) <= regole.mezzo + 0.07 && Math.abs(p[2]) <= regole.largo + 0.07;
		if (rimbalzi == 0 && (side == from || !in)) { // on one's own side, or out
			dice(in ? Cosa.FALLO : Cosa.FUORI, ultimo, 0);
			perde(from, now);
			return;
		}
		if (!regole.rimbalzo || rimbalzi >= 1) {
			perde(side, now);
			return;
		}
		rimbalzi++;
		dice(Cosa.RIMBALZO, ultimo, 0);
		volo = volo.rimbalza(now, su(), avanti());
	}

	private void sbagliaBattuta(long now) {
		perde(atleti.get(batte).lato, now);
	}

	/** A side has lost the exchange. */
	private void perde(int side, long now) {
		boolean serveFault = regole.rimbalzo && scambio <= 1 && side == atleti.get(batte).lato;
		if (serveFault && !seconda) {
			seconda = true;
			dice(Cosa.FALLO, batte, 1);
			preparaBattuta(now);
			return;
		}
		seconda = false;
		scambi++;
		int won = lato(-side), other = 1 - won;
		punti[won]++;
		dice(Cosa.PUNTO, won, scambio);
		boolean change = false;
		if (regole.giochi == 0) {
			if (punti[won] >= PUNTI && punti[won] - punti[other] >= 2 || punti[won] >= TETTO) {
				vince = won;
			}
			change = chiSerie != -side;
		} else if (punti[won] >= 4 && punti[won] - punti[other] >= 2) {
			giochi[won]++;
			punti[0] = punti[1] = 0;
			dice(Cosa.GIOCO, won, giochi[won]);
			if (giochi[won] >= regole.giochi) {
				vince = won;
			}
			change = true;
		}
		if (vince >= 0) {
			dice(Cosa.FISCHIO, vince, 0);
			volo = null;
			return;
		}
		if (change) { // the serve passes: to the next of the other side
			chiSerie = regole.giochi == 0 ? -side : -chiSerie;
			int first = chiSerie < 0 ? 0 : regole.uomini;
			batte = first + (batte % regole.uomini + (regole.uomini > 1 ? scambi : 0)) % regole.uomini;
		}
		preparaBattuta(now);
	}

	/** The points of a side as one calls them: 0, 15, 30, 40, advantage. */
	public String chiama(int side) {
		if (regole.giochi == 0) {
			return String.valueOf(punti[side]);
		}
		int mine = punti[side], theirs = punti[1 - side];
		if (mine >= 3 && theirs >= 3) {
			return mine > theirs ? "V" : "40";
		}
		return new String[] {"0", "15", "30", "40"}[Math.min(3, mine)];
	}

	// ------------------------------------------------------------------ who is not a person

	private void va(Atleta a, double u, double v, double speed) {
		double tu = a.lato * Math.clamp(u * a.lato, 0.45, regole.mezzo + DIETRO + 0.1), du = tu - a.u, dv = v - a.v, far = Math.hypot(du, dv);
		if (far > 0.04) {
			double s = Math.min(far, speed);
			a.u += du / far * s;
			a.v += dv / far * s;
		}
	}

	private double errore() {
		double sum = 0;
		for (int k = 0; k < 6; k++) {
			sum += caso.nextDouble();
		}
		return sum - 3;
	}

	private void pensa(int who, long now) {
		Atleta a = atleti.get(who);
		double run = (0.17 + 0.075 * a.grado) * (regole.tipo == Tipo.TENNIS ? 1.45 : 1);
		if (inBattuta) {
			if (batte == who && now >= fermi + 12) {
				if (lanciata < 0) {
					colpisce(who, regole.mezzo * 0.75, (caso.nextDouble() * 2 - 1) * regole.largo * 0.7, now);
					a.preme = now + BATTI - Gesto.BATTUTA.contatto + Math.round(errore() * (4.4 - 3 * a.grado));
				} else if (now >= a.preme && !a.occupato(now)) {
					colpisce(who, regole.mezzo * 0.75, (caso.nextDouble() * 2 - 1) * regole.largo * 0.7, now);
				}
			}
			return;
		}
		Object[] meet = appuntamento(a, now);
		boolean fromMate = ultimo >= 0 && atleti.get(ultimo).lato == a.lato, may = !(ultimo == who && regole.tocchi > 1) && !(regole.tocchi == 1 && fromMate);
		if (meet == null || !may || !mia(a, meet)) {
			double[] home = attesa(a);
			if (regole.tipo == Tipo.VOLLEY && fromMate && tocchi < regole.tocchi && meet != null) { // one keeps ready beside
				home = new double[] {a.lato * 2.6, home[1]};
			}
			va(a, home[0], home[1], run * 0.8);
			return;
		}
		double when = (Double) meet[1], u = (Double) meet[2], v = (Double) meet[3];
		Gesto g = (Gesto) meet[0];
		if (!fromMate && regole.tipo == Tipo.VOLLEY && now - volo.da() < 9 - 5 * a.grado) {
			return; // one has to see where it goes first
		}
		va(a, u + a.lato * 0.25, v, run);
		if (a.perPalla != volo.da() || a.vuole != g) {
			a.perPalla = volo.da();
			a.vuole = g;
			a.preme = Math.round(when - g.contatto + errore() * (4.6 - 3.6 * a.grado));
		}
		if (now >= a.preme && !a.occupato(now) && Math.hypot(a.u - u, a.v - v) - run * g.contatto * 0.8 < 1.45) {
			double[] free = vuoto(a);
			colpisce(who, free[0], free[1], now);
		}
	}

	/** Whether a ball is for one, and not for the companion: the nearest who may touch it. */
	private boolean mia(Atleta a, Object[] meet) {
		double u = (Double) meet[2], v = (Double) meet[3], mine = Math.hypot(a.u - u, a.v - v);
		for (Atleta o : atleti) {
			boolean may = !(regole.tocchi > 1 && ultimo >= 0 && atleti.get(ultimo) == o);
			if (o != a && o.lato == a.lato && may && !o.persona && Math.hypot(o.u - u, o.v - v) < mine - 0.01) {
				return false;
			}
			if (o != a && o.lato == a.lato && may && o.persona && Math.hypot(o.u - u, o.v - v) < Math.min(mine, 2.6)) {
				return false; // a person who is there has it
			}
		}
		return true;
	}
}
