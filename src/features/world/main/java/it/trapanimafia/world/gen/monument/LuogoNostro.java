package it.trapanimafia.world.gen.monument;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.city.TerreniNostri;
import it.trapanimafia.world.city.TerreniNostri.Terreno;

import java.util.List;
import java.util.function.IntFunction;

/**
 * An invented place in the country (phase 29 [AR-13, AR-15]): planned from its gate ({@link Telaio}), {@code u} blocks to the right of who goes in, {@code v} blocks beyond the gate, with the lane to the road before it. Where the module of
 * weapons is off there is nothing of it, only a field. Pure.
 */
abstract class LuogoNostro extends Monument {
	protected static final String ASFALTO = "trapani_mafia:asfalto", CEMENTO = "trapani_mafia:cemento_vista", ZOCCOLO = "trapani_mafia:bugnato_liscio", PASSO = "trapani_mafia:marciapiede", FONDO_CEMENTO = "trapani_mafia:pavimento_cemento",
			GRES = "trapani_mafia:pavimento_gres", GRANIGLIA = "trapani_mafia:pavimento_graniglia", COTTO = "trapani_mafia:pavimento_cotto", BATTUTO = "trapani_mafia:battuto", LUCE = "trapani_mafia:solaio_lampada", TETTO = "trapani_mafia:solaio",
			SIEPE = "trapani_mafia:siepe", ERBA = "minecraft:grass_block", TERRA = "trapani_mafia:terra_bruna", SMOSSA = "minecraft:coarse_dirt", SOTTO = "minecraft:dirt", CHIARORE = "minecraft:light[level=13]";

	protected final Terreno terreno;
	protected final Telaio t;
	protected final Mobilia cose = new Mobilia();

	protected LuogoNostro(Terreno terreno) {
		super(terreno.tutto());
		this.terreno = terreno;
		t = terreno.telaio();
	}

	public Terreno terreno() {
		return terreno;
	}

	@Override
	public String name() {
		return terreno.id();
	}

	@Override
	public String title() {
		return terreno.nome();
	}

	/** The grass beside its lane. */
	@Override
	public int[] entrance() {
		return new int[] {t.x(6, -1), t.z(6, -1)};
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public boolean covers(int x, int z) {
		return (terreno.dentro(x, z) || terreno.viale(x, z)) && acceso();
	}

	/** Whether it is there at all: the places where one shoots are not, where the module of weapons is off. */
	protected boolean acceso() {
		return TrapaniConfig.armi();
	}

	@Override
	protected final void column(int x, int z, Column c) {
		if (!covers(x, z)) {
			return;
		}
		int u = t.u(x, z), v = t.v(x, z);
		if (v < 0) { // the lane to the road
			c.own().set(0, viale(Math.abs(u))).clear(1, 6);
			cose.column(x, z, c); // the sign over a door, two pots beside it
			return;
		}
		pianta(u, v, x, z, c);
		cose.column(x, z, c);
	}

	/** What the lane is made of, so many blocks from its middle. */
	protected String viale(int side) {
		return side < TerreniNostri.MEZZO_VIALE ? ASFALTO : PASSO;
	}

	/** What there is in a column, beyond the gate. */
	protected abstract void pianta(int u, int v, int x, int z, Column c);

	// ------------------------------------------------------------------ what they have in common

	protected final boolean lungoX() {
		return t.verso() % 2 == 1;
	}

	/** A painted line on the ground, along the rows ({@code ahead}) or across them. */
	protected final String riga(boolean ahead) {
		return "trapani_mafia:riga_campo[facing=" + (ahead == lungoX() ? "north" : "east") + "]";
	}

	/** A wall four blocks high, rusticated at its foot, with the face that looks inside dressed. */
	protected final void parete(Column c, String wall, int turn, IntFunction<String> finish) {
		for (int y = 1; y <= 4; y++) {
			c.set(y, vestito(y == 1 ? ZOCCOLO : wall, finish.apply(y), t.way(turn)));
		}
	}

	protected final void porta(Column c, String id, int turn, String hinge) {
		String leaf = (id.indexOf(':') < 0 ? "trapani_mafia:" : "") + id + "[facing=" + t.lato(turn) + ",hinge=" + hinge + ",open=false,half=";
		c.set(1, leaf + "lower]").set(2, leaf + "upper]");
	}

	/** An olive: a short trunk, a wide low crown with some holes in it. */
	protected static void olivo(int du, int dv, int h, int x, int z, Column c) {
		double far = Math.hypot(du, dv);
		if (far > 2.9) {
			return;
		}
		if (du == 0 && dv == 0) {
			c.set(h, SMOSSA).fill(h + 1, h + 3, "minecraft:oak_log[axis=y]");
		}
		String leaves = "trapani_mafia:foglie_olivo[persistent=true]";
		int torn = hash(x, z, 91) % 6;
		if (far > 0.5 && torn != 0) {
			c.set(h + 3, leaves);
		}
		if (far <= 2.3 && !(far > 1.5 && torn == 1)) {
			c.set(h + 4, leaves);
		}
		if (far <= 1.1) {
			c.set(h + 5, leaves);
		}
	}

	/** A cypress: narrow and tall, all green from a block over the ground. */
	protected static void cipresso(int du, int dv, int h, Column c) {
		int a = Math.abs(du) + Math.abs(dv);
		if (a > 1) {
			return;
		}
		String leaves = "minecraft:spruce_leaves[persistent=true]";
		if (a == 0) {
			c.set(h + 1, "minecraft:spruce_log[axis=y]").fill(h + 2, h + 8, leaves);
		} else {
			c.fill(h + 2, h + 6, leaves);
		}
	}

	protected final LuogoNostro metti(String id, int u, int y, int v, int turn, int wide, int high) {
		cose.put(id, t.x(u, v), y, t.z(u, v), t.lato(turn), wide, high);
		return this;
	}

	protected final LuogoNostro metti(String id, int u, int v, int turn) {
		return metti(id, u, 1, v, turn, 1, 1);
	}

	protected final void sedia(String id, int u, int v, int turn) {
		cose.seat(id, t.x(u, v), t.z(u, v), t.lato(turn));
	}

	protected final void panca(String id, int u, int v, int turn, int wide) {
		cose.bench(id, t.x(u, v), t.z(u, v), t.lato(turn), wide);
	}

	@Override
	public List<int[]> posts() {
		return cose.posts();
	}

	@Override
	public List<int[]> guests() {
		return cose.guests();
	}
}
