package it.trapanimafia.usi.quartiere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * Who goes always to the same shop (phase 22 [CO-44]): each shop without a name has five regular customers from the houses round it, each with a day and an hour; each family spends so much a week and
 * has three shops it trusts. When prices go up they put up with it for a while, some longer than others, then they look elsewhere. Worked out from the census, the same every time. Pure.
 */
public final class Abituali {
	static final int QUANTI = 5;
	static final double VICINI = 420;
	/** Which trades a family trusts a shop for. */
	static final List<PoiKind> FIDUCIA = List.of(PoiKind.BAKERY, PoiKind.GREENGROCER, PoiKind.CONVENIENCE, PoiKind.BUTCHER, PoiKind.FISHMONGER, PoiKind.SUPERMARKET, PoiKind.TOBACCO, PoiKind.BAR, PoiKind.CAFE);

	/** A regular customer: when they come, how much they leave there in a week, how much dearer than the others they let a shop be, in hundredths. */
	public record Cliente(UUID chi, String nome, int giorno, double ora, long spesa, int pazienza) {
		/** Whether they are there now: a quarter of an hour. */
		public boolean qui(long day, double hour) {
			return CityCalendar.weekday(day) == giorno && hour >= ora && hour < ora + 0.25;
		}
	}

	private Abituali() {
	}

	private static long tiro(UUID who, long salt, long of) {
		return Math.floorMod(CityHash.mix(who.getMostSignificantBits() ^ who.getLeastSignificantBits() * 31 ^ salt * 0x9E3779B97F4A7C15L), of);
	}

	/** What a family spends in a week for its shopping, in cents: from forty to a hundred and twenty euros. */
	public static long spesa(Resident r) {
		return 4_000 + tiro(r.id(), 1, 81) * 100;
	}

	/** The regular customers of a shop at a place. {@code people} those of the census. */
	public static List<Cliente> di(List<Resident> people, int x, int z, long ref) {
		return people.stream().filter(r -> r.alive && r.home() != null && r.identity().age() >= 25 && r.profession() != Profession.BAMBINO && r.faction.isEmpty() && Math.hypot(r.home().doorX() - x, r.home().doorZ() - z) < VICINI)
				.sorted(Comparator.comparingLong(r -> tiro(r.id(), ref, Long.MAX_VALUE))).limit(QUANTI)
				.map(r -> new Cliente(r.id(), r.fullName(), (int) tiro(r.id(), ref ^ 2, 6), 9 + tiro(r.id(), ref ^ 3, 14) * 0.25 + (tiro(r.id(), ref ^ 4, 2) == 0 ? 0 : 7.5), spesa(r) / 4, 3 + (int) tiro(r.id(), 5, 28))).toList();
	}

	/** The three shops a family trusts, of three different trades: those near home, not always the nearest. */
	public static List<Poi> fiducia(Resident r, List<Poi> shops) {
		List<Poi> out = new ArrayList<>();
		int first = (int) tiro(r.id(), 6, FIDUCIA.size());
		for (int k = 0; k < FIDUCIA.size() && out.size() < 3; k++) {
			PoiKind kind = FIDUCIA.get((first + k) % FIDUCIA.size());
			List<Poi> near = shops.stream().filter(p -> p.kind() == kind && p.name() >= 0 && Math.hypot(p.blockX() - r.home().doorX(), p.blockZ() - r.home().doorZ()) < 900)
					.sorted(Comparator.comparingDouble(p -> Math.hypot(p.blockX() - r.home().doorX(), p.blockZ() - r.home().doorZ()))).limit(2).toList();
			if (!near.isEmpty()) {
				out.add(near.get((int) tiro(r.id(), 7 + k, near.size())));
			}
		}
		return out;
	}

	/** How a customer takes the prices of a shop and how its customers are used to being treated: content, looking elsewhere, gone. */
	public enum Umore {
		CONTENTO, GUARDA_ALTROVE, ANDATO
	}

	/** @param prices of the shop, in hundredths of those of the others; {@code faith} how faithful its customers are, from 0 to 100: it moves slowly, so nobody goes away in a day */
	public static Umore umore(Cliente c, int prices, double faith) {
		double left = c.pazienza - (prices - 100) + (faith - 45) * 0.4;
		return left >= 0 ? Umore.CONTENTO : left > -14 ? Umore.GUARDA_ALTROVE : Umore.ANDATO;
	}

	/** The names of some shops as one says them aloud. */
	static String elenco(List<Poi> shops, Function<Poi, String> name) {
		return String.join(", ", shops.stream().map(name).filter(java.util.Objects::nonNull).toList());
	}
}
