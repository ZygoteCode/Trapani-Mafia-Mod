package it.trapanimafia.events.client;

import it.trapanimafia.arredi.CitofonoBlock;
import it.trapanimafia.arredi.CivicoBlock;
import it.trapanimafia.arredi.InsegnaBlock;
import it.trapanimafia.arredi.ScrittaEntity;
import it.trapanimafia.arredi.SemaforoBlock;
import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.Fauna;
import it.trapanimafia.personaggi.fauna.UccelloEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.guide.Atlante;
import it.trapanimafia.world.live.Lidi;
import it.trapanimafia.world.live.Mastelli;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.SignalPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static it.trapanimafia.events.client.TownAutotest.about;
import static it.trapanimafia.events.client.TownAutotest.at;
import static it.trapanimafia.events.client.TownAutotest.day;
import static it.trapanimafia.events.client.TownAutotest.go;
import static it.trapanimafia.events.client.TownAutotest.player;

/**
 * Autotest of what one sees along the streets and out of town (phase 15, E-13…E-19, E-28…E-31, E-37…E-43, E-59…E-63, E-70): the boards
 * of the shops lit in the evening with their words, the plaques and the house numbers, the bells that answer, a traffic light at work,
 * the bins put out at night, the lidi of San Giuliano in summer with their bathers, the flamingos of the salt pans that take wing when
 * one gets too near, the gulls of the port; and the places rebuilt from their photographs, each from where its photographer stood.
 */
final class OutdoorsAutotest {
	private static BlockPos found;
	private static long clock;
	private static final Set<SemaforoBlock.Luce> SEEN = new HashSet<>();

	private OutdoorsAutotest() {
	}

	static void add(List<Step> steps) {
		boards(steps);
		plaques(steps);
		trafficLight(steps);
		bins(steps);
		beach(steps);
		flamingos(steps);
		gulls(steps);
		places(steps);
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				CityWeather.force(-1, CityWeather.Wind.CALMO);
				SetUps.again();
				SetUps.clear(TrapaniWorld.level(s));
				TownAutotest.run(s, "time set " + clock);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
	}

	/** The blocks of a kind about the player, the nearest first. */
	private static List<BlockPos> blocks(BlockGetter level, BlockPos from, int radius, int up, Predicate<BlockState> wanted) {
		List<BlockPos> out = new ArrayList<>();
		for (BlockPos p : BlockPos.betweenClosed(from.offset(-radius, -3, -radius), from.offset(radius, up, radius))) {
			if (wanted.test(level.getBlockState(p))) {
				out.add(p.immutable());
			}
		}
		out.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(from)));
		return out;
	}

	/** Puts the player before something that hangs on a wall, looking at it. */
	private static void before(MinecraftServer s, BlockPos what, double far, float pitch) {
		ServerLevel city = TrapaniWorld.level(s);
		Direction side = city.getBlockState(what).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
		go(s, what.getX() + 0.5 + side.getStepX() * far, what.getZ() + 0.5 + side.getStepZ() * far, side.getOpposite().toYRot(), pitch);
	}

	private static void boards(List<Step> steps) {
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				clock = s.overworld().getOverworldClockTime();
				long day = day(s, d -> DailyEvents.of(d) == DailyEvents.Event.NONE && !CityCalendar.quiet(d) && !CityCalendar.holiday(d) && CityCalendar.weekday(d) < 5);
				CityWeather.force(day, CityWeather.Wind.CALMO);
				at(s, day, 19.2);
				go(s, 570.5, -124.5, -115f, -6f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(400));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				List<BlockPos> all = blocks(TrapaniWorld.level(s), player(s).blockPosition(), 40, 8, b -> b.getBlock() instanceof InsegnaBlock);
				List<BlockPos> lit = all.stream().filter(p -> TrapaniWorld.level(s).getBlockState(p).getValue(InsegnaBlock.LIT)).toList();
				ctx.check(!all.isEmpty(), "boards of shops about Via Fardella: " + all.size() + " metres of them");
				ctx.check(!lit.isEmpty(), "lit in the evening while the shop is open: " + lit.size());
				found = lit.stream().filter(p -> TrapaniWorld.level(s).getBlockEntity(p) instanceof ScrittaEntity e && !e.lines().isEmpty()).findFirst().orElse(null);
				if (found != null) {
					before(s, found, 7, -14f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(50));
		steps.add(ctx -> {
			ctx.check(found != null && ctx.mc.level != null && ctx.mc.level.getBlockEntity(found) instanceof ScrittaEntity e && !e.lines().isEmpty(), "the client knows the words of the board"
					+ (found != null && ctx.mc.level.getBlockEntity(found) instanceof ScrittaEntity e ? ": " + e.lines() : ""));
			ctx.screenshot("100-insegna-accesa-di-sera");
			return true;
		});
	}

	private static void plaques(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				at(s, CityCalendar.day(s.overworld().getOverworldClockTime()) + 1, 11);
				int[] corso = CityRepository.get().streetMidpoint("Corso Vittorio Emanuele");
				go(s, corso[0] + 0.5, corso[1] + 0.5, 90f, 0f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(240));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerLevel city = TrapaniWorld.level(s);
				BlockPos here = player(s).blockPosition();
				int numbers = blocks(city, here, 36, 6, b -> b.getBlock() instanceof CivicoBlock).size();
				List<BlockPos> bells = blocks(city, here, 36, 6, b -> b.getBlock() instanceof CitofonoBlock);
				List<BlockPos> streets = blocks(city, here, 36, 8, b -> b.getBlock().getDescriptionId().endsWith("targa_via"));
				ctx.check(numbers >= 6, "house numbers along the Corso: " + numbers);
				ctx.check(!streets.isEmpty() && city.getBlockEntity(streets.getFirst()) instanceof ScrittaEntity e && !e.lines().isEmpty(), "the plaque with the name of the street: " + streets.size());
				int answers = 0;
				for (BlockPos bell : bells) {
					for (int k = 0; k < 4 && answers == 0; k++) {
						answers += CitofonoBlock.ANSWER.test(player(s), bell) ? 1 : 0;
					}
				}
				ctx.check(!bells.isEmpty() && answers > 0, "somebody answers at the bells: " + bells.size() + " plates");
				found = streets.isEmpty() ? null : streets.getFirst();
				if (found != null) {
					before(s, found, 4, -22f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(50));
		steps.add(ctx -> {
			ctx.screenshot("101-targa-della-via-e-civici");
			return true;
		});
	}

	private static void trafficLight(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				var data = CityRepository.get();
				SEEN.clear();
				found = null;
				for (SignalPlan.Signal l : SignalPlan.of(data.data(), data.index())) {
					if (Math.hypot(l.x() - 570, l.z() + 124) < 1500) {
						found = new BlockPos(l.poleX(), CityTerrain.standY(l.poleX(), l.poleZ()), l.poleZ());
						// on the way of those it stops, eight metres before it
						go(s, l.x() - l.headX() * 8 + 0.5, l.z() - l.headZ() * 8 + 0.5, (float) (Mth.atan2(-l.headX(), l.headZ()) * Mth.RAD_TO_DEG), -8f);
						break;
					}
				}
			});
			return true;
		});
		// a whole turn of the lights
		steps.add(ctx -> {
			if (found != null && ctx.mc.level != null && ctx.stepTicks > 100) {
				BlockState state = ctx.mc.level.getBlockState(found);
				if (state.getBlock() instanceof SemaforoBlock) {
					SEEN.add(state.getValue(SemaforoBlock.LUCE));
					if (SEEN.contains(SemaforoBlock.Luce.ROSSO) && SEEN.contains(SemaforoBlock.Luce.VERDE)) {
						return true;
					}
				}
			}
			return ctx.stepTicks > 1600;
		});
		steps.add(ctx -> {
			ctx.check(SEEN.contains(SemaforoBlock.Luce.ROSSO) && SEEN.contains(SemaforoBlock.Luce.VERDE), "the traffic light goes through its colours: " + SEEN);
			ctx.screenshot("102-semaforo");
			return true;
		});
	}

	private static void bins(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				long day = day(s, d -> Mastelli.collected(d + 1) != null && DailyEvents.of(d) == DailyEvents.Event.NONE && !CityCalendar.quiet(d));
				CityWeather.force(day, CityWeather.Wind.CALMO);
				at(s, day, 22.5);
				SetUps.again();
				SetUps.SetUp bin = SetUps.of(day).stream().filter(u -> u.id().startsWith("mastello")).findFirst().orElse(null);
				ctx.check(bin != null, "somebody puts the bin out tonight");
				if (bin != null) {
					go(s, bin.x() + 2.5, bin.z() + 2.5, 135f, 18f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(400));
		steps.add(ctx -> {
			ctx.check(ctx.sul(s -> SetUps.count("mastello")) > 0, "the bins before the doors: " + ctx.sul(s -> SetUps.count("mastello")));
			ctx.screenshot("103-mastelli-la-sera");
			return true;
		});
	}

	private static void beach(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				long day = day(s, d -> DailyEvents.bathing(d) && DailyEvents.summer(d) && DailyEvents.of(d) == DailyEvents.Event.NONE);
				CityWeather.force(day, CityWeather.Wind.CALMO);
				at(s, day, 11);
				SetUps.again();
				Lidi.Stretch lido = Lidi.all().stream().filter(l -> l.lido).max(java.util.Comparator.comparingInt(Lidi.Stretch::umbrellas)).orElse(null);
				ctx.check(lido != null, "there are lidi");
				if (lido != null) {
					go(s, lido.x + 0.5, lido.z + 0.5, lido.way * 90f + 180f, 10f);
				}
			});
			return true;
		});
		steps.add(ctx -> ctx.stepTicks > 1000 || ctx.sul(s -> SetUps.count("spiaggia/")) >= 40);
		steps.add(ClientAutotest.waitTicks(700));
		steps.add(ctx -> {
			ctx.check(ctx.sul(s -> SetUps.count("spiaggia/")) >= 40, "umbrellas, huts and walkways on the sand: " + ctx.sul(s -> SetUps.count("spiaggia/")));
			ctx.onServer(s -> {
				int bathers = about(s, 90, r -> r.onDuty && r.activity == Activity.MARE).size();
				ctx.check(bathers >= 6, "people on the beach: " + bathers);
			});
			ctx.screenshot("104-lido-di-san-giuliano");
			return true;
		});
	}

	private static void flamingos(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				at(s, day(s, d -> CityCalendar.cycleDay(d) == 18), 10);
				Atlante.Meta mill = Atlante.get("mulino_maria_stella");
				go(s, mill.x() + 0.5, mill.z() + 0.5, 0f, 0f);
				ctx.check(PersonaggiFeature.toFlamingos(player(s)), "one can go and see the flamingos of the day");
			});
			return true;
		});
		steps.add(ctx -> ctx.stepTicks > 600 || Fauna.up()[0] >= 3);
		steps.add(ClientAutotest.waitTicks(160));
		steps.add(ctx -> {
			ctx.check(Fauna.up()[0] >= 3, "flamingos in the salt pans: " + Fauna.up()[0]); // the last flock of the day may be a small one
			int seen = ctx.mc.level == null ? 0 : ctx.mc.level.getEntitiesOfClass(UccelloEntity.class, ctx.mc.player.getBoundingBox().inflate(90), b -> !b.gull()).size();
			ctx.check(seen >= Math.min(3, Fauna.up()[0]), "the client sees them: " + seen);
			ctx.screenshot("105-fenicotteri-nelle-saline");
			return true;
		});
		// too near: they all take wing
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				UccelloEntity near = TrapaniWorld.level(s).getEntitiesOfClass(UccelloEntity.class, p.getBoundingBox().inflate(90), b -> !b.gull()).stream()
						.min(java.util.Comparator.comparingDouble(b -> b.distanceToSqr(p))).orElse(null);
				if (near != null) {
					p.teleportTo(TrapaniWorld.level(s), near.getX() + 5, near.getY() + 0.5, near.getZ(), Set.of(), 90f, -12f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(70));
		steps.add(ctx -> {
			ctx.check(Fauna.flying(), "somebody came too near: the flock is in the air");
			ctx.screenshot("106-fenicotteri-in-volo");
			return true;
		});
		steps.add(ctx -> ctx.stepTicks > 1400 || !Fauna.flying());
		steps.add(ctx -> {
			ctx.check(!Fauna.flying() && Fauna.up()[0] >= 3, "it has come down again in other waters");
			return true;
		});
	}

	/**
	 * A place as its photograph shows it.
	 *
	 * @param piece what must be there, within forty blocks
	 */
	private record Place(String picture, double x, double z, float yaw, float pitch, double hour, String piece) {
	}

	private static final List<Place> PLACES = List.of(new Place("108-via-fardella", 1206.5, -205.5, 76f, 4f, 11, "riga_blu"), new Place("109-stazione", 444.5, 60.5, 290f, -8f, 11, "orologio_stazione"),
			new Place("110-piazza-garibaldi", -472.5, 375.5, 178f, -8f, 11, "statua_garibaldi"), new Place("111-palazzo-del-governo", 145.5, -92.5, 0f, -8f, 11, "portone_governo"),
			new Place("112-banchina", -390.5, 440.5, 100f, 8f, 11, "lastre_banchina"), new Place("113-casina-delle-palme", -402.5, 358.5, 303f, -8f, 11, "chioma_washingtonia"),
			new Place("114-piazza-lucatelli", -386.5, 313.5, 90f, -4f, 11, "sirena_lucatelli"), new Place("115-corso-di-sera", -536.5, 199.5, 104f, -8f, 20.5, "lanterna_braccio"));

	private static void places(List<Step> steps) {
		for (Place place : PLACES) {
			steps.add(ctx -> {
				ctx.onServer(s -> {
					at(s, CityCalendar.day(s.overworld().getOverworldClockTime()) + 1, place.hour);
					go(s, place.x, place.z, place.yaw, place.pitch);
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(260));
			steps.add(ctx -> {
				ctx.onServer(s -> {
					ServerPlayer p = player(s);
					int here = blocks(TrapaniWorld.level(s), p.blockPosition(), 40, 18, b -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath().equals(place.piece)).size();
					ctx.check(here > 0, place.picture + ": " + here + " of " + place.piece);
					BlockState ground = TrapaniWorld.level(s).getBlockState(BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ()));
					if (it.trapanimafia.world.StradaBlock.low(ground)) {
						ctx.check(Math.abs(p.getY() - Math.floor(p.getY()) - 0.875) < 0.01, "one stands on the carriageway, a step lower than the pavements: " + p.getY());
					}
				});
				ctx.screenshot(place.picture);
				return true;
			});
		}
	}

	private static void gulls(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				at(s, CityCalendar.day(s.overworld().getOverworldClockTime()) + 1, 7.5);
				Atlante.Meta port = Atlante.get("porto");
				go(s, port.x() + 0.5, port.z() + 0.5, 0f, -24f);
			});
			return true;
		});
		steps.add(ctx -> ctx.stepTicks > 600 || Fauna.up()[1] >= 4);
		steps.add(ClientAutotest.waitTicks(300));
		steps.add(ctx -> {
			Minecraft mc = ctx.mc;
			ctx.check(Fauna.up()[1] >= 4, "gulls over the port: " + Fauna.up()[1]);
			int seen = mc.level == null ? 0 : mc.level.getEntitiesOfClass(UccelloEntity.class, mc.player.getBoundingBox().inflate(80), UccelloEntity::gull).size();
			ctx.check(seen >= 3, "the client sees them: " + seen);
			ctx.screenshot("107-gabbiani-al-porto");
			return true;
		});
	}
}
