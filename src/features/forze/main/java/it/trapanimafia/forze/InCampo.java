package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.forze.ParcoMezzi.Mezzo;
import it.trapanimafia.forze.ParcoMezzi.Patentino;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.CampoManovra;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * The training ground with people in it (phase 28 [FA-41, FA-42, FA-44, FA-50]): who looks after the shed and lends the vehicles, the mechanic, the instructor by the ring, two vehicles that go round on their own on some mornings; the lorry
 * that brings one there from the barracks and back. Server thread.
 */
final class InCampo implements DialogueOptions.Provider {
	private static final String K = PaginaCampo.K;
	private static final double VEDE = 110, VEDE_GIRI = 140, LASCIA_GIRI = 175;
	/** The last lorry of the day; how early the first is. */
	private static final double PRIMO = 7.4, ULTIMO = 15.5;
	/** Where who comes by lorry gets off, and where it leaves one in a yard: by the columns of the plans. */
	private static final double SCENDE_U = 9.5, SCENDE_V = 24;
	private static final int CORTILE_U = 6, CORTILE_V = 13;
	/** The mornings when two of them go round by themselves, and from when to when. */
	private static final double GIRI_DA = 9, GIRI_A = 12;

	private static final Oggi SALUTO = new Oggi("campo_saluto");
	private static VehicleEntity ruote, cingoli;
	private static double fatti, fattiCingoli;

	private InCampo() {
	}

	static void clear() {
		ruote = null;
		cingoli = null;
		fatti = 0;
		fattiCingoli = 0;
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static boolean acceso() {
		return Sistema.MEZZI.acceso() && Sistema.ZONE.acceso() && Sistema.CARRIERA.acceso();
	}

	/** Whether the lorry leaves for the training ground now, with somebody who serves on it. */
	static boolean partenza(Ferma f, long day, double hour) {
		return acceso() && f.inServizio() && Orario.feriale(day) && hour >= PRIMO && hour < ULTIMO && Disciplina.di(f) != Disciplina.CONSEGNA;
	}

	static void register() {
		DialogueOptions.register(new InCampo());
		Ingresso.passa((p, zone, day, hour) -> Terrequiete.qui(zone) && acceso() && Ferme.serve(p) && hour >= 7 && hour < 18);
		Pagine.register("tiro", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaCampo.tiro(AlBersaglio.ULTIMI.getOrDefault(p.getUUID(), List.of()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				chiude(p);
			}
		});
		Pagine.register("campo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaCampo.prima(stato(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				ordina(p, action);
			}
		});
	}

	private static PaginaCampo.Stato stato(ServerPlayer p) {
		Ferma f = Ferme.di(p);
		long day = giorno(p);
		Set<String> out = new HashSet<>();
		String mine = null;
		VehicleEntity my = Rimessa.di(p.getUUID());
		for (Mezzo m : ParcoMezzi.parco()) {
			if (Rimessa.occupato(m)) {
				out.add(m.id());
			}
			if (my != null && my.kind() == m.tipo() && my.color() == m.livrea()) {
				mine = m.id();
			}
		}
		return new PaginaCampo.Stato(day, ora(p), f.servizio().grado(), Patentini.di(p), f.restano(day), InCorso.occupato(p), out, mine, Rimessa.resta(p.getUUID(), p.level().getGameTime()), LineaDiTiro.aperto(day, ora(p)), LineaDiTiro.acceso() ? Poligono.prossimo(day + (ora(p) >= Poligono.ALLE ? 1 : 0)) : -1, AllaStazione.libera(day, ora(p)),
				AlLancio.aperta(day, ora(p)), AllaVernice.aperta(day, ora(p)), Protezioni.acceso() && LineaDiTiro.acceso() ? Vernice.prossima(day + (ora(p) >= Vernice.ALLE ? 1 : 0)) : -1);
	}

	// ------------------------------------------------------------------ there and back

	private static void sposta(ServerPlayer p, ServerLevel city, double x, double y, double z, float yaw, String how) {
		if (p.getVehicle() != null) {
			p.stopRiding();
		}
		p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, true, false));
		p.teleportTo(city, x, y, z, Set.of(), yaw, 0, true);
		p.sendSystemMessage(Component.translatable(K + "viaggio." + how).withStyle(ChatFormatting.GRAY));
		city.playSound(null, p.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.6f, 0.7f);
	}

	/** Sets somebody down in the training ground; {@code how} says how they have come. */
	static void alCampo(ServerPlayer p, ServerLevel city, String how) {
		sposta(p, city, Terrequiete.x(SCENDE_U, SCENDE_V), Terrequiete.livello() + 0.1, Terrequiete.z(SCENDE_U, SCENDE_V), Terrequiete.yaw(-1, 0.3), how);
	}

	private static void inCaserma(ServerPlayer p, ServerLevel city) {
		Zona z = Ferme.zona(Ferme.di(p));
		sposta(p, city, z.x(CORTILE_U, CORTILE_V) + 0.5, CityTerrain.standY(z.varco()[0], z.varco()[1]) + 0.1, z.z(CORTILE_U, CORTILE_V) + 0.5, z.yaw(0), "ritorno");
	}

	// ------------------------------------------------------------------ who is there

	static CittadinoEntity tiene(ServerLevel city, String key, double u, double v, int turn, Abito dress, Accessorio head, Accessorio hand, Gesto habit, int from, int to) {
		return Custodi.tiene(city, "campo/" + key, 9_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= from && r.identity().age() <= to, (int) Math.floor(Terrequiete.x(u, v)), Terrequiete.livello(), (int) Math.floor(Terrequiete.z(u, v)), Terrequiete.zona().way(turn), dress, head, hand, habit);
	}

	/** Every second. */
	static void gente(ServerLevel city, long day, double hour) {
		double mx = Terrequiete.x(-30, 40), mz = Terrequiete.z(-30, 40);
		if (!acceso() || !Terrequiete.lavora(day, hour) || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - mx, p.getZ() - mz) < VEDE)) {
			return;
		}
		tiene(city, "capo", -15, 21, 0, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, Gesto.MANI_DIETRO, 38, 56);
		tiene(city, "meccanico", CampoManovra.OFFICINA_U0 + 2, 15, 3, Abito.MECCANICO, Accessorio.BERRETTO_MIMETICO, null, Gesto.LAVORA_AL_BANCO, 24, 50);
		tiene(city, "pista", -44, 49, 0, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, Accessorio.TACCUINO, null, 30, 48);
		tiene(city, "sergente", 13, 19, 0, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, Gesto.BRACCIA_CONSERTE, 26, 44);
		for (ServerPlayer p : city.players()) {
			if (Terrequiete.dentro(Terrequiete.u(p.getX(), p.getZ()), Terrequiete.v(p.getX(), p.getZ())) && Ferme.serve(p) && SALUTO.getOrDefault(p.getUUID(), -1L) != day) {
				CittadinoEntity e = chi("capo");
				if (e != null && p.distanceTo(e) < 24) {
					SALUTO.put(p.getUUID(), day);
					e.face(p, 100);
					Spoken.key(K + "capo.saluto." + Math.floorMod(day, 3L)).aloud(e, 100);
				}
			}
		}
	}

	private static CittadinoEntity chi(String key) {
		UUID who = Custodi.chi("campo/" + key);
		return who == null ? null : it.trapanimafia.residents.ResidentsFeature.director().entityOf(who);
	}

	/** On which mornings two of them go round by themselves: those of the range. */
	static boolean giri(long day, double hour) {
		int week = CityCalendar.weekday(day);
		return Orario.feriale(day) && (week == 1 || week == 3) && hour >= GIRI_DA && hour < GIRI_A;
	}

	/** Every tick: the two that go round, while nobody has them. */
	static void tick(ServerLevel city, long now) {
		if (now % 20 == 11) {
			long clock = city.getServer().overworld().getOverworldClockTime();
			boolean on = acceso() && giri(CityCalendar.day(clock), CityCalendar.hour(clock));
			double mx = Terrequiete.x(-52, 93), mz = Terrequiete.z(-52, 93);
			double near = city.players().stream().mapToDouble(p -> Math.hypot(p.getX() - mx, p.getZ() - mz)).min().orElse(9999);
			boolean there = ruote != null || cingoli != null, want = on && near < (there ? LASCIA_GIRI : VEDE_GIRI) && city.players().stream().noneMatch(p -> InCorso.di(p) instanceof ProvaGuida || Rimessa.di(p.getUUID()) != null);
			ruote = gira(city, ruote, ParcoMezzi.di("ruote"), want, Giri.anello(fatti));
			cingoli = gira(city, cingoli, ParcoMezzi.di("cingoli"), want, Giri.dossi(fattiCingoli));
		}
		if (ruote != null && !davanti(city, ruote)) {
			fatti += 0.36;
			muove(ruote, Giri.anello(fatti));
		}
		if (cingoli != null && !davanti(city, cingoli)) {
			fattiCingoli += 0.2;
			muove(cingoli, Giri.dossi(fattiCingoli));
		}
	}

	private static VehicleEntity gira(ServerLevel city, VehicleEntity v, Mezzo m, boolean want, double[] at) {
		String bay = Terrequiete.ZONA + "/" + m.baia();
		if (v != null && (v.isRemoved() || !want)) {
			v.discard();
			Rimessa.riempie(bay);
			return null;
		}
		if (!want) {
			return v;
		}
		Rimessa.vuota(bay, 60, city.getGameTime());
		if (v != null || city.getChunkSource().getChunkNow(Mth.floor(at[0]) >> 4, Mth.floor(at[2]) >> 4) == null) {
			return v;
		}
		VehicleEntity one = Rimessa.mette(city, m.tipo(), m.livrea(), at);
		if (one == null) {
			return null;
		}
		one.setTraffic(true);
		return city.addFreshEntity(one) ? one : null;
	}

	private static void muove(VehicleEntity v, double[] at) {
		float yaw = Mth.approachDegrees(v.getYRot(), (float) at[3], 5);
		v.setPos(at[0], Math.abs(v.getY() - at[1]) > 2 ? at[1] : v.getY() + (at[1] - v.getY()) * 0.35, at[2]);
		v.setYRot(yaw);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
	}

	/** Whether somebody is in front of one of them: it waits. */
	private static boolean davanti(ServerLevel city, VehicleEntity v) {
		double a = Math.toRadians(v.getYRot()), fx = -Math.sin(a), fz = Math.cos(a);
		return !city.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, v.getBoundingBox().move(fx * 5, 0, fz * 5).inflate(0.4), e -> e != v && !(e.getVehicle() instanceof VehicleEntity) && !e.isSpectator()).isEmpty();
	}

	// ------------------------------------------------------------------ what one asks for

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String key = Custodi.chiave(r.id());
		if (key == null || !key.startsWith("campo/")) {
			return;
		}
		if (Ferme.serve(p) && (key.endsWith("/capo") || key.endsWith("/sergente") || key.endsWith("/pista") || key.endsWith("/direttore") || key.endsWith("/arbitro") || key.endsWith("/operatore"))) {
			out.add(new DialogueOptions.Option("campo_ordini", Component.translatable(K + "chiedi.ordini"), 0));
		}
		out.add(new DialogueOptions.Option("campo_parla", Component.translatable(K + "chiedi.parla"), 1));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("campo_ordini")) {
			Pagine.mostra(p, "campo:");
			return new DialogueOptions.Reply(null, true);
		}
		if (!id.equals("campo_parla")) {
			return null;
		}
		String key = Custodi.chiave(r.id());
		String who = key == null ? "capo" : key.startsWith("campo/tiro/") || key.startsWith("campo/aspetta/") || key.startsWith("campo/lancio/") ? "soldato" : key.startsWith("campo/vernice/") ? "vernice" : key.substring(key.lastIndexOf('/') + 1);
		return DialogueOptions.Reply.of(Spoken.key(K + "dice." + who + "." + Math.floorMod(giorno(p) + r.id().getLeastSignificantBits(), 3L)));
	}

	/** A button of the sheet. */
	private static void ordina(ServerPlayer p, String action) {
		if (!(p.level() instanceof ServerLevel city) || !Ferme.serve(p)) {
			return;
		}
		if (action.equals("basta")) {
			InCorso.basta(p, true);
			return;
		}
		if (!Terrequiete.dentro(Terrequiete.u(p.getX(), p.getZ()), Terrequiete.v(p.getX(), p.getZ())) || InCorso.occupato(p)) {
			return;
		}
		Ferma f = Ferme.di(p);
		long day = giorno(p);
		if (action.equals("rendi")) {
			Rimessa.rende(p.getUUID());
			return;
		}
		if (action.equals("torna")) {
			Rimessa.rende(p.getUUID());
			chiude(p);
			inCaserma(p, city);
			return;
		}
		if (!Terrequiete.lavora(day, ora(p)) || Rimessa.di(p.getUUID()) != null) {
			return;
		}
		boolean may = f.inServizio() && f.restano(day) > 0 && Disciplina.di(f) != Disciplina.CONSEGNA;
		if (action.equals("officina")) {
			if (may && Ferme.turno(p, new Manutenzione(p, Terrequiete.zona(), p.getUUID().getLeastSignificantBits() ^ day * 7919L ^ f.servizio().turni()), vote -> {
			})) {
				chiude(p);
			}
			return;
		}
		if (action.equals("tiro") && may && LineaDiTiro.aperto(day, ora(p))) {
			AlBersaglio range = AlBersaglio.chiede(p, Patentini.regole(p), p.getUUID().getLeastSignificantBits() ^ day * 7919L ^ f.servizio().turni());
			if (range == null) {
				p.sendSystemMessage(Component.translatable(AlBersaglio.T + "pieno").withStyle(ChatFormatting.YELLOW));
			} else if (Ferme.turno(p, range, vote -> {
			})) {
				if (range.fogli() != null) {
					Pagine.mostra(p, "quesito:");
				} else {
					chiude(p);
				}
			}
			return;
		}
		if (action.equals("buca") && may && AlLancio.aperta(day, ora(p)) || action.equals("vernice") && may && AllaVernice.aperta(day, ora(p))) {
			Lavoro turn = action.equals("buca") ? AlLancio.chiede(p) : AllaVernice.chiede(p);
			if (turn == null) {
				p.sendSystemMessage(Component.translatable(AlLancio.B + "occupato").withStyle(ChatFormatting.YELLOW));
			} else if (Ferme.turno(p, turn, vote -> {
			})) {
				chiude(p);
			} else {
				turn.finisce(city);
			}
			return;
		}
		if (action.equals("stazione") && may && f.servizio().grado() > 0 && AllaStazione.libera(day, ora(p))) {
			if (Ferme.turno(p, new AllaStazione(p, false), vote -> {
			})) {
				chiude(p);
			}
			return;
		}
		if (action.equals("tiro_mezzo") && may && LineaDiTiro.aperto(day, ora(p)) && Patentini.ha(p, Patentino.CINGOLI)) {
			VehicleEntity v = Rimessa.presta(p, city, ParcoMezzi.di("cingoli"), -1);
			if (v != null && !Ferme.turno(p, new TiroMezzo(p, v), vote -> {
			})) {
				Rimessa.rende(p.getUUID());
			}
			chiude(p);
			return;
		}
		if (action.startsWith("prova_")) {
			Patentino what = Patentino.di(action.substring(6));
			if (what == null || ParcoMezzi.prova(what, f.servizio().grado(), Patentini.di(p)) != ParcoMezzi.Esito.SI || !may) {
				return;
			}
			VehicleEntity v = Rimessa.presta(p, city, ParcoMezzi.scuola(what), -1);
			if (v != null && !Ferme.turno(p, new ProvaGuida(p, what, v), vote -> passato(p, city, what, vote))) {
				Rimessa.rende(p.getUUID());
			}
			chiude(p);
			return;
		}
		if (action.startsWith("prendi_")) {
			Mezzo m = ParcoMezzi.di(action.substring(7));
			if (m != null && ParcoMezzi.puo(m, f.servizio().grado(), Patentini.di(p)) == ParcoMezzi.Esito.SI && Rimessa.presta(p, city, m, ParcoMezzi.libera()) != null) {
				p.sendSystemMessage(Component.translatable(K + "preso", PaginaCampo.t("mezzo." + m.id())).withStyle(ChatFormatting.GREEN));
				chiude(p);
			}
		}
	}

	private static void chiude(ServerPlayer p) {
		Pagine.chiudi(p);
		p.closeContainer();
	}

	private static void passato(ServerPlayer p, ServerLevel city, Patentino what, int vote) {
		if (vote <= 0) {
			p.sendSystemMessage(Component.translatable(K + "prova.male").withStyle(ChatFormatting.YELLOW));
			return;
		}
		Patentini.impara(p, what);
		city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1f);
		p.sendSystemMessage(Component.translatable(K + "prova.passata." + what.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GOLD));
	}
}
