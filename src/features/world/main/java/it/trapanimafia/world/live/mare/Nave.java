package it.trapanimafia.world.live.mare;

/**
 * The ships of the harbour, all invented (tools/gen_navi.py makes their models).
 */
public enum Nave {
	/** A small ship for cruises: some six hundred passengers, for a day. */
	CROCIERA("crociera", 148, 20, 5.5, 4, 0.55, 0.2, 4.5),
	/** The ferry for the islands: the cars behind, the people in front. */
	TRAGHETTO("traghetto", 92, 16, 4.5, 4, 0.45, 0.2, 0),
	/** The hydrofoil for the islands, that runs out of the water on its wings. */
	ALISCAFO("aliscafo", 31, 6.2, 1, 2, 0.95, 0.26, 0),
	/** The work barge of the restoration of the Colombaia: slow, flat, loaded with tufa. */
	CHIATTA("chiatta", 18, 7, 1, 2, 0.16, 0.13, 0),
	/** A trawler of the small ports of the province: along the harbour canal of Mazara, out at sea for days ({@link Uscite}). */
	PESCHERECCIO("peschereccio", 24.4, 6.6, 1.5, 2, 0.4, 0.4, 0),
	/** The survey ship of the navy that comes in some days of the year, the «Zefira»: one goes aboard of her (phase 28 [FA-39], forze/VisitaNave). */
	ZEFIRA("zefira", 54, 10, 2.5, 2, 0.5, 0.2, 13),
	/** The launch of the coast guard, that goes out to who is in trouble (phase 28 [FA-40]). */
	MOTOVEDETTA("motovedetta", 15, 4.4, 0.9, 1, 1.6, 0.4, 0);

	/** The name of its model and of its textures. */
	public final String id;
	/** How long and how wide it is, and how deep it goes, in blocks. */
	public final double length, beam, draft;
	/** How many times larger than life sixteen pixels of its model are: four, when a pixel is a quarter of a block. */
	public final float scale;
	/** How fast it goes at sea and in the harbour, in blocks a tick. */
	public final double cruise, harbour;
	/** How far behind its middle the door is by which one goes ashore, in blocks. */
	public final double door;

	/** How far off the quay its way ends, in blocks, and how long it takes to come alongside, in ticks: a trawler has little room, and needs less. */
	double off() {
		return this == PESCHERECCIO ? 8.5 : this == MOTOVEDETTA ? 6 : Viaggio.OFF;
	}

	double slide() {
		return this == PESCHERECCIO ? 170 : this == MOTOVEDETTA ? 60 : Viaggio.SLIDE;
	}

	/** Whether her deck is one that people walk on while she lies at the quay: then she does not rock. */
	public boolean ospita() {
		return this == ZEFIRA;
	}

	Nave(String id, double length, double beam, double draft, float scale, double cruise, double harbour, double door) {
		this.id = id;
		this.length = length;
		this.beam = beam;
		this.draft = draft;
		this.scale = scale;
		this.cruise = cruise;
		this.harbour = harbour;
		this.door = door;
	}
}
