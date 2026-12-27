package it.trapanimafia.quotidiano.mare;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The sailing school (phase 32 [AD-40]): on the slip, with the children in their life jackets, one learns on paper what one will do at sea. Three lessons, each when the one before is done; whoever has them all is given the tiller on the days of the
 * regatta of the old boats. Server thread, but for the sheet.
 */
final class ScuolaVela {
	private static final class Uscita {
		final Momento m;
		final int lezione, minimo;
		final Vela v;
		int andatura = -1;
		String detto = "";

		Uscita(Momento m, int lesson) {
			this.m = m;
			lezione = lesson;
			v = new Vela(Vela.LEZIONI.get(lesson));
			minimo = Vela.minimo(Vela.LEZIONI.get(lesson));
		}
	}

	static final String FOGLIO = "vela", K = "trapani_mafia.vela.";
	/** How many lessons one has done. */
	private static final AttachmentType<Integer> FATTE = AttachmentRegistry.create(TrapaniIds.id("scuola_vela"), b -> b.persistent(Codec.INT).copyOnDeath());
	private static final Map<UUID, Uscita> USCITE = new HashMap<>();
	private static final double[] DX = {0, 0.7071, 1, 0.7071, 0, -0.7071, -1, -0.7071}, DZ = {-1, -0.7071, 0, 0.7071, 1, 0.7071, 0, -0.7071};

	private ScuolaVela() {
	}

	static void clear() {
		USCITE.clear();
	}

	static void register() {
		FATTE.identifier();
		Giornate.gioco(FOGLIO, (p, m) -> {
			int done = p.getAttachedOrElse(FATTE, 0);
			USCITE.put(p.getUUID(), new Uscita(m, Math.min(done, Vela.LEZIONI.size() - 1)));
			Pagine.mostra(p, FOGLIO + ":");
		});
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Uscita u = USCITE.get(p.getUUID());
				return u == null ? null : foglio(u.v, u.lezione, u.minimo, u.andatura);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Uscita u = USCITE.get(p.getUUID());
				if (u == null) {
					return;
				}
				if (action.equals("riprova")) {
					USCITE.put(p.getUUID(), new Uscita(u.m, u.lezione));
				} else if (action.equals("basta")) {
					USCITE.remove(p.getUUID());
					Pagine.chiudi(p);
				} else if (action.matches("[0-7]") && !u.v.finita()) {
					u.andatura = u.v.governa(Integer.parseInt(action));
					if (u.v.finita()) {
						arrivata(p, u);
					}
				}
			}
		});
	}

	/** How well one has gone: 2 as well as one can or nearly, 1 well enough, 0 one got there. Pure. */
	static int bravura(int moves, int least) {
		return moves <= least + 1 ? 2 : moves <= least + 4 ? 1 : 0;
	}

	private static void arrivata(ServerPlayer p, Uscita u) {
		int how = bravura(u.v.mosse, u.minimo), done = p.getAttachedOrElse(FATTE, 0);
		if (how > 0 && done == u.lezione) {
			p.setAttached(FATTE, done + 1);
			Vita.scrive(p, ChatFormatting.GREEN, done + 1 == Vela.LEZIONI.size() ? "vela.brevetto" : "vela.lezione_fatta", done + 1, Vela.LEZIONI.size());
		}
		List<CittadinoEntity> here = Giornate.chi((ServerLevel) p.level(), u.m);
		if (!here.isEmpty()) {
			Vita.dice(here.getFirst(), "vela.dice." + how);
			Vita.affetto(p, here.getFirst().resident(), 1 + how);
		}
		if (how > 0) {
			Giornate.compiuta(p, u.m.id(), Vita.giorno(p));
		}
	}

	/** The sea, the wind, the buoys, the wake, and where the bow may go. Pure. */
	static Pagina foglio(Vela v, int lesson, int least, int last) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "lezione." + lesson)).piccolo(Component.translatable(K + "come." + lesson)).disegno(mare(v));
		if (v.finita()) {
			return w.buono(Component.translatable(K + "arrivo." + bravura(v.mosse, least), v.mosse, least)).tasto(Component.translatable(K + "riprova"), FOGLIO + ":riprova").tasto(Component.translatable(K + "basta"), FOGLIO + ":basta").pagina(FOGLIO);
		}
		return w.testo(Component.translatable(K + "andatura." + (last < 0 ? "ferma" : String.valueOf(last)))).dato(Component.translatable(K + "mosse"), Component.literal(String.valueOf(v.mosse))).tasto(Component.translatable(K + "riprova"), FOGLIO + ":riprova")
				.tasto(Component.translatable(K + "basta"), FOGLIO + ":basta").pagina(FOGLIO);
	}

	static Disegno mare(Vela v) {
		Disegno d = new Disegno(Vela.ALTO).pieno(0, 0, Vela.LARGO, Vela.ALTO, 0x3E86A8);
		for (int k = 0; k < 26; k++) {
			int x = 4 + k * 47 % 168, y = 5 + k * 31 % 94;
			d.pieno(x, y, x + 7, y + 1, 0x5FA3C2);
		}
		int from = v.vento();
		// the arrow of the wind, in its corner: it blows from its tail to its head
		double wx = 17 + DX[from] * 9, wz = 16 + DZ[from] * 9, hx = 17 - DX[from] * 9, hz = 16 - DZ[from] * 9;
		d.pieno(3, 2, 32, 31, 0x2E6E8E).linea(0xF4EFE0, (int) Math.round(wx), (int) Math.round(wz), (int) Math.round(hx), (int) Math.round(hz));
		d.poligono(0xF4EFE0, (int) Math.round(hx), (int) Math.round(hz), (int) Math.round(hx + DX[from] * 6 - DZ[from] * 4), (int) Math.round(hz + DZ[from] * 6 + DX[from] * 4), (int) Math.round(hx + DX[from] * 6 + DZ[from] * 4), (int) Math.round(hz + DZ[from] * 6 - DX[from] * 4));
		int[] start = v.campo.via();
		d.linea(0xF4EFE0, start[0] - 8, start[1] + 6, start[0] + 8, start[1] + 6);
		for (int k = 0; k < v.campo.boe().length; k++) {
			int[] b = v.campo.boe()[k];
			d.poligono(k < v.boa ? 0x7AA0AE : k == v.boa ? 0xF08A2C : 0xC2602C, b[0] - 4, b[1] + 3, b[0], b[1] - 6, b[0] + 4, b[1] + 3).parola(b[0] + 6, b[1] - 4, String.valueOf(k + 1), k == v.boa ? 0xFFFFFF : 0xBFD8E4);
		}
		for (int k = 1; k < v.scia.size(); k++) {
			double[] a = v.scia.get(k - 1), b = v.scia.get(k);
			d.linea(0xBFE0EE, (int) Math.round(a[0]), (int) Math.round(a[1]), (int) Math.round(b[0]), (int) Math.round(b[1]));
		}
		double[] at = v.qui();
		int x = (int) Math.round(at[0]), z = (int) Math.round(at[1]);
		if (!v.finita()) {
			for (int h = 0; h < 8; h++) {
				double[] to = Vela.va(v.campo, at[0], at[1], h, v.mosse);
				boolean stuck = Vela.andatura(h, from) == 0;
				int tx = stuck ? (int) Math.round(at[0] + DX[h] * 9) : (int) Math.round(to[0]), tz = stuck ? (int) Math.round(at[1] + DZ[h] * 9) : (int) Math.round(to[1]);
				d.pieno(tx - 2, tz - 2, tx + 2, tz + 2, stuck ? 0xC2453A : 0xF4DC8A).tocca(tx - 5, tz - 5, tx + 5, tz + 5, FOGLIO + ":" + h);
			}
		}
		int h = v.prua < 0 ? 2 : v.prua;
		d.poligono(0x7A3E26, (int) Math.round(x + DX[h] * 6), (int) Math.round(z + DZ[h] * 6), (int) Math.round(x - DX[h] * 5 - DZ[h] * 3), (int) Math.round(z - DZ[h] * 5 + DX[h] * 3), (int) Math.round(x - DX[h] * 5 + DZ[h] * 3), (int) Math.round(z - DZ[h] * 5 - DX[h] * 3));
		// the sail on the side away from the wind
		int side = Math.floorMod(h - from, 8) < 4 ? 1 : -1;
		return d.linea(0xFFFFFF, (int) Math.round(x + DX[h] * 2), (int) Math.round(z + DZ[h] * 2), (int) Math.round(x - DX[h] * 4 - DZ[h] * 4 * side), (int) Math.round(z - DZ[h] * 4 + DX[h] * 4 * side));
	}
}
