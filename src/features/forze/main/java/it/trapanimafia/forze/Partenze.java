package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.entity.Portata;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.PathDriver;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.route.Closures;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Some of the regiment leave, and come back (phase 28 [FA-25]): on a Saturday of October the coach waits beside the barracks, their families are there to say goodbye, a child has a sign; a week of the game later, before Christmas, the same
 * coach and the same people. Where they have been and why nobody says, and there is nothing else to see of it. The place is the pavement along the fence; who stands where is pure.
 */
final class Partenze implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.forze.partenze.";
	/** The days of the cycle, the hours of what happens on each. */
	static final int PARTE = 19, TORNA = 26;
	static final double SALUTI = 7.6, SALGONO = 8.45, VIA = 8.95, ARRIVA = 17.4, ABBRACCI = 17.5, FINE = 18.6;
	/** Which of the regiment, by their number there, and how many at the most; how many have come to see them. */
	static final int PRIMO = 19, QUANTI = 7, FAMIGLIE = 14, BANDA = 4;
	/** The coach: where it stands and which way it looks; its door. */
	static final double[] PULLMAN = {2236.3, -463.5};
	static final int[] PORTA = {2239, -466};
	private static final float YAW = 180;
	private static final double VEDE = 70;

	private static final Oggi OFFERTO = new Oggi("caffe_ritorno");
	private static final PathDriver GUIDA = new PathDriver();
	private static VehicleEntity pullman;
	private static int prima = -1;
	private static long suonato = Long.MIN_VALUE;

	private Partenze() {
	}

	static void clear() {
		pullman = null;
		prima = -1;
		suonato = Long.MIN_VALUE;
	}

	static void register() {
		DialogueOptions.register(new Partenze());
		Soste.register(day -> {
			int c = CityCalendar.cycleDay(day);
			return !Sistema.CERIMONIE.acceso() || c != PARTE && c != TORNA ? List.of() : List.of(new Soste.Sosta(VehicleType.CORRIERA, 1, PULLMAN[0], PULLMAN[1], YAW, false, "", c == PARTE ? 7 : 16.6, c == PARTE ? 9.6 : 19));
		});
		NewsDesk.addSpecial(day -> !Sistema.CERIMONIE.acceso() ? null : CityCalendar.cycleDay(day) == PARTE ? "trapani_mafia.news.special.partenza" : CityCalendar.cycleDay(day) == TORNA ? "trapani_mafia.news.special.ritorno" : null);
		TalkOfTheTown.register(day -> !Sistema.CERIMONIE.acceso() ? null : CityCalendar.cycleDay(day) == PARTE ? "forze_partenza" : CityCalendar.cycleDay(day) == TORNA ? "forze_ritorno" : null);
	}

	/** Which moment it is: -1 none, 0 the goodbyes, 1 they get in, 2 the coach is gone, 3 it is back, 4 the embraces. */
	static int momento(long day, double hour) {
		int c = CityCalendar.cycleDay(day);
		return c == PARTE ? hour < SALUTI || hour >= VIA + 0.5 ? -1 : hour < SALGONO ? 0 : hour < VIA ? 1 : 2 : c == TORNA ? hour < ARRIVA - 0.6 || hour >= FINE ? -1 : hour < ABBRACCI ? 3 : 4 : -1;
	}

	/** Whether somebody of the regiment is away, or on their way: neither in the yard nor in the streets. */
	static boolean lontano(int number, long day, double hour) {
		if (number < PRIMO || number >= PRIMO + QUANTI) {
			return false;
		}
		int c = CityCalendar.cycleDay(day);
		return c == PARTE && hour >= 7 || c > PARTE && c < TORNA || c == TORNA && hour < FINE;
	}

	/** The pavement along the fence: the column beside it, by how far down the street one is. */
	static int marciapiede(int z) {
		return z <= -460 ? 2239 : z <= -450 ? 2240 : z <= -447 ? 2241 : 2242;
	}

	/** Where the k-th of who has come stands: along the fence, one a step before the other. */
	static int[] famiglia(int k) {
		int z = -460 + k;
		return new int[] {marciapiede(z) - k % 2, z};
	}

	/** Where the k-th of who leaves is: before their own people, then one after the other at the door; null when they are in, or not out yet. */
	static int[] soldato(int k, long day, double hour) {
		int m = momento(day, hour), z = -460 + 2 * k;
		int[] mine = {marciapiede(z) - 3, z};
		if (m == 0) {
			return mine;
		}
		double at = SALGONO + 0.05 * k;
		if (m == 1) {
			return hour < at ? mine : hour < at + 0.09 ? PORTA : null;
		}
		double out = ABBRACCI + 0.05 * k;
		return m == 4 && hour >= out ? hour < out + 0.05 ? PORTA : mine : null;
	}

	/** Those four who play, across the street. */
	static int[] banda(int k) {
		return new int[] {2230 - k % 2, -459 + k};
	}

	private static List<Resident> partono() {
		List<Resident> all = Organico.di(ZoneMilitari.di(CasermeAperte.ZONA));
		return all.size() <= PRIMO ? List.of() : all.subList(PRIMO, Math.min(all.size(), PRIMO + QUANTI));
	}

	/** The people of who leaves: husbands and wives, the children, the parents; as many as there is room for. */
	private static List<Resident> parenti() {
		List<Resident> out = new ArrayList<>();
		for (Resident r : partono()) {
			List<UUID> ids = new ArrayList<>();
			if (r.family().spouse() != null) {
				ids.add(r.family().spouse());
			}
			ids.addAll(r.family().children());
			ids.addAll(r.family().parents());
			for (UUID id : ids.subList(0, Math.min(2, ids.size()))) {
				Resident q = ResidentsFeature.resident(id);
				if (q != null && q.alive && out.size() < FAMIGLIE && !out.contains(q)) {
					out.add(q);
				}
			}
		}
		return out;
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now) {
		if (pullman != null) {
			boolean unseen = city.getNearestPlayer(pullman.getX(), pullman.getY(), pullman.getZ(), 110, false) == null;
			if (pullman.isRemoved() || GUIDA.done() || GUIDA.step(city, pullman, 0.24f, 0.2f, unseen, false) || unseen) {
				pullman.discard();
				pullman = null;
			}
		}
		if (now % 10 != 6) {
			return;
		}
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		int m = Sistema.CERIMONIE.acceso() ? momento(day, hour) : -1;
		if (m < 0) {
			if (prima >= 0) {
				Closures.passing("partenza", Set.of());
			}
			prima = m;
			return;
		}
		boolean near = city.players().stream().anyMatch(p -> Math.hypot(p.getX() - 2238, p.getZ() + 456) < VEDE);
		CityRepository.Loaded l = CityRepository.get();
		if (prima < 0 && l != null) {
			Closures.passing("partenza", Closures.intorno(l, 2236, -458, 16));
		}
		if (near) {
			gente(city, m, day, hour);
			if (m != prima) {
				succede(city, m, now);
			}
		}
		prima = m;
	}

	private static void succede(ServerLevel city, int m, long now) {
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - 2238, p.getZ() + 456) < 40) {
				p.sendSystemMessage(Component.translatable(K + "momento." + m).withStyle(ChatFormatting.GRAY));
			}
		}
		if ((m == 0 || m == 4) && now - suonato > 1_000) {
			suonato = now;
			city.playSound(null, 2230.5, CityTerrain.standY(2230, -458) + 1.5, -457.5, m == 0 ? ForzeSuoni.CORONA : ForzeSuoni.SALUTO, SoundSource.RECORDS, 2.4f, 1f);
		}
		if (m == 2) {
			// the coach goes up the street, and nobody moves until it has turned
			VehicleEntity coach = Soste.prendi(VehicleType.CORRIERA, PULLMAN[0], PULLMAN[1]);
			if (coach != null) {
				pullman = coach;
				GUIDA.lane(0);
				GUIDA.follow(List.of(new double[] {PULLMAN[0], PULLMAN[1]}, new double[] {2234.6, -480}, new double[] {2230, -520}, new double[] {2224, -575}, new double[] {2221, -600}));
			}
		}
	}

	/** The paving under somebody: beside the fence the pavement is a step higher than the street. */
	private static double suolo(ServerLevel city, int[] at) {
		return Portata.suolo(city, at[0] + 0.5, CityTerrain.standY(at[0], at[1]) + 0.9, at[1] + 0.5);
	}

	private static void gente(ServerLevel city, int m, long day, double hour) {
		List<Resident> go = partono(), kin = parenti();
		int brought = 0;
		for (int k = 0; k < go.size(); k++) {
			String key = "partenza/soldato/" + k;
			int[] at = soldato(k, day, hour);
			if (at == null) {
				UUID who = Custodi.chi(key);
				CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
				if (who != null) {
					Custodi.lascia(key);
				}
				if (e != null) { // on the coach
					e.discard();
				}
				continue;
			}
			boolean door = at == PORTA;
			Custodi.tieni(city, key, go.get(k), at[0], suolo(city, at), at[1], door ? 3 : 1, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, Accessorio.SACCO_MARINARO, m == 4 && !door ? Gesto.CHIACCHIERA : null);
		}
		for (int k = 0; k < FAMIGLIE; k++) {
			String key = "partenza/famiglia/" + k;
			boolean there = Custodi.chi(key) != null;
			if (!there && brought >= 4) {
				continue;
			}
			brought += there ? 0 : 1;
			int[] at = famiglia(k);
			boolean child = k % 5 == 3;
			Accessorio hand = k == 3 ? Accessorio.CARTELLO_TORNA : m >= 3 && k % 3 == 0 ? Accessorio.BANDIERINA_CARTA : null;
			Gesto habit = k == 3 ? Gesto.STENDARDO : m == 2 || m == 1 && k % 2 == 0 ? Gesto.AGITA : m == 4 && k % 2 == 0 ? Gesto.APPLAUDE : null;
			double y = suolo(city, at);
			if (k < kin.size() && k != 3) {
				Custodi.tieni(city, key, kin.get(k), at[0], y, at[1], 3, null, null, hand, habit);
			} else {
				Custodi.tiene(city, key, 2_600, r -> child ? r.identity().age() >= 6 && r.identity().age() <= 11 : r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 22 && r.identity().age() <= 76, at[0], y, at[1], 3, null, null, hand, habit);
			}
		}
		for (int k = 0; k < BANDA; k++) {
			int[] at = banda(k);
			boolean plays = m == 0 && hour < SALUTI + 0.35 || m == 4 && hour < ABBRACCI + 0.35;
			CittadinoEntity e = Custodi.tiene(city, "partenza/banda/" + k, 5_000, r -> r.faction.isEmpty() && r.identity().age() >= 18 && r.identity().age() <= 70, at[0], suolo(city, at), at[1], 1, Abito.BANDISTA, Accessorio.BERRETTO_BANDA,
					k == 0 ? Accessorio.TROMBA : k == 1 ? Accessorio.CLARINETTO : k == 2 ? Accessorio.FLICORNO_BASSO : Accessorio.BACCHETTA, null);
			if (e != null) {
				Gesto play = !plays ? null : k == 0 ? Gesto.TROMBA : k == 1 ? Gesto.CLARINETTO : k == 2 ? Gesto.FLICORNO : Gesto.TAMBURO;
				CitizenAccessories.part(e, Abito.BANDISTA, Accessorio.BERRETTO_BANDA, k == 0 ? Accessorio.TROMBA : k == 1 ? Accessorio.CLARINETTO : k == 2 ? Accessorio.FLICORNO_BASSO : Accessorio.BACCHETTA, k == 3 ? Accessorio.TAMBURO : null, play);
			}
		}
	}

	// ------------------------------------------------------------------ what one says

	private static String parte(UUID who) {
		String key = Custodi.chiave(who);
		return key == null || !key.startsWith("partenza/") ? null : key.substring(9, key.lastIndexOf('/'));
	}

	/** Whether the bars round the barracks offer: the evening they are back. */
	static boolean offrono(long day, double hour) {
		return Sistema.CERIMONIE.acceso() && CityCalendar.cycleDay(day) == TORNA && hour >= ABBRACCI && hour < 21.5;
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return parte(r.id()) != null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long clock = p.level().getServer().overworld().getOverworldClockTime();
		CityRepository.Loaded city = CityRepository.get();
		if (parte(r.id()) != null) {
			out.add(new DialogueOptions.Option("partenze_parla", Component.translatable(K + "chiedi.parla"), 1));
		} else if (offrono(CityCalendar.day(clock), CityCalendar.hour(clock)) && r.onDuty && city != null && Indotto.negozi(city.data()).containsKey(r.work().poiRef())) {
			out.add(new DialogueOptions.Option("partenze_caffe", Component.translatable(K + "chiedi.caffe"), 3));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (id.equals("partenze_caffe") && offrono(day, CityCalendar.hour(clock))) {
			if (OFFERTO.getOrDefault(p.getUUID(), -1L) != day) {
				OFFERTO.put(p.getUUID(), day);
				InPiazza.da(p, new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("caffe"))));
				npc.gesture(Gesto.SERVE);
			}
			return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, "partenze_bar", Map.of()).orElse(null));
		}
		String part = id.equals("partenze_parla") ? parte(r.id()) : null;
		if (part == null) {
			return null;
		}
		boolean back = CityCalendar.cycleDay(day) == TORNA;
		return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, part.equals("banda") ? "cerimonia_banda" : (back ? "ritorno_" : "partenza_") + part, Map.of()).orElse(null));
	}
}
