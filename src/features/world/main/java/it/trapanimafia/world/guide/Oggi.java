package it.trapanimafia.world.guide;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.live.Concert;
import it.trapanimafia.world.live.Fair;
import it.trapanimafia.world.live.Opening;
import it.trapanimafia.world.live.RoadWorks;

import java.util.ArrayList;
import java.util.List;

/**
 * What there is in town today (NC-17, NC-19): the market, the stands of a feast, the huts of Christmas, the concert, the exhibition,
 * the road works, the cruise ship, the strike, with where and until when, for the guide of the phone. Pure.
 */
public final class Oggi {
	/**
	 * Something of today.
	 *
	 * @param id    the name of its texts: {@code trapani_mafia.oggi.<id>} what it is called, {@code trapani_mafia.news.special.<news>}
	 *              what the Gazzetta says of it
	 * @param where where one goes for it, or null when it is everywhere
	 * @param from  from which hour to which
	 */
	public record Voce(String id, String news, Guida.Found where, double from, double to) {
		public String key() {
			return "trapani_mafia.oggi." + id;
		}
	}

	private Oggi() {
	}

	private static Voce of(String id, String news, int colour, int[] at, double from, double to) {
		return new Voce(id, news, at == null ? null : new Guida.Found("oggi:" + id, null, "trapani_mafia.oggi." + id, null, null, colour, at[0], at[1]), from, to);
	}

	/** Everything there is today that is not over yet. */
	public static List<Voce> of(long day, double hour) {
		List<Voce> out = new ArrayList<>();
		for (Fair f : Fair.all()) {
			if (f.paese == null && f.on(day) && !f.lanes().isEmpty()) {
				Fair.Lane lane = f.lanes().getFirst();
				String id = f.id.startsWith("calia") ? "calia" : f.id;
				out.add(of(id, id.equals("calia") ? null : id, f.id.equals("natale") ? 0xB5392F : 0x3F7A55, new int[] {lane.x(), lane.z()}, f.opens, f.closes));
			}
		}
		switch (DailyEvents.of(day)) {
			case CONCERTO -> out.add(of("concerto", "concerto", 0x8A5FA8, new int[] {Concert.CROWD_X, Concert.CROWD_Z}, Concert.STARTS, Concert.ENDS));
			case MOSTRA -> out.add(of("mostra", "mostra", 0x9A5BA8, Opening.place(), Opening.STARTS, Opening.ENDS));
			case LAVORI -> out.add(of("lavori", "lavori", 0xD98A2B, RoadWorks.middle(), RoadWorks.FROM, RoadWorks.TO));
			case SCIOPERO -> out.add(of("sciopero", "sciopero", 0xB8483C, null, 6, 22));
			case CROCIERA -> {
				Atlante.Meta port = Atlante.get("porto");
				out.add(of("crociera", "crociera", 0x2F86AE, port == null ? null : new int[] {port.x(), port.z()}, 8.5, 17.5));
			}
			default -> {
			}
		}
		// the streets where the road works take one half, the traffic in turns (phase 19 [UL-19])
		for (it.trapanimafia.world.live.SensiAlternati.Sito s : it.trapanimafia.world.live.SensiAlternati.today(day)) {
			int[] at = s.cell(it.trapanimafia.world.live.SensiAlternati.CLOSED / 2, 0);
			out.add(new Voce("alternato", null, new Guida.Found("oggi:alternato/" + s.tratto().road(), s.tratto().name(), "trapani_mafia.oggi.alternato", null, null, 0xD98A2B, at[0], at[1]), 0, 24));
		}
		out.removeIf(v -> hour >= v.to);
		return out;
	}
}
