package it.trapanimafia.personaggi.capi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.util.List;

/**
 * The meeting of the families on the seafront, one evening of the cycle (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, P-01): the four bosses about a table of a bar that has never been
 * asked whether it agrees. They decide nothing at all, at great length, and then look each at another when the bill comes. Comedy: no threat, no violence.
 */
public final class Riunione {
	/** Something said: who, and the gesture that goes with it (-1 for none). */
	public record Battuta(Capo who, int gesture) {
	}

	/** The day of the cycle, and the hours. */
	public static final int DAY = 11;
	public static final double FROM = 21, TO = 22.4;
	/** What is said, in order (trapani_mafia.capo.riunione.0 ...), and how long after one another, in ticks. */
	public static final List<Battuta> SCRIPT = List.of(new Battuta(Capo.GERLANDO, 0), new Battuta(Capo.CONCETTA, 0), new Battuta(Capo.SARO, 1), new Battuta(Capo.NINNI, 0), new Battuta(Capo.CONCETTA, 1),
			new Battuta(Capo.GERLANDO, -1), new Battuta(Capo.SARO, 0), new Battuta(Capo.NINNI, 1), new Battuta(Capo.CONCETTA, 2), new Battuta(Capo.GERLANDO, 0));
	public static final int PACE = 96;

	private Riunione() {
	}

	/** Whether they meet on a day. */
	public static boolean on(long day) {
		return CityCalendar.cycleDay(day) == DAY && !GiroDeiCapi.quiet(day);
	}

	/** Where: a point of the seafront, the same every time; null without the data. */
	public static int[] place(CityRepository.Loaded city) {
		List<int[]> places = city == null ? List.of() : GiroDeiCapi.places(city, Capo.CONCETTA);
		return places.isEmpty() ? null : places.get(places.size() / 2);
	}

	/** The table, up for the evening. */
	public static void register() {
		SetUps.register(day -> {
			int[] at = on(day) && !it.trapanimafia.core.TrapaniConfig.get().gameplay.schoolMode ? place(CityRepository.get()) : null;
			return at == null ? List.of() : List.of(new SetUps.SetUp("riunione/tavolo", at[0], at[1], FROM - 1, TO + 0.3,
					() -> new Pieces().add("tavolino_bar", at[0], CityTerrain.streetY(at[0], at[1]) + 1, at[1], 2).blocks()));
		});
	}

	/** Where each stands about the table, in blocks from its middle: {x, z}. */
	public static double[] stand(Capo who) {
		return switch (who) {
			case GERLANDO -> new double[] {0, -1.9};
			case SARO -> new double[] {1.9, 0.2};
			case NINNI -> new double[] {0.2, 1.9};
			default -> new double[] {-1.9, 0};
		};
	}
}
