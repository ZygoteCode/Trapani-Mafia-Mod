package it.trapanimafia.world.client;

import it.trapanimafia.client.test.ClientAutotest.Context;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Everything the mod has, one thing after the other, each with its picture and its check (phase 33): what is put up in the streets on each day of the cycle, every block, every creature. Told to do it by {@link Regia}.
 */
final class Rassegna {
	/** The kinds that have been seen since the game was started: a second round looks only for what is new. */
	private static final Set<String> VISTI = new HashSet<>();

	private Rassegna() {
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void run(MinecraftServer s, String command) {
		s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), command);
	}

	private static void fly(ServerPlayer p) {
		p.getAbilities().flying = true;
		p.onUpdateAbilities();
	}

	static String nome(String id) {
		String s = id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "-");
		return s.length() > 60 ? s.substring(0, 60) : s;
	}

	/** What kind of thing it is, by its name: without the numbers and the towns. */
	private static String genere(String id) {
		String s = id.replace(SetUps.FAR, "").replaceAll("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}", "#"); // whose party it is does not matter
		for (String c : Comuni.IDS) {
			s = s.replaceAll("(?<![a-z_])" + c + "(?![a-z_])", "comune");
		}
		return s.replaceAll("-?\\d+", "#");
	}

	/** Where to stand to see something of a certain size: the first place on the ground, going round it, from which nothing hides it; from above if there is none. Null: it is not there to be seen. */
	static double[] davanti(ServerLevel level, Vec3 at, double size) {
		for (double far : new double[] {size + 4, size + 2.5, size + 7}) {
			for (int k = 0; k < 16; k++) {
				double a = Math.PI / 8 * k, x = at.x + Math.cos(a) * far, z = at.z + Math.sin(a) * far;
				if (!level.hasChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4)) {
					continue;
				}
				Vec3 eye = new Vec3(x, CityTerrain.standY(x, z) + 2.1, z);
				if (Math.abs(eye.y - at.y) > 7 || !level.getBlockState(BlockPos.containing(eye)).isAir()) {
					continue;
				}
				BlockHitResult hit = level.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
				if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(at) < size * 0.75 + 0.8) {
					return new double[] {eye.x, eye.y, eye.z};
				}
			}
		}
		return new double[] {at.x + size + 3, at.y + size + 4, at.z + size + 3};
	}

	static void guarda(ServerPlayer p, ServerLevel level, double[] eye, Vec3 at) {
		double dx = at.x - eye[0], dy = at.y - eye[1], dz = at.z - eye[2];
		fly(p);
		p.teleportTo(level, eye[0], eye[1] - 1.62, eye[2], Set.of(), (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), true);
	}

	private static void foto(Context ctx, String name) {
		Screenshot.grab(ctx.mc.gameDirectory, name + ".png", ctx.mc.gameRenderer.mainRenderTarget(), 1, m -> { });
	}

	private record Cosa(long day, SetUps.SetUp what, String kind) {
		double hour() {
			return what.from() <= 10 && what.to() >= 12 ? 11 : what.from() + Math.min(1.5, (what.to() - what.from()) / 2); // by day, if it is there by day
		}
	}

	/** Whether the ground about the player has come and is drawn: a picture taken before is one of the sky. */
	private static boolean disegnato(Context c, int r) {
		if (c.mc.player == null || c.mc.level == null) {
			return false;
		}
		int cx = c.mc.player.chunkPosition().x(), cz = c.mc.player.chunkPosition().z();
		for (int x = cx - r; x <= cx + r; x++) {
			for (int z = cz - r; z <= cz + r; z++) {
				if (!c.mc.level.getChunkSource().hasChunk(x, z)) {
					return false;
				}
			}
		}
		return c.mc.levelRenderer.hasRenderedAllSections();
	}

	/** In the order of the hours, and at the same hour from one to the nearest: the world is not to be made twice. */
	private static void ordina(List<Cosa> all) {
		List<Cosa> left = new ArrayList<>(all);
		all.clear();
		while (!left.isEmpty()) {
			Cosa from = all.isEmpty() ? left.getFirst() : all.getLast();
			Cosa next = left.stream().min(Comparator.comparingDouble(Cosa::hour).thenComparingDouble(c -> Math.hypot(c.what.x() - from.what.x(), c.what.z() - from.what.z()))).orElseThrow();
			left.remove(next);
			all.add(next);
		}
	}

	/** One of each kind of thing that is put up in the city on some days of the cycle: whether it goes up, and how it looks. */
	static Step cose(Context ctx, int from, int to, String only) {
		List<Cosa> all = new ArrayList<>(); // those of the day one is on
		Pattern wanted = only == null ? null : Pattern.compile(only);
		long[] base = {Long.MIN_VALUE};
		int[] at = new int[7]; // which, the phase, since when, how many are up, how long without a ground, the day, how many there have been
		at[5] = from - 1;
		return c -> {
			c.stepTicks = 0;
			if (at[0] >= all.size() && at[1] == 0) { // the next day. What there is in the streets depends on how the province is, too: who puts it up is asked on that very day
				if (++at[5] >= to) {
					c.log("[REGIA] cose montate " + at[3] + " di " + at[6]);
					return true;
				}
				c.onServer(s -> {
					if (base[0] == Long.MIN_VALUE) {
						base[0] = Math.floorDiv(CityCalendar.day(s.overworld().getOverworldClockTime()), (long) CityCalendar.CYCLE) * CityCalendar.CYCLE + CityCalendar.CYCLE;
					}
					run(s, "time set " + ((base[0] + at[5]) * 24_000 + 2_000));
				});
				at[1] = 4;
				at[2] = 0;
				return false;
			}
			if (at[1] == 4) {
				if (++at[2] >= 40 && at[2] % 10 == 0) {
					c.onServer(s -> {
						long day = base[0] + at[5];
						List<SetUps.SetUp> today = SetUps.oggi(day);
						if (today == null && at[2] < 600) {
							return; // somebody has not said yet
						}
						all.clear();
						Map<String, SetUps.SetUp> kinds = new HashMap<>();
						for (SetUps.SetUp u : today == null ? List.<SetUps.SetUp>of() : today) {
							String kind = genere(u.id());
							if ((wanted == null ? !VISTI.contains(kind) : wanted.matcher(kind).find()) && !kinds.containsKey(kind)) {
								kinds.put(kind, u);
								VISTI.add(kind);
							}
						}
						kinds.forEach((k, u) -> all.add(new Cosa(day, u, k)));
						ordina(all);
						at[6] += all.size();
						at[0] = at[1] = at[2] = 0;
						c.log("[REGIA] cose del giorno " + (at[5] + 1) + ": " + all.size() + " generi nuovi" + (today == null ? ", nessuno ha risposto" : ""));
					});
				}
				return false;
			}
			Cosa now = all.get(at[0]);
			at[2]++;
			if (at[1] == 0) {
				c.onServer(s -> {
					run(s, "time set " + Math.round((now.day * 24 + now.hour() - 6) * 1000));
					fly(player(s));
					player(s).teleportTo(TrapaniWorld.level(s), now.what.x() + 0.5, CityTerrain.standY(now.what.x(), now.what.z()) + 14, now.what.z() + 0.5, Set.of(), 0f, 60f, true);
				});
				at[1] = 1;
				at[2] = 0;
			} else if (at[1] == 1 && at[2] % 5 == 0 && at[2] >= 10) {
				c.onServer(s -> {
					ServerLevel level = TrapaniWorld.level(s);
					if (!level.hasChunk(now.what.x() + 16 >> 4, now.what.z() + 16 >> 4) || !level.hasChunk(now.what.x() - 16 >> 4, now.what.z() - 16 >> 4)) {
						at[2] = 9; // the ground is not made yet
						if (++at[4] > 200) {
							c.fail("nessun terreno per " + now.what.id());
							at[0]++;
							at[1] = at[2] = at[4] = 0;
						}
						return;
					}
					at[4] = 0;
					if (SetUps.up(now.what.id())) {
						Set<BlockPos> blocks = now.what.blocks().get().keySet();
						double x0 = 1e9, y0 = 1e9, z0 = 1e9, x1 = -1e9, y1 = -1e9, z1 = -1e9;
						BlockPos first = SetUps.dove(now.what.id());
						for (BlockPos b : blocks) {
							x0 = Math.min(x0, b.getX());
							y0 = Math.min(y0, b.getY());
							z0 = Math.min(z0, b.getZ());
							x1 = Math.max(x1, b.getX() + 1);
							y1 = Math.max(y1, b.getY() + 1);
							z1 = Math.max(z1, b.getZ() + 1);
						}
						boolean far = x1 - x0 > 24 || z1 - z0 > 24 || blocks.isEmpty();
						Vec3 mid = far ? Vec3.atCenterOf(first) : new Vec3((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
						guarda(player(s), level, davanti(level, mid, far ? 6 : Math.max(1, Math.max(x1 - x0, z1 - z0) / 2)), mid);
						at[1] = 2;
						at[2] = 0;
						at[3]++;
					} else if (at[2] > 140) {
						if (now.what.blocks().get().isEmpty() && now.what.others().stream().allMatch(o -> o.get().isEmpty())) {
							c.log("[REGIA] niente da montare oggi: " + now.what.id()); // the harvest has only just begun
							at[0]++;
							at[1] = at[2] = 0;
							return;
						}
						if (!SetUps.previsto(now.what.id())) {
							c.log("[REGIA] non e' piu' di oggi: " + now.what.id());
							at[0]++;
							at[1] = at[2] = 0;
							return;
						}
						c.fail(String.format(Locale.ROOT, "non montata: %s il giorno %d alle %.1f a %d %d", now.what.id(), Math.floorMod(now.day, (long) CityCalendar.CYCLE) + 1, now.hour(), now.what.x(), now.what.z()));
						at[0]++;
						at[1] = at[2] = 0;
					}
				});
			} else if (at[1] == 2 && at[2] >= 10 && (at[2] >= 160 || disegnato(c, 2))) {
				foto(c, "cosa-" + String.format(Locale.ROOT, "%02d", Math.floorMod(now.day, (long) CityCalendar.CYCLE) + 1) + "-" + nome(now.kind));
				at[1] = 3;
				at[2] = 0;
			} else if (at[1] == 3 && at[2] >= 3) {
				at[0]++;
				at[1] = at[2] = 0;
			}
			return false;
		};
	}

	/** The floor the reviews stand on, in the sky over the first world, whatever there is under it. */
	private static final int PIANO = 280;

	/** Every block of the mod put down by hand on a floor, twenty to a picture: whether the hand can put it, and how it looks. */
	static Step blocchi(Context ctx, int from, int to) {
		List<Block> all = new ArrayList<>();
		BuiltInRegistries.BLOCK.stream().filter(b -> BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals("trapani_mafia")).sorted(Comparator.comparing(b -> BuiltInRegistries.BLOCK.getKey(b).getPath())).forEach(all::add);
		int n = Math.min(to, all.size()), across = 5, step = 5;
		ctx.log("[REGIA] blocchi della mod: " + all.size());
		int[] at = {from, 0};
		return c -> {
			c.stepTicks = 0;
			if (at[1]++ == 0) {
				if (at[0] >= n) {
					return true;
				}
				c.onServer(s -> {
					ServerLevel flat = s.overworld();
					ServerPlayer p = player(s);
					run(s, "time set 6000");
					int gx = 1000, gz = 1000;
					for (BlockPos b : BlockPos.betweenClosed(gx - 4, PIANO, gz - 4, gx + across * step + 4, PIANO + 10, gz + 4 * step + 4)) {
						flat.setBlock(b, Blocks.AIR.defaultBlockState(), 2 | 16);
					}
					for (BlockPos b : BlockPos.betweenClosed(gx - 4, PIANO - 1, gz - 4, gx + across * step + 4, PIANO - 1, gz + 4 * step + 4)) {
						flat.setBlock(b, Blocks.SMOOTH_STONE.defaultBlockState(), 2 | 16);
					}
					p.teleportTo(flat, gx + across * step / 2.0 - 2, PIANO + 8, gz - 9, Set.of(), 0f, 38f, true);
					fly(p);
					List<String> names = new ArrayList<>();
					for (int k = 0; k < across * 4 && at[0] + k < n; k++) {
						Block b = all.get(at[0] + k);
						String name = BuiltInRegistries.BLOCK.getKey(b).getPath();
						names.add(name);
						BlockPos to2 = new BlockPos(gx + k % across * step, PIANO, gz + k / across * step);
						if (b.asItem() instanceof BlockItem item) {
							BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(to2), Direction.UP, to2.below(), false);
							try {
								item.place(new BlockPlaceContext(flat, p, InteractionHand.MAIN_HAND, new ItemStack(b), hit));
							} catch (RuntimeException e) {
								c.fail("blocco " + name + " posato a mano: " + e);
							}
						}
						if (flat.getBlockState(to2).isAir()) {
							flat.setBlock(to2, b.defaultBlockState(), 2 | 16);
						}
					}
					c.log("[REGIA] blocchi-" + String.format(Locale.ROOT, "%04d", at[0]) + ": " + names);
				});
			} else if (at[1] == 45) {
				foto(c, "blocchi-" + String.format(Locale.ROOT, "%04d", at[0]));
			} else if (at[1] == 48) {
				at[0] += across * 4;
				at[1] = 0;
			}
			return false;
		};
	}

	/** 0 what one holds in a hand or strokes, 1 what is as large as a person, 2 the vehicles. */
	private static int taglia(EntityType<?> t) {
		float most = Math.max(t.getWidth(), t.getHeight());
		return most <= 1.05f ? 0 : most <= 2.3f ? 1 : 2;
	}

	/** How many go in the same picture: six at most, all of a size. */
	private static int insieme(List<EntityType<?>> all, int from) {
		int n = 1;
		while (n < 6 && from + n < all.size() && taglia(all.get(from + n)) == taglia(all.get(from))) {
			n++;
		}
		return n;
	}

	/** Every kind of creature and vehicle of the mod, six to a picture: the small ones first and from near, then the large. */
	static Step creature(Context ctx) {
		List<EntityType<?>> all = new ArrayList<>();
		BuiltInRegistries.ENTITY_TYPE.stream().filter(t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace().equals("trapani_mafia")).sorted(Comparator.comparing(t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath())).forEach(all::add);
		all.sort(Comparator.comparingInt(Rassegna::taglia)); // the order of the names within each size
		int[] at = {0, 0};
		List<Entity> now = new ArrayList<>();
		return c -> {
			c.stepTicks = 0;
			if (at[1]++ == 0) {
				if (at[0] >= all.size()) {
					return true;
				}
				c.onServer(s -> {
					ServerLevel flat = s.overworld();
					ServerPlayer p = player(s);
					run(s, "time set 6000");
					int size = taglia(all.get(at[0]));
					double step = new double[] {1.1, 2.2, 6}[size], far = new double[] {3.2, 6.5, 13}[size];
					for (BlockPos b : BlockPos.betweenClosed(1976, PIANO - 1, 1998, 2024, PIANO - 1, 2030)) {
						flat.setBlock(b, Blocks.SMOOTH_STONE.defaultBlockState(), 2 | 16);
					}
					p.teleportTo(flat, 2000.5, PIANO + new double[] {0, 0.6, 5}[size], 2000.5, Set.of(), 0f, new float[] {24, 12, 22}[size], true);
					fly(p);
					List<String> names = new ArrayList<>();
					double x = 2000.5 + step * 2.5;
					for (int k = 0; k < insieme(all, at[0]); k++) {
						EntityType<?> t = all.get(at[0] + k);
						String name = BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath();
						names.add(name);
						try {
							Entity e = t.create(flat, EntitySpawnReason.COMMAND);
							if (e == null) {
								c.log("[REGIA]   " + name + " non nasce da solo");
								continue;
							}
							if (e instanceof Mob m) {
								m.setNoAi(true);
							}
							e.setNoGravity(true);
							e.snapTo(x - k * step, PIANO, 2000.5 + far, 150, 0);
							flat.addFreshEntity(e);
							now.add(e);
						} catch (RuntimeException e) {
							c.fail("creatura " + name + ": " + e);
						}
					}
					c.log("[REGIA] creature-" + String.format(Locale.ROOT, "%03d", at[0]) + ": " + names);
				});
			} else if (at[0] == 0 && at[1] == 2 && c.mc.gui.screen() != null) {
				at[1] = 1; // the first world is still on its way
			} else if (at[1] == 40) {
				foto(c, "creature-" + String.format(Locale.ROOT, "%03d", at[0]));
			} else if (at[1] == 43) {
				c.onServer(s -> now.forEach(Entity::discard));
				now.clear();
				at[0] += insieme(all, at[0]);
				at[1] = 0;
			}
			return false;
		};
	}
}
