package it.trapanimafia.quotidiano.voci;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A postcard from far away (phase 32 [AD-84]): whoever is old, and has somebody who left, gets one now and then, and has not the right glasses. One reads it to them, and writes two lines back under dictation; a week later there is an answer. There are
 * more people of these parts elsewhere than here. Server thread; the page is pure.
 */
final class Cartoline implements DialogueOptions.Provider {
	/** What one has written for somebody: which of the three ways, on which day, whether one has heard how it went. */
	record Scritta(String chi, int carta, int come, long giorno, boolean saputo) {
		static final Codec<Scritta> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("chi").forGetter(Scritta::chi), Codec.INT.fieldOf("carta").forGetter(Scritta::carta), Codec.INT.fieldOf("come").forGetter(Scritta::come),
				Codec.LONG.fieldOf("giorno").forGetter(Scritta::giorno), Codec.BOOL.optionalFieldOf("saputo", false).forGetter(Scritta::saputo)).apply(i, Scritta::new));
	}

	/** How many postcards there are, each from its own place; how many ways to answer. */
	static final int CARTE = 8, MODI = 3;
	/** After how many days the answer is there; for how many days of the week the postcard is in the pocket. */
	static final int RISPOSTA = 7, IN_TASCA = 4;
	static final String FOGLIO = "cartolina", K = "trapani_mafia.cartoline.";
	private static final AttachmentType<List<Scritta>> SCRITTE = AttachmentRegistry.create(TrapaniIds.id("cartoline_scritte"), b -> b.persistent(Scritta.CODEC.listOf()).copyOnDeath());
	private static final Map<UUID, Long> CHIAMATI = new HashMap<>();

	private Cartoline() {
	}

	static void clear() {
		CHIAMATI.clear();
	}

	/** Which postcard somebody has in their pocket on a day, or −1: one old person in eleven, for some days of a week. Pure. */
	static int carta(UUID who, int age, long day) {
		if (age < 66 || Math.floorMod(day, 7L) >= IN_TASCA) {
			return -1;
		}
		long h = CityHash.mix(who.getLeastSignificantBits() ^ Math.floorDiv(day, 7L) * 7_351);
		return Math.floorMod(h, 11L) != 0 ? -1 : (int) Math.floorMod(who.getMostSignificantBits() ^ 0x77L, (long) CARTE); // the one who has left is always the same
	}

	private static Scritta ultima(ServerPlayer p, String who) {
		return p.getAttachedOrElse(SCRITTE, List.of()).stream().filter(s -> s.chi.equals(who)).reduce((a, b) -> b).orElse(null);
	}

	static void register() {
		SCRITTE.identifier();
		DialogueOptions.register(new Cartoline());
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Resident r = ResidentsFeature.census().get(UUID.fromString(about));
				int card = r == null ? -1 : carta(r.id(), r.identity().age(), Vita.giorno(p));
				Scritta had = ultima(p, about);
				return card < 0 ? null : foglio(card, r.identity().firstName(), had != null && Vita.giorno(p) - had.giorno < RISPOSTA ? had.come : -1);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Resident r = ResidentsFeature.census().get(UUID.fromString(about));
				long day = Vita.giorno(p);
				int card = r == null ? -1 : carta(r.id(), r.identity().age(), day), how = Integer.parseInt(action);
				Scritta had = ultima(p, about);
				if (card < 0 || how < 0 || how >= MODI || had != null && day - had.giorno < RISPOSTA) {
					return;
				}
				List<Scritta> all = new ArrayList<>(p.getAttachedOrElse(SCRITTE, List.of()));
				all.removeIf(s -> s.chi.equals(about));
				all.add(new Scritta(about, card, how, day, false));
				while (all.size() > 30) {
					all.removeFirst();
				}
				p.setAttached(SCRITTE, List.copyOf(all));
				Vita.affetto(p, r, 3);
				CittadinoEntity e = ResidentsFeature.director().entityOf(r.id());
				if (e != null) {
					e.gesture(Gesto.SALUTA);
					Vita.dice(e, "cartoline.scritto." + how);
				}
			}
		});
	}

	/** The picture on one side, the words on the other, and what to write back. {@code how} what has been written already, or −1. Pure. */
	static Pagina foglio(int card, String whose, int how) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "per", whose)).disegno(veduta(card)).piccolo(Component.translatable(K + "da." + card)).testo(Component.translatable(K + "testo." + card)).riga();
		if (how >= 0) {
			return w.buono(Component.translatable(K + "modo." + how)).pagina(FOGLIO);
		}
		w.piccolo(Component.translatable(K + "detta", whose));
		for (int k = 0; k < MODI; k++) {
			w.tasto(Component.translatable(K + "modo." + k), FOGLIO + ":" + k);
		}
		return w.pagina(FOGLIO);
	}

	/** Eight views, in a few strokes: the tram in the fog, the chimneys, the summer at Christmas, the snow, the tower of the mine, the balconies, the umbrella, the square. */
	static Disegno veduta(int card) {
		int l = Disegno.LARGO, h = 78;
		Disegno d = new Disegno(h).pieno(0, 0, l, h, 0xFFFFFF).pieno(3, 3, l - 3, h - 3, new int[] {0xC9CED3, 0xA9C4DA, 0x7FC8EE, 0xD9E6F0, 0xB9C7CF, 0x9FD0EC, 0x9AA6B2, 0xE8D7B0}[card]);
		int g = h - 20;
		switch (card) {
			case 0 -> d.pieno(3, g, l - 3, h - 3, 0x8D9299).pieno(20, 20, 46, g, 0xB5A08A).pieno(l - 54, 14, l - 24, g, 0xA8927C).pieno(60, g - 20, 118, g - 2, 0xD8762C).pieno(64, g - 17, 114, g - 10, 0x3A4A56).linea(0x3A4A56, 3, 12, l - 3, 10).linea(0x3A4A56, 88, g - 20, 94, 11);
			case 1 -> d.pieno(3, g, l - 3, h - 3, 0x6E8B4A).pieno(24, 24, 30, g, 0xA85A44).pieno(38, 18, 44, g, 0xA85A44).pieno(52, 34, 120, g, 0x9AA0A6).poligono(0x5E6B7A, 52, 34, 69, 26, 86, 34).poligono(0x5E6B7A, 86, 34, 103, 26, 120, 34).poligono(0xF4F7FA, 27, 20, 40, 8, 52, 12, 36, 20);
			case 2 -> d.pieno(3, g - 8, l - 3, g + 4, 0x2E86B4).pieno(3, g + 4, l - 3, h - 3, 0xF0DDA6).pieno(l - 40, 9, l - 26, 23, 0xF4C542).poligono(0x3E8F52, 40, g + 6, 50, 26, 60, g + 6).pieno(48, g + 6, 52, g + 12, 0x7A5234).pieno(46, 30, 48, 32, 0xD83A33).pieno(52, 38, 54, 40, 0xF4C542);
			case 3 -> {
				d.pieno(3, g, l - 3, h - 3, 0xFFFFFF).pieno(30, 26, 84, g, 0xA8483C).poligono(0xFFFFFF, 26, 27, 57, 12, 88, 27).pieno(40, 34, 50, 44, 0xF4DC8A).pieno(64, 34, 74, 44, 0xF4DC8A).pieno(30, g - 12, 84, g, 0xF4F7FA);
				for (int k = 0; k < 26; k++) {
					d.pieno(6 + k * 37 % (l - 14), 6 + k * 23 % (g - 8), 8 + k * 37 % (l - 14), 8 + k * 23 % (g - 8), 0xFFFFFF);
				}
			}
			case 4 -> d.pieno(3, g, l - 3, h - 3, 0x55606A).poligono(0x3A3F45, 3, g, 40, 30, 78, g).linea(0x2A2E33, 104, g, 116, 14).linea(0x2A2E33, 132, g, 120, 14).linea(0x2A2E33, 107, 44, 129, 44).pieno(110, 9, 126, 15, 0x2A2E33).pieno(113, 5, 123, 19, 0x6A737C);
			case 5 -> d.pieno(3, g, l - 3, h - 3, 0x8A7A66).pieno(18, 18, 58, g, 0xE8B23A).pieno(58, 12, 98, g, 0x3A6FB4).pieno(98, 22, 138, g, 0xC2453A).pieno(26, 28, 34, 40, 0x3A4A56).pieno(66, 22, 74, 34, 0xF4EFE0).pieno(106, 30, 114, 42, 0x3A4A56).pieno(22, 40, 54, 42, 0x2A2E33).pieno(62, 34, 94, 36, 0x2A2E33);
			case 6 -> {
				d.pieno(3, g, l - 3, h - 3, 0x5E6B7A).pieno(20, 16, 40, g, 0x7A6A5A).pieno(24, 10, 36, 16, 0x7A6A5A).pieno(90, 40, 96, g, 0x2A2E33).poligono(0x24262B, 74, 42, 82, 30, 93, 26, 104, 30, 112, 42).pieno(118, g - 16, 146, g - 2, 0xC2352B).pieno(121, g - 13, 143, g - 8, 0xDDE6EA);
				for (int k = 0; k < 14; k++) {
					d.linea(0x3A6FB4, 10 + k * 12, 8 + k * 19 % 30, 8 + k * 12, 14 + k * 19 % 30);
				}
			}
			default -> d.pieno(3, g, l - 3, h - 3, 0xB9A789).pieno(16, 30, 120, g, 0xD9C6A0).poligono(0xF4F1EA, 60, 30, 68, 8, 76, 30).poligono(0xF4F1EA, 40, 30, 45, 16, 50, 30).poligono(0xF4F1EA, 86, 30, 91, 16, 96, 30).pieno(62, 40, 74, g, 0x7A5234);
		}
		return d;
	}

	/** Now and then, near one who has a postcard: «You who can see…». */
	static void secondo(ServerLevel city, long day, double hour) {
		if (hour < 8 || hour > 20 || city.getGameTime() % 100 >= 20) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(6, 2, 6), c -> c.resident() != null && !c.speaking())) {
				Resident r = e.resident();
				Scritta had = ultima(p, r.id().toString());
				boolean told = had != null && !had.saputo && day - had.giorno >= RISPOSTA, asks = had == null || day - had.giorno >= RISPOSTA;
				if ((told || asks && carta(r.id(), r.identity().age(), day) >= 0) && CHIAMATI.getOrDefault(r.id(), -1L) != day) {
					CHIAMATI.put(r.id(), day);
					e.face(p, 100);
					e.gesture(Gesto.SALUTA);
					Vita.dice(e, told ? "cartoline.novita" : "cartoline.chiama." + Math.floorMod(r.id().hashCode(), 3));
					break;
				}
			}
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = Vita.giorno(p);
		Scritta had = ultima(p, r.id().toString());
		if (had != null && !had.saputo && day - had.giorno >= RISPOSTA) {
			out.add(new DialogueOptions.Option("cartolina/esito", Component.translatable(K + "opzione.esito"), 21));
		} else if ((had == null || day - had.giorno >= RISPOSTA) && carta(r.id(), r.identity().age(), day) >= 0) {
			out.add(new DialogueOptions.Option("cartolina/leggi", Component.translatable(K + "opzione.leggi"), 22));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("cartolina/leggi")) {
			Pagine.mostra(p, FOGLIO + ":" + r.id());
			return new DialogueOptions.Reply(null, true);
		}
		if (!id.equals("cartolina/esito")) {
			return null;
		}
		Scritta had = ultima(p, r.id().toString());
		if (had == null || had.saputo) {
			return null;
		}
		p.setAttached(SCRITTE, p.getAttachedOrElse(SCRITTE, List.of()).stream().map(s -> s == had ? new Scritta(s.chi, s.carta, s.come, s.giorno, true) : s).toList());
		Vita.affetto(p, r, 3);
		Vita.sotto(p, ChatFormatting.GREEN, "cartoline.grazie");
		return DialogueOptions.Reply.of(Spoken.key(K + "esito." + had.come + "." + Math.floorMod(r.id().hashCode() + had.carta, 2)));
	}
}
