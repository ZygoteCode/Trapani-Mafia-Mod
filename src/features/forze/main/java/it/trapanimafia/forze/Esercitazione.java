package it.trapanimafia.forze;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.civic.Ordinanze;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.forze.Tavolo.Esito;
import it.trapanimafia.forze.Ventomuto.Giorno;
import it.trapanimafia.forze.Ventomuto.Ore;
import it.trapanimafia.forze.Ventomuto.Regole;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.CampoManovra;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.route.Closures;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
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

/**
 * «Ventomuto» with people in it (phase 28 [FA-48]): the tents and the vehicles at Terrequiete, the road shut at its hours with somebody at each end, those of the co-operative at the gate with their tractors and their beans, the table carried
 * out before the Prefettura, the morning on which anybody may come and look, the money. Whoever plays may take part in uniform or not. Server thread.
 */
final class Esercitazione implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.forze.vento.";
	/** The table before the Prefettura: its first block; who is at it looks towards the street. */
	static final int[] TAVOLO = {144, -64};
	private static final double VEDE = 120;
	/** Where those of the fields stand outside the gate: right of it, inward; what they have in their hands, 1 a sign; what they do. */
	private static final int[][] CAMPI = {{-7, -10, 0}, {-8, -7, 0}, {-11, -7, 1}, {-13, -9, 0}, {-15, -8, 0}, {-10, -11, 0}, {-17, -11, 1}, {-9, -13, 0}};
	private static final Gesto[] FANNO = {Gesto.ABBANNIA, Gesto.BRACCIA_CONSERTE, Gesto.STENDARDO, Gesto.CHIACCHIERA, Gesto.APPLAUDE, Gesto.CHIACCHIERA, Gesto.STENDARDO, Gesto.MANI_DIETRO};
	/** Their tractors, with the snout to the gate. */
	private static final double[][] TRATTORI = {{-21, -17}, {-16, -18}, {-11, -19}};
	/** What more there is in the yard while the tents are up. */
	private static final double[] PARCHEGGIO = {-35, -29, -23};
	/** Who is about the tents: right of the gate, inward, the way they look. */
	private static final double[][] TENDE = {{28, 26, 0}, {28, 28, 2}, {38, 42, 3}, {27, 34, 3}};
	/** Who has come to look, along the parapet of the terrace. */
	private static final int[] TERRAZZA = {148, 149, 151, 153, 154, 157, 159, 160, 163, 165};
	private static final int OSPITI_U = CampoManovra.TERRAZZA_U0 + 1;

	/** What has come of it this year: which year, how the count went, whether something has been signed, whether the hours of the road have been cut. */
	record Stato(long anno, int conta, boolean firmato, boolean corta) {
		static final Codec<Stato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("anno").forGetter(Stato::anno), Codec.INT.fieldOf("conta").forGetter(Stato::conta), Codec.BOOL.fieldOf("firmato").forGetter(Stato::firmato),
				Codec.BOOL.fieldOf("corta").forGetter(Stato::corta)).apply(i, Stato::new));

		static Stato nuovo(long year) {
			return new Stato(year, 0, false, false);
		}
	}

	/** What somebody has done for it: which year, a bit for the count and one for the table. */
	record Mano(long anno, int cosa) {
		static final int CONTA = 1, TAVOLO = 2, RINGRAZIATO = 4;
		static final Mano NIENTE = new Mano(-1, 0);
		static final Codec<Mano> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("anno").forGetter(Mano::anno), Codec.INT.fieldOf("cosa").forGetter(Mano::cosa)).apply(i, Mano::new));
	}

	/** Somebody at the table: what they would propose, how the last one went down, how many they have made. */
	private static final class Seduto {
		final int[] vie = {0, 0, 0};
		Esito ultimo;
		int prove;
	}

	private static AttachmentType<Stato> stato;
	private static AttachmentType<Mano> mano;
	private static final Map<UUID, Seduto> SEDUTI = new HashMap<>();
	private static final Map<UUID, Long> AVVISATI = new HashMap<>();
	/** The last state read, for the newspaper that knows only the day. */
	private static volatile Stato noto = Stato.nuovo(-1);
	private static Set<Long> strada;
	private static boolean letto;

	private Esercitazione() {
	}

	static void clear() {
		SEDUTI.clear();
		AVVISATI.clear();
		noto = Stato.nuovo(-1);
		strada = null;
		letto = false;
		Closures.passing("ventomuto", Set.of());
	}

	static boolean acceso() {
		return Sistema.MEZZI.acceso() && Sistema.ZONE.acceso();
	}

	// ------------------------------------------------------------------ what is remembered

	static Stato leggi(ServerLevel any, long day) {
		Stato s = any.getServer().overworld().getAttachedOrElse(stato, Stato.nuovo(-1));
		return noto = s.anno == Ventomuto.anno(day) ? s : Stato.nuovo(Ventomuto.anno(day));
	}

	private static void scrive(ServerLevel any, Stato s) {
		any.getServer().overworld().setAttached(stato, s);
		noto = s;
	}

	private static Mano mano(ServerPlayer p, long day) {
		Mano m = p.getAttachedOrElse(mano, Mano.NIENTE);
		return m.anno == Ventomuto.anno(day) ? m : new Mano(Ventomuto.anno(day), 0);
	}

	private static void segna(ServerPlayer p, long day, int what) {
		p.setAttached(mano, new Mano(Ventomuto.anno(day), mano(p, day).cosa | what));
	}

	// ------------------------------------------------------------------ what is announced

	static void register() {
		stato = AttachmentRegistry.create(TrapaniIds.id("forze_ventomuto"), b -> b.persistent(Stato.CODEC));
		mano = AttachmentRegistry.create(TrapaniIds.id("forze_ventomuto_mano"), b -> b.persistent(Mano.CODEC).copyOnDeath());
		DialogueOptions.register(new Esercitazione());
		SetUps.register((long day) -> acceso() ? cose(day) : List.of());
		Soste.register(day -> acceso() ? mezzi(day) : List.of());
		Ingresso.passa((p, zone, day, hour) -> Terrequiete.qui(zone) && acceso() && Ventomuto.aperto(day, hour));
		Ordinanze.register(day -> {
			Ore o = acceso() ? Ventomuto.strada(day, noto.anno == Ventomuto.anno(day) && noto.corta) : null;
			return o == null ? List.of() : List.of(new Ordinanze.Ordinanza("ventomuto", Ventomuto.regole().via(), List.of(), false, o.da(), Math.ceil(o.a()), List.of(), 0, "ventomuto"));
		});
		Agenda.register((p, from, to, out) -> {
			for (long d = from; acceso() && d <= to; d++) {
				Giorno g = Ventomuto.giorno(d);
				if (g != Giorno.NESSUNO) {
					out.accept(new Agenda.Impegno(d, g == Giorno.ARRIVO ? Ventomuto.regole().strada().da() : g == Giorno.CAMPI ? Ventomuto.regole().tavolo().da() : Ventomuto.regole().stradaGrande().da(), Agenda.Tipo.FESTA, Component.translatable(K + "agenda." + g.id())));
				}
			}
		});
		NewsDesk.addSpecial(day -> acceso() ? notizia(day) : null);
		TalkOfTheTown.register(day -> acceso() && (Ventomuto.giorno(day) != Giorno.NESSUNO || Ventomuto.giorno(day + 1) == Giorno.ARRIVO) ? "forze_ventomuto" : null);
		Onorificenze.merito(p -> (p.getAttachedOrElse(mano, Mano.NIENTE).cosa & Mano.TAVOLO) != 0 ? "campi" : null);
		Pagine.register("tavolo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Seduto s = SEDUTI.get(p.getUUID());
				return s == null ? Pagina.VUOTA : PaginaTavolo.pagina(s.vie, s.ultimo, s.prove, leggi((ServerLevel) p.level(), giorno(p)).conta);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				alTavolo(p, action);
			}
		});
	}

	/** What the newspaper, the phone and the television say of it. */
	static String notizia(long day) {
		String s = "trapani_mafia.news.special.ventomuto_";
		int c = CityCalendar.cycleDay(day);
		Regole r = Ventomuto.regole();
		if (c == r.arrivo() - r.avviso()) {
			return s + "avviso";
		}
		if (c == r.paga()) {
			Stato now = noto.anno == Ventomuto.anno(day) ? noto : Stato.nuovo(Ventomuto.anno(day));
			return s + "paga|=" + cifra(r.danni()[Tavolo.somma(now.firmato, now.conta)]);
		}
		return Ventomuto.giorno(day) == Giorno.NESSUNO ? null : s + Ventomuto.giorno(day).id();
	}

	static String cifra(long cents) {
		return String.format(java.util.Locale.ITALY, "%,d €", cents / 100);
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	// ------------------------------------------------------------------ what stands there

	private static SetUps.SetUp cosa(String id, String piece, int u, int v, int turn, double from, double to, int room) {
		Zona o = Terrequiete.zona();
		int x = o.x(u, v), z = o.z(u, v);
		return new SetUps.SetUp("ventomuto/" + id, x, z, from, to, () -> new Pieces().add(piece, x, CityTerrain.standY(x, z), z, o.way(turn)).blocks()).vicino(room);
	}

	/** The two ends of the piece of road that is shut, which way each looks: away from the piece. */
	static List<Residuato.Varco> varchi() {
		CityRepository.Loaded city = CityRepository.get();
		List<Residuato.Varco> out = new ArrayList<>();
		int[][] t = Ventomuto.regole().tratto();
		it.trapanimafia.world.city.CityFeatures.Road road = via(city);
		if (road == null) {
			return out;
		}
		Polyline2 l = road.line();
		int[] at = {punto(l, t[0]), punto(l, t[1])};
		for (int k = 0; k < 2; k++) {
			int i = at[k], j = Math.clamp(k == 0 == at[0] < at[1] ? i - 1 : i + 1, 0, l.size() - 1);
			double dx = (l.x(j) - l.x(i)) / 10.0, dz = (l.z(j) - l.z(i)) / 10.0, len = Math.max(1e-6, Math.hypot(dx, dz));
			out.add(new Residuato.Varco(l.x(i) / 10.0, l.z(i) / 10.0, dx / len, dz / len, road.widthDm() / 20.0));
		}
		return out;
	}

	private static int punto(Polyline2 l, int[] at) {
		int best = 0;
		for (int i = 1; i < l.size(); i++) {
			if (Math.hypot(l.x(i) / 10.0 - at[0], l.z(i) / 10.0 - at[1]) < Math.hypot(l.x(best) / 10.0 - at[0], l.z(best) / 10.0 - at[1])) {
				best = i;
			}
		}
		return best;
	}

	/** Which street of the data it is: the one of that name that passes by the two ends. */
	private static int numero(CityRepository.Loaded city) {
		int[] a = Ventomuto.regole().tratto()[0];
		for (int ri : city.index().roads(a[0] - 4, a[1] - 4, a[0] + 4, a[1] + 4)) {
			if (Ventomuto.regole().via().equals(city.data().string(city.data().roads().get(ri).name()))) {
				return ri;
			}
		}
		return -1;
	}

	private static it.trapanimafia.world.city.CityFeatures.Road via(CityRepository.Loaded city) {
		int ri = numero(city);
		return ri < 0 ? null : city.data().roads().get(ri);
	}

	/** The legs nobody drives on while it is shut. */
	static Set<Long> tratto() {
		CityRepository.Loaded city = CityRepository.get();
		int ri = numero(city);
		Set<Long> out = new HashSet<>();
		if (ri >= 0) {
			Polyline2 l = city.data().roads().get(ri).line();
			int a = punto(l, Ventomuto.regole().tratto()[0]), b = punto(l, Ventomuto.regole().tratto()[1]);
			for (int i = Math.min(a, b); i < Math.max(a, b); i++) {
				out.add(Closures.key(ri, i));
			}
		}
		return out;
	}

	/** Everything that is put up on a day. */
	static List<SetUps.SetUp> cose(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		Regole r = Ventomuto.regole();
		int c = CityCalendar.cycleDay(day);
		if (c >= r.arrivo() && c <= r.grande()) {
			double from = c == r.arrivo() ? r.strada().da() : 0, to = c == r.grande() ? 17 : 24;
			out.addAll(campo().cose("ventomuto", CampoMobile.piccolo(), from, to));
		}
		Ore shut = Ventomuto.strada(day, noto.anno == Ventomuto.anno(day) && noto.corta);
		if (shut != null) {
			int n = 0;
			for (Residuato.Varco v : varchi()) {
				int way = Residuato.verso(v.ux(), v.uz()), many = Math.max(1, (int) Math.round(v.half()));
				for (int k = 0; k < many; k++) {
					double across = (k - (many - 1) / 2.0) * 2;
					int x = (int) Math.floor(v.x() - v.uz() * across), z = (int) Math.floor(v.z() + v.ux() * across);
					out.add(new SetUps.SetUp("ventomuto/transenna/" + n + "/" + k, x, z, shut.da(), shut.a(), () -> new Pieces().add("transenna", x, CityTerrain.streetStandY(x, z), z, way).blocks()).vicino(1));
				}
				int x = (int) Math.floor(v.x() - v.uz() * (v.half() + 2.2) + v.ux() * 1.6), z = (int) Math.floor(v.z() + v.ux() * (v.half() + 2.2) + v.uz() * 1.6);
				out.add(new SetUps.SetUp("ventomuto/cartello/" + n++, x, z, Math.max(0, shut.da() - 3), Math.min(24, shut.a() + 0.4), () -> new Pieces().add("cartello_ventomuto", x, CityTerrain.standY(x, z), z, way).blocks()).vicino(3));
			}
		}
		if (Ventomuto.giorno(day) == Giorno.CAMPI) {
			double from = r.protesta().da() - 0.4, to = r.protesta().a() + 0.3;
			out.add(cosa("striscione", "striscione_fave", -1, -13, 2, from, to, 2));
			out.add(cosa("banchetto", "tavolata_sagra", -14, -5, 2, from, to, 2));
			for (int k = 0; k < Conta.DOVE.length; k++) {
				out.add(cosa("cono/" + k, "cono_stradale", Conta.DOVE[k][0] - 1, Conta.DOVE[k][1], 2, from, r.tavolo().da(), 1));
			}
			out.add(new SetUps.SetUp("ventomuto/tavolo", TAVOLO[0], TAVOLO[1], r.tavolo().da() - 0.5, r.tavolo().a() + 0.3, () -> new Pieces().add("tavolata_sagra", TAVOLO[0], CityTerrain.standY(TAVOLO[0], TAVOLO[1]), TAVOLO[1], 0).blocks()).vicino(1));
		}
		return out;
	}

	/** The small camp on the lawn to the right of the yard: its tents look towards the yard. */
	static CampoMobile campo() {
		Zona o = Terrequiete.zona();
		return new CampoMobile(new Volontariato.Dove(o.x(34, 34), o.z(34, 34), o.way(3)));
	}

	/** What more there is in the yard, and the tractors at the gate. */
	static List<Soste.Sosta> mezzi(long day) {
		List<Soste.Sosta> out = new ArrayList<>();
		Regole r = Ventomuto.regole();
		int c = CityCalendar.cycleDay(day);
		double y = Terrequiete.livello();
		if (c >= r.arrivo() && c <= r.grande()) {
			for (int k = 0; k < PARCHEGGIO.length; k++) {
				double u = PARCHEGGIO[k];
				out.add(new Soste.Sosta(k == 2 ? VehicleType.FUORISTRADA_TELONATO : VehicleType.CAMION_TELONATO, 0, Terrequiete.x(u, 42.6), Terrequiete.z(u, 42.6), Terrequiete.yaw(0, -1), false, "", c == r.arrivo() ? r.strada().da() + 0.6 : 0, c == r.grande() ? 17 : 24, y));
			}
		}
		if (Ventomuto.giorno(day) == Giorno.CAMPI) {
			for (int k = 0; k < TRATTORI.length; k++) {
				double u = TRATTORI[k][0], v = TRATTORI[k][1];
				out.add(new Soste.Sosta(VehicleType.TRATTORE, k, Terrequiete.x(u, v), Terrequiete.z(u, v), Terrequiete.yaw(0.12 * (k - 1), 1), false, "", r.protesta().da() - 0.3, r.protesta().a() + 0.2, CityTerrain.standY((int) Math.floor(Terrequiete.x(u, v)), (int) Math.floor(Terrequiete.z(u, v)))));
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ who is there

	/** Somebody who stands somewhere at an hour: where, the way they look, what they wear, have and do, and between which ages they are looked for. */
	record Chi(String key, int x, double y, int z, int way, Abito abito, Accessorio testa, Accessorio mano, Gesto gesto, int da, int a, boolean donna, double raggio) {
		boolean va(Resident r) {
			return r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= da && r.identity().age() <= a && (!donna || r.identity().female());
		}
	}

	private static Chi qui(String key, double u, double v, double y, int turn, Abito dress, Accessorio head, Accessorio hand, Gesto habit, int from, int to) {
		return new Chi(key, (int) Math.floor(Terrequiete.x(u, v)), y, (int) Math.floor(Terrequiete.z(u, v)), Terrequiete.zona().way(turn), dress, head, hand, habit, from, to, false, 9_000);
	}

	/** Everybody of the exercise at an hour of a day; {@code cut} whether the hours of the road have been cut. The same for the same hour: for the game, the tests and the previews. */
	static List<Chi> chi(long day, double hour, boolean cut) {
		List<Chi> out = new ArrayList<>();
		Ore shut = Ventomuto.strada(day, cut);
		if (shut != null && shut.ora(hour)) {
			int n = 0;
			for (Residuato.Varco v : varchi()) {
				int k = n++, x = (int) Math.floor(v.x() + v.ux() * 1.8 + v.uz() * 1.5), z = (int) Math.floor(v.z() + v.uz() * 1.8 - v.ux() * 1.5);
				out.add(new Chi("strada/" + k, x, CityTerrain.streetStandY(x, z), z, Residuato.verso(v.ux(), v.uz()), k == 0 ? Abito.VIGILE : Abito.MIMETICA, k == 0 ? null : Accessorio.BERRETTO_MIMETICO, k == 0 ? Accessorio.PALETTA_VIGILE : null, Gesto.MANI_DIETRO, 24, 55, false, 9_000));
			}
		}
		double y = Terrequiete.livello();
		if (Ventomuto.protesta(day, hour)) {
			for (int k = 0; k < CAMPI.length; k++) {
				int[] at = CAMPI[k];
				out.add(qui("campi/" + k, at[0], at[1], CityTerrain.standY((int) Math.floor(Terrequiete.x(at[0], at[1])), (int) Math.floor(Terrequiete.z(at[0], at[1]))), k == 7 ? 2 : 0, k % 2 == 0 ? Abito.CONTADINO : null,
						k % 3 == 0 ? Accessorio.CAPPELLO_PAGLIA : k == 4 ? Accessorio.COPPOLA : null, at[2] == 1 ? Accessorio.CARTELLO_FAVE : null, FANNO[k], k == 0 ? 34 : 28, k == 0 ? 52 : 68));
			}
			out.add(qui("caffe", -13, -3, y, 2, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, Accessorio.TAZZINA, null, 26, 44));
		}
		if (Ventomuto.tavolo(day, hour)) {
			int ty = CityTerrain.standY(TAVOLO[0], TAVOLO[1]);
			out.add(new Chi("tavolo/funzionaria", TAVOLO[0], ty, TAVOLO[1] + 1, 0, Abito.AVVOCATO, null, Accessorio.FASCICOLO, null, 35, 64, true, 3_000));
			out.add(new Chi("tavolo/campi", TAVOLO[0] - 2, ty, TAVOLO[1], 1, Abito.CONTADINO, Accessorio.COPPOLA, null, Gesto.CHIACCHIERA, 35, 68, false, 9_000));
			out.add(new Chi("tavolo/campi2", TAVOLO[0] - 2, ty, TAVOLO[1] - 2, 2, Abito.CONTADINO, null, Accessorio.CARTELLO_FAVE, Gesto.STENDARDO, 24, 60, false, 9_000));
			out.add(new Chi("tavolo/capitano", TAVOLO[0] + 3, ty, TAVOLO[1], 3, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, Gesto.MANI_DIETRO, 31, 49, false, 9_000));
		}
		if (Ventomuto.tende(day, hour) && hour >= 7 && hour < 21) {
			for (int k = 0; k < TENDE.length; k++) {
				out.add(qui("tende/" + k, TENDE[k][0], TENDE[k][1], y, (int) TENDE[k][2], k == 2 ? Abito.CUOCO : Abito.MIMETICA, k == 2 ? null : Accessorio.BERRETTO_MIMETICO, null, new Gesto[] {Gesto.CHIACCHIERA, Gesto.BRACCIA_CONSERTE, Gesto.LAVORA_AL_BANCO, Gesto.MANI_DIETRO}[k], 20, 44));
			}
		}
		if (Ventomuto.aperto(day, hour)) {
			for (int k = 0; k < TERRAZZA.length; k++) {
				boolean small = k % 4 == 1;
				out.add(qui("ospite/" + k, OSPITI_U, TERRAZZA[k], y + CampoManovra.TERRAZZA_ALTA, 3, k == 0 || k == 3 ? Abito.CONTADINO : null, k == 0 ? Accessorio.COPPOLA : null, null, small ? Gesto.INDICA : k % 3 == 0 ? Gesto.BRACCIA_CONSERTE : null, small ? 7 : 24, small ? 12 : 72));
			}
		}
		return out;
	}

	/** For the pictures: with the hours as they were written. */
	static List<Chi> chi(long day, double hour) {
		return chi(day, hour, false);
	}

	private static boolean vicino(ServerLevel city, double x, double z) {
		return city.players().stream().anyMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < VEDE);
	}

	/** Every second. */
	static void gente(ServerLevel city, long day, double hour) {
		boolean known = letto;
		Stato now = leggi(city, day);
		letto = true;
		if (!known && now.corta && Ventomuto.giorno(day) == Giorno.GRANDE) {
			SetUps.again(); // the game has been opened on that very day: the barriers were asked for before one knew of the shorter hours
		}
		Ore shut = acceso() ? Ventomuto.strada(day, now.corta) : null;
		if (strada == null) {
			strada = tratto();
		}
		Closures.passing("ventomuto", shut != null && shut.ora(hour) ? strada : Set.of());
		if (!acceso()) {
			return;
		}
		avvisa(city, day, hour);
		for (Chi c : chi(day, hour, now.corta)) {
			if (!vicino(city, c.x, c.z)) {
				continue;
			}
			CittadinoEntity e = Custodi.tiene(city, "vento/" + c.key, c.raggio, c::va, c.x, c.y, c.z, c.way, c.abito, c.testa, c.mano, c.gesto);
			if (e != null && c.key.equals("campi/0") && city.getGameTime() % 400 < 20) {
				Spoken.key(K + "grida." + Math.floorMod(city.getGameTime() / 400, 4L)).aloud(e, 90);
			}
		}
		if (Ventomuto.protesta(day, hour) && city.getGameTime() % 900 < 20 && vicino(city, Terrequiete.x(TRATTORI[1][0], TRATTORI[1][1]), Terrequiete.z(TRATTORI[1][0], TRATTORI[1][1]))) { // one of the tractors has its say
			city.playSound(null, Terrequiete.x(TRATTORI[1][0], TRATTORI[1][1]), Terrequiete.livello() + 1.5, Terrequiete.z(TRATTORI[1][0], TRATTORI[1][1]), it.trapanimafia.vehicles.VehiclesFeature.CLACSON, SoundSource.NEUTRAL, 1.6f, 0.7f);
		}
	}

	/** On the phone: that the road will be shut; and, to who has lent a hand, the thanks when the money has come. */
	private static void avvisa(ServerLevel city, long day, double hour) {
		int c = CityCalendar.cycleDay(day);
		Regole r = Ventomuto.regole();
		boolean soon = c == r.grande() - 1 && hour >= 17 || c == r.arrivo() && hour >= 8 && hour < r.strada().da(), paid = c == r.paga() && hour >= 10;
		if (!soon && !paid) {
			return;
		}
		for (ServerPlayer p : List.copyOf(city.players())) {
			if (soon && AVVISATI.getOrDefault(p.getUUID(), -1L) != day) {
				AVVISATI.put(p.getUUID(), day);
				Ore o = Ventomuto.strada(c == r.arrivo() ? day : day + 1, noto.corta);
				PhoneService.notify(p, Component.translatable(K + "sms.da"), "comune", Component.translatable(K + "sms.strada", r.via(), CityCalendar.clock(o.da()), CityCalendar.clock(o.a()), c == r.arrivo() ? Component.translatable(K + "sms.oggi") : Component.translatable(K + "sms.domani")));
			}
			Mano m = mano(p, day);
			if (paid && m.cosa != 0 && (m.cosa & Mano.RINGRAZIATO) == 0) {
				segna(p, day, Mano.RINGRAZIATO);
				PhoneService.notify(p, Component.translatable(K + "sms.coop"), "comune", Component.translatable(K + "sms.grazie", cifra(r.danni()[Tavolo.somma(noto.firmato, noto.conta)])));
				ItemStack oil = new ItemStack(FoodFeature.OLIO_NUOVO);
				if (!p.getInventory().add(oil)) {
					p.drop(oil, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
			}
		}
	}

	// ------------------------------------------------------------------ what one asks for

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String key = Custodi.chiave(r.id());
		if (key == null) {
			return;
		}
		long day = giorno(p);
		double hour = ora(p);
		if (key.equals("campo/operatore") && Ventomuto.aperto(day, hour) && AllaStazione.libera(day, hour) && !InCorso.occupato(p)) {
			out.add(new DialogueOptions.Option("vento_prova", Component.translatable(K + "chiedi.prova"), 0));
		}
		if (!key.startsWith("vento/")) {
			return;
		}
		if (key.startsWith("vento/campi/") && Ventomuto.protesta(day, hour) && !InCorso.occupato(p)) {
			out.add(new DialogueOptions.Option("vento_mano", Component.translatable(K + "chiedi.mano"), 0));
		}
		if (key.equals("vento/tavolo/funzionaria") && Ventomuto.tavolo(day, hour)) {
			out.add(new DialogueOptions.Option("vento_tavolo", Component.translatable(K + "chiedi.tavolo"), 0));
		}
		out.add(new DialogueOptions.Option("vento_parla", Component.translatable(K + "chiedi.parla"), 1));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String key = Custodi.chiave(r.id());
		if (key == null || !id.startsWith("vento_") || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		long day = giorno(p);
		switch (id) {
			case "vento_prova" -> {
				InCorso.comincia(p, new AllaStazione(p, true), (q, where, w, vote, points) -> q.sendSystemMessage(Component.translatable(K + "prova." + vote).withStyle(vote == 2 ? ChatFormatting.GREEN : ChatFormatting.GRAY)));
				return new DialogueOptions.Reply(null, true);
			}
			case "vento_mano" -> {
				if ((mano(p, day).cosa & Mano.CONTA) != 0) {
					return DialogueOptions.Reply.of(Spoken.key(K + "gia_contato"));
				}
				InCorso.comincia(p, new Conta(p, p.getUUID().getLeastSignificantBits() ^ day * 7919L), (q, where, w, vote, points) -> contato(q, where, vote));
				return DialogueOptions.Reply.of(Spoken.key(K + "vieni"));
			}
			case "vento_tavolo" -> {
				Stato now = leggi(city, day);
				if (now.firmato) {
					return DialogueOptions.Reply.of(Spoken.key(K + "gia_firmato"));
				}
				SEDUTI.computeIfAbsent(p.getUUID(), k -> new Seduto());
				Pagine.mostra(p, "tavolo:");
				return new DialogueOptions.Reply(null, true);
			}
			default -> {
				String who = key.startsWith("vento/campi/") || key.startsWith("vento/tavolo/campi") ? "campi" : key.startsWith("vento/strada/") ? "strada" : key.startsWith("vento/ospite/") ? r.identity().age() < 14 ? "bambino" : "ospite" : key.equals("vento/caffe") ? "caffe" : key.equals("vento/tavolo/funzionaria") ? "funzionaria" : key.equals("vento/tavolo/capitano") ? "capitano" : "tende";
				return DialogueOptions.Reply.of(Spoken.key(K + "dice." + who + "." + Math.floorMod(day / 28 + r.id().getLeastSignificantBits(), 3L)));
			}
		}
	}

	/** The count is done: it is written down, those of the fields say thank you. */
	private static void contato(ServerPlayer p, ServerLevel city, int vote) {
		long day = giorno(p);
		Stato now = leggi(city, day);
		scrive(city, new Stato(now.anno, Math.max(now.conta, vote), now.firmato, now.corta));
		segna(p, day, Mano.CONTA);
		if (vote > 0) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		}
		p.sendSystemMessage(Component.translatable(K + "contato." + vote).withStyle(vote == 2 ? ChatFormatting.GREEN : ChatFormatting.GRAY));
	}

	/** A button of the sheet of the table. */
	private static void alTavolo(ServerPlayer p, String action) {
		Seduto s = SEDUTI.get(p.getUUID());
		long day = giorno(p);
		if (s == null || !(p.level() instanceof ServerLevel city)) {
			return;
		}
		if (action.equals("saluta") || !Ventomuto.tavolo(day, ora(p)) || Math.hypot(p.getX() - TAVOLO[0], p.getZ() - TAVOLO[1]) > 24) {
			Pagine.chiudi(p);
			p.closeContainer();
			return;
		}
		if (action.length() == 2 && Character.isDigit(action.charAt(0)) && Character.isDigit(action.charAt(1))) {
			s.vie[Math.clamp(action.charAt(0) - '0', 0, 2)] = Math.clamp(action.charAt(1) - '0', 0, 2);
			return;
		}
		if (!action.equals("propongo") || s.prove >= Tavolo.PROVE || s.ultimo != null && s.ultimo.firmato()) {
			return;
		}
		Stato now = leggi(city, day);
		s.ultimo = Tavolo.esito(s.vie, now.conta);
		s.prove++;
		if (s.ultimo.firmato()) {
			scrive(city, new Stato(now.anno, now.conta, true, Tavolo.corta(s.vie)));
			segna(p, day, Mano.TAVOLO);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
			city.playSound(null, p.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.NEUTRAL, 0.9f, 1f);
		} else {
			city.playSound(null, p.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.5f, 0.9f);
		}
	}
}
