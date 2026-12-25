package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Colonna;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.LotLife;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The shut houses of the towns, as the street sees them (phase 20 [PV-16, PV-35]): the shutters closed by day and no light in the evening, the rolling shutter that does not go up any
 * more (LotLife); on some doors a board for sale, on the oldest the planks, at the foot of the wall the weeds, the letter-box full of leaflets; by the sea the shops that wait for Easter
 * and the houses that open in July. How many there are is told by who lives in each comune ({@link Demografia}); which ones, by their number: when a family leaves another
 * house of the town shuts, when somebody comes back one opens again. Nothing of this is written in the world for good.
 */
public final class CaseVuote implements LotLife.Vuoti {
	/** How many squares of the world keep their fronts. */
	private static final int KEPT = 80;
	static final String[] ERBE = {"erbacce_parietaria", "erbacce_gramigna", "erbacce_cappero"};
	private static final Map<Long, List<Fronte>> FRONTI = java.util.Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, List<Fronte>> eldest) {
			return size() > KEPT;
		}
	});
	private static final Set<Long> ASKED = ConcurrentHashMap.newKeySet();

	private final java.util.function.Supplier<StatoProvincia> stato;

	private CaseVuote(java.util.function.Supplier<StatoProvincia> stato) {
		this.stato = stato;
	}

	/** The shut houses of a province: for the previews and the tests. */
	public static LotLife.Vuoti di(StatoProvincia s) {
		return new CaseVuote(() -> s);
	}

	static void register() {
		LotLife.vuoti = new CaseVuote(() -> ProvinciaServer.seen);
		SetUps.register(CaseVuote::intorno);
	}

	// ------------------------------------------------------------------ which ones

	@Override
	public String paese(int x, int z) {
		return AcquaInPaese.paese(x, z);
	}

	@Override
	public boolean casa(String town, long seed, long day) {
		StatoProvincia s = stato.get();
		if (s == null) {
			return false;
		}
		CaseAntiche.Vecchia old = CaseAntiche.of(town, seed);
		if (old != null) {
			return Rinascita.fase(s, town, old.quale()) != Rinascita.Fase.FINITA; // one of the houses for one euro: shut until somebody has mended it
		}
		Comuni.Profilo c = Comuni.of(town);
		int roll = sorte(seed), shut = (int) Demografia.di(s, town).case_;
		return roll < shut || roll < shut + Demografia.seconde(c) && !Demografia.seconda(seed, day);
	}

	@Override
	public boolean bottega(String town, long seed, long day) {
		StatoProvincia s = stato.get();
		return s != null && sorteBottega(seed) < Demografia.serrande(s, Comuni.of(town), day);
	}

	@Override
	public boolean ufficio(String town, PoiKind kind, long ref, long day) {
		StatoProvincia s = stato.get();
		if (s == null) {
			return false;
		}
		Comuni.Profilo c = Comuni.of(town);
		return switch (kind) {
			case POST_OFFICE -> !Demografia.posta(c, day);
			case DOCTORS -> !Demografia.ambulatorio(s, c, day);
			case BANK -> Demografia.di(s, town).banca != null;
			default -> Demografia.stagionale(c, kind, ref, day);
		};
	}

	/** The place of a house among a thousand: the first to shut, the last to open again. */
	static int sorte(long seed) {
		return (int) Math.floorMod(CityHash.mix(seed ^ 0x5B0A5L), 1000L);
	}

	static int sorteBottega(long seed) {
		return (int) Math.floorMod(CityHash.mix(seed ^ 0x5B07EL), 1000L);
	}

	// ------------------------------------------------------------------ what hangs on them

	/** The fronts of the houses of a square, looked for aside: null until they are known. */
	static List<Fronte> fronti(CityRepository.Loaded data, int x0, int z0, int side) {
		long key = (long) x0 << 32 | z0 & 0xFFFFFFFFL;
		List<Fronte> fronts = FRONTI.get(key);
		if (fronts == null) {
			if (ASKED.add(key)) {
				Util.backgroundExecutor().execute(() -> {
					List<Fronte> found = List.of();
					try {
						found = Facciate.del(data, AcquaInPaese::paese, x0, z0, side);
					} catch (RuntimeException e) {
						it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Case vuote: {} {}", x0, z0, e);
					}
					FRONTI.put(key, found);
					ASKED.remove(key);
				});
			}
			return null;
		}
		return fronts;
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		StatoProvincia s = ProvinciaServer.seen;
		CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (data == null || s == null) {
			return null;
		}
		List<Fronte> fronts = fronti(data, x0, z0, side);
		if (fronts == null) {
			return null;
		}
		// the houses for one euro have boards of their own: first one has to know which they are
		boolean known = true;
		for (Fronte f : fronts) {
			known &= !Rinascita.adatto(Comuni.of(f.paese())) || CaseAntiche.di(f.paese()) != null;
		}
		return known ? cose(s, fronts, day) : null;
	}

	/** What hangs on the houses of a square on a day, worked out here and now: for the previews and the tests. */
	public static List<SetUps.SetUp> cose(StatoProvincia s, CityRepository.Loaded data, long day, int x0, int z0, int side) {
		List<Fronte> fronts = Facciate.del(data, AcquaInPaese::paese, x0, z0, side);
		fronts.stream().map(Fronte::paese).distinct().filter(t -> Rinascita.adatto(Comuni.of(t))).forEach(CaseAntiche::trova);
		return cose(s, fronts, day);
	}

	private static List<SetUps.SetUp> cose(StatoProvincia s, List<Fronte> fronts, long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Fronte f : fronts) {
			CaseAntiche.Vecchia one = CaseAntiche.of(f.paese(), f.seme());
			if (it.trapanimafia.realestate.bottega.Serrande.affittato(f.id()) || one != null && Rinascita.fase(s, f.paese(), one.quale()) != null) {
				continue; // the works have their own things there (Cantiere)
			}
			Demografia.Vita v = Demografia.di(s, f.paese());
			Comuni.Profilo c = Comuni.of(f.paese());
			int h = (int) Math.floorMod(CityHash.mix(f.seme() ^ 0x5B0F0L), 1_000_000L), home = sorte(f.seme()), shop = sorteBottega(f.seme());
			boolean shut = f.luogo() == null && f.intera() && home < v.case_, old = shut && home < v.case_ * 0.34;
			boolean closed = f.bottega() && shop < v.botteghe, season = f.bottega() && !closed && shop < v.botteghe + Demografia.stagionali(c, day)
					|| f.luogo() != null && Demografia.stagionale(c, f.luogo().kind(), f.luogo().osmRef(), day);
			if (!shut && !closed && !season) {
				continue;
			}
			List<String[]> hang = new ArrayList<>(); // a piece, and where: beside the door, at the door, along the wall
			if (closed) {
				hang.add(new String[] {"cartello_casa_affittasi", "accanto"});
			} else if (season) {
				hang.add(new String[] {"cartello_casa_riapre", "accanto"});
			} else if (h % 10 < 4) {
				hang.add(new String[] {h % 7 < 3 ? "cartello_casa_vendo" : "cartello_casa_vendesi", "accanto"});
			} else if (h % 10 < 6) {
				hang.add(new String[] {"posta_piena", "accanto"});
			}
			if (old && f.anta() && h / 10 % 10 < 6) {
				hang.add(new String[] {"assi_porta", "porta"});
			}
			Colonna door = f.colonne().get(f.porta());
			int weeds = season ? 0 : old ? 62 : shut ? 34 : 18;
			out.add(SetUps.SetUp.loose(SetUps.FAR + "vuota/" + f.id() + "/" + door.x(), door.x(), door.z(), 0, 24, () -> {
				Pieces p = new Pieces();
				int beside = f.accanto(1);
				for (int k = 0; k < f.colonne().size(); k++) {
					Colonna q = f.colonne().get(k);
					boolean sign = k == beside && !hang.isEmpty() && hang.getFirst()[1].equals("accanto");
					if (!q.libera() || k == f.porta() && !old) {
						continue;
					}
					int g = CityHash.at(q.x(), q.z(), 0x5B1), y = CityTerrain.streetY(q.x(), q.z()) + 1;
					if (k != f.porta() && (sign || g % 100 < weeds)) {
						p.add(ERBE[(g >> 8) % 3], q.x(), y, q.z(), f.verso());
					}
					if (sign) {
						p.add(hang.getFirst()[0], q.x(), y + 1, q.z(), f.verso());
					}
				}
				if (hang.stream().anyMatch(a -> a[1].equals("porta")) && door.libera()) {
					p.add("assi_porta", door.x(), CityTerrain.streetY(door.x(), door.z()) + 1, door.z(), f.verso());
				}
				return p.blocks();
			}));
		}
		return out;
	}

	/** Whether a comune is one of those that empty, for who asks why. */
	static boolean siSvuota(Comuni.Profilo c) {
		return c.problema(Problema.SPOPOLAMENTO) >= 2;
	}
}
