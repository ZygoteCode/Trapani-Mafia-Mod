package it.trapanimafia.silvestro;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.TeleDrepano;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.pompieri.Appartamento;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.interior.Use;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The supper of the last night of the year in somebody's house (phase 31 [CB-15, CB-16]): a message in the morning from who knows one, a flat that is really there with a table laid in it, a chair kept free; one brings something, one listens to
 * the speech with one ear, and at ten everybody gets up to go to the square. Server thread, but for looking for the flat.
 */
final class Cenone implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.silvestro.cenone.", KIND = "cenone";
	/** From when to when the table is laid, and people sit at it. */
	static final double APPARECCHIA = 19.6, DALLE = 20, ALLE = 22.1;

	/** Who has asked one, of which year, where they live and on which floor. */
	record Invito(long anno, String chi, int x, int z, int piano, boolean andato) {
		static final Codec<Invito> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("anno").forGetter(Invito::anno), Codec.STRING.fieldOf("chi").forGetter(Invito::chi), Codec.INT.fieldOf("x").forGetter(Invito::x),
				Codec.INT.fieldOf("z").forGetter(Invito::z), Codec.INT.optionalFieldOf("piano", 1).forGetter(Invito::piano), Codec.BOOL.optionalFieldOf("andato", false).forGetter(Invito::andato)).apply(i, Invito::new));
	}

	/** A table that is laid tonight for one player. */
	private static final class Tavola {
		private CompletableFuture<Appartamento> cercata;
		private Appartamento casa;
		private Apparecchia.Posto posto;
		private final List<UUID> gente = new ArrayList<>();
		private boolean su, dentro, donato, saluti;
		private int battute, discorso;
	}

	private static DelMondo<Map<String, Invito>> inviti;
	private static final Map<UUID, Tavola> TAVOLE = new HashMap<>();
	private static final Map<UUID, CompletableFuture<Invito>> CERCANO = new HashMap<>();

	static void clear() {
		TAVOLE.clear();
		CERCANO.clear();
	}

	static void register() {
		inviti = new DelMondo<>("silvestro_inviti", Codec.unboundedMap(Codec.STRING, Invito.CODEC), Map.of());
		DialogueOptions.register(new Cenone());
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Invito v = di(p, Libretto.giorno(p));
				Resident host = v == null ? null : chi(v);
				return host == null ? null : about.equals("sera") ? sera(host.identity().firstName()) : invito(host.identity().firstName(), via(v.x, v.z), v.piano);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Invito v = di(p, Libretto.giorno(p));
				if (v == null) {
					return;
				}
				if (action.equals("portami")) {
					Pagine.portami(p, Component.translatable(T + "da", nome(v)), v.x, v.z);
				}
				Pagine.chiudi(p);
			}
		});
	}

	private static String via(int x, int z) {
		CityRepository.Loaded l = CityRepository.at(x, z);
		return l == null ? "" : it.trapanimafia.world.guide.Guida.street(l, x, z);
	}

	private static String nome(Invito v) {
		Resident r = chi(v);
		return r == null ? "" : r.identity().firstName();
	}

	private static Resident chi(Invito v) {
		Census all = ResidentsFeature.census();
		Resident r = all == null ? null : all.get(UUID.fromString(v.chi));
		return r == null || !r.alive ? null : r;
	}

	/** The invitation of these days, or null. */
	static Invito di(ServerPlayer p, long day) {
		Invito v = inviti.di(p.level().getServer()).get(p.getUUID().toString());
		return v == null || v.anno != Diario.anno(day) ? null : v;
	}

	private static void salva(ServerPlayer p, Invito v) {
		Map<String, Invito> all = new HashMap<>(inviti.di(p.level().getServer()));
		all.put(p.getUUID().toString(), v);
		inviti.salva(p.level().getServer(), Map.copyOf(all));
	}

	// ------------------------------------------------------------------ who asks one

	/** Who might ask somebody to supper, the best first: those who know them and like them, with a family; then who lives near and has one chair more. Pure but for the census. */
	private static List<Resident> candidati(ServerPlayer p) {
		Census all = ResidentsFeature.census();
		List<Resident> out = new ArrayList<>();
		for (Resident r : all == null ? List.<Resident>of() : all.residents()) {
			int age = r.identity().age();
			if (r.alive && r.faction.isEmpty() && age >= 28 && age <= 76 && r.home().floor() >= 1 && (r.family().spouse() != null || !r.family().children().isEmpty())) {
				out.add(r);
			}
		}
		out.sort(Comparator.comparingDouble(r -> {
			Resident.Relation known = r.relationOrNull(p.getUUID());
			double far = Math.hypot(r.home().doorX() - p.getX(), r.home().doorZ() - p.getZ());
			return (known != null && known.knowsName ? -4_000 - 60 * known.affinity : 0) + far;
		}));
		return out.subList(0, Math.min(16, out.size()));
	}

	private static Appartamento casa(int doorX, int doorZ, long seed) {
		CityRepository.Loaded l = CityRepository.at(doorX, doorZ);
		int[] out = l == null ? null : CityTerrain.doorSide(l.data(), l.index(), doorX, doorZ);
		return out == null ? null : Appartamento.di(l, doorX, doorZ, Integer.signum(out[0] - doorX), Integer.signum(out[1] - doorZ), new SplittableRandom(seed));
	}

	private static long seme(int x, int z) {
		return x * 73_856_093L ^ z * 19_349_663L;
	}

	/** The rooms of a flat where a table for a supper may go, the best first. */
	static List<Appartamento.Stanza> sale(Appartamento a) {
		List<Use> order = List.of(Use.DINING, Use.LIVING, Use.LIVING_KITCHEN, Use.STUDIO, Use.KITCHEN);
		return a.stanze().stream().filter(s -> order.contains(s.uso()) && s.colonne().size() >= 9).sorted(Comparator.comparingInt((Appartamento.Stanza s) -> order.indexOf(s.uso())).thenComparingInt(s -> -s.colonne().size())).toList();
	}

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p, long day, double hour) {
		if (!SanSilvestro.vigilia(day)) {
			CERCANO.remove(p.getUUID());
			return;
		}
		Invito v = di(p, day);
		CompletableFuture<Invito> looking = CERCANO.get(p.getUUID());
		if (v == null && looking == null && hour >= 9.5 && hour < 19) {
			List<int[]> doors = candidati(p).stream().map(r -> new int[] {r.home().doorX(), r.home().doorZ()}).toList();
			List<String> names = candidati(p).stream().map(r -> r.id().toString()).toList();
			CERCANO.put(p.getUUID(), CompletableFuture.supplyAsync(() -> {
				for (int k = 0; k < doors.size(); k++) {
					Appartamento a = casa(doors.get(k)[0], doors.get(k)[1], seme(doors.get(k)[0], doors.get(k)[1]));
					if (a != null && !sale(a).isEmpty()) {
						return new Invito(Diario.anno(day), names.get(k), doors.get(k)[0], doors.get(k)[1], a.piano(), false);
					}
				}
				return null;
			}, Util.backgroundExecutor()).exceptionally(e -> null));
		} else if (v == null && looking != null && looking.isDone() && looking.join() != null) {
			salva(p, v = looking.join());
			PhoneService.notify(p, Component.literal(nome(v)), v.chi, Component.translatable(T + "sms." + (int) Math.floorMod(seme(v.x, v.z), 3L), via(v.x, v.z)));
			Agenda.segna(p, day, 20.5, T + "agenda", nome(v));
			if (p.containerMenu == p.inventoryMenu && !p.isPassenger()) {
				Pagine.mostra(p, KIND + ":");
			}
		}
	}

	// ------------------------------------------------------------------ the evening

	/** Every second. */
	static void sera(ServerLevel city, long day, double hour) {
		if (!SanSilvestro.vigilia(day) || hour < APPARECCHIA || hour >= ALLE + 0.1) {
			if (!TAVOLE.isEmpty()) {
				TAVOLE.clear();
			}
			return;
		}
		for (ServerPlayer p : city.players()) {
			Invito v = di(p, day);
			Resident host = v == null ? null : chi(v);
			if (host == null || Math.hypot(p.getX() - v.x, p.getZ() - v.z) > 70) {
				continue;
			}
			Tavola t = TAVOLE.computeIfAbsent(p.getUUID(), k -> new Tavola());
			if (t.casa == null) {
				if (t.cercata == null) {
					t.cercata = CompletableFuture.supplyAsync(() -> casa(v.x, v.z, seme(v.x, v.z)), Util.backgroundExecutor()).exceptionally(e -> null);
				}
				t.casa = t.cercata.isDone() ? t.cercata.join() : null;
				continue;
			}
			if (t.posto == null) {
				apparecchia(city, p, t);
				continue;
			}
			if (hour >= DALLE) {
				aTavola(city, p, host, t, day, hour);
			}
		}
	}

	private static String chiave(ServerPlayer p, int k) {
		return "cenone/" + p.getUUID().toString().substring(0, 8) + k;
	}

	/** Lays the table in the best room there is, where nothing stands. */
	private static void apparecchia(ServerLevel city, ServerPlayer p, Tavola t) {
		int y = t.casa.suolo();
		for (Appartamento.Stanza room : sale(t.casa)) {
			if (room.colonne().stream().anyMatch(c -> city.getChunkSource().getChunkNow(c[0] >> 4, c[1] >> 4) == null)) {
				return; // not yet
			}
			Apparecchia.Posto at = Apparecchia.cerca(room.colonne(), (x, z) -> room.colonne().stream().anyMatch(c -> c[0] == x && c[1] == z) && city.getBlockState(new BlockPos(x, y, z)).isAir() && city.getBlockState(new BlockPos(x, y + 1, z)).isAir()
					&& !(t.casa.soglia()[0] == x && t.casa.soglia()[1] == z));
			if (at != null) {
				t.posto = at;
				SetUps.add(new SetUps.SetUp(chiave(p, 0), at.x(), at.z(), APPARECCHIA, 24, () -> {
					Pieces all = new Pieces().add("tavola_cenone", at.x(), y, at.z(), at.est() ? 0 : 1);
					at.sedie().forEach(s -> all.add("sedia_moderna", s[0], y, s[1], s[2]));
					return all.blocks();
				}));
				return;
			}
		}
		t.posto = new Apparecchia.Posto(t.casa.soglia()[0], t.casa.soglia()[1], true, List.of()); // no room for it: they stand in the hall with a plate in their hands
	}

	private static void aTavola(ServerLevel city, ServerPlayer p, Resident host, Tavola t, long day, double hour) {
		if (t.gente.isEmpty()) {
			t.gente.add(host.id());
			List<UUID> family = new ArrayList<>();
			if (host.family().spouse() != null) {
				family.add(host.family().spouse());
			}
			family.addAll(host.family().children());
			family.addAll(host.family().parents());
			Census all = ResidentsFeature.census();
			family.stream().distinct().filter(id -> all.get(id) != null && all.get(id).alive).limit(Math.max(2, t.posto.sedie().size() - 2)).forEach(t.gente::add);
		}
		boolean going = hour >= ALLE - 0.08;
		int y = t.casa.suolo();
		for (int k = 0; k < t.gente.size(); k++) {
			Resident r = ResidentsFeature.census().get(t.gente.get(k));
			int[] seat = k < t.posto.sedie().size() - 1 ? t.posto.sedie().get(k) : new int[] {t.casa.soglia()[0], t.casa.soglia()[1], 2};
			if (r == null || going) {
				Custodi.lascia(chiave(p, k + 1));
				continue;
			}
			long beat = city.getGameTime() / 90 + k;
			Custodi.tieni(city, chiave(p, k + 1), r, seat[0], y, seat[1], seat[2], null, null, null, t.discorso > 0 && hour < TeleDrepano.FINE_DISCORSO ? null : beat % 3 == 0 ? Gesto.MANGIA : beat % 3 == 1 ? Gesto.CHIACCHIERA : null);
		}
		boolean in = t.casa.stanza(p.getX(), p.getY() + 0.1, p.getZ()) >= 0;
		if (in && !t.dentro) {
			t.dentro = true;
			salva(p, new Invito(di(p, day).anno(), host.id().toString(), di(p, day).x(), di(p, day).z(), di(p, day).piano(), true));
			CittadinoEntity e = ResidentsFeature.director().entityOf(host.id());
			if (e != null) {
				e.face(p, 80);
				e.gesture(Gesto.ABBRACCIA);
				Mezzanotte.dice(e, "cenone.trasi");
			}
			host.relation(p.getUUID()).changeAffinity(4);
			ResidentsFeature.markDirty();
			Pagine.mostra(p, KIND + ":sera");
		}
		if (!in) {
			if (!t.dentro && !going && city.getGameTime() % 160 < 20 && Math.hypot(p.getX() - di(p, day).x(), p.getZ() - di(p, day).z()) < 16) { // one hears them from the stairs
				p.sendOverlayMessage(Component.translatable(T + "sali", host.identity().firstName(), di(p, day).piano()).withStyle(ChatFormatting.AQUA));
			}
			return;
		}
		if (hour >= TeleDrepano.DISCORSO && hour < TeleDrepano.FINE_DISCORSO && t.discorso < BATTUTE && city.getGameTime() % 80 < 20) { // a line every four seconds, and somebody who comments
			p.sendOverlayMessage(Component.translatable("trapani_mafia.silvestro.discorso." + t.discorso++).withStyle(ChatFormatting.WHITE));
		} else if (hour >= TeleDrepano.FINE_DISCORSO && t.battute < 5 && city.getGameTime() % 140 < 20) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(t.gente.get(t.battute % t.gente.size()));
			if (e != null) {
				Mezzanotte.dice(e, "cenone.battuta." + (t.battute + (int) Math.floorMod(Diario.anno(day), 2L) * 5));
			}
			t.battute++;
		}
		if (going && !t.saluti) {
			t.saluti = true;
			p.sendSystemMessage(Component.translatable(T + "piazza").withStyle(ChatFormatting.GOLD));
		}
	}

	/** How many lines the speech has. */
	static final int BATTUTE = 4;

	// ------------------------------------------------------------------ what one brings

	/** The best thing somebody has with them for a supper: its place in the pockets; -1 for nothing. */
	private static int tasca(ServerPlayer p) {
		int best = -1, most = Integer.MIN_VALUE;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			Identifier id = s.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(s.getItem());
			Dono d = id == null ? null : Dono.di(id.getPath());
			if (d != null && d.stima > most) {
				most = d.stima;
				best = k;
			}
		}
		return best;
	}

	private static Tavola mia(ServerPlayer p, Resident r) {
		Tavola t = TAVOLE.get(p.getUUID());
		return t != null && t.gente.contains(r.id()) && String.valueOf(Custodi.chiave(r.id())).startsWith("cenone/") ? t : null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Tavola t = mia(p, r);
		if (t == null) {
			return;
		}
		int k = t.donato ? -1 : tasca(p);
		if (k >= 0) {
			out.add(new DialogueOptions.Option("cenone/dono", Component.translatable(T + "porto", p.getInventory().getItem(k).getHoverName()), 0));
		}
		out.add(new DialogueOptions.Option("cenone/menu", Component.translatable(T + "menu"), 1));
		out.add(new DialogueOptions.Option("cenone/usanza", Component.translatable(T + "usanza"), 2));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Tavola t = id.startsWith("cenone/") ? mia(p, r) : null;
		if (t == null) {
			return null;
		}
		if (id.equals("cenone/dono")) {
			int k = t.donato ? -1 : tasca(p);
			if (k < 0) {
				return null;
			}
			ItemStack s = p.getInventory().getItem(k);
			Dono d = Dono.di(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath());
			if (d != Dono.BOTTI) { // those they do not even let through the door
				s.shrink(1);
				t.donato = true;
			}
			for (UUID one : t.gente) {
				Resident who = ResidentsFeature.census().get(one);
				if (who != null) {
					who.relation(p.getUUID()).changeAffinity(one.equals(r.id()) ? d.stima : Integer.signum(d.stima));
				}
			}
			ResidentsFeature.markDirty();
			npc.gesture(d.stima > 0 ? Gesto.ABBRACCIA : Gesto.NZU);
			return DialogueOptions.Reply.of(Spoken.key(T + "dono." + d.key()));
		}
		int which = (int) Math.floorMod(r.id().getLeastSignificantBits() + Diario.anno(Libretto.giorno(p)), 3L);
		return DialogueOptions.Reply.of(Spoken.key(T + (id.equals("cenone/menu") ? "menu." : "usanza.") + which));
	}

	// ------------------------------------------------------------------ the sheets

	private static Disegno sala(boolean people) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(80).pieno(0, 0, w, 80, 0xE6C99A).pieno(0, 62, w, 80, 0x9A744A).pieno(0, 60, w, 62, 0x7E5C38);
		d.pieno(14, 8, 46, 34, 0x24262B).pieno(17, 11, 43, 31, 0x5E8FD0).pieno(26, 15, 34, 22, 0xD6A07A).pieno(23, 22, 37, 31, 0x1C2A4A).pieno(28, 34, 32, 38, 0x24262B); // the television, and somebody who speaks
		d.pieno(134, 6, 168, 34, 0x1B2440).pieno(150, 6, 152, 34, 0xF1EADB).pieno(134, 19, 168, 21, 0xF1EADB).cornice(133, 5, 168, 34, 0xF1EADB); // the window
		for (int[] s : new int[][] {{140, 12, 0xFFD257}, {160, 14, 0xE8503A}, {144, 27, 0x5AD08A}, {158, 28, 0x6FB8FF}}) {
			d.linea(s[2], s[0] - 3, s[1], s[0] + 3, s[1]).linea(s[2], s[0], s[1] - 3, s[0], s[1] + 3);
		}
		d.pieno(88, 0, 90, 14, 0x7A6A4A).poligono(0xF4D88A, 80, 20, 84, 13, 94, 13, 98, 20); // the lamp
		int[] cloth = {0x3F78B8, 0xB5302A, 0x4E7A3E, 0x8A5A8A, 0xE07B2C}, hair = {0x2A1C14, 0xE2DED6, 0x5A3320, 0x1E1614, 0x8C5A30};
		for (int k = 0; people && k < 5; k++) {
			int x = 30 + 30 * k, up = k == 4 ? 6 : 0;
			d.pieno(x - 9, 44 + up, x + 9, 60, cloth[k]).pieno(x - 5, 32 + up, x + 5, 44 + up, 0xD6A07A).pieno(x - 6, 29 + up, x + 6, 34 + up, hair[k]).pieno(x - 3, 38 + up, x - 1, 40 + up, 0x24262B).pieno(x + 1, 38 + up, x + 3, 40 + up, 0x24262B);
		}
		d.pieno(10, 56, 170, 60, 0xC2392E).pieno(12, 60, 168, 72, 0xA82E25).pieno(10, 54, 170, 56, 0xD8574A);
		for (int k = 0; k < 6; k++) { // what is on it
			int x = 20 + 28 * k;
			d.pieno(x - 6, 52, x + 6, 54, 0xF6F2E6).pieno(x - 4, 49, x + 4, 52, new int[] {0x6E4C2C, 0xC8582E, 0xF7F2E2, 0xE0903A, 0x8A5A30, 0xE07B2C}[k]);
		}
		return d.pieno(88, 42, 92, 54, 0x2E6A46).pieno(89, 38, 91, 42, 0xD9AE48);
	}

	/** The message as a card: who, where. Pure. */
	static Pagina invito(String host, String street, int floor) {
		return new Pagina.Penna().titolo(Component.translatable(T + "invito.titolo", host)).disegno(sala(false)).testo(Component.translatable(T + "invito", street == null || street.isBlank() ? "—" : street)).dato(Component.translatable(T + "piano"), Component.literal(Integer.toString(floor))).piccolo(Component.translatable(T + "invito.porta"))
				.piccolo(Component.translatable(T + "invito.casa")).tasto(Component.translatable(T + "portami"), KIND + ":portami").tasto(Component.translatable(T + "forse"), KIND + ":forse").pagina("cenone");
	}

	/** On coming in. Pure. */
	static Pagina sera(String host) {
		return new Pagina.Penna().titolo(Component.translatable(T + "sera.titolo")).disegno(sala(true)).testo(Component.translatable(T + "sera", host)).buono(Component.translatable(T + "sera.sedia")).piccolo(Component.translatable(T + "sera.parla")).pagina("cenone");
	}
}
