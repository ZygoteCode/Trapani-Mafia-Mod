package it.trapanimafia.quotidiano.tempo;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Allerte.Livello;
import it.trapanimafia.core.provincia.Allerte.Motivo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potions;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who is old and alone on the days of great heat (phase 32 [AD-5]): the neighbours of the quarter tell each other who has not been seen, and somebody goes and knocks. One brings some water, or a fan, or only one's own face. Once in a
 * while nobody answers: then one does not go away, one calls, and it turns out they were at a neighbour's where it is cooler. Nobody is ever hurt by it. Server thread, but for what is pure.
 */
final class Soli implements DialogueOptions.Provider {
	private static final class Visita {
		final UUID chi;
		final int x, z;
		int davanti;
		boolean aperto, muto, chiamato;

		Visita(UUID chi, int x, int z) {
			this.chi = chi;
			this.x = x;
			this.z = z;
		}
	}

	private static final String T = "trapani_mafia.soli.", KEY = "soli/";
	/** How old, how far from the player, how many in a day. */
	static final int ETA = 76, QUANTI = 2;
	private static final int LONTANO = 260;
	private static final Oggi AVVISATO = new Oggi("caldo_soli"), VISTO = new Oggi("caldo_visto");
	private static final Map<UUID, List<Visita>> VISITE = new HashMap<>();

	private Soli() {
	}

	static void clear() {
		VISITE.clear();
	}

	static void register() {
		DialogueOptions.register(new Soli());
	}

	/** Whether it is a day on which one knocks. Pure. */
	static boolean giorno(long day) {
		Allerte.Allerta a = Allerte.di(day);
		return a.motivo() == Motivo.CALDO && a.almeno(Livello.GIALLA);
	}

	/** Whether nobody comes to the door at first: once in five. Pure. */
	static boolean silenzio(UUID who, long day) {
		return Math.floorMod(CityHash.mix(who.getLeastSignificantBits() * 7 + day * 131), 5L) == 0;
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		if (!giorno(day) || hour < 10 || hour >= 19 || ResidentsFeature.census() == null) {
			if (!VISITE.isEmpty()) {
				VISITE.values().forEach(all -> all.forEach(v -> Custodi.lascia(KEY + v.chi)));
				VISITE.clear();
			}
			return;
		}
		for (ServerPlayer p : city.players()) {
			List<Visita> mine = VISITE.get(p.getUUID());
			if (mine == null) {
				VISITE.put(p.getUUID(), mine = cerca(p, day));
				if (!mine.isEmpty() && AVVISATO.getOrDefault(p.getUUID(), -1L) != day) {
					AVVISATO.put(p.getUUID(), day);
					Resident first = ResidentsFeature.resident(mine.getFirst().chi);
					PhoneService.notify(p, Component.translatable(T + "mittente"), "vicini", Component.translatable(T + "sms", first.identity().firstName(), first.home().street().isEmpty() ? "—" : first.home().street()));
					Pagine.portami(p, Component.translatable(T + "casa", first.identity().firstName()), mine.getFirst().x, mine.getFirst().z);
				}
			}
			for (Visita v : List.copyOf(mine)) {
				bussa(city, p, v, day);
			}
		}
	}

	/** Those who live alone about a player and are old. */
	private static List<Visita> cerca(ServerPlayer p, long day) {
		Map<Integer, Integer> people = new HashMap<>();
		var all = ResidentsFeature.census().residents();
		for (Resident r : all) {
			if (r.alive) {
				people.merge(r.home().household(), 1, Integer::sum);
			}
		}
		Set<Long> doors = new HashSet<>();
		return new java.util.ArrayList<>(all.stream().filter(r -> r.alive && r.identity().age() >= ETA && r.faction.isEmpty() && people.getOrDefault(r.home().household(), 0) == 1 && VISTO.getOrDefault(p.getUUID() + "/" + r.id(), -1L) != day
				&& Math.hypot(r.home().doorX() - p.getX(), r.home().doorZ() - p.getZ()) < LONTANO).sorted(java.util.Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day)))
				.filter(r -> doors.add((long) r.home().doorX() << 32 | r.home().doorZ() & 0xFFFFFFFFL)).limit(QUANTI).map(r -> new Visita(r.id(), r.home().doorX(), r.home().doorZ())).toList());
	}

	/** Before the door for a moment: one knocks. */
	private static void bussa(ServerLevel city, ServerPlayer p, Visita v, long day) {
		boolean near = Math.hypot(p.getX() - v.x - 0.5, p.getZ() - v.z - 0.5) < 4.2;
		if (!v.aperto) {
			v.davanti = near ? v.davanti + 1 : 0;
			if (v.davanti == 2 || v.muto && v.davanti % 8 == 6) {
				Vita.suona(p, QuotidianoSuoni.BUSSA, 0.9f, 1);
				Vita.sotto(p, ChatFormatting.WHITE, "soli.bussi");
			}
			if (v.davanti == 5 && !v.muto && silenzio(v.chi, day)) {
				v.muto = true;
				Resident r = ResidentsFeature.resident(v.chi);
				Vita.scrive(p, ChatFormatting.GOLD, "soli.silenzio", r == null ? "" : r.identity().firstName());
				chiede(p, v);
			}
			v.aperto = v.davanti >= 5 && !v.muto || v.chiamato;
			return;
		}
		Resident r = ResidentsFeature.resident(v.chi);
		CityRepository.Loaded l = CityRepository.at(v.x, v.z);
		int[] out = l == null || r == null ? null : CityTerrain.doorSide(l.data(), l.index(), v.x, v.z);
		if (out != null && Math.hypot(p.getX() - v.x, p.getZ() - v.z) < 24) {
			boolean first = Custodi.chi(KEY + v.chi) == null;
			CittadinoEntity e = Custodi.tieni(city, KEY + v.chi, r, out[0], CityTerrain.standY(out[0], out[1]), out[1], it.trapanimafia.armi.Largo.verso(out[0] - v.x, out[1] - v.z), null, null, Accessorio.VENTAGLIO, Gesto.SVENTOLA);
			if (e != null && first) {
				e.face(p, 100);
				Vita.dice(e, v.chiamato ? "soli.dice.vicina" : "soli.dice.apre." + Math.floorMod(v.chi.getMostSignificantBits(), 3L));
			}
		}
	}

	/** Nobody answers: one rings at the neighbour's, or calls; one does not go away. */
	private static void chiede(ServerPlayer p, Visita v) {
		it.trapanimafia.core.Scelte.chiedi(p, Component.translatable(T + "porta"), Component.translatable(T + "porta.testo"), List.of(new it.trapanimafia.core.Scelte.Opzione(Component.translatable(T + "porta.vicina"), q -> risponde(q, v, "vicina")),
				new it.trapanimafia.core.Scelte.Opzione(Component.translatable(T + "porta.112"), q -> risponde(q, v, "112"))));
	}

	private static void risponde(ServerPlayer p, Visita v, String how) {
		Vita.scrive(p, ChatFormatting.AQUA, "soli.porta." + how + ".dopo");
		it.trapanimafia.core.TrapaniScheduler.later(how.equals("112") ? 160 : 90, server -> v.chiamato = true);
	}

	// ------------------------------------------------------------------ at the door

	private static Item ventilatore() {
		return BuiltInRegistries.ITEM.getValue(TrapaniIds.id("ventilatore_piantana"));
	}

	private static boolean acqua(ItemStack s) {
		return s.is(net.minecraft.world.item.Items.POTION) && s.has(DataComponents.POTION_CONTENTS) && s.get(DataComponents.POTION_CONTENTS).is(Potions.WATER) || BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals("tanica_acqua");
	}

	private static Visita qui(ServerPlayer p, Resident r) {
		return VISITE.getOrDefault(p.getUUID(), List.of()).stream().filter(v -> v.chi.equals(r.id()) && v.aperto).findFirst().orElse(null);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (qui(p, r) == null) {
			return;
		}
		if (p.getInventory().contains(Soli::acqua)) {
			out.add(new DialogueOptions.Option("soli/acqua", Component.translatable(T + "opzione.acqua"), 1));
		}
		if (p.getInventory().contains(s -> s.is(ventilatore()))) {
			out.add(new DialogueOptions.Option("soli/ventilatore", Component.translatable(T + "opzione.ventilatore"), 2));
		}
		out.add(new DialogueOptions.Option("soli/come", Component.translatable(T + "opzione.come"), 3));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Visita v = id.startsWith("soli/") ? qui(p, r) : null;
		if (v == null) {
			return null;
		}
		String what = id.substring(5);
		if (what.equals("acqua") || what.equals("ventilatore")) {
			int gone = p.getInventory().clearOrCountMatchingItems(what.equals("acqua") ? Soli::acqua : s -> s.is(ventilatore()), false, 1, p.inventoryMenu.getCraftSlots());
			if (gone == 0) {
				return null;
			}
		}
		VISTO.put(p.getUUID() + "/" + r.id(), Vita.giorno(p));
		VISITE.get(p.getUUID()).remove(v);
		Vita.affetto(p, r, what.equals("ventilatore") ? 14 : what.equals("acqua") ? 7 : 4);
		it.trapanimafia.factions.FactionsFeature.setProfile(p, it.trapanimafia.factions.FactionsFeature.profile(p).withReputation(it.trapanimafia.factions.Profile.CITY, 1));
		it.trapanimafia.core.TrapaniScheduler.later(140, server -> Custodi.lascia(KEY + r.id()));
		return DialogueOptions.Reply.of(Spoken.key(T + "grazie." + what + "." + Math.floorMod(r.id().getLeastSignificantBits(), 2L)));
	}
}
