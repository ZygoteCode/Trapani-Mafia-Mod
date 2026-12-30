package it.trapanimafia.silvestro;

import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.arredi.ScrittaEntity;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.politica.Allestimenti;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The stages of the last night of the year (phase 31 [CB-17, CB-26, CB-42]): one in each town that has a programme, put up on the thirty-first in the most open square there is and taken away after the first; four who play, a screen that counts,
 * the town that listens. Server thread, but for the rules.
 */
final class Palchi {
	private static final String FAR = SetUps.FAR + "silvestro/";
	/** The middle of the crowd of each town, once it is known. */
	private static final Map<String, int[]> LUOGHI = new HashMap<>();
	private static final Map<String, List<Spot>> FOLLE = new HashMap<>();

	private Palchi() {
	}

	static void clear() {
		LUOGHI.clear();
		FOLLE.clear();
	}

	static String palco(String comune) {
		return FAR + "palco/" + comune;
	}

	static void register() {
		SetUps.register(Palchi::intorno);
		Premises.open(Palchi::folla);
		Programme.register(Palchi::va);
		Paesani.register(Palchi::va);
	}

	/** Whether the stages are up on a day. */
	static boolean giorno(long day) {
		return SanSilvestro.di(day) == Fase.SILVESTRO || SanSilvestro.di(day) == Fase.PRIMO;
	}

	/** Where a town gathers: chosen by hand, or the most open ground near its middle; null while the map has not been read. */
	static int[] luogo(Piazza p) {
		int[] known = LUOGHI.get(p.comune());
		if (known != null) {
			return known;
		}
		int[] middle = p.scelta() != null ? p.scelta() : Piazze.centro(p.comune());
		if (CityRepository.ready(middle[0], middle[1]) == null) {
			return null;
		}
		int[] at = p.scelta() != null ? middle : Allestimenti.piazza(Comuni.of(p.comune()), middle);
		if (at == null) {
			return null;
		}
		LUOGHI.put(p.comune(), at);
		return at;
	}

	static List<SetUp> intorno(long day, int x0, int z0, int side) {
		if (!giorno(day)) {
			return List.of();
		}
		List<SetUp> out = new ArrayList<>();
		for (Piazza p : Piazza.TUTTE) {
			int[] middle = p.scelta() != null ? p.scelta() : Piazze.centro(p.comune());
			if (middle[0] < x0 - 700 || middle[0] >= x0 + side + 700 || middle[1] < z0 - 700 || middle[1] >= z0 + side + 700) {
				continue;
			}
			int[] at = luogo(p);
			if (at == null) {
				return null;
			}
			if (at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side) {
				double[] about = {at[0] + 0.5, at[1] + 0.5};
				// as large as the square lets it be: eleven boards wide, seven, five
				List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
				int[] own = p.palco(); // chosen by hand, where a tree or a palm would be in the way of who looks
				for (int half : own == null ? new int[0] : new int[] {5, 3, 2}) {
					places.add(() -> pezzi(own[0], CityTerrain.streetY(own[0], own[1]) + 1, own[1], own[2], half).blocks());
				}
				for (int half : new int[] {5, 3, 2}) {
					SetUp one = FestaPaese.vicino(palco(p.comune()), (x, y, z, way) -> pezzi(x, y, z, way, half), about, half == 5 ? 10 : 7, half == 5 ? 26 : half == 3 ? 46 : 110, 0, 24);
					places.add(one.blocks());
					places.addAll(one.others());
				}
				out.add(new SetUp(palco(p.comune()), at[0], at[1], 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size()))));
			}
		}
		return out;
	}

	/** To the right of who stands on it and looks at the square; and behind them. */
	private static int[] destra(int way) {
		return new int[] {way == 0 ? 1 : way == 2 ? -1 : 0, way == 1 ? 1 : way == 3 ? -1 : 0};
	}

	private static int[] dietro(int way) {
		return new int[] {way == 1 ? -1 : way == 3 ? 1 : 0, way == 0 ? 1 : way == 2 ? -1 : 0};
	}

	/** A stage with the middle of its front at a point: its boards, two gates of trusses with the lights, the loudspeakers, the sign over who plays. */
	static Pieces pezzi(int x, int y, int z, int way, int half) {
		int[] r = destra(way), b = dietro(way);
		int deep = half > 3 ? 4 : 3, high = half > 3 ? 6 : 5, back = way + 2 & 3;
		Pieces p = new Pieces().add("palco_pedana", x, y, z, way); // the first one says where it stands, and which way it looks
		for (int k = -half; k <= half; k++) {
			for (int d = 0; d <= deep; d++) {
				if (k != 0 || d != 0) {
					p.add("palco_pedana", x + r[0] * k + b[0] * d, y, z + r[1] * k + b[1] * d, way);
				}
			}
		}
		for (int d : new int[] {0, deep}) {
			for (int side : new int[] {-half - 1, half + 1}) {
				for (int h = 0; h < high; h++) {
					p.add("palco_traliccio", x + r[0] * side + b[0] * d, y + h, z + r[1] * side + b[1] * d, way);
				}
			}
			for (int k = -half - 1; k <= half + 1; k++) {
				p.add("palco_trave", x + r[0] * k + b[0] * d, y + high, z + r[1] * k + b[1] * d, way);
			}
			for (int k = -half + 1; k < half; k += 2) {
				if (d > 0 || half < 3 || Math.abs(k) > 2) { // the sign hangs in the middle of the first one
					p.add("faro_palco", x + r[0] * k + b[0] * d, y + high - 1, z + r[1] * k + b[1] * d, d == 0 ? back : way);
				}
			}
		}
		p.add("microfono_palco", x + b[0], y + 1, z + b[1], back);
		p.add("schermo_conto", x - r[0] + b[0] * deep, y + 1, z - r[1] + b[1] * deep, way); // behind who plays, over their heads
		for (int side : new int[] {-half - 2, half + 2}) {
			for (int h = 0; h < 4; h += 2) {
				p.add("cassa_palco", x + r[0] * side + b[0], y + h, z + r[1] * side + b[1], way);
			}
		}
		if (half >= 3) { // the sign hangs from the first gate; a big piece runs to the right of who looks at it from behind
			p.add("insegna_buon_anno", x - r[0] * 2, y + high - 2, z - r[1] * 2, way);
		}
		return p;
	}

	// ------------------------------------------------------------------ who listens

	/** The crowd of a town is known by the middle of its square. */
	private static Premises.Place folla(int x, int z) {
		for (Map.Entry<String, int[]> e : LUOGHI.entrySet()) {
			if (e.getValue()[0] == x && e.getValue()[1] == z) {
				BlockPos stage = SetUps.posto(palco(e.getKey()));
				return stage == null ? Premises.NOWHERE : new Premises.Place(0, List.of(), FOLLE.computeIfAbsent(e.getKey(), k -> posti(stage, verso(k))));
			}
		}
		return null;
	}

	/** Which way a stage looks. */
	static int verso(String comune) {
		BlockState first = SetUps.primo(palco(comune));
		Direction d = first == null || !first.hasProperty(HorizontalDirectionalBlock.FACING) ? Direction.SOUTH : first.getValue(HorizontalDirectionalBlock.FACING);
		return d == Direction.NORTH ? 0 : d == Direction.EAST ? 1 : d == Direction.SOUTH ? 2 : 3;
	}

	/** Where one stands to listen: rows before the stage, where the ground is free, all of them looking at who plays. */
	private static List<Spot> posti(BlockPos stage, int way) {
		int[] r = destra(way), b = dietro(way);
		CityRepository.Loaded l = CityRepository.at(stage.getX(), stage.getZ());
		List<Spot> out = new ArrayList<>();
		for (int row = 0; row < 8 && l != null; row++) {
			for (int k = -9; k <= 9; k += 2) {
				int side = k + row % 2, x = stage.getX() + r[0] * side - b[0] * (5 + 2 * row), z = stage.getZ() + r[1] * side - b[1] * (5 + 2 * row);
				if (OpenGround.free(l.data(), l.index(), x, z, OpenGround.Where.PEOPLE)) {
					out.add(new Spot(x, CityTerrain.streetY(x, z) + 1, z, way + 2 & 3, false));
				}
			}
		}
		return List.copyOf(out);
	}

	/** Who goes to the square, and until when: the young nearly all, the old who can stand the noise, whole families at midnight. */
	static Programme.Duty va(Resident r, long day, double hour) {
		double h = SanSilvestro.daMezzanotte(day, hour);
		if (Double.isNaN(h) || h < -2.5 || h > 2.4) {
			return null;
		}
		int age = r.identity().age();
		long own = CityHash.mix(r.id().getLeastSignificantBits() ^ Diario.anno(day) * 7_919);
		int roll = (int) Math.floorMod(own, 100L), likes = age < 6 ? 0 : age < 14 ? 34 : age < 36 ? 66 : age < 66 ? 40 : 12;
		if (roll >= likes || r.profession().lawEnforcement()) {
			return null;
		}
		Piazza best = null;
		double near = 1_500;
		for (Piazza p : Piazza.TUTTE) {
			int[] at = LUOGHI.get(p.comune());
			double far = at == null ? near : Math.hypot(r.home().doorX() - at[0], r.home().doorZ() - at[1]);
			if (far < near) {
				near = far;
				best = p;
			}
		}
		if (best == null) {
			return null;
		}
		double from = best.dalle() - 24 + (own >>> 9 & 63) / 63.0 * 0.9, to = age < 14 || age > 65 ? 0.6 + (own >>> 17 & 31) / 60.0 : 1.4 + (own >>> 17 & 31) / 40.0;
		int[] at = LUOGHI.get(best.comune());
		return h >= from && h < to ? new Programme.Duty(Activity.PASSEGGIATA, at[0], at[1]) : null;
	}

	// ------------------------------------------------------------------ every second, every quaver

	/** The four who play; the screen. */
	static void tick(ServerLevel city, long day, double hour) {
		double h = SanSilvestro.daMezzanotte(day, hour);
		if (!giorno(day)) {
			FOLLE.clear();
			return;
		}
		long clock = city.getOverworldClockTime();
		for (Piazza p : Piazza.TUTTE) {
			BlockPos stage = SetUps.posto(palco(p.comune()));
			if (stage == null || city.getNearestPlayer(stage.getX(), stage.getY(), stage.getZ(), 110, false) == null) {
				continue;
			}
			scrive(city, p, clock, h);
			if (Double.isNaN(h) || h < p.dalle() - 24.3 || h >= Piazza.FINE + 0.1) {
				continue;
			}
			int way = verso(p.comune());
			int[] r = destra(way), b = dietro(way);
			boolean on = p.suona(h);
			Accessorio[] hands = {null, Accessorio.CHITARRA, Accessorio.TROMBA, null};
			Gesto[] does = {on ? Gesto.CHIACCHIERA : Gesto.APPLAUDE, on ? null : Gesto.APPLAUDE, on ? Gesto.TROMBA : Gesto.APPLAUDE, Gesto.APPLAUDE};
			int[][] at = {{0, 2}, {-2, 2}, {2, 2}, {1, 1}};
			for (int k = 0; k < 4; k++) {
				int x = stage.getX() + r[0] * at[k][0] + b[0] * at[k][1], z = stage.getZ() + r[1] * at[k][0] + b[1] * at[k][1];
				Custodi.tiene(city, "orchestra/" + p.comune() + k, 9_000, one -> Custodi.ADULTI.test(one) && one.identity().age() < 60, x, stage.getY() + 1, z, way, null, null, hands[k], does[k]);
			}
		}
	}

	/** The words on the screen of a square. */
	static void scrive(ServerLevel city, Piazza p, long clock, double h) {
		BlockPos stage = SetUps.posto(palco(p.comune()));
		if (stage == null || !it.trapanimafia.world.Arrivo.ce(city, stage)) {
			return;
		}
		int way = verso(p.comune());
		int[] r = destra(way), b = dietro(way);
		ScrittaEntity words = null;
		for (int deep = 3; deep <= 4 && words == null; deep++) { // a small stage and a large one
			BlockPos at = stage.offset(b[0] * deep - r[0], 1, b[1] * deep - r[1]);
			BlockState there = city.getBlockState(at);
			if (there.getBlock() instanceof MultiArredoBlock big && city.getBlockEntity(big.partPos(at, there.getValue(HorizontalDirectionalBlock.FACING), 4)) instanceof ScrittaEntity found) {
				words = found;
			}
		}
		if (words == null) {
			return;
		}
		int left = Conto.manca(clock), shown = Double.isNaN(h) || h >= 0 ? left - 24_000 : left;
		String now = Double.isNaN(h) && shown <= -Conto.AUGURI ? "BUONE FESTE" : Conto.schermo(shown);
		List<String> lines = now.length() > 5 ? List.of(now.split(" ")) : List.of(now);
		if (!lines.equals(words.lines())) {
			words.write(lines, shown <= Conto.VOCE && shown > 0 ? 0xFF5A3A : 0, "");
		}
	}

	/** Every tick: one quaver after the other, from each stage that somebody hears. */
	static void musica(ServerLevel city, double h) {
		if (Double.isNaN(h)) {
			return;
		}
		for (Piazza p : Piazza.TUTTE) {
			if (!p.suona(h)) {
				continue;
			}
			long now = city.getGameTime();
			int tune = Orchestra.quale(h, now / 3), step = Orchestra.passo(tune);
			BlockPos stage = now % step == 0 ? SetUps.posto(palco(p.comune())) : null;
			if (stage == null || city.getNearestPlayer(stage.getX(), stage.getY(), stage.getZ(), 90, false) == null) {
				continue;
			}
			Orchestra.Battuta one = Orchestra.di(tune, now / step);
			BlockPos from = stage.above(3);
			nota(city, from, SoundEvents.NOTE_BLOCK_FLUTE, one.canto(), 2.2f);
			nota(city, from, SoundEvents.NOTE_BLOCK_BASS, one.basso(), 1.8f);
			nota(city, from, SoundEvents.NOTE_BLOCK_GUITAR, one.accordo(), 1.1f);
			if (one.tamburo()) {
				nota(city, from, SoundEvents.NOTE_BLOCK_BASEDRUM, 8, 1.3f);
			}
		}
	}

	private static void nota(ServerLevel city, BlockPos at, Holder<SoundEvent> instrument, int note, float volume) {
		if (note >= 0) {
			city.playSound(null, at, instrument.value(), SoundSource.RECORDS, volume, (float) Math.pow(2, (Math.min(24, note) - 12) / 12.0));
		}
	}

	/** Whether a point is before one of the stages that are up; the town, or null. */
	static String davanti(double x, double z, double within) {
		for (Piazza p : Piazza.TUTTE) {
			BlockPos stage = SetUps.posto(palco(p.comune()));
			if (stage != null && Math.hypot(stage.getX() - x, stage.getZ() - z) < within) {
				return p.comune();
			}
		}
		return null;
	}
}
