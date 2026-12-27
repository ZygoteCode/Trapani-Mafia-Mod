package it.trapanimafia.ombre;

import it.trapanimafia.armi.Largo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.ombre.Catalogo.Involucro;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Something forgotten on the ground (phase 30 [DD-5]): on the mornings after the evenings out, where people stood the night before, a tin with nothing written on it, a paper bag, a knotted handkerchief. One calls the 112 and stays there, or
 * takes it to a patrol, or leaves it where it is. There is nothing else one can do with it. Server thread; where it is is pure.
 */
final class Ritrovati implements DialogueOptions.Provider {
	static final String T = "trapani_mafia.ombre.ritrovato.";
	static final double DALLE = 6, ALLE = 13.5;
	/** How far from the middle of the two streets one goes out on; how many on a morning, at the most. */
	private static final int INTORNO = 70, QUANTI = 2;
	private static final String[] VIE = {"Lungomare Dante Alighieri", "Via Torrearsa"};

	/** One of them: where, in what. */
	record Trovato(String id, int x, int z, Involucro in) {
	}

	/** Those one has called for: by whom, when the two of them come, when they have gone. */
	private static final class Chiamata {
		final UUID chi;
		final int x, z;
		final long arrivano;
		boolean presa;

		Chiamata(UUID who, int x, int z, long at) {
			chi = who;
			this.x = x;
			this.z = z;
			arrivano = at;
		}
	}

	private static final Map<String, Trovato> OGGI = new HashMap<>();
	private static final Map<String, Chiamata> CHIAMATE = new HashMap<>();
	private static final Map<UUID, String> DAVANTI = new HashMap<>();
	private static final int VENGONO = 420, RESTANO = 700;

	static void clear() {
		OGGI.clear();
		CHIAMATE.clear();
		DAVANTI.clear();
	}

	/** Which there are on a morning: after a Friday or a Saturday, by the sea front or the street one goes out in, never where children are. Pure, but for the map. */
	static List<Trovato> del(long day, CityRepository.Loaded l) {
		int week = CityCalendar.weekday(day);
		if (l == null || week != 5 && week != 6 || CityCalendar.solemn(day) || CityCalendar.quiet(day)) {
			return List.of();
		}
		List<Trovato> out = new ArrayList<>();
		int many = (int) Math.floorMod(CityHash.mix(day * 0xD1B54A35L), QUANTI + 1L);
		for (int k = 0; k < 24 && out.size() < many; k++) {
			long h = CityHash.mix(day * 0x9E3779B9L + k * 0x51ED27L);
			int[] at = l.streetMidpoint(VIE[(int) Math.floorMod(h >>> 5, (long) VIE.length)]);
			if (at == null) {
				continue;
			}
			// where there was a group last night, somewhere off the road
			List<int[]> spot = Largo.di(at[0] + (int) Math.floorMod(h >>> 11, 2L * INTORNO) - INTORNO, at[1] + (int) Math.floorMod(h >>> 23, 2L * INTORNO) - INTORNO, 1, 22, (x, y, z) -> true);
			if (spot.isEmpty()) {
				continue;
			}
			int x = spot.getFirst()[0], z = spot.getFirst()[2];
			if (!Serata.vietato(l, x + 0.5, z + 0.5) && out.stream().allMatch(o -> Math.hypot(o.x - x, o.z - z) > 40)) {
				out.add(new Trovato("involucro/" + day + "/" + x + "_" + z, x, z, Involucro.values()[(int) Math.floorMod(h >>> 37, 3L)]));
			}
		}
		return out;
	}

	static void register() {
		Ritrovati it = new Ritrovati();
		DialogueOptions.register(it);
		SetUps.register((SetUps.Provider) day -> {
			if (!Regole.permesso(Cosa.INCONTRI)) {
				return List.of();
			}
			List<SetUps.SetUp> out = new ArrayList<>();
			for (Trovato t : del(day, CityRepository.get())) {
				OGGI.put(t.id, t);
				out.add(new SetUps.SetUp(t.id, t.x, t.z, DALLE, ALLE, () -> new Pieces().add("involucro_" + t.in.id(), t.x, CityTerrain.standY(t.x, t.z), t.z, (t.x + t.z) & 3).blocks()).vicino(3));
			}
			return out;
		});
		Usi.on((p, city, pos, state) -> {
			for (Trovato t : OGGI.values()) {
				BlockPos at = SetUps.dove(t.id);
				if (at != null && at.distManhattan(pos) <= 1) {
					DAVANTI.put(p.getUUID(), t.id);
					Pagine.mostra(p, "ritrovato:");
					return true;
				}
			}
			return false;
		}, "involucro_latta", "involucro_busta", "involucro_fazzoletto");
		Pagine.register("ritrovato", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Trovato t = OGGI.get(DAVANTI.getOrDefault(p.getUUID(), ""));
				return t == null ? null : foglio(t.in, CHIAMATE.containsKey(t.id));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Ritrovati.tasto(p, action);
			}
		});
	}

	/** What one has in front of one's feet, and what one may do. Pure. */
	static Pagina foglio(Involucro in, boolean called) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(T + "titolo." + in.id())).testo(Component.translatable(T + "testo." + in.id()));
		if (called) {
			return w.riga().buono(Component.translatable(T + "arrivano")).pagina("ritrovato");
		}
		return w.tasto(Component.translatable(T + "chiama"), "ritrovato:chiama").tasto(Component.translatable(T + "porta"), "ritrovato:porta").tasto(Component.translatable(T + "lascia"), "ritrovato:lascia").riga().piccolo(Component.translatable(T + "nota")).pagina("ritrovato");
	}

	private static void tasto(ServerPlayer p, String action) {
		Trovato t = OGGI.get(DAVANTI.getOrDefault(p.getUUID(), ""));
		if (t == null || CHIAMATE.containsKey(t.id) || SetUps.dove(t.id) == null) {
			return;
		}
		switch (action) {
			case "chiama" -> {
				CHIAMATE.put(t.id, new Chiamata(p.getUUID(), t.x, t.z, p.level().getGameTime() + VENGONO));
				PhoneService.notify(p, Component.translatable(T + "112"), "caserma", Component.translatable(T + "sms.arrivano"));
			}
			case "porta" -> {
				toglie(t);
				Taccuino.salva(p, Taccuino.tasca(p).prende(Ombre.giorno(p)));
				p.sendSystemMessage(Component.translatable(T + "preso").withStyle(net.minecraft.ChatFormatting.GRAY));
				Pagine.chiudi(p);
				p.closeContainer();
			}
			default -> {
				Pagine.chiudi(p);
				p.closeContainer();
			}
		}
	}

	private static void toglie(Trovato t) {
		SetUps.toglie(t.id);
		OGGI.remove(t.id);
	}

	/** Every second: the two of them come, take it, say thank you and go. */
	static void tick(ServerLevel city) {
		long now = city.getGameTime();
		CHIAMATE.entrySet().removeIf(e -> {
			Chiamata c = e.getValue();
			if (now < c.arrivano) {
				return false;
			}
			if (now > c.arrivano + RESTANO) {
				return true;
			}
			List<int[]> at = Largo.di(c.x, c.z, 2, 7, Largo.mondo(city));
			boolean there = false;
			for (int k = 0; k < at.size(); k++) {
				int[] w = at.get(k);
				there |= Custodi.tiene(city, "involucro/" + k, 40_000, r -> r.profession() == it.trapanimafia.residents.model.Profession.POLIZIOTTO, w[0], w[1], w[2], w[3], null, null, null, k == 0 ? Gesto.CHIACCHIERA : null) != null;
			}
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(c.chi);
			if (!c.presa && (there || now > c.arrivano + 200)) {
				c.presa = true;
				Trovato t = OGGI.get(e.getKey());
				if (t != null) {
					toglie(t);
				}
				if (p != null) {
					grazie(p, 2);
				}
			}
			return false;
		});
	}

	private static void grazie(ServerPlayer p, int how) {
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, how));
		PhoneService.notify(p, Component.translatable(T + "112"), "caserma", Component.translatable(T + "sms.grazie." + p.getRandom().nextInt(3)));
	}

	// ------------------------------------------------------------------ taking it to them

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Taccuino.tasca(p).quanti() > 0 && r.profession().lawEnforcement()) {
			out.add(new DialogueOptions.Option("ombre_consegna", Component.translatable(T + "consegna"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Tasca t = Taccuino.tasca(p);
		if (!id.equals("ombre_consegna") || t.quanti() <= 0) {
			return null;
		}
		boolean late = t.troppi() || Ombre.giorno(p) > t.da() + 1;
		Taccuino.salva(p, Tasca.VUOTA);
		npc.gesture(Gesto.PORGE);
		if (!late) {
			grazie(p, 3);
		}
		return DialogueOptions.Reply.of(Spoken.key(T + (late ? "consegnato_tardi" : "consegnato")));
	}
}
