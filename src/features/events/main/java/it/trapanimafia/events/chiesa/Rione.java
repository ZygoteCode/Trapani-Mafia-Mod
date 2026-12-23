package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The feast of a quarter (phase 23 [CC-25]): the lights before the church from the evening before, the band, the stands, the rockets. It is as big as what has been collected going from door to door: with
 * little there are only the lights. The town of the great patrons has its own feasts; this is that of the people who live round one church.
 */
public final class Rione {
	/** What a full feast costs, in cents; from how much of it there is the band, the stands, the rockets. */
	public static final long COSTO = 400_000;
	static final double BANDA = 0.45, BANCHI = 0.65, FUOCHI = 0.9;
	/** From how many days before one collects; the evening, the band, the rockets, in hours. */
	static final int QUESTUA = 8;
	static final double SERA = 19, SUONA = 20.3, FINE = 22.6, BOTTI = 22.7;
	public static final int BANDISTI = 7;
	/** What the players have given for the feasts of now: the same as in the save, to be asked where there is no server at hand. */
	private static final Map<String, Long> OFFERTI = new ConcurrentHashMap<>();
	private static final int[] MARCIA = {7, 7, 12, 12, 14, 14, 16, -1, 16, 14, 12, 14, 16, 12, 7, -1};

	private Rione() {
	}

	static void register() {
		SetUps.register(Rione::intorno);
		Programme.register(Rione::duty);
	}

	static void dimentica() {
		OFFERTI.clear();
	}

	/** The feast of a church that is on or is being got ready: the day it falls on, or -1. */
	public static long prossima(Chiesa c, long day) {
		int d = c.comunita() == Comunita.PARROCCHIA && inCitta(c) ? Patroni.giorno(c.nome()) : -1;
		long on = d < 0 ? -1 : day + Math.floorMod(d - CityCalendar.cycleDay(day), CityCalendar.CYCLE);
		return d < 0 || on - day > QUESTUA ? -1 : on;
	}

	/** The towns have the feast of their own patron (phase 20): here the quarters of the city, down to the foot of the mountain. */
	private static boolean inCitta(Chiesa c) {
		Comuni.Profilo town = Comuni.at(c.x(), c.z());
		return town != null && (town.id().equals("trapani") || town.id().equals("erice") && c.x() < 5_200);
	}

	static String chiave(Chiesa c, long on) {
		return c.ref() + "/" + on;
	}

	/** What has been collected for a feast by a day, in cents: from the houses a little more each day, and what the players have given. */
	public static long raccolta(Chiesa c, long on, long day) {
		double full = 0.42 + Math.floorMod(CityHash.mix(c.ref() * 31 ^ on), 45L) / 100.0;
		double part = Math.clamp((QUESTUA + 1 - (on - day)) / (double) (QUESTUA + 1), 0, 1);
		return Math.min(COSTO, Math.round(COSTO * full * part / 100) * 100 + OFFERTI.getOrDefault(chiave(c, on), 0L));
	}

	/** 0 only the lights, 1 the band too, 2 the stands, 3 the rockets. */
	public static int livello(long raised) {
		double part = raised / (double) COSTO;
		return part >= FUOCHI ? 3 : part >= BANCHI ? 2 : part >= BANDA ? 1 : 0;
	}

	/** What the players have given, by feast: from the save. */
	static void offerti(Map<String, Long> all) {
		OFFERTI.clear();
		OFFERTI.putAll(all);
	}

	// ------------------------------------------------------------------ what stands there

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (data == null) {
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k : data.index().pois(x0, z0, x0 + side - 1, z0 + side - 1)) {
			Poi p = data.data().pois().get(k);
			Chiesa c = p.kind() == PoiKind.PLACE_OF_WORSHIP ? Parrocchie.di(data, p) : null;
			if (c != null) {
				out.addAll(allestimenti(data, c, day));
			}
		}
		return out;
	}

	/** All that is put up for a church on a day; from the evening before the lights. */
	public static List<SetUps.SetUp> allestimenti(CityRepository.Loaded data, Chiesa c, long day) {
		long on = prossima(c, day);
		if (on < 0 || on > day + 1) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		String name = SetUps.FAR + "rione/" + c.ref() + "/";
		double from = on == day ? 0 : SERA - 1.5;
		int dx = c.verso() == 1 ? 1 : c.verso() == 3 ? -1 : 0, dz = c.verso() == 2 ? 1 : c.verso() == 0 ? -1 : 0;
		int n = 0;
		for (int along : new int[] {0, -11, 11, -22, 22, 33, -33}) { // over the street that goes by the church
			double[] at = {c.sagrato()[0] + dx * 2 + dz * along + 0.5, c.sagrato()[1] + dz * 2 + dx * along + 0.5};
			out.add(FestaPaese.arco(name + "arco/" + n++, data, at, dx != 0 ? 0 : 90, from));
		}
		int size = livello(raccolta(c, on, day));
		double[] door = {c.sagrato()[0] + 0.5, c.sagrato()[1] + 0.5};
		if (size >= 1) {
			out.add(FestaPaese.vicino(name + "cassa_armonica", "cassa_armonica", door, 9, 60, from));
		}
		if (size >= 2 && on == day) {
			out.add(FestaPaese.vicino(name + "calia/0", "banchetto_calia", door, 6, 50, 9.5));
			out.add(FestaPaese.vicino(name + "calia/1", "bancarella_dolciumi", door, 9, 60, 9.5));
		}
		return out;
	}

	/** Whether there is a feast round a place on a day: who sells the calia sells it. */
	public static boolean festa(double x, double z, long day) {
		return Parrocchie.vicine(x, z, 110).stream().anyMatch(c -> prossima(c, day) == day);
	}

	// ------------------------------------------------------------------ who comes, the band, the rockets

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < SERA || hour >= BOTTI + 0.5 || r.identity().age() < 8) {
			return null;
		}
		Chiesa c = Parrocchie.di(r.habits().churchX(), r.habits().churchZ());
		if (c.comunita() != Comunita.PARROCCHIA || prossima(c, day) != day) {
			return null;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ c.ref());
		double mine = SERA + Math.floorMod(h / 100, 16L) / 10.0;
		if (Math.floorMod(h, 100L) >= 34 || hour < mine) {
			return null;
		}
		int[] at = posto(c, h);
		return new Programme.Duty(Activity.PASSEGGIATA, at[0], at[1]);
	}

	/** Where one stands in the street before the church: here and there, not in a line. */
	public static int[] posto(Chiesa c, long h) {
		int dx = c.verso() == 1 ? 1 : c.verso() == 3 ? -1 : 0, dz = c.verso() == 2 ? 1 : c.verso() == 0 ? -1 : 0;
		CityRepository.Loaded data = CityRepository.ready(c.sagrato()[0], c.sagrato()[1]);
		int[] at;
		for (int k = 0; k < 12; k++) { // not in a wall
			long roll = k == 0 ? h : CityHash.mix(h + k);
			int along = (int) Math.floorMod(roll / 7, 27L) - 13, out = 4 + (int) Math.floorMod(roll / 211, 4L) - k % 7;
			at = new int[] {c.sagrato()[0] + dx * out + dz * along, c.sagrato()[1] + dz * out + dx * along};
			if (data == null || !CityTerrain.built(data.data(), data.index(), at[0], at[1])) {
				return at;
			}
		}
		return c.sagrato();
	}

	/** Every two seconds: the band, one note after the other, and the rockets at the end. */
	static void tick(ServerLevel city, ServerPlayer near, long day, double hour) {
		if (hour < SUONA || hour >= BOTTI + 0.35) {
			return;
		}
		for (Chiesa c : Parrocchie.vicine(near.getX(), near.getZ(), 140)) {
			if (prossima(c, day) != day) {
				continue;
			}
			int size = livello(raccolta(c, day, day));
			if (hour >= BOTTI && size >= 3) {
				double a = city.getRandom().nextDouble() * Math.PI * 2;
				EventsFeature.launchFireworkAt(city, (int) (c.sagrato()[0] + Math.cos(a) * 60), (int) (c.sagrato()[1] + Math.sin(a) * 60));
			} else if (hour < FINE && size >= 1) {
				suona(city, c);
			}
		}
	}

	/** Where a player of the band stands: a half circle before the church, open to the street. */
	public static int[] banda(Chiesa c, int k) {
		int dx = c.verso() == 1 ? 1 : c.verso() == 3 ? -1 : 0, dz = c.verso() == 2 ? 1 : c.verso() == 0 ? -1 : 0;
		double a = (k + 0.5) / BANDISTI * Math.PI;
		int along = (int) Math.round(Math.cos(a) * 3.2), out = 2 - (int) Math.round(Math.sin(a) * 2.4);
		return new int[] {c.sagrato()[0] + dz * along + dx * out, c.sagrato()[1] + dx * along + dz * out};
	}

	private static void suona(ServerLevel city, Chiesa c) {
		int dx = c.verso() == 1 ? 1 : c.verso() == 3 ? -1 : 0, dz = c.verso() == 2 ? 1 : c.verso() == 0 ? -1 : 0;
		int x = c.sagrato()[0] + dx * 4, z = c.sagrato()[1] + dz * 4;
		boolean playing = city.getGameTime() / 40 % 24 < 18;
		for (int k = 0; k < BANDISTI; k++) {
			boolean trumpet = k % 3 == 1, drum = k == 3, big = k == 5;
			int[] at = banda(c, k);
			CittadinoEntity e = InServizio.tiene(city, "banda_rione/" + c.ref() + "/" + k, at[0], at[1], Abito.BANDISTA, null);
			if (e != null) {
				CitizenAccessories.part(e, Abito.BANDISTA, Accessorio.BERRETTO_BANDA, big ? Accessorio.MAZZA : drum ? Accessorio.BACCHETTA : trumpet ? Accessorio.TROMBA : Accessorio.CLARINETTO, big ? Accessorio.GRANCASSA : drum ? Accessorio.TAMBURO : null,
						!playing ? null : big ? Gesto.GRANCASSA : drum ? Gesto.TAMBURO : trumpet ? Gesto.TROMBA : Gesto.CLARINETTO);
			}
		}
		if (playing) {
			int note = MARCIA[(int) (city.getGameTime() / 40 % MARCIA.length)];
			double y = CityTerrain.streetY(x, z) + 1;
			if (note >= 0) {
				city.playSound(null, x, y, z, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.RECORDS, 1.6f, (float) Math.pow(2, (note - 12) / 12.0));
			}
			city.playSound(null, x, y, z, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.RECORDS, 1f, 1f);
		}
	}
}
