package it.trapanimafia.civic.client;

import it.trapanimafia.civic.CivicData;
import it.trapanimafia.civic.CivicFeature;
import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Client entrypoint of the civic feature (only the autotest): a confiscated building gets its plaque and volunteers. */
public final class CivicClient implements ClientModInitializer {
	private static CivicData.Confiscation confiscation;
	/** The calls for projects as the server last sent them. */
	static volatile CivicFeature.Calls calls = new CivicFeature.Calls(List.of());

	static void request(String action, int id, String use) {
		if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(CivicFeature.CallAction.TYPE)) {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new CivicFeature.CallAction(action, id, use));
		}
	}

	/** "Comune": the open calls for projects for the confiscated buildings, and the buildings already given back. */
	private static CivicFeature.ViabilitaRighe viabilita = new CivicFeature.ViabilitaRighe(List.of());

	/** The «Viabilità» app (phase 19 [UL-13]): what the town knows of the streets here and now, asked for on opening. */
	static final class ViabilitaApp implements it.trapanimafia.phone.client.PhoneApps.App {
		public String id() { return "viabilita"; }
		public net.minecraft.network.chat.Component name() { return net.minecraft.network.chat.Component.translatable("trapani_mafia.phone.app.viabilita"); }
		public int color() { return 0xFF1F4E9C; }
		public String glyph() { return "Via"; }
		public int order() { return 63; }

		@Override
		public void onOpen() {
			request("viabilita", 0, "");
		}

		@Override
		public int render(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, int x, int y, int w, int h, int scroll) {
			int start = y;
			y = ComuneApp.wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.viabilita.titolo").withStyle(net.minecraft.ChatFormatting.BOLD), x, y, w, 0xFF20242B);
			y += 3;
			for (CivicFeature.Riga r : viabilita.righe()) {
				Object[] args = r.args().stream().map(a -> a.startsWith("trapani_mafia.") ? (Object) net.minecraft.network.chat.Component.translatable(a) : a).toArray();
				int colour = r.key().contains(".ordinanza.") || r.key().contains("_ora") || r.key().contains("blackout") || r.key().contains("_no") ? 0xFFA33A2B
						: r.key().contains("traffico.intenso") ? 0xFF8C5A2B : 0xFF2E4A6B;
				g.fill(x, y + 3, x + 3, y + 6, colour);
				y = ComuneApp.wrap(g, font, net.minecraft.network.chat.Component.translatable(r.key(), args), x + 6, y, w - 6, colour);
				y += 3;
			}
			return y - start;
		}
	}

	static final class ComuneApp implements it.trapanimafia.phone.client.PhoneApps.App {
		private record Button(int x0, int y0, int x1, int y1, int id, String use) {
		}

		private final List<Button> buttons = new ArrayList<>();

		public String id() { return "comune"; }
		public net.minecraft.network.chat.Component name() { return net.minecraft.network.chat.Component.translatable("trapani_mafia.phone.app.comune"); }
		public int color() { return 0xFF2E7D4F; }
		public String glyph() { return "Com"; }
		public int order() { return 62; }

		@Override
		public void onOpen() {
			request("aggiorna", 0, "");
		}

		@Override
		public boolean click(double x, double y) {
			for (Button b : List.copyOf(buttons)) {
				if (x >= b.x0 && x < b.x1 && y >= b.y0 && y < b.y1) {
					request("proponi", b.id, b.use);
					return true;
				}
			}
			return false;
		}

		@Override
		public int render(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, int x, int y, int w, int h, int scroll) {
			buttons.clear();
			int start = y;
			y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.title").withStyle(net.minecraft.ChatFormatting.BOLD), x, y, w, 0xFF20242B);
			y += 2;
			List<CivicFeature.Call> list = calls.calls();
			if (list.stream().noneMatch(c -> c.phase().equals("bando"))) {
				y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.none"), x, y, w, 0xFF6B7380);
				y += 4;
			}
			boolean young = false;
			for (CivicFeature.Call c : list) {
				if (c.phase().equals("commissione")) {
					y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.commissione", c.tallies()).withStyle(net.minecraft.ChatFormatting.BOLD), x, y, w, 0xFFA33A2B);
					y += 4;
					continue;
				}
				if (c.phase().equals("bilancio")) {
					y += 4;
					y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.bilancio.titolo").withStyle(net.minecraft.ChatFormatting.BOLD), x, y, w, 0xFF20242B);
					long total = 0;
					for (String part : c.tallies().split(";")) {
						String[] kv = part.split("=", 2);
						if (kv.length < 2) {
							continue;
						}
						long cents = Long.parseLong(kv[1]);
						total += cents;
						String amount = (cents >= 0 ? "+" : "−") + it.trapanimafia.economy.Money.format(Math.abs(cents));
						g.text(font, amount, x + w - font.width(amount), y, cents >= 0 ? 0xFF2E7D4F : 0xFFA33A2B, false);
						y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.bilancio." + kv[0]), x, y, w - font.width(amount) - 6, 0xFF4A5260);
					}
					String saldo = (total >= 0 ? "+" : "−") + it.trapanimafia.economy.Money.format(Math.abs(total));
					g.text(font, saldo, x + w - font.width(saldo), y, total >= 0 ? 0xFF2E7D4F : 0xFFA33A2B, false);
					y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.bilancio.saldo").withStyle(net.minecraft.ChatFormatting.BOLD), x, y, w - font.width(saldo) - 6, 0xFF20242B);
					y += 2;
					continue;
				}
				if (c.phase().equals("giovani")) {
					if (!young) {
						young = true;
						y += 4;
						y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.giovani").withStyle(net.minecraft.ChatFormatting.BOLD), x, y, w, 0xFF20242B);
					}
					String[] t = c.tallies().split("/");
					int colour = t[0].equals("alto") ? 0xFFA33A2B : t[0].equals("medio") ? 0xFF8C5A2B : 0xFF2E7D4F;
					y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.giovani_riga", net.minecraft.network.chat.Component.translatable(c.label()),
							net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.rischio." + t[0]), t.length > 1 ? t[1] : "0"), x, y, w, colour);
					continue;
				}
				if (c.phase().equals("sostegno")) {
					String[] t = c.tallies().split("/");
					y += 4;
					y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.free_shops").withStyle(net.minecraft.ChatFormatting.BOLD), x, y, w, 0xFF2E7D4F);
					y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.support", t[0], t.length > 1 ? t[1] : "?"), x, y, w, 0xFF4A5260);
					y += 2;
					continue;
				}
				if (c.phase().equals("libero")) {
					y = wrap(g, font, net.minecraft.network.chat.Component.literal("• ").append(c.label().startsWith("trapani_mafia.")
							? net.minecraft.network.chat.Component.translatable(c.label()) : net.minecraft.network.chat.Component.literal(c.label())), x, y, w, 0xFF20242B);
					continue;
				}
				y = wrap(g, font, (c.label().startsWith("trapani_mafia.") ? net.minecraft.network.chat.Component.translatable(c.label()) : net.minecraft.network.chat.Component.literal(c.label())).withStyle(net.minecraft.ChatFormatting.BOLD), x, y, w, 0xFF20242B);
				if (c.phase().equals("bando")) {
					y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.open_call"), x, y, w, 0xFF2E7D4F);
					if (c.use().equals("abbandono")) {
						y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.abandoned"), x, y, w, 0xFFA33A2B);
					}
					StringBuilder t = new StringBuilder();
					for (String part : c.tallies().split(";")) {
						String[] kv = part.split("=");
						if (kv.length == 2) {
							if (!t.isEmpty()) {
								t.append(", ");
							}
							t.append(net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.short." + kv[0]).getString()).append(' ').append(kv[1]);
						}
					}
					y = wrap(g, font, t.isEmpty() ? net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.no_proposals")
							: net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.proposals", t.toString()), x, y, w, 0xFF4A5260);
					if (!c.mine().isEmpty()) {
						y = wrap(g, font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.app.done"), x, y, w, 0xFF8C5A2B);
					} else {
						int bw = (w - 4) / 2;
						for (int i = 0; i < CivicFeature.CALL_USES.size(); i++) {
							String use = CivicFeature.CALL_USES.get(i);
							int bx = x + (i % 2) * (bw + 4), by = y + (i / 2) * 14;
							g.fill(bx, by, bx + bw, by + 12, 0xFF2E7D4F);
							g.centeredText(font, net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.short." + use), bx + bw / 2, by + 2, 0xFFFFFFFF);
							buttons.add(new Button(bx - x, by - start, bx - x + bw, by - start + 12, c.id(), use));
						}
						y += (CivicFeature.CALL_USES.size() + 1) / 2 * 14 + 2;
					}
				} else {
					String key = "trapani_mafia.civic.app.phase." + c.phase();
					y = wrap(g, font, net.minecraft.network.chat.Component.translatable(key,
							net.minecraft.network.chat.Component.translatable("trapani_mafia.civic.short." + c.use())), x, y, w, 0xFF4A5260);
				}
				g.fill(x, y + 2, x + w, y + 3, 0xFFDDD6C8);
				y += 6;
			}
			return y - start;
		}

		/** A wrapped text; with the Sicilian language the Italian shows on hover or under it (IT chip). @return the next y */
		static int wrap(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, net.minecraft.network.chat.Component text,
								int x, int y, int w, int color) {
			return y + it.trapanimafia.client.Talianu.wrap(g, font, text, x, y, w, color, 0xFF6B7380);
		}
	}

	private static CivicData.Confiscation phased;

	/** The sign by the door in front of a confiscated building, or "". */
	private static String signAt(ServerLevel level, CivicData.Confiscation c) {
		BlockPos at = signPos(level, c);
		return at == null ? "" : words(level, at);
	}

	/** Where the sign of a confiscated building stands, or the plaque of marble on its wall; null for none. */
	private static BlockPos signPos(ServerLevel level, CivicData.Confiscation c) {
		int y = it.trapanimafia.world.CityTerrain.standY(c.x(), c.z());
		BlockPos found = null;
		for (BlockPos pos : BlockPos.betweenClosed(c.x() - 5, y - 3, c.z() - 5, c.x() + 5, y + 4, c.z() + 5)) {
			if (!words(level, pos).isEmpty() && (found == null || pos.distSqr(new BlockPos(c.x(), y, c.z())) < found.distSqr(new BlockPos(c.x(), y, c.z())))) {
				found = pos.immutable();
			}
		}
		return found;
	}

	/** What is written there, on a sign of the game or on the plaque of a property given back. */
	private static String words(ServerLevel level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
			return String.join(" ", sign.getText(SignTextSlot.FRONT).getMessages(false).stream().map(m -> m.getString()).toList()).trim();
		}
		return level.getBlockEntity(pos) instanceof it.trapanimafia.arredi.ScrittaEntity plaque && level.getBlockState(pos).is(it.trapanimafia.arredi.ArrediInterni.all().get("targa_restituita"))
				? String.join(" ", plaque.lines()) : "";
	}

	private static int scaffolding(ServerLevel level, CivicData.Confiscation c) {
		int n = 0;
		int y = it.trapanimafia.world.CityTerrain.standY(c.x(), c.z());
		for (BlockPos pos : BlockPos.betweenClosed(c.x() - 2, y - 3, c.z() - 2, c.x() + 2, y + 5, c.z() + 2)) {
			if (level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.SCAFFOLDING)) {
				n++;
			}
		}
		return n;
	}

	/** The real phases, one game day each: seals, call for projects, works with scaffolding, opening. */
	private static void addPhases(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				int[] at = CityRepository.get().streetMidpoint("Via Torrearsa");
				if (at != null) {
					p.teleportTo(TrapaniWorld.level(s), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(), 0f, 0f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani confisca fasi");
				var all = CivicFeature.data(s).confiscations();
				phased = all.isEmpty() ? null : all.getLast();
				ctx.check(phased != null && !phased.assigned(), "a seizure that will go through the real phases: " + (phased == null ? "-" : phased.label()
						+ ", for the neighbourhood: " + phased.use()));
				if (phased != null) {
					p.teleportTo(TrapaniWorld.level(s), phased.x() + 0.5, it.trapanimafia.world.CityTerrain.standY(phased.x() + 0.5, phased.z() + 4.5), phased.z() + 4.5, Set.of(), 180f, 10f, true);
				}
			});
			return true;
		});
		String[][] expected = {{"SOTTO SEQUESTRO", "seals and a judicial administrator"}, {"BENE CONFISCATO Bando", "the Comune's call for projects"},
				{"LAVORI IN CORSO", "the works"}, {"BENE CONFISCATO restituito", "the opening"}};
		for (int k = 0; k < expected.length; k++) {
			final int phase = k;
			if (k > 0) {
				steps.add(ctx -> {
					ctx.onServer(s -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "time add 24000"));
					return true;
				});
			}
			steps.add(ClientAutotest.waitTicks(130));
			steps.add(ctx -> {
				ctx.onServer(s -> {
					if (phased == null) {
						return;
					}
					ServerLevel level = TrapaniWorld.level(s);
					String text = signAt(level, phased);
					ctx.check(text.startsWith(expected[phase][0]), "phase " + (phase + 1) + ", " + expected[phase][1] + ": " + (text.isEmpty() ? "(no sign)" : text));
					int scaffold = scaffolding(level, phased);
					if (phase == 2) {
						ctx.check(scaffold >= 2, "scaffolding by the door during the works: " + scaffold);
					} else if (phase == 3) {
						ctx.check(scaffold == 0, "the scaffolding comes down at the opening");
					}
				});
				return true;
			});
			if (k == 1) {
				// the call for projects in the Comune's app: the player proposes a library
				steps.add(ctx -> {
					ctx.mc.gui.setScreen(new it.trapanimafia.phone.client.PhoneScreen());
					return true;
				});
				steps.add(ClientAutotest.waitTicks(5));
				steps.add(ctx -> {
					if (ctx.mc.gui.screen() instanceof it.trapanimafia.phone.client.PhoneScreen phone) {
						phone.open(it.trapanimafia.phone.client.PhoneApps.apps().stream().filter(a -> a.id().equals("comune")).findFirst().orElseThrow());
					}
					return true;
				});
				steps.add(ClientAutotest.waitTicks(20));
				steps.add(ctx -> {
					// there may be others: an investigation of before has had something seized too
					var open = calls.calls().stream().filter(c -> c.phase().equals("bando") && (phased == null || c.id() == phased.id())).toList();
					ctx.check(!open.isEmpty(), "the Comune's app lists the open call for projects: " + open.stream().map(CivicFeature.Call::label).toList());
					ctx.screenshot("53-app-comune-bando");
					if (!open.isEmpty()) {
						request("proponi", open.getFirst().id(), "biblioteca");
					}
					return true;
				});
				steps.add(ClientAutotest.waitTicks(20));
				steps.add(ctx -> {
					ctx.onServer(s -> {
						var now = CivicFeature.data(s).confiscations().stream().filter(c -> phased != null && c.id() == phased.id()).findFirst().orElse(null);
						ctx.check(now != null && now.proposals().getOrDefault("biblioteca", 0) == 1, "the player's proposal is in the call: "
								+ (now == null ? "-" : now.proposals()));
					});
					ctx.mc.gui.setScreen(null);
					return true;
				});
			}
			if (k == 2) {
				steps.add(ctx -> {
					ctx.onServer(s -> {
						var now = CivicFeature.data(s).confiscations().stream().filter(c -> phased != null && c.id() == phased.id()).findFirst().orElse(null);
						ctx.check(now != null && now.decided() && now.use().equals("biblioteca"), "the call closes with the works: the proposal wins ("
								+ (now == null ? "-" : now.use()) + ")");
					});
					ctx.screenshot("49-cantiere-bene-confiscato");
					return true;
				});
			}
		}
	}

	private static long reportTime = -1;
	private static CivicFeature.ReportCase report;
	private static int keeperEntity = -1;
	/** Where the walk to the courthouse ends, and the chunks held loaded meanwhile. */
	private static double[] courtSpot;
	private static final java.util.List<int[]> forced = new java.util.ArrayList<>();

	/** A free cell of the street within three blocks of the door (x, z): {x, z} of its centre. */
	private static double[] standNear(ServerLevel level, int x, int z) {
		for (int r = 1; r <= 3; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					BlockPos p = new BlockPos(x + dx, it.trapanimafia.world.CityTerrain.standY(x + dx, z + dz), z + dz);
					if (Math.max(Math.abs(dx), Math.abs(dz)) == r && level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
							&& !level.getBlockState(p.below()).isAir()) {
						return new double[]{p.getX() + 0.5, p.getZ() + 0.5};
					}
				}
			}
		}
		return new double[]{x + 0.5, z + 0.5};
	}

	private static void time(MinecraftServer s, long ticks) {
		s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "time set " + ticks);
	}

	/**
	 * Accompanying those who report: the organisations try a shop, the shopkeeper reports it, the association calls
	 * the town; a purchase and a visit support them and, on the day of the hearing, the player walks them to the
	 * courthouse and the report is confirmed. A second report without support is withdrawn and the shop leaves the
	 * committee. The clock goes back where it was at the end.
	 */
	private static void addAntiracket(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				reportTime = s.overworld().getOverworldClockTime();
				report = CivicFeature.reportAttempt(s);
				ctx.check(report != null, "the organisations try a shop and the shopkeeper reports it");
				if (report == null) {
					return;
				}
				ctx.check(report.outcome().isEmpty() && report.support() == 1 && CivicFeature.committeeMember(report.shop()),
						"the case opens with the association beside the shopkeeper, and the shop joins the committee");
				it.trapanimafia.core.TrapaniEvents.PURCHASE_MADE.invoker().onPurchase(p, report.shop(), 250);
				it.trapanimafia.core.TrapaniEvents.PURCHASE_MADE.invoker().onPurchase(p, report.shop(), 250);
				ctx.check(CivicFeature.reportCase(s, report.id()).support() == 2, "shopping there supports the report, once a day: "
						+ CivicFeature.reportCase(s, report.id()).support());
				// ten in the morning of the hearing, at the shop
				time(s, report.hearing() * 24000L + 4000L);
				var poi = CityRepository.get().data().pois().stream().filter(x -> x.osmRef() == report.shop()).findFirst().orElse(null);
				if (poi != null) {
					p.teleportTo(TrapaniWorld.level(s), poi.blockX() + 0.5, it.trapanimafia.world.CityTerrain.standY(poi.blockX() + 0.5, poi.blockZ() + 0.5), poi.blockZ() + 0.5, Set.of(), 0f, 0f, true);
				}
			});
			return true;
		});
		// time for the citizens of the street to come out: the shopkeeper is at work in the morning
		steps.add(ClientAutotest.waitTicks(120));
		steps.add(ctx -> {
			if (report == null) {
				return true;
			}
			var phone = ctx.mc.player.getAttached(it.trapanimafia.phone.PhoneFeature.PHONE);
			ctx.check(phone != null && phone.messages().stream().anyMatch(m -> m.senderKey().equals("antiracket")),
					"the antiracket association asks the town to stand by whoever reported");
			ctx.onServer(s -> {
				// the association's round: on the morning of the hearing whoever reported waits by the shop door
				CivicFeature.reportTick(s);
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				var npc = it.trapanimafia.residents.ResidentsFeature.director().entityOf(report.keeper());
				keeperEntity = -1;
				ctx.check(npc != null, "on the morning of the hearing whoever reported waits by the shop");
				if (npc == null) {
					return;
				}
				keeperEntity = npc.getId();
				npc.setNoAi(true);
				var front = npc.position().add(npc.getLookAngle().scale(2.2));
				p.teleportTo(p.level(), front.x, npc.getY(), front.z, Set.of(), npc.getYRot() + 180f, 10f, true);
				it.trapanimafia.residents.ResidentHooks.fireInteract(p, npc, npc.resident());
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			if (report == null || keeperEntity < 0) {
				return true;
			}
			if (ctx.mc.gui.screen() instanceof it.trapanimafia.dialogue.client.DialogueScreen d) {
				var ids = d.view().options().stream().map(o -> o.id()).toList();
				ctx.check(ids.contains("antiracket_visita") && ids.contains("antiracket_accompagna"),
						"the shopkeeper who reported: «the town is with you» and, on the day, the walk to the courthouse: " + ids);
				ctx.screenshot("61-accompagnare-chi-denuncia");
			} else {
				ctx.fail("no conversation with the shopkeeper who reported");
			}
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
					new it.trapanimafia.dialogue.net.DialoguePayloads.Choice(keeperEntity, "antiracket_visita"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			if (report == null || keeperEntity < 0) {
				return true;
			}
			ctx.onServer(s -> ctx.check(CivicFeature.reportCase(s, report.id()).support() == 3, "a word in the shop supports the report too: "
					+ CivicFeature.reportCase(s, report.id()).support()));
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
					new it.trapanimafia.dialogue.net.DialoguePayloads.Choice(keeperEntity, "antiracket_accompagna"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			if (report == null) {
				return true;
			}
			ctx.onServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				if (keeperEntity >= 0 && p.level().getEntity(keeperEntity) instanceof it.trapanimafia.residents.entity.CittadinoEntity npc) {
					ctx.check(npc.following() == p, "the shopkeeper walks after the player");
					npc.setNoAi(false);
					// the walk itself is the citizens' ordinary following: here both arrive at the courthouse door, together,
					// because a citizen left far from every player goes away; the chunk of the door is loaded first
					int[] door = CivicFeature.courtDoor(npc.getBlockX(), npc.getBlockZ());
					ctx.check(door != null, "a courthouse in the city data");
					if (door != null) {
						ServerLevel city = TrapaniWorld.level(s);
						courtSpot = standNear(city, door[0], door[1]);
						forced.clear();
						forced.add(new int[]{(int) Math.floor(courtSpot[0]) >> 4, (int) Math.floor(courtSpot[1]) >> 4});
						for (int[] c : forced) {
							city.setChunkForced(c[0], c[1], true);
						}
					}
				} else {
					// without the shopkeeper at hand: another purchase on the day of the hearing
					it.trapanimafia.core.TrapaniEvents.PURCHASE_MADE.invoker().onPurchase(p, report.shop(), 250);
					time(s, report.hearing() * 24000L + 8000L);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(ctx -> {
			if (report == null || courtSpot == null) {
				return true;
			}
			ctx.onServer(s -> {
				ServerLevel city = TrapaniWorld.level(s);
				BlockPos at = BlockPos.containing(courtSpot[0], it.trapanimafia.world.CityTerrain.standY(courtSpot[0], courtSpot[1]), courtSpot[1]);
				if (keeperEntity >= 0 && city.getEntity(keeperEntity) instanceof it.trapanimafia.residents.entity.CittadinoEntity npc) {
					ctx.check(city.isPositionEntityTicking(at), "the chunk of the courthouse door is loaded and ticking before the two arrive");
					s.getPlayerList().getPlayers().getFirst().teleportTo(city, courtSpot[0], at.getY(), courtSpot[1], Set.of(), 0f, 0f, true);
					npc.teleportTo(courtSpot[0], at.getY(), courtSpot[1]);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			if (report == null) {
				return true;
			}
			ctx.onServer(s -> {
				ServerLevel forcedLevel = TrapaniWorld.level(s);
				for (int[] c : forced) {
					forcedLevel.setChunkForced(c[0], c[1], false);
				}
				forced.clear();
				courtSpot = null;
				CivicFeature.reportTick(s);
				CivicFeature.ReportCase now = CivicFeature.reportCase(s, report.id());
				ctx.check("confermata".equals(now.outcome()), "the report is confirmed" + (keeperEntity >= 0 ? " at the courthouse door" : "")
						+ ": " + now.outcome());
				long day = it.trapanimafia.residents.sim.RoutinePlanner.day(s.overworld().getOverworldClockTime());
				ctx.check(it.trapanimafia.phone.NewsDesk.headlines(day, 0).contains("trapani_mafia.news.special.denuncia_confermata"),
						"the Gazzetta della Falce tells the confirmed report, with no names");
				// a second report nobody supports
				CivicFeature.ReportCase alone = CivicFeature.reportAttempt(s);
				ctx.check(alone != null, "a second shop is tried and reports it");
				if (alone != null) {
					time(s, alone.hearing() * 24000L + 8000L);
					CivicFeature.reportTick(s);
					CivicFeature.ReportCase after = CivicFeature.reportCase(s, alone.id());
					ctx.check("ritirata".equals(after.outcome()) && !CivicFeature.committeeMember(alone.shop()),
							"left alone, the shopkeeper withdraws the report and the shop leaves the committee: " + after.outcome());
				}
				time(s, reportTime);
			});
			return true;
		});
	}

	private static CivicData.Confiscation idle;
	private static long idleTime = -1;

	/** In the street in front of the door (x, z), a few steps away, looking at it. */
	private static void lookAtDoor(ServerLevel level, ServerPlayer p, int x, int z) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			int k = 0;
			while (k < 4 && level.getBlockState(new BlockPos(x + d.getStepX() * (k + 1), it.trapanimafia.world.CityTerrain.standY(x + d.getStepX() * (k + 1), z + d.getStepZ() * (k + 1)), z + d.getStepZ() * (k + 1))).isAir()
					&& level.getBlockState(new BlockPos(x + d.getStepX() * (k + 1), it.trapanimafia.world.CityTerrain.standY(x + d.getStepX() * (k + 1), z + d.getStepZ() * (k + 1)) + 1, z + d.getStepZ() * (k + 1))).isAir()) {
				k++;
			}
			if (k >= 3) {
				p.teleportTo(level, x + d.getStepX() * k + 0.5, it.trapanimafia.world.CityTerrain.standY(x + d.getStepX() * k + 0.5, z + d.getStepZ() * k + 0.5), z + d.getStepZ() * k + 0.5, Set.of(),
						d.getOpposite().toYRot(), 15f, true);
				return;
			}
		}
		p.teleportTo(level, x + 0.5, it.trapanimafia.world.CityTerrain.standY(x + 0.5, z + 4.5), z + 4.5, Set.of(), 180f, 10f, true);
	}

	private static CivicData.Confiscation now(MinecraftServer s, CivicData.Confiscation c) {
		return c == null ? null : CivicFeature.data(s).confiscations().stream().filter(x -> x.id() == c.id()).findFirst().orElse(null);
	}

	/**
	 * Without projects a confiscated building decays: no proposal at the call, then the call stays open and after
	 * three days the building is abandoned (sign, cobwebs, news, the Comune's app); a late proposal restarts the
	 * works the next day and the building opens.
	 */
	private static void addAbandonment(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				idleTime = s.overworld().getOverworldClockTime();
				int[] at = CityRepository.get().streetMidpoint("Via Giovanbattista Fardella");
				if (at != null) {
					p.teleportTo(TrapaniWorld.level(s), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(), 0f, 0f, true);
				}
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani confisca fasi");
				var all = CivicFeature.data(s).confiscations();
				idle = all.isEmpty() ? null : all.getLast();
				ctx.check(idle != null && idle.proposals().isEmpty() && !idle.assigned(), "a seizure that nobody will propose a project for: "
						+ (idle == null ? "-" : idle.label()));
				if (idle != null) {
					time(s, (idle.seizedDay() + 2 + CivicData.Phase.DECAY_AFTER) * 24000L + 4000L);
					lookAtDoor(TrapaniWorld.level(s), p, idle.x(), idle.z());
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(130));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				if (idle == null) {
					return;
				}
				long day = it.trapanimafia.residents.sim.RoutinePlanner.day(s.overworld().getOverworldClockTime());
				CivicData.Confiscation c = now(s, idle);
				ctx.check(CivicData.Phase.of(c, day) == CivicData.Phase.ABANDONED && !c.assigned(), "three days after the call with no project: abandoned");
				String text = signAt(TrapaniWorld.level(s), c);
				ctx.check(text.startsWith("BENE CONFISCATO in abbandono"), "the sign by the door: " + (text.isEmpty() ? "(no sign)" : text));
				ctx.check(it.trapanimafia.phone.NewsDesk.headlines(day, 0).contains("trapani_mafia.news.special.abbandono"),
						"the Gazzetta della Falce: destinato non vuol dire riutilizzato");
			});
			ctx.screenshot("63-bene-in-abbandono");
			if (idle != null) {
				request("lista", 0, "");
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			if (idle == null) {
				return true;
			}
			ctx.check(calls.calls().stream().anyMatch(c -> c.id() == idle.id() && c.phase().equals("bando") && c.use().equals("abbandono")),
					"the Comune's app shows the abandoned building as a call still open");
			request("proponi", idle.id(), "doposcuola");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				if (idle == null) {
					return;
				}
				CivicData.Confiscation c = now(s, idle);
				ctx.check(c.proposals().getOrDefault("doposcuola", 0) == 1 && c.restartDay() != Long.MIN_VALUE,
						"a late project reopens the call: works from tomorrow");
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "time add 24000");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(130));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				if (idle == null) {
					return;
				}
				CivicData.Confiscation c = now(s, idle);
				String text = signAt(TrapaniWorld.level(s), c);
				ctx.check(c.decided() && c.use().equals("doposcuola") && text.startsWith("LAVORI IN CORSO"),
						"the works start for the after-school club: " + text);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "time add 24000");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(130));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				if (idle == null) {
					return;
				}
				CivicData.Confiscation c = now(s, idle);
				ctx.check(c.assigned(), "and then the building opens");
				time(s, idleTime);
			});
			return true;
		});
	}

	private static int shopsBeforeStickers;
	private static long stickersTime = -1;
	private static BlockPos stickerAt;
	private static Direction stickerFace;

	/**
	 * Stickers at dawn: the town wakes up with black-bordered stickers on the walls, the committee grows, the news
	 * and the citizens talk about it; a shop of the committee hands out a roll and the player puts one up (never on
	 * the cathedral); five days later they come down.
	 */
	private static void addStickers(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				int[] corso = CityRepository.get().streetMidpoint("Corso Vittorio Emanuele");
				if (corso != null) {
					p.teleportTo(TrapaniWorld.level(s), corso[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(corso[0] + 0.5, corso[1] + 0.5), corso[1] + 0.5, Set.of(), 90f, 5f, true);
				}
				stickersTime = s.overworld().getOverworldClockTime();
				shopsBeforeStickers = CivicFeature.committeeShops(s).size();
				CivicFeature.stickersStart(s);
				ctx.check(CivicFeature.committeeShops(s).size() > shopsBeforeStickers, "with the stickers more shops join the committee: "
						+ shopsBeforeStickers + " -> " + CivicFeature.committeeShops(s).size());
				long day = it.trapanimafia.residents.sim.RoutinePlanner.day(stickersTime);
				ctx.check(it.trapanimafia.phone.NewsDesk.headlines(day, 0).contains("trapani_mafia.news.special.adesivi"),
						"the Gazzetta della Falce: the town wakes up covered in stickers");
				ctx.check("adesivi".equals(it.trapanimafia.core.TalkOfTheTown.topic(day)), "the citizens talk about the stickers");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerLevel city = TrapaniWorld.level(s);
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				CivicFeature.stickersTick(s);
				CivicFeature.stickersTick(s);
				List<Long> up = CivicFeature.stickersUp(s);
				long onWalls = up.stream().filter(l -> CivicFeature.isSticker(city, BlockPos.of(l))).count();
				ctx.check(up.size() >= 6 && onWalls == up.size(), "the walls around the player wake up with stickers: " + onWalls + " of " + up.size());
				ctx.check(CivicFeature.stickersRoll(p) && !CivicFeature.stickersRoll(p), "a shop of the committee hands out a roll, once a day");
				net.minecraft.world.item.ItemStack roll = null;
				for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
					if (CivicFeature.isStickerRoll(p.getInventory().getItem(i))) {
						roll = p.getInventory().getItem(i);
					}
				}
				ctx.check(roll != null && roll.getCount() == 16, "the roll is in the inventory: " + (roll == null ? 0 : roll.getCount()));
				// a free wall near the player
				stickerAt = null;
				for (int r = 2; r <= 14 && stickerAt == null && roll != null; r++) {
					for (int dx = -r; dx <= r && stickerAt == null; dx++) {
						for (int dz = -r; dz <= r && stickerAt == null; dz++) {
							BlockPos pos = new BlockPos(p.getBlockX() + dx, it.trapanimafia.world.CityTerrain.standY(p.getBlockX() + dx, p.getBlockZ() + dz) + 1, p.getBlockZ() + dz);
							for (Direction toWall : Direction.Plane.HORIZONTAL) {
								if (CivicFeature.stickerSpot(city, pos, toWall) && CivicFeature.stickerPutUp(p, roll, pos.relative(toWall), toWall.getOpposite())) {
									stickerAt = pos;
									stickerFace = toWall.getOpposite();
									break;
								}
							}
						}
					}
				}
				// in creative mode the roll is not used up, as for any item
				ctx.check(stickerAt != null && CivicFeature.isSticker(city, stickerAt) && (roll.getCount() == 15 || p.getAbilities().instabuild),
						"the player puts up a sticker from the roll: " + stickerAt + ", " + (roll == null ? 0 : roll.getCount()) + " left");
				int[] cathedral = it.trapanimafia.world.CityLocator.landmarkCentroid(CityRepository.get(), it.trapanimafia.world.city.CityEnums.Landmark.CATTEDRALE_SAN_LORENZO);
				ctx.check(cathedral != null && !CivicFeature.stickersAllowedOn(cathedral[0], cathedral[1]), "never on the cathedral");
				if (stickerAt != null) {
					BlockPos eye = stickerAt.relative(stickerFace, 3);
					p.teleportTo(city, eye.getX() + 0.5, it.trapanimafia.world.CityTerrain.standY(eye.getX() + 0.5, eye.getZ() + 0.5), eye.getZ() + 0.5, Set.of(), stickerFace.getOpposite().toYRot(), 8f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.screenshot("62-adesivi-all-alba");
			ctx.onServer(s -> {
				ServerLevel city = TrapaniWorld.level(s);
				long day = it.trapanimafia.residents.sim.RoutinePlanner.day(stickersTime);
				time(s, (day + 5) * 24000L + 4000L);
				int before = CivicFeature.stickersUp(s).size();
				CivicFeature.stickersTick(s);
				ctx.check(CivicFeature.stickersUp(s).size() < before && (stickerAt == null || !CivicFeature.isSticker(city, stickerAt)),
						"five days later the stickers come down: " + before + " -> " + CivicFeature.stickersUp(s).size());
				time(s, stickersTime);
			});
			return true;
		});
	}

	private static int sheets;

	/** After an attempted extortion: white sheets on the balconies of the street, taken down three days later. */
	private static void addSheets(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				int[] at = CityRepository.get().streetMidpoint("Via Giovanbattista Fardella");
				player(s).teleportTo(TrapaniWorld.level(s), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(), 0f, 0f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(100));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				sheets = CivicFeature.hangSheets(TrapaniWorld.level(s), p.getBlockX(), p.getBlockZ());
				ctx.check(sheets >= 3, "white sheets on the balconies of the street: " + sheets);
				BlockPos first = CivicFeature.firstSheet(s);
				if (first != null) {
					Direction d = TrapaniWorld.level(s).getBlockState(first).getValue(net.minecraft.world.level.block.WallBannerBlock.FACING);
					BlockPos eye = first.relative(d, 7);
					p.teleportTo(TrapaniWorld.level(s), eye.getX() + 0.5, first.getY() - 1, eye.getZ() + 0.5, Set.of(), d.getOpposite().toYRot(), -8f, true);
					p.getAbilities().flying = true;
					p.onUpdateAbilities();
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.screenshot("56-lenzuola-ai-balconi");
			ctx.onServer(s -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "time add 72000"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(130));
		steps.add(ctx -> {
			ctx.onServer(s -> ctx.check(sheets == 0 || CivicFeature.sheetsHanging(s) == 0, "three days later the sheets come down: "
					+ CivicFeature.sheetsHanging(s) + " still hanging"));
			return true;
		});
	}

	private static long freeShop;
	private static int shopsBefore;

	/** Free trade: the committee's shops show the sticker, purchases there make it grow, the organisations know. */
	private static void addCommittee(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				List<Long> shops = CivicFeature.committeeShops(s);
				ctx.check(shops.size() >= 3, "the neighbourhood committee of free shops: " + shops.size() + " shops");
				if (shops.isEmpty()) {
					return;
				}
				freeShop = shops.getFirst();
				ctx.check(it.trapanimafia.core.ShopCommittee.member(freeShop), "the organisations know that a committee shop never pays the envelope");
				var poi = CityRepository.get().data().pois().stream().filter(p -> p.osmRef() == freeShop).findFirst().orElse(null);
				if (poi != null) {
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "time set 3000");
					player(s).teleportTo(TrapaniWorld.level(s), poi.blockX() + 0.5, it.trapanimafia.world.CityTerrain.standY(poi.blockX() + 0.5, poi.blockZ() + 0.5), poi.blockZ() + 0.5, Set.of(), 0f, 0f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(140));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerLevel level = TrapaniWorld.level(s);
				ServerPlayer p = player(s);
				SignBlockEntity found = null;
				for (BlockPos pos : BlockPos.betweenClosed(p.getBlockX() - 20, p.getBlockY() - 5, p.getBlockZ() - 20, p.getBlockX() + 20,
						p.getBlockY() + 7, p.getBlockZ() + 20)) {
					if (level.getBlockEntity(pos) instanceof SignBlockEntity sign
							&& sign.getText(SignTextSlot.FRONT).getMessages(false).getFirst().getString().equals("NEGOZIO LIBERO")) {
						found = sign;
						break;
					}
				}
				ctx.check(found != null, "the sticker «NEGOZIO LIBERO — qui non si paga il pizzo» by the shop's door");
				if (found != null) {
					BlockPos at = found.getBlockPos();
					Direction facing = found.getBlockState().getValue(net.minecraft.world.level.block.WallSignBlock.FACING);
					BlockPos eye = at.relative(facing, 3);
					p.teleportTo(level, eye.getX() + 0.5, it.trapanimafia.world.CityTerrain.standY(eye.getX() + 0.5, eye.getZ() + 0.5), eye.getZ() + 0.5, Set.of(), facing.getOpposite().toYRot(), 5f, true);
				}
				shopsBefore = CivicFeature.committeeShops(s).size();
				// customers' purchases in the committee's shops (one per shop and day)
				for (long ref : CivicFeature.committeeShops(s)) {
					it.trapanimafia.core.TrapaniEvents.PURCHASE_MADE.invoker().onPurchase(p, ref, 150);
					it.trapanimafia.core.TrapaniEvents.PURCHASE_MADE.invoker().onPurchase(p, ref, 150);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.screenshot("55-negozio-libero");
			ctx.onServer(s -> {
				ctx.check(CivicFeature.committeeSupport(s) == shopsBefore, "one purchase per shop and day supports the committee: " + CivicFeature.committeeSupport(s));
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "time add 24000");
				ServerPlayer p = player(s);
				for (long ref : CivicFeature.committeeShops(s)) {
					it.trapanimafia.core.TrapaniEvents.PURCHASE_MADE.invoker().onPurchase(p, ref, 150);
				}
				ctx.check(CivicFeature.committeeShops(s).size() > shopsBefore, "past the threshold another shop joins: " + CivicFeature.committeeShops(s).size()
						+ " shops after " + CivicFeature.committeeSupport(s) + " purchases");
			});
			return true;
		});
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	@Override
	public void onInitializeClient() {
		// the tower crane of a restoration (phase 19 [UL-38])
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(GruRenderer.LAYER, GruModels::gru);
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.civic.edilizia.GruEntity> gru = GruRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
				net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(CivicFeature.GRU), gru);
		// the excavator and the roller of the road works (phase 19 [UL-19])
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(MezzoLavoriRenderer.DIGGER, MezziLavoriModels::escavatore);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(MezzoLavoriRenderer.ROLLER, MezziLavoriModels::rullo);
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.civic.lavori.MezzoLavoriEntity> machine = MezzoLavoriRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
				net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(it.trapanimafia.civic.lavori.CantieriAperti.MEZZO), machine);
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(CivicFeature.Calls.TYPE, (payload, context) -> calls = payload);
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(CivicFeature.ViabilitaRighe.TYPE, (payload, context) -> viabilita = payload);
		it.trapanimafia.phone.client.PhoneApps.register(new ComuneApp());
		it.trapanimafia.phone.client.PhoneApps.register(new ViabilitaApp());
		PianoApp.register();
		// the free shops in green on the phone map (known once the Comune app has been opened)
		it.trapanimafia.phone.client.PhoneApps.registerMarkers(() -> {
			List<it.trapanimafia.phone.client.PhoneApps.Marker> out = new ArrayList<>();
			for (CivicFeature.Call c : calls.calls()) {
				if (c.phase().equals("libero") && (c.x() != 0 || c.z() != 0)) {
					out.add(new it.trapanimafia.phone.client.PhoneApps.Marker(c.x(), c.z(), 0xFF2E9E5B,
							c.label().startsWith("trapani_mafia.") ? net.minecraft.network.chat.Component.translatable(c.label()).getString() : c.label()));
				}
			}
			return out;
		});
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 4000");
				int[] at = CityRepository.get().streetMidpoint("Via Giovanbattista Fardella");
				if (at != null) {
					p.teleportTo(TrapaniWorld.level(s), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(), 0f, 0f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				int before = CivicFeature.data(s).confiscations().size();
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani confisca");
				List<CivicData.Confiscation> all = CivicFeature.data(s).confiscations();
				ctx.check(all.size() == before + 1, "a building of an organisation is confiscated near the player: " + all.size());
				confiscation = all.isEmpty() ? null : all.getLast();
				if (confiscation != null) {
					ctx.check(confiscation.assigned(), "assigned to " + confiscation.association() + " for a social use: " + confiscation.use()
							+ " (" + confiscation.label() + ")");
					p.teleportTo(TrapaniWorld.level(s), confiscation.x() + 0.5, it.trapanimafia.world.CityTerrain.standY(confiscation.x() + 0.5, confiscation.z() + 4.5), confiscation.z() + 4.5, Set.of(), 180f, 10f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(220));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				if (confiscation == null) {
					return;
				}
				ServerLevel level = TrapaniWorld.level(s);
				CivicData.Confiscation now = CivicFeature.data(s).confiscations().stream().filter(c -> c.id() == confiscation.id()).findFirst().orElseThrow();
				BlockPos pos = signPos(level, now);
				String text = pos == null ? "" : words(level, pos);
				if (pos != null) {
					// face the plaque for the screenshot
					Direction d = level.getBlockState(pos).hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) ? level.getBlockState(pos).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)
							: Direction.getApproximateNearest(pos.getX() - now.x(), 0, pos.getZ() - now.z());
					ServerPlayer p = player(s);
					BlockPos eye = pos.relative(d, 3);
					p.teleportTo(level, eye.getX() + 0.5, it.trapanimafia.world.CityTerrain.standY(eye.getX() + 0.5, eye.getZ() + 0.5), eye.getZ() + 0.5, Set.of(), d.getOpposite().toYRot(), 5f, true);
				}
				ctx.check(now.plaque() && text.startsWith("BENE CONFISCATO"), "the plaque by the door: " + (text.isEmpty() ? "(none)" : text.trim()));
				ctx.check(CivicFeature.volunteersOnDuty() >= 1, "volunteers at work in the confiscated building: " + CivicFeature.volunteersOnDuty());
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.screenshot("45-bene-confiscato");
			return true;
		});
		addPhases(steps);
		addCommittee(steps);
		addSheets(steps);
		addAntiracket(steps);
		addStickers(steps);
		addAbandonment(steps);
		// school mode: the opening choice without the organisations (civic life, Memoria and investigations stay)
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(new it.trapanimafia.factions.client.RoleChoiceScreen(true));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(5));
		steps.add(ctx -> {
			long buttons = ctx.mc.gui.screen() == null ? 0 : ctx.mc.gui.screen().children().stream()
					.filter(w -> w instanceof net.minecraft.client.gui.components.Button).count();
			ctx.check(buttons == 5, "school mode: only the five lives outside the organisations can be chosen: " + buttons);
			ctx.screenshot("50-scelta-modalita-scuola");
			return true;
		});
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
