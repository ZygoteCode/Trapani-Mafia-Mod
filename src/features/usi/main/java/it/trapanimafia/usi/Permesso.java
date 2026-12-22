package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Whose house one is in: the kitchen, the wardrobes and the beds of the others are not touched, unless one is at home there. */
final class Permesso {
	/** How much somebody must like a guest to let them use the kitchen. */
	private static final int FRIEND = 35;

	enum Casa {
		/** The player's own, or built by players where there is no house of the city. */
		MIA,
		/** Of the family, or of a friend: one cooks there, one does not open the wardrobes. */
		AMICA, ALTRUI
	}

	private Permesso() {
	}

	static Casa of(ServerPlayer p, BlockPos pos) {
		if (p.isCreative() && TrapaniCommands.ADMIN.test(p.createCommandSourceStack())) {
			return Casa.MIA;
		}
		var owner = RealEstateService.lotOwnerAt(p.level().getServer(), pos.getX(), pos.getZ());
		if (owner != null) {
			return owner.ownedBy(p.getUUID()) ? Casa.MIA : Casa.ALTRUI;
		}
		CityRepository.Loaded city = CityRepository.ready(pos.getX(), pos.getZ());
		Census census = ResidentsFeature.census();
		int b = city == null ? -1 : CityLocator.buildingAt(city, pos.getX(), pos.getZ());
		if (b < 0 || census == null) {
			return Casa.MIA;
		}
		Building bd = city.data().buildings().get(b);
		int li = bd.lots().isEmpty() ? -1 : bd.lotAt(pos.getX(), pos.getZ());
		if (li < 0) {
			return Casa.ALTRUI;
		}
		Lot lot = bd.lots().get(li);
		var family = FactionsFeature.profile(p).family();
		for (Resident r : city.data().city() ? census.residents() : it.trapanimafia.residents.sim.Paesani.neighbours(lot.doorX(), lot.doorZ(), 1, q -> true, 60)) {
			if (r.home().doorX() == lot.doorX() && r.home().doorZ() == lot.doorZ()) {
				Resident.Relation rel = r.relationOrNull(p.getUUID());
				if (family.contains(r.id()) || rel != null && rel.affinity >= FRIEND) {
					return Casa.AMICA;
				}
			}
		}
		return Casa.ALTRUI;
	}
}
