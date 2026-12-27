package it.trapanimafia.usi;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.live.Restituiti;
import net.minecraft.core.BlockPos;

/** What kind of place a piece stands in: the same board hangs in a club, in a hall, at a street corner, and says other things. */
enum Luogo {
	STRADA, CONDOMINIO, CIRCOLO, MUNICIPIO, UFFICI, CASERMA, ANTIRACKET, BOTTEGA;

	/** What is done where a block is; null in the open, or above the ground floor of a house. */
	static Trade trade(BlockPos pos) {
		CityRepository.Loaded city = CityRepository.ready(pos.getX(), pos.getZ());
		int b = city == null ? -1 : CityLocator.buildingAt(city, pos.getX(), pos.getZ());
		if (b < 0) {
			return null;
		}
		Building bd = city.data().buildings().get(b);
		int lot = bd.lots().isEmpty() ? -1 : bd.lotAt(pos.getX(), pos.getZ());
		Trade given = city.data().city() ? Restituiti.at(b, lot) : null; // what was an organisation's and is the town's now
		return given != null ? given : Houses.trade(city.data(), city.index(), b, lot);
	}

	/** Whether a place is in a town hall: that of Trapani is a palace drawn by hand (phase 29 [AR-22]). */
	static boolean comune(BlockPos pos) {
		CityRepository.Loaded city = CityRepository.ready(pos.getX(), pos.getZ());
		int b = city == null ? -1 : CityLocator.buildingAt(city, pos.getX(), pos.getZ());
		return b >= 0 && city.data().buildings().get(b).osmRef() == PALAZZO_DALI || trade(pos) == Trade.TOWNHALL;
	}

	private static final long PALAZZO_DALI = -14917017L;

	static Luogo of(BlockPos pos) {
		CityRepository.Loaded city = CityRepository.ready(pos.getX(), pos.getZ());
		if (city == null || CityLocator.buildingAt(city, pos.getX(), pos.getZ()) < 0) {
			return STRADA;
		}
		Trade trade = trade(pos);
		return trade == null ? CONDOMINIO : switch (trade) {
			case CLUB, ANZIANI -> CIRCOLO;
			case TOWNHALL -> MUNICIPIO;
			case COUNTERS, OFFICE, COURT, SCHOOL, CLINIC, SPORTELLI -> UFFICI;
			case GIOVANI, DOPOSCUOLA, BIBLIOTECA -> STRADA; // what hangs there is the life of the quarter
			case POLICE -> CASERMA;
			case ANTIRACKET -> Luogo.ANTIRACKET;
			default -> BOTTEGA;
		};
	}
}
