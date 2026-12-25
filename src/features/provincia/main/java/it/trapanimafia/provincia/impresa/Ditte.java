package it.trapanimafia.provincia.impresa;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The firms of the others (leftover of the third phase): forty enterprises of the province, with invented names, that live on the tenders of the towns. Who wins takes people on, who does not win
 * for a year lets them go, and at last shuts; then somebody else opens. Now and then there is one that offers too little to be true: whoever signs for it is ninety-one and believes to have
 * opened a kiosk. A player who takes part in a tender has these before them, and reads who has won.
 */
public final class Ditte {
	/** One of them. Mutable, saved as its fields. */
	public static final class Ditta {
		public String nome = "", mestiere = "", comune = "", titolare = "";
		/** The people who work there, how well it is known, how much it usually takes off the price, of a hundred. */
		public int mani, fama, ribasso;
		/** Since when it is open; the tenders of this year, won and lost. */
		public long aperta;
		public int vinte, perse;
		/** Whether who signs is not who decides; and since when the Prefecture has stopped it, or -1. */
		public boolean ombra;
		public long fermata = -1;
	}

	/** An offer in an envelope: whose, how much under the price. */
	public record Offerta(Ditta ditta, int ribasso) {
	}

	/** How many take part in a tender besides the player, at the most; how low is too low for a firm nobody knows. */
	static final int IN_GARA = 4, PER_MESTIERE = 10;
	/** The names, by what they do; those of the shadows apart. */
	static final java.util.Map<String, List<String>> NOMI = java.util.Map.of(
			"mensa", List.of("Pane e Registro", "Mensa Contenta", "Il Mestolo Onesto", "Bis di Minestra", "Cucina Ventuno", "Pasta Puntuale", "Vassoio Pulito", "Ceci e Fagioli", "La Merenda Seria", "Tovagliolo Bianco"),
			"verde", List.of("Verde Quanto Basta", "Rastrello e Pazienza", "Siepe Dritta", "Foglia per Foglia", "Quattro Palme e Mezza", "L'Erba di Tutti", "Potatura Gentile", "Il Decespugliatore Mite", "Aiuola Promessa", "Radici e Affini"),
			"marciapiede", List.of("Tre Secchi e Mezzo", "La Cazzuola Seria", "Cemento e Speranza", "Basole & Basole", "Filo a Piombo", "Il Cantiere Breve", "Livella d'Oro", "Marciapiede Sereno", "Pietra e Buonsenso", "Buca Chiusa"),
			"arredi", List.of("Panchina Comoda", "Bullone e Rondella", "Vite Senza Pensieri", "Fontanella Aggiustata", "Vernice Asciutta", "Cestino Pieno", "Lampione Acceso", "Il Cacciavite Buono", "Due Mani di Grigio", "Altalena Sicura"));
	static final List<String> OMBRE = List.of("Appalti & Cugini", "Subito Vinto", "Ribasso Totale", "Ditta Qualunque", "Offerta Irresistibile", "Vinciamo Noi");

	private static final Gson GSON = new Gson();
	private static DelMondo<String> salvate;
	private static List<Ditta> tutte = List.of();
	private static long turno = Long.MIN_VALUE;

	private Ditte() {
	}

	/** What is saved: the firms, and the last fortnight they have lived. */
	private static final class Stato {
		List<Ditta> ditte = List.of();
		long turno;
	}

	public static void register() {
		salvate = new DelMondo<>("ditte", Codec.STRING, "");
		DialogueOptions.register(new Parola());
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			String saved = salvate.di(server);
			Stato s = saved.isEmpty() ? null : GSON.fromJson(saved, new TypeToken<Stato>() {
			}.getType());
			long now = Math.floorDiv(CityCalendar.day(server.overworld().getOverworldClockTime()), (long) Gara.OGNI);
			tutte = s == null || s.ditte.isEmpty() ? nuove(server.overworld().getSeed(), now) : new ArrayList<>(s.ditte);
			turno = s == null ? now : s.turno;
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			tutte = List.of();
			turno = Long.MIN_VALUE;
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 131 && !tutte.isEmpty()) {
				vive(server);
			}
		});
	}

	private static void vive(MinecraftServer server) {
		long now = Math.floorDiv(CityCalendar.day(server.overworld().getOverworldClockTime()), (long) Gara.OGNI);
		if (now <= turno) {
			return;
		}
		for (long t = Math.max(turno, now - 12); t < now; t++) {
			quindicina(tutte, t);
		}
		turno = now;
		Stato s = new Stato();
		s.ditte = tutte;
		s.turno = turno;
		salvate.salva(server, GSON.toJson(s));
	}

	/** All of them. */
	public static List<Ditta> tutte() {
		return tutte;
	}

	/** For the tests: as if these were those of the world. */
	static void prova(List<Ditta> firms) {
		tutte = firms;
	}

	// ------------------------------------------------------------------ the beginning

	/** The forty the world begins with: ten for each trade, spread over the towns, one shadow for each. */
	static List<Ditta> nuove(long seed, long turn) {
		List<Ditta> out = new ArrayList<>();
		for (String trade : Gara.OGGETTI) {
			for (int k = 0; k < PER_MESTIERE; k++) {
				out.add(nuova(out, trade, k == PER_MESTIERE - 1, new SplittableRandom(CityHash.mix(seed ^ trade.hashCode() * 31L + k)), turn * Gara.OGNI - 200));
			}
		}
		return out;
	}

	/** Somebody opens: a name nobody has, a town, some hands. */
	private static Ditta nuova(List<Ditta> all, String trade, boolean shadow, SplittableRandom rng, long day) {
		Ditta d = new Ditta();
		List<String> names = new ArrayList<>(shadow ? OMBRE : NOMI.get(trade));
		names.removeIf(n -> all.stream().anyMatch(o -> o.nome.equals(n)));
		d.nome = names.isEmpty() ? (shadow ? OMBRE : NOMI.get(trade)).get(rng.nextInt(shadow ? OMBRE.size() : PER_MESTIERE)) + " 2" : names.get(rng.nextInt(names.size()));
		d.mestiere = trade;
		List<Comuni.Profilo> towns = Comuni.all();
		// one in three is of the city, where most of the work is
		d.comune = rng.nextInt(3) == 0 ? "trapani" : towns.get(rng.nextInt(towns.size())).id();
		boolean she = rng.nextInt(3) == 0;
		d.titolare = shadow ? "" : NameBank.firstName(she, 46, rng) + " " + NameBank.surname(rng);
		d.mani = shadow ? 1 : 2 + rng.nextInt(7);
		d.fama = shadow ? 10 : 30 + rng.nextInt(45);
		d.ribasso = shadow ? 34 + rng.nextInt(9) : 3 + rng.nextInt(10);
		d.aperta = day;
		d.ombra = shadow;
		return d;
	}

	// ------------------------------------------------------------------ the tenders

	private static double lontana(Ditta d, String town) {
		if (d.comune.equals(town)) {
			return 0;
		}
		int[] a = it.trapanimafia.provincia.Piazze.centro(d.comune), b = it.trapanimafia.provincia.Piazze.centro(town);
		return a == null || b == null ? 40_000 : Math.hypot(a[0] - b[0], a[1] - b[1]);
	}

	/** Who puts in an envelope for the tender of a town in a fortnight, the lowest price first. Pure. */
	static List<Offerta> offerte(List<Ditta> all, String town, String trade, long turn) {
		List<Ditta> near = new ArrayList<>(all.stream().filter(d -> d.mestiere.equals(trade) && d.fermata < 0).toList());
		long h = CityHash.mix(town.hashCode() * 67L + turn);
		near.sort(Comparator.comparingDouble(d -> (1_500 + lontana(d, town)) * (0.6 + Math.floorMod(CityHash.mix(h ^ d.nome.hashCode()), 100L) / 100.0)));
		List<Offerta> out = new ArrayList<>();
		for (Ditta d : near.subList(0, Math.min(IN_GARA - 1 + (int) Math.floorMod(h >>> 9, 2L), near.size()))) {
			int off = d.ribasso + (int) Math.floorMod(CityHash.mix(h * 31 ^ d.nome.hashCode()), 7L) - 3;
			out.add(new Offerta(d, Math.clamp(off, 1, 45)));
		}
		out.sort(Comparator.comparingInt((Offerta o) -> -o.ribasso()).thenComparing(o -> o.ditta().nome));
		return out;
	}

	/** Who wins among them: the lowest offer that can be believed. An offer too low of a firm nobody knows is looked into, and three times in four somebody sees it. Pure. */
	static Offerta migliore(List<Offerta> all, long roll) {
		for (Offerta o : all) {
			if (o.ribasso() <= Forma.numero("gara_ribasso_anomalo") || o.ditta().fama >= 65 || Math.floorMod(CityHash.mix(roll ^ o.ditta().nome.hashCode()), 4L) == 0) {
				return o;
			}
		}
		return null;
	}

	/** The Prefecture stops a firm: somebody has told what it had proposed. */
	static void ferma(String name, long day) {
		for (Ditta d : tutte) {
			if (d.nome.equals(name)) {
				d.fermata = Math.floorDiv(day, (long) Gara.OGNI);
			}
		}
	}

	/** Who has won among the others the tender open in a town in the fortnight of a day; null when nobody has. */
	public static Offerta vince(String town, String trade, long day) {
		long turn = Math.floorDiv(day, (long) Gara.OGNI);
		return migliore(offerte(tutte, town, trade, turn), CityHash.mix(town.hashCode() * 71L + turn));
	}

	/** A fortnight of all of them: every town has its tender, who wins takes people on, at the end of the year who has won nothing lets them go or shuts. Pure. */
	static void quindicina(List<Ditta> all, long turn) {
		for (Comuni.Profilo c : Comuni.all()) {
			Gara g = Gara.aperta(c.id(), turn * Gara.OGNI);
			if (g == null) {
				continue;
			}
			List<Offerta> in = offerte(all, c.id(), g.oggetto, turn);
			Offerta best = migliore(in, CityHash.mix(c.id().hashCode() * 71L + turn));
			for (Offerta o : in) {
				Ditta d = o.ditta();
				if (o == best) {
					d.vinte++;
					d.mani = Math.min(24, d.mani + (d.ombra ? 0 : 1));
					d.fama = Math.min(95, d.fama + (d.ombra ? 0 : 4));
				} else {
					d.perse++;
				}
			}
			if (best != null && best.ditta().ombra) {
				best.ditta().fermata = turn; // it has won: then somebody reads the papers
			}
		}
		if (Math.floorMod(turn, 2L) != 1) {
			return;
		}
		// the end of the year: a cycle is two fortnights
		List<Ditta> gone = new ArrayList<>();
		for (Ditta d : all) {
			if (d.fermata >= 0) {
				gone.add(d);
			} else if (d.vinte == 0 && !d.ombra) {
				d.mani -= 1 + (d.perse > 2 ? 1 : 0);
				d.fama = Math.max(5, d.fama - 3);
				d.ribasso = Math.min(26, d.ribasso + 2); // hungry
				if (d.mani <= 0) {
					gone.add(d);
				}
			} else if (d.vinte > 2) {
				d.ribasso = Math.max(4, d.ribasso - 1);
			}
			d.vinte = d.perse = 0;
		}
		for (Ditta d : gone) {
			all.remove(d);
			all.add(nuova(all, d.mestiere, d.ombra, new SplittableRandom(CityHash.mix(turn * 0x9E3779B97F4A7C15L ^ d.nome.hashCode())), turn * Gara.OGNI));
		}
	}

	// ------------------------------------------------------------------ who works there

	/** The firm somebody of the building trade works for: the nearest of their trade, always the same as long as it is open. */
	static Ditta di(Resident r) {
		if (tutte.isEmpty() || r.profession() != Profession.OPERAIO && r.profession() != Profession.MURATORE) {
			return null;
		}
		Comuni.Profilo here = Comuni.at(r.home().doorX(), r.home().doorZ());
		String town = here == null ? "trapani" : here.id();
		long h = CityHash.mix(r.id().getLeastSignificantBits());
		if (Math.floorMod(h, 3L) == 0) {
			return null; // on their own
		}
		return tutte.stream().filter(d -> !d.ombra && d.mestiere.equals(r.profession() == Profession.MURATORE ? "marciapiede" : Gara.OGGETTI[1 + (int) Math.floorMod(h >>> 5, 3L)]))
				.min(Comparator.comparingDouble(d -> lontana(d, town) + Math.floorMod(CityHash.mix(h ^ d.nome.hashCode()), 4_000L))).orElse(null);
	}

	/** «Who do you work for?», to the masons and the workmen. */
	private static final class Parola implements DialogueOptions.Provider {
		@Override
		public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
			if (di(r) != null) {
				out.add(new DialogueOptions.Option("ditta", Component.translatable("trapani_mafia.ditte.chiedi"), 37));
			}
		}

		@Override
		public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
			Ditta d = "ditta".equals(id) ? di(r) : null;
			return d == null ? null : DialogueOptions.Reply.of(Spoken.key("trapani_mafia.ditte." + come(d) + "." + Math.floorMod(r.id().getMostSignificantBits(), 2L), d.nome, d.mani, d.titolare));
		}
	}

	/** How a firm is doing: it grows, it gets by, it is short of work. Pure. */
	static String come(Ditta d) {
		return d.mani >= 9 ? "cresce" : d.mani <= 2 ? "stenta" : "tira";
	}
}
