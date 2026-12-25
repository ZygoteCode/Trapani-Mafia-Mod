package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.provincia.Officine;
import it.trapanimafia.provincia.Opificio;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.orto.Lotti;
import it.trapanimafia.provincia.podere.Fondo;
import it.trapanimafia.provincia.podere.Particella;
import it.trapanimafia.provincia.politica.Allestimenti;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the mod puts on the map of the towns stands on none of the things it must not: no garden, farmyard, workshop, ballot box or stage on a carriageway, on water, on a playing field (phase 20 [NC3-351]). */
class CollocazioniTest {
	private static final Set<String> MALE = new ConcurrentSkipListSet<>();

	@BeforeAll
	static void load() throws Exception {
		CaseEuroTest.load();
	}

	/** What a column of the map must not be under something of ours: the name of it, or null. */
	private static String sotto(int x, int z, boolean houses) {
		CityRepository.Loaded d = CityRepository.at(x, z);
		if (d == null) {
			return "fuori dalla mappa";
		}
		if (!CityTerrain.land(d, x, z)) {
			return "mare";
		}
		for (int a : d.index().areas(x, z, x, z)) {
			Area area = d.data().areas().get(a);
			AreaKind k = area.kind();
			if ((k == AreaKind.WATER || k == AreaKind.SALT_POND || k == AreaKind.PITCH || k == AreaKind.PLAYGROUND || k == AreaKind.CEMETERY) && area.shape().containsBlock(x, z)) {
				return k.name().toLowerCase(java.util.Locale.ROOT);
			}
		}
		StreetLevels.Pick pick = StreetLevels.pick(d.data(), d.index(), x, z, true);
		if (pick.road() >= 0) {
			var road = d.data().roads().get(pick.road());
			if (road.kind() != RoadKind.TRACK && (road.kind() == RoadKind.RAIL || StreetLevels.carriageway(road))) {
				return "strada " + road.kind();
			}
		}
		return houses && CityTerrain.built(d.data(), d.index(), x, z) ? "casa" : null;
	}

	private static void prova(String what, int x0, int z0, int x1, int z1, boolean houses) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				String bad = sotto(x, z, houses);
				if (bad != null) {
					MALE.add(what + ": " + bad + " a " + x + "," + z);
					return;
				}
			}
		}
	}

	private static void prova(String what, SetUps.SetUp s) {
		Map<BlockPos, BlockState> blocks = s.blocks().get();
		for (Supplier<Map<BlockPos, BlockState>> other : s.others()) {
			if (!blocks.isEmpty()) {
				break;
			}
			blocks = other.get();
		}
		if (blocks.isEmpty()) {
			MALE.add(what + ": nessun posto");
		}
		for (BlockPos p : blocks.keySet()) {
			String bad = sotto(p.getX(), p.getZ(), true);
			if (bad != null) {
				MALE.add(what + ": " + bad + " a " + p.getX() + "," + p.getZ());
				return;
			}
		}
	}

	@Test
	void nothingOfOursStandsWhereItMustNot() {
		MALE.clear();
		Comuni.all().parallelStream().forEach(c -> {
			for (int[] p : Lotti.di(c)) {
				prova("orto " + c.id(), p[0], p[1], p[0] + Lotti.LARGO - 1, p[1] + Lotti.LUNGO - 1, true);
			}
			for (Particella p : Particella.del(c.id())) {
				CityRepository.at(p.cx(), p.cz());
				for (SetUps.SetUp s : Fondo.cose(p, null, 0)) {
					prova("podere " + p.id() + " " + s.id().substring(s.id().lastIndexOf('/', s.id().length() - 3) + 1), s);
				}
			}
			Officine.Officina o = Officine.di(c.id());
			if (o != null) {
				int[] r = Officine.tra(o, 0, 0, Officine.FRONTE - 1, Officine.FONDO - 1);
				prova("officina " + c.id(), r[0], r[1], r[2], r[3], true);
			}
			for (var shed : it.trapanimafia.provincia.pompieri.Capannoni.tutti()) {
				if (shed.comune().equals(c.id())) {
					int[] r = shed.tra(0, 0, it.trapanimafia.provincia.pompieri.Capannone.FRONTE - 1, it.trapanimafia.provincia.pompieri.Capannone.FONDO - 1);
					prova("falegnameria " + c.id(), r[0], r[1], r[2], r[3], true);
				}
			}
			for (Opificio w : Opificio.tutti()) {
				if (w.comune().equals(c.id())) {
					prova(w.cosa() + " " + c.id(), w.x(), w.z(), w.x() + w.largo() - 1, w.z() + w.lungo() - 1, true);
				}
			}
			int[] mid = Piazze.centro(c.id());
			CityRepository.at(mid[0], mid[1]);
			int[] hall = Piazze.municipio(c.id());
			if (hall == null) {
				MALE.add("municipio " + c.id() + ": non trovato");
				return;
			}
			int[] open = Allestimenti.piazza(c, hall), school = Allestimenti.scuola(c, hall);
			prova("palco " + c.id(), Allestimenti.palco("prova", new double[] {open[0] + 0.5, open[1] + 0.5}));
			double[] at = {school[0] + 0.5, school[1] + 0.5};
			prova("urna " + c.id(), FestaPaese.vicino("prova", "urna_elettorale", at, 3, 120, 0, 24));
			prova("cabina " + c.id(), FestaPaese.vicino("prova", "cabina_elettorale", at, 5, 120, 0, 24));
		});
		MALE.forEach(m -> System.out.println("MALE " + m));
		assertTrue(MALE.isEmpty(), MALE.size() + ": " + List.copyOf(MALE).subList(0, Math.min(6, MALE.size())));
	}
}
