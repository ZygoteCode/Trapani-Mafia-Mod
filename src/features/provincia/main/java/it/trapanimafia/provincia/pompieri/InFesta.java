package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.events.chiesa.Parrocchie;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.events.chiesa.Ricorrenze;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.pompieri.SantaBarbara.Momento;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The two days of the year on which the fire brigade is among the people (phase 26 [VF-43, VF-44]): Santa Barbara, with its silence, and the open day, with its noise. Who has done the course may carry the wreath; whoever stands still while
 * the silence lasts has done all there was to do. Server thread.
 */
public final class InFesta {
	private static final String K = Pompieri.K + "barbara.", A = Pompieri.K + "aperte.";
	private static final int UOMINI = 11, FAMIGLIE = 8, IN_CHIESA = 10, MARINAI = 4;
	/** How long the silence lasts, in ticks; how many ticks there are between one line of the figures and the next, one turn of the children and the next. */
	private static final int SILENZIO = 600, RIGA = 150, TURNO = 220;
	private static final double SENTE = 45;

	/** Who carries the wreath, whether it has been laid today; since when the silence lasts, and from where those who keep it have not moved. */
	private static UUID porta;
	private static long posata = Long.MIN_VALUE, silenzio = Long.MIN_VALUE, letto = Long.MIN_VALUE;
	private static final Map<UUID, Vec3> FERMI = new HashMap<>();
	/** Which line of the figures is the next to be read, and when. */
	private static int riga;
	private static long prossima;
	private static final Oggi RACCOLTI = new Oggi("vvf_silenzio"), SPENTA = new Oggi("vvf_casetta"), CAPPELLINI = new Oggi("vvf_cappellini");
	/** How many jets each has thrown at the little house; how many helmets each has given out. */
	private static final Map<UUID, Integer> GETTI = new HashMap<>(), DATI = new HashMap<>();
	private static final Map<UUID, Long> ULTIMO = new HashMap<>();
	private static Chiesa duomo;
	private static Momento prima = Momento.NIENTE;

	private InFesta() {
	}

	static void clear() {
		porta = null;
		posata = silenzio = letto = Long.MIN_VALUE;
		FERMI.clear();
		riga = 0;
		prossima = 0;
		GETTI.clear();
		DATI.clear();
		ULTIMO.clear();
		duomo = null;
		prima = Momento.NIENTE;
	}

	static void register() {
		SetUps.register((long day) -> cose(day));
		Usi.on((p, city, pos, state) -> corona(p, city, pos), "corona_vvf");
		Usi.on((p, city, pos, state) -> casetta(p, city, pos), "casetta_pompieropoli");
		Usi.on((p, city, pos, state) -> tavolo(p, city, pos), "tavolo_cappellini");
		NewsDesk.addSpecial(day -> SantaBarbara.giorno(day) ? "trapani_mafia.news.special.santa_barbara" : PorteAperte.giorno(day) ? "trapani_mafia.news.special.porte_aperte" : PorteAperte.giorno(day + 1) ? "trapani_mafia.news.special.porte_aperte_domani" : null);
	}

	/** What is put up for them: the stands of the open day; the wreath on the days after. */
	public static List<SetUps.SetUp> cose(long day) {
		int y = Percorso.SUOLO;
		List<SetUps.SetUp> out = new ArrayList<>();
		if (SantaBarbara.resta(day)) {
			out.add(posata(0));
		}
		if (PorteAperte.giorno(day)) {
			out.add(new SetUps.SetUp("vvf/aperte/casetta", PorteAperte.CASETTA[0], PorteAperte.CASETTA[1], PorteAperte.DALLE, PorteAperte.ALLE + 0.3, () -> new Pieces().add("casetta_pompieropoli", PorteAperte.CASETTA[0], y, PorteAperte.CASETTA[1], 0).blocks()));
			out.add(new SetUps.SetUp("vvf/aperte/tavolo", PorteAperte.TAVOLO[0], PorteAperte.TAVOLO[1], PorteAperte.DALLE, PorteAperte.ALLE + 0.3, () -> new Pieces().add("tavolo_cappellini", PorteAperte.TAVOLO[0], y, PorteAperte.TAVOLO[1], 0).blocks()));
			out.add(new SetUps.SetUp("vvf/aperte/catasta", PorteAperte.CATASTA[0], PorteAperte.CATASTA[1], PorteAperte.DALLE, PorteAperte.ALLE + 0.3, () -> {
				Pieces p = new Pieces().add("catasta_prova", PorteAperte.CATASTA[0], y, PorteAperte.CATASTA[1], 0);
				for (int k = 0; k < 4; k++) { // the line nobody goes over
					p.add("cono_stradale", PorteAperte.CATASTA[0] - 2, y, PorteAperte.CATASTA[1] - 3 + k * 2 % 7, 0);
				}
				return p.blocks();
			}));
		}
		return out;
	}

	private static SetUps.SetUp posata(double from) {
		return new SetUps.SetUp("vvf/corona/posata", SantaBarbara.POSATA[0], SantaBarbara.POSATA[1], from, 24, () -> new Pieces().add("corona_vvf", SantaBarbara.POSATA[0], Percorso.SUOLO, SantaBarbara.POSATA[1], 2).blocks());
	}

	/** The cathedral, once its square is on the maps. */
	private static Chiesa duomo() {
		CityRepository.Loaded city = duomo == null ? CityRepository.get() : null;
		if (city != null) {
			for (Poi p : city.data().pois()) {
				String name = p.kind() == PoiKind.PLACE_OF_WORSHIP ? city.data().string(p.name()) : null;
				if (duomo == null && name != null && name.toLowerCase(java.util.Locale.ROOT).contains("cattedrale")) {
					duomo = Parrocchie.di(city, p);
				}
			}
		}
		return duomo;
	}

	private static boolean vicino(ServerPlayer p, double x, double z, double within) {
		return Math.hypot(p.getX() - x, p.getZ() - z) < within;
	}

	private static void dice(ServerLevel city, double x, double z, double within, Component what) {
		for (ServerPlayer p : city.players()) {
			if (vicino(p, x, z, within)) {
				p.sendSystemMessage(what);
			}
		}
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now) {
		if (porta != null) {
			portata(city, now);
		}
		if (silenzio != Long.MIN_VALUE) {
			silenzio(city, now);
		}
		if (now % 20 != 3) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Momento m = SantaBarbara.momento(day, hour);
		if (m != Momento.NIENTE || prima != Momento.NIENTE) {
			barbara(city, day, now, m);
		}
		prima = m;
		aperte(city, day, hour, now);
	}

	// ------------------------------------------------------------------ the 4th of December

	private static void festa(CittadinoEntity e, boolean sailor, Gesto g) {
		CitizenAccessories.part(e, sailor ? Abito.GUARDIA_COSTIERA : Abito.POMPIERE_FESTA, sailor ? Accessorio.BERRETTO_MARINA : Accessorio.BERRETTO_VVF, null, null, g);
	}

	private static void barbara(ServerLevel city, long day, long now, Momento m) {
		// the cathedral
		Chiesa c = duomo();
		if (c != null && c.ref() != 0) {
			int[] s = c.sagrato();
			boolean outside = m == Momento.SAGRATO || m == Momento.USCITA;
			if (m == Momento.MESSA && prima != Momento.MESSA) {
				Volontari.sparisce("barbara/duomo"); // they have gone in
				city.playSound(null, new BlockPos(c.x(), CityTerrain.standY(s[0], s[1]) + 3, c.z()), Ricorrenze.ORGANO, SoundSource.RECORDS, 1.4f, 1f);
				dice(city, s[0], s[1], 40, Component.translatable(K + "messa").withStyle(ChatFormatting.GRAY));
			}
			Volontari.tiene(city, "barbara/duomo", s[0], s[1], IN_CHIESA + MARINAI, outside, 4_000, r -> r.identity().age() >= 24 && r.identity().age() <= 60, (e, k) -> {
				int[] at = SantaBarbara.sagrato(s, c.verso(), k);
				festa(e, k >= IN_CHIESA, Gesto.MANI_DIETRO);
				e.setTarget(at[0], at[1], it.trapanimafia.residents.model.Activity.CHURCH, 1);
				e.getLookControl().setLookAt(s[0] + 0.5, e.getEyeY(), s[1] + 0.5);
			});
		}
		// the yard
		boolean yard = m == Momento.USCITA || m == Momento.CORONA || m == Momento.SILENZIO;
		Volontari.tiene(city, "barbara/schiera", 5732, 813, UOMINI, yard, 4_000, r -> r.identity().age() >= 24 && r.identity().age() <= 60, (e, k) -> {
			int[] at = SantaBarbara.schiera(k);
			festa(e, false, Gesto.MANI_DIETRO);
			e.setTarget(at[0], at[1], it.trapanimafia.residents.model.Activity.WORK, 1);
			e.getLookControl().setLookAt(SantaBarbara.STELE[0] + 0.5, e.getEyeY() - 0.3, SantaBarbara.STELE[1] + 0.5);
		});
		Volontari.tiene(city, "barbara/famiglie", 5732, 817, FAMIGLIE, yard, 4_000, r -> r.identity().age() >= 60 || r.identity().age() >= 30 && r.identity().female(), (e, k) -> {
			int[] at = SantaBarbara.famiglie(k);
			CitizenAccessories.part(e, null, null, null, null, k % 3 == 1 ? Gesto.BRACCIA_CONSERTE : null);
			e.setTarget(at[0], at[1], it.trapanimafia.residents.model.Activity.VISIT, 1);
			e.getLookControl().setLookAt(SantaBarbara.STELE[0] + 0.5, e.getEyeY() - 0.3, SantaBarbara.STELE[1] + 0.5);
		});
		if (m == Momento.CORONA && posata != day && porta == null) {
			if (prima != Momento.CORONA) {
				dice(city, 5732, 814, SENTE, Component.translatable(K + "attesa").withStyle(ChatFormatting.GOLD));
			}
			SetUps.add(new SetUps.SetUp("vvf/corona/attesa", SantaBarbara.ATTESA[0], SantaBarbara.ATTESA[1], 0, 24, () -> new Pieces().add("corona_vvf", SantaBarbara.ATTESA[0], Percorso.SUOLO, SantaBarbara.ATTESA[1], 1).blocks()));
		}
		if (m == Momento.SILENZIO && posata != day) { // nobody has asked for it: two of the crew
			posa(city, day, now, null);
		}
		// the figures, in the hall, while they are read
		Volontari.tiene(city, "barbara/aula", 5726, 797, 13, m == Momento.BILANCIO, 4_000, r -> r.identity().age() >= 24, (e, k) -> {
			boolean speaks = k == 0;
			int[] at = speaks ? new int[] {5722, 797} : k <= 8 ? new int[] {VitaCaserma.aula().get(k - 1).x(), VitaCaserma.aula().get(k - 1).z()} : new int[] {5723, 789 + (k - 9) * 4};
			if (speaks || k % 2 == 0) {
				festa(e, false, speaks ? Gesto.LEGGE : Gesto.GINOCCHIA);
			} else {
				CitizenAccessories.part(e, null, null, null, null, k <= 8 ? Gesto.GINOCCHIA : Gesto.BRACCIA_CONSERTE);
			}
			e.setTarget(at[0], at[1], it.trapanimafia.residents.model.Activity.VISIT, 1);
			e.getLookControl().setLookAt(speaks ? 5729 : 5722, e.getEyeY() - 0.4, 797);
		});
		if (m == Momento.BILANCIO) {
			legge(city, day, now);
		}
		if (m == Momento.PRANZO && prima != Momento.PRANZO) {
			dice(city, 5700, 830, 60, Component.translatable(K + "pranzo").withStyle(ChatFormatting.GRAY));
		}
	}

	/** A click on the wreath that waits. */
	private static boolean corona(ServerPlayer p, ServerLevel city, BlockPos pos) {
		if (Math.abs(pos.getX() - SantaBarbara.ATTESA[0]) > 1 || Math.abs(pos.getZ() - SantaBarbara.ATTESA[1]) > 1) {
			p.sendOverlayMessage(Component.translatable(K + "corona"));
			return true;
		}
		if (porta != null) {
			return true;
		}
		if (!Pompieri.volontario(p) && !Carriere.di(p).inServizio()) {
			p.sendOverlayMessage(Component.translatable(K + "non_tu"));
			return true;
		}
		porta = p.getUUID();
		SetUps.toglie("vvf/corona/attesa");
		p.sendSystemMessage(Component.translatable(K + "porta").withStyle(ChatFormatting.GOLD));
		TurnoVolontario.meta(p, SantaBarbara.STELE[0], SantaBarbara.STELE[1], K + "meta");
		return true;
	}

	/** Somebody has the wreath: slowly; who goes away with it gives it back. */
	private static void portata(ServerLevel city, long now) {
		ServerPlayer p = city.getServer().getPlayerList().getPlayer(porta);
		if (p == null || p.level() != city || !vicino(p, SantaBarbara.STELE[0], SantaBarbara.STELE[1], 34)) {
			if (p != null) {
				TurnoVolontario.meta(p, 0, 0, "");
			}
			porta = null;
			return;
		}
		p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6, 1, true, false, false));
	}

	/** A click on the stone. @return whether it was to lay the wreath */
	static boolean stele(ServerPlayer p, ServerLevel city) {
		if (!p.getUUID().equals(porta)) {
			return false;
		}
		TurnoVolontario.meta(p, 0, 0, "");
		posa(city, CityCalendar.day(city.getOverworldClockTime()), city.getGameTime(), p);
		return true;
	}

	private static void posa(ServerLevel city, long day, long now, ServerPlayer who) {
		porta = null;
		posata = day;
		SetUps.toglie("vvf/corona/attesa");
		SetUps.add(posata(0));
		dice(city, 5732, 814, SENTE, (who == null ? Component.translatable(K + "posata") : Component.translatable(K + "posata_da", who.getGameProfile().name())).withStyle(ChatFormatting.GOLD));
		dice(city, 5732, 814, SENTE, Component.translatable(K + "silenzio").withStyle(ChatFormatting.WHITE));
		silenzio = now;
		FERMI.clear();
		for (ServerPlayer p : city.players()) {
			if (vicino(p, 5732, 814, SENTE)) {
				FERMI.put(p.getUUID(), p.position());
			}
		}
	}

	/** Three slow strokes, and nobody moves. */
	private static void silenzio(ServerLevel city, long now) {
		long since = now - silenzio;
		if (since == 20 || since == 100 || since == 180) {
			city.playSound(null, SantaBarbara.STELE[0], Percorso.SUOLO + 6, SantaBarbara.STELE[1], SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 2.2f, 0.6f);
		}
		if (since % 10 == 0) {
			FERMI.entrySet().removeIf(e -> {
				ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
				return p == null || since > 60 && p.position().distanceTo(e.getValue()) > 2.5;
			});
			if (since <= 60) { // the time to find one's place
				FERMI.replaceAll((u, at) -> city.getServer().getPlayerList().getPlayer(u).position());
			}
		}
		if (since < SILENZIO) {
			return;
		}
		silenzio = Long.MIN_VALUE;
		dice(city, 5732, 814, SENTE, Component.translatable(K + "ricordo").withStyle(ChatFormatting.WHITE));
		city.playSound(null, 5706, Percorso.SUOLO + 2, 838, VehiclesFeature.GONG_CASERMA, SoundSource.NEUTRAL, 1.4f, 1f);
		long day = CityCalendar.day(city.getOverworldClockTime());
		for (UUID u : FERMI.keySet()) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(u);
			if (p != null && RACCOLTI.getOrDefault(u, Long.MIN_VALUE) != day) {
				RACCOLTI.put(u, day);
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			}
		}
		FERMI.clear();
	}

	/** The figures of the year, line by line, for who is in the hall. */
	private static void legge(ServerLevel city, long day, long now) {
		if (letto != day) {
			letto = day;
			riga = 0;
			prossima = 0;
		}
		List<Component> lines = PaginaFesta.bilancio(SantaBarbara.bilancio(day));
		if (riga < lines.size() && now >= prossima) {
			dice(city, 5728, 796, 15, lines.get(riga++).copy().withStyle(ChatFormatting.AQUA));
			prossima = now + RIGA;
		}
	}

	// ------------------------------------------------------------------ the open day

	private static void aperte(ServerLevel city, long day, double hour, long now) {
		boolean open = PorteAperte.aperto(day, hour);
		int x = PorteAperte.MIRA[0], z = PorteAperte.MIRA[1];
		long turn = now / TURNO;
		Volontari.tiene(city, "aperte/bambini", x, z, PorteAperte.BAMBINI, open, 5_000, r -> r.identity().age() >= 5 && r.identity().age() <= 11, (e, k) -> {
			int[] at = PorteAperte.bambino(k, turn);
			boolean aims = PorteAperte.alLancio(k, turn);
			CitizenAccessories.part(e, null, Accessorio.ELMO_POMPIERE, aims ? Accessorio.LANCIA_VVF : null, null, aims ? null : k % 3 == 0 ? Gesto.APPLAUDE : null);
			e.setTarget(at[0], at[1], it.trapanimafia.residents.model.Activity.VISIT, 1);
			e.getLookControl().setLookAt(PorteAperte.CASETTA[0] + 1, e.getEyeY() - 0.2, PorteAperte.CASETTA[1] + 0.5);
			if (aims && Math.hypot(e.getX() - at[0] - 0.5, e.getZ() - at[1] - 0.5) < 1.6) {
				getto(city, e.position().add(0, e.getBbHeight() * 0.7, 0), 1);
			}
		});
		Volontari.tiene(city, "aperte/genitori", x + 3, z + 1, PorteAperte.GENITORI, open, 5_000, r -> r.identity().age() >= 28 && r.identity().age() <= 48, (e, k) -> {
			int[] at = PorteAperte.genitore(k);
			CitizenAccessories.part(e, null, null, null, null, k % 3 == 0 ? Gesto.FOTOGRAFA : k % 3 == 1 ? Gesto.CHIACCHIERA : Gesto.APPLAUDE);
			e.setTarget(at[0], at[1], it.trapanimafia.residents.model.Activity.VISIT, 1);
			e.getLookControl().setLookAt(x + 0.5, e.getEyeY() - 0.6, z + 0.5);
		});
		Volontari.tiene(city, "aperte/squadra", x + 1, z - 1, 3, open, 4_000, r -> r.identity().age() >= 24 && r.identity().age() <= 56, (e, k) -> {
			int[] at = PorteAperte.vigile(k);
			boolean shows = k == 2 && now % 800 < 120;
			CitizenAccessories.part(e, Abito.POMPIERE, k == 2 ? Accessorio.ELMO_POMPIERE : null, k == 2 ? Accessorio.ESTINTORE_MANO : null, null, k == 1 ? Gesto.PORGE : shows ? null : k == 0 ? Gesto.REGGE : Gesto.INDICA);
			e.setTarget(at[0], at[1], it.trapanimafia.residents.model.Activity.WORK, 1);
			int[] to = k == 0 ? PorteAperte.CASETTA : k == 1 ? new int[] {PorteAperte.TAVOLO[0], PorteAperte.TAVOLO[1] - 3} : PorteAperte.CATASTA;
			e.getLookControl().setLookAt(to[0] + 0.5, e.getEyeY() - 0.5, to[1] + 0.5);
			if (shows) {
				city.sendParticles(ParticleTypes.CLOUD, PorteAperte.CATASTA[0] + 0.5, Percorso.SUOLO + 0.7, PorteAperte.CATASTA[1] + 0.5, 24, 0.5, 0.3, 0.5, 0.03);
				city.playSound(null, e.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.7f, 1f);
			}
		});
		if (open && now % 800 > 260) { // the pile of wood burns, a little, until he shows how it is put out
			city.sendParticles(ParticleTypes.FLAME, PorteAperte.CATASTA[0] + 0.5, Percorso.SUOLO + 0.9, PorteAperte.CATASTA[1] + 0.5, 6, 0.25, 0.1, 0.25, 0.01);
			city.sendParticles(ParticleTypes.SMOKE, PorteAperte.CATASTA[0] + 0.5, Percorso.SUOLO + 1.6, PorteAperte.CATASTA[1] + 0.5, 4, 0.2, 0.3, 0.2, 0.01);
		}
		if (!open && !GETTI.isEmpty()) {
			GETTI.clear();
			DATI.clear();
		}
	}

	/** A jet of water at the little house: a small arc. */
	private static void getto(ServerLevel city, Vec3 from, int strong) {
		double tx = PorteAperte.CASETTA[0] + 1, ty = Percorso.SUOLO + 1, tz = PorteAperte.CASETTA[1] + 0.2;
		for (int k = 1; k <= 10; k++) {
			double t = k / 10.0;
			city.sendParticles(new DustParticleOptions(k % 3 == 0 ? 0xFFFFFF : 0xCFE6F2, 0.8f), Mth.lerp(t, from.x, tx), Mth.lerp(t, from.y, ty) + 1.4 * t * (1 - t), Mth.lerp(t, from.z, tz), 2 * strong, 0.05, 0.05, 0.05, 0);
		}
		city.sendParticles(ParticleTypes.SPLASH, tx, ty, tz, 10 * strong, 0.4, 0.2, 0.1, 0.05);
	}

	private static boolean casetta(ServerPlayer p, ServerLevel city, BlockPos pos) {
		long now = city.getGameTime(), day = CityCalendar.day(city.getOverworldClockTime());
		if (!PorteAperte.aperto(day, CityCalendar.hour(city.getOverworldClockTime())) || !vicino(p, pos.getX(), pos.getZ(), PorteAperte.LONTANO)) {
			p.sendOverlayMessage(Component.translatable(A + "casetta"));
			return true;
		}
		if (now - ULTIMO.getOrDefault(p.getUUID(), 0L) < 8) {
			return true;
		}
		ULTIMO.put(p.getUUID(), now);
		int n = GETTI.merge(p.getUUID(), 1, Integer::sum);
		getto(city, p.getEyePosition().subtract(0, 0.4, 0), 2);
		city.playSound(null, p.blockPosition(), InCasa.GETTO_ACQUA, SoundSource.PLAYERS, 0.8f, 1.3f);
		if (n < PorteAperte.GETTI) {
			p.sendOverlayMessage(Component.translatable(A + "getto", PorteAperte.GETTI - n).withStyle(ChatFormatting.AQUA));
			return true;
		}
		GETTI.put(p.getUUID(), 0);
		city.sendParticles(ParticleTypes.HAPPY_VILLAGER, PorteAperte.CASETTA[0] + 1, Percorso.SUOLO + 2, PorteAperte.CASETTA[1] + 0.3, 16, 0.6, 0.4, 0.2, 0);
		city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.4f);
		if (SPENTA.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			p.sendOverlayMessage(Component.translatable(A + "spenta_ancora").withStyle(ChatFormatting.GREEN));
			return true;
		}
		SPENTA.put(p.getUUID(), day);
		p.sendSystemMessage(Component.translatable(A + "spenta").withStyle(ChatFormatting.GREEN));
		ItemStack cap = new ItemStack(PersonaggiFeature.item(Accessorio.CAPPELLINO_ROSSO));
		if (!p.getInventory().add(cap)) {
			p.drop(cap, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		return true;
	}

	/** The table with the small helmets: who is of the crew gives them out, whoever else looks. */
	private static boolean tavolo(ServerPlayer p, ServerLevel city, BlockPos pos) {
		long now = city.getGameTime(), day = CityCalendar.day(city.getOverworldClockTime());
		if (!PorteAperte.aperto(day, CityCalendar.hour(city.getOverworldClockTime())) || !Pompieri.volontario(p) && !Carriere.di(p).inServizio()) {
			p.sendOverlayMessage(Component.translatable(A + "tavolo"));
			return true;
		}
		if (now - ULTIMO.getOrDefault(p.getUUID(), 0L) < 30 || CAPPELLINI.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			p.sendOverlayMessage(Component.translatable(A + (CAPPELLINI.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day ? "cappellini_fatto" : "cappellino_piano")));
			return true;
		}
		ULTIMO.put(p.getUUID(), now);
		int n = DATI.merge(p.getUUID(), 1, Integer::sum);
		city.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
		p.sendOverlayMessage(Component.translatable(A + "cappellino." + (1 + (n - 1) % 5)).withStyle(ChatFormatting.GREEN));
		if (n >= 5) {
			CAPPELLINI.put(p.getUUID(), day);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			p.sendSystemMessage(Component.translatable(A + "cappellini").withStyle(ChatFormatting.GREEN));
		}
		return true;
	}
}
