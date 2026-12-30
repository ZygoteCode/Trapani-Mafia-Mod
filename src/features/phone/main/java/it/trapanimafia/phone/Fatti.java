package it.trapanimafia.phone;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * What has really happened in the town, for the Gazzetta to tell (phase 32 [NC3-129]): at most twenty-four facts, each with its subject. The same subject is brought up to date, not told twice; the oldest go first. And nobody is named in the paper
 * who has not said yes: they are asked once. Server thread, but for what is pure.
 */
public final class Fatti {
	/** How many are kept, and for how many days they are news. */
	public static final int TANTI = 24, GIORNI = 3;

	/** @param tema what it is about: a new fact about the same replaces it; {@code testo} written as the headlines are, «key|argument|=as it is» */
	public record Fatto(String tema, NewsDesk.Foglio foglio, String testo, long giorno, double ora) {
		static final Codec<Fatto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("tema").forGetter(Fatto::tema), Codec.STRING.xmap(NewsDesk.Foglio::valueOf, NewsDesk.Foglio::name).fieldOf("foglio").forGetter(Fatto::foglio),
				Codec.STRING.fieldOf("testo").forGetter(Fatto::testo), Codec.LONG.fieldOf("giorno").forGetter(Fatto::giorno), Codec.DOUBLE.fieldOf("ora").forGetter(Fatto::ora)).apply(i, Fatto::new));
	}

	private static DelMondo<List<Fatto>> dati;
	/** Whether somebody wants their name in the paper; nothing as long as they have not been asked. */
	private static AttachmentType<Boolean> NOME;

	private Fatti() {
	}

	static void register() {
		dati = new DelMondo<>("fatti_della_citta", Fatto.CODEC.listOf(), List.of());
		NOME = AttachmentRegistry.create(TrapaniIds.id("nome_sulla_gazzetta"), b -> b.persistent(Codec.BOOL).copyOnDeath());
	}

	/** The register with one more fact in it, the newest last. Pure. */
	public static List<Fatto> con(List<Fatto> all, Fatto f) {
		List<Fatto> out = new ArrayList<>(all);
		out.removeIf(o -> o.tema.equals(f.tema) || f.giorno - o.giorno > GIORNI);
		out.add(f);
		while (out.size() > TANTI) {
			out.removeFirst();
		}
		return List.copyOf(out);
	}

	/** Something has happened: {@code words} are the arguments of the headline, a key or «=» and what is to be printed as it is. */
	public static void accade(MinecraftServer server, NewsDesk.Foglio page, String about, String key, String... words) {
		long clock = server.overworld().getOverworldClockTime();
		StringBuilder text = new StringBuilder(key);
		for (String w : words) {
			text.append('|').append(w.replace('|', '/').replace('#', '/'));
		}
		dati.salva(server, con(dati.di(server), new Fatto(about, page, text.toString(), CityCalendar.day(clock), CityCalendar.hour(clock))));
	}

	/** What a page has to tell on a day: of the day itself and of the two before, the newest first. */
	public static List<String> di(MinecraftServer server, NewsDesk.Foglio page, long day) {
		return di(dati.di(server), page, day);
	}

	/** The same, from a register. Pure. */
	public static List<String> di(List<Fatto> all, NewsDesk.Foglio page, long day) {
		List<String> out = new ArrayList<>();
		for (int k = all.size() - 1; k >= 0; k--) {
			Fatto f = all.get(k);
			if (f.foglio == page && f.giorno <= day && day - f.giorno < GIORNI) {
				out.add(f.testo);
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ whose name

	/** What the paper writes of somebody: their name if they have said yes, «a reader» if they have said no. Whoever has never been asked is asked, and the news goes out with the answer. */
	public static void chi(ServerPlayer p, Consumer<String> goes) {
		Boolean yes = p.getAttached(NOME);
		if (yes != null) {
			goes.accept(nome(p, yes));
			return;
		}
		String k = "trapani_mafia.gazzetta.nome.";
		Scelte.chiedi(p, Component.translatable(k + "titolo"), Component.translatable(k + "domanda"), List.of(new Scelte.Opzione(Component.translatable(k + "si"), who -> {
			who.setAttached(NOME, true);
			goes.accept(nome(who, true));
		}), Scelte.Opzione.esce(Component.translatable(k + "no"), who -> {
			who.setAttached(NOME, false);
			goes.accept(nome(who, false));
		})));
	}

	private static String nome(ServerPlayer p, boolean yes) {
		return yes ? "=" + p.getGameProfile().name() : "trapani_mafia.gazzetta.nome.lettore";
	}

	/** Somebody has changed their mind. */
	public static void scrivi(ServerPlayer p, boolean yes) {
		p.setAttached(NOME, yes);
	}
}
