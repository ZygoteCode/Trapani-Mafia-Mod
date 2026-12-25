package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.shop.Vestiti;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a player can do with the people of a parish besides the larder (phase 23 [CC-17, CC-18, CC-20, CC-37, CC-39, CC-50]): a game with the children, the plates of the lunch, a coat for the wardrobe, an
 * evening at the school of Italian, the hot tea on a cold night. No money; the threads of the neighbourhood ({@link Rete}) hold a little better. Server thread.
 */
public final class Solidale {
	private static final String K = "trapani_mafia.rete.";
	private static final DelMondo<Map<String, Rete>> RETI = new DelMondo<>("reti", Codec.unboundedMap(Codec.STRING, Rete.CODEC), Map.of());
	/** The evenings each of those who sleep outside has been visited: the same for the whole town. */
	private static final DelMondo<Map<String, Integer>> SERE = new DelMondo<>("notti_fredde", Codec.unboundedMap(Codec.STRING, Codec.INT), Map.of());
	/** The same, to be asked where there is no server at hand. */
	private static volatile Map<String, Integer> sere = Map.of();

	/** Who is playing at a table, and who is at a desk. */
	private record Tavolo(BlockPos dove, Balilla partita) {
	}

	private static final Map<UUID, Tavolo> PARTITE = new HashMap<>();
	private static final Map<UUID, ScuolaItaliano> BANCHI = new HashMap<>();
	/** What each has already done today, not to count it twice: "player/what" and the day. */
	private static final it.trapanimafia.core.Oggi FATTO = new it.trapanimafia.core.Oggi("chiesa");

	private Solidale() {
	}

	public static void register() {
		Programme.register(Oratorio::duty);
		SetUps.register(Oratorio::intorno);
		SetUps.register((day, x0, z0, side) -> {
			CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
			return data == null ? null : Notti.intorno(data, sere, day, x0, z0, side);
		});
		Pagine.register("rete", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Chiesa c = Caritas.chiesa(p, about);
				long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
				ScuolaItaliano desk = BANCHI.get(p.getUUID());
				return c == null ? null : desk != null ? desk.pagina() : PaginaRete.di(c, rete(p.level().getServer(), c.ref(), day), vestiti(p).size(), Notti.fuori(sere), Caritas.giro(p) != null, Ricorrenze.socio(p), day, CityCalendar.hour(clock));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Solidale.tasto(p, about, action);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(s -> sere = SERE.di(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			sere = Map.of();
			PARTITE.clear();
			BANCHI.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (Iterator<Map.Entry<UUID, Tavolo>> i = PARTITE.entrySet().iterator(); i.hasNext(); ) {
				Map.Entry<UUID, Tavolo> e = i.next();
				ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
				if (p == null || p.distanceToSqr(e.getValue().dove.getX() + 0.5, e.getValue().dove.getY(), e.getValue().dove.getZ() + 0.5) > 25) {
					i.remove();
				} else if (server.getTickCount() % 2 == 0) {
					Balilla b = e.getValue().partita;
					p.sendOverlayMessage(Component.literal(b.mie() + " " + b.campo(server.getTickCount()) + " " + b.sue()));
				}
			}
		});
	}

	static Rete rete(MinecraftServer server, long parish, long day) {
		Rete r = RETI.di(server).get(String.valueOf(parish));
		return (r == null ? Rete.nuova(day) : r).fino(parish, day);
	}

	/** Something done for a parish: its thread holds better. */
	static void con(MinecraftServer server, long parish, Rete.Filo thread, double much, long day) {
		Map<String, Rete> all = new HashMap<>(RETI.di(server));
		all.put(String.valueOf(parish), rete(server, parish, day).con(parish, thread, much));
		RETI.salva(server, Map.copyOf(all));
	}

	/** Whether this is the first time today that a player does something. */
	static boolean prima(ServerPlayer p, String what, long day) {
		Long last = FATTO.put(p.getUUID() + "/" + what, day);
		return last == null || last != day;
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	/** The clothes a player has in the bag, not on: what could be given. */
	private static List<ItemStack> vestiti(ServerPlayer p) {
		List<ItemStack> out = new ArrayList<>();
		for (int i = 0; i < 36; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (!s.isEmpty() && Vestiti.CAPI.containsKey(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath())) {
				out.add(s);
			}
		}
		return out;
	}

	private static void tasto(ServerPlayer p, String about, String action) {
		Chiesa c = Caritas.chiesa(p, about);
		if (c == null || Math.hypot(p.getX() - c.sagrato()[0], p.getZ() - c.sagrato()[1]) > 80) {
			return;
		}
		MinecraftServer server = p.level().getServer();
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		String[] w = action.split(":");
		switch (w[0]) {
			case "bacheca" -> {
				BANCHI.remove(p.getUUID());
				Pagine.apri(p, "parrocchia:" + about);
			}
			case "compagnia" -> Ricorrenze.compagnia(p, c, w, day);
			case "indietro" -> BANCHI.remove(p.getUUID());
			case "vestito" -> {
				List<ItemStack> have = vestiti(p);
				if (!have.isEmpty()) {
					Component name = have.getFirst().getHoverName();
					have.getFirst().shrink(1);
					con(server, c.ref(), Rete.Filo.RIPARO, 3, day);
					Ricorrenze.servizio(p, day);
					p.sendSystemMessage(Component.translatable(K + "msg.vestito", name).withStyle(ChatFormatting.GREEN));
				}
			}
			case "scuola" -> {
				if (ScuolaItaliano.ha(c) && ScuolaItaliano.ora(day, hour)) {
					BANCHI.put(p.getUUID(), ScuolaItaliano.nuova(Math.floorMod(p.getUUID().getLeastSignificantBits() ^ day * 31, 1_000L)));
				}
			}
			case "risposta" -> {
				ScuolaItaliano desk = BANCHI.get(p.getUUID());
				if (desk == null || desk.finita() || w.length < 2) {
					return;
				}
				desk = desk.risponde(w[1].equals("0") ? 0 : w[1].equals("1") ? 1 : 2);
				BANCHI.put(p.getUUID(), desk);
				if (desk.finita() && prima(p, "scuola", day)) {
					con(server, c.ref(), Rete.Filo.PAROLE, 5 + desk.giuste(), day);
					Ricorrenze.servizio(p, day);
				}
			}
			case "servi" -> {
				if (!Oratorio.tavolata(c, day) || Caritas.giro(p) != null || hour < Oratorio.PRANZO_DA - 0.3 || hour >= Oratorio.PRANZO_A) {
					return;
				}
				List<Giro.Tappa> tables = new ArrayList<>();
				for (int n = 0; n < Oratorio.TAVOLI; n++) {
					BlockPos at = SetUps.posto(Oratorio.nome(c, "tavola/" + n));
					if (at != null) {
						tables.add(new Giro.Tappa(String.valueOf(n + 1), at.getX(), at.getZ()));
					}
				}
				if (!tables.isEmpty() && !prima(p, "servi", day)) { // one lunch a day: the others want their turn
					dice(p, ChatFormatting.GRAY, "msg.servi_gia");
				} else if (!tables.isEmpty()) {
					Caritas.giro(server, p, new Giro("tavola", c.ref(), List.copyOf(tables), 0, day * 24 + Oratorio.PRANZO_A, 0));
					dice(p, ChatFormatting.GREEN, "msg.servi", tables.size());
				}
			}
			case "te" -> {
				CityRepository.Loaded city = CityRepository.get();
				if (Caritas.giro(p) != null || !Notti.ora(day, hour) || city == null) {
					return;
				}
				List<Giro.Tappa> stops = new ArrayList<>();
				for (String who : Notti.fuori(sere)) {
					int[] at = Notti.posto(city, who);
					if (at != null) {
						stops.add(new Giro.Tappa(who, at[0], at[1]));
					}
				}
				if (!stops.isEmpty()) {
					Caritas.giro(server, p, new Giro("te", c.ref(), List.copyOf(stops), 0, day * 24 + Notti.ALLE + 0.5, 0));
					dice(p, ChatFormatting.GREEN, "msg.te", stops.size());
					for (Giro.Tappa t : stops) {
						dice(p, ChatFormatting.GRAY, "msg.te_dove", Component.translatable(K + "persona." + t.nome()), t.x(), t.z());
					}
				}
			}
			default -> {
			}
		}
	}

	/** A stop of the plates or of the tea. */
	static void tappa(ServerPlayer p, Giro g, Giro.Tappa at, boolean last, long day) {
		MinecraftServer server = p.level().getServer();
		if (last) {
			Ricorrenze.servizio(p, day);
		}
		if (g.tipo().equals("tavola")) {
			p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 0.8f);
			Caritas.vicini(p, 1);
			if (last) {
				con(server, g.parrocchia(), Rete.Filo.CIBO, 8, day);
				con(server, g.parrocchia(), Rete.Filo.FESTA, 5, day);
				dice(p, ChatFormatting.GREEN, "msg.servito");
			} else {
				p.sendOverlayMessage(Component.translatable(K + "msg.piatto", at.nome()));
			}
			return;
		}
		int evening = sere.getOrDefault(at.nome(), 0);
		p.level().playSound(null, p.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.5f, 1.4f);
		dice(p, ChatFormatting.WHITE, "notte." + at.nome() + "." + Math.min(evening, Notti.SERE - 1));
		if (prima(p, "te/" + at.nome(), day)) {
			Map<String, Integer> all = new HashMap<>(SERE.di(server));
			all.put(at.nome(), evening + 1);
			SERE.salva(server, sere = Map.copyOf(all));
			con(server, g.parrocchia(), Rete.Filo.RIPARO, 4, day);
			if (evening + 1 >= Notti.SERE) {
				dice(p, ChatFormatting.GREEN, "msg.tetto", Component.translatable(K + "persona." + at.nome()));
			}
		}
	}

	/** Whether a player is at the simple game of a table: a click there shoots. */
	public static boolean gioca(ServerPlayer p, BlockPos pos) {
		Tavolo t = PARTITE.get(p.getUUID());
		return t != null && t.dove.distManhattan(pos) <= 2;
	}

	/** A match has been played to its end at a table: where the children of a parish play, it counts for them, once a day. */
	public static void giocato(ServerPlayer p, ServerLevel city, BlockPos pos) {
		long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
		Chiesa c = Parrocchie.vicine(pos.getX(), pos.getZ(), 70).stream().filter(Oratorio::ha).findFirst().orElse(null);
		if (c != null && prima(p, "balilla", day)) {
			con(city.getServer(), c.ref(), Rete.Filo.BAMBINI, 5, day);
			Caritas.vicini(p, 1);
		}
	}

	/** The table football made simple: a click begins a game, the next ones shoot. The real one is in the feature of the things one uses. */
	public static boolean balilla(ServerPlayer p, ServerLevel city, BlockPos pos) {
		long now = city.getServer().getTickCount();
		Tavolo t = PARTITE.get(p.getUUID());
		if (t == null || t.dove.distManhattan(pos) > 2) {
			PARTITE.put(p.getUUID(), new Tavolo(pos.immutable(), Balilla.nuova(now)));
			dice(p, ChatFormatting.YELLOW, "msg.balilla", Balilla.A);
			return true;
		}
		if (now < t.partita.da()) {
			return true;
		}
		Balilla next = t.partita.tiro(now, city.getRandom().nextInt(100));
		city.playSound(null, pos, next.mie() > t.partita.mie() ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 1, next.mie() > t.partita.mie() ? 1.5f : 0.8f);
		if (!next.finita()) {
			PARTITE.put(p.getUUID(), new Tavolo(t.dove, next));
			return true;
		}
		PARTITE.remove(p.getUUID());
		dice(p, ChatFormatting.GREEN, next.mie() > next.sue() ? "msg.balilla_vinta" : "msg.balilla_persa", next.mie(), next.sue());
		giocato(p, city, pos);
		return true;
	}

	/** The pot of the lunch: who is there to help begins from here too. */
	public static boolean pentola(ServerPlayer p, BlockPos pos) {
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		Chiesa c = Parrocchie.vicine(pos.getX(), pos.getZ(), 70).stream().filter(q -> Oratorio.tavolata(q, day)).findFirst().orElse(null);
		if (c == null) {
			return false;
		}
		Pagine.mostra(p, "rete:" + c.x() + "," + c.z());
		return true;
	}
}
