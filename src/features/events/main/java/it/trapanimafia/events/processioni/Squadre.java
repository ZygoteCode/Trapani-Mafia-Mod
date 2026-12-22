package it.trapanimafia.events.processioni;

import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Who goes with each vara, worked out from the census and so always the same people for the same group, year after year: first those of its guild, then whoever
 * offers their shoulders. Nobody goes with two. Pure.
 */
public final class Squadre {
	/** The men under the poles and, last, who gives the orders; who walks before with a candle, or pulls the ropes; the drums, the banner, the band. */
	public record Squadra(Gruppo gruppo, List<UUID> bearers, List<UUID> before, List<UUID> others) {
	}

	private Squadre() {
	}

	public static List<Squadra> of(Census census, Rito rito) {
		return of(census == null ? null : census.residents(), rito);
	}

	public static List<Squadra> of(java.util.Collection<Resident> people, Rito rito) {
		List<Squadra> out = new ArrayList<>();
		Set<UUID> taken = new HashSet<>();
		for (Gruppo g : rito.gruppi) {
			Squadra s = new Squadra(g, new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
			out.add(s);
			if (people == null) {
				continue;
			}
			List<Resident> fit = new ArrayList<>();
			for (Resident r : people) {
				int age = r.identity().age();
				if (r.alive && r.faction.isEmpty() && !r.profession().lawEnforcement() && r.profession() != Profession.PRETE && age >= 16 && age <= 66 && !taken.contains(r.id())) {
					fit.add(r);
				}
			}
			fit.sort(Comparator.comparingLong(r -> (g.ceto.isEmpty() || g.ceto.contains(r.profession()) ? 0 : 1L << 40) + Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ g.ordinal() * 7919L), 1L << 39)));
			boolean band = !g.mourning() && g != Gruppo.RISORTO;
			int i = 0;
			for (; i < fit.size() && s.bearers.size() <= VaraEntity.BEARERS; i++) {
				if (fit.get(i).identity().age() >= 18) {
					s.bearers.add(fit.get(i).id());
					taken.add(fit.get(i).id());
				}
			}
			int walk = g.cart() ? VaraEntity.Fila.FUNI.people() : VaraEntity.Fila.CERI.people();
			int more = band ? VaraEntity.Fila.FIATI.people() + VaraEntity.Fila.CASSA.people() : out.size() == 1 ? VaraEntity.Fila.TAMBURI.people() + VaraEntity.Fila.STENDARDO.people() : 0;
			for (; i < fit.size() && s.before.size() + s.others.size() < walk + more; i++) {
				UUID id = fit.get(i).id();
				if (taken.add(id)) {
					(s.before.size() < walk ? s.before : s.others).add(id);
				}
			}
		}
		return out;
	}
}
