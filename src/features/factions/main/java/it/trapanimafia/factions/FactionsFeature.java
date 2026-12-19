package it.trapanimafia.factions;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Factions feature: the opening choice of role (organisation, honest citizen, law enforcement, entrepreneur,
 * journalist, lawyer), the player profile, organisation membership and inter-organisation relations.
 */
public final class FactionsFeature implements ModInitializer {
	public static final AttachmentType<Profile> PROFILE = AttachmentRegistry.create(TrapaniIds.id("profile"),
			b -> b.persistent(Profile.CODEC).copyOnDeath().syncWith(Profile.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));
	public static final AttachmentType<Map<String, Integer>> RELATIONS = AttachmentRegistry.create(TrapaniIds.id("faction_relations"),
			b -> b.persistent(FactionWorld.RELATIONS_CODEC));
	/** The groups of the province and their networks (see {@link ProvinceWorld}). */
	public static final AttachmentType<ProvinceWorld.State> PROVINCE = AttachmentRegistry.create(TrapaniIds.id("province"),
			b -> b.persistent(ProvinceWorld.State.CODEC));
	/** The province as last saved, for the news (which has no server at hand). */
	private static volatile ProvinceWorld.State provinceNow;

	public static final Set<String> ROLES = Set.of("famiglia", "cittadino", "forze_ordine", "imprenditore", "giornalista", "avvocato");

	/** Server -> client: show the role choice. */
	/** Opens the role choice; {@code schoolMode}: the organisations are not offered (see TrapaniConfig). */
	public record OpenChoice(boolean firstVisit, boolean schoolMode) implements CustomPacketPayload {
		public static final Type<OpenChoice> TYPE = new Type<>(TrapaniIds.id("role_open"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenChoice> CODEC = StreamCodec.of(
				(buf, p) -> {
					buf.writeBoolean(p.firstVisit);
					buf.writeBoolean(p.schoolMode);
				}, buf -> new OpenChoice(buf.readBoolean(), buf.readBoolean()));

		public OpenChoice(boolean firstVisit) {
			this(firstVisit, TrapaniConfig.get().gameplay.schoolMode);
		}

		@Override
		public Type<OpenChoice> type() {
			return TYPE;
		}
	}

	/** Client -> server: the chosen role (and organisation for "famiglia"). */
	public record Pick(String role, String faction) implements CustomPacketPayload {
		public static final Type<Pick> TYPE = new Type<>(TrapaniIds.id("role_pick"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pick> CODEC = StreamCodec.of(
				(buf, p) -> {
					buf.writeUtf(p.role, 32);
					buf.writeUtf(p.faction, 64);
				},
				buf -> new Pick(buf.readUtf(32), buf.readUtf(64)));

		@Override
		public Type<Pick> type() {
			return TYPE;
		}
	}

	/** The photograph of a piece of news from the province: the Carabinieri for an operation, else the boss of the first group that is named; none of them in school mode. */
	static String photograph(String headline) {
		String[] parts = headline.split("\\|");
		if (!parts[0].startsWith(ProvinceWorld.NEWS)) {
			return null;
		}
		if (parts[0].startsWith(ProvinceWorld.NEWS + "operation")) {
			return "operazione";
		}
		for (int i = 1; i < parts.length && !TrapaniConfig.get().gameplay.schoolMode; i++) {
			for (ProvincialGroup g : ProvincialGroup.values()) {
				if (g.nameKey().equals(parts[i])) {
					return it.trapanimafia.personaggi.giornale.Foto.of(g.capo());
				}
			}
		}
		return null;
	}

	@Override
	public void onInitialize() {
		// on a server whose world is Trapani one is born before the door of the parents' house
		it.trapanimafia.world.CityServer.homes(player -> {
			Resident mother = motherOf(player);
			return mother == null ? null : new int[] {mother.home().doorX(), mother.home().doorZ()};
		});
		PayloadTypeRegistry.clientboundPlay().register(OpenChoice.TYPE, OpenChoice.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Pick.TYPE, Pick.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pick.TYPE, (payload, context) -> choose(context.player(), payload.role(), payload.faction()));

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Census census = ResidentsFeature.census();
			if (census != null && FactionWorld.assignMembers(census)) {
				ResidentsFeature.markDirty();
			}
			if (server.overworld().getAttached(RELATIONS) == null) {
				server.overworld().setAttached(RELATIONS, FactionWorld.initialRelations());
			}
			province(server);
		});
		// a day in the province: alliances, networks, once a cycle an operation; the news tell it
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 37) {
				ProvinceWorld.State s = province(server);
				long day = RoutinePlanner.day(server.overworld().getOverworldClockTime());
				if (s.lastDay() != day) {
					setProvince(server, ProvinceWorld.step(s, day, server.overworld().getSeed()));
				}
			}
		});
		it.trapanimafia.phone.NewsDesk.addSpecial(day -> ProvinceWorld.news(provinceNow, day));
		it.trapanimafia.phone.NewsDesk.photographer(FactionsFeature::photograph);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> provinceNow = null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			long clock = server.overworld().getOverworldClockTime();
			if (Math.floorMod(clock, 24000L) == 0 && server.overworld().getAttached(RELATIONS) != null) {
				server.overworld().setAttached(RELATIONS, FactionWorld.drift(server.overworld().getAttached(RELATIONS),
						RoutinePlanner.day(clock), server.overworld().getSeed()));
			}
		});
		TrapaniEvents.CITY_ENTERED.register((player, first) -> {
			if (!profile(player).chosen() && TrapaniConfig.get().gameplay.roleChoiceOnFirstVisit) {
				ServerPlayNetworking.send(player, new OpenChoice(first));
			}
		});
		TrapaniCommands.contribute((root, context) -> {
			root.then(Commands.literal("fazione").executes(FactionsFeature::showProfile));
			root.then(Commands.literal("provincia").executes(FactionsFeature::showProvince)
					.then(Commands.literal("giorno").requires(TrapaniCommands.ADMIN).executes(c -> {
						MinecraftServer server = c.getSource().getServer();
						long day = RoutinePlanner.day(server.overworld().getOverworldClockTime());
						setProvince(server, ProvinceWorld.step(province(server), day, server.overworld().getSeed() + server.getTickCount()));
						return showProvince(c);
					}))
					.then(Commands.literal("operazione").requires(TrapaniCommands.ADMIN).executes(c -> {
						MinecraftServer server = c.getSource().getServer();
						long day = RoutinePlanner.day(server.overworld().getOverworldClockTime());
						setProvince(server, ProvinceWorld.operation(province(server), day));
						return showProvince(c);
					})));
			root.then(Commands.literal("ruolo").executes(c -> {
				ServerPlayer p = c.getSource().getPlayerOrException();
				if (profile(p).chosen()) {
					c.getSource().sendFailure(Component.translatable("trapani_mafia.role.already"));
					return 0;
				}
				ServerPlayNetworking.send(p, new OpenChoice(false));
				return 1;
			}).then(Commands.literal("reset").requires(TrapaniCommands.ADMIN).executes(c -> {
				ServerPlayer p = c.getSource().getPlayerOrException();
				p.setAttached(PROFILE, Profile.NONE);
				c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.role.reset"), true);
				return 1;
			})));
		});
	}

	public static Profile profile(ServerPlayer player) {
		Profile p = player.getAttached(PROFILE);
		return p == null ? Profile.NONE : p;
	}

	public static void setProfile(ServerPlayer player, Profile profile) {
		player.setAttached(PROFILE, profile);
	}

	public static Map<String, Integer> relations(MinecraftServer server) {
		Map<String, Integer> m = server.overworld().getAttached(RELATIONS);
		return m == null ? FactionWorld.initialRelations() : m;
	}

	/** The province of this world (created on first use). */
	public static ProvinceWorld.State province(MinecraftServer server) {
		ProvinceWorld.State s = server.overworld().getAttached(PROVINCE);
		if (s == null) {
			s = ProvinceWorld.initial(server.overworld().getSeed());
			server.overworld().setAttached(PROVINCE, s);
		}
		provinceNow = s;
		return s;
	}

	public static void setProvince(MinecraftServer server, ProvinceWorld.State s) {
		server.overworld().setAttached(PROVINCE, s);
		provinceNow = s;
	}

	/** The groups of the province, their zones, where they stand and how strong they are. */
	private static int showProvince(CommandContext<CommandSourceStack> c) {
		ProvinceWorld.State s = province(c.getSource().getServer());
		CommandSourceStack src = c.getSource();
		src.sendSystemMessage(Component.translatable("trapani_mafia.province.header").withStyle(ChatFormatting.GOLD));
		for (ProvincialGroup g : ProvincialGroup.values()) {
			ProvinceWorld.Stance st = ProvinceWorld.stance(s, g);
			Component where = switch (st.kind()) {
				case "rete" -> Component.translatable("trapani_mafia.province.in_network",
						Component.translatable(ProvincialGroup.Network.byId(st.with()).nameKey()));
				case "alleato" -> Component.translatable("trapani_mafia.province.allied", Component.translatable(Faction.byId(st.with()).shortKey()));
				default -> Component.translatable("trapani_mafia.province.independent");
			};
			int strength = s.strength().getOrDefault(g.id(), 0);
			src.sendSystemMessage(Component.translatable("trapani_mafia.province.line", Component.translatable(g.nameKey())
							.withStyle(st2 -> st2.withColor(g.color() & 0xFFFFFF)), g.leader(), Component.translatable(g.zone().key()), where,
					"■".repeat(Math.max(1, strength / 10)) + " " + strength));
		}
		src.sendSystemMessage(Component.translatable("trapani_mafia.province.footer").withStyle(ChatFormatting.GRAY));
		return 1;
	}

	/** Changes the relation between two organisations (kept within -100..100). */
	public static void changeRelation(MinecraftServer server, Faction a, Faction b, int delta) {
		if (a == null || b == null || a == b) {
			return;
		}
		Map<String, Integer> m = new HashMap<>(relations(server));
		String k = FactionWorld.key(a, b);
		m.put(k, Math.clamp(m.getOrDefault(k, 0) + delta, -100, 100));
		server.overworld().setAttached(RELATIONS, Map.copyOf(m));
	}

	/** Applies the opening choice once (server-validated). */
	static void choose(ServerPlayer player, String role, String factionId) {
		Profile current = profile(player);
		if (current.chosen() || !ROLES.contains(role)) {
			return;
		}
		Faction faction = "famiglia".equals(role) ? Faction.byId(factionId) : null;
		if ("famiglia".equals(role) && (faction == null || TrapaniConfig.get().gameplay.schoolMode)) {
			return;
		}
		Map<String, Integer> rep = new HashMap<>();
		for (Faction f : Faction.values()) {
			rep.put(f.id(), f == faction ? 20 : -5);
		}
		rep.put(Profile.JUSTICE, switch (role) {
			case "forze_ordine" -> 40;
			case "avvocato", "giornalista" -> 15;
			case "famiglia" -> -15;
			default -> 5;
		});
		rep.put(Profile.CITY, 0);
		List<UUID> family = new ArrayList<>();
		String familyName = assignFamily(player, family);
		Profile profile = new Profile(true, role, faction == null ? "" : faction.id(), 0, Map.copyOf(rep), 0, List.copyOf(family),
				familyName, List.of());
		setProfile(player, profile);
		introduceFamily(player, family);
		switch (role) {
			case "imprenditore" -> EconomyService.earn(player, 500_000, true, "trapani_mafia.ledger.inheritance", "");
			case "famiglia" -> EconomyService.earn(player, 20_000, false, "trapani_mafia.ledger.advance", faction.leader());
			case "avvocato", "giornalista" -> EconomyService.earn(player, 50_000, true, "trapani_mafia.ledger.savings", "");
			default -> {
			}
		}
		player.sendSystemMessage(Component.translatable("trapani_mafia.role.chosen." + role,
				faction == null ? "" : Component.translatable(faction.nameKey())).withStyle(ChatFormatting.GOLD));
		TrapaniEvents.ROLE_CHOSEN.invoker().onRoleChosen(player, role, faction == null ? "" : faction.id());
		Resident mother = family.isEmpty() ? null : ResidentsFeature.resident(family.getFirst());
		if (mother != null) {
			Component sender = Component.translatable("trapani_mafia.family.mother", mother.identity().firstName());
			TrapaniScheduler.later(160, server -> {
				ServerPlayer p = server.getPlayerList().getPlayer(player.getUUID());
				if (p != null) {
					PhoneService.message(p, PhoneService.inLanguageOf(p, sender), "famiglia",
							"Arrivasti? Unni sì? Quannu poi veni a manciari, ca ti fazzu i busiati.",
							"Sei arrivato? Dove sei? Quando puoi vieni a mangiare, che ti preparo le busiate.");
				}
			});
		}
	}

	/** The player's relatives know them and are in their phone from the start. */
	private static void introduceFamily(ServerPlayer player, List<UUID> family) {
		Resident mother = family.isEmpty() ? null : ResidentsFeature.resident(family.getFirst());
		if (mother == null) {
			return;
		}
		for (UUID id : family) {
			Resident member = ResidentsFeature.resident(id);
			if (member == null) {
				continue;
			}
			Resident.Relation rel = member.relation(player.getUUID());
			rel.knowsName = true;
			rel.changeAffinity(60);
			rel.changeTrust(60);
			rel.remember("famiglia");
			String roleKey = member == mother ? "trapani_mafia.family.role.mother"
					: id.equals(mother.family().spouse()) ? "trapani_mafia.family.role.father"
					: member.identity().female() ? "trapani_mafia.family.role.sister" : "trapani_mafia.family.role.brother";
			PhoneService.addContact(player, id.toString(), member.displayName(), roleKey);
		}
		ResidentsFeature.markDirty();
	}

	/** The mother of a player: the same one in the same world, chosen or not yet. Null without a census. */
	private static Resident motherOf(UUID player) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		List<Resident> mothers = new ArrayList<>();
		for (Resident r : census.residents()) {
			if (r.identity().female() && r.identity().age() >= 48 && r.identity().age() <= 72 && r.family().spouse() != null
					&& r.faction.isEmpty() && r.home().doorX() < 1500) {
				mothers.add(r);
			}
		}
		long h = player.getMostSignificantBits() ^ census.seed;
		return mothers.isEmpty() ? null : mothers.get((int) Math.floorMod(h, (long) mothers.size()));
	}

	/** The player is the grown-up child of a census couple living in town; returns the family surname. */
	private static String assignFamily(ServerPlayer player, List<UUID> out) {
		Census census = ResidentsFeature.census();
		Resident mother = motherOf(player.getUUID());
		if (mother == null) {
			return "";
		}
		Resident father = census.get(mother.family().spouse());
		out.add(mother.id());
		if (father != null) {
			out.add(father.id());
		}
		for (UUID child : mother.family().children()) {
			out.add(child);
		}
		return father != null ? father.identity().lastName() : mother.identity().lastName();
	}

	private static int showProfile(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer p = c.getSource().getPlayerOrException();
		Profile profile = profile(p);
		if (!profile.chosen()) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.role.none"));
			return 0;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.role.header", Component.translatable("trapani_mafia.role." + profile.role()))
				.withStyle(ChatFormatting.GOLD));
		Faction f = profile.factionEnum();
		if (f != null) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.role.faction", Component.translatable(f.nameKey()),
					Component.translatable(Faction.rankKey(profile.rank())), f.leader()));
		}
		for (Faction other : Faction.values()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.role.reputation", Component.translatable(other.nameKey()), profile.rep(other.id())));
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.role.justice", profile.rep(Profile.JUSTICE), profile.heat()));
		Map<String, Integer> rel = relations(p.level().getServer());
		rel.forEach((k, v) -> {
			String[] ids = k.split("\\|");
			p.sendSystemMessage(Component.translatable("trapani_mafia.role.relation",
					Component.translatable("trapani_mafia.faction." + ids[0]), Component.translatable("trapani_mafia.faction." + ids[1]), v,
					Component.translatable(v > 40 ? "trapani_mafia.relation.alliance" : v < -40 ? "trapani_mafia.relation.feud" : "trapani_mafia.relation.tension"))
					.withStyle(ChatFormatting.GRAY));
		});
		if (!profile.familyName().isEmpty()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.role.family", profile.familyName()));
		}
		return 1;
	}
}
