package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.guide.Orari;
import it.trapanimafia.world.live.LotLife;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * An office where one takes a number (phase 32 [AD-7…AD-13, AD-61]): the registry of every town hall, every post office, and the two of ours, behind their doors in the new town.
 *
 * @param id   what it is called among the queues: the kind and the point of the map
 * @param x    the column it is known by on the map; for ours, that of the door
 * @param ref  its number on the map, 0 for ours
 */
public record Sede(Tipo tipo, String id, int x, int z, long ref) {
	public enum Tipo {
		ANAGRAFE, POSTA, CAF, IMPIEGO;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** What it is called over the door. */
		public Component nome() {
			return Component.translatable("trapani_mafia.uffici.nome." + key());
		}

		Fila.Regola regola() {
			return new Fila.Regola(Dati.intero("sportelli", "uffici", key(), "sportelli"), Dati.numeri("sportelli", "uffici", key(), "minuti"), Dati.numero("sportelli", "uffici", key(), "per_ora"),
					Dati.numeri("sportelli", "uffici", key(), "caffe"));
		}
	}

	/** From when to when it is open on a day. */
	double[] ore(long day) {
		return switch (tipo) {
			case ANAGRAFE -> Orari.of(PoiKind.TOWNHALL, day);
			case POSTA -> Orari.of(PoiKind.POST_OFFICE, day);
			case CAF, IMPIEGO -> LotLife.oreSportelli(day);
		};
	}

	/** The queue of a day. */
	Fila fila(long day, int windows) {
		Fila.Regola r = tipo.regola();
		return new Fila(CityHash.mix(id.hashCode() * 31L + day * 7_919L), ore(day), new Fila.Regola(Math.clamp(windows, 1, r.sportelli()), r.minuti(), r.perOra(), r.caffe()), folla(day));
	}

	/** How many more than on another day. */
	double folla(long day) {
		return !TrapaniConfig.get().everyday.queues ? 0 : tipo == Tipo.POSTA ? Pensioni.folla(day) : 1;
	}

	/** Those about a point. */
	static List<Sede> vicine(double x, double z, double within) {
		List<Sede> out = new ArrayList<>();
		for (Poi p : Luoghi.vicini(x, z, within, k -> k == PoiKind.TOWNHALL || k == PoiKind.POST_OFFICE)) {
			if (p.building() >= 0) {
				Tipo t = p.kind() == PoiKind.TOWNHALL ? Tipo.ANAGRAFE : Tipo.POSTA;
				out.add(new Sede(t, t.key() + "_" + p.blockX() + "_" + p.blockZ(), p.blockX(), p.blockZ(), p.osmRef()));
			}
		}
		for (Sede s : nostre()) {
			if (Math.hypot(s.x - x, s.z - z) < within) {
				out.add(s);
			}
		}
		return out;
	}

	/** Our two, where the ground floor has been found: the square of the map has to have been read. */
	static List<Sede> nostre() {
		List<Sede> out = new ArrayList<>();
		for (OurPlaces.Place wish : OurPlaces.sportelli()) {
			CityRepository.Loaded l = CityRepository.ready(wish.doorX(), wish.doorZ());
			if (l == null) {
				continue;
			}
			OurPlaces.all(l.data(), l.index()).stream().filter(p -> p.trade() == Trade.SPORTELLI && p.name().equals(wish.name())).findFirst().ifPresent(p -> {
				Tipo t = p.name().equals(OurPlaces.CAF) ? Tipo.CAF : Tipo.IMPIEGO;
				out.add(new Sede(t, t.key(), p.doorX(), p.doorZ(), 0));
			});
		}
		return out;
	}

	/** The one of ours of a kind, or null while the map is not there. */
	static Sede nostra(Tipo t) {
		return nostre().stream().filter(s -> s.tipo == t).findFirst().orElse(null);
	}
}
