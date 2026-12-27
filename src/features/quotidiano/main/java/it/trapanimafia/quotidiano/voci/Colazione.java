package it.trapanimafia.quotidiano.voci;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Granita and brioche (phase 32 [AD-85]): in summer, before eleven, one with the other. There are four versions, lemon, almond, mulberry, jasmine, and one tries them all before having an opinion. At a table by the sea they are still discussing where one
 * begins the brioche. Server thread.
 */
final class Colazione {
	static final List<String> VERSIONI = List.of("granita_limone", "granita_mandorla", "granita_gelsi", "scursunera");
	private static final String BRIOCHE = "brioche";
	/** Within how many ticks one goes with the other; from which hour to which it is breakfast. */
	private static final int INSIEME = 20 * 75;
	private static final double DA = 6, A = 11.5;

	/** Which versions one has tried, how many mornings, the last of them. */
	record Mattine(List<String> provate, int quante, long ultima) {
		static final Codec<Mattine> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.listOf().optionalFieldOf("provate", List.of()).forGetter(Mattine::provate), Codec.INT.optionalFieldOf("quante", 0).forGetter(Mattine::quante),
				Codec.LONG.optionalFieldOf("ultima", -1L).forGetter(Mattine::ultima)).apply(i, Mattine::new));
		static final Mattine NESSUNA = new Mattine(List.of(), 0, -1);
	}

	private static final AttachmentType<Mattine> DATO = AttachmentRegistry.create(TrapaniIds.id("granita_e_brioche"), b -> b.persistent(Mattine.CODEC).copyOnDeath());
	private static final Map<UUID, Map<String, Integer>> CONTATI = new HashMap<>();
	private static final Map<UUID, long[]> QUANDO = new HashMap<>();

	private Colazione() {
	}

	static void clear() {
		CONTATI.clear();
		QUANDO.clear();
	}

	static void register() {
		DATO.identifier();
		// the mulberries ripen in May, and what has been frozen of them lasts until August
		ShopCatalog.stagionale((kind, ref, day) -> gelsi(kind, Tempo.mese(day)) ? List.of(new ShopCatalog.Offer("trapani_mafia:granita_gelsi", 320, 20)) : List.of());
		Giornate.gioco("granita", Colazione::discute);
	}

	/** Pure. */
	static boolean gelsi(PoiKind kind, int month) {
		return month >= 5 && month <= 8 && (kind == PoiKind.ICE_CREAM || kind == PoiKind.BAR || kind == PoiKind.CAFE || kind == PoiKind.PASTRY);
	}

	static void secondo(ServerLevel city, long day, double hour) {
		long now = city.getGameTime();
		for (ServerPlayer p : city.players()) {
			Map<String, Integer> had = CONTATI.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
			long[] when = QUANDO.computeIfAbsent(p.getUUID(), k -> new long[] {-10_000, -10_000});
			for (String s : VERSIONI) {
				if (cresciuto(p, had, s)) {
					when[0] = now;
					Mattine m = p.getAttachedOrElse(DATO, Mattine.NESSUNA);
					if (!m.provate.contains(s)) {
						List<String> all = new ArrayList<>(m.provate);
						all.add(s);
						p.setAttached(DATO, new Mattine(List.copyOf(all), m.quante, m.ultima));
						Vita.scrive(p, ChatFormatting.AQUA, "granita.versione." + s, all.size(), VERSIONI.size());
						if (all.size() == VERSIONI.size()) {
							Vita.scrive(p, ChatFormatting.GOLD, "granita.tutte");
						}
					}
				}
			}
			if (cresciuto(p, had, BRIOCHE)) {
				when[1] = now;
			}
			Mattine m = p.getAttachedOrElse(DATO, Mattine.NESSUNA);
			if (m.ultima != day && hour >= DA && hour <= A && DailyEvents.summer(day) && now - when[0] < INSIEME && now - when[1] < INSIEME) {
				p.setAttached(DATO, new Mattine(m.provate, m.quante + 1, day));
				p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 12, 0, false, false, true));
				Vita.scrive(p, ChatFormatting.GREEN, "granita.rito." + m.quante % 4, m.quante + 1);
			}
		}
	}

	private static boolean cresciuto(ServerPlayer p, Map<String, Integer> had, String thing) {
		int now = p.getStats().getValue(Stats.ITEM_USED.get(BuiltInRegistries.ITEM.getValue(TrapaniIds.id(thing))));
		Integer before = had.put(thing, now);
		return before != null && now > before;
	}

	/** At the table by the sea: from where one begins the brioche. */
	private static void discute(ServerPlayer p, Momento m) {
		long day = Vita.giorno(p);
		String k = "trapani_mafia.granita.discute";
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int a = 0; a < 3; a++) {
			int answer = a;
			options.add(new Scelte.Opzione(Component.translatable(k + "." + a), who -> {
				var there = Giornate.chi((ServerLevel) who.level(), m);
				for (int n = 0; n < there.size() && n < 2; n++) {
					Vita.dice(there.get(n), "granita.discute." + answer + ".dice." + n);
					Vita.affetto(who, there.get(n).resident(), 1);
				}
				Giornate.compiuta(who, m.id(), day);
			}));
		}
		Scelte.chiedi(p, Component.translatable(m.chiave("nome")), Component.translatable(k), options);
	}
}
