package it.trapanimafia.events.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.client.test.ClientAutotest.Context;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.client.test.Scritte;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.phone.client.PhoneScreen;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.CustomSuggestion;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static it.trapanimafia.events.client.TownAutotest.go;
import static it.trapanimafia.events.client.TownAutotest.player;
import static it.trapanimafia.events.client.TownAutotest.run;

/**
 * What nobody would try by hand, tried all over (phase 33): every command with what it suggests, every page of the phone from the top to the bottom, every trade of the city side by side, and a
 * stranger who goes on asking everybody everything. None of it looks at whether an answer is the right one: only that nothing breaks. Each is a part of the scenario of its own.
 */
final class TappetoAutotest {
	/** Commands that end the test, undo it or take minutes. */
	private static final Set<String> NOT_THESE = Set.of("esci", "esco", "lascia", "reset", "rifinisci", "data_vera", "performance", "audit", "reload", "ho_letto_e_sono_maggiorenne");

	private TappetoAutotest() {
	}

	static void register() {
		Comandi.register();
		Telefono.register();
		Mestieri.register();
		Chiacchiere.register();
	}

	/** Every command of the mod, with every word it suggests. */
	static final class Comandi {
		private static final List<String> LINES = new ArrayList<>();

		private Comandi() {
		}

		static void register() {
			List<Step> steps = new ArrayList<>();
			String[] before = new String[4];
			steps.add(ctx -> {
				LINES.clear();
				ctx.mc.gui.setScreen(null);
				ctx.onServer(s -> {
					var g = TrapaniConfig.get().graphics;
					before[0] = g.trueWalls;
					before[1] = g.trueSlopes;
					before[2] = g.wideMaterials ? "larghi" : "piccoli";
					TrapaniConfig.salva();
					try {
						before[3] = java.nio.file.Files.readString(TrapaniConfig.path());
					} catch (java.io.IOException e) {
						ctx.fail("the options cannot be read: " + e);
					}
					go(s, -529.5, 199.5, 285f, 2f);
					run(s, "time set 4000");
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(80));
			steps.add(ctx -> {
				ctx.onServer(s -> {
					CommandDispatcher<CommandSourceStack> d = new CommandDispatcher<>(); // the game does not show its own: the same made again, only to be read
					CommandRegistrationCallback.EVENT.invoker().register(d, Commands.createValidationContext(), Commands.CommandSelection.INTEGRATED);
					raccogli(s, d.getRoot().getChild("trapani"), "trapani", new HashSet<>(), 0);
					ctx.log("commands to try: " + LINES.size());
				});
				return true;
			});
			int[] at = {0, 0};
			steps.add(ctx -> {
				ctx.stepTicks = 0;
				if (at[0] >= LINES.size()) {
					ctx.check(at[0] > 60, "commands tried: " + at[0]);
					return true;
				}
				if (at[1]++ < 6) {
					return false;
				}
				at[1] = 0;
				String line = LINES.get(at[0]++);
				List<String> said = new ArrayList<>();
				ctx.onServer(s -> {
					ServerPlayer p = player(s);
					if (p.level() != TrapaniWorld.level(s) || p.isDeadOrDying()) {
						go(s, -529.5, 199.5, 285f, 2f);
					}
					s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSource(new CommandSource() {
						@Override
						public void sendSystemMessage(Component message) {
							said.add((message.getContents() instanceof TranslatableContents t && t.getKey().equals("command.failed") ? "ROTTO " : "") + message.getString());
						}

						@Override
						public boolean acceptsSuccess() {
							return true;
						}

						@Override
						public boolean acceptsFailure() {
							return true;
						}

						@Override
						public boolean shouldInformAdmins() {
							return false;
						}
					}), line);
				});
				String all = String.join(" / ", said);
				if (all.contains("ROTTO ")) {
					ctx.fail("command /" + line + " breaks: " + all);
				} else {
					ctx.log("/" + line + " -> " + (all.length() > 160 ? all.substring(0, 160) + "…" : all));
				}
				return false;
			});
			// some of them change the options, how the walls are drawn as well: they go back to what they were
			steps.add(ctx -> {
				ctx.mc.gui.setScreen(null);
				ctx.onServer(s -> {
					for (String line : List.of("trapani disegno muri " + before[0], "trapani disegno salite " + before[1], "trapani disegno materiali " + before[2])) {
						s.getCommands().performPrefixedCommand(player(s).createCommandSourceStack(), line);
					}
					try {
						java.nio.file.Files.writeString(TrapaniConfig.path(), before[3]);
					} catch (java.io.IOException e) {
						ctx.fail("the options cannot be written: " + e);
					}
					TrapaniConfig.load();
				});
				return true;
			});
			ClientAutotest.scenario("city", steps);
		}

		/** The lines a command can be given with, following what it suggests: at the most twelve words for each place. */
		private static void raccogli(MinecraftServer s, CommandNode<CommandSourceStack> n, String line, Set<String> seen, int depth) {
			if (n == null || depth > 6) {
				return;
			}
			if (n.getCommand() != null && seen.add(line)) {
				LINES.add(line);
			}
			Set<Object> done = new HashSet<>(); // the Sicilian names lead to the same place
			for (CommandNode<CommandSourceStack> c : n.getChildren()) {
				if (NOT_THESE.contains(c.getName())) {
					continue;
				}
				if (c instanceof ArgumentCommandNode<?, ?> a) {
					List<String> words = new ArrayList<>();
					try {
						if (a.getCustomSuggestions() != null && CustomSuggestion.unwrapOrThrow(a.getCustomSuggestions()) instanceof ServerOnlyCustomSuggestion given) {
							for (Suggestion one : given.generate(s, null, new SuggestionsBuilder("", 0)).get().getList()) {
								words.add(one.getText());
							}
						}
					} catch (Exception e) {
						words.add("ERRORE");
					}
					if (words.isEmpty()) {
						String type = a.getType().toString().toLowerCase(Locale.ROOT);
						words.add(a.getName().contains("giocatore") || type.contains("entity") ? "@s" : a.getType().getExamples().stream().findFirst().orElse("prova"));
					}
					for (String w : words.subList(0, Math.min(12, words.size()))) {
						raccogli(s, c, line + " " + w, seen, depth + 1);
					}
				} else if (c.getCommand() == null || done.add(c.getCommand())) {
					raccogli(s, c, line + " " + c.getName(), seen, depth + 1);
				}
			}
		}
	}

	/** Every app of the phone, from the top to the bottom. */
	static final class Telefono {
		private Telefono() {
		}

		static void register() {
			List<Step> steps = new ArrayList<>();
			steps.add(ctx -> {
				ctx.mc.gui.setScreen(new PhoneScreen());
				return true;
			});
			steps.add(ClientAutotest.waitTicks(30));
			steps.add(ctx -> {
				ctx.screenshot("tel-00-casa");
				return true;
			});
			int[] at = {0, 0};
			steps.add(ctx -> {
				ctx.stepTicks = 0;
				List<PhoneApps.App> apps = PhoneApps.apps();
				if (at[0] >= apps.size()) {
					ctx.check(apps.size() > 15, "apps opened: " + apps.size());
					ctx.mc.gui.setScreen(null);
					return true;
				}
				PhoneApps.App app = apps.get(at[0]);
				String name = String.format(Locale.ROOT, "tel-%02d-%s", at[0] + 1, app.id());
				if (at[1] == 0) {
					PhoneScreen phone = new PhoneScreen();
					ctx.mc.gui.setScreen(phone);
					phone.open(app);
				} else if (at[1] == 30) {
					ctx.screenshot(name);
					if (!app.id().equals("mappa") && ctx.mc.gui.screen() instanceof PhoneScreen phone) {
						List<String> bad = Scritte.guai(ctx.mc, phone);
						ctx.check(bad.isEmpty(), "the page «" + app.id() + "» can be read" + (bad.isEmpty() ? "" : ": " + bad));
					}
				} else if (at[1] > 32 && at[1] < 52 && ctx.mc.gui.screen() instanceof PhoneScreen phone) {
					phone.mouseScrolled(phone.width / 2.0, phone.height / 2.0, 0, -3);
				} else if (at[1] == 56) {
					ctx.screenshot(name + "-sotto");
				} else if (at[1] >= 58) {
					at[0]++;
					at[1] = -1;
				}
				at[1]++;
				return false;
			});
			ClientAutotest.scenario("city", steps);
		}
	}

	/** One of each trade, in their working clothes, ten to a picture. */
	static final class Mestieri {
		private Mestieri() {
		}

		static void register() {
			List<Step> steps = new ArrayList<>();
			Profession[] all = Profession.values();
			int row = 9;
			for (int from = 0; from < all.length; from += row) {
				int first = from, last = Math.min(all.length, from + row);
				List<CittadinoEntity> here = new ArrayList<>();
				steps.add(ctx -> {
					ctx.onServer(s -> {
						go(s, 358.5, -73.5, 208f, 4f);
						run(s, "time set 5000");
					});
					return true;
				});
				steps.add(ClientAutotest.waitTicks(first == 0 ? 120 : 15));
				steps.add(ctx -> {
					ctx.onServer(s -> {
						ServerPlayer p = player(s);
						ServerLevel city = TrapaniWorld.level(s);
						var way = p.getLookAngle().multiply(1, 0, 1).normalize();
						var side = way.yRot((float) (-Math.PI / 2));
						List<String> none = new ArrayList<>();
						for (int k = first; k < last; k++) {
							Profession job = all[k];
							Resident r = ResidentsFeature.census().residents().stream().filter(x -> x.alive && x.profession() == job).findFirst().orElse(null);
							if (r == null) {
								none.add(job.key());
								continue;
							}
							var to = p.position().add(way.scale(5)).add(side.scale((k - first - (last - first - 1) / 2.0) * 1.15));
							CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, BlockPos.containing(to.x, CityTerrain.standY(to.x, to.z), to.z), 400);
							if (e != null) {
								e.setNoAi(true);
								e.snapTo(to.x, CityTerrain.standY(to.x, to.z), to.z, p.getYRot() + 180, 0);
								e.setYBodyRot(p.getYRot() + 180);
								e.setYHeadRot(p.getYRot() + 180);
								here.add(e);
							}
						}
						ctx.log("trades " + java.util.Arrays.stream(all).skip(first).limit(row).map(Profession::key).toList() + (none.isEmpty() ? "" : ", nobody is " + none));
					});
					return true;
				});
				steps.add(ClientAutotest.waitTicks(14));
				steps.add(ctx -> {
					ctx.screenshot(String.format(Locale.ROOT, "mestieri-%03d", first));
					return true;
				});
				steps.add(ClientAutotest.waitTicks(3));
				steps.add(ctx -> {
					ctx.onServer(s -> here.forEach(CittadinoEntity::discard));
					here.clear();
					return true;
				});
			}
			ClientAutotest.scenario("city", steps);
		}
	}

	/** Goes about the city at some hours of the day and asks whoever is there everything they offer. */
	static final class Chiacchiere {
		/** Where and when: the Corso, the hospital, the port, Via Fardella, the fish market, the station, the court, the seafront. */
		private static final double[][] WHERE = {{-529, 199, 10}, {570, -124, 11}, {-60, 330, 9}, {-640, 215, 17}, {250, 90, 12}, {-300, 140, 19}, {900, -250, 16}, {-150, 60, 21}};

		private Chiacchiere() {
		}

		static void register() {
			List<Step> steps = new ArrayList<>();
			Map<String, Integer> heard = new HashMap<>();
			int[] talks = {0};
			Random dice = new Random(33);
			for (double[] w : WHERE) {
				steps.add(ctx -> {
					ctx.mc.gui.setScreen(null);
					ctx.onServer(s -> {
						long day = s.overworld().getOverworldClockTime() / 24000 + 1;
						run(s, "time set " + Math.round((day * 24 + w[2] - 6) * 1000));
						go(s, w[0], w[1], 90f, 5f);
					});
					return true;
				});
				steps.add(ClientAutotest.waitTicks(200));
				steps.add(ctx -> {
					ctx.onServer(s -> {
						ServerPlayer p = player(s);
						for (CittadinoEntity e : TownAutotest.about(s, 60, r -> true)) {
							var was = p.position();
							p.setPos(e.getX() + 1, e.getY(), e.getZ());
							try {
								if (!Dialogue.talk(p, e)) {
									continue;
								}
								talks[0]++;
								Set<String> asked = new HashSet<>();
								for (int k = 0; k < 14 && e.isAlive() && !e.isRemoved(); k++) {
									List<String> left = Dialogue.offers(p, e).stream().filter(o -> !asked.contains(o) && !o.equals("bye")).toList();
									if (left.isEmpty()) {
										break;
									}
									String one = left.stream().filter(o -> !heard.containsKey(o)).findFirst().orElse(left.get(dice.nextInt(left.size())));
									asked.add(one);
									heard.merge(one, 1, Integer::sum);
									try {
										Dialogue.ask(p, e, one);
									} catch (RuntimeException x) {
										ctx.fail("asking «" + one + "» of a " + e.resident().profession().key() + ": " + x);
										it.trapanimafia.TrapaniMafiaMod.LOGGER.error("dialogo {}", one, x);
									}
									if (p.level() != TrapaniWorld.level(s) || p.isPassenger()) {
										p.stopRiding();
										break;
									}
									p.setPos(e.getX() + 1, e.getY(), e.getZ());
								}
							} catch (RuntimeException x) {
								ctx.fail("talking to a " + e.resident().profession().key() + ": " + x);
								it.trapanimafia.TrapaniMafiaMod.LOGGER.error("dialogo", x);
							}
							p.setPos(was);
						}
						ctx.log("talked with " + talks[0] + " people so far, " + heard.size() + " different things asked");
					});
					return true;
				});
				steps.add(ClientAutotest.waitTicks(60));
			}
			steps.add(ctx -> {
				ctx.mc.gui.setScreen(null);
				ctx.check(talks[0] > 30 && heard.size() > 40, "talked with " + talks[0] + " people, " + heard.size() + " different things asked: " + heard.keySet().stream().sorted().toList());
				return true;
			});
			ClientAutotest.scenario("city", steps);
		}
	}
}
