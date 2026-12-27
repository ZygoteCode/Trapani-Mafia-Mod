package it.trapanimafia.quotidiano.voci;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The larder of the year (phase 32 [AD-53]): in every month three things that belong to it, from the oranges of January to the buccellati of December. The shops that would have them put them in the window in that month; whoever eats one in its
 * month ticks it off, and by the end of the year has eaten the year. The table is in data ({@code quotidiano/stagioni.json}). Server thread; the page and the shelf are pure.
 */
final class Stagioni {
	static final String APP = "stagioni", K = "trapani_mafia.stagioni.";
	/** What one has eaten in its month: «month/thing». */
	private static final AttachmentType<List<String>> ASSAGGIATI = AttachmentRegistry.create(TrapaniIds.id("stagioni_assaggiate"), b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());
	private static final Map<UUID, Map<String, Integer>> CONTATI = new HashMap<>();

	private Stagioni() {
	}

	static void clear() {
		CONTATI.clear();
	}

	/** The three things of a month, from 1 to 12. */
	static List<String> mese(int month) {
		List<String> out = new ArrayList<>();
		for (JsonElement e : Dati.di("stagioni", "mesi").getAsJsonArray().get(month - 1).getAsJsonArray()) {
			out.add(e.getAsString());
		}
		return out;
	}

	/** What the shops of a kind put on the shelf in the month of a day, whether they have it on the others or not. Pure. */
	static List<ShopCatalog.Offer> scaffale(PoiKind kind, long ref, long day) {
		JsonObject shops = Dati.di("stagioni", "botteghe").getAsJsonObject();
		List<ShopCatalog.Offer> out = new ArrayList<>();
		for (String s : mese(Tempo.mese(day))) {
			JsonObject o = shops.getAsJsonObject(s);
			if (o.get("dove").getAsString().equals(kind.name())) {
				out.add(new ShopCatalog.Offer("trapani_mafia:" + s, o.get("prezzo").getAsInt(), o.get("scorta").getAsInt()));
			}
		}
		return out;
	}

	private static Item cosa(String id) {
		return BuiltInRegistries.ITEM.getValue(TrapaniIds.id(id));
	}

	static void register() {
		ASSAGGIATI.identifier();
		ShopCatalog.stagionale(Stagioni::scaffale);
		Pagine.app(APP, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Stagioni.pagina(Tempo.mese(Vita.giorno(p)), p.getAttachedOrElse(ASSAGGIATI, List.of()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				// one eats, and reads
			}
		});
	}

	/** This month, what was missed, what comes. Pure but for the names of the things. */
	static Pagina pagina(int month, List<String> eaten) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).piccolo(Component.translatable(K + "come", eaten.size(), 36)).riga().titolo(Component.translatable(K + "mese." + month));
		for (String s : mese(month)) {
			Component name = Component.translatable("item.trapani_mafia." + s);
			if (eaten.contains(month + "/" + s)) {
				w.buono(Component.translatable(K + "fatto", name));
			} else {
				w.testo(name);
			}
			w.piccolo(Component.translatable(K + "perche." + month + "." + s));
		}
		int next = month % 12 + 1;
		w.riga().titolo(Component.translatable(K + "poi", Component.translatable(K + "mese." + next)));
		for (String s : mese(next)) {
			w.piccolo(Component.translatable("item.trapani_mafia." + s));
		}
		w.riga().piccolo(Component.translatable(K + "anno"));
		Disegno year = new Disegno(26).pieno(0, 0, Disegno.LARGO, 26, 0xE9E2D0); // a jar for each month, as full as one has eaten of it
		for (int m = 1; m <= 12; m++) {
			int n = 0, x = 2 + (m - 1) * 15;
			for (String s : mese(m)) {
				n += eaten.contains(m + "/" + s) ? 1 : 0;
			}
			year.pieno(x, 5, x + 12, 24, 0xFFFFFF).pieno(x + 1, 2, x + 11, 5, m == month ? 0xB5562F : 0x8A7A66);
			if (n > 0) {
				year.pieno(x + 1, 23 - n * 6, x + 11, 23, n == 3 ? 0x3E8F52 : 0xE0A526);
			}
		}
		return w.disegno(year).pagina(APP);
	}

	/** Every second: whoever has eaten one of the three. */
	static void secondo(ServerLevel city, long day) {
		int month = Tempo.mese(day);
		List<String> three = mese(month);
		for (ServerPlayer p : city.players()) {
			Map<String, Integer> had = CONTATI.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
			for (String s : three) {
				Item item = cosa(s);
				int now = p.getStats().getValue(Stats.ITEM_USED.get(item));
				Integer before = had.put(s, now);
				String key = month + "/" + s;
				List<String> eaten = p.getAttachedOrElse(ASSAGGIATI, List.of());
				if (before != null && now > before && !eaten.contains(key)) {
					List<String> next = new ArrayList<>(eaten);
					next.add(key);
					p.setAttached(ASSAGGIATI, List.copyOf(next));
					Vita.scrive(p, ChatFormatting.GREEN, "stagioni.assaggiato", Component.translatable("item.trapani_mafia." + s), next.size(), 36);
					if (three.stream().allMatch(o -> next.contains(month + "/" + o))) {
						Vita.scrive(p, ChatFormatting.GOLD, next.size() >= 36 ? "stagioni.anno_intero" : "stagioni.mese_intero", Component.translatable(K + "mese." + month));
						FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, next.size() >= 36 ? 5 : 1));
					}
				}
			}
		}
	}
}
