package it.trapanimafia.quotidiano.serate;

import it.trapanimafia.realestate.compra.Disegno;

import java.util.List;

/**
 * The three films of the town (phase 32 [AD-33]): ours, eight pictures each and a line under it, with the interval after the fourth as it should be. «L'ultimo schifazzo», of a master carpenter and his hundredth boat; «Il commissario Scirocco e il
 * parcheggio scomparso»; «Amore a Birgi», of two suitcases that are the same. Drawn here with a few shapes, letterboxed. Pure.
 */
final class Film {
	static final List<String> TITOLI = List.of("schifazzo", "scirocco", "birgi");
	static final int SCENE = 8, INTERVALLO = 4;
	private static final int L = Disegno.LARGO, H = 100, SOPRA = 9, SOTTO = 91;

	private Film() {
	}

	/** Which film there is on an evening, in which hall: they change every three days, and no two halls have the same. */
	static String stasera(long day, int hall) {
		return TITOLI.get((int) Math.floorMod(day / 3 + hall, (long) TITOLI.size()));
	}

	static Disegno scena(String film, int n) {
		Disegno d = new Disegno(H);
		switch (film + n) {
			case "schifazzo0" -> mare(cielo(d, 0xE8A66C, 0xF4D29A), 62, 0x3E6E86).poligono(0xF7E7B8, 84, 62, 88, 50, 98, 46, 108, 50, 112, 62);
			case "schifazzo1" -> scalo(d, 0x6E5638, 4);
			case "schifazzo2" -> scalo(d, 0x7E6646, 4);
			case "schifazzo3" -> scalo(d, 0x8E7650, 7);
			case "schifazzo4" -> mare(cielo(d, 0x1C2634, 0x2C3A4C), 48, 0x24384A);
			case "schifazzo5" -> mare(cielo(d, 0x9CCBE4, 0xCFE6F0), 50, 0x3E7E9E).pieno(0, 66, L, SOTTO, 0xC9B48A);
			case "schifazzo6" -> mare(cielo(d, 0xF0A05C, 0xF7CF8E), 56, 0x4A7488).pieno(120, 34, 140, 54, 0xFFF0B8);
			case "schifazzo7" -> scalo(d, 0x8E7650, 0);
			case "scirocco0", "scirocco4" -> strada(d, 0x1A2030, 0x2E3548, 0x3A3E48, true);
			case "scirocco1", "scirocco3" -> d.pieno(0, 0, L, H, 0x4A4438).pieno(0, 70, L, SOTTO, 0x2E2A24);
			case "scirocco2" -> d.pieno(0, 0, L, H, 0x8A8678).pieno(0, 72, L, SOTTO, 0x55524A);
			case "scirocco5" -> cielo(d, 0x14203A, 0x24344E).pieno(136, 16, 150, 30, 0xF4EFD8).pieno(0, 72, L, SOTTO, 0x6E5A4C);
			case "scirocco6" -> strada(d, 0x7FB8DC, 0xD9C6A0, 0x6A6E76, false);
			case "scirocco7" -> strada(d, 0x9CCBE4, 0xD9C6A0, 0x6A6E76, false);
			case "birgi0", "birgi7" -> cielo(d, 0x8FC6E8, 0xD4EAF4).pieno(0, 66, L, SOTTO, 0x7A8088).pieno(0, 70, L, 72, 0xF0F0EA).pieno(6, 42, 62, 66, 0xD8DADC).pieno(10, 48, 58, 56, 0x4A7FA8).pieno(26, 26, 36, 42, 0xD8DADC).pieno(23, 20, 39, 28, 0x4A7FA8);
			case "birgi1" -> d.pieno(0, 0, L, H, 0xB9BEC4).pieno(0, 68, L, SOTTO, 0x7C8188).pieno(8, 54, 172, 70, 0x2E3238).pieno(8, 52, 172, 55, 0x6A6F76);
			case "birgi2" -> d.pieno(0, 0, 89, H, 0xE8C9A0).pieno(91, 0, L, H, 0xA9C6DA).pieno(89, 0, 91, H, 0xF4EFE0);
			case "birgi3" -> cielo(d, 0xE88A5C, 0xF7C98E).pieno(0, 58, L, SOTTO, 0xC78E7A).pieno(4, 64, 84, 70, 0xE8B49A).pieno(92, 66, 176, 74, 0xE8B49A).pieno(20, 78, 120, 86, 0xE8B49A);
			case "birgi4" -> strada(d, 0x9CCBE4, 0xE0C9A4, 0x6A6E76, false);
			case "birgi5" -> strada(d, 0x7C8894, 0xA89A86, 0x4E545C, false);
			default -> d.pieno(0, 0, L, H, 0xE8D3AE).pieno(0, 70, L, SOTTO, 0xB5835A).pieno(110, 18, 150, 44, 0x9CCBE4).pieno(128, 18, 131, 44, 0xF4EFE0);
		}
		switch (film + n) {
			case "schifazzo0" -> barca(d, 62, 70, 40, 0x2A2420, 0x3A2E26);
			case "schifazzo1" -> persona(d, 132, 80, 30, 0x8C6A48, 0xD8D8D4, 1);
			case "schifazzo2" -> {
				persona(d, 122, 80, 30, 0x8C6A48, 0xD8D8D4, 0);
				persona(d, 26, 80, 28, 0xC2453A, 0x3A2620, 0).pieno(36, 70, 46, 80, 0x4A7FA8).pieno(39, 67, 43, 70, 0x2A2E33);
			}
			case "schifazzo3" -> {
				persona(d, 40, 80, 30, 0x8C6A48, 0xD8D8D4, 2);
				persona(d, 134, 80, 28, 0xC2453A, 0x3A2620, 2);
				for (int k = 0; k < 5; k++) {
					d.pieno(66 + k * 9, 20 + k % 2 * 4, 73 + k * 9, 30 + k % 2 * 4, 0xF4EFE0).pieno(66 + k * 9, 20 + k % 2 * 4, 73 + k * 9, 22 + k % 2 * 4, 0xC2453A);
				}
			}
			case "schifazzo4" -> {
				for (int k = 0; k < 4; k++) {
					d.poligono(k % 2 == 0 ? 0x35506A : 0x2C445A, k * 48 - 20, SOTTO, k * 48 + 8, 46 + k % 2 * 8, k * 48 + 34, 58, k * 48 + 60, SOTTO);
				}
				d.linea(0xF4EFD8, 138, 9, 130, 24, 137, 25, 126, 42).pieno(18, 44, 30, 78, 0x4A4038).pieno(21, 38, 27, 44, 0xF4DC8A);
			}
			case "schifazzo5" -> {
				barca(d, 78, 70, 54, 0xB5562F, 0xF4EFE0);
				for (int k = 0; k < 9; k++) {
					persona(d, 8 + k * 7, 88 - k % 3 * 2, 18, new int[] {0x3A6FB4, 0xE8B23A, 0x3E8F52, 0xC2453A}[k % 4], k % 3 == 0 ? 0xD8D8D4 : 0x3A2620, k % 2);
				}
			}
			case "schifazzo6" -> {
				barca(d, 70, 74, 62, 0x7A3E26, 0xF7E7C8);
				persona(d, 62, 72, 12, 0x8C6A48, 0xD8D8D4, 0);
				persona(d, 78, 72, 11, 0xC2453A, 0x3A2620, 0);
			}
			case "schifazzo7" -> d.pieno(50, 74, 130, 78, 0xC9A070).pieno(50, 78, 54, 86, 0x8A6A44).pieno(126, 78, 130, 86, 0x8A6A44).pieno(84, 34, 116, 54, 0xF4EFE0).linea(0x3A6FB4, 88, 48, 96, 51, 108, 50, 112, 46).linea(0x3A6FB4, 100, 48, 100, 38, 108, 46);
			case "scirocco0" -> persona(d, 60, 84, 34, 0xB59A6C, 0x2A2620, 0).pieno(54, 48, 72, 51, 0x3A322A).pieno(58, 44, 68, 49, 0x3A322A).linea(0xF4EFE0, 98, 84, 138, 84, 138, 74).linea(0xF4EFE0, 98, 84, 98, 74);
			case "scirocco1" -> persona(d.pieno(70, 58, 136, 63, 0x7A5A36).pieno(74, 63, 78, 82, 0x5E4428).pieno(128, 63, 132, 82, 0x5E4428).linea(0xC9CED3, 28, 18, 46, 24, 28, 30).linea(0xC9CED3, 46, 24, 64, 18).linea(0x9AA0A6, 46, 9, 46, 24), 102, 60, 30, 0xB59A6C, 0x2A2620, 0)
					.pieno(94, 28, 97, 32, 0x9CCBE4).pieno(110, 31, 113, 35, 0x9CCBE4);
			case "scirocco2" -> {
				for (int k = 0; k < 6; k++) {
					d.linea(0x9E9A8C, 0, 20 + k * 9, L, 20 + k * 9);
				}
				auto(d, 14, 78, 0xC2453A);
				sedia(d, 70, 78);
				d.poligono(0xC2352B, 100, 78, 111, 58, 122, 78).poligono(0xF4EFE0, 105, 75, 111, 64, 117, 75);
				persona(d, 146, 78, 28, 0x6B4A8C, 0xD8D8D4, 1);
			}
			case "scirocco3" -> sedia(d.poligono(0xF4DC8A, 84, 24, 60, 82, 120, 82, 96, 24).pieno(82, 16, 98, 24, 0x2A2E33).linea(0x2A2E33, 90, 9, 90, 16), 84, 78);
			case "scirocco4" -> {
				auto(d, 12, 84, 0x3A6FB4);
				auto(d, 66, 84, 0xF4EFE0);
				d.pieno(122, 56, 176, 84, 0xE07B2C).pieno(126, 60, 172, 70, 0x2A2E33).pieno(130, 82, 138, 88, 0x1E2024).pieno(160, 82, 168, 88, 0x1E2024);
			}
			case "scirocco5" -> {
				d.linea(0x9AA0A6, 0, 32, L, 28);
				for (int k = 0; k < 4; k++) {
					d.pieno(14 + k * 42, 31, 40 + k * 42, 60, k % 2 == 0 ? 0xE8E4D8 : 0xC9D4E4);
				}
				persona(d, 108, 82, 28, 0xB59A6C, 0x2A2620, 1).pieno(100, 53, 116, 56, 0x3A322A);
			}
			case "scirocco6" -> persona(d.pieno(96, 20, 150, 50, 0xE8B23A).pieno(110, 26, 134, 50, 0x5A4634).pieno(92, 50, 154, 53, 0x3A3E44).linea(0x3A3E44, 96, 42, 150, 42), 122, 50, 22, 0x6B4A8C, 0xD8D8D4, 1).pieno(136, 28, 146, 38, 0x3A6FB4).parola(138, 29, "P", 0xFFFFFF);
			case "scirocco7" -> persona(d, 40, 84, 26, 0xB59A6C, 0x2A2620, 0).pieno(34, 57, 48, 60, 0x3A322A);
			case "birgi0" -> {
				aereo(d, 92, 34, false);
				persona(d, 20, 86, 20, 0xC2453A, 0x3A2620, 0);
				persona(d, 160, 86, 21, 0x3A6FB4, 0x2A2620, 0);
			}
			case "birgi1" -> {
				valigia(d, 40, 53);
				valigia(d, 104, 53);
				persona(d, 24, 88, 26, 0xC2453A, 0x3A2620, 1);
				persona(d, 154, 88, 27, 0x3A6FB4, 0x2A2620, 1);
			}
			case "birgi2" -> {
				persona(d, 44, 90, 52, 0xC2453A, 0x3A2620, 0).pieno(57, 44, 61, 54, 0x2A2E33);
				persona(d, 136, 90, 54, 0x3A6FB4, 0x2A2620, 0).pieno(121, 42, 125, 52, 0x2A2E33);
				d.pieno(8, 66, 26, 82, 0x3E8F52).pieno(154, 68, 174, 80, 0xC9CED3);
			}
			case "birgi3" -> {
				mulino(d, 30, 60);
				mulino(d, 146, 60);
				persona(d, 48, 64, 12, 0xC2453A, 0x3A2620, 0);
				persona(d, 130, 64, 12, 0x3A6FB4, 0x2A2620, 0);
			}
			case "birgi4" -> {
				persona(d, 18, 82, 24, 0xC2453A, 0x3A2620, 0);
				persona(d, 164, 82, 25, 0x3A6FB4, 0x2A2620, 0);
				d.pieno(48, 52, 132, 84, 0xE07B2C).pieno(54, 56, 126, 68, 0x9CCBE4).pieno(60, 82, 72, 90, 0x1E2024).pieno(108, 82, 120, 90, 0x1E2024);
			}
			case "birgi5" -> {
				for (int k = 0; k < 22; k++) {
					d.linea(0x9CC0D8, 6 + k * 8, 12 + k * 29 % 50, 4 + k * 8, 20 + k * 29 % 50);
				}
				persona(d, 74, 86, 28, 0xC2453A, 0x3A2620, 0);
				persona(d, 90, 86, 30, 0x3A4A56, 0xD8D8D4, 0);
				persona(d, 107, 86, 29, 0x3A6FB4, 0x2A2620, 0);
				d.poligono(0x3E8F52, 60, 52, 72, 40, 90, 35, 108, 40, 120, 52).pieno(89, 50, 91, 66, 0x2A2E33);
			}
			case "birgi6" -> {
				d.pieno(40, 66, 140, 70, 0x8A5A36).pieno(46, 70, 50, 90, 0x6E4426).pieno(130, 70, 134, 90, 0x6E4426).pieno(74, 60, 106, 66, 0xF4F1EA).pieno(78, 56, 102, 61, 0xF0D27A);
				for (int k = 0; k < 7; k++) {
					d.pieno(80 + k * 3, 57 + k % 2 * 2, 82 + k * 3, 59 + k % 2 * 2, 0x3E6E34);
				}
				persona(d, 32, 88, 32, 0xC2453A, 0x3A2620, 0);
				persona(d, 148, 88, 33, 0x3A6FB4, 0x2A2620, 0);
			}
			default -> {
				aereo(d, 104, 18, true);
				persona(d, 78, 88, 24, 0xC2453A, 0x3A2620, 0);
				persona(d, 92, 88, 25, 0x3A6FB4, 0x2A2620, 1);
			}
		}
		return d.pieno(0, 0, L, SOPRA, 0x0C0C0E).pieno(0, SOTTO, L, H, 0x0C0C0E);
	}

	// ------------------------------------------------------------------ the properties

	private static Disegno cielo(Disegno d, int high, int low) {
		return d.pieno(0, 0, L, 36, high).pieno(0, 36, L, H, low);
	}

	private static Disegno mare(Disegno d, int y, int colour) {
		d.pieno(0, y, L, SOTTO, colour);
		for (int k = 0; k < 9; k++) {
			d.pieno(6 + k * 41 % 160, y + 5 + k * 7 % 26, 20 + k * 41 % 160, y + 6 + k * 7 % 26, colour + 0x1A1A14);
		}
		return d;
	}

	/** The slip of the shipwright, with as many ribs as are standing. */
	private static Disegno scalo(Disegno d, int wall, int ribs) {
		d.pieno(0, 0, L, H, wall).pieno(0, 78, L, SOTTO, 0x4A3A28);
		for (int k = 0; k < 6; k++) {
			d.linea(wall - 0x101008, 0, 14 + k * 11, L, 14 + k * 11);
		}
		d.pieno(142, 16, 170, 40, 0xCFE0E4).pieno(155, 16, 157, 40, wall);
		if (ribs > 0) {
			d.poligono(0xB5834E, 50, 74, 58, 80, 118, 80, 130, 70, 122, 72, 60, 74);
			for (int k = 0; k < ribs; k++) {
				d.linea(0xD0A068, 60 + k * 9, 76, 58 + k * 9, 60, 61 + k * 9, 50);
			}
		}
		return d;
	}

	/** Houses, pavement and road; at night with a lamp. */
	private static Disegno strada(Disegno d, int sky, int walls, int road, boolean night) {
		d.pieno(0, 0, L, H, sky);
		for (int k = 0; k < 5; k++) {
			int x = k * 38 - 4, y = 22 + k * 13 % 17;
			d.pieno(x, y, x + 37, 74, k % 2 == 0 ? walls : walls - 0x0E0E0E);
			for (int w = 0; w < 2; w++) {
				d.pieno(x + 7 + w * 15, y + 8, x + 14 + w * 15, y + 18, night ? k * 3 % 4 == w ? 0xF4DC8A : 0x20283A : 0x4A6A5A).pieno(x + 7 + w * 15, y + 26, x + 14 + w * 15, y + 36, night ? 0x20283A : 0x4A6A5A);
			}
		}
		d.pieno(0, 72, L, 78, 0x9A948A).pieno(0, 78, L, SOTTO, road);
		if (night) {
			d.pieno(150, 32, 152, 78, 0x2A2E33).pieno(144, 28, 158, 33, 0x2A2E33).poligono(0xF4DC8A, 146, 33, 156, 33, 164, 78, 138, 78);
		}
		return d;
	}

	/** Somebody standing with their feet at a point: {@code arms} 0 down, 1 one raised, 2 at work. */
	private static Disegno persona(Disegno d, int x, int feet, int tall, int shirt, int hair, int arms) {
		int head = Math.max(4, tall / 4), w = Math.max(4, tall / 4 + 1), top = feet - tall, legs = feet - tall * 2 / 5, thin = Math.max(1, tall / 12);
		d.pieno(x - w / 2, legs, x - w / 2 + w / 2, feet, 0x2E3A4C).pieno(x - w / 2 + w / 2 + (tall > 20 ? 1 : 0), legs, x - w / 2 + w, feet, 0x26303E);
		d.pieno(x - w / 2, top + head, x - w / 2 + w, legs, shirt).pieno(x - head / 2, top, x - head / 2 + head, top + head, 0xD9A074).pieno(x - head / 2, top, x - head / 2 + head, top + Math.max(1, head / 3), hair);
		int shoulder = top + head + 1, hand = legs - 1;
		switch (arms) {
			case 1 -> d.pieno(x - w / 2 - thin - 1, shoulder, x - w / 2, hand, shirt).pieno(x - w / 2 + w, top - 1, x - w / 2 + w + thin + 1, shoulder + 3, shirt);
			case 2 -> d.linea(shirt, x + w / 2, shoulder + 1, x + w / 2 + tall / 4, shoulder - 2).linea(shirt, x + w / 2, shoulder + 2, x + w / 2 + tall / 4, shoulder - 1).pieno(x + w / 2 + tall / 4 - 1, shoulder - 6, x + w / 2 + tall / 4 + 3, shoulder - 3, 0x4A4E54);
			default -> d.pieno(x - w / 2 - thin - 1, shoulder, x - w / 2, hand, shirt).pieno(x - w / 2 + w, shoulder, x - w / 2 + w + thin + 1, hand, shirt);
		}
		return d;
	}

	/** A schifazzo with its lateen sail, the keel at a height. */
	private static Disegno barca(Disegno d, int x, int keel, int wide, int hull, int sail) {
		int a = x - wide / 2, b = x + wide / 2, deck = keel - wide / 7;
		return d.linea(0x3A2E26, x - wide / 8, deck, x - wide / 8, keel - wide * 4 / 5).poligono(sail, a + 2, deck - 3, x + wide / 6, keel - wide * 4 / 5, b - wide / 8, deck - 4).poligono(hull, a, deck - 2, a + wide / 8, keel, b - wide / 6, keel, b + 2, deck - 4, b - 4, deck, a + 6, deck);
	}

	private static Disegno auto(Disegno d, int x, int road, int colour) {
		return d.pieno(x, road - 11, x + 40, road - 2, colour).pieno(x + 8, road - 19, x + 32, road - 11, colour).pieno(x + 10, road - 17, x + 19, road - 11, 0x9CCBE4).pieno(x + 21, road - 17, x + 30, road - 11, 0x9CCBE4).pieno(x + 5, road - 4, x + 12, road + 2, 0x1E2024).pieno(x + 28, road - 4, x + 35, road + 2, 0x1E2024);
	}

	/** The kitchen chair that keeps a parking place. */
	private static Disegno sedia(Disegno d, int x, int feet) {
		return d.pieno(x, feet - 30, x + 2, feet, 0x8A5A36).pieno(x + 13, feet - 16, x + 15, feet, 0x8A5A36).pieno(x, feet - 17, x + 15, feet - 14, 0xD9A85A).pieno(x, feet - 30, x + 15, feet - 28, 0x8A5A36).pieno(x + 13, feet - 30, x + 15, feet - 16, 0x8A5A36).pieno(x + 2, feet - 25, x + 13, feet - 23, 0x8A5A36);
	}

	private static Disegno aereo(Disegno d, int x, int y, boolean away) {
		int c = 0xF4F6F8;
		d.poligono(c, x, y + 8, x + 6, y + 4, x + 58, y + 4, x + 66, y + 8, x + 58, y + 12, x + 6, y + 12).poligono(0xC2453A, x + 2, y + 6, x - 4, y - 8, x + 4, y - 8, x + 14, y + 5).poligono(0xC9CED3, x + 26, y + 9, x + 14, y + 22, x + 22, y + 22, x + 42, y + 9);
		for (int k = 0; k < 7; k++) {
			d.pieno(x + 18 + k * 5, y + 6, x + 20 + k * 5, y + 8, 0x3A6FB4);
		}
		return away ? d : d.pieno(x + 14, y + 12, x + 17, y + 32, 0x2A2E33).pieno(x + 50, y + 12, x + 53, y + 32, 0x2A2E33);
	}

	private static Disegno valigia(Disegno d, int x, int y) {
		return d.pieno(x, y - 16, x + 24, y, 0x3E8F52).pieno(x + 9, y - 19, x + 15, y - 16, 0x2A2E33).pieno(x + 4, y - 16, x + 6, y, 0x2E6E3E).pieno(x + 18, y - 16, x + 20, y, 0x2E6E3E);
	}

	private static Disegno mulino(Disegno d, int x, int feet) {
		return d.poligono(0xF4E3CC, x - 7, feet, x - 5, feet - 22, x + 5, feet - 22, x + 7, feet).poligono(0xA8483C, x - 6, feet - 22, x, feet - 30, x + 6, feet - 22).linea(0x4A3A30, x - 14, feet - 36, x + 14, feet - 10).linea(0x4A3A30, x + 14, feet - 36, x - 14, feet - 10);
	}
}
