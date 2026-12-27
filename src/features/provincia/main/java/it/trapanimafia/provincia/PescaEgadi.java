package it.trapanimafia.provincia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Fishing with a rod round the Egadi (phase 20 [NC3-120]): the notice on the quays of the islands says how the sea is divided, the counter of the town hall gives the permit after some days, and the rod
 * stops where it may not be cast, with the reason. What one takes is weighed: three kilos a day, then the rest stays in the sea. Everywhere else in the province one fishes as before.
 */
public final class PescaEgadi {
	private static final String KEY = "trapani_mafia.pesca_egadi.";

	/** What one has taken in the protected sea on a day, in grams. */
	private record Pescato(long giorno, int grammi) {
		static final Codec<Pescato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("giorno").forGetter(Pescato::giorno), Codec.INT.fieldOf("grammi").forGetter(Pescato::grammi)).apply(i, Pescato::new));
	}

	private static AttachmentType<Pescato> pescato;
	/** How many fish each had caught when last looked at, and on which day each has been told about zone A. */
	private static final Map<UUID, Integer> PRESI = new HashMap<>();
	private static final Map<UUID, Long> DETTO = new HashMap<>();

	/** How much the last one weighs, when somebody has already put it on the scales (phase 32 [NC3-118]); 0 when it has gone back. */
	public static volatile java.util.function.ToIntFunction<ServerPlayer> bilancia;

	private PescaEgadi() {
	}

	static void register() {
		pescato = AttachmentRegistry.create(TrapaniIds.id("pescato_egadi"), b -> b.persistent(Pescato.CODEC).copyOnDeath());
		UseItemCallback.EVENT.register((player, level, hand) -> player instanceof ServerPlayer p && level instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL
				&& p.getItemInHand(hand).getItem() instanceof FishingRodItem && p.fishing == null && !lancia(city, p) ? InteractionResult.FAIL : InteractionResult.PASS);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 10 == 3) {
				for (ServerPlayer p : level.players()) {
					guarda(level, p);
				}
			}
		});
		SetUps.register(day -> cartelli());
		Tocco.on((p, city, pos, state) -> {
			Pagine.mostra(p, "egadi");
			return true;
		}, "cartello_egadi");
		Pagine.register("egadi", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return regole(p);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				int[] at = Municipio.sede("favignana");
				if (action.equals("municipio") && at != null) {
					it.trapanimafia.provincia.fuoco.GrandeEvento.meta(p, at[0], at[1], KEY + "sportello");
				}
			}
		});
	}

	static void clear() {
		PRESI.clear();
		DETTO.clear();
	}

	private static int oggi(ServerPlayer p, long day) {
		Pescato had = p.getAttached(pescato);
		return had == null || had.giorno != day ? 0 : had.grammi;
	}

	private static Egadi.Esito esito(ServerPlayer p, long day) {
		return Egadi.canna(Egadi.di(p.getX(), p.getZ()), Municipio.pesca(p, day), Municipio.isolano(p), oggi(p, day));
	}

	/** Whether the rod may be cast here; if not, why. */
	private static boolean lancia(ServerLevel city, ServerPlayer p) {
		Egadi.Esito said = esito(p, CityCalendar.day(city.getOverworldClockTime()));
		if (said == Egadi.Esito.LIBERA) {
			return true;
		}
		p.sendSystemMessage(Component.translatable(KEY + said.name().toLowerCase(Locale.ROOT)).withStyle(said == Egadi.Esito.ZONA_A ? ChatFormatting.RED : ChatFormatting.GOLD));
		return false;
	}

	/** Weighs what has just been caught in the protected sea, and tells whoever swims or rows into zone A where they are. */
	private static void guarda(ServerLevel city, ServerPlayer p) {
		int now = p.getStats().getValue(Stats.CUSTOM.get(Stats.FISH_CAUGHT));
		Integer before = PRESI.put(p.getUUID(), now);
		if (p.isSpectator()) {
			return;
		}
		Egadi.Zona where = Egadi.di(p.getX(), p.getZ());
		if (where == Egadi.Zona.FUORI) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (before != null && now > before) {
			int weight = bilancia != null ? bilancia.applyAsInt(p) : Egadi.peso(city.getGameTime() * 31 + p.getUUID().getLeastSignificantBits() + now), sum = oggi(p, day) + weight;
			if (weight == 0) {
				return;
			}
			p.setAttached(pescato, new Pescato(day, sum));
			p.sendOverlayMessage(Component.translatable(KEY + (weight > Egadi.AL_GIORNO ? "preso_grosso" : "preso"), chili(weight), chili(sum)).withStyle(ChatFormatting.AQUA));
		}
		if (where == Egadi.Zona.A && (p.isInWater() || p.getVehicle() instanceof net.minecraft.world.entity.vehicle.boat.AbstractBoat) && city.getGameTime() % 100 == 3) {
			if (!Long.valueOf(day).equals(DETTO.put(p.getUUID(), day))) {
				p.sendSystemMessage(Component.translatable(KEY + "dentro_a").withStyle(ChatFormatting.RED));
			}
			p.sendOverlayMessage(Component.translatable(KEY + "riserva").withStyle(ChatFormatting.RED));
		}
	}

	private static String chili(int grams) {
		return String.format(Locale.ITALY, "%.1f", grams / 1000.0);
	}

	/** The notices, on each quay of the islands where a boat arrives. */
	public static List<SetUps.SetUp> cartelli() {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Fermate.Fermata f : Fermate.all()) {
			if (f.mezzo() != Fermate.Mezzo.NAVE || Egadi.di(f.x(), f.z()) == Egadi.Zona.FUORI) {
				continue;
			}
			List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
			for (int t = 0; t < 40; t++) {
				int h = CityHash.at(f.x() + t, f.z() - t, 0xE6A), x = f.x() + h % 19 - 9, z = f.z() + (h >> 8) % 19 - 9, way = h >> 16 & 3;
				places.add(() -> new Pieces().add("cartello_egadi", x, CityTerrain.groundY(x, z) + 1, z, way).blocks());
			}
			out.add(new SetUps.SetUp("egadi/cartello/" + f.comune(), f.x(), f.z(), 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size()))));
		}
		return out;
	}

	/** What the notice says, and how things stand for who reads it. */
	private static Pagina regole(ServerPlayer p) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(KEY + "titolo"));
		w.male(Component.translatable(KEY + "regola.a")).avviso(Component.translatable(KEY + "regola.b")).testo(Component.translatable(KEY + "regola.resto"));
		w.testo(Component.translatable(KEY + "regola.limiti")).riga();
		w.dato(Component.translatable(KEY + "qui"), Component.translatable(KEY + "zona." + Egadi.di(p.getX(), p.getZ()).key()));
		long until = Municipio.pescaFino(p);
		if (until >= day) {
			w.buono(Component.translatable(KEY + "permesso_si", until - day)).dato(Component.translatable(KEY + "oggi"), Component.translatable(KEY + "chili", chili(oggi(p, day))));
		} else {
			w.testo(Component.translatable(KEY + "permesso_no")).tasto(Component.translatable(KEY + "portami"), "municipio");
		}
		return w.piccolo(Component.translatable(KEY + "fonte")).pagina("egadi");
	}
}
