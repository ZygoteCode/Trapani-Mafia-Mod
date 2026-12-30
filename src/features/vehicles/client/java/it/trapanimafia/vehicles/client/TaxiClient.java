package it.trapanimafia.vehicles.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.phone.client.PhoneScreen;
import it.trapanimafia.vehicles.TaxiService;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.net.TaxiPayloads;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Client side of the taxis: the "Taxi" phone app (and its autotest). */
public final class TaxiClient {
	static volatile TaxiPayloads.View view = new TaxiPayloads.View("none", "", 0, 0, List.of());

	private TaxiClient() {
	}

	static void init() {
		ClientPlayNetworking.registerGlobalReceiver(TaxiPayloads.View.TYPE, (payload, context) -> view = payload);
		PhoneApps.register(new TaxiApp());
		registerAutotest();
	}

	static void request(String action, String id) {
		if (ClientPlayNetworking.canSend(TaxiPayloads.Request.TYPE)) {
			ClientPlayNetworking.send(new TaxiPayloads.Request(action, id));
		}
	}

	private static Component label(String label) {
		return label.startsWith("trapani_mafia.") ? Component.translatable(label) : Component.literal(label);
	}

	/** Where to go, with the estimated fare, and the state of the ride. */
	static final class TaxiApp implements PhoneApps.App {
		private record Button(int x0, int y0, int x1, int y1, String action, String id) {
		}

		private final List<Button> buttons = new ArrayList<>();

		public String id() { return "taxi"; }
		public Component name() { return Component.translatable("trapani_mafia.phone.app.taxi"); }
		public int color() { return 0xFFE8B923; }
		public String glyph() { return "Taxi"; }
		public int order() { return 52; }

		@Override
		public void onOpen() {
			request("aggiorna", "");
		}

		@Override
		public boolean click(double x, double y) {
			for (Button b : List.copyOf(buttons)) {
				if (x >= b.x0 && x < b.x1 && y >= b.y0 && y < b.y1) {
					request(b.action, b.id);
					return true;
				}
			}
			return false;
		}

		@Override
		public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
			buttons.clear();
			int start = y;
			TaxiPayloads.View v = view;
			Component status = switch (v.phase()) {
				case "coda" -> Component.translatable("trapani_mafia.taxi.app.coda", v.distance());
				case "dispatch" -> Component.translatable("trapani_mafia.taxi.app.dispatch");
				case "coming" -> Component.translatable("trapani_mafia.taxi.app.coming", v.distance());
				case "waiting" -> Component.translatable("trapani_mafia.taxi.app.waiting", v.distance());
				case "riding" -> Component.translatable("trapani_mafia.taxi.app.riding", label(v.destination()));
				case "leaving" -> Component.translatable("trapani_mafia.taxi.app.leaving");
				default -> Component.translatable("trapani_mafia.taxi.app.none");
			};
			y = wrap(g, font, status, x, y, w, 0xFF20242B);
			if (v.phase().equals("riding")) {
				it.trapanimafia.client.Talianu.text(g, font, Component.translatable("trapani_mafia.taxi.app.meter", Money.format(v.meterCents())).withStyle(ChatFormatting.BOLD),
						x, y, 0xFF2E7D32, false);
				y += 12;
			}
			if (v.phase().equals("coda") || v.phase().equals("dispatch") || v.phase().equals("coming") || v.phase().equals("waiting")) {
				y = button(g, font, x, y + 2, w, Component.translatable("trapani_mafia.taxi.app.cancel"), "annulla", "", start, 0xFF9C3B33);
			}
			if (!v.phase().equals("none") && !v.phase().equals("leaving")) {
				return y - start;
			}
			y += 4;
			it.trapanimafia.client.Talianu.text(g, font, Component.translatable("trapani_mafia.taxi.app.where").withStyle(ChatFormatting.BOLD), x, y, 0xFF20242B, false);
			y += 12;
			for (TaxiPayloads.Option o : v.options()) {
				int top = y;
				y = wrap(g, font, label(o.label()).copy().withStyle(ChatFormatting.BOLD), x + 2, y + 2, w - 4, 0xFF20242B);
				it.trapanimafia.client.Talianu.text(g, font, Component.translatable("trapani_mafia.taxi.app.estimate", Money.format(o.estimateCents())), x + 2, y, 0xFF4A5260, false);
				y += 12;
				buttons.add(new Button(0, top - start, w, y - start, "chiama", o.id()));
				g.fill(x, y, x + w, y + 1, 0xFFDDD6C8);
				y += 3;
			}
			return y - start;
		}

		private int button(GuiGraphicsExtractor g, Font font, int x, int y, int w, Component label, String action, String id, int origin, int color) {
			g.fill(x, y, x + w, y + 12, color);
			g.centeredText(font, label, x + w / 2, y + 2, 0xFFFFFFFF);
			it.trapanimafia.client.Talianu.hover(g, font, label, x, y, w, 12);
			buttons.add(new Button(0, y - origin, w, y - origin + 12, action, id)); // as wide as the app
			return y + 14;
		}

		/** A wrapped text; with the Sicilian language the Italian shows on hover or under it (IT chip). @return the next y */
		private static int wrap(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color) {
			return y + it.trapanimafia.client.Talianu.wrap(g, font, text, x, y, w, color, 0xFF6B7380);
		}
	}

	// ------------------------------------------------------------------ autotest

	private static it.trapanimafia.world.signals.SignalPlan.Signal signal;
	private static String destinationId;
	private static int[] destinationAt;
	private static long cashBefore;

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void registerAutotest() {
		List<Step> steps = new ArrayList<>();
		// on foot in Via Fardella, in the morning, with money in the pocket
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				p.stopRiding();
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 3000");
				int[] at = CityRepository.get().streetMidpoint("Via Giovanbattista Fardella");
				if (at != null) {
					p.teleportTo(TrapaniWorld.level(s), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(), 0f, 0f, true);
				}
				EconomyService.earn(p, 50_000, false, "trapani_mafia.ledger.salary", "test");
				cashBefore = EconomyService.wallet(p).total();
				// a destination a few hundred metres away
				var dest = TaxiService.destinations(p).stream()
						.filter(d -> {
							double dist = Math.hypot(d.x() - p.getX(), d.z() - p.getZ());
							return dist > 150 && dist < 600;
						})
						.min(Comparator.comparingDouble(d -> Math.hypot(d.x() - p.getX(), d.z() - p.getZ())))
						.orElse(null);
				ctx.check(dest != null, "a taxi destination a few hundred metres away: " + (dest == null ? "none"
						: dest.label() + String.format(" (%.0f blocks as the crow flies)", Math.hypot(dest.x() - p.getX(), dest.z() - p.getZ()))));
				destinationId = dest == null ? null : dest.id();
				destinationAt = dest == null ? null : new int[]{dest.x(), dest.z()};
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200)); // the streets round about have to be there, for a taxi to come along them
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(new PhoneScreen());
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			if (ctx.mc.gui.screen() instanceof PhoneScreen phone) {
				phone.open(PhoneApps.apps().stream().filter(a -> a.id().equals("taxi")).findFirst().orElseThrow());
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.check(view.options().size() >= 5, "the Taxi app lists destinations with fares: " + view.options().size());
			ctx.screenshot("37-telefono-taxi");
			if (destinationId != null) {
				request("chiama", destinationId);
			}
			ctx.mc.gui.setScreen(null);
			return true;
		});
		// the taxi comes along the streets
		steps.add(ctx -> {
			TaxiService.Phase[] phase = new TaxiService.Phase[1];
			ctx.onServer(s -> phase[0] = TaxiService.phase(player(s).getUUID()));
			if (phase[0] == TaxiService.Phase.WAITING) {
				ctx.log("taxi arrived after " + ctx.stepTicks + " ticks");
				return true;
			}
			// the call travels to the server first: no ride yet during the first ticks is normal
			if ((phase[0] == null && ctx.stepTicks > 60) || ctx.stepTicks > 1800) {
				ctx.check(false, "the taxi arrives (phase " + phase[0] + " after " + ctx.stepTicks + " ticks)");
				return true;
			}
			return false;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				VehicleEntity taxi = TaxiService.taxiOf(p.getUUID());
				ctx.check(taxi != null && taxi.isTaxi() && taxi.distanceTo(p) < 60, "the taxi waits near the player"
						+ (taxi == null ? "" : String.format(": %.0f blocks", taxi.distanceTo(p))));
				if (taxi != null) {
					float yaw = (float) Math.toDegrees(Math.atan2(-(taxi.getX() - p.getX()), taxi.getZ() - p.getZ()));
					p.teleportTo(TrapaniWorld.level(s), p.getX(), p.getY(), p.getZ(), Set.of(), yaw, 12f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.screenshot("38-taxi-arrivato");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				VehicleEntity taxi = TaxiService.taxiOf(p.getUUID());
				if (taxi != null) {
					// the right click on the taxi
					taxi.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND, taxi.position());
				}
				ctx.check(taxi != null && taxi.hasPassenger(p), "the player gets into the taxi");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(120));
		steps.add(ctx -> {
			ctx.screenshot("39-in-taxi");
			return true;
		});
		// the ride, until the driver says we are there (a kilometre across town with traffic lights can take
		// more than the two minutes allowed to one autotest step, so the wait spans two steps)
		for (int part = 0; part < 2; part++) {
			boolean lastPart = part == 1;
			steps.add(ctx -> {
				TaxiService.Phase[] phase = new TaxiService.Phase[1];
				String[] state = new String[1];
				ctx.onServer(s -> {
					phase[0] = TaxiService.phase(player(s).getUUID());
					state[0] = TaxiService.describe(player(s).getUUID());
				});
				if (ctx.stepTicks % 200 == 0) {
					ctx.log("taxi ride: " + state[0]);
				}
				if (phase[0] == TaxiService.Phase.LEAVING || phase[0] == null) {
					ctx.log("ride over (" + state[0] + ")");
					return true;
				}
				if (ctx.stepTicks > 2300) {
					if (lastPart) {
						ctx.check(false, "the taxi reaches the destination (still " + state[0] + ")");
					}
					return true;
				}
				return false;
			});
		}
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ctx.check(!p.isPassenger(), "the passenger gets out at the end of the ride");
				if (destinationAt != null) {
					double d = Math.hypot(p.getX() - destinationAt[0], p.getZ() - destinationAt[1]);
					ctx.check(d < 45, String.format("the taxi stops at the destination: %.0f blocks from it", d));
				}
				long paid = cashBefore - EconomyService.wallet(p).total();
				ctx.check(paid > TaxiService.BASE_CENTS, "the metered fare is paid: " + Money.format(paid));
			});
			return true;
		});
		// a traffic light at a real OpenStreetMap position, its lamps following the phases
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				var signals = it.trapanimafia.vehicles.TrafficLights.signals();
				ctx.check(signals.size() >= 5, "traffic lights from OpenStreetMap: " + signals.size());
				signal = signals.stream().min(Comparator.comparingDouble(x -> Math.hypot(x.poleX() - p.getX(), x.poleZ() - p.getZ()))).orElse(null);
				if (signal != null) {
					// in the middle of the street, a few metres before the light, looking at the pole
					double ax = signal.x() + 0.5 - signal.headX() * 9, az = signal.z() + 0.5 - signal.headZ() * 9;
					float yaw = (float) Math.toDegrees(Math.atan2(-(signal.poleX() + 0.5 - ax), signal.poleZ() + 0.5 - az));
					p.teleportTo(TrapaniWorld.level(s), ax, it.trapanimafia.world.CityTerrain.standY(ax, az), az, Set.of(), yaw, -8f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.screenshot("40-semaforo");
			ctx.onServer(s -> {
				if (signal == null) {
					return;
				}
				var level = TrapaniWorld.level(s);
				var foot = it.trapanimafia.vehicles.TrafficLights.foot(signal);
				var pole = level.getBlockState(foot);
				boolean stands = pole.getBlock() instanceof it.trapanimafia.arredi.SemaforoBlock;
				ctx.check(stands, "the traffic light stands on the sidewalk: " + pole.getBlock().getName().getString());
				String shown = stands ? pole.getValue(it.trapanimafia.arredi.SemaforoBlock.LUCE).getSerializedName() : "";
				long seconds = level.getGameTime() / 20;
				ctx.check(stands && !shown.equals("spento"), "one lamp lit (" + shown + "), the plan says " + it.trapanimafia.world.signals.SignalPlan.lamp(signal, seconds));
				// the zebra crossing nearest to the player, painted on the asphalt
				ServerPlayer p = player(s);
				CityRepository.Loaded city = CityRepository.get();
				var crossing = it.trapanimafia.world.signals.Crossings.of(city.data(), city.index()).stream()
						.min(Comparator.comparingDouble(c -> Math.hypot(c.x() - p.getX(), c.z() - p.getZ()))).orElse(null);
				ctx.check(crossing != null, "zebra crossings from OpenStreetMap");
				if (crossing != null && level.getChunkSource().getChunkNow((int) Math.floor(crossing.x()) >> 4, (int) Math.floor(crossing.z()) >> 4) != null) {
					int white = 0;
					for (int dx = -6; dx <= 6; dx++) {
						for (int dz = -6; dz <= 6; dz++) {
							int x = (int) Math.floor(crossing.x()) + dx, z = (int) Math.floor(crossing.z()) + dz;
							if (level.getBlockState(new net.minecraft.core.BlockPos(x, it.trapanimafia.world.CityTerrain.streetStandY(x, z), z)).is(it.trapanimafia.world.Materiali.STRISCIA_BIANCA)) {
								white++;
							}
						}
					}
					ctx.check(white >= 2, String.format("white stripes of the zebra crossing %.0f blocks away: %d", Math.hypot(crossing.x() - p.getX(), crossing.z() - p.getZ()), white));
				}
			});
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
