package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.city.Ospedali;
import it.trapanimafia.world.gen.interior.Furnisher.Piece;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The main bodies of the hospitals of the province (phase 27 [OS-14, OS-15, OS-16, NC3-232]), on the outlines the map has. Nobody publishes their plans: the rooms are invented, those a hospital has,
 * and on each storey the wards {@link Ospedali} says. On the ground the emergency room round its own door, the hall, the bookings, the bar, the chapel, where one is examined; over it the wards,
 * each with its nurses near the lift; the theatres on the floor of the surgeons.
 */
public final class Ospedale {
	/** What a room is for. */
	public enum Stanza {
		/** Down: the hall, the bookings, the bar, the chapel, the blood tests, the volunteers. */
		ATRIO, CUP, BAR, CAPPELLA, PRELIEVI, VOLONTARI,
		/** The emergency room. */
		ATTESA_PS, TRIAGE, VISITA, CODICE_ROSSO, OSSERVAZIONE,
		/** Where one is looked at, and the great machine behind a thick door that some come to every morning for a while. */
		RADIOLOGIA, TAC, ECOGRAFIA, RADIOTERAPIA, AMBULATORIO,
		/** The wards. */
		DEGENZA, INFERMIERI, MEDICI, SOGGIORNO, ATTESA, UTIC, STROKE, TERAPIA, NIDO, PARTO, GIOCHI, DIALISI, DAY_HOSPITAL, PALESTRA,
		/** The theatres. */
		PREPARAZIONE, SALA_OPERATORIA, RISVEGLIO, EMODINAMICA,
		UFFICIO, SPOGLIATOIO, DEPOSITO;

		/** The plate over its door, or null. */
		String targa() {
			return switch (this) {
				case TRIAGE -> "targa_triage";
				case ATTESA, ATTESA_PS -> "targa_attesa";
				case VISITA, AMBULATORIO -> "targa_visita";
				case OSSERVAZIONE -> "targa_osservazione";
				case RADIOLOGIA, TAC, ECOGRAFIA -> "targa_radiologia";
				case PRELIEVI -> "targa_prelievi";
				case DEGENZA -> "targa_degenza";
				case PREPARAZIONE, SALA_OPERATORIA -> "targa_blocco";
				case NIDO -> "targa_nido";
				case CUP -> "targa_cup";
				case CAPPELLA -> "targa_cappella";
				case MEDICI -> "targa_medici";
				default -> null;
			};
		}

		/** Whether one sees it only from its door: nobody comes in but who works there and who is brought in. */
		public boolean chiusa() {
			return switch (this) {
				case CODICE_ROSSO, UTIC, STROKE, TERAPIA, RADIOTERAPIA, PARTO, PREPARAZIONE, SALA_OPERATORIA, RISVEGLIO, EMODINAMICA, SPOGLIATOIO, DEPOSITO, MEDICI -> true;
				default -> false;
			};
		}

		/** Whether one walks in without a door. */
		boolean aperta() {
			return switch (this) {
				case ATRIO, CUP, BAR, ATTESA_PS, ATTESA, SOGGIORNO -> true;
				default -> false;
			};
		}

		/** Whether there are beds one stays in. */
		public boolean letti() {
			return switch (this) {
				case DEGENZA, OSSERVAZIONE, UTIC, STROKE, TERAPIA, RISVEGLIO, CODICE_ROSSO -> true;
				default -> false;
			};
		}
	}

	/** A room of a hospital: its ward, "pronto" or "servizi" on the ground, and the number on its door: the storey and the place in the row. */
	public record Camera(Space space, Stanza stanza, String reparto, int numero) {
	}

	private final Furnisher f;
	private final Interior in;
	private final Plot p;
	Ospedale(Furnisher f) {
		this.f = f;
		this.in = f.in;
		this.p = f.p;
	}

	/** Where the stairs and the lift are looked for: not behind the door, where the hall is, but some way in, in the middle of the house. */
	public static int scale(Plot p, int gate) {
		if (gate < 0) {
			return gate;
		}
		int[] far = p.walk(gate, p.free(0));
		int best = gate;
		double most = -1;
		for (int i = 0; i < far.length; i++) {
			if (far[i] < 13 || far[i] > 30) {
				continue;
			}
			int near = 9;
			for (int d = 0; d < 4; d++) {
				int n = 1;
				while (n < near && p.kind[i + n * p.step[d]] == Plot.ROOM) {
					n++;
				}
				near = n;
			}
			double worth = near - Math.abs(far[i] - 18) * 0.15;
			if (worth > most) {
				most = worth;
				best = i;
			}
		}
		return best;
	}

	// ------------------------------------------------------------------ what each room is

	/** How large a share of a storey a ward takes: the theatres, the beds that are followed hour by hour and the wards where nobody sleeps want few rooms. */
	private static double peso(Ospedali.Corpo corpo, String ward) {
		return switch (ward) {
			case "blocco", "dialisi", "oncologia", "chirurgia_giorno", "radioterapia" -> 0.6;
			case "rianimazione", "direzione" -> 0.45;
			default -> corpo.diurni().contains(ward) ? 0.5 : 1;
		};
	}

	/** How awkward the shape of a room is: narrow, or with corners bitten out of it. */
	private static double storta(Interior in, Space s, Stanza what) {
		int x0 = Integer.MAX_VALUE, x1 = -1, z0 = x0, z1 = -1, w = in.plot.w;
		for (int i : s.cells) {
			x0 = Math.min(x0, i % w);
			x1 = Math.max(x1, i % w);
			z0 = Math.min(z0, i / w);
			z1 = Math.max(z1, i / w);
		}
		int side = Math.min(x1 - x0, z1 - z0) + 1;
		double full = s.size() / (double) ((x1 - x0 + 1) * (z1 - z0 + 1));
		int want = switch (what) {
			case SALA_OPERATORIA, EMODINAMICA, TAC, RADIOTERAPIA, OSSERVAZIONE, TERAPIA, UTIC, STROKE, DIALISI, DAY_HOSPITAL, CAPPELLA, BAR, PALESTRA -> 5;
			default -> 4;
		};
		return (1 - full) * 40 + Math.max(0, want - side) * 9;
	}

	/** A wish for a room: what for, how small and how large it may be, whether it wants a window. */
	private record Voglia(Stanza stanza, int least, int most, boolean light) {
	}

	private static Voglia v(Stanza stanza, int least, int most) {
		return new Voglia(stanza, least, most, false);
	}

	private static Voglia luce(Stanza stanza, int least, int most) {
		return new Voglia(stanza, least, most, true);
	}

	/** What the emergency room wants round its door, in the order of its needs. */
	private static final Voglia[] PRONTO = {v(Stanza.ATTESA_PS, 20, 60), v(Stanza.TRIAGE, 9, 36), v(Stanza.VISITA, 9, 40), v(Stanza.RADIOLOGIA, 12, 48), luce(Stanza.OSSERVAZIONE, 24, 80), v(Stanza.TAC, 20, 56), v(Stanza.ECOGRAFIA, 9, 30),
			v(Stanza.CODICE_ROSSO, 16, 48)};
	/** What it takes too, once the rest of the hospital has what it needs. */
	private static final Voglia[] ANCORA = {v(Stanza.VISITA, 9, 40), v(Stanza.MEDICI, 9, 36), v(Stanza.VISITA, 9, 40)};
	/** What the hall wants round it. */
	private static final Voglia[] SERVIZI = {v(Stanza.CUP, 18, 60), v(Stanza.PRELIEVI, 9, 48), luce(Stanza.BAR, 18, 64), luce(Stanza.CAPPELLA, 16, 64), v(Stanza.VOLONTARI, 9, 30)};
	/** What it wants too where the emergency room is in another building. */
	private static final Voglia[] ESAMI = {v(Stanza.RADIOLOGIA, 12, 48), v(Stanza.TAC, 24, 56), v(Stanza.ECOGRAFIA, 9, 30)};
	/** The rest of the ground floor, in turn. */
	private static final Stanza[] RESTO = {Stanza.AMBULATORIO, Stanza.AMBULATORIO, Stanza.UFFICIO, Stanza.AMBULATORIO, Stanza.MEDICI, Stanza.AMBULATORIO, Stanza.DEPOSITO, Stanza.UFFICIO, Stanza.SPOGLIATOIO};

	/** What the rooms where nobody sleeps are for, in turn. */
	private static final Stanza[] SERVIZIO = {Stanza.DEPOSITO, Stanza.MEDICI, Stanza.SPOGLIATOIO, Stanza.UFFICIO};

	/** What every ward has near the lift, and what is its own; without the rooms this hospital does without. {@code rooms} are how many it has in all. */
	private static Voglia[] reparto(Ospedali.Corpo corpo, String id, int rooms) {
		return Arrays.stream(corpo.diurni().contains(id) ? diurno(id, rooms) : reparto(id, rooms)).filter(w -> !corpo.senza().contains(w.stanza.name())).toArray(Voglia[]::new);
	}

	/** A ward nobody sleeps in: where one waits, the surgeries, who looks after the appointments; for the children something to play with. Where there is hardly any room, first of all a surgery. */
	private static Voglia[] diurno(String id, int rooms) {
		Voglia waiting = v(Stanza.ATTESA, 9, 40), study = v(Stanza.AMBULATORIO, 9, 36), nurses = v(Stanza.INFERMIERI, 9, 32);
		if (rooms < 3) {
			return new Voglia[] {study, waiting};
		}
		return id.equals("pediatria") ? new Voglia[] {waiting, study, luce(Stanza.GIOCHI, 14, 50), nurses, study} : new Voglia[] {waiting, study, nurses, study};
	}

	private static Voglia[] reparto(String id, int rooms) {
		Voglia nurses = v(Stanza.INFERMIERI, 9, 32), doctors = v(Stanza.MEDICI, 9, 30), sitting = luce(Stanza.SOGGIORNO, 14, 40), theatre = v(Stanza.SALA_OPERATORIA, 20, 60);
		return switch (id) {
			case "blocco" -> rooms < 8 // a small one: a theatre and what goes with it come first
					? new Voglia[] {v(Stanza.PREPARAZIONE, 9, 40), theatre, v(Stanza.RISVEGLIO, 12, 60), v(Stanza.ATTESA, 9, 40), v(Stanza.SPOGLIATOIO, 9, 40), theatre}
					: new Voglia[] {v(Stanza.ATTESA, 9, 40), v(Stanza.PREPARAZIONE, 12, 40), theatre, theatre, v(Stanza.RISVEGLIO, 16, 60), v(Stanza.SPOGLIATOIO, 9, 40), theatre};
			case "chirurgia_giorno" -> new Voglia[] {v(Stanza.ATTESA, 9, 40), v(Stanza.PREPARAZIONE, 12, 40), theatre, v(Stanza.RISVEGLIO, 16, 60), nurses, v(Stanza.SPOGLIATOIO, 9, 40), doctors};
			case "radioterapia" -> new Voglia[] {v(Stanza.ATTESA, 9, 40), v(Stanza.RADIOTERAPIA, 25, 70), v(Stanza.AMBULATORIO, 9, 36), nurses, doctors};
			case "cardiologia_riabilitativa" -> new Voglia[] {nurses, luce(Stanza.PALESTRA, 24, 90), doctors, sitting};
			case "rianimazione" -> new Voglia[] {v(Stanza.ATTESA, 9, 40), v(Stanza.TERAPIA, 24, 80), nurses, doctors, v(Stanza.TERAPIA, 24, 80)};
			case "cardiologia" -> new Voglia[] {nurses, luce(Stanza.UTIC, 24, 70), v(Stanza.EMODINAMICA, 20, 60), doctors, sitting};
			case "neurologia" -> new Voglia[] {nurses, luce(Stanza.STROKE, 24, 70), doctors, sitting};
			case "ostetricia" -> new Voglia[] {nurses, luce(Stanza.NIDO, 12, 40), v(Stanza.PARTO, 14, 44), sitting, doctors};
			case "pediatria" -> new Voglia[] {nurses, luce(Stanza.GIOCHI, 14, 50), doctors};
			case "dialisi" -> new Voglia[] {v(Stanza.ATTESA, 9, 36), luce(Stanza.DIALISI, 24, 80), nurses, luce(Stanza.DIALISI, 24, 80), doctors};
			case "oncologia" -> new Voglia[] {v(Stanza.ATTESA, 9, 36), luce(Stanza.DAY_HOSPITAL, 24, 80), nurses, doctors, v(Stanza.AMBULATORIO, 9, 36)};
			case "riabilitazione" -> new Voglia[] {nurses, luce(Stanza.PALESTRA, 24, 90), sitting, doctors};
			case "comunita", "geriatria", "lungodegenza" -> new Voglia[] {nurses, sitting, doctors, sitting};
			default -> new Voglia[] {nurses, doctors, sitting};
		};
	}

	/** What each room is for, in the order of the walk from the stairs; empty for any other house. */
	public static Map<Space, Camera> camere(Interior in) {
		return in.camere == null ? Map.of() : in.camere;
	}

	/** Where many go in and out there is no door: a way two columns wide where the wall allows it. */
	static void varchi(Interior in) {
		Plot p = in.plot;
		for (int n = 0, all = in.doors.size(); n < all; n++) {
			int[] d = in.doors.get(n);
			int id = in.rooms[d[0]][d[1] + p.step[d[2]]], other = in.rooms[d[0]][d[1] - p.step[d[2]]];
			Camera a = id > 0 ? in.camere.get(in.spaces.get(id - 1)) : null, b = other > 0 ? in.camere.get(in.spaces.get(other - 1)) : null;
			if ((a == null || !a.stanza.aperta()) && (b == null || !b.stanza.aperta())) {
				continue;
			}
			d[3] = Interior.OPENING;
			for (int side : new int[] {p.step[d[2] + 1 & 3], -p.step[d[2] + 1 & 3]}) {
				int c = d[1] + side;
				if (p.kind[c] == Plot.ROOM && in.rooms[d[0]][c] == -1 && in.rooms[d[0]][c + p.step[d[2]]] == id && in.rooms[d[0]][c - p.step[d[2]]] == other) {
					in.rooms[d[0]][c] = -2;
					in.doors.add(new int[] {d[0], c, d[2], Interior.OPENING});
					break;
				}
			}
		}
	}

	static Map<Space, Camera> assegna(Interior in) {
		Map<Space, Camera> out = new LinkedHashMap<>();
		Ospedali.Corpo corpo = Ospedali.di(in.plot.building.osmRef());
		for (int k = 0; corpo != null && k < in.plot.levels; k++) {
			List<Space> rooms = new ArrayList<>();
			for (Space s : in.spaces) {
				if (s.storey == k && switch (s.use) {
					case SHOP, WAITING, ARCHIVE, OFFICE, MEETING, BACKROOM, CELLAR, GARAGE -> true;
					default -> false;
				}) {
					rooms.add(s);
				}
			}
			if (k == 0) {
				terra(in, corpo, rooms, out);
			} else {
				piano(in, corpo, k, rooms, out);
			}
		}
		return out;
	}

	/** How far every column of a storey is from another, through the doors. */
	private static int[] passi(Interior in, int k, int from) {
		Plot p = in.plot;
		boolean[] free = new boolean[p.kind.length];
		for (int i = 0; i < free.length; i++) {
			free[i] = p.kind[i] == Plot.ROOM && (in.rooms[k][i] > 0 || in.rooms[k][i] == -2 || in.stairs.role[i] == Stairs.LANDING);
		}
		return p.walk(from, free);
	}

	private static int lontano(Space s, int[] dist) {
		int best = Integer.MAX_VALUE;
		for (int i : s.cells) {
			best = dist[i] >= 0 ? Math.min(best, dist[i]) : best;
		}
		return best;
	}

	/** The column of a room behind a door of the walls, or -1. */
	private static int dietro(Interior in, int[] door) {
		Plot p = in.plot;
		if (door == null || !p.inside(door[0], door[1])) {
			return -1;
		}
		int at = p.index(door[0], door[1]), best = -1;
		double least = 26;
		for (int i = 0; i < p.kind.length; i++) {
			double d = Math.hypot(i % p.w - at % p.w, i / p.w - at / p.w);
			if (p.kind[i] == Plot.ROOM && in.rooms[0][i] > 0 && d < least) {
				least = d;
				best = i;
			}
		}
		return best;
	}

	/** Gives the rooms that suit best to what is wanted, one wish after the other. */
	private static void esaudisci(Interior in, Voglia[] wishes, List<Space> rooms, int[] dist, String ward, int floor, Map<Space, Camera> out, int[] number) {
		for (Voglia want : wishes) {
			Space best = null;
			double least = Double.MAX_VALUE;
			for (Space s : rooms) {
				int far = lontano(s, dist);
				if (far == Integer.MAX_VALUE || s.size() < want.least) {
					continue;
				}
				double cost = far + Math.max(0, s.size() - want.most) * 1.5 + (want.light && s.light == 0 ? 25 : 0) + (s.use == Use.WAITING && !attende(want.stanza) ? 40 : 0) + storta(in, s, want.stanza);
				if (cost < least) {
					least = cost;
					best = s;
				}
			}
			if (best != null) {
				rooms.remove(best);
				out.put(best, new Camera(best, want.stanza, ward, floor * 100 + ++number[0]));
			}
		}
	}

	/** Whether one may walk through it to get elsewhere. */
	private static boolean attende(Stanza s) {
		return s == Stanza.ATTESA || s == Stanza.ATTESA_PS || s == Stanza.SOGGIORNO || s == Stanza.ATRIO;
	}

	private static void terra(Interior in, Ospedali.Corpo corpo, List<Space> rooms, Map<Space, Camera> out) {
		int[] number = {0};
		int gate = in.plot.gate(), ps = dietro(in, corpo.pronto());
		if (gate < 0) {
			gate = rooms.isEmpty() ? 0 : rooms.getFirst().cells[0];
		}
		int[] fromDoor = passi(in, 0, gate);
		Space hall = null;
		for (Space s : rooms) {
			hall = s.use == Use.SHOP ? s : hall;
		}
		if (hall != null) {
			rooms.remove(hall);
			out.put(hall, new Camera(hall, Stanza.ATRIO, "servizi", ++number[0]));
		}
		boolean main = in.trade != null; // the other wings are studies and offices
		int[] fromPs = ps >= 0 ? passi(in, 0, ps) : null;
		if (ps >= 0) {
			esaudisci(in, PRONTO, rooms, fromPs, "pronto", 0, out, number);
		}
		if (main) {
			esaudisci(in, SERVIZI, rooms, fromDoor, "servizi", 0, out, number);
			if (corpo.pronto() == null) {
				esaudisci(in, ESAMI, rooms, fromDoor, "servizi", 0, out, number);
			}
		}
		if (ps >= 0) {
			esaudisci(in, ANCORA, rooms, fromPs, "pronto", 0, out, number);
		}
		if (main) {
			for (String ward : corpo.reparti(0)) {
				corsia(in, corpo, 0, ward, angolo(in, corpo, ward, rooms, ps >= 0 ? fromPs : fromDoor), fromDoor, out, number);
			}
		}
		rooms.sort(Comparator.<Space>comparingInt(s -> lontano(s, fromDoor)).thenComparingInt(s -> s.id));
		int n = 0;
		for (Space s : rooms) {
			Stanza what = s.use == Use.WAITING ? Stanza.ATTESA : s.size() < 9 ? Stanza.DEPOSITO : RESTO[n++ % RESTO.length];
			out.put(s, new Camera(s, what, "servizi", ++number[0]));
		}
	}

	/** A ward on the ground floor: the rooms at the end of the house farthest from the emergency room, one beside the other. They are taken out of those that are left. */
	private static List<Space> angolo(Interior in, Ospedali.Corpo corpo, String ward, List<Space> rooms, int[] dist) {
		Space seed = rooms.stream().filter(s -> lontano(s, dist) < Integer.MAX_VALUE).max(Comparator.<Space>comparingInt(s -> lontano(s, dist)).thenComparingInt(s -> s.id)).orElse(null);
		List<Space> mine = new ArrayList<>();
		if (seed == null) {
			return mine;
		}
		double[] at = mezzo(in, seed);
		List<Space> near = new ArrayList<>(rooms);
		near.sort(Comparator.<Space>comparingDouble(s -> Math.hypot(mezzo(in, s)[0] - at[0], mezzo(in, s)[1] - at[1])).thenComparingInt(s -> s.id));
		double want = rooms.stream().mapToInt(Space::size).sum() * 0.45 * peso(corpo, ward);
		for (Space s : near) {
			if (want <= 0) {
				break;
			}
			mine.add(s);
			want -= s.size();
		}
		rooms.removeAll(mine);
		return mine;
	}

	/** The middle of a room, in columns of the plan. */
	private static double[] mezzo(Interior in, Space s) {
		double x = 0, z = 0;
		int w = in.plot.w;
		for (int i : s.cells) {
			x += i % w;
			z += i / w;
		}
		return new double[] {x / s.size(), z / s.size()};
	}

	/** The rooms of a storey among its wards: side by side along the longest way of the building. */
	private static void piano(Interior in, Ospedali.Corpo corpo, int k, List<Space> rooms, Map<Space, Camera> out) {
		List<String> wards = corpo.piano(k);
		if (rooms.isEmpty()) {
			return;
		}
		Plot p = in.plot;
		int from = -1;
		for (int i = 0; i < p.kind.length && from < 0; i++) {
			from = in.stairs.role[i] == Stairs.LANDING ? i : -1;
		}
		int[] dist = passi(in, k, from >= 0 ? from : rooms.getFirst().cells[0]);
		// the longest way: that of the largest spread of the rooms
		double sx = 0, sz = 0, n = 0, xx = 0, zz = 0, xz = 0;
		Map<Space, double[]> middle = new HashMap<>();
		for (Space s : rooms) {
			double x = 0, z = 0;
			for (int i : s.cells) {
				x += i % p.w;
				z += i / p.w;
			}
			middle.put(s, new double[] {x / s.size(), z / s.size()});
			sx += x;
			sz += z;
			n += s.size();
		}
		for (Space s : rooms) {
			double[] m = middle.get(s);
			double dx = m[0] - sx / n, dz = m[1] - sz / n;
			xx += dx * dx * s.size();
			zz += dz * dz * s.size();
			xz += dx * dz * s.size();
		}
		double angle = 0.5 * Math.atan2(2 * xz, xx - zz), ax = Math.cos(angle), az = Math.sin(angle);
		rooms.sort(Comparator.<Space>comparingDouble(s -> middle.get(s)[0] * ax + middle.get(s)[1] * az).thenComparingInt(s -> s.id));
		int[] number = {0};
		double done = 0, all = wards.stream().mapToDouble(w -> peso(corpo, w)).sum(), upTo = 0;
		int at = 0;
		for (int w = 0; w < wards.size(); w++) {
			List<Space> mine = new ArrayList<>();
			upTo += peso(corpo, wards.get(w));
			while (at < rooms.size() && (w == wards.size() - 1 || done < n * upTo / all)) {
				done += rooms.get(at).size();
				mine.add(rooms.get(at++));
			}
			corsia(in, corpo, k, wards.get(w), mine, dist, out, number);
		}
	}

	private static void corsia(Interior in, Ospedali.Corpo corpo, int k, String ward, List<Space> rooms, int[] dist, Map<Space, Camera> out, int[] number) {
		boolean studies = ward.equals("ambulatori"), offices = ward.equals("direzione"), byDay = corpo.diurni().contains(ward) || List.of("oncologia", "dialisi", "chirurgia_giorno", "radioterapia").contains(ward);
		if (!studies && !offices) {
			esaudisci(in, reparto(corpo, ward, rooms.size()), rooms, dist, ward, k, out, number);
		}
		rooms.sort(Comparator.<Space>comparingInt(s -> lontano(s, dist)).thenComparingInt(s -> s.id));
		int n = 0;
		for (Space s : rooms) {
			Stanza what;
			if (s.size() < 9) {
				what = Stanza.DEPOSITO;
			} else if (s.use == Use.WAITING) {
				what = ward.equals("blocco") ? Stanza.DEPOSITO : Stanza.ATTESA;
			} else if (studies || byDay) {
				what = n++ % 5 == 4 ? Stanza.MEDICI : Stanza.AMBULATORIO;
			} else if (offices) {
				what = Stanza.UFFICIO;
			} else if (ward.equals("blocco") || ward.equals("rianimazione") || s.light == 0) {
				what = SERVIZIO[n++ % SERVIZIO.length];
			} else {
				what = Stanza.DEGENZA;
			}
			out.put(s, new Camera(s, what, ward, k * 100 + ++number[0]));
		}
	}

	// ------------------------------------------------------------------ what stands in them

	/** Furnishes a room of a hospital; false for what every house has, and for any other house. */
	boolean furnish(Space s) {
		if (!in.ospedale()) {
			return false;
		}
		Camera room = in.camere.get(s);
		if (room == null) {
			if (s.use == Use.CORRIDOR || s.use == Use.HALL) {
				f.enter(s);
				corridoio();
				return true;
			}
			return false;
		}
		f.enter(s);
		switch (room.stanza) {
			case ATRIO -> atrio();
			case CUP -> cup();
			case BAR -> bar();
			case CAPPELLA -> cappella();
			case PRELIEVI -> prelievi();
			case VOLONTARI -> volontari();
			case ATTESA_PS -> attesaPronto();
			case TRIAGE -> triage();
			case VISITA, AMBULATORIO -> visita(room.stanza == Stanza.VISITA);
			case CODICE_ROSSO -> rosso();
			case OSSERVAZIONE -> osservazione();
			case RADIOLOGIA -> radiologia();
			case TAC -> tac();
			case ECOGRAFIA -> ecografia();
			case RADIOTERAPIA -> radioterapia();
			case DEGENZA -> degenza(room.reparto);
			case INFERMIERI -> infermieri();
			case MEDICI -> medici();
			case SOGGIORNO -> soggiorno();
			case ATTESA -> attesa();
			case UTIC, STROKE, TERAPIA, RISVEGLIO -> seguiti();
			case NIDO -> nido();
			case PARTO -> parto();
			case GIOCHI -> giochi();
			case DIALISI, DAY_HOSPITAL -> poltrone();
			case PALESTRA -> palestra();
			case PREPARAZIONE -> preparazione();
			case SALA_OPERATORIA, EMODINAMICA -> sala();
			case UFFICIO -> ufficio();
			case SPOGLIATOIO -> spogliatoio();
			case DEPOSITO -> deposito();
		}
		in.customers.removeIf(c -> c[3] == 0 && c[4] == f.floor && in.at(c[0], c[1], s.storey) == s && !f.clear(p.index(c[0], c[1])));
		return true;
	}

	/** The plates over the doors, on the side one comes from; the first room of a ward has that of the ward. By the stairs of every storey the board that says what is where. */
	void targhe() {
		if (in.camere == null) {
			return;
		}
		Map<String, Space> first = new HashMap<>();
		for (Camera c : in.camere.values()) {
			if (c.space.storey > 0 && c.stanza != Stanza.DEPOSITO) {
				first.putIfAbsent(c.space.storey + c.reparto, c.space);
			}
		}
		for (Space s : in.spaces) {
			if (s.storey > 0 && s.use == Use.CORRIDOR && in.stairs.kind == Stairs.Kind.DOGLEG) {
				int landing = in.stairs.feet().length == 0 ? -1 : in.stairs.feet()[0];
				f.enter(s);
				f.quadro("tabella_" + Ospedali.di(p.building.osmRef()).presidio(), 2, (i, d) -> {
					int away = landing < 0 ? 0 : Math.abs(i % p.w - landing % p.w) + Math.abs(i / p.w - landing / p.w);
					return away > 16 ? -1 : 20 - away;
				});
			}
		}
		for (int[] d : in.doors) {
			int to = d[1] + p.step[d[2]], from = d[1] - p.step[d[2]], id = in.rooms[d[0]][to];
			Camera room = id > 0 ? in.camere.get(in.spaces.get(id - 1)) : null;
			String plate = room == null ? null : first.get(room.space.storey + room.reparto) == room.space ? "targa_rep_" + room.reparto : room.stanza.targa();
			if (plate != null) {
				f.targa(plate, d[0], from, d[2]);
			}
		}
	}

	private void parete(String id, int many) {
		for (int k = 0; k < many; k++) {
			f.place(id, true, (i, d) -> 2 + (f.beside(i, d) ? 2 : 0) + f.corner(i, d));
		}
	}

	private void solo(String id, int many) {
		for (int k = 0; k < many; k++) {
			f.place(id, true, (i, d) -> 1 + f.corner(i, d));
		}
	}

	private void appende(String id, int row) {
		f.hang(id, row, (i, d) -> 1);
	}

	private void posto(int cell, int way) {
		in.posts.add(new int[] {p.x(cell), p.z(cell), way, f.floor});
	}

	private void siede(Piece seat) {
		if (seat != null) {
			for (int c : seat.floor()) {
				in.customers.add(new int[] {p.x(c), p.z(c), seat.facing(), 1, f.floor});
			}
		}
	}

	private void panche(int many) {
		for (int k = 0; k < many; k++) {
			siede(f.place("panca_attesa", true, (i, d) -> 3 + (f.beside(i, d) ? 1 : 0) - f.away(i) * 0.02));
		}
	}

	private void pianta() {
		if (f.left() >= 9) {
			f.place("pianta_salotto", true, (i, d) -> (f.lit(i) ? 2 : 1) + f.corner(i, d) * 2);
		}
	}

	private void quadro() {
		String[] all = {"quadro_saline", "quadro_barca", "quadro_erice", "quadro_egadi"};
		appende(all[f.pick(4)], 2);
	}

	/** A desk with who works at it, and a chair before it for who comes. */
	private Piece scrivania(boolean guest) {
		Piece desk = f.place("scrivania_ufficio", false, (i, d) -> {
			int right = p.step[d + 1 & 3], behind = i - p.step[d];
			return f.free(behind) && f.free(behind + right) ? 2 + (f.wall(behind, d + 2 & 3, 1) ? 2 : 0) + (f.lit(i) ? 0.5 : 0) : -1;
		});
		if (desk != null) {
			int right = p.step[desk.facing() + 1 & 3], behind = desk.cell() + right - p.step[desk.facing()], before = desk.cell() + p.step[desk.facing()];
			if (f.chair("sedia_ufficio", behind, desk.facing())) {
				posto(behind, desk.facing());
			}
			if (guest && f.chair("sedia_moderna", before, desk.facing() + 2 & 3)) {
				in.customers.add(new int[] {p.x(before), p.z(before), desk.facing() + 2 & 3, 1, f.floor});
			}
		}
		return desk;
	}

	/** Beds in a row, their heads to the wall: beside each a cabinet or what follows the heart, a curtain between one and the next. */
	private int letti(int many, boolean followed, boolean curtains) {
		int done = 0;
		int[] row = {-1, 0};
		for (int k = 0; k < many; k++) {
			Piece bed = f.place("letto_ospedale", true, (i, d) -> {
				int right = p.step[d + 1 & 3];
				if (!f.free(i + right) || !f.clear(i + p.step[d] + right) && !f.clear(i + p.step[d] - right)) {
					return -1;
				}
				double w = 3 + (f.free(i - right) ? 0.6 : 0) - (f.beside(i, d) && !f.free(i - right) && !f.free(i + right) ? 2 : 0);
				if (row[0] >= 0 && d == row[1]) {
					int away = Math.abs((i - row[0]) % p.w) + Math.abs(i / p.w - row[0] / p.w);
					boolean line = d % 2 == 0 ? i / p.w == row[0] / p.w : i % p.w == row[0] % p.w;
					w += line && away % 3 == 0 ? 2.5 : line ? 0.5 : 0;
				}
				return w;
			});
			if (bed == null) {
				break;
			}
			if (row[0] < 0) {
				row[0] = bed.cell();
				row[1] = bed.facing();
			}
			int right = p.step[bed.facing() + 1 & 3];
			f.put(followed ? "monitor_parametri" : "comodino_ospedale", bed.cell() + right, bed.facing(), !followed || f.wall(bed.cell() + right, bed.facing() + 2 & 3, 2));
			if (curtains) {
				f.put("tenda_corsia", bed.cell() - right, bed.facing(), f.wall(bed.cell() - right, bed.facing() + 2 & 3, 2));
			} else if (followed || k % 3 == 1) {
				f.put("asta_flebo", bed.cell() - right, bed.facing(), f.wall(bed.cell() - right, bed.facing() + 2 & 3, 2));
			}
			done++;
		}
		return done;
	}

	// -- down

	private void atrio() {
		int size = f.s.size();
		Piece desk = f.place("banco_piantone", false, (i, d) -> {
			int right = p.step[d + 1 & 3], behind = i - p.step[d];
			return f.free(behind) && f.free(behind + right) ? 3 - Math.abs(f.away(i) - 5) * 0.3 : -1;
		});
		if (desk != null) {
			int behind = desk.cell() - p.step[desk.facing()];
			f.hold(behind);
			posto(behind, desk.facing());
			f.chair("sedia_ufficio", behind + p.step[desk.facing() + 1 & 3], desk.facing());
			int before = desk.cell() + 2 * p.step[desk.facing()];
			if (f.clear(before)) {
				in.customers.add(new int[] {p.x(before), p.z(before), desk.facing() + 2 & 3, 0, f.floor});
			}
		}
		String presidio = Ospedali.di(p.building.osmRef()).presidio();
		f.quadro("tabella_" + presidio, 2, (i, d) -> 4 - f.away(i) * 0.15);
		if (presidio.equals("paolo_borsellino")) { // who it is named after: in the hall, where everybody passes
			f.quadro("targa_borsellino", 2, (i, d) -> 3 - f.away(i) * 0.05);
		}
		solo("dispenser_gel", 1);
		solo("sedia_rotelle", size >= 30 ? 2 : 1);
		panche(Math.clamp(size / 12, 1, 6));
		solo("distributore_automatico", size >= 40 ? 2 : 1);
		appende("defibrillatore", 2);
		appende("orologio_parete", 2);
		pianta();
		quadro();
	}

	/** The windows of the bookings: the clerks behind them, a number to take, where one waits. */
	private void cup() {
		int size = f.s.size();
		int[] place = f.counter(2, 6);
		int windows = 0;
		for (int k = 0; place != null && k + 1 < place[2]; k += 2) {
			int cell = place[0] + k * p.step[place[1] + 1 & 3];
			Piece w = f.put("sportello", cell, place[1], false);
			if (w != null) {
				int behind = cell - p.step[place[1]], before = cell + 2 * p.step[place[1]];
				f.hold(behind);
				posto(behind, place[1]);
				if (f.clear(before)) {
					in.customers.add(new int[] {p.x(before), p.z(before), place[1] + 2 & 3, 0, f.floor});
				}
				windows++;
			}
		}
		if (windows == 0) {
			scrivania(true);
		}
		solo("eliminacode", 1);
		f.board("tabellone_attesa");
		panche(Math.clamp(size / 12, 1, 4));
		appende("calendario", 2);
		pianta();
	}

	private void bar() {
		int size = f.s.size();
		int[] place = f.counter(3, 6);
		String[] front = {"cassa_bar", "vetrina_dolci", "bancone_bar", "vetrina_tavola_calda", "bancone_bar", "bancone_bar"};
		Piece coffee = null;
		for (int k = 0; place != null && k < place[2]; k++) {
			int cell = place[0] + k * p.step[place[1] + 1 & 3], wall = cell - 2 * p.step[place[1]];
			Piece piece = f.put(front[k], cell, place[1], false);
			f.put("scaffale_bottiglie", wall, place[1], true);
			coffee = k == 2 ? piece : coffee;
			if (piece != null && k % 2 == 1) {
				int behind = cell - p.step[place[1]], before = cell + p.step[place[1]];
				f.hold(behind);
				posto(behind, place[1]);
				in.customers.add(new int[] {p.x(before), p.z(before), place[1] + 2 & 3, 0, f.floor});
			}
		}
		if (coffee != null) {
			f.on(coffee, 0, "macchina_caffe_leva", coffee.facing());
		}
		solo("frigo_bibite", 1);
		int before = f.pieces.size();
		for (int k = 0; k < Math.clamp(size / 11, 1, 5); k++) {
			f.table("tavolino_bar", "sedia_bistrot", 2);
		}
		for (Piece seat : f.pieces.subList(before, f.pieces.size())) {
			if (seat.id().equals("sedia_bistrot")) {
				siede(seat);
			}
		}
		solo("pila_giornali", 1);
		appende("orologio_parete", 2);
		quadro();
	}

	/** Plain: a table with flowers, some benches, the light. Whoever wants to be quiet for a while comes here, whatever he believes. */
	private void cappella() {
		Piece table = f.place("tavolo_bianco", true, (i, d) -> {
			int n = 0;
			for (int c = i + p.step[d]; f.clear(c) && n < 9; c += p.step[d]) {
				n++;
			}
			int right = p.step[d + 1 & 3];
			return n < 4 ? -1 : n + (f.free(i + right) ? 0.5 : 0) + (f.free(i - right) ? 0.5 : 0);
		});
		if (table != null) {
			f.on(table, 0, "fiori_chiesa", table.facing());
			int right = p.step[table.facing() + 1 & 3], ahead = p.step[table.facing()];
			f.put("candeliere_votivo", table.cell() + right, table.facing(), true);
			for (int row = 3; row <= 9; row += 2) {
				for (int side : new int[] {-1, 1}) {
					int cell = table.cell() + row * ahead + (side > 0 ? 2 : -1) * right;
					siede(cell >= 0 && cell < p.kind.length ? f.put("banco_chiesa", cell, table.facing() + 2 & 3, false) : null);
				}
			}
		}
		solo("leggio", 1);
		pianta();
	}

	private void prelievi() {
		int size = f.s.size();
		for (int k = 0; k < Math.clamp(size / 10, 1, 5); k++) {
			f.place("poltrona_prelievi", true, (i, d) -> 2 + (f.free(i + p.step[d + 1 & 3]) ? 0.6 : 0) + (f.lit(i) ? 0.4 : 0));
		}
		solo("armadio_farmaci", 1);
		solo("lavamani", 1);
		solo("carrello_corsia", 1);
		scrivania(false);
		panche(size >= 26 ? 2 : 1);
		appende("cartelle_cliniche", 2);
	}

	/** The room of the volunteers: a table, their vests, coffee. */
	private void volontari() {
		f.table("tavolo_bianco", "sedia_moderna", 4);
		solo("appendiabiti", 1);
		solo("libreria_bianco", 1);
		solo("sedia_rotelle", 1);
		solo("carrello_libri", 1);
		solo("distributore_acqua", 1);
		appende("bacheca", 1);
		quadro();
		pianta();
	}

	// -- the emergency room

	private void triage() {
		Piece desk = f.place("banco_triage", false, (i, d) -> {
			int right = p.step[d + 1 & 3], behind = i - p.step[d];
			return f.free(behind) && f.free(behind + right) ? 3 - f.away(i) * 0.05 + (f.wall(behind, d + 2 & 3, 1) ? 1.5 : 0) : -1;
		});
		if (desk != null) {
			int behind = desk.cell() + p.step[desk.facing() + 1 & 3] - p.step[desk.facing()], before = desk.cell() + 2 * p.step[desk.facing()];
			if (f.chair("sedia_ufficio", behind, desk.facing())) {
				posto(behind, desk.facing());
			}
			if (f.clear(before)) {
				in.customers.add(new int[] {p.x(before), p.z(before), desk.facing() + 2 & 3, 0, f.floor});
			}
		} else {
			scrivania(true);
		}
		f.place("lettino_medico", true, (i, d) -> 2 + f.corner(i, d));
		solo("monitor_parametri", 1);
		solo("dispenser_gel", 1);
		solo("sedia_rotelle", 1);
		appende("cartelle_cliniche", 2);
		appende("orologio_parete", 2);
	}

	private void attesaPronto() {
		int size = f.s.size();
		f.board("tabellone_attesa");
		solo("eliminacode", 1);
		panche(Math.clamp(size / 8, 2, 8));
		solo("distributore_automatico", size >= 26 ? 2 : 1);
		solo("dispenser_gel", 1);
		solo("sedia_rotelle", 1);
		appende("televisore", 2);
		appende("orologio_parete", 2);
		appende("defibrillatore", 2);
		pianta();
	}

	/** Where somebody listens and looks: a desk, the couch behind its screen, the light box. */
	private void visita(boolean emergency) {
		scrivania(true);
		Piece couch = f.place("lettino_medico", true, (i, d) -> 2 + f.corner(i, d));
		if (couch != null && f.s.size() >= 18) {
			f.place("paravento", false, (i, d) -> {
				int away = Math.abs(i % p.w - couch.cell() % p.w) + Math.abs(i / p.w - couch.cell() / p.w);
				return away > 4 ? -1 : 3 - away * 0.4;
			});
		}
		solo("armadio_farmaci", 1);
		solo("lavamani", 1);
		if (emergency) {
			solo("monitor_parametri", 1);
		}
		f.board("negatoscopio");
		solo("dispenser_gel", 1);
		appende(f.pick(2) == 0 ? "calendario" : "orologio_parete", 2);
		pianta();
	}

	/** Where the worst arrive: two places, everything at hand. */
	private void rosso() {
		letti(Math.clamp(f.s.size() / 14, 1, 3), true, true);
		solo("carrello_sala", 1);
		solo("armadio_farmaci", 1);
		solo("ecografo", 1);
		solo("lavamani", 1);
		appende("defibrillatore", 2);
		appende("orologio_parete", 2);
	}

	/** Where one stays some hours: eight beds where there is room for them, a curtain beside each. */
	private void osservazione() {
		letti(Math.clamp(f.s.size() / 7, 2, 8), false, true);
		scrivania(false);
		solo("carrello_corsia", 1);
		solo("armadio_farmaci", 1);
		solo("dispenser_gel", 1);
		appende("orologio_parete", 2);
	}

	private void radiologia() {
		f.place("tavolo_radiologico", true, (i, d) -> 4 + f.away(i) * 0.08);
		f.board("negatoscopio");
		if (f.s.size() >= 20) {
			f.place("paravento", false, (i, d) -> 2 - f.away(i) * 0.1);
		}
		scrivania(false);
		solo("appendiabiti", 1);
		solo("sedia_rotelle", 1);
	}

	/** The ring with its couch before it, whoever works it at a desk aside. */
	private void tac() {
		Piece ring = f.place("tac_anello", false, (i, d) -> {
			int right = p.step[d + 1 & 3], ahead = p.step[d], middle = i + right;
			if (!f.free(middle + ahead) || !f.free(middle + 2 * ahead) || !f.clear(middle + 3 * ahead)) {
				return -1;
			}
			return 4 + (f.wall(middle, d + 2 & 3, 2) ? 1.5 : 0) + f.away(i) * 0.05;
		});
		if (ring != null) {
			int middle = ring.cell() + p.step[ring.facing() + 1 & 3];
			f.put("tac_lettino", middle + p.step[ring.facing()], ring.facing(), false);
		}
		scrivania(false);
		f.board("negatoscopio");
		solo("sedia_rotelle", 1);
	}

	/** The great machine with its couch before it: nobody but who lies there is in the room while it works, and on the wall there is the sea. */
	private void radioterapia() {
		Piece machine = f.place("acceleratore", false, (i, d) -> {
			int right = p.step[d + 1 & 3], ahead = p.step[d], middle = i + right;
			if (!f.free(middle + ahead) || !f.free(middle + 2 * ahead) || !f.clear(middle + 3 * ahead)) {
				return -1;
			}
			return 4 + (f.wall(i, d + 2 & 3, 1) && f.wall(middle, d + 2 & 3, 1) ? 3 : 0) + f.away(i) * 0.05;
		});
		if (machine != null) {
			int middle = machine.cell() + p.step[machine.facing() + 1 & 3];
			f.put("tac_lettino", middle + p.step[machine.facing()], machine.facing(), false);
		}
		solo("armadio_bianco", 1);
		solo("lavamani", 1);
		appende("quadro_egadi", 2);
		appende("orologio_parete", 2);
	}

	private void ecografia() {
		Piece couch = f.place("lettino_medico", true, (i, d) -> 3 + f.corner(i, d));
		f.place("ecografo", false, (i, d) -> {
			if (couch == null) {
				return 1;
			}
			int away = Math.abs(i % p.w - couch.cell() % p.w) + Math.abs(i / p.w - couch.cell() / p.w);
			return away > 4 ? -1 : 4 - away;
		});
		scrivania(false);
		solo("lavamani", 1);
		solo("appendiabiti", 1);
	}

	// -- the wards

	private void degenza(String ward) {
		int size = f.s.size();
		letti(Math.clamp(size / 10, 1, 4), false, false);
		solo("armadio_bianco", size >= 22 ? 2 : 1);
		siede(f.place(ward.equals("pediatria") ? "poltrona_verde" : "poltrona_beige", true, (i, d) -> f.lit(i) ? 2 : 1));
		if (f.left() >= 9) {
			f.table("tavolo_bianco", "sedia_moderna", 2);
		}
		appende("televisore", 2);
		if (ward.equals("pediatria")) {
			solo("cavallo_dondolo", 1);
		} else if (ward.equals("ostetricia")) {
			solo("culla_vuota", 1);
		}
		quadro();
	}

	/** Beds that are followed hour by hour: the heart, the brain, who wakes up after the theatre. */
	private void seguiti() {
		letti(Math.clamp(f.s.size() / 9, 2, 8), true, false);
		scrivania(false);
		solo("carrello_corsia", 1);
		solo("armadio_farmaci", 1);
		solo("lavamani", 1);
		appende("orologio_parete", 2);
	}

	private void infermieri() {
		scrivania(true);
		if (f.s.size() >= 20) {
			scrivania(false);
		}
		solo("armadio_farmaci", 2);
		solo("carrello_corsia", 1);
		solo("carrello_pranzo", f.s.size() >= 16 ? 1 : 0);
		solo("lavamani", 1);
		appende("cartelle_cliniche", 2);
		appende("orologio_parete", 2);
		solo("appendiabiti", 1);
	}

	private void medici() {
		scrivania(true);
		solo("libreria_bianco", 2);
		siede(f.place("divano_beige", true, (i, d) -> 2));
		f.board("negatoscopio");
		solo("schedario", 1);
		appende("calendario", 2);
		pianta();
	}

	private void soggiorno() {
		siede(f.place("divano_verde", true, (i, d) -> f.lit(i) ? 3 : 2));
		siede(f.place("poltrona_verde", true, (i, d) -> 2 + (f.beside(i, d) ? 1 : 0)));
		appende("televisore", 2);
		f.table("tavolo_carte", "sedia_moderna", 4);
		solo("libreria_bianco", 1);
		solo("distributore_acqua", 1);
		quadro();
		pianta();
	}

	private void attesa() {
		panche(Math.clamp(f.s.size() / 8, 1, 5));
		solo("distributore_acqua", 1);
		solo("dispenser_gel", 1);
		pianta();
		appende("orologio_parete", 2);
		quadro();
	}

	/** The nursery: some cots with who has just arrived, some that wait, one that keeps warm. */
	private void nido() {
		int size = f.s.size();
		for (int k = 0; k < Math.clamp(size / 4, 2, 8); k++) {
			String id = k % 4 == 3 ? "culla_vuota" : "culla_nido";
			f.place(id, false, (i, d) -> 2 + (f.beside(i, d) ? 1.5 : 0) - (f.lit(i) ? 0 : 0.3));
		}
		solo("incubatrice", 1);
		siede(f.place("poltrona_beige", true, (i, d) -> f.lit(i) ? 2 : 1));
		solo("lavamani", 1);
		scrivania(false);
		solo("armadio_bianco", 1);
	}

	private void parto() {
		letti(1, true, true);
		solo("culla_vuota", 1);
		siede(f.place("poltrona_beige", true, (i, d) -> 2));
		solo("carrello_sala", 1);
		solo("lavamani", 1);
		solo("armadio_farmaci", 1);
		appende("orologio_parete", 2);
		pianta();
	}

	private void giochi() {
		f.quadro("murale_ragazzi", 1, (i, d) -> 2);
		f.table("tavolo_bianco", "sedia_moderna", 4);
		solo("cavallo_dondolo", 2);
		solo("casetta_libri", 1);
		siede(f.place("divano_verde", true, (i, d) -> 2));
		appende("disegno_vvf", 2);
		appende("televisore", 2);
	}

	/** Armchairs in a row, a machine beside each, the television: people who come three times a week and know one another. */
	private void poltrone() {
		int size = f.s.size();
		for (int k = 0; k < Math.clamp(size / 8, 2, 8); k++) {
			Piece chair = f.place("poltrona_prelievi", true, (i, d) -> {
				int right = p.step[d + 1 & 3];
				return f.free(i + right) ? 2 + (f.lit(i) ? 0.3 : 0) : -1;
			});
			if (chair == null) {
				break;
			}
			int beside = chair.cell() + p.step[chair.facing() + 1 & 3];
			f.put(k % 2 == 0 ? "monitor_parametri" : "asta_flebo", beside, chair.facing(), f.wall(beside, chair.facing() + 2 & 3, 2));
		}
		scrivania(false);
		appende("televisore", 2);
		solo("carrello_corsia", 1);
		solo("libreria_bianco", 1);
		pianta();
	}

	private void palestra() {
		int size = f.s.size();
		for (int k = 0; k < Math.clamp(size / 20, 1, 3); k++) {
			solo("spalliera_palestra", 1);
			f.place("tappeto_palestra", false, (i, d) -> 2);
		}
		solo("cyclette", 2);
		solo("specchio_lungo", 1);
		f.place("lettino_medico", true, (i, d) -> 2 + f.corner(i, d));
		scrivania(false);
	}

	// -- the theatres

	private void preparazione() {
		letti(Math.clamp(f.s.size() / 14, 1, 3), true, true);
		solo("armadio_farmaci", 1);
		solo("carrello_sala", 1);
		solo("lavamani", 2);
		appende("orologio_parete", 2);
	}

	/** The table under its lamp, in the middle; what is covered stays covered. */
	private void sala() {
		Piece table = f.place("tavolo_operatorio", false, (i, d) -> {
			double room = 0;
			for (int w = 0; w < 4; w++) {
				int n = 0;
				for (int c = i + p.step[w]; f.clear(c) && n < 5; c += p.step[w]) {
					n++;
				}
				room += Math.min(n, 4) - Math.abs(n - 3) * 0.1;
			}
			return room;
		});
		if (table != null) {
			f.sopra("lampada_scialitica", table.floor()[0]);
			f.place("monitor_parametri", false, (i, d) -> {
				int away = Math.abs(i % p.w - table.cell() % p.w) + Math.abs(i / p.w - table.cell() / p.w);
				return away < 2 || away > 3 ? -1 : 3 - away * 0.5;
			});
		}
		solo("carrello_sala", 2);
		solo("lavamani", 1);
		solo("armadio_farmaci", 1);
		f.board("negatoscopio");
		appende("orologio_parete", 2);
	}

	// -- the rest

	private void ufficio() {
		scrivania(true);
		if (f.s.size() >= 26) {
			scrivania(true);
		}
		solo("schedario", 2);
		solo("libreria_bianco", 1);
		solo("fotocopiatrice", f.s.size() >= 20 ? 1 : 0);
		solo("pila_pratiche", 1);
		appende("calendario", 2);
		pianta();
	}

	private void spogliatoio() {
		parete("armadio_bianco", Math.clamp(f.s.size() / 6, 1, 7));
		f.place("panca_attesa", false, (i, d) -> 2 + f.away(i) * 0.05);
		solo("lavamani", 1);
		solo("specchio_lungo", 1);
		solo("appendiabiti", 1);
	}

	private void deposito() {
		int size = f.s.size();
		solo("carrello_corsia", size >= 9 ? 1 : 0);
		solo("carrello_pranzo", size >= 12 ? 1 : 0);
		solo("sedia_rotelle", size >= 9 ? 2 : 1);
		parete("armadio_farmaci", Math.clamp(size / 9, 1, 4));
		solo("barella_chiusa", size >= 12 ? 1 : 0);
		solo("scatoloni", Math.clamp(size / 10, 1, 4));
	}

	/** Along the corridors: what is parked there, the gel, where one sits down a moment. Never so much that a stretcher does not pass. */
	private void corridoio() {
		int size = f.s.size();
		appende("uscita_sicurezza", Math.min(3, f.rows));
		if (f.s.use == Use.HALL || size < 20) {
			return;
		}
		boolean wide = largo();
		for (int k = 0; k < Math.clamp(size / 60, 1, 4); k++) {
			f.hang("defibrillatore", 2, (i, d) -> f.away(i) * 0.01);
			f.hang("quadro_" + new String[] {"saline", "barca", "erice", "egadi"}[f.pick(4)], 2, (i, d) -> 1);
			if (wide) {
				f.place(k % 2 == 0 ? "panca_attesa" : "carrello_corsia", true, (i, d) -> 1);
				f.place(k % 2 == 0 ? "sedia_rotelle" : "barella_chiusa", true, (i, d) -> 1);
			}
		}
	}

	/** Whether three can walk side by side in most of it. */
	private boolean largo() {
		int n = 0;
		for (int i : f.s.cells) {
			n += f.clear(i + 1) && f.clear(i - 1) && f.clear(i + p.w) && f.clear(i - p.w) ? 1 : 0;
		}
		return n * 4 >= f.s.size();
	}

	/** The columns of a storey where a piece stands, with the way it looks: {x, z, way}, in the order of the grid. */
	public static List<int[]> dove(Interior in, Space s, String id) {
		List<int[]> out = new ArrayList<>();
		String head = "trapani_mafia:" + id + "[facing=";
		int y = in.plot.floors[s.storey] + 1;
		for (int i : s.cells) {
			String here = in.blocks.get(i, y);
			if (here != null && here.startsWith(head) && (!here.contains("part=") || here.endsWith("part=0]"))) {
				String way = here.substring(head.length(), here.indexOf(here.contains(",") ? "," : "]"));
				out.add(new int[] {in.plot.x(i), in.plot.z(i), Arrays.asList(Plot.WAY).indexOf(way)});
			}
		}
		return out;
	}
}
