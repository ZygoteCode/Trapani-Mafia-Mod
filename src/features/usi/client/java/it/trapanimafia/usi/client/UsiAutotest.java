package it.trapanimafia.usi.client;

import it.trapanimafia.arredi.ArredoBlock;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.civic.CivicData;
import it.trapanimafia.civic.CivicFeature;
import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.usi.Ricettario;
import it.trapanimafia.usi.Tavolo;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.Restituiti;
import it.trapanimafia.world.signals.BusStops;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Autotest of what one does with the furniture: the bowl, the notebook of the recipes, the boards, the bus stop, the cash machine, the wardrobe and the bed on a free piece of ground; the cards and the
 * billiards at the club; a confiscated property that becomes something else.
 */
final class UsiAutotest {
	private static final Map<BlockPos, BlockState> BEFORE = new HashMap<>();
	private static BlockPos at;
	private static long clock;

	private UsiAutotest() {
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				clock = s.overworld().getOverworldClockTime();
				long day = CityCalendar.day(clock) + 1;
				while (DailyEvents.of(day) != DailyEvents.Event.NONE || CityCalendar.holiday(day) || CityCalendar.quiet(day) || CityCalendar.weekday(day) > 4) {
					day++;
				}
				run(s, "time set " + Math.round((day * 24 + 17 - 6) * 1000));
				go(s, 358.5, -73.5, 208f, 20f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(100));
		ground(steps);
		stop(steps);
		club(steps);
		property(steps);
		salt(steps);
		quay(steps);
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> run(s, "time set " + clock));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		ClientAutotest.scenario("city", steps);
	}

	/** A morning when the boats have been out: the stands on the quay of the trawlers, who sells and who buys. */
	private static void quay(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				long day = CityCalendar.day(s.overworld().getOverworldClockTime()) + 1;
				while (!it.trapanimafia.world.live.Marineria.landing(day)) {
					day++;
				}
				run(s, "time set " + Math.round((day * 24 + 9 - 6) * 1000));
				go(s, it.trapanimafia.world.live.Fairs.QUAY_X + 9, it.trapanimafia.world.live.Fairs.QUAY_Z + 6, 110f, 6f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(300));
		steps.add(ctx -> { // whoever has just talked to us has nothing more to say
			ctx.mc.gui.setScreen(null);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(4));
		steps.add(ctx -> {
			ctx.screenshot("145-il-pesce-sulla-banchina");
			ctx.onServer(s -> {
				int up = 0;
				for (var stall : it.trapanimafia.world.live.Fairs.LANDING.stalls()) {
					up += it.trapanimafia.world.live.SetUps.up(stall.id()) ? 1 : 0;
				}
				ctx.check(up >= 3, "the stands of the fish on the quay: " + up);
				long sell = player(s).level().getEntitiesOfClass(it.trapanimafia.residents.entity.CittadinoEntity.class, player(s).getBoundingBox().inflate(60),
						e -> e.resident() != null && e.resident().profession() == it.trapanimafia.residents.model.Profession.PESCATORE && e.resident().onDuty).size();
				ctx.check(sell >= 2, "fishermen who sell what they have caught: " + sell);
			});
			return true;
		});
	}

	/** A morning of the harvest: the heaps are growing, a salt maker gives the work, two blows with a pause lift a plate and two in a hurry go through the bottom. */
	private static void salt(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				long day = CityCalendar.day(s.overworld().getOverworldClockTime()) + 1;
				while (it.trapanimafia.world.live.SaltYear.harvested(day) < 0.5 || !it.trapanimafia.personaggi.vita.Raccolta.hours(day, 7.5)) {
					day++;
				}
				run(s, "time set " + Math.round((day * 24 + 7.5 - 6) * 1000));
				var c = it.trapanimafia.world.live.SaltYear.casella(it.trapanimafia.world.CityRepository.get());
				ctx.check(c != null, "a white basin by a mill: " + c);
				go(s, c.x() + c.wide() / 2.0, c.z() + c.deep() + 2.5, 180f, 24f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(160));
		steps.add(ctx -> { // whoever has just talked to us has nothing more to say
			ctx.mc.gui.setScreen(null);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(4));
		steps.add(ctx -> {
			ctx.screenshot("143-la-crosta-di-sale");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				var c = it.trapanimafia.world.live.SaltYear.casella(it.trapanimafia.world.CityRepository.get());
				BlockPos one = new BlockPos(c.x(), CityTerrain.streetY(c.x(), c.z()), c.z()), two = one.east();
				ctx.check(p.level().getBlockState(one).is(it.trapanimafia.world.live.Pieces.block("crosta_salina")), "the crust is there in the morning: " + p.level().getBlockState(one));
				var man = it.trapanimafia.residents.ResidentsFeature.census().residents().stream().filter(r -> r.alive && r.profession() == it.trapanimafia.residents.model.Profession.SALINARO).findFirst().orElse(null);
				var body = man == null ? null : it.trapanimafia.residents.ResidentsFeature.director().materializeAt(p.level(), man, p.blockPosition().east(2), 1200);
				ctx.check(body != null && it.trapanimafia.dialogue.Dialogue.ask(p, body, "salina_lavoro"), "a salt maker has work to give");
				p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(it.trapanimafia.personaggi.PersonaggiFeature.item(it.trapanimafia.personaggi.Accessorio.PALA_SALINARO)));
				it.trapanimafia.usi.Usi.use(p, one);
				it.trapanimafia.usi.Usi.use(p, two);
				it.trapanimafia.usi.Usi.use(p, two);
				int[] done = it.trapanimafia.usi.Salina.shift(p.getUUID());
				ctx.check(done != null && done[0] == 0 && done[1] == 1, "who is in a hurry goes through the bottom: " + java.util.Arrays.toString(done));
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				var c = it.trapanimafia.world.live.SaltYear.casella(it.trapanimafia.world.CityRepository.get());
				it.trapanimafia.usi.Usi.use(p, new BlockPos(c.x(), CityTerrain.streetY(c.x(), c.z()), c.z()));
				int[] done = it.trapanimafia.usi.Salina.shift(p.getUUID());
				ctx.check(done != null && done[0] == 1, "who waits lifts a basket: " + java.util.Arrays.toString(done));
				var heap = it.trapanimafia.world.live.SaltYear.yards(it.trapanimafia.world.CityRepository.get()).getFirst();
				go(s, heap.x() + 9, heap.z() + 9, 135f, 8f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(160));
		steps.add(ctx -> { // whoever has just talked to us has nothing more to say
			ctx.mc.gui.setScreen(null);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(4));
		steps.add(ctx -> {
			ctx.screenshot("144-i-cumuli-crescono");
			return true;
		});
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void run(MinecraftServer s, String command) {
		s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), command);
	}

	private static void go(MinecraftServer s, double x, double z, float yaw, float pitch) {
		player(s).teleportTo(TrapaniWorld.level(s), x, CityTerrain.standY(x, z), z, Set.of(), yaw, pitch, true);
	}

	/** Puts a piece two blocks before the player. */
	private static BlockPos put(MinecraftServer s, String piece) {
		ServerPlayer p = player(s);
		ServerLevel level = p.level();
		BlockPos to = BlockPos.containing(p.getEyePosition().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.4))).atY(p.getBlockY());
		Direction facing = p.getDirection().getOpposite();
		Pieces made = new Pieces().add(piece, to.getX(), to.getY(), to.getZ(), List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST).indexOf(facing));
		made.blocks().forEach((pos, state) -> {
			BEFORE.putIfAbsent(pos.immutable(), level.getBlockState(pos));
			level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		});
		at = to;
		return to;
	}

	private static void clear(MinecraftServer s) {
		ServerLevel level = player(s).level();
		BEFORE.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
		BEFORE.clear();
	}

	/** Puts a piece there, uses it, and looks at the screen it opens. */
	private static void screen(List<Step> steps, String piece, Class<? extends Screen> opens, String picture) {
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> ctx.check(Usi.use(player(s), put(s, piece)), piece + " has a use"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(16));
		steps.add(ctx -> {
			ctx.check(opens.isInstance(ctx.mc.gui.screen()), piece + " opens " + opens.getSimpleName() + ", not " + ctx.mc.gui.screen());
			ctx.screenshot(picture);
			return true;
		});
	}

	private static void shut(List<Step> steps) {
		steps.add(ctx -> {
			if (ctx.mc.gui.screen() != null) {
				ctx.mc.gui.screen().onClose();
			}
			ctx.onServer(UsiAutotest::clear);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(4));
	}

	private static void ground(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				player(s).getInventory().add(new ItemStack(FoodFeature.SEMOLA, 2));
				player(s).getInventory().add(new ItemStack(FoodFeature.CAFFE_MACINATO));
			});
			return true;
		});
		screen(steps, "mafaradda", IncocciataScreen.class, "131-la-mafaradda");
		shut(steps);
		screen(steps, "cucina_fornelli_bianca", RicettarioScreen.class, "132-il-quaderno-di-cucina");
		steps.add(ctx -> {
			ClientPlayNetworking.send(new Ricettario.Cucina("moka"));
			ctx.mc.gui.setScreen(null);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(130));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ctx.check(p.getInventory().countItem(FoodFeature.CAFFE) >= 3 && p.getInventory().countItem(FoodFeature.CAFFE_MACINATO) == 0, "the coffee is ready: " + p.getInventory().countItem(FoodFeature.CAFFE));
				clear(s);
			});
			return true;
		});
		screen(steps, "bacheca", BachecaScreen.class, "133-la-bacheca");
		shut(steps);
		screen(steps, "bancomat", BancomatScreen.class, "135-il-bancomat");
		shut(steps);
		// the wardrobe keeps what one puts in it, and gives it back when it is broken
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ctx.check(Usi.use(p, put(s, "armadio_noce")) && p.containerMenu instanceof ChestMenu, "the wardrobe opens");
				if (p.containerMenu instanceof ChestMenu chest) {
					chest.getContainer().setItem(4, new ItemStack(Items.BRICK, 7));
					p.closeContainer();
					ctx.check(Usi.use(p, at) && p.containerMenu instanceof ChestMenu again && again.getContainer().getItem(4).is(Items.BRICK), "what is in the wardrobe stays there");
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(12));
		steps.add(ctx -> {
			ctx.screenshot("136-dentro-l-armadio");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				p.closeContainer();
				p.gameMode.destroyBlock(at);
				int bricks = p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(6), e -> e.getItem().is(Items.BRICK)).stream().mapToInt(e -> e.getItem().getCount()).sum();
				ctx.check(bricks + p.getInventory().countItem(Items.BRICK) == 7, "the broken wardrobe gives back what was in it: " + bricks);
				clear(s);
				run(s, "time set " + Math.round((CityCalendar.day(s.overworld().getOverworldClockTime()) * 24 + 22 - 6) * 1000));
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.onServer(s -> ctx.check(Usi.use(player(s), put(s, "letto_legno_verde")) && player(s).isSleeping(), "one goes to bed"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.check(ctx.mc.player != null && ctx.mc.player.isSleeping(), "the player sleeps on the bed of the mod");
			ctx.screenshot("137-a-letto");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(90));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				double hour = CityCalendar.hour(s.overworld().getOverworldClockTime());
				ctx.check(!player(s).isSleeping() && hour >= 5.9 && hour < 7, "it is morning: " + hour);
				clear(s);
			});
			return true;
		});
	}

	private static void stop(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				run(s, "time set " + Math.round((CityCalendar.day(s.overworld().getOverworldClockTime()) * 24 + 10 - 6) * 1000));
				CityRepository.Loaded city = CityRepository.get();
				BusStops.Stop stop = BusStops.of(city.data(), city.index()).stream().filter(x -> x.lines().size() >= 2).findFirst().orElseThrow();
				go(s, stop.signX() + 1.5, stop.signZ() + 1.5, 135f, 0f);
				at = new BlockPos(stop.signX(), 0, stop.signZ());
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(100));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				BlockPos pole = find(s, "palina_fermata", 6);
				ctx.check(pole != null && Usi.use(player(s), pole), "the pole of the stop is read");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(16));
		steps.add(ctx -> {
			ctx.check(ctx.mc.gui.screen() instanceof PalinaScreen open && open.view().lines().size() >= 2, "the timetable of the stop");
			ctx.screenshot("134-gli-orari-della-fermata");
			ctx.mc.gui.setScreen(null);
			return true;
		});
	}

	/** The nearest piece of a kind about the player, its first part, or null. */
	private static BlockPos find(MinecraftServer s, String piece, int within) {
		ServerPlayer p = player(s);
		BlockPos best = null;
		for (BlockPos pos : BlockPos.betweenClosed(p.blockPosition().offset(-within, -3, -within), p.blockPosition().offset(within, 4, within))) {
			BlockState state = p.level().getBlockState(pos);
			if (state.getBlock() instanceof ArredoBlock && BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().equals(piece) && (best == null || pos.distSqr(p.blockPosition()) < best.distSqr(p.blockPosition()))) {
				best = state.getBlock() instanceof MultiArredoBlock large ? large.origin(pos.immutable(), state) : pos.immutable();
			}
		}
		return best;
	}

	private static void club(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				run(s, "time set " + Math.round((CityCalendar.day(s.overworld().getOverworldClockTime()) * 24 + 17.5 - 6) * 1000));
				CityRepository.Loaded city = CityRepository.get();
				OurPlaces.Place club = OurPlaces.all(city.data(), city.index()).stream().filter(c -> c.trade() == Trade.CLUB).findFirst().orElseThrow();
				go(s, club.doorX() + 0.5, club.doorZ() + 0.5, 0f, 5f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(500));
		for (String piece : new String[] {"tavolo_carte", "biliardo"}) {
			boolean cards = piece.equals("tavolo_carte");
			steps.add(ctx -> { // some afternoons nobody sits at that table: then somebody is asked to
				ctx.onServer(s -> {
					ServerPlayer p = player(s);
					BlockPos table = cards ? find(s, piece, 16) : null;
					if (table == null || !p.level().getEntitiesOfClass(it.trapanimafia.residents.entity.CittadinoEntity.class, new net.minecraft.world.phys.AABB(table).inflate(2.2),
							it.trapanimafia.residents.entity.CittadinoEntity::seated).isEmpty()) {
						return;
					}
					var director = it.trapanimafia.residents.ResidentsFeature.director();
					var who = it.trapanimafia.residents.ResidentsFeature.census().residents().stream().filter(r -> r.alive && r.identity().age() >= 60 && director.entityOf(r.id()) == null).findFirst().orElseThrow();
					for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
						BlockPos chair = table.relative(d);
						if (it.trapanimafia.residents.sim.Seating.height(p.level().getBlockState(chair)) > 0) {
							director.placeAt((net.minecraft.server.level.ServerLevel) p.level(), who, new it.trapanimafia.world.signals.Premises.Spot(chair.getX(), chair.getY(), chair.getZ(), 0, true), 1200);
							ctx.log("nobody at the table: " + who.fullName() + " is asked to sit there");
							break;
						}
					}
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(cards ? 40 : 1));
			steps.add(ctx -> {
				ctx.onServer(s -> {
					BlockPos table = find(s, piece, 16);
					ctx.check(table != null, "a " + piece + " at the club");
					if (table != null) {
						BlockPos by = table.relative(player(s).level().getBlockState(table).getValue(ArredoBlock.FACING), 2);
						player(s).teleportTo(by.getX() + 0.5, table.getY(), by.getZ() + 0.5);
						Usi.use(player(s), table);
					}
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(20));
			steps.add(ctx -> { // two old men may be playing there: one asks for a place
				ctx.premi("trapani_mafia.usi.vecchi.posso");
				return true;
			});
			steps.add(ClientAutotest.waitTicks(8));
			steps.add(ctx -> {
				ctx.check(cards ? ctx.mc.gui.screen() instanceof CarteScreen : ctx.mc.gui.screen() instanceof BiliardoScreen, "somebody plays with who sits down at the " + piece + ": " + ctx.mc.gui.screen());
				if (cards && ctx.mc.gui.screen() != null) {
					ClientPlayNetworking.send(new Tavolo.Giocata("briscola", 0, 0));
				}
				return true;
			});
			steps.add(ClientAutotest.waitTicks(60));
			steps.add(ctx -> {
				ctx.screenshot(cards ? "138-la-briscola-al-circolo" : "139-il-biliardo-del-circolo");
				if (ctx.mc.gui.screen() != null) {
					ctx.mc.gui.screen().onClose();
				}
				return true;
			});
			steps.add(ClientAutotest.waitTicks(10));
		}
	}

	private static void property(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				go(s, 942.5, -236.5, 0f, 5f);
				CivicData.Confiscation c = CivicFeature.seize(player(s), "", 942, -235, true);
				ctx.check(c != null, "a property is confiscated and given back");
				if (c != null) {
					at = new BlockPos(c.x(), 0, c.z());
					go(s, c.x() + 0.5, c.z() + 0.5, 0f, 5f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(400));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				Restituiti.Bene bene = Restituiti.all().stream().filter(b -> b.doorX() == at.getX() && b.doorZ() == at.getZ()).findFirst().orElse(null);
				ctx.check(bene != null, "the ground floor is the town's");
				if (bene == null) {
					return;
				}
				CityRepository.Loaded city = CityRepository.get();
				Restituiti.Piano plan = Restituiti.plan(city.data(), city.index(), bene);
				ServerLevel level = TrapaniWorld.level(s);
				long right = plan.cells().stream().filter(c -> c.after() == null ? level.getBlockState(new BlockPos(c.x(), c.y(), c.z())).isAir() : !level.getBlockState(new BlockPos(c.x(), c.y(), c.z())).is(Blocks.AIR)).count();
				ctx.check(right >= plan.cells().size() * 0.97, "its rooms are furnished for " + bene.trade() + ": " + right + " of " + plan.cells().size());
				if (!plan.people().guests().isEmpty()) {
					var seat = plan.people().guests().getFirst();
					player(s).teleportTo(level, seat.x() + 0.5, seat.y() + 0.1, seat.z() + 0.5, Set.of(), seat.yaw(), 12f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.screenshot("140-il-bene-restituito");
			return true;
		});
		// the window of a pastry shop: the server says what is for sale, and what is sold out is gone
		steps.add(ctx -> {
			ctx.onServer(s -> {
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "time set 4000");
				go(s, -385.5, 315.5, 270f, 4f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> { // whoever has just talked to us has nothing more to say
			ctx.mc.gui.setScreen(null);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(4));
		steps.add(ctx -> {
			long shop = 0;
			int windows = 0;
			for (BlockPos pos : BlockPos.betweenClosed(ctx.mc.player.blockPosition().offset(-12, -3, -12), ctx.mc.player.blockPosition().offset(12, 4, 12))) {
				if (ctx.mc.level.getBlockEntity(pos) instanceof it.trapanimafia.arredi.VetrinaEntity window && window.shop() != 0) {
					shop = window.kind().equals("PASTRY") || shop == 0 ? window.shop() : shop;
					windows++;
				}
			}
			it.trapanimafia.usi.Merce goods = shop == 0 ? null : Vetrina.of(shop);
			ctx.check(windows >= 4 && goods != null && java.util.Arrays.stream(goods.left()).sum() > 0, "the windows of a shop know what is for sale: " + windows + " windows, " + (goods == null ? "nothing heard" : java.util.Arrays.toString(goods.left())));
			ctx.screenshot("142-la-vetrina-con-la-merce");
			return true;
		});
		// a wrapped tray given to the first who comes by: they are glad of it, once a day
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				var near = p.level().getEntitiesOfClass(it.trapanimafia.residents.entity.CittadinoEntity.class, p.getBoundingBox().inflate(48),
						e -> e.resident() != null && e.resident().profession() != it.trapanimafia.residents.model.Profession.TURISTA);
				ctx.check(!near.isEmpty(), "somebody to give a tray of pastries to");
				if (near.isEmpty()) {
					return;
				}
				var who = near.getFirst();
				Item tray = it.trapanimafia.arredi.ArrediInterni.all().get("guantiera").asItem();
				p.getInventory().add(new ItemStack(tray, 2));
				p.teleportTo(p.level(), who.getX(), who.getY(), who.getZ() + 2.2, Set.of(), 180f, 8f, true); // from hand to hand
				var rel = who.resident().relation(p.getUUID());
				int before = rel.affinity;
				it.trapanimafia.dialogue.Dialogue.ask(p, who, "guantiera");
				int after = rel.affinity;
				it.trapanimafia.dialogue.Dialogue.ask(p, who, "guantiera");
				ctx.check(after > before && rel.affinity == after && p.getInventory().countItem(tray) == 1, "a tray is worth a friendship, but not two in a day: " + before + " -> " + after + " -> " + rel.affinity);
				p.teleportTo(p.level(), who.getX(), who.getY(), who.getZ() + 2.2, Set.of(), 180f, 8f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.screenshot("141-la-guantiera-in-dono");
			return true;
		});
	}
}
