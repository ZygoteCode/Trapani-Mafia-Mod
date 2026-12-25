package it.trapanimafia.events.vita;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.NomiBloccati;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The groups of the phone (leftover of the fourth phase): the family, where the mother asks who brings the bread; the building, for who has a home in the town; and those the players make among
 * themselves. The first two write by themselves, a little conversation at a time ({@link Copione}), and wait for an answer.
 */
final class Gruppi implements Pagine.Libro {
	private static final String K = "trapani_mafia.gruppi.";
	static final String FAMIGLIA = "famiglia", CONDOMINIO = "condominio";
	/** How many lines of a group are kept, how many are shown, how many groups a player is in at the most and how many people are in one. */
	static final int RIGHE = 30, MOSTRA = 16, GRUPPI = 8, PERSONE = 12;

	/** A line: who wrote it (the words of a key when it begins with the name of the mod), what, when. */
	record Riga(String chi, String testo, long giorno, int ora) {
		static final Codec<Riga> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("chi").forGetter(Riga::chi), Codec.STRING.fieldOf("testo").forGetter(Riga::testo),
				Codec.LONG.fieldOf("giorno").forGetter(Riga::giorno), Codec.INT.fieldOf("ora").forGetter(Riga::ora)).apply(i, Riga::new));
	}

	/** A group that writes by itself, as a player has it: the lines, how many are still to be read, the conversation under way and how far it is, the last ones, the day of the last one. */
	record Chat(List<Riga> righe, int nuove, String copione, int passo, List<String> fatti, long giorno) {
		static final Chat VUOTA = new Chat(List.of(), 0, "", 0, List.of(), Long.MIN_VALUE);
		static final Codec<Chat> CODEC = RecordCodecBuilder.create(i -> i.group(Riga.CODEC.listOf().fieldOf("righe").forGetter(Chat::righe), Codec.INT.optionalFieldOf("nuove", 0).forGetter(Chat::nuove),
				Codec.STRING.optionalFieldOf("copione", "").forGetter(Chat::copione), Codec.INT.optionalFieldOf("passo", 0).forGetter(Chat::passo),
				Codec.STRING.listOf().optionalFieldOf("fatti", List.of()).forGetter(Chat::fatti), Codec.LONG.optionalFieldOf("giorno", Long.MIN_VALUE).forGetter(Chat::giorno)).apply(i, Chat::new));

		Chat scrive(Riga r, boolean read) {
			List<Riga> all = new ArrayList<>(righe);
			all.add(r);
			while (all.size() > RIGHE) {
				all.removeFirst();
			}
			return new Chat(List.copyOf(all), read ? nuove : nuove + 1, copione, passo, fatti, giorno);
		}

		Chat passo(int now) {
			return new Chat(righe, nuove, copione, now, fatti, giorno);
		}

		Chat letta() {
			return new Chat(righe, 0, copione, passo, fatti, giorno);
		}

		/** A new conversation begins: the last eight are not taken up again. */
		Chat comincia(String name, long day) {
			List<String> done = new ArrayList<>(fatti);
			done.add(name);
			while (done.size() > 8) {
				done.removeFirst();
			}
			return new Chat(righe, nuove, name, 0, List.copyOf(done), day);
		}

		Chat finita() {
			return new Chat(righe, nuove, "", 0, fatti, giorno);
		}
	}

	/** Somebody in a group of players. */
	record Membro(String id, String nome) {
		static final Codec<Membro> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("id").forGetter(Membro::id), Codec.STRING.fieldOf("nome").forGetter(Membro::nome)).apply(i, Membro::new));
	}

	/** A group of players: its lines are kept once for all, with the number of the last one. */
	record Gruppo(long id, String nome, List<Membro> membri, List<Riga> righe, long ultima) {
		static final Codec<Gruppo> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("id").forGetter(Gruppo::id), Codec.STRING.fieldOf("nome").forGetter(Gruppo::nome),
				Membro.CODEC.listOf().fieldOf("membri").forGetter(Gruppo::membri), Riga.CODEC.listOf().fieldOf("righe").forGetter(Gruppo::righe), Codec.LONG.fieldOf("ultima").forGetter(Gruppo::ultima)).apply(i, Gruppo::new));

		boolean ha(UUID who) {
			return membri.stream().anyMatch(m -> m.id().equals(who.toString()));
		}

		Gruppo scrive(Riga r) {
			List<Riga> all = new ArrayList<>(righe);
			all.add(r);
			while (all.size() > RIGHE) {
				all.removeFirst();
			}
			return new Gruppo(id, nome, membri, List.copyOf(all), ultima + 1);
		}

		Gruppo con(List<Membro> now) {
			return new Gruppo(id, nome, List.copyOf(now), righe, ultima);
		}
	}

	/** What is saved with the player; apart, because it can be registered only inside the game. */
	private static final class Salvati {
		static final AttachmentType<Map<String, Chat>> CHAT = AttachmentRegistry.create(TrapaniIds.id("gruppi_chat"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Chat.CODEC)).copyOnDeath());
		/** How far a player has read the groups of players: the number of the group and of the line. */
		static final AttachmentType<Map<String, Long>> LETTI = AttachmentRegistry.create(TrapaniIds.id("gruppi_letti"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)).copyOnDeath());
	}

	private static DelMondo<List<Gruppo>> gruppi;
	/** When the next line of a conversation comes, by player and group. */
	private static final Map<String, Long> PROSSIMA = new HashMap<>();
	private static final Map<UUID, Integer> NUMERI = new HashMap<>();

	static void register() {
		gruppi = new DelMondo<>("gruppi_giocatori", Gruppo.CODEC.listOf(), List.of());
		Pagine.app("gruppi", new Gruppi());
		TrapaniMafiaMod.LOGGER.debug("Gruppi salvati in {} e {}", Salvati.CHAT.identifier(), Salvati.LETTI.identifier());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PROSSIMA.clear();
			NUMERI.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 17 && ResidentsFeature.census() != null) {
				server.getPlayerList().getPlayers().forEach(Gruppi::tick);
			}
		});
	}

	// ------------------------------------------------------------------ those that write by themselves

	/** Who a letter of a conversation is for a player: the mother, the father, a brother or a sister (or the cousin who is always there); the neighbours of the home. Null when there is no such group. */
	private static Map<Character, String> voci(ServerPlayer p, String group) {
		Map<Character, String> out = new HashMap<>();
		if (group.equals(FAMIGLIA)) {
			List<UUID> family = FactionsFeature.profile(p).family();
			Resident mother = family.isEmpty() ? null : ResidentsFeature.resident(family.getFirst());
			if (mother == null || !mother.alive || FactionsFeature.profile(p).has(it.trapanimafia.justice.Programma.FOLLOWS)) {
				return null;
			}
			Resident father = mother.family().spouse() == null ? null : ResidentsFeature.resident(mother.family().spouse());
			out.put('M', "trapani_mafia.gruppi.mamma");
			out.put('P', father == null || !father.alive ? "trapani_mafia.gruppi.zio" : "trapani_mafia.gruppi.papa");
			String other = "trapani_mafia.gruppi.cugina";
			for (UUID id : mother.family().children()) {
				Resident r = ResidentsFeature.resident(id);
				if (r != null && r.alive && r.identity().age() >= 14) {
					other = r.identity().firstName();
					break;
				}
			}
			out.put('F', other);
			return out;
		}
		int[] door = RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
		Census c = ResidentsFeature.census();
		if (door == null || c == null) {
			return null;
		}
		List<Resident> near = c.residents().stream().filter(r -> r.alive && r.identity().age() >= 25 && Math.hypot(r.home().doorX() - door[0], r.home().doorZ() - door[1]) < 90)
				.sorted(Comparator.comparingDouble((Resident r) -> Math.hypot(r.home().doorX() - door[0], r.home().doorZ() - door[1])).thenComparing(Resident::id)).toList();
		List<Integer> homes = new ArrayList<>();
		for (Resident r : near) {
			if (homes.size() < 3 && !homes.contains(r.home().household())) {
				homes.add(r.home().household());
				out.put((char) ('0' + homes.size()), r.identity().firstName());
			}
		}
		return homes.size() < 3 ? null : out;
	}

	private static Map<String, Chat> chat(ServerPlayer p) {
		return p.getAttachedOrElse(Salvati.CHAT, Map.of());
	}

	private static void salva(ServerPlayer p, String group, Chat c) {
		Map<String, Chat> all = new HashMap<>(chat(p));
		all.put(group, c);
		p.setAttached(Salvati.CHAT, Map.copyOf(all));
	}

	private static void tick(ServerPlayer p) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock), now = p.level().getGameTime();
		double hour = CityCalendar.hour(clock);
		for (String group : List.of(FAMIGLIA, CONDOMINIO)) {
			Chat c = chat(p).getOrDefault(group, Chat.VUOTA);
			Copione playing = Copione.di(group, c.copione());
			if (playing != null && c.passo() < playing.voci().length()) {
				if (now >= PROSSIMA.getOrDefault(p.getUUID() + group, 0L)) {
					riga(p, group, c, playing, now, day, (int) hour);
				}
			} else if (c.giorno() < day - (group.equals(FAMIGLIA) ? 0 : 1) && Math.floorMod(now / 20, 15L) == 0) {
				Copione next = scelto(group, p.getUUID(), day, hour, c.fatti());
				if (next != null && voci(p, group) != null) {
					salva(p, group, c.comincia(next.nome(), day));
				}
			}
		}
		numero(p);
	}

	/** The conversation of a day for a player, when its hour has come: none of the last ones. Pure. */
	static Copione scelto(String group, UUID who, long day, double hour, List<String> done) {
		List<Copione> fit = Copione.di(group, CityCalendar.weekday(day)).stream().filter(c -> !done.contains(c.nome())).toList();
		if (fit.isEmpty() || CityCalendar.quiet(day)) {
			return null;
		}
		// those of that weekday first: the lunch of the Sunday is on Sunday
		List<Copione> own = fit.stream().filter(c -> c.giorno() >= 0).toList();
		List<Copione> from = own.isEmpty() ? fit : own;
		Copione c = from.get((int) Math.floorMod(CityHash.mix(who.getLeastSignificantBits() ^ day * 0x6A09L ^ group.hashCode()), (long) from.size()));
		double when = c.dalle() + Math.floorMod(CityHash.mix(who.getMostSignificantBits() ^ day), 100L) / 100.0 * (c.alle() - c.dalle()) * 0.7;
		return hour >= when && hour < c.alle() ? c : null;
	}

	/** The next line of a conversation. */
	private static void riga(ServerPlayer p, String group, Chat c, Copione playing, long now, long day, int hour) {
		Map<Character, String> who = voci(p, group);
		if (who == null) {
			salva(p, group, c.finita());
			return;
		}
		String name = who.getOrDefault(playing.voci().charAt(c.passo()), "");
		salva(p, group, c.scrive(new Riga(name, playing.chiave(Integer.toString(c.passo())), day, hour), false).passo(c.passo() + 1));
		PROSSIMA.put(p.getUUID() + group, now + 60 + Math.floorMod(CityHash.mix(now), 70L));
		if (c.passo() == 0) {
			avvisa(p, detto(name), nome(p, group));
		}
		Pagine.rinfresca(p, "gruppi");
	}

	private static void avvisa(ServerPlayer p, Component who, Component group) {
		p.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_CHIME, SoundSource.PLAYERS, p.getX(), p.getY(), p.getZ(), 0.4f, 1.9f, p.getRandom().nextLong()));
		p.sendOverlayMessage(Component.translatable(K + "avviso", who, group));
	}

	private static Component detto(String text) {
		return text.startsWith("trapani_mafia.") ? Component.translatable(text) : Component.literal(text);
	}

	private static Component nome(ServerPlayer p, String group) {
		if (group.equals(FAMIGLIA)) {
			return Component.translatable(K + "famiglia", FactionsFeature.profile(p).familyName());
		}
		int[] door = RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
		return Component.translatable(K + "condominio", door == null ? "" : it.trapanimafia.dialogue.Voci.street(door[0], door[1]));
	}

	/** The number on the square of the app: the lines not read yet. */
	private static void numero(ServerPlayer p) {
		int n = 0;
		for (Chat c : chat(p).values()) {
			n += c.nuove();
		}
		for (Gruppo g : gruppi.di(p.level().getServer())) {
			n += g.ha(p.getUUID()) ? nuove(p, g) : 0;
		}
		if (NUMERI.getOrDefault(p.getUUID(), -1) != n && ServerPlayNetworking.canSend(p, Pagine.Numero.TYPE)) {
			NUMERI.put(p.getUUID(), n);
			ServerPlayNetworking.send(p, new Pagine.Numero("gruppi", n));
		}
	}

	private static int nuove(ServerPlayer p, Gruppo g) {
		return (int) Math.clamp(g.ultima() - p.getAttachedOrElse(Salvati.LETTI, Map.of()).getOrDefault(Long.toString(g.id()), 0L), 0, RIGHE);
	}

	// ------------------------------------------------------------------ the pages

	/** One group of the list: its name, how many lines are new, the last one, how to open it. */
	record Voce(Component nome, int nuove, Component ultima, String azione) {
	}

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		MinecraftServer server = p.level().getServer();
		if (about.equals(FAMIGLIA) || about.equals(CONDOMINIO)) {
			Chat c = chat(p).getOrDefault(about, Chat.VUOTA);
			if (c.nuove() > 0) {
				salva(p, about, c.letta());
			}
			Copione playing = Copione.di(about, c.copione());
			return chat(nome(p, about), c.righe(), playing != null && c.passo() == playing.voci().length() ? playing : null, "gruppi/" + about);
		}
		Gruppo g = trova(server, about);
		if (g != null && g.ha(p.getUUID())) {
			Map<String, Long> read = new HashMap<>(p.getAttachedOrElse(Salvati.LETTI, Map.of()));
			if (!read.getOrDefault(about, 0L).equals(g.ultima())) {
				read.put(about, g.ultima());
				p.setAttached(Salvati.LETTI, Map.copyOf(read));
			}
			List<Membro> online = server.getPlayerList().getPlayers().stream().filter(o -> !g.ha(o.getUUID())).limit(6).map(o -> new Membro(o.getUUID().toString(), o.getName().getString())).toList();
			return gruppo(g, online);
		}
		List<Voce> all = new ArrayList<>();
		for (String group : List.of(FAMIGLIA, CONDOMINIO)) {
			if (voci(p, group) != null) {
				Chat c = chat(p).getOrDefault(group, Chat.VUOTA);
				all.add(new Voce(nome(p, group), c.nuove(), c.righe().isEmpty() ? null : riga(c.righe().getLast()), "gruppi:apri/" + group));
			}
		}
		for (Gruppo o : gruppi.di(server)) {
			if (o.ha(p.getUUID())) {
				all.add(new Voce(Component.literal(o.nome()), nuove(p, o), o.righe().isEmpty() ? null : riga(o.righe().getLast()), "gruppi:apri/" + o.id()));
			}
		}
		return lista(all);
	}

	private static Gruppo trova(MinecraftServer server, String id) {
		return gruppi.di(server).stream().filter(g -> Long.toString(g.id()).equals(id)).findFirst().orElse(null);
	}

	private static Component riga(Riga r) {
		return r.chi().isEmpty() ? detto(r.testo()) : Component.translatable(K + "riga", detto(r.chi()), detto(r.testo()));
	}

	/** The groups one is in. Pure. */
	static Pagina lista(List<Voce> all) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo"));
		for (Voce v : all) {
			w.riga().dato(v.nome(), v.nuove() > 0 ? Component.translatable(K + "nuovi", v.nuove()) : Component.translatable(K + "letto"));
			w.piccolo(v.ultima() == null ? Component.translatable(K + "muto") : v.ultima()).tasto(Component.translatable(K + "apri", v.nome()), v.azione());
		}
		return w.riga().piccolo(Component.translatable(K + "nuovo")).tasto(Component.translatable(K + "tasto.nuovo"), "gruppi:nuovo/*").pagina("gruppi");
	}

	/** The lines of a group that writes by itself; and, when it waits for one, what one can answer. Pure. */
	static Pagina chat(Component name, List<Riga> lines, Copione waits, String id) {
		Pagina.Penna w = righe(new Pagina.Penna().titolo(name), lines);
		if (waits != null) {
			w.riga().piccolo(Component.translatable(K + "rispondi"));
			for (int k = 0; k < waits.repliche().length(); k++) {
				w.tasto(Component.translatable(waits.chiave("r" + k)), "gruppi:rispondi/" + waits.gruppo() + "/" + k);
			}
		}
		return w.pagina(id);
	}

	private static Pagina.Penna righe(Pagina.Penna w, List<Riga> lines) {
		if (lines.isEmpty()) {
			w.piccolo(Component.translatable(K + "muto"));
		}
		long day = Long.MIN_VALUE;
		for (Riga r : lines.subList(Math.max(0, lines.size() - MOSTRA), lines.size())) {
			if (r.giorno() != day) {
				day = r.giorno();
				w.riga().piccolo(it.trapanimafia.phone.Agenda.data(day));
			}
			if (r.chi().equals(K + "tu")) {
				w.buono(riga(r));
			} else if (r.chi().isEmpty()) {
				w.piccolo(riga(r));
			} else {
				w.testo(riga(r));
			}
		}
		return w;
	}

	/** A group of players: the lines, who is in it, who can be added, how one leaves. Pure. */
	static Pagina gruppo(Gruppo g, List<Membro> others) {
		Pagina.Penna w = righe(new Pagina.Penna().titolo(Component.literal(g.nome())).piccolo(Component.translatable(K + "membri", String.join(", ", g.membri().stream().map(Membro::nome).toList()))), g.righe());
		w.riga().tasto(Component.translatable(K + "tasto.invia"), "gruppi:scrivi/" + g.id() + "/*");
		if (g.membri().size() < PERSONE) {
			for (Membro m : others) {
				w.tasto(Component.translatable(K + "tasto.aggiungi", m.nome()), "gruppi:aggiungi/" + g.id() + "/" + m.id());
			}
		}
		return w.tasto(Component.translatable(K + "tasto.esci"), "gruppi:esci/" + g.id()).pagina("gruppi/" + g.id());
	}

	// ------------------------------------------------------------------ what one touches

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		String[] w = action.split("/", 3);
		MinecraftServer server = p.level().getServer();
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		int hour = (int) CityCalendar.hour(clock);
		switch (w[0]) {
			case "indietro" -> Pagine.apri(p, "gruppi:");
			case "apri" -> Pagine.apri(p, "gruppi:" + (w.length > 1 ? w[1] : ""));
			case "rispondi" -> rispondi(p, w.length > 1 ? w[1] : "", w.length > 2 && w[2].length() == 1 ? w[2].charAt(0) - '0' : -1, day, hour);
			case "nuovo" -> {
				String name = w.length < 2 ? "" : PhoneService.clean(action.substring(6));
				name = name.length() > 24 ? name.substring(0, 24).trim() : name;
				if (name.isEmpty() || NomiBloccati.contains(name)) {
					return;
				}
				List<Gruppo> all = new ArrayList<>(gruppi.di(server));
				if (all.stream().filter(g -> g.ha(p.getUUID())).count() >= GRUPPI) {
					p.sendOverlayMessage(Component.translatable(K + "troppi"));
					return;
				}
				long id = 1 + all.stream().mapToLong(Gruppo::id).max().orElse(0);
				all.add(new Gruppo(id, name, List.of(new Membro(p.getUUID().toString(), p.getName().getString())), List.of(), 0));
				gruppi.salva(server, List.copyOf(all));
				Pagine.apri(p, "gruppi:" + id);
			}
			case "scrivi" -> {
				Gruppo g = w.length < 3 ? null : trova(server, w[1]);
				String text = w.length < 3 ? "" : PhoneService.clean(w[2]);
				if (g == null || !g.ha(p.getUUID()) || text.isEmpty() || !PhoneService.puo(p) || NomiBloccati.contains(text)) {
					return;
				}
				PhoneService.scritto(p);
				TrapaniMafiaMod.LOGGER.info("[SMS] {} -> «{}»: {}", p.getName().getString(), g.nome(), text);
				scrive(server, g, new Riga(p.getName().getString(), text, day, hour), p);
			}
			case "aggiungi" -> {
				Gruppo g = w.length < 3 ? null : trova(server, w[1]);
				ServerPlayer other = g == null ? null : giocatore(server, w[2]);
				if (other == null || !g.ha(p.getUUID()) || g.ha(other.getUUID()) || g.membri().size() >= PERSONE || gruppi.di(server).stream().filter(o -> o.ha(other.getUUID())).count() >= GRUPPI) {
					return;
				}
				List<Membro> now = new ArrayList<>(g.membri());
				now.add(new Membro(other.getUUID().toString(), other.getName().getString()));
				cambia(server, g, g.con(now));
				scrive(server, trova(server, w[1]), new Riga("", PhoneService.inLanguageOf(p, Component.translatable(K + "entrato", other.getName().getString())), day, hour), p);
			}
			case "esci" -> {
				Gruppo g = w.length < 2 ? null : trova(server, w[1]);
				if (g == null || !g.ha(p.getUUID())) {
					return;
				}
				List<Membro> now = new ArrayList<>(g.membri());
				now.removeIf(m -> m.id().equals(p.getUUID().toString()));
				cambia(server, g, now.isEmpty() ? null : g.con(now));
				if (!now.isEmpty()) {
					scrive(server, trova(server, w[1]), new Riga("", PhoneService.inLanguageOf(p, Component.translatable(K + "uscito", p.getName().getString())), day, hour), p);
				}
				Pagine.apri(p, "gruppi:");
			}
			default -> {
			}
		}
	}

	private static ServerPlayer giocatore(MinecraftServer server, String id) {
		try {
			return server.getPlayerList().getPlayer(UUID.fromString(id));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static void cambia(MinecraftServer server, Gruppo old, Gruppo now) {
		List<Gruppo> all = new ArrayList<>(gruppi.di(server));
		int at = all.indexOf(old);
		if (at >= 0) {
			if (now == null) {
				all.remove(at);
			} else {
				all.set(at, now);
			}
			gruppi.salva(server, List.copyOf(all));
		}
	}

	/** A line in a group of players: whoever is playing hears of it, the others find it when they come back. */
	private static void scrive(MinecraftServer server, Gruppo g, Riga r, ServerPlayer from) {
		cambia(server, g, g.scrive(r));
		for (Membro m : g.membri()) {
			ServerPlayer o = giocatore(server, m.id());
			if (o != null) {
				if (o != from) {
					avvisa(o, r.chi().isEmpty() ? from.getName() : Component.literal(r.chi()), Component.literal(g.nome()));
				}
				Pagine.rinfresca(o, "gruppi");
			}
		}
	}

	/** One answers the family, or the building: somebody replies, and they like one a little more. */
	private static void rispondi(ServerPlayer p, String group, int k, long day, int hour) {
		Chat c = chat(p).getOrDefault(group, Chat.VUOTA);
		Copione playing = Copione.di(group, c.copione());
		Map<Character, String> who = playing == null || k < 0 || k >= playing.repliche().length() || c.passo() < playing.voci().length() ? null : voci(p, group);
		if (who == null) {
			return;
		}
		Chat now = c.scrive(new Riga(K + "tu", playing.chiave("r" + k), day, hour), true).scrive(new Riga(who.getOrDefault(playing.repliche().charAt(k), ""), playing.chiave("e" + k), day, hour), true);
		salva(p, group, now.finita());
		if (group.equals(FAMIGLIA)) {
			for (UUID id : FactionsFeature.profile(p).family()) {
				Resident r = ResidentsFeature.resident(id);
				if (r != null && r.alive) {
					r.relation(p.getUUID()).changeAffinity(1);
				}
			}
			ResidentsFeature.markDirty();
		}
	}
}
