package it.trapanimafia.quotidiano.sportelli;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sportelli.Sede.Tipo;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.guide.Luoghi;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The job centre (phase 32 [AD-61]): for a player, every job there is in the province told in two lines, with what one needs and the way there; for who waits on the chairs, a hand with the sheet that tells who they are
 * ({@link Curriculum}). Some days later somebody calls them, or does not. Server thread.
 */
final class Impiego implements DialogueOptions.Provider {
	/** A sheet that has been handed in: whose, who helped, the day of the answer, whether they are taken. */
	record Attesa(String chi, String aiuto, long giorno, boolean preso) {
		static final Codec<Attesa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("chi").forGetter(Attesa::chi), Codec.STRING.fieldOf("aiuto").forGetter(Attesa::aiuto), Codec.LONG.fieldOf("giorno").forGetter(Attesa::giorno),
				Codec.BOOL.fieldOf("preso").forGetter(Attesa::preso)).apply(i, Attesa::new));
	}

	static final String KIND = "impiego_sportello", FOGLIO = "curriculum", T = "trapani_mafia.impiego.";
	private static DelMondo<List<Attesa>> attese;
	private static final Map<UUID, Curriculum> FOGLI = new HashMap<>();
	private static final Map<UUID, UUID> DI_CHI = new HashMap<>();

	private Impiego() {
	}

	static void clear() {
		FOGLI.clear();
		DI_CHI.clear();
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	static List<JsonObject> lavori() {
		List<JsonObject> out = new ArrayList<>();
		for (JsonElement e : Dati.di("lavori", "lavori").getAsJsonArray()) {
			out.add(e.getAsJsonObject());
		}
		return out;
	}

	static void register() {
		attese = new DelMondo<>("quotidiano_curriculum", Attesa.CODEC.listOf(), List.of());
		DialogueOptions.register(new Impiego());
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Uffici.allo(p, Tipo.IMPIEGO) == null ? null : ingresso();
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				lavori().stream().filter(l -> l.get("id").getAsString().equals(action)).findFirst().ifPresent(l -> portami(p, l));
			}
		});
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Curriculum c = FOGLI.get(p.getUUID());
				Resident r = c == null ? null : ResidentsFeature.resident(DI_CHI.get(p.getUUID()));
				return r == null ? null : foglio(c, r.fullName(), r.identity().age());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Curriculum c = FOGLI.get(p.getUUID());
				if (c != null && action.equals("consegna") && c.pieno()) {
					consegna(p, c);
				} else if (c != null) {
					c.tocca(action);
				}
			}
		});
	}

	/** The jobs, one after the other. Pure. */
	static Pagina ingresso() {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(OurPlaces.IMPIEGO)).testo(t("prego"));
		for (JsonObject l : lavori()) {
			String id = l.get("id").getAsString(), needs = l.get("serve").getAsString();
			w.riga().dato(t("lavoro." + id), needs.isEmpty() ? Component.empty() : t("serve." + needs)).piccolo(t("lavoro." + id + ".come"));
			if (l.has("poi") || l.has("nostro") || l.has("comune") || l.has("zona")) {
				w.tasto(t("portami"), KIND + ":" + id);
			}
		}
		return w.riga().piccolo(t("nota")).pagina("impiego");
	}

	private static void portami(ServerPlayer p, JsonObject l) {
		int[] at = null;
		if (l.has("poi")) {
			PoiKind kind = PoiKind.valueOf(l.get("poi").getAsString());
			Poi near = Luoghi.vicini(p.getX(), p.getZ(), 9_000, k -> k == kind).stream().findFirst().orElse(null);
			at = near == null ? null : new int[] {near.blockX(), near.blockZ()};
		} else if (l.has("comune")) {
			at = Piazze.centro(l.get("comune").getAsString());
		} else if (l.has("zona")) {
			at = new int[] {l.getAsJsonArray("zona").get(0).getAsInt(), l.getAsJsonArray("zona").get(1).getAsInt()};
		} else if (l.has("nostro")) {
			CityRepository.Loaded city = CityRepository.get();
			at = city == null ? null : OurPlaces.all(city.data(), city.index()).stream().filter(o -> o.name().equals(l.get("nostro").getAsString())).findFirst().map(o -> new int[] {o.doorX(), o.doorZ()}).orElse(null);
		}
		if (at != null) {
			Pagine.portami(p, t("lavoro." + l.get("id").getAsString()), at[0], at[1]);
		}
	}

	// ------------------------------------------------------------------ somebody else's sheet

	/** The sheet: what is on it is ticked. Pure. */
	static Pagina foglio(Curriculum c, String name, int age) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(name)).piccolo(t("foglio.anni", age)).testo(t("foglio.come", Curriculum.SCELTE));
		for (String f : c.frasi()) {
			w.tasto(t(c.messa(f) ? "foglio.messa" : "foglio.togli", t("frase." + f)), FOGLIO + ":" + f);
		}
		if (c.pieno()) {
			w.riga().tasto(t("foglio.consegna"), FOGLIO + ":consegna");
		}
		return w.pagina(FOGLIO);
	}

	private static void consegna(ServerPlayer p, Curriculum c) {
		UUID who = DI_CHI.remove(p.getUUID());
		FOGLI.remove(p.getUUID());
		Pagine.chiudi(p);
		MinecraftServer server = p.level().getServer();
		List<Attesa> all = new ArrayList<>(attese.di(server));
		all.removeIf(a -> a.chi.equals(who.toString()));
		all.add(new Attesa(who.toString(), p.getUUID().toString(), Carte.lavorativo(Vita.giorno(p), 2), c.chiamano()));
		attese.salva(server, List.copyOf(all));
		Resident r = ResidentsFeature.resident(who);
		Vita.affetto(p, r, 2 + c.buone());
		CittadinoEntity e = ResidentsFeature.director().entityOf(who);
		if (e != null) {
			e.gesture(Gesto.STRETTA_DI_MANO);
			Vita.dice(e, "impiego.dice." + (c.buone() == 3 ? "bene" : c.buone() == 2 ? "cosi" : "male"));
		}
	}

	/** Once in a while: whose day it is has an answer. */
	static void tick(MinecraftServer server, long day) {
		List<Attesa> all = attese.di(server);
		if (all.stream().noneMatch(a -> a.giorno <= day)) {
			return;
		}
		attese.salva(server, all.stream().filter(a -> a.giorno > day).toList());
		for (Attesa a : all) {
			Resident r = a.giorno > day ? null : ResidentsFeature.resident(UUID.fromString(a.chi));
			if (r == null || !r.alive) {
				continue;
			}
			boolean taken = a.preso && assume(r);
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(a.aiuto));
			if (p != null) {
				PhoneService.notify(p, Component.literal(r.identity().firstName()), a.chi, taken ? t("sms.preso", r.work().placeName().isEmpty() ? t("sms.negozio") : r.work().placeName()) : t("sms.no." + (int) Math.floorMod(r.id().getLeastSignificantBits(), 2L)));
				Vita.affetto(p, r, taken ? 6 : 1);
			}
		}
	}

	/** Somebody finds a place beside who already has one: in the nearest shop that suits them. @return whether there was one */
	private static boolean assume(Resident r) {
		Census c = ResidentsFeature.census();
		if (r.profession() != Profession.DISOCCUPATO || c == null) {
			return false;
		}
		Resident with = c.residents().stream().filter(o -> o.alive && o.work() != null && o.profession().works() && o.work().poiRef() != 0 && switch (o.profession()) {
			case BARISTA, RISTORATORE, PANETTIERE, PASTICCERE, COMMERCIANTE, FRUTTIVENDOLO, ALBERGATORE, MECCANICO -> true;
			default -> false;
		} && o.profession().suits(r.identity().female(), r.identity().age())).min(Comparator.comparingDouble(o -> Math.hypot(o.work().x() - r.home().doorX(), o.work().z() - r.home().doorZ()) + Math.floorMod(CityHash.mix(o.id().getLeastSignificantBits()), 400L)))
				.orElse(null);
		if (with == null) {
			return false;
		}
		r.setWork(with.work());
		c.changed();
		ResidentsFeature.markDirty();
		return true;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() == Profession.DISOCCUPATO && String.valueOf(Custodi.chiave(r.id())).startsWith("coda/impiego") && attese.di(p.level().getServer()).stream().noneMatch(a -> a.chi.equals(r.id().toString()))) {
			out.add(new DialogueOptions.Option("impiego/foglio", t("opzione"), 3));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("impiego/foglio")) {
			return null;
		}
		FOGLI.put(p.getUUID(), new Curriculum(CityHash.mix(r.id().getLeastSignificantBits() ^ Vita.giorno(p))));
		DI_CHI.put(p.getUUID(), r.id());
		npc.face(p, 400);
		Pagine.mostra(p, FOGLIO + ":");
		Vita.sotto(p, ChatFormatting.AQUA, "impiego.foglio.titolo");
		return new DialogueOptions.Reply(Spoken.key(T + "chiede." + (int) Math.floorMod(r.id().getMostSignificantBits(), 3L)), true);
	}
}
