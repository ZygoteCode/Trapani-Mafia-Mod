package it.trapanimafia.realestate.abitare;

import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.uso.CasaVacanze;
import it.trapanimafia.realestate.uso.UsoCase;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** What the street sees of the home of a player (phase 21): the cabinet of the meters, over it the plate of who manages the building, or the board of the works while they last. */
public final class AlPortone {
	private AlPortone() {
	}

	static List<SetUps.SetUp> intorno(MinecraftServer server, long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Map.Entry<String, Ownership> e : RealEstateService.case_(server).entrySet()) {
			Ownership o = e.getValue();
			if (o.x() < x0 || o.z() < z0 || o.x() >= x0 + side || o.z() >= z0 + side) {
				continue;
			}
			CityRepository.Loaded data = CityRepository.ready(o.x(), o.z());
			if (data == null) {
				return null;
			}
			Fronte f = fronte(data, e.getKey(), o.x(), o.z());
			Abitazione a = Abitare.nota(server, e.getKey());
			if (f != null && a != null && !f.vicine(2).isEmpty()) {
				boolean works = a.cantiere() != null && a.cantiere().comincia() <= day;
				CasaVacanze guests = UsoCase.di(server, e.getKey()).vacanze();
				out.add(cose(f, works ? "cartello_cantiere_casa" : guests != null ? guests.cin(day) ? "targa_cin" : "cassetta_chiavi" : Condominio.amministrato(a.unita()) ? "targa_amministratore" : null));
			}
		}
		return out;
	}

	/** The front of a home, by its key; null where it has no door on the street. */
	public static Fronte fronte(CityRepository.Loaded data, String key, int x, int z) {
		String[] w = key.split("/");
		for (int bi : data.index().buildings(x - 60, z - 60, x + 60, z + 60)) {
			Building b = data.data().buildings().get(bi);
			if (w.length == 3 && b.osmRef() == Long.parseLong(w[1]) && Integer.parseInt(w[2]) < b.lots().size()) {
				return Facciate.di(data, (px, pz) -> "casa", bi, Integer.parseInt(w[2]));
			}
		}
		return null;
	}

	/** The cabinet beside the door, a step farther than where the boards of the sales hang, and what is over it. */
	public static SetUps.SetUp cose(Fronte f, String over) {
		return f.allestisce(SetUps.FAR + "portone/" + f.id() + "/" + (over == null ? "" : over), 2, (at, y) -> {
			Pieces p = new Pieces().add("contatori", at.x(), y, at.z(), f.verso());
			return over == null ? p : p.add(over, at.x(), y + 1, at.z(), f.verso());
		});
	}
}
