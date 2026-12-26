package it.trapanimafia.armi;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.armi.Battuta.Esito;
import it.trapanimafia.armi.Battuta.Fase;
import it.trapanimafia.armi.Uscite.Terreno;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The drive in a team, as it happens (phase 29 [AR-27]): the names by the evening before, the register, the posts with their ribbons, the horn, those who come through the scrub with the dogs, what runs in front of them, and the horn again. Whoever
 * does not keep to the rules goes home, and does not come back until the next season. Server thread.
 */
final class Squadra {
	private static final String T = "trapani_mafia.armi.battuta.";

	/** Somebody who plays, on the morning of a drive. */
	private static final class Uno {
		boolean avvisato, carico;
		double fuori;
	}

	private static final Map<UUID, Uno> LORO = new HashMap<>();
	private static final Oggi INVITATI = new Oggi("armi_battuta"), CHIAMATI = new Oggi("armi_battuta_oggi");
	/** What has been done of the day: which horns have been blown, which of the runs have started; how many the players have taken. */
	private static final Set<String> FATTE = new HashSet<>();
	private static long giorno = Long.MIN_VALUE;
	private static int presi;

	private Squadra() {
	}

	static void clear() {
		LORO.clear();
		FATTE.clear();
		giorno = Long.MIN_VALUE;
		presi = 0;
	}

	static void register() {
		SetUps.register((day, x0, z0, side) -> {
			List<SetUp> out = new ArrayList<>();
			Terreno t = Parte.CACCIA.acceso() ? Uscite.battuta(day) : null;
			for (int post = -Battuta.POSTE / 2; t != null && post <= Battuta.POSTE / 2; post++) {
				int[] at = Battuta.dove(t, post);
				if (at[0] < x0 || at[0] >= x0 + side || at[1] < z0 || at[1] >= z0 + side) {
					continue;
				}
				CityRepository.Loaded l = CityRepository.ready(at[0], at[1]);
				if (l == null) {
					return null;
				}
				out.add(new SetUp("battuta/" + t.id() + "/" + post, at[0], at[1], 4, 11, () -> pezzo("picchetto_posta", at[0], at[1], 0)).vicino(2));
				int[][] ribbons = Battuta.nastri(t, post);
				for (int k = 0; k < 2; k++) {
					int[] r = ribbons[k];
					out.add(new SetUp("battuta/" + t.id() + "/" + post + "/nastro" + k, r[0], r[1], 4, 11, () -> pezzo("nastro_settore", r[0], r[1], Largo.verso(-t.uz(), t.ux()))).vicino(2));
				}
			}
			return out;
		});
		Sparo.ascolta((city, what) -> {
			ServerPlayer p = what.chi();
			if (!inCorso(p) || p.isCreative()) {
				return;
			}
			Terreno t = Uscite.battuta(Carte.giorno(p));
			int[] at = Battuta.dove(t, Battuta.posta(p.getUUID(), Carte.giorno(p)));
			boolean near = Math.hypot(p.getX() - at[0] - 0.5, p.getZ() - at[1] - 0.5) <= Battuta.POSTO + 1.5;
			Fase f = Battuta.fase(Carte.ora(p));
			if (Battuta.sparo(f, Battuta.settore(t, what.verso().x, what.verso().z), near) == Esito.VIA) {
				via(p, !f.corno() ? "prima" : near ? "settore" : "posta");
			} else if (what.chiE() instanceof SelvaticoEntity e && e.id().equals(t.specie())) {
				presi++;
				p.sendOverlayMessage(Component.translatable(T + "preso").withStyle(ChatFormatting.GREEN));
			}
		});
	}

	private static Map<BlockPos, BlockState> pezzo(String name, int x, int z, int way) {
		Map<BlockPos, BlockState> out = new LinkedHashMap<>();
		Block b = ArrediInterni.all().get(name);
		if (b != null) {
			BlockPos foot = new BlockPos(x, CityTerrain.standY(x, z), z);
			Direction facing = Direction.from2DDataValue(way + 2 & 3);
			BlockState s = b.defaultBlockState();
			if (s.hasProperty(HorizontalDirectionalBlock.FACING)) {
				s = s.setValue(HorizontalDirectionalBlock.FACING, facing);
			}
			if (b instanceof MultiArredoBlock m) {
				for (int part = 0; part < m.parts(); part++) {
					out.put(m.partPos(foot, facing, part), s.setValue(m.partProperty(), part));
				}
			} else {
				out.put(foot, s);
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ who takes part

	/** Whether somebody has signed the register of today's drive, and it is not over. */
	static boolean inCorso(ServerPlayer p) {
		long day = Carte.giorno(p);
		Uscita u = Carte.uscita(p);
		return u.iscritto() == day && u.firmato() && Uscite.battuta(day) != null && Battuta.fase(Carte.ora(p)) != Fase.FINITA;
	}

	/** Whether they are where they were put, between one horn and the other. */
	static boolean allaPosta(ServerPlayer p) {
		if (!inCorso(p) || !Battuta.fase(Carte.ora(p)).corno()) {
			return false;
		}
		int[] at = Battuta.dove(Uscite.battuta(Carte.giorno(p)), Battuta.posta(p.getUUID(), Carte.giorno(p)));
		return Math.hypot(p.getX() - at[0] - 0.5, p.getZ() - at[1] - 0.5) <= Battuta.POSTO + 1.5;
	}

	/** What is in the way of somebody's name on the list: the end of a key, or nothing. */
	static String manca(ServerPlayer p, long on) {
		String papers = Mattina.manca(p, on);
		return !papers.isEmpty() ? papers : Carte.uscita(p).fuoriGioco(on) ? "escluso" : !Carte.tesserino(p).puo(on) && Carte.tesserino(p).per(on).di(on) == null ? "settimana" : "";
	}

	static void tasto(ServerPlayer p, String action) {
		long day = Carte.giorno(p);
		double hour = Carte.ora(p);
		Uscita u = Carte.uscita(p);
		long next = Uscite.prossima(hour < 4 ? day : day + 1);
		ServerLevel city = p.level().getServer().getLevel(TrapaniWorld.LEVEL);
		switch (action) {
			case "iscrivi" -> {
				if (next >= 0 && next - day <= 3 && manca(p, next).isEmpty() && u.iscritto() < day) {
					Carte.salva(p, u.iscritto(next));
					p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.6f, 1);
				}
			}
			case "cancella" -> {
				if (u.iscritto() > day) {
					Carte.salva(p, u.iscritto(-1));
				}
			}
			case "sali" -> {
				Terreno t = Uscite.battuta(day);
				if (t != null && city != null && u.iscritto() == day && hour >= Battuta.RITROVO - 0.8 && hour < Battuta.FIRME) {
					Mattina.sposta(p, city, t.px(3, -22) + 0.5, t.pz(3, -22) + 0.5, (float) Math.toDegrees(Math.atan2(t.uz(), t.ux())));
					p.sendSystemMessage(Component.translatable(T + "arrivato").withStyle(ChatFormatting.GRAY));
				}
			}
			case "firma" -> {
				if (u.iscritto() == day && !u.firmato() && Battuta.fase(hour) == Fase.RITROVO) {
					if (!Vestiti.visibile(p)) {
						Mattina.daSeManca(p, "giubbino_alta_visibilita");
						p.sendSystemMessage(Component.translatable(T + "gilet").withStyle(ChatFormatting.YELLOW));
						return;
					}
					Carte.salva(p, u.firma());
					if (Carte.tesserino(p).puo(day)) {
						Carte.salva(p, Carte.tesserino(p).segna(day, Caccia.dove(p).ambito() == null ? "" : Caccia.dove(p).ambito().id()));
					}
					p.level().playSound(null, p.blockPosition(), ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.7f, 1);
					portaAllaPosta(p, day);
					Pagine.chiudi(p);
				}
			}
			case "posta" -> {
				if (inCorso(p)) {
					portaAllaPosta(p, day);
				}
			}
			default -> {
			}
		}
	}

	private static void portaAllaPosta(ServerPlayer p, long day) {
		int post = Battuta.posta(p.getUUID(), day);
		int[] at = Battuta.dove(Uscite.battuta(day), post);
		Pagine.portami(p, Component.translatable(T + "la_posta", post + Battuta.POSTE / 2 + 1), at[0], at[1]);
		p.sendSystemMessage(Component.translatable(T + "va_alla_posta", post + Battuta.POSTE / 2 + 1).withStyle(ChatFormatting.GOLD));
	}

	/** Sent home: the leader says why, and the name comes off the list until the next season. */
	static void via(ServerPlayer p, String why) {
		long day = Carte.giorno(p);
		Carte.salva(p, Carte.uscita(p).esclusa(Tesserino.stagione(day)));
		LORO.remove(p.getUUID());
		p.sendSystemMessage(Component.translatable(T + "via." + why).withStyle(ChatFormatting.RED));
		PhoneService.notify(p, Component.translatable(T + "capo"), "caccia", Component.translatable(T + "sms.via"));
		UUID boss = Custodi.chi("battuta/capo");
		Resident r = boss == null ? null : ResidentsFeature.resident(boss);
		if (r != null) {
			r.relation(p.getUUID()).changeAffinity(-8);
			r.relation(p.getUUID()).changeTrust(-8);
			ResidentsFeature.markDirty();
		}
	}

	static void parla(ServerPlayer p, CittadinoEntity c, String part) {
		long day = Carte.giorno(p);
		Uscita u = Carte.uscita(p);
		if (part.equals("capo") && u.iscritto() == day && Battuta.fase(Carte.ora(p)) == Fase.RITROVO) {
			Pagine.mostra(p, "caccia:regole");
		} else {
			Mattina.dice(p, c, part.equals("capo") ? "capo." + Battuta.fase(Carte.ora(p)).name().toLowerCase(java.util.Locale.ROOT) : part.startsWith("battitore") ? "battitore" : "vicino." + Math.floorMod(part.hashCode(), 3));
		}
	}

	// ------------------------------------------------------------------ by the clock

	/** Every five seconds, for each player: the evening before, and that they are below. */
	static void avvisa(ServerPlayer p, long day, double hour) {
		if (!Parte.CACCIA.acceso()) {
			return;
		}
		Uscita u = Carte.uscita(p);
		Terreno tomorrow = Uscite.battuta(day + 1), today = Uscite.battuta(day);
		if (tomorrow != null && hour >= 15 && hour < 20 && u.iscritto() < day + 1 && INVITATI.getOrDefault(p.getUUID(), -1L) != day && manca(p, day + 1).isEmpty()) {
			INVITATI.put(p.getUUID(), day);
			PhoneService.notify(p, Component.translatable(T + "capo"), "caccia", Component.translatable(T + "sms.invito", Component.translatable(tomorrow.specieKey()), tomorrow.nome()));
		}
		if (u.iscritto() == day && today == null) { // the court has stopped it in the night
			Carte.salva(p, u.iscritto(-1));
			PhoneService.notify(p, Component.translatable(T + "capo"), "caccia", Component.translatable(T + "sms.sospesa"));
		} else if (u.iscritto() == day && hour >= Battuta.RITROVO - 0.8 && hour < Battuta.FIRME && !u.firmato() && CHIAMATI.getOrDefault(p.getUUID(), -1L) != day) {
			CHIAMATI.put(p.getUUID(), day);
			PhoneService.notify(p, Component.translatable(T + "capo"), "caccia", Component.translatable(T + "sms.sotto_casa"));
		} else if (u.iscritto() >= 0 && u.iscritto() <= day && !u.firmato() && (u.iscritto() < day || hour >= Battuta.INIZIO)) {
			Carte.salva(p, u.iscritto(-1));
			PhoneService.notify(p, Component.translatable(T + "capo"), "caccia", Component.translatable(T + "sms.non_venuto"));
		}
	}

	private static void corno(ServerLevel city, Terreno t, SoundEvent what) {
		double x = t.px(0, -18), z = t.pz(0, -18);
		city.playSound(null, x, CityTerrain.standY((int) x, (int) z) + 1.6, z, what, SoundSource.NEUTRAL, 1, 1);
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		Terreno t = Parte.CACCIA.acceso() ? Uscite.battuta(day) : null;
		Fase f = Battuta.fase(hour);
		if (day != giorno) {
			clear();
			giorno = day;
		}
		if (t == null || f == Fase.PRIMA || f == Fase.FINITA) {
			return;
		}
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - t.x(), p.getZ() - t.z()) < 420)) {
			return;
		}
		if (f == Fase.BRACCATA && FATTE.add("inizio")) {
			corno(city, t, ArmiSuoni.CORNO_INIZIO);
		} else if (f == Fase.SALUTI && FATTE.add("fine")) {
			corno(city, t, ArmiSuoni.CORNO_FINE);
			fine(city, t, day);
		}
		int mine = Integer.MIN_VALUE;
		for (ServerPlayer p : city.players()) {
			if (inCorso(p)) {
				mine = Battuta.posta(p.getUUID(), day);
				segue(city, p, t, f, day);
			}
		}
		gente(city, t, f, hour);
		if (f.corno()) {
			int post = mine == Integer.MIN_VALUE ? 1 : mine;
			List<Battuta.Corsa> runs = Battuta.corse(day, post, t.specie().equals("cinghiale"));
			for (int k = 0; k < runs.size(); k++) {
				Battuta.Corsa c = runs.get(k);
				if (hour >= c.ora() && hour < c.ora() + 0.4 && FATTE.add("corsa/" + k)) {
					Selvatici.spinge(city, t.specie(), c.quanti(), t.px(c.da(), Battuta.LONTANO), t.pz(c.da(), Battuta.LONTANO), t.px(c.a(), -Battuta.OLTRE), t.pz(c.a(), -Battuta.OLTRE));
				}
			}
		}
	}

	/** Somebody who takes part: at their post, or called back, or sent home. */
	private static void segue(ServerLevel city, ServerPlayer p, Terreno t, Fase f, long day) {
		Uno one = LORO.computeIfAbsent(p.getUUID(), k -> new Uno());
		int[] at = Battuta.dove(t, Battuta.posta(p.getUUID(), day));
		double away = Math.hypot(p.getX() - at[0] - 0.5, p.getZ() - at[1] - 0.5);
		ItemStack held = p.getMainHandItem();
		boolean loaded = held.getItem() instanceof ArmaItem && Carica.di(held).colpi() > 0;
		if (!f.corno() && loaded && away > Battuta.POSTO && !p.isCreative()) {
			if (one.carico) {
				one.fuori++;
				if (one.fuori > 12) {
					via(p, "carico");
				}
			} else {
				one.carico = true;
				one.fuori = 0;
				p.sendSystemMessage(Component.translatable(T + "scarica").withStyle(ChatFormatting.YELLOW));
			}
			return;
		}
		if (!f.corno()) {
			one.fuori = 0;
			return;
		}
		one.fuori = away <= Battuta.POSTO ? 0 : one.fuori + 1;
		switch (Battuta.posto(f, away, one.fuori)) {
			case RICHIAMO -> {
				if (one.fuori == 1) {
					corno(city, t, ArmiSuoni.CORNO_FERMA);
					p.sendSystemMessage(Component.translatable(T + "richiamo").withStyle(ChatFormatting.YELLOW));
				}
			}
			case VIA -> via(p, "lasciata");
			default -> {
				if (!one.avvisato) {
					one.avvisato = true;
					p.sendOverlayMessage(Component.translatable(T + "tra_i_nastri").withStyle(ChatFormatting.GOLD));
				}
			}
		}
	}

	/** Somebody of the team: what they are there for, where, which way they look, between which ages, what they have in their hands and do. */
	record Posto(String parte, double x, double z, int way, int da, int a, Accessorio mano, Gesto gesto) {
	}

	/** Who is where, all in orange: the leader and the others in a ring at the meeting, then each at their post; those who come through with the dogs while the horn says so. Pure. */
	static List<Posto> schiera(Terreno t, Fase f, double hour) {
		List<Posto> out = new ArrayList<>();
		boolean before = f == Fase.RITROVO, ring = before || f == Fase.SALUTI;
		int ahead = Largo.verso(-t.uz(), t.ux());
		out.add(new Posto("capo", t.px(0, ring ? -24 : -18), t.pz(0, ring ? -24 : -18), ahead, 50, 72, before ? Accessorio.TACCUINO : null, before ? Gesto.SCRIVE : Gesto.MANI_DIETRO));
		for (int post = -Battuta.POSTE / 2; post <= Battuta.POSTE / 2; post++) {
			if (ring) { // half a circle in front of who reads the rules, looking at him
				double a = (post + 0.5) * 0.36, r = 4.4 + Math.floorMod(post, 2) * 1.7, x = t.px(r * Math.sin(a), -24 + r * Math.cos(a)), z = t.pz(r * Math.sin(a), -24 + r * Math.cos(a));
				out.add(new Posto("posta" + post, x, z, Largo.verso(t.px(0, -24) - x, t.pz(0, -24) - z), 26, 70, before && post % 2 == 0 ? Accessorio.TAZZINA : Accessorio.DOPPIETTA_APERTA, null));
			} else {
				out.add(new Posto("posta" + post, t.px(post * Battuta.PASSO + 1, -1), t.pz(post * Battuta.PASSO + 1, -1), ahead, 26, 70, Accessorio.DOPPIETTA_APERTA, null));
			}
		}
		if (f.corno()) { // four of them in a row, a few steps at a time, from the far side towards the line
			double v = Math.round(avanza(hour) / 6) * 6;
			for (int k = 0; k < 4; k++) {
				out.add(new Posto("battitore" + k, t.px((k - 1.5) * 34, v), t.pz((k - 1.5) * 34, v), Largo.verso(t.uz(), -t.ux()), 24, 60, Accessorio.BASTONE, null));
			}
		}
		return out;
	}

	/** How far in front of the line those with the dogs have got. */
	private static double avanza(double hour) {
		return Math.max(26, Battuta.LONTANO + 26 - (hour - Battuta.INIZIO) / (Battuta.FINE - Battuta.INIZIO) * 110);
	}

	private static void gente(ServerLevel city, Terreno t, Fase f, double hour) {
		Set<Integer> players = new HashSet<>();
		for (ServerPlayer p : city.players()) {
			if (inCorso(p)) {
				players.add(Battuta.posta(p.getUUID(), giorno));
			}
		}
		for (Posto o : schiera(t, f, hour)) {
			if (o.parte.startsWith("posta") && players.contains(Integer.parseInt(o.parte.substring(5)))) {
				Custodi.lascia("battuta/" + o.parte); // that one is for who plays
				continue;
			}
			int x = (int) Math.floor(o.x), z = (int) Math.floor(o.z);
			Custodi.tiene(city, "battuta/" + o.parte, 14_000, Altri.anni(o.da, o.a), x, CityTerrain.standY(x, z), z, o.way, Abito.CACCIATORE, Accessorio.CAPPELLINO_ARANCIO, o.mano, o.gesto);
		}
		if (f.corno() && city.getGameTime() / 20 % 9 == 4) {
			double u = (city.getRandom().nextInt(4) - 1.5) * 34, v = avanza(hour), x = t.px(u, v), z = t.pz(u, v);
			city.playSound(null, x, CityTerrain.standY((int) x, (int) z) + 0.6, z, ABBAIO, SoundSource.NEUTRAL, 1.6f, 1.05f);
		}
	}

	/** The voice of the dogs that go with them: that of the dog of the sheepfold. */
	private static final SoundEvent ABBAIO = SoundEvent.createVariableRangeEvent(it.trapanimafia.core.TrapaniIds.id("abbaio"));

	/** The horn has blown three times: what there is is shared, everybody signs again. */
	private static void fine(ServerLevel city, Terreno t, long day) {
		int all = presi + Battuta.altri(day), each = t.specie().equals("cinghiale") ? Battuta.parte(all) : 0;
		Selvatici.raccoglie(t.specie(), t.x(), t.z(), 420);
		for (ServerPlayer p : city.players()) {
			if (!inCorso(p)) {
				continue;
			}
			Carte.salva(p, Carte.uscita(p).battutaFatta());
			LORO.remove(p.getUUID());
			p.sendSystemMessage(Component.translatable(T + "fine." + (all == 0 ? "niente" : t.specie()), all).withStyle(ChatFormatting.GOLD));
			if (each > 0) {
				InMano.rende(p, Carniere.pacco("cinghiale_incartato", "cinghiale", each));
			}
			UUID boss = Custodi.chi("battuta/capo");
			Resident r = boss == null ? null : ResidentsFeature.resident(boss);
			if (r != null) {
				r.relation(p.getUUID()).changeAffinity(5);
				r.relation(p.getUUID()).changeTrust(4);
				r.relation(p.getUUID()).knowsName = true;
				ResidentsFeature.markDirty();
			}
		}
		presi = 0;
	}
}
