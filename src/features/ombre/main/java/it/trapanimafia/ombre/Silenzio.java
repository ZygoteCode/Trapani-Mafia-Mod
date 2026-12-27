package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.chiesa.Parrocchie;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A morning in front of a church (phase 30 [DD-36]): the bell, some people who do not speak, a book on a stand. One may stay a minute, write a line, go. Nobody says what happened, and whoever asks is told that it does not matter. There is
 * nothing to gain in it. Server thread.
 */
final class Silenzio implements DialogueOptions.Provider {
	static final String T = "trapani_mafia.ombre.silenzio.";
	private static final int GENTE = 12, CASA = 4;
	/** As far as this from the middle of the town. */
	private static final double CITTA = 1_600;
	private static final Oggi STATO = new Oggi("ombre_silenzio"), PRETE = new Oggi("ombre_silenzio_prete");
	private static List<Chiesa> chiese, larghe;
	private static List<int[]> posti = List.of();
	private static long giornoPosti = Long.MIN_VALUE;

	static void clear() {
		chiese = null;
		larghe = null;
		posti = List.of();
		giornoPosti = Long.MIN_VALUE;
	}

	static void register() {
		DialogueOptions.register(new Silenzio());
		SetUps.register(Silenzio::cose);
		Custodi.veduta("silenzio", 56, 14);
		TalkOfTheTown.register(day -> !permesso() || !Perdita.silenzio(day) ? null : Perdita.saputo(day) ? "ombre_silenzio" : "ombre_silenzio_dopo");
		Pagine.register("silenzio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaCitta.silenzio(about.isEmpty() ? -1 : about.charAt(0) - '0');
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.length() == 1 && action.charAt(0) >= '0' && action.charAt(0) <= '2') {
					resta(p);
					Pagine.apri(p, "silenzio:" + action);
				}
			}
		});
	}

	static boolean permesso() {
		return Regole.permesso(Cosa.STORIE) && !TrapaniConfig.get().gameplay.schoolMode;
	}

	/** Whoever stands there with them is remembered for it, by those who were there: once. */
	private static void resta(ServerPlayer p) {
		long day = Ombre.giorno(p);
		if (STATO.getOrDefault(p.getUUID(), -1L) == day) {
			return;
		}
		STATO.put(p.getUUID(), day);
		for (int k = 0; k < GENTE; k++) {
			UUID who = Custodi.chi("silenzio/" + k);
			Resident r = who == null ? null : ResidentsFeature.resident(who);
			if (r != null) {
				r.relation(p.getUUID()).changeTrust(3);
			}
		}
		ResidentsFeature.markDirty();
	}

	/** The parishes of the town, in the order of the map. */
	static List<Chiesa> parrocchie() {
		CityRepository.Loaded city = CityRepository.get();
		if (chiese == null && city != null) {
			List<Chiesa> out = new ArrayList<>();
			for (var p : city.data().pois()) {
				if (p.kind() == PoiKind.PLACE_OF_WORSHIP && Math.hypot(p.blockX() - 600, p.blockZ()) < CITTA) {
					Chiesa c = Parrocchie.di(city, p);
					if (c.comunita() == Comunita.PARROCCHIA) {
						out.add(c);
					}
				}
			}
			chiese = List.copyOf(out);
		}
		return chiese == null ? List.of() : chiese;
	}

	/** Those with room for some people to stand before the door. */
	static List<Chiesa> larghe() {
		if (larghe == null && !parrocchie().isEmpty()) {
			larghe = parrocchie().stream().filter(c -> it.trapanimafia.armi.Largo.di(c.sagrato()[0], c.sagrato()[1], GENTE, 9, (x, y, z) -> true).size() >= GENTE).toList();
		}
		return larghe == null ? List.of() : larghe;
	}

	/** Where it is, on the morning of the goodbye; null on the others. */
	static Chiesa dove(long day) {
		List<Chiesa> all = Perdita.saluto(day) ? larghe() : List.of();
		return all.isEmpty() ? null : all.get(Perdita.chiesa(day - 1, all.size()));
	}

	/** Two wreaths and a stand with a book. */
	static List<SetUps.SetUp> cose(long day) {
		Chiesa c = permesso() ? dove(day) : null;
		if (c == null) {
			return List.of();
		}
		double[] at = {c.sagrato()[0] + 0.5, c.sagrato()[1] + 0.5};
		return List.of(FestaPaese.vicino("silenzio/corona/0", "corona_fiori", at, 3, 24, 8.5, 12), FestaPaese.vicino("silenzio/corona/1", "corona_fiori", at, 4, 24, 8.5, 12), FestaPaese.vicino("silenzio/registro", "leggio_ricordo", at, 2, 24, 8.5, 12));
	}

	/** Where they stand, always the same for a morning: found the first time that somebody sees them. */
	private static List<int[]> posti(ServerLevel city, int[] s, long day) {
		if (giornoPosti != day || posti.size() < GENTE) {
			giornoPosti = day;
			posti = it.trapanimafia.armi.Largo.di(s[0], s[1], GENTE, 14, it.trapanimafia.armi.Largo.mondo(city));
		}
		return posti;
	}

	/** Every second. */
	static void gente(ServerLevel city, long day, double hour) {
		Chiesa c = permesso() && hour >= Perdita.DALLE - 0.5 && hour < Perdita.ALLE + 0.25 ? dove(day) : null;
		if (c == null || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - c.sagrato()[0], p.getZ() - c.sagrato()[1]) < 64)) {
			return;
		}
		int[] s = c.sagrato();
		if (hour < Perdita.DALLE + 0.5 && city.getGameTime() % 80 < 20) {
			city.playSound(null, c.x(), CityTerrain.standY(c.x(), c.z()) + 12, c.z(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.2f, 0.5f);
		}
		List<int[]> places = posti(city, s, day);
		for (int k = 0; k < places.size(); k++) {
			int[] at = places.get(k);
			boolean home = k < CASA, young = k >= GENTE - 4;
			Custodi.tiene(city, "silenzio/" + k, 60_000, r -> Custodi.ADULTI.test(r) && (!young || r.identity().age() <= 36), at[0], at[1], at[2], c.verso() + 2 & 3, home ? Abito.ABITO_SCURO : null, null, null, k % 3 == 1 ? Gesto.BRACCIA_CONSERTE : null);
		}
		if (hour < Perdita.DALLE + 0.3) {
			return;
		}
		CittadinoEntity priest = Custodi.tiene(city, "silenzio/parroco", 60_000, r -> r.profession() == Profession.PRETE, s[0], CityTerrain.standY(s[0], s[1]), s[1], c.verso(), null, null, null, null);
		if (priest != null && hour >= Perdita.DALLE + 0.6 && PRETE.getOrDefault("parla", -1L) != day) { // two sentences, and no more
			PRETE.put("parla", day);
			Spoken.key(T + "parroco").aloud(priest, 200);
			for (ServerPlayer p : city.players()) {
				if (p.distanceTo(priest) < 26) {
					p.sendSystemMessage(Component.translatable(T + "parroco").withStyle(ChatFormatting.GRAY));
				}
			}
		}
	}

	private static boolean qui(Resident r) {
		String key = Custodi.chiave(r.id());
		return key != null && key.startsWith("silenzio/");
	}

	/** Nothing else is spoken of, there. */
	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return qui(r);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (qui(r)) {
			out.add(new DialogueOptions.Option("silenzio_resta", Component.translatable(T + "opzione.resta"), 0));
			out.add(new DialogueOptions.Option("silenzio_cosa", Component.translatable(T + "opzione.cosa"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("silenzio_") || !qui(r)) {
			return null;
		}
		if (id.equals("silenzio_cosa")) {
			return DialogueOptions.Reply.of(Spoken.key(T + "cosa." + Math.floorMod(r.id().hashCode(), 3)));
		}
		it.trapanimafia.core.TrapaniScheduler.later(10, server -> Pagine.mostra(p, "silenzio:"));
		return new DialogueOptions.Reply(Spoken.key(T + "cenno"), true);
	}
}
