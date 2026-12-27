package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.TerreniNostri;
import it.trapanimafia.world.city.TerreniNostri.Terreno;
import it.trapanimafia.world.city.TerreniNostri.Uso;

import java.util.List;

/**
 * The public service for the addictions (phase 30 [DD-18, DD-23, DD-25]): there is one in the town, but where it stands here is a guess of the game. A low house on the avenue with a door that is easy to open: a room to wait in, a desk with no
 * glass before it, a small room with two armchairs, another with eight chairs in a ring. Pure.
 */
public final class ServizioDipendenze extends LuogoNostro {
	private static final String MURO = CREMA, FASCIA = "minecraft:lime_terracotta";
	public static final int U = 6, FONDO = 12;
	private static final int MEZZO = 6, FRA = 0, PORTA_COLLOQUI = -3, PORTA_GRUPPO = 3;
	/** Who is where: the desk, the armchair of who listens and that of who talks, a chair for whoever has come along; {u, v, turn}. */
	public static final int[] SPORTELLO = {-4, 4, 2}, ASCOLTA = {-5, 9, 1}, PARLA = {-3, 9, 3}, ACCOMPAGNA = {-4, 11, 2}, SALA = {1, 2, 0};
	/** The ring: its middle, its chairs from there. */
	public static final int[] CERCHIO = {3, 9};
	public static final int[][] SEDIE = {{-1, -2, 2}, {1, -2, 2}, {2, -1, 3}, {2, 1, 3}, {1, 2, 0}, {-1, 2, 0}, {-2, 1, 1}, {-2, -1, 1}};

	private ServizioDipendenze(Terreno terreno) {
		super(terreno);
		arreda();
	}

	static void add(CityData data, List<Monument> list) {
		for (Terreno one : TerreniNostri.tutti()) {
			if (one.uso() == Uso.SERVIZIO && data.inRegion(one.telaio().gateX(), one.telaio().gateZ())) {
				list.add(new ServizioDipendenze(one));
			}
		}
	}

	@Override
	protected boolean acceso() {
		return true;
	}

	/** One comes on foot. */
	@Override
	protected String viale(int side) {
		return PASSO;
	}

	private static String veste(int y) {
		return y == 1 ? "banda" : "calce";
	}

	@Override
	protected void pianta(int u, int v, int x, int z, Column c) {
		c.own();
		c.clear(1, 9);
		boolean side = Math.abs(u) == U, end = v == 0 || v == FONDO;
		c.set(0, side || end ? CEMENTO : GRES);
		if (side || end) {
			if (side && end) {
				c.set(1, ZOCCOLO).fill(2, 4, MURO);
			} else {
				parete(c, MURO, v == 0 ? 0 : v == FONDO ? 2 : u < 0 ? 1 : 3, ServizioDipendenze::veste);
				if (v == 0 && (u == 0 || u == 1)) {
					porta(c, "porta_alluminio", 2, u == 0 ? "right" : "left");
				} else if (v == 0 && (Math.abs(u) == 4 || Math.abs(u) == 3) || v == FONDO && (u == -3 || u == 3 || u == 4) || u == -U && (v == 2 || v == 9) || u == U && (v == 3 || v == 9)) {
					c.set(2, VETRO).set(3, VETRO);
				}
			}
			c.set(5, FASCIA).set(6, "trapani_mafia:copertina");
			return;
		}
		if (v == MEZZO || u == FRA && v > MEZZO) {
			for (int y = 1; y <= 4; y++) {
				String f = veste(y);
				c.set(y, tramezzo(new String[] {f, f, f, f}));
			}
			if (v == MEZZO && (u == PORTA_COLLOQUI || u == PORTA_GRUPPO)) {
				porta(c, "porta_interna_noce", 0, "left");
			}
		}
		c.set(5, (u == -3 || u == 3) && (v == 3 || v == 9) ? LUCE : TETTO);
	}

	private void arreda() {
		metti("insegna_serd", -1, 3, -1, 2, 1, 1).metti("fioriera", -3, -1, 2).metti("fioriera", 4, -1, 2);
		// -- where one waits: nobody is called by name
		metti("scrivania_ufficio", -3, 1, 3, 2, 2, 1).metti("sedia_ufficio", SPORTELLO[0], SPORTELLO[1], SPORTELLO[2]).metti("schedario", -5, 5, 2).metti("orologio_parete", -2, 3, 5, 2, 1, 1).metti("bacheca_serd", 2, 2, 5, 2, 2, 2);
		for (int v = 1; v <= 4; v++) {
			sedia("sedia_moderna", 5, v, 3);
		}
		sedia("sedia_moderna", 3, 1, 0);
		sedia("sedia_moderna", 2, 1, 0);
		metti("distributore_acqua", 5, 5, 3).metti("pianta_salotto", -5, 1, 1).metti("cestino_rifiuti", 4, 5, 2);
		// -- where one talks
		metti("poltrona_verde", ASCOLTA[0], ASCOLTA[1], ASCOLTA[2]).metti("poltrona_beige", PARLA[0], PARLA[1], PARLA[2]).metti("tavolino_colloquio", -4, 9, 2).metti("sedia_moderna", ACCOMPAGNA[0], ACCOMPAGNA[1], ACCOMPAGNA[2]).metti("libreria_bianco", -5, 1, 11, 2, 1, 2)
				.metti("quadro_egadi", -4, 2, 7, 0, 1, 1).metti("pianta_salotto", -1, 11, 2).metti("tappetino", -4, 10, 2).metti("appendiabiti", -1, 2, 8, 3, 1, 1);
		// -- the ring
		for (int[] s : SEDIE) {
			sedia("sedia_impagliata", CERCHIO[0] + s[0], CERCHIO[1] + s[1], s[2]);
		}
		metti("quadro_barca", 1, 2, 11, 2, 1, 1);
	}
}
