package it.trapanimafia.world;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.guide.Atlante;
import it.trapanimafia.world.guide.Guida;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.net.URI;
import java.util.Locale;

/** {@code /trapani entra | esci | info | mappa | vai <monumento | via | piazza | quartiere | meta | posto> | audit}. */
final class WorldCommands {
	private WorldCommands() {
	}

	static void register(LiteralArgumentBuilder<CommandSourceStack> root, CommandBuildContext context) {
		root.then(Commands.literal("entra").executes(WorldCommands::enter));
		root.then(Commands.literal("esci").executes(WorldCommands::leave));
		root.then(Commands.literal("info").executes(WorldCommands::info));
		root.then(Commands.literal("mappa").executes(WorldCommands::map));
		// no custom requires(): 26.4 accepts only the game's or Fabric's permission predicates there; checked when run
		LiteralArgumentBuilder<CommandSourceStack> go = Commands.literal("vai");
		for (String kind : new String[]{"via", "piazza", "quartiere"}) {
			go.then(Commands.literal(kind).then(Commands.argument("nome", net.minecraft.commands.arguments.StringArgument.greedyString())
					// 26.4 serialises suggestions: a plain lambda is refused, a server-side custom suggestion is fine
					.suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, ctx, builder) -> {
						CityRepository.Loaded city = CityRepository.get();
						if (city != null) {
							for (String n : CityPlaces.suggest(city, kind, builder.getRemaining(), 40)) {
								builder.suggest(n);
							}
						}
						return builder.buildFuture();
					}))
					.executes(c -> goPlace(c, kind))));
		}
		// the comuni on the map, by name (phase 12)
		go.then(Commands.literal("vista").then(Commands.argument("punto", net.minecraft.commands.arguments.StringArgument.word())
				.suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, ctx, builder) -> {
					for (it.trapanimafia.world.guide.Viste.Vista v : it.trapanimafia.world.guide.Viste.tutte()) {
						if (v.id().startsWith(builder.getRemaining())) {
							builder.suggest(v.id());
						}
					}
					return builder.buildFuture();
				}))
				.executes(WorldCommands::vista)));
		root.then(Commands.literal("rifinisci")
				.executes(c -> rifinisci(c, p -> {
					p.sendSystemMessage(Rifinitura.stato(p.level().getServer()));
					return 1;
				}))
				.then(Commands.argument("raggio", net.minecraft.commands.arguments.IntegerArgument.integer(1, 16)).executes(c -> rifinisci(c, p -> Rifinitura.intorno(p, net.minecraft.commands.arguments.IntegerArgument.getInteger(c, "raggio")))))
				.then(Commands.literal("annulla").then(Commands.argument("raggio", net.minecraft.commands.arguments.IntegerArgument.integer(1, 16)).executes(c -> rifinisci(c, p -> Rifinitura.annulla(p, net.minecraft.commands.arguments.IntegerArgument.getInteger(c, "raggio")))))));
		go.then(Commands.literal("comune").then(Commands.argument("nome", net.minecraft.commands.arguments.StringArgument.greedyString())
				.suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, ctx, builder) -> {
					String q = CityPlaces.norm(builder.getRemaining());
					it.trapanimafia.core.provincia.Comuni.all().stream().filter(k -> CityPlaces.norm(k.nome()).contains(q)).forEach(k -> builder.suggest(k.nome()));
					return builder.buildFuture();
				}))
				.executes(WorldCommands::goComune)));
		// the places of the Atlante by their name, and anything the guide of the phone finds
		for (String kind : new String[]{"meta", "posto", "paese"}) {
			go.then(Commands.literal(kind).then(Commands.argument("nome", net.minecraft.commands.arguments.StringArgument.greedyString())
					.suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, ctx, builder) -> {
						CityRepository.Loaded city = CityRepository.get();
						String typed = builder.getRemaining();
						if (kind.equals("paese")) {
							String q = it.trapanimafia.world.CityPlaces.norm(typed);
							it.trapanimafia.core.provincia.Comuni.all().stream().filter(k -> it.trapanimafia.world.CityPlaces.norm(k.nome()).contains(q)).forEach(k -> builder.suggest(k.nome()));
							it.trapanimafia.core.provincia.Mappa.get().localita.stream().filter(k -> it.trapanimafia.world.CityPlaces.norm(k.nome()).contains(q)).forEach(k -> builder.suggest(k.nome()));
						} else if (city != null && kind.equals("meta")) {
							for (Atlante.Meta m : Atlante.all()) {
								if (m.id().contains(typed.toLowerCase(Locale.ROOT).replace(' ', '_'))) {
									builder.suggest(m.id());
								}
							}
						} else if (city != null && typed.length() > 1) {
							for (Guida.Found f : found(city, typed, 0, 0, 12)) {
								if (f.name() != null) {
									builder.suggest(f.name());
								}
							}
						}
						return builder.buildFuture();
					}))
					.executes(c -> goGuide(c, kind))));
		}
		for (Landmark landmark : Landmark.values()) {
			if (landmark == Landmark.NONE) {
				continue;
			}
			go.then(Commands.literal(landmark.name().toLowerCase(Locale.ROOT)).executes(c -> goTo(c, landmark)));
		}
		root.then(go);
		root.then(Commands.literal("audit").requires(TrapaniCommands.ADMIN).executes(WorldCommands::audit));
	}

	private static CityRepository.Loaded city(CommandContext<CommandSourceStack> c) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.no_data"));
		}
		return city;
	}

	private static int enter(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		CityRepository.Loaded city = city(c);
		if (city == null) {
			return 0;
		}
		int[] arrival = city.streetMidpoint(TrapaniWorld.ARRIVAL_STREET);
		if (arrival == null) {
			arrival = new int[]{0, 0};
		}
		if (!TrapaniWorld.enter(player, arrival[0], arrival[1], 90f)) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.enter_failed"));
			return 0;
		}
		player.sendSystemMessage(Component.translatable("trapani_mafia.world.welcome").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		player.sendSystemMessage(Component.translatable("trapani_mafia.world.subtitle").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
		boolean first = !Boolean.TRUE.equals(player.getAttached(TrapaniWorld.VISITED));
		player.setAttached(TrapaniWorld.VISITED, true);
		it.trapanimafia.core.TrapaniEvents.CITY_ENTERED.invoker().onEntered(player, first);
		return 1;
	}

	private static int leave(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		if (!TrapaniWorld.isInCity(player)) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.not_in_city"));
			return 0;
		}
		if (CityServer.on(c.getSource().getServer()) && !TrapaniCommands.ADMIN.test(c.getSource())) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.only_trapani"));
			return 0;
		}
		if (!TrapaniWorld.leave(player)) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.leave_failed"));
			return 0;
		}
		player.sendSystemMessage(Component.translatable("trapani_mafia.world.goodbye"));
		return 1;
	}

	private static int info(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		if (!TrapaniWorld.isInCity(player)) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.not_in_city"));
			return 0;
		}
		CityRepository.Loaded city = city(c);
		if (city == null) {
			return 0;
		}
		CityData data = city.data();
		int x = player.getBlockX(), z = player.getBlockZ();
		double[] ll = TrapaniGrid.toLatLon(x + 0.5, z + 0.5);
		CityLocator.StreetHit street = CityLocator.nearestStreet(city, x + 0.5, z + 0.5, 60);
		int b = CityLocator.buildingAt(city, x, z);
		boolean inComune = data.comune() != null && data.comune().containsBlock(x, z);
		MutableComponent msg = Component.translatable("trapani_mafia.world.info.header").withStyle(ChatFormatting.GOLD);
		player.sendSystemMessage(msg);
		if (street != null) {
			player.sendSystemMessage(Component.translatable("trapani_mafia.world.info.street", street.name(),
					String.format(Locale.ROOT, "%.0f", street.distance())));
		}
		if (b >= 0) {
			Building bd = data.buildings().get(b);
			String name = data.string(bd.name());
			String addr = data.string(bd.street()) == null ? "" : data.string(bd.street()) + " " + (data.string(bd.houseNumber()) == null ? "" : data.string(bd.houseNumber()));
			player.sendSystemMessage(Component.translatable("trapani_mafia.world.info.building",
					name == null ? Component.translatable("trapani_mafia.world.info.unnamed") : Component.literal(name),
					addr.isBlank() ? "-" : addr.trim(), bd.levels(), bd.height(),
					Component.translatable("trapani_mafia.world.height_source." + bd.heightSource().name().toLowerCase(Locale.ROOT))));
		}
		player.sendSystemMessage(Component.translatable(inComune ? "trapani_mafia.world.info.in_comune" : "trapani_mafia.world.info.out_comune"));
		player.sendSystemMessage(osmLink(ll[0], ll[1]));
		return 1;
	}

	private static MutableComponent osmLink(double lat, double lon) {
		String url = String.format(Locale.ROOT, "https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f#map=19/%.6f/%.6f", lat, lon, lat, lon);
		return Component.translatable("trapani_mafia.world.info.coords", String.format(Locale.ROOT, "%.6f", lat), String.format(Locale.ROOT, "%.6f", lon))
				.append(" ")
				.append(Component.translatable("trapani_mafia.world.info.osm_link").withStyle(s -> s.withClickEvent(new ClickEvent.OpenUrl(URI.create(url)))
						.withColor(ChatFormatting.AQUA).withUnderlined(true)));
	}

	private static int map(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		double[] ll = TrapaniGrid.toLatLon(player.getX(), player.getZ());
		player.sendSystemMessage(Component.translatable("trapani_mafia.world.map.position", player.getBlockX(), player.getBlockZ()));
		player.sendSystemMessage(osmLink(ll[0], ll[1]));
		return 1;
	}

	/** {@code /trapani vai} is for everybody unless the server switched it off ({@code gameplay.teleport}). */
	private static boolean canTeleport(CommandSourceStack source) {
		return it.trapanimafia.core.TrapaniConfig.get().gameplay.teleport || TrapaniCommands.ADMIN.test(source);
	}

	/**
	 * {@code /trapani vai via <nome> [civico]}, {@code piazza <nome>}, {@code quartiere <nome>}: to the door of that
	 * house number (standing in the street, facing it), to the middle of a square or of a neighbourhood.
	 */
	/** To any of the comuni of the province, by its name: Trapani is reached on its Corso, the others in the middle of their town. */
	private static int goComune(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		String query = net.minecraft.commands.arguments.StringArgument.getString(c, "nome").trim().replace('_', ' '), q = CityPlaces.norm(query);
		it.trapanimafia.core.provincia.Comuni.Profilo town = it.trapanimafia.core.provincia.Comuni.all().stream()
				.filter(k -> !q.isEmpty() && (CityPlaces.norm(k.nome()).startsWith(q) || CityPlaces.norm(k.id().replace('_', ' ')).equals(q))).findFirst().orElse(null);
		if (town == null) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.go.comune_lontano", query));
			return 0;
		}
		return town.id().equals("trapani") ? goPlace(c, "via", TrapaniWorld.ARRIVAL_STREET) : goGuide(c, "paese", town.nome());
	}

	/** Only for who runs the server, in the city. */
	private static int rifinisci(CommandContext<CommandSourceStack> c, java.util.function.ToIntFunction<ServerPlayer> what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer p = c.getSource().getPlayerOrException();
		if (!TrapaniCommands.ADMIN.test(c.getSource()) || !TrapaniWorld.isInCity(p)) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.rifinitura.solo_admin"));
			return 0;
		}
		return what.applyAsInt(p);
	}

	/** To where a photograph was taken, looking the same way, with the link to it. */
	private static int vista(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer p = c.getSource().getPlayerOrException();
		it.trapanimafia.world.guide.Viste.Vista v = it.trapanimafia.world.guide.Viste.di(net.minecraft.commands.arguments.StringArgument.getString(c, "punto"));
		if (v == null || !canTeleport(c.getSource())) {
			c.getSource().sendFailure(Component.translatable(v == null ? "trapani_mafia.vista.quale" : "trapani_mafia.world.go.disabled"));
			return 0;
		}
		net.minecraft.server.level.ServerLevel level = TrapaniWorld.level(p.level().getServer());
		Arrivo.quando(p, level, v.x(), v.z(), q -> q.teleportTo(level, v.x(), v.y() - 1.6, v.z(), java.util.Set.of(), v.yaw(), v.pitch(), true));
		p.sendSystemMessage(Component.translatable("trapani_mafia.vista.qui", v.nome()).append(" ").append(Component.translatable("trapani_mafia.vista.foto")
				.withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(new ClickEvent.OpenUrl(v.link())))));
		return 1;
	}

	private static int goPlace(CommandContext<CommandSourceStack> c, String kind) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		return goPlace(c, kind, net.minecraft.commands.arguments.StringArgument.getString(c, "nome"));
	}

	private static int goPlace(CommandContext<CommandSourceStack> c, String kind, String query) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		if (!canTeleport(c.getSource())) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.go.disabled"));
			return 0;
		}
		ServerPlayer player = c.getSource().getPlayerOrException();
		CityRepository.Loaded city = city(c);
		if (city == null) {
			return 0;
		}
		CityPlaces.Target t = switch (kind) {
			case "via" -> CityPlaces.street(city, query);
			case "piazza" -> CityPlaces.square(city, query);
			default -> CityPlaces.quarter(city, query);
		};
		if (t == null) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.go.not_found", query));
			return 0;
		}
		// in the street in front of the door, looking at it
		int x = t.x(), z = t.z();
		float yaw = player.getYRot();
		if (!t.note().equals("no_number") && kind.equals("via")) {
			for (net.minecraft.core.Direction d : new net.minecraft.core.Direction[]{net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH,
					net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.EAST}) {
				int ox = t.x() + d.getStepX(), oz = t.z() + d.getStepZ();
				if (CityLocator.buildingAt(city, ox, oz) < 0) {
					x = ox;
					z = oz;
					yaw = d.getOpposite().toYRot();
					break;
				}
			}
		}
		if (!TrapaniWorld.enter(player, x, z, yaw)) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.enter_failed"));
			return 0;
		}
		String number = query.replaceAll("^.*?[\\s,]+(\\d+\\s*[a-zA-Z]?)$", "$1");
		Component msg = switch (t.note()) {
			case "nearest" -> Component.translatable("trapani_mafia.world.go.nearest", number, t.label());
			case "no_number" -> Component.translatable("trapani_mafia.world.go.no_number", t.label(), number);
			default -> Component.translatable("trapani_mafia.world.go.done", t.label());
		};
		c.getSource().sendSuccess(() -> msg, false);
		return 1;
	}

	private static java.util.List<Guida.Found> found(CityRepository.Loaded city, String query, double x, double z, int max) {
		return Guida.search(city, query, x, z, it.trapanimafia.core.ModLang.ITALIAN, k -> it.trapanimafia.core.ModLang.raw(it.trapanimafia.core.ModLang.ITALIAN, k), max);
	}

	/** {@code /trapani vai meta <id>} and {@code /trapani vai posto <name or number>}: what the guide of the phone asks for. */
	private static int goGuide(CommandContext<CommandSourceStack> c, String kind) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		return goGuide(c, kind, net.minecraft.commands.arguments.StringArgument.getString(c, "nome").trim());
	}

	private static int goGuide(CommandContext<CommandSourceStack> c, String kind, String query) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		if (!canTeleport(c.getSource())) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.go.disabled"));
			return 0;
		}
		ServerPlayer player = c.getSource().getPlayerOrException();
		CityRepository.Loaded city = city(c);
		if (city == null) {
			return 0;
		}
		String language = player.clientInformation().language();
		Guida.Found f = Guida.byId(city, kind + ":" + query, language);
		if (f == null) {
			java.util.List<Guida.Found> answers = found(city, query, player.getX(), player.getZ(), 1);
			f = answers.isEmpty() ? null : answers.getFirst();
		}
		if (f == null) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.go.not_found", query));
			return 0;
		}
		if (kind.equals("paese")) { // a town is known by a point of the map, that may be in a kitchen: one arrives in its square
			int px = f.x(), pz = f.z();
			java.util.UUID who = player.getUUID();
			var server = c.getSource().getServer();
			java.util.concurrent.CompletableFuture.supplyAsync(() -> InPiazza.di(px, pz), net.minecraft.util.Util.backgroundExecutor()).whenCompleteAsync((at, error) -> {
				ServerPlayer now = server.getPlayerList().getPlayer(who);
				int[] to = at == null ? new int[] {px, pz, 0} : at;
				if (now != null) {
					TrapaniWorld.enter(now, to[0], to[1], () -> InPiazza.sguardo(TrapaniWorld.level(server), to[0], to[1], to[2]));
				}
			}, server);
			Component town = f.name() == null ? Component.translatable(f.kindKey()) : Component.literal(f.name());
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.world.go.done", town), false);
			return 1;
		}
		// looking at it, when it is a door: the map of a town far away is there when one gets there
		int x = f.x(), z = f.z();
		float before = player.getYRot();
		if (!TrapaniWorld.enter(player, x, z, () -> {
			CityRepository.Loaded there = CityRepository.at(x, z);
			float yaw = before;
			for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
				if (there != null && CityLocator.buildingAt(there, x + d.getStepX(), z + d.getStepZ()) >= 0) {
					yaw = d.toYRot();
				}
			}
			return yaw;
		})) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.enter_failed"));
			return 0;
		}
		Component name = f.name() == null ? Component.translatable(f.kindKey()) : Component.literal(f.name());
		c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.world.go.done", name), false);
		return 1;
	}

	private static int goTo(CommandContext<CommandSourceStack> c, Landmark landmark) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		if (!canTeleport(c.getSource())) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.go.disabled"));
			return 0;
		}
		ServerPlayer player = c.getSource().getPlayerOrException();
		CityRepository.Loaded city = city(c);
		if (city == null) {
			return 0;
		}
		int[] p = CityLocator.landmarkArrival(city, landmark);
		if (p == null) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.world.landmark_missing", landmark.name()));
			return 0;
		}
		TrapaniWorld.enter(player, p[0], p[1], player.getYRot());
		c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.landmark." + landmark.name().toLowerCase(Locale.ROOT)), false);
		return 1;
	}

	private static int audit(CommandContext<CommandSourceStack> c) {
		CityRepository.Loaded city = city(c);
		if (city == null) {
			return 0;
		}
		CityData d = city.data();
		long inComune = d.buildings().stream().filter(b -> (b.flags() & CityEnums.FLAG_IN_COMUNE) != 0).count();
		long estimated = d.buildings().stream().filter(b -> b.heightSource() == CityEnums.HeightSource.ESTIMATED).count();
		long named = d.roads().stream().map(r -> d.string(r.name())).filter(java.util.Objects::nonNull).distinct().count();
		CommandSourceStack s = c.getSource();
		s.sendSuccess(() -> Component.translatable("trapani_mafia.world.audit.header", d.osmTimestamp()).withStyle(ChatFormatting.GOLD), false);
		s.sendSuccess(() -> Component.translatable("trapani_mafia.world.audit.buildings", d.buildings().size(), inComune, estimated), false);
		s.sendSuccess(() -> Component.translatable("trapani_mafia.world.audit.roads", d.roads().size(), named), false);
		s.sendSuccess(() -> Component.translatable("trapani_mafia.world.audit.other", d.areas().size(), d.pois().size(), d.barriers().size(),
				String.format(Locale.ROOT, "%.2f", d.landMask().landArea() / 1e6)), false);
		s.sendSuccess(() -> Component.translatable("trapani_mafia.world.audit.report"), false);
		return 1;
	}
}
