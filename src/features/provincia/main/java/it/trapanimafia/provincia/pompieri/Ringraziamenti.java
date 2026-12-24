package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.pompieri.Grazie.Dono;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/** The thanks of the people (phase 26 [VF-45]): what waits at the board for a player, the cake that is cut there for whoever is about, what one takes home to hang on a wall. Server thread. */
final class Ringraziamenti {
	static final AttachmentType<Grazie> GRAZIE = AttachmentRegistry.create(TrapaniIds.id("vvf_grazie"), b -> b.persistent(Grazie.CODEC).copyOnDeath());
	private static final String K = PaginaGrazie.K;
	private static final int FETTE = 8;

	/** A cake on its table: where, how many slices are left, who has had one. */
	private static final class Torta {
		int fette = FETTE;
		final Set<UUID> chi = new HashSet<>();
	}

	private static final Map<String, Torta> TORTE = new HashMap<>();
	/** What somebody is reading: the card or the letter just taken. */
	private static final Map<UUID, Dono> LETTI = new HashMap<>();
	private static final Map<UUID, Long> AVVISATI = new HashMap<>();

	private Ringraziamenti() {
	}

	static void clear() {
		TORTE.clear();
		LETTI.clear();
		AVVISATI.clear();
	}

	static Grazie di(ServerPlayer p) {
		return p.getAttachedOrElse(GRAZIE, Grazie.NIENTE);
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	static void register() {
		it.trapanimafia.TrapaniMafiaMod.LOGGER.debug("Ringraziamenti in {}", GRAZIE.identifier());
		Pagine.register("vvf_grazie", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Dono read = LETTI.get(p.getUUID());
				return read != null ? PaginaGrazie.letto(read) : PaginaGrazie.di(di(p), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("chiudi")) {
					LETTI.remove(p.getUUID());
				} else if (action.length() == 1 && LETTI.get(p.getUUID()) == null) {
					List<Dono> there = di(p).pronti(giorno(p));
					int k = action.charAt(0) - '0';
					Sedi.Sede s = Sedi.di(about);
					if (k >= 0 && k < there.size() && s != null && p.level() instanceof ServerLevel city) {
						prende(p, city, s, there.get(k));
					}
				}
			}
		});
		Usi.on((p, city, pos, state) -> fetta(p, city, pos), "torta_vvf");
		Usi.on((p, city, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(K + "disegno"));
			return true;
		}, "disegno_vvf");
		Usi.on((p, city, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(K + "targa"));
			return true;
		}, "targa_vvf");
	}

	/** Somebody has given a hand in a call. */
	static void aiutato(ServerPlayer p, Caso what, String town, long day) {
		p.setAttached(GRAZIE, di(p).aiuta(what, town, day));
	}

	/** Once a day, in the morning: something has come. */
	static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (hour < 10 || hour > 20) {
			return;
		}
		for (ServerPlayer p : city.getServer().getPlayerList().getPlayers()) {
			if (AVVISATI.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				AVVISATI.put(p.getUUID(), day);
				List<Dono> there = di(p).pronti(day);
				if (!there.isEmpty() && there.getLast().dal() == day) {
					PhoneService.notify(p, Component.translatable(Pompieri.K + "mittente"), "comune", Component.translatable(K + "sms." + there.getLast().tipo().id()));
				}
			}
		}
	}

	private static void prende(ServerPlayer p, ServerLevel city, Sedi.Sede s, Dono d) {
		switch (d.tipo()) {
			case BIGLIETTO, LETTERA -> {
				LETTI.put(p.getUUID(), d);
				city.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1f);
			}
			case TORTA -> {
				if (TORTE.containsKey(s.id())) {
					p.sendSystemMessage(Component.translatable(K + "torta.gia").withStyle(ChatFormatting.GRAY));
					return;
				}
				TORTE.put(s.id(), new Torta());
				SetUps.add(tavola(s));
				for (ServerPlayer q : city.players()) {
					if (Math.hypot(q.getX() - s.bx(), q.getZ() - s.bz()) < 40) {
						q.sendSystemMessage(Component.translatable(K + "torta.tagliata", Comuni.of(d.comune()).nome()).withStyle(ChatFormatting.GOLD));
					}
				}
			}
			default -> {
				ItemStack it = new ItemStack(Pieces.block(d.tipo() == Grazie.Tipo.DISEGNO ? "disegno_vvf" : "targa_vvf"));
				if (!p.getInventory().add(it)) {
					p.drop(it, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
				p.sendSystemMessage(Component.translatable(K + "preso." + d.tipo().id(), Comuni.of(d.comune()).nome()).withStyle(ChatFormatting.GOLD));
			}
		}
		p.setAttached(GRAZIE, di(p).prende(d));
	}

	/** A table by the board with the cake on it, where there is room. */
	private static SetUps.SetUp tavola(Sedi.Sede s) {
		int dx = s.way() == 1 ? 1 : s.way() == 3 ? -1 : 0, dz = s.way() == 0 ? -1 : s.way() == 2 ? 1 : 0;
		List<Supplier<Map<BlockPos, net.minecraft.world.level.block.state.BlockState>>> places = new ArrayList<>();
		for (int[] o : new int[][] {{3, 1}, {-3, 1}, {4, 2}, {-4, 2}, {3, 3}, {-3, 3}, {0, 4}, {5, 1}, {-5, 1}, {2, 5}}) {
			int x = s.bx() - dz * o[0] + dx * o[1], z = s.bz() + dx * o[0] + dz * o[1];
			places.add(() -> {
				int y = CityTerrain.standY(x, z);
				return new Pieces().add("tavolo_quadri", x, y, z, s.way()).add("torta_vvf", x, y + 1, z, s.way()).blocks();
			});
		}
		return new SetUps.SetUp("vvf/torta/" + s.id(), s.bx(), s.bz(), 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	private static boolean fetta(ServerPlayer p, ServerLevel city, BlockPos pos) {
		Sedi.Sede s = Sedi.all().stream().filter(o -> Math.hypot(o.bx() - pos.getX(), o.bz() - pos.getZ()) < 9).findFirst().orElse(null);
		Torta t = s == null ? null : TORTE.get(s.id());
		if (t == null) {
			p.sendOverlayMessage(Component.translatable(K + "torta"));
			return true;
		}
		if (!t.chi.add(p.getUUID())) {
			p.sendOverlayMessage(Component.translatable(K + "torta.bis").withStyle(ChatFormatting.YELLOW));
			return true;
		}
		t.fette--;
		p.getFoodData().eat(6, 0.5f);
		city.playSound(null, pos, SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5f, 1.2f);
		p.sendOverlayMessage(Component.translatable(K + "torta.fetta", t.fette).withStyle(ChatFormatting.GREEN));
		if (t.fette <= 0) {
			finita(s);
		}
		return true;
	}

	private static void finita(Sedi.Sede s) {
		TORTE.remove(s.id());
		SetUps.toglie("vvf/torta/" + s.id());
	}

	/** Those of the station eat too: a slice every now and then, while somebody looks on. */
	static void mangiano(ServerLevel city, long now) {
		if (now % 900 != 450 || TORTE.isEmpty()) {
			return;
		}
		for (Sedi.Sede s : Sedi.all()) {
			Torta t = TORTE.get(s.id());
			if (t != null && --t.fette <= 0) {
				finita(s);
			}
		}
	}
}
