package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.ritmo.AlTempo;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which pitches are alive (phase 32 [NC3-101, NC3-103]): those a player is near to, at the hours when people play there, when it does not rain, with the lights on after dark. The people who play are of the census; one asks one of them for the
 * place with a click. Server thread.
 */
public final class Partite {
	private static final Map<String, Incontro> VIVE = new LinkedHashMap<>();
	/** No more than so many at once. */
	private static final int MOLTE = 6;
	/** Dark enough that one needs a lamp. */
	private static final double SERA = 19.1;

	private Partite() {
	}

	public static void register() {
		Filo.register();
		Carriera.init();
		Primati.init();
		Custodi.veduta("gioca", Incontro.LONTANO + 6, 24);
		TiroLibero.register();
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(entity instanceof CittadinoEntity e)) {
				return InteractionResult.PASS;
			}
			for (Incontro i : VIVE.values()) {
				int n = i.posto(e);
				if (n >= 0) {
					chiede(p, i, n);
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});
		ServerPlayNetworking.registerGlobalReceiver(Filo.Tasto.TYPE, (t, context) -> {
			ServerPlayer p = context.player();
			Incontro i = di(p);
			if (!Double.isFinite(t.x()) || !Double.isFinite(t.z())) {
				return;
			}
			if (AlTempo.tiene(p)) {
				AlTempo.tasto(p, t);
				return;
			}
			if (i != null) {
				if (i.aperta()) {
					i.tasto(i.posto(p), t, p.level().getGameTime());
				}
			} else {
				TiroLibero.tasto(p, t);
			}
		});
	}

	/** The match a player is in, or null. */
	static Incontro di(ServerPlayer p) {
		for (Incontro i : VIVE.values()) {
			if (i.posto(p) >= 0) {
				return i;
			}
		}
		return null;
	}

	/** Whether a player is playing: nothing else is asked of them meanwhile. */
	public static boolean gioca(ServerPlayer p) {
		return di(p) != null;
	}

	/** Whether somebody of the town is in a match, or has lent their place. */
	public static boolean gioca(CittadinoEntity e) {
		return VIVE.values().stream().anyMatch(i -> i.posto(e) >= 0);
	}

	private static void chiede(ServerPlayer p, Incontro i, int n) {
		if (di(p) != null) {
			return;
		}
		if (p.isPassenger() || p.isSpectator()) {
			Vita.sotto(p, ChatFormatting.YELLOW, "sport.a_piedi");
			return;
		}
		if (i.posti[n].p != null) { // the one who has lent it to somebody else
			Vita.dice(i.posti[n].e, "sport.gia_dato", i.posti[n].p.getGameProfile().name());
			return;
		}
		TiroLibero.lascia(p);
		i.entra(p, n, p.level().getGameTime());
	}

	/** Whether a match is on at a pitch. */
	static boolean viva(String id) {
		return VIVE.containsKey(id);
	}

	/** Whether people play there now. Pure, but for the weather of the day. */
	static boolean aperto(Campi.Voce v, long day, double hour) {
		Sport s = v.sport();
		if (hour < s.apre || hour >= s.chiude || hour >= SERA && !v.luce() || Allerte.piove(day, hour) > 0) {
			return false;
		}
		if (s == Sport.BEACH && CityWeather.of(day) == CityWeather.Wind.MAESTRALE) {
			return false; // the red flag is up: nobody is on the sand
		}
		// not every pitch at every hour: in the afternoon nearly always, on a working morning now and then
		int weekday = it.trapanimafia.core.CityCalendar.weekday(day);
		int often = hour >= 15.5 || weekday >= 5 ? 90 : s == Sport.BOCCE || s == Sport.BEACH ? 85 : 40;
		return Math.floorMod(CityHash.mix(v.id().hashCode() * 31L + day * 7 + (int) (hour / 3)), 100L) < often;
	}

	public static void secondo(ServerLevel city, long day, double hour) {
		Set<String> near = new HashSet<>();
		for (ServerPlayer p : city.players()) { // the nets on the beaches, when they are up
			for (var rete : it.trapanimafia.world.live.Lidi.reti(p.getX(), p.getZ(), Incontro.LONTANO)) {
				if (it.trapanimafia.world.live.SetUps.up(rete.id())) {
					Campi.nostro(Campi.lido(rete));
				} else {
					Campi.toglie("lido/" + rete.id());
				}
			}
		}
		for (ServerPlayer p : city.players()) {
			for (Campi.Voce v : Campi.vicini(p.getX(), p.getZ(), Incontro.LONTANO)) {
				if (near.contains(v.id()) || !aperto(v, day, hour)) {
					continue;
				}
				Campo c = Campi.campo(v);
				if (c == null || Math.abs(p.getY() - c.y()) > 24) {
					continue;
				}
				near.add(v.id());
				if (!VIVE.containsKey(v.id()) && VIVE.size() < MOLTE) {
					Incontro i = nuovo(v, c);
					if (i != null) {
						VIVE.put(v.id(), i);
						rete(v, true);
					}
				}
			}
		}
		if (hour >= Sport.JUDO.apre && hour < Sport.JUDO.chiude && it.trapanimafia.core.CityCalendar.weekday(day) < 6) {
			for (ServerPlayer p : city.players()) { // a mat in a gym
				net.minecraft.core.BlockPos mat = AlTatami.tappeto(p);
				if (mat != null) {
					Campi.Voce v = AlTatami.voce(mat, city.getBlockState(mat));
					near.add(v.id());
					if (!VIVE.containsKey(v.id()) && VIVE.size() < MOLTE) {
						VIVE.put(v.id(), new AlTatami(v, new Campo(v.id(), v.x(), v.z(), v.ax(), v.az(), 1.5, 1.5, mat.getY() + 0.125)));
					}
				}
			}
		}
		for (Incontro i : List.copyOf(VIVE.values())) {
			if (!near.contains(i.voce.id()) && !i.conGiocatori()) {
				VIVE.remove(i.voce.id());
				rete(i.voce, false);
				i.via(city);
			} else {
				i.secondo(city, day, hour);
			}
		}
		TiroLibero.secondo(city, day);
	}

	/** Those who bathe leave the places of a net where a match is played. */
	private static void rete(Campi.Voce v, boolean taken) {
		if (v.id().startsWith("lido/")) {
			it.trapanimafia.world.live.Lidi.presa(v.id().substring(5), taken);
		}
	}

	private static Incontro nuovo(Campi.Voce v, Campo c) {
		return switch (v.sport()) {
			case BASKET -> new UnoControUno(v, c);
			case TENNIS, PADEL, VOLLEY, BEACH -> new ConLaRete(v, c);
			case CALCIO -> new Calcetto(v, c);
			case BOCCE -> new InBocce(v, c);
			default -> null;
		};
	}

	public static void tick(ServerLevel city) {
		long now = city.getGameTime();
		for (Incontro i : List.copyOf(VIVE.values())) {
			i.tick(city, now);
		}
		TiroLibero.tick(city, now);
		AlTempo.tick(city, now);
	}

	/** Something that may be the best of a place. */
	static void primato(ServerPlayer p, Campi.Voce where, String what, int much) {
		String key = what + "/" + where.id();
		int[] range = switch (what) {
			case "canestri" -> new int[] {6, 11};
			case "scambio" -> new int[] {12, 21};
			default -> new int[] {3, 7};
		};
		Primati.Primato had = Primati.di(p.level().getServer(), key, where.x(), where.z(), range[0], range[1]);
		if (Primati.prova(p, key, had, much, "primato_" + what, had.quanto(), dove(where)) != null) {
			Vita.scrive(p, ChatFormatting.GOLD, "sport.primato." + what, much, had.di(), had.quanto());
			Vita.suona(p, it.trapanimafia.quotidiano.QuotidianoSuoni.APPLAUSI, 0.7f, 1);
		}
	}

	/** What a pitch is called: as the map does, or by its street. */
	static String dove(Campi.Voce v) {
		if (!v.nome().isEmpty()) {
			return v.nome();
		}
		CityRepository.Loaded city = CityRepository.ready((int) v.x(), (int) v.z());
		String street = city == null ? "" : it.trapanimafia.world.guide.Guida.street(city, (int) v.x(), (int) v.z());
		return street == null || street.isEmpty() ? "?" : street;
	}

	public static void clear() {
		VIVE.clear();
		AlTempo.clear();
		TiroLibero.clear();
		Primati.clear();
		Campi.clear();
	}

	/** A player goes: their hands are free. */
	public static void saluta(ServerPlayer p) {
		Corpo.libera(p);
		TiroLibero.lascia(p);
	}

	static boolean quiete(ServerLevel level) {
		return level.dimension() == TrapaniWorld.LEVEL;
	}
}
