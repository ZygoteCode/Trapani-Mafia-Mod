package it.trapanimafia.quotidiano.studi;

import it.trapanimafia.realestate.compra.Disegno;

/** What the professor draws on the blackboard while they talk (phase 32 [AD-29]): a sketch for each lesson, in chalk. Pure. */
final class Lavagna {
	private static final int L = Disegno.LARGO, H = 72, GESSO = 0xEFF2EC, GIALLO = 0xF0DB7A, ROSA = 0xF0A8A0, CELESTE = 0xA4D0E8, VERDE = 0xA8D8A0;

	private Lavagna() {
	}

	static Disegno di(String subject, int lesson) {
		Disegno d = new Disegno(H).pieno(0, 0, L, H, 0x8A6238).pieno(3, 3, L - 3, H - 7, 0x2E4A3E).pieno(120, H - 7, 134, H - 5, GESSO).pieno(140, H - 7, 147, H - 5, GIALLO);
		switch (subject + lesson) {
			case "storia0" -> d.linea(GESSO, 14, 40, 30, 48, 52, 50, 76, 44, 92, 30, 94, 16, 84, 12).linea(GESSO, 14, 40, 26, 42, 50, 42, 70, 36, 82, 26, 84, 12).linea(CELESTE, 108, 20, 122, 16, 136, 20, 150, 16).linea(CELESTE, 104, 30, 118, 26, 132, 30, 146, 26, 160, 30)
					.linea(GIALLO, 118, 48, 126, 54, 146, 54, 152, 48, 118, 48).linea(GIALLO, 134, 48, 134, 34, 146, 44, 134, 44);
			case "storia1" -> d.linea(GESSO, 26, 60, 26, 22, 40, 10, 54, 22, 54, 60).linea(GIALLO, 40, 22, 47, 26, 48, 33, 43, 39, 36, 39, 32, 33, 33, 26, 40, 22).linea(GIALLO, 40, 32, 40, 25).linea(GIALLO, 40, 32, 45, 34).linea(GESSO, 90, 60, 90, 28, 160, 28, 160, 60).linea(GESSO, 86, 28, 125, 12, 164, 28)
					.linea(GESSO, 104, 60, 104, 40, 112, 40, 112, 60).linea(GESSO, 138, 60, 138, 40, 146, 40, 146, 60);
			case "saline0" -> d.linea(GESSO, 12, 58, 168, 58).linea(CELESTE, 20, 54, 50, 54, 50, 46, 20, 46, 20, 54).linea(CELESTE, 58, 54, 88, 54, 88, 46, 58, 46, 58, 54).linea(GESSO, 98, 57, 110, 40, 122, 57).linea(GESSO, 126, 57, 138, 40, 150, 57)
					.linea(GIALLO, 30, 22, 36, 16, 44, 16, 50, 22, 50, 30, 44, 36, 36, 36, 30, 30, 30, 22).linea(GIALLO, 40, 8, 40, 12).linea(GIALLO, 22, 26, 26, 26).linea(GIALLO, 54, 26, 58, 26).linea(CELESTE, 84, 18, 120, 18, 126, 14).linea(CELESTE, 84, 26, 108, 26);
			case "saline1" -> d.linea(GESSO, 34, 60, 38, 26, 58, 26, 62, 60).linea(GESSO, 38, 26, 48, 14, 58, 26).linea(GIALLO, 48, 20, 28, 6).linea(GIALLO, 48, 20, 68, 6).linea(GIALLO, 48, 20, 28, 36).linea(GIALLO, 48, 20, 68, 36).linea(ROSA, 118, 58, 118, 40, 112, 36, 116, 30, 126, 32, 128, 38, 120, 40)
					.linea(ROSA, 126, 32, 132, 22, 128, 14, 134, 12, 138, 16).linea(CELESTE, 96, 60, 160, 60);
			case "geografia0" -> d.linea(GESSO, 74, 60, 70, 44, 84, 36, 96, 40, 112, 30, 130, 28, 152, 34, 164, 30).linea(GESSO, 74, 60, 164, 60).linea(GIALLO, 30, 34, 38, 30, 46, 34, 40, 40, 30, 34).linea(GIALLO, 26, 22, 32, 20, 34, 25, 27, 26, 26, 22).linea(GIALLO, 10, 24, 17, 20, 20, 27, 12, 29, 10, 24)
					.linea(CELESTE, 20, 50, 28, 47, 36, 50, 44, 47).pieno(92, 48, 95, 51, ROSA).pieno(118, 42, 121, 45, ROSA).pieno(140, 50, 143, 53, ROSA);
			case "geografia1" -> d.linea(GESSO, 12, 60, 60, 58, 92, 40, 112, 14, 124, 12, 134, 22, 150, 40, 168, 46).linea(GIALLO, 58, 50, 114, 10).pieno(82, 32, 90, 38, GIALLO).linea(CELESTE, 22, 26, 36, 22, 46, 24, 40, 28, 22, 26).linea(CELESTE, 34, 23, 28, 14).linea(GESSO, 142, 56, 142, 48, 156, 48, 156, 56, 142, 56);
			case "arte0" -> d.linea(ROSA, 34, 60, 34, 42, 22, 30, 20, 18).linea(ROSA, 34, 42, 46, 32, 50, 16).linea(ROSA, 26, 34, 32, 22).linea(ROSA, 44, 34, 40, 24).linea(GESSO, 92, 60, 92, 34, 160, 34, 160, 60).linea(GESSO, 88, 34, 108, 34, 126, 14, 144, 34, 164, 34).linea(GIALLO, 120, 60, 120, 46, 126, 40, 132, 46, 132, 60);
			case "arte1" -> d.linea(GESSO, 24, 60, 24, 24, 62, 24, 62, 60).linea(GESSO, 24, 24, 24, 18, 30, 18, 30, 24, 40, 24, 40, 18, 46, 18, 46, 24, 56, 24, 56, 18, 62, 18, 62, 24).linea(CELESTE, 10, 60, 78, 60).linea(GIALLO, 104, 48, 112, 48, 112, 20, 132, 16, 132, 42).linea(GIALLO, 104, 44, 112, 48).linea(GIALLO, 124, 42, 132, 42)
					.linea(VERDE, 144, 22, 156, 40, 140, 36, 158, 24, 148, 48);
			case "diritto0" -> d.linea(GESSO, 90, 60, 90, 12).linea(GESSO, 54, 18, 126, 18).linea(GIALLO, 54, 18, 44, 40, 64, 40, 54, 18).linea(GIALLO, 126, 18, 116, 40, 136, 40, 126, 18).linea(GESSO, 76, 60, 104, 60).linea(VERDE, 14, 14, 30, 14, 30, 36, 14, 36, 14, 14).linea(ROSA, 150, 14, 166, 14, 166, 36, 150, 36, 150, 14);
			case "diritto1" -> d.linea(GESSO, 20, 60, 20, 30, 42, 14, 64, 30, 64, 60, 20, 60).linea(VERDE, 36, 60, 36, 44, 48, 44, 48, 60).linea(VERDE, 42, 36, 42, 26, 36, 30).linea(GIALLO, 100, 24, 108, 24, 108, 50).linea(GIALLO, 118, 24, 126, 24, 126, 50).linea(GIALLO, 136, 28, 142, 24, 148, 28, 148, 34, 136, 50, 150, 50);
			case "lingua0" -> d.linea(GESSO, 20, 34, 64, 34, 58, 56, 26, 56, 20, 34).linea(GIALLO, 26, 34, 30, 26, 42, 22, 54, 26, 58, 34).linea(CELESTE, 34, 16, 38, 10).linea(CELESTE, 46, 16, 50, 10).linea(VERDE, 102, 14, 102, 60).linea(GESSO, 96, 18, 108, 24, 96, 30, 108, 36, 96, 42, 108, 48, 96, 54).linea(VERDE, 126, 20, 134, 14, 142, 20, 134, 30, 126, 20)
					.linea(VERDE, 134, 30, 134, 56);
			default -> d.linea(GESSO, 18, 14, 82, 14, 82, 42, 40, 42, 30, 52, 32, 42, 18, 42, 18, 14).linea(GIALLO, 28, 24, 72, 24).linea(GIALLO, 28, 32, 60, 32).linea(GESSO, 100, 24, 162, 24, 162, 50, 142, 50, 148, 58, 132, 50, 100, 50, 100, 24).linea(CELESTE, 110, 33, 152, 33).linea(CELESTE, 110, 41, 138, 41);
		}
		return d;
	}
}
