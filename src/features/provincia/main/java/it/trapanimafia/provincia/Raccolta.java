package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.ColturaBlock;
import it.trapanimafia.world.Colture;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.Verde;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * A day in the fields (phase 20 [PV-19, PV-20, PV-21]): in the harvest of the grapes, of the olives, of the melons, whoever is at work in a field takes on a pair of hands. One goes along the row
 * and picks, twelve plants to a basket, empties it in the bin at the edge of the field, and is paid by the basket, with a regular contract and never under the wage of the province: that is said
 * from the first word. What is picked grows back only on another day; the plants stay as they are. Ten baskets are a day.
 */
public final class Raccolta implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.raccolta.";
	static final int CESTA = 12, GIORNATA = 10;
	/** What a basket is paid, in cents: ten of them make the wage of a day. */
	static final long A_CESTA = 720;

	private static final class Turno {
		final String cosa, comune;
		final int x, z;
		final long day;
		final Set<Long> presi = new HashSet<>();
		int cesta, fatte;

		Turno(String cosa, String comune, int x, int z, long day) {
			this.cosa = cosa;
			this.comune = comune;
			this.x = x;
			this.z = z;
			this.day = day;
		}
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	private static final it.trapanimafia.core.Oggi FATTO = new it.trapanimafia.core.Oggi("raccolta");

	private Raccolta() {
	}

	static void register() {
		DialogueOptions.register(new Raccolta());
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
				return InteractionResult.PASS;
			}
			Turno t = TURNI.get(p.getUUID());
			return t == null ? InteractionResult.PASS : coglie(city, p, t, hit.getBlockPos());
		});
		// who leaves the game is paid for the baskets already emptied: nothing owed stays only in memory
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			Turno t = TURNI.remove(handler.player.getUUID());
			if (t != null && t.fatte > 0) {
				fine(handler.player, t);
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 14 && !TURNI.isEmpty()) {
				tick(level);
			}
		});
	}

	/** What is on a plant that can be picked now: vino, olio, melone; null for anything else. */
	static String frutto(BlockState s, long day) {
		boolean ripe = s.getBlock() instanceof ColturaBlock && s.getValue(ColturaBlock.FASE) == 2;
		if (ripe && (s.is(Colture.VITE) || s.is(Colture.ALBERELLO))) {
			return "vino";
		}
		if (ripe && s.is(Colture.MELONE)) {
			return "melone";
		}
		return s.is(Verde.FOGLIE_OLIVO) && Filiera.di("olio").raccoglie(day) ? "olio" : null;
	}

	/** What is being picked in a comune now by who works in its fields: the first in season of what it lives on. */
	static String stagione(String comune, long day) {
		for (Filiera f : Filiera.del(comune)) {
			if (f.alLavoro(day) && (f.id().equals("vino") || f.id().equals("olio") || f.id().equals("melone"))) {
				return f.id();
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ taken on

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String town = r.activity == Activity.CAMPI ? Paesani.town(r.id()) : null;
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		if (town == null || npc.distanceTo(p) > 8 || stagione(town, day) == null) {
			return;
		}
		if (TURNI.containsKey(p.getUUID())) {
			out.add(new DialogueOptions.Option("raccolta_fine", Component.translatable(KEY + "opzione.fine"), 16));
		} else if (FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			out.add(new DialogueOptions.Option("raccolta", Component.translatable(KEY + "opzione." + stagione(town, day)), 15));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("raccolta_fine")) {
			Turno t = TURNI.remove(p.getUUID());
			if (t != null) {
				fine(p, t);
				return dice("basta", r, "");
			}
			return null;
		}
		String town = id.equals("raccolta") && r.activity == Activity.CAMPI ? Paesani.town(r.id()) : null;
		if (town == null || !(p.level() instanceof ServerLevel city) || TURNI.containsKey(p.getUUID())) {
			return null;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		String what = stagione(town, day);
		if (what == null || FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			return null;
		}
		int x = npc.getBlockX(), z = npc.getBlockZ();
		TURNI.put(p.getUUID(), new Turno(what, town, x, z, day));
		SetUps.add(cassone(p.getUUID(), what, x, z, CityCalendar.hour(city.getOverworldClockTime())));
		p.sendSystemMessage(Component.translatable(KEY + "comincia." + what, CESTA, Money.format(A_CESTA), GIORNATA).withStyle(ChatFormatting.YELLOW));
		return dice("si", r, Money.format(A_CESTA));
	}

	private static DialogueOptions.Reply dice(String what, Resident r, String arg) {
		String key = KEY + "dice." + what + "." + r.identity().index() % 2;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key, arg), ModLang.text(ModLang.ITALIAN, key, arg), ModLang.text(ModLang.ENGLISH, key, arg), "comune"));
	}

	/** The bin the baskets are emptied in, at the first place with room near who has taken one on. */
	public static SetUps.SetUp cassone(UUID who, String what, int x, int z, double hour) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		String piece = what.equals("olio") ? "cassetta_olive" : what.equals("melone") ? "cassa_legno" : "cassone_uva_bianca";
		for (int r = 1; r <= 6; r++) {
			for (int k = 0; k < 8; k++) {
				int px = x + (int) Math.round(r * Math.cos(k * Math.PI / 4)), pz = z + (int) Math.round(r * Math.sin(k * Math.PI / 4)), way = k & 3;
				places.add(() -> new Pieces().add(piece, px, CityTerrain.streetY(px, pz) + 1, pz, way).blocks());
			}
		}
		return new SetUps.SetUp("raccolta/" + who, x, z, Math.max(0, hour - 0.2), 24, places.getFirst(), places.subList(1, places.size()));
	}

	// ------------------------------------------------------------------ along the rows

	private static InteractionResult coglie(ServerLevel city, ServerPlayer p, Turno t, BlockPos at) {
		BlockState s = city.getBlockState(at);
		String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		if (name.startsWith("cassone_uva") || name.equals("cassetta_olive") || name.equals("cassa_legno")) {
			if (t.cesta == 0) {
				p.sendOverlayMessage(Component.translatable(KEY + "vuota").withStyle(ChatFormatting.GRAY));
				return InteractionResult.SUCCESS;
			}
			if (t.cesta < CESTA) {
				p.sendOverlayMessage(Component.translatable(KEY + "mezza", t.cesta, CESTA).withStyle(ChatFormatting.GRAY));
				return InteractionResult.SUCCESS;
			}
			t.cesta = 0;
			t.fatte++;
			city.playSound(null, at, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1f, 0.8f);
			p.sendOverlayMessage(Component.translatable(KEY + "svuotata", t.fatte, GIORNATA).withStyle(ChatFormatting.GREEN));
			if (t.fatte >= GIORNATA) {
				TURNI.remove(p.getUUID());
				fine(p, t);
			}
			return InteractionResult.SUCCESS;
		}
		if (!t.cosa.equals(frutto(s, t.day))) {
			return InteractionResult.PASS;
		}
		if (t.cesta >= CESTA) {
			p.sendOverlayMessage(Component.translatable(KEY + "piena").withStyle(ChatFormatting.YELLOW));
			return InteractionResult.SUCCESS;
		}
		// one plant once: for a tree a branch, that is so many leaves together
		long key = t.cosa.equals("olio") ? BlockPos.asLong(at.getX() >> 1, at.getY() >> 1, at.getZ() >> 1) : at.asLong();
		if (!t.presi.add(key)) {
			p.sendOverlayMessage(Component.translatable(KEY + "gia_colta").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		t.cesta++;
		city.playSound(null, at, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 0.8f, 0.9f + city.getRandom().nextFloat() * 0.2f);
		p.sendOverlayMessage(Component.translatable(KEY + (t.cesta == CESTA ? "piena" : "cesta"), t.cesta, CESTA).withStyle(t.cesta == CESTA ? ChatFormatting.YELLOW : ChatFormatting.WHITE));
		return InteractionResult.SUCCESS;
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Iterator<Map.Entry<UUID, Turno>> i = TURNI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Turno> e = i.next();
			Turno t = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null) {
				i.remove();
				continue;
			}
			if (t.day != day || hour >= 20 || Math.hypot(p.getX() - t.x, p.getZ() - t.z) > 260) {
				i.remove();
				fine(p, t);
			}
		}
	}

	/** The end of the day: what one has picked, paid, and a word about it. */
	private static void fine(ServerPlayer p, Turno t) {
		FATTO.put(p.getUUID(), t.day);
		if (t.fatte == 0) {
			p.sendSystemMessage(Component.translatable(KEY + "niente").withStyle(ChatFormatting.GRAY));
			return;
		}
		long pay = t.fatte * A_CESTA;
		String town = Comuni.of(t.comune).nome();
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.raccolta", town);
		StatoProvincia s = ProvinciaServer.today(p.level().getServer());
		s.muovi(t.comune, Problema.SPOPOLAMENTO, 0.05 * t.fatte);
		ProvinciaServer.save(p.level().getServer());
		p.sendSystemMessage(Component.translatable(KEY + (t.fatte >= GIORNATA ? "giornata" : "fine"), t.fatte, Money.format(pay), town).withStyle(ChatFormatting.GREEN));
	}
}
