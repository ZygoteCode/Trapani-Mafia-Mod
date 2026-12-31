package it.trapanimafia.investigation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.capi.Capi;
import it.trapanimafia.personaggi.capi.Capo;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The imaginary fugitive (phase 13 [28-34]; docs/studi/STATO_ANTIMAFIA_E_PROCESSI.md): every other cycle, the boss of the weakest organisation of the game slips the
 * warrant and is gone from the streets; the Gazzetta puts him on an imaginary list of the most wanted. For who serves in the police the hunt is a matter of patience:
 * three people help him (never a doctor, a priest or a teacher), and their neighbours notice what does not add up; with all three known, the farmhouse is
 * found, an invented one in the fields, and the Cacciatori take him there with the helicopter over the countryside: no shot, no triumph. Then the 41-bis: he
 * is gone from the world of the game, and his organisation loses its point of reference; the children of the families get the chance to choose.
 */
final class Latitanza implements DialogueOptions.Provider {
	static final int EVERY = 2 * CityCalendar.CYCLE, ESCAPE_DAY = 22, HELPERS = 3;
	static final long REWARD_CENTS = 50_000;

	/** The register: who is on the run and since when, his helpers and who of them is known, the farmhouse, the bosses under the 41-bis. */
	record Data(String capo, long since, List<String> helpers, List<String> known, List<String> detained, long caught, List<String> cut) {
		Data(String capo, long since, List<String> helpers, List<String> known, List<String> detained, long caught) {
			this(capo, since, helpers, known, detained, caught, List.of());
		}

		static final Data NONE = new Data("", Long.MIN_VALUE, List.of(), List.of(), List.of(), Long.MIN_VALUE);
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.optionalFieldOf("capo", "").forGetter(Data::capo),
				Codec.LONG.optionalFieldOf("since", Long.MIN_VALUE).forGetter(Data::since),
				Codec.STRING.listOf().optionalFieldOf("helpers", List.of()).forGetter(Data::helpers),
				Codec.STRING.listOf().optionalFieldOf("known", List.of()).forGetter(Data::known),
				Codec.STRING.listOf().optionalFieldOf("detained", List.of()).forGetter(Data::detained),
				Codec.LONG.optionalFieldOf("caught", Long.MIN_VALUE).forGetter(Data::caught),
				Codec.STRING.listOf().optionalFieldOf("cut", List.of()).forGetter(Data::cut)
		).apply(i, Data::new));

		boolean onTheRun() {
			return !capo.isEmpty();
		}

		boolean found() {
			return onTheRun() && cut.size() >= helpers.size() && !helpers.isEmpty();
		}

		Data knows(String helper) {
			if (known.contains(helper) || !helpers.contains(helper)) {
				return this;
			}
			List<String> k = new ArrayList<>(known);
			k.add(helper);
			return new Data(capo, since, helpers, List.copyOf(k), detained, caught, cut);
		}

		/** The thread of a helper who is known is cut: what they did for him nobody does any more [MP 16]. */
		Data cuts(String helper) {
			if (cut.contains(helper) || !known.contains(helper)) {
				return this;
			}
			List<String> k = new ArrayList<>(cut);
			k.add(helper);
			return new Data(capo, since, helpers, known, detained, caught, List.copyOf(k));
		}

		Data caughtOn(long day) {
			List<String> d = new ArrayList<>(detained);
			d.add(capo);
			return new Data("", Long.MIN_VALUE, List.of(), List.of(), List.copyOf(d), day);
		}
	}

	private static volatile Data now = Data.NONE;
	private static long escapedDay = Long.MIN_VALUE;

	static void register() {
		DialogueOptions.register(new Latitanza());
		it.trapanimafia.core.TrapaniCommands.contribute((root, context) -> root.then(net.minecraft.commands.Commands.literal("taglia")
				.executes(c -> {
					Data d = data(c.getSource().getServer());
					if (d.onTheRun() && "forze_ordine".equals(FactionsFeature.profile(c.getSource().getPlayerOrException()).role())) {
						schede(c.getSource().getPlayerOrException(), d);
						return 1;
					}
					return taglia(c.getSource().getPlayerOrException(), 0);
				})
				.then(net.minecraft.commands.Commands.argument("scheda", net.minecraft.commands.arguments.IntegerArgument.integer(1, HELPERS))
						.executes(c -> taglia(c.getSource().getPlayerOrException(), net.minecraft.commands.arguments.IntegerArgument.getInteger(c, "scheda"))))));
		Capi.gone = who -> now.capo().equals(who.name()) || now.detained().contains(who.name());
		NewsDesk.addSpecial(day -> day == escapedDay ? "trapani_mafia.news.special.latitante"
				: now.caught() != Long.MIN_VALUE && day == now.caught() ? "trapani_mafia.news.special.catturato"
				: now.caught() != Long.MIN_VALUE && day == now.caught() + 1 ? "trapani_mafia.news.special.41bis" : null);
		Riparo.server(server -> {
			if (server.getTickCount() % 200 == 147) {
				tick(server);
			}
		});
	}

	static Data data(MinecraftServer server) {
		Data d = server.overworld().getAttached(InvestigationFeature.LATITANZA);
		return now = d == null ? Data.NONE : d;
	}

	private static void save(MinecraftServer server, Data d) {
		server.overworld().setAttached(InvestigationFeature.LATITANZA, d);
		now = d;
	}

	/** Whether a resident may be among the helpers: never who looks after the sick, the souls and the children. */
	static boolean mayHelp(Resident r) {
		Profession p = r.profession();
		return r.alive && r.identity().age() >= 25 && p != Profession.MEDICO && p != Profession.PRETE && p != Profession.INSEGNANTE && p != Profession.INFERMIERE
				&& !p.lawEnforcement() && p != Profession.MAGISTRATO;
	}

	/** The boss who runs: of the organisation with the fewest members left, among those still free. */
	static Capo runner(Census census, List<String> detained) {
		Faction weakest = null;
		long least = Long.MAX_VALUE;
		for (Faction f : Faction.values()) {
			if (detained.contains(f.capo().name())) {
				continue;
			}
			long members = census.residents().stream().filter(r -> r.alive && f.id().equals(r.faction)).count();
			if (members < least) {
				least = members;
				weakest = f;
			}
		}
		return weakest == null ? null : weakest.capo();
	}

	/** The boss as the papers name him: the leader of his organisation. */
	/** The ending of the sentences that are written apart for a woman: Donna Concetta. */
	private static String lei(Capo capo) {
		return capo == Capo.CONCETTA ? "_lei" : "";
	}

	static String name(Capo capo) {
		Faction f = of(capo);
		return f == null ? capo.name() : f.leader();
	}

	private static Faction of(Capo capo) {
		for (Faction f : Faction.values()) {
			if (f.capo() == capo) {
				return f;
			}
		}
		return null;
	}

	/** The farmhouse: an invented one in the middle of the largest field of the map, far from the town. */
	static Vec3 farmhouse() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		Area best = null;
		for (Area a : city.data().areas()) {
			if (a.kind() == AreaKind.FARMLAND && (best == null || a.shape().areaSquareMetres() > best.shape().areaSquareMetres())) {
				best = a;
			}
		}
		if (best == null) {
			return null;
		}
		double[] c = best.shape().centroid();
		double x = c[0] / 10, z = c[1] / 10;
		return new Vec3(x, it.trapanimafia.world.CityTerrain.standY(x, z), z);
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = it.trapanimafia.world.TrapaniWorld.level(server);
		Census census = ResidentsFeature.census();
		if (city == null || census == null || !Capi.allowed()) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		Data d = data(server);
		if (!d.onTheRun() && Math.floorMod(day, (long) EVERY) == ESCAPE_DAY && d.since() != day && (d.caught() == Long.MIN_VALUE || day - d.caught() > 7)) {
			Capo runner = runner(census, d.detained());
			if (runner == null) {
				return;
			}
			List<String> helpers = census.residents().stream().filter(Latitanza::mayHelp)
					.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day)))
					.limit(HELPERS).map(r -> r.id().toString()).toList();
			save(server, new Data(runner.name(), day, helpers, List.of(), d.detained(), Long.MIN_VALUE));
			escapedDay = day;
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				if ("forze_ordine".equals(FactionsFeature.profile(p).role())) {
					PhoneService.notify(p, Component.translatable("trapani_mafia.latitanza.squadra"), "catturandi", Component.translatable("trapani_mafia.latitanza.fuga" + lei(runner), Component.literal(name(runner))));
				}
			}
			return;
		}
		// the farmhouse found: who of the police is there takes him, with the Cacciatori
		if (d.found()) {
			Vec3 at = farmhouse();
			if (at == null) {
				return;
			}
			for (ServerPlayer p : city.players()) {
				if ("forze_ordine".equals(FactionsFeature.profile(p).role()) && p.position().distanceTo(at) < 30) {
					capture(server, city, p, d, at, day);
					return;
				}
			}
		}
	}

	private static void capture(MinecraftServer server, ServerLevel city, ServerPlayer p, Data d, Vec3 at, long day) {
		Capo capo = Capo.valueOf(d.capo());
		Faction f = of(capo);
		save(server, d.caughtOn(day));
		it.trapanimafia.dialogue.Voci.nasce("trapani_mafia.voce.latitante", at.x, at.z, day);
		city.playSound(null, at.x, at.y + 30, at.z, SoundEvents.ELYTRA_FLYING, SoundSource.AMBIENT, 3f, 0.5f); // the helicopter over the fields
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, 20));
		EconomyService.earn(p, REWARD_CENTS, false, "trapani_mafia.ledger.case_reward", name(capo));
		// without him the organisation loses its cohesion: two of its people leave it
		Census census = ResidentsFeature.census();
		if (census != null && f != null) {
			int left = 0;
			for (Resident r : census.residents()) {
				if (left < 2 && r.alive && f.id().equals(r.faction) && r.factionRank == 0) {
					r.faction = "";
					left++;
				}
			}
			ResidentsFeature.markDirty();
		}
		for (ServerPlayer other : server.getPlayerList().getPlayers()) {
			other.sendSystemMessage(Component.translatable("trapani_mafia.latitanza.preso" + lei(capo), Component.literal(name(capo)), day - d.since()).withStyle(ChatFormatting.GRAY));
		}
	}

	/** The register as it is now. */
	static Data now() {
		return now;
	}

	/** The street of a helper nobody knows yet, for the catturandi (phase 13 [11]); null when they are all known. */
	static String streetOfUnknownHelper() {
		for (String h : now.helpers()) {
			if (now.known().contains(h)) {
				continue;
			}
			try {
				Resident helper = ResidentsFeature.resident(UUID.fromString(h));
				if (helper != null && helper.home() != null && !helper.home().street().isEmpty()) {
					return helper.home().street();
				}
			} catch (IllegalArgumentException ignored) {
				// not a citizen
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ the neighbours notice

	/** Whether a resident lives near a helper, and so may have seen what does not add up. */
	private static String helperNear(Resident r) {
		for (String h : now.helpers()) {
			if (now.known().contains(h)) {
				continue;
			}
			Resident helper;
			try {
				helper = ResidentsFeature.resident(UUID.fromString(h));
			} catch (IllegalArgumentException e) {
				continue;
			}
			if (helper != null && helper != r && Math.hypot(helper.home().doorX() - r.home().doorX(), helper.home().doorZ() - r.home().doorZ()) < 45) {
				return h;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!now.onTheRun() || !"forze_ordine".equals(FactionsFeature.profile(p).role()) || npc.distanceTo(p) > 8) {
			return;
		}
		out.add(new DialogueOptions.Option("latitante_vicini", Component.translatable("trapani_mafia.latitanza.domanda"), 45));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"latitante_vicini".equals(id) || !now.onTheRun()) {
			return null;
		}
		String helper = helperNear(r);
		Resident.Relation rel = r.relation(p.getUUID());
		if (helper == null || rel.affinity < 10 && rel.trust < 5) {
			rel.changeAffinity(1);
			ResidentsFeature.markDirty();
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "latitante_niente", null).orElse(null));
		}
		MinecraftServer server = p.level().getServer();
		Data d = now.knows(helper);
		save(server, d);
		Resident who = ResidentsFeature.resident(UUID.fromString(helper));
		p.sendSystemMessage(Component.translatable("trapani_mafia.latitanza.indizio", who == null ? "" : who.fullName(), d.known().size(), d.helpers().size())
				.withStyle(ChatFormatting.AQUA));
		schede(p, d);
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "latitante_visto", null).orElse(null));
	}

	/** The cards of the helpers: who is known and what each does for him, with the thread to cut; who is not known yet. */
	private static void schede(ServerPlayer p, Data d) {
		p.sendSystemMessage(Component.translatable("trapani_mafia.latitanza.schede", d.cut().size(), d.helpers().size()).withStyle(ChatFormatting.GOLD));
		for (int k = 0; k < d.helpers().size(); k++) {
			String h = d.helpers().get(k);
			if (!d.known().contains(h)) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.latitanza.scheda_ignota", k + 1).withStyle(ChatFormatting.DARK_GRAY));
				continue;
			}
			Resident who = ResidentsFeature.resident(UUID.fromString(h));
			Component thread = Component.translatable("trapani_mafia.latitanza.filo." + k % 3);
			net.minecraft.network.chat.MutableComponent line = Component.translatable("trapani_mafia.latitanza.scheda", who == null ? "?" : who.fullName(), thread);
			if (d.cut().contains(h)) {
				line = line.withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.STRIKETHROUGH);
			} else {
				int n = k + 1;
				line.append(" ").append(Component.translatable("trapani_mafia.latitanza.taglia").withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true)
						.withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand("/trapani taglia " + n))));
			}
			p.sendSystemMessage(line);
		}
	}

	/** One of the threads is cut: without shopping, without a car, without a telephone nobody stays hidden for long. */
	private static int taglia(ServerPlayer p, int n) {
		MinecraftServer server = p.level().getServer();
		Data d = data(server);
		if (!d.onTheRun() || !"forze_ordine".equals(FactionsFeature.profile(p).role()) || n < 1 || n > d.helpers().size()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.latitanza.niente").withStyle(ChatFormatting.GRAY));
			return 0;
		}
		Data next = d.cuts(d.helpers().get(n - 1));
		if (next == d) {
			schede(p, d);
			return 0;
		}
		save(server, next);
		p.level().playSound(null, p.blockPosition(), SoundEvents.SHEARS_SNIP, SoundSource.PLAYERS, 1f, 0.9f);
		p.sendSystemMessage(Component.translatable("trapani_mafia.latitanza.tagliato." + (n - 1) % 3).withStyle(ChatFormatting.AQUA));
		if (next.found()) {
			Vec3 at = farmhouse();
			p.sendSystemMessage(Component.translatable("trapani_mafia.latitanza.casolare", at == null ? 0 : (int) at.x, at == null ? 0 : (int) at.z).withStyle(ChatFormatting.GOLD));
		} else {
			schede(p, next);
		}
		return 1;
	}
}
