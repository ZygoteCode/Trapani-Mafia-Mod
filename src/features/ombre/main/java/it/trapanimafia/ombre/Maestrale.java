package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.ombre.Comunita.Momento;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.city.TerreniNostri;
import it.trapanimafia.world.city.TerreniNostri.Uso;
import it.trapanimafia.world.gen.monument.CasaMaestrale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Casa Maestrale as those who live there know it (phase 30 [DD-21]): four guests and two who run it, each where the hour wants them; the bell of the meals; for whoever plays and has said yes, a morning's work, the chairs under the carob, the
 * long table, and one evening a mug with a name on it. Server thread.
 */
final class Maestrale implements DialogueOptions.Provider {
	static final String NOME = "Casa Maestrale";
	private static final String T = PaginaMaestrale.T;
	/** How far one is still at the house; how long one's piece of work takes, in ticks; how near one has to be. */
	private static final double CASA = 60, LAVORA = 5.5, TAVOLO = 7;
	private static final int DURA = 900, SIEDE = 500;
	/** The three things one may do in the morning: where, as {u, v}. */
	static final int[][] LAVORI = {{16, 44}, {-8, 27}, {-19, 26}};
	private static final double[] CAMPANA = {7, 13, 19.5};

	/** What one is at: which of the three, for how long. */
	private static final class Opera {
		int quale, ticks;
		boolean detto;

		Opera(int which) {
			quale = which;
		}
	}

	private static final Map<UUID, Opera> OPERE = new HashMap<>();
	private static final Map<UUID, Integer> A_TAVOLA = new HashMap<>();
	/** The last page of something that has been done: what, which; what one has said in the ring. */
	private static final Map<UUID, String> SCENA = new HashMap<>();
	private static final Oggi SUONATA = new Oggi("ombre_campana");

	private Maestrale() {
	}

	static void clear() {
		OPERE.clear();
		A_TAVOLA.clear();
		SCENA.clear();
	}

	static Telaio telaio() {
		return TerreniNostri.di(Uso.COMUNITA).telaio();
	}

	private static double suolo() {
		Telaio t = telaio();
		return CityTerrain.standY(t.x(0, 6), t.z(0, 6));
	}

	private static boolean li(ServerPlayer p) {
		Telaio t = telaio();
		return Math.hypot(p.getX() - t.x(0, 32), p.getZ() - t.z(0, 32)) < CASA;
	}

	private static boolean accanto(ServerPlayer p, int u, int v, double near) {
		Telaio t = telaio();
		return Math.hypot(p.getX() - t.px(u, v), p.getZ() - t.pz(u, v)) < near;
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	private static void sms(ServerPlayer p, String key, Object... args) {
		PhoneService.notify(p, Component.literal(NOME), "percorso", t(key, args));
	}

	static void register() {
		DialogueOptions.register(new Maestrale());
		Custodi.veduta("maestrale", 76, 14);
		Usi.on((p, city, pos, state) -> {
			if (!li(p)) {
				return false;
			}
			Pagine.mostra(p, "maestrale:");
			return true;
		}, "lavagna_turni");
		Usi.on((p, city, pos, state) -> {
			city.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.7f, 1.5f);
			p.sendOverlayMessage(t("campana").copy().withStyle(ChatFormatting.GOLD));
			return true;
		}, "campana_casa");
		Pagine.register("maestrale", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Comunita c = Taccuino.comunita(p);
				Opera o = OPERE.get(p.getUUID());
				String s = SCENA.get(p.getUUID());
				return switch (about) {
					case "scelta" -> c.dentro() ? null : PaginaMaestrale.scelta();
					case "via" -> c.dentro() ? PaginaMaestrale.via() : null;
					case "scena" -> s == null ? null : PaginaMaestrale.scena(s);
					case "cerchio" -> Momento.ora(Taccuino.ora(p)) == Momento.CERCHIO ? PaginaMaestrale.cerchio(giro(p), -1) : null;
					default -> PaginaMaestrale.oggi(c, Taccuino.ora(p), o == null ? -1 : o.quale);
				};
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Maestrale.tasto(p, action);
			}
		});
	}

	/** Which of the things that may happen: another one every day, not the same for two. */
	private static int giro(ServerPlayer p) {
		return (int) Math.floorMod(Ombre.giorno(p) + p.getUUID().hashCode(), 420L);
	}

	private static void tasto(ServerPlayer p, String action) {
		Comunita c = Taccuino.comunita(p);
		long day = Ombre.giorno(p);
		switch (action) {
			case "portami" -> Pagine.portami(p, Component.literal(NOME), telaio().gateX(), telaio().gateZ());
			case "resto" -> Pagine.apri(p, "maestrale:");
			case "via" -> Pagine.apri(p, "maestrale:via");
			case "vado" -> {
				if (c.dentro()) {
					Taccuino.salva(p, c.vaVia(day));
					OPERE.remove(p.getUUID());
					sms(p, "sms.ciao");
					Pagine.chiudi(p);
				}
			}
			default -> {
				if (action.startsWith("resta/")) {
					int k = action.charAt(action.length() - 1) - '0';
					if (!c.dentro() && k >= 0 && k < Comunita.DURATE.length && puoEntrare(p)) {
						Taccuino.salva(p, c.entra(Comunita.DURATE[k], day));
						Taccuino.salva(p, Taccuino.pensieri(p).dettaLaVerita());
						sms(p, "sms.benvenuto");
						SCENA.put(p.getUUID(), "arrivo");
						Pagine.apri(p, "maestrale:scena");
					}
				} else if (action.startsWith("fa/") && c.dentro() && !c.fatto(Momento.LAVORO) && Momento.ora(Taccuino.ora(p)) == Momento.LAVORO) {
					int k = Math.clamp(action.charAt(action.length() - 1) - '0', 0, LAVORI.length - 1);
					OPERE.put(p.getUUID(), new Opera(k));
					Pagine.portami(p, t("lavoro." + k), telaio().x(LAVORI[k][0], LAVORI[k][1]), telaio().z(LAVORI[k][0], LAVORI[k][1]));
					Pagine.chiudi(p);
				} else if (action.startsWith("dice/")) {
					int k = Math.clamp(action.charAt(action.length() - 1) - '0', 0, Gruppo.TACE);
					if (Momento.ora(Taccuino.ora(p)) == Momento.CERCHIO && li(p)) {
						SCENA.put(p.getUUID(), "eco/" + k + "/" + giro(p));
						fatto(p, Momento.CERCHIO);
						Pagine.apri(p, "maestrale:scena");
					}
				}
			}
		}
	}

	/** One goes there with the service: when they have got to know one a little, or after somebody has had to be helped in a hospital. */
	static boolean puoEntrare(ServerPlayer p) {
		return !Taccuino.comunita(p).dentro() && Taccuino.programma(p).incontri() >= 3 && !TrapaniConfig.get().gameplay.schoolMode;
	}

	/** One has been there for one of the three things of the day. */
	private static void fatto(ServerPlayer p, Momento m) {
		Comunita c = Taccuino.comunita(p), next = c.presente(m, Ombre.giorno(p));
		if (next.equals(c)) {
			return;
		}
		Taccuino.salva(p, next);
		Ombre.salva(p, Ombre.di(p).aiuta(8, 2).forze(5));
	}

	// ------------------------------------------------------------------ by the clock

	/** Every second, for each player. */
	static void tick(ServerPlayer p, ServerLevel city) {
		Comunita c = Taccuino.comunita(p);
		if (!c.dentro()) {
			OPERE.remove(p.getUUID());
			return;
		}
		long day = Ombre.giorno(p);
		Comunita next = c.passa(day);
		if (next != c) {
			Taccuino.salva(p, next);
			A_TAVOLA.remove(p.getUUID());
			OPERE.remove(p.getUUID());
			if (!next.dentro()) {
				sms(p, "sms.sedia");
				return;
			}
			if (next.saltati() > 0) {
				sms(p, "sms.manchi");
			}
			c = next;
		}
		Momento now = Momento.ora(Taccuino.ora(p));
		if (now == Momento.LAVORO) {
			lavora(p, city, c);
		} else if (now == Momento.TAVOLA && !c.fatto(Momento.TAVOLA) && accanto(p, CasaMaestrale.TAVOLA[0], CasaMaestrale.TAVOLA[1], TAVOLO)) {
			int ticks = A_TAVOLA.merge(p.getUUID(), 20, Integer::sum);
			if (ticks >= SIEDE) {
				A_TAVOLA.remove(p.getUUID());
				boolean last = c.ultima();
				fatto(p, Momento.TAVOLA);
				SCENA.put(p.getUUID(), last ? "fine" : "tavola/" + giro(p) % PaginaMaestrale.TAVOLE);
				if (last) {
					fine(p, city, day);
				}
				Pagine.mostra(p, "maestrale:scena");
			} else if (ticks == 20) {
				p.sendOverlayMessage(t("si_mangia").copy().withStyle(ChatFormatting.GOLD));
			}
		}
	}

	private static void lavora(ServerPlayer p, ServerLevel city, Comunita c) {
		Opera o = OPERE.get(p.getUUID());
		if (o == null || c.fatto(Momento.LAVORO) || !accanto(p, LAVORI[o.quale][0], LAVORI[o.quale][1], LAVORA + (o.quale == 0 ? 3 : 0))) {
			return;
		}
		o.ticks += 20;
		p.sendOverlayMessage(t("lavoro." + o.quale).copy().append(Component.literal(" " + Math.min(100, o.ticks * 100 / DURA) + "%")).withStyle(ChatFormatting.GREEN));
		if (o.ticks % 160 == 0) {
			city.playSound(null, p.blockPosition(), o.quale == 0 ? SoundEvents.HOE_TILL.value() : o.quale == 1 ? SoundEvents.BREWING_STAND_BREW : SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.PLAYERS, 0.4f, 1);
		}
		if (!o.detto && o.ticks >= DURA / 2) {
			o.detto = true;
			dice(p, "accanto." + o.quale + "." + giro(p) % 2);
		}
		if (o.ticks >= DURA) {
			OPERE.remove(p.getUUID());
			SCENA.put(p.getUUID(), "lavoro/" + o.quale + "/" + giro(p) % PaginaMaestrale.OPERE);
			fatto(p, Momento.LAVORO);
			Pagine.mostra(p, "maestrale:scena");
		}
	}

	/** Whoever of the house is nearest says something. */
	private static void dice(ServerPlayer p, String key) {
		CittadinoEntity near = null;
		for (int k = 0; k < 4; k++) {
			UUID who = Custodi.chi("maestrale/ospite/" + k);
			CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
			near = e != null && (near == null || e.distanceTo(p) < near.distanceTo(p)) ? e : near;
		}
		if (near != null && near.distanceTo(p) < 16) {
			Spoken.key(T + key).aloud(near, 110);
			near.face(p, 110);
		}
	}

	/** The last evening: the ninth hook of the shelf has its mug. */
	private static void fine(ServerPlayer p, ServerLevel city, long day) {
		Taccuino.salva(p, Taccuino.comunita(p).conclude(day));
		Ombre.salva(p, Ombre.di(p).aiuta(30, 10).forze(30));
		sms(p, "sms.tazza");
		Reinserimento.offre(p, day);
		Telaio t = telaio();
		int y = (int) suolo() + 1;
		Block full = BuiltInRegistries.BLOCK.getValue(TrapaniIds.id("scaffale_tazze_pieno"));
		for (int u = -4; u <= -2; u++) {
			for (int v = 21; v <= 24; v++) {
				BlockPos at = new BlockPos(t.x(u, v), y, t.z(u, v));
				BlockState old = city.getBlockState(at);
				if (BuiltInRegistries.BLOCK.getKey(old.getBlock()).equals(TrapaniIds.id("scaffale_tazze"))) {
					city.setBlock(at, copia(old, full.defaultBlockState()), 18);
				}
			}
		}
	}

	/** Another piece in the same place, the same way round. */
	private static BlockState copia(BlockState old, BlockState as) {
		BlockState out = as;
		for (var prop : old.getProperties()) {
			out = uguale(old, out, prop);
		}
		return out;
	}

	private static <V extends Comparable<V>> BlockState uguale(BlockState old, BlockState as, net.minecraft.world.level.block.state.properties.Property<V> prop) {
		return as.hasProperty(prop) ? as.setValue(prop, old.getValue(prop)) : as;
	}

	// ------------------------------------------------------------------ those of the house

	/** Where one of them is at an hour: u, v, which way; what they do. Guests are 0 to 3, whoever runs it 4 and 5. Pure. */
	record Posto(int u, int v, int turno, Gesto gesto, Accessorio mano) {
	}

	static Posto dove(int who, double hour) {
		if (hour < 6.8 || hour >= 22.8) {
			return null;
		}
		if (hour < 8.9 || hour >= 21.5) { // coffee, or cards
			boolean late = hour >= 21.5;
			return switch (who) {
				case 0 -> new Posto(-8, 23, 0, late ? Gesto.TIENE_CARTE : null, null);
				case 1 -> new Posto(-7, 23, 0, late ? Gesto.GIOCA_CARTA : Gesto.CHIACCHIERA, null);
				case 2 -> new Posto(-7, 25, 2, late ? Gesto.TIENE_CARTE : null, null);
				case 3 -> new Posto(-6, 25, 2, null, null);
				case 4 -> new Posto(-10, 24, 3, Gesto.ASCIUGA, null);
				default -> new Posto(-1, 26, 2, Gesto.SCRIVE, null);
			};
		}
		if (hour >= 12.8 && hour < 14.2 || hour >= 19.4) { // the long table
			return switch (who) {
				case 0 -> new Posto(-7, 34, 0, Gesto.CHIACCHIERA, null);
				case 1 -> new Posto(-5, 34, 0, null, null);
				case 2 -> new Posto(-7, 36, 2, null, null);
				case 3 -> new Posto(-5, 36, 2, Gesto.RIDE, null);
				case 4 -> new Posto(-9, 35, 1, Gesto.SERVE, null);
				default -> new Posto(-2, 35, 3, null, null);
			};
		}
		if (hour >= 14.9 && hour < 17.1) { // the chairs under the carob
			if (who == 4) {
				return new Posto(-10, 28, 3, Gesto.ASCIUGA, null);
			}
			int k = who == 5 ? 0 : 2 * who + (who == 0 ? 7 : 0);
			int[] s = CasaMaestrale.SEDIE[k % CasaMaestrale.SEDIE.length];
			return new Posto(CasaMaestrale.CERCHIO[0] + s[0], CasaMaestrale.CERCHIO[1] + s[1], s[2], who == 5 ? Gesto.CHIACCHIERA : who % 2 == 0 ? Gesto.GINOCCHIA : Gesto.BRACCIA_CONSERTE, null);
		}
		if (hour < 12.8) { // the morning
			return switch (who) {
				case 0 -> new Posto(16, 42, 0, Gesto.SPALA, Accessorio.ZAPPA);
				case 1 -> new Posto(-10, 22, 3, Gesto.ASCIUGA, null);
				case 2 -> new Posto(-20, 27, 0, Gesto.RAMMENDA, null);
				case 3 -> new Posto(-17, 27, 0, Gesto.RAMMENDA, null);
				case 4 -> new Posto(12, 41, 2, Gesto.INDICA, null);
				default -> new Posto(-22, 25, 1, Gesto.MANI_DIETRO, null);
			};
		}
		return switch (who) { // the afternoon that is left
			case 0 -> new Posto(-5, 30, 2, null, Accessorio.CHITARRA);
			case 1 -> new Posto(-6, 19, 2, Gesto.LEGGE, null);
			case 2 -> new Posto(-12, 11, 1, Gesto.MANI_DIETRO, null);
			case 3 -> new Posto(10, 17, 3, null, null);
			case 4 -> new Posto(-10, 24, 3, Gesto.ASCIUGA, null);
			default -> new Posto(-1, 26, 2, Gesto.SCRIVE, null);
		};
	}

	/** Every second: they are where the hour wants them, while somebody is near; the bell. */
	static void gente(ServerLevel city, long day, double hour) {
		Telaio t = telaio();
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - t.x(0, 30), p.getZ() - t.z(0, 30)) < 110)) {
			return;
		}
		double y = suolo();
		for (int k = 0; k < 6; k++) {
			Posto at = dove(k, hour);
			if (at == null) {
				continue;
			}
			boolean guest = k < 4;
			Custodi.tiene(city, guest ? "maestrale/ospite/" + k : "maestrale/casa/" + (k - 4), 14_000, r -> Custodi.ADULTI.test(r) && (guest ? Cammino.di(r, day) == Cammino.Punto.IN_CURA : r.identity().age() >= 34 && r.identity().age() <= 62 && Cammino.di(r, day) == null),
					t.x(at.u, at.v), y, t.z(at.u, at.v), t.way(at.turno), null, null, at.mano, at.gesto);
		}
		for (double strikes : CAMPANA) {
			String key = "campana/" + strikes;
			if (hour >= strikes && hour < strikes + 0.12 && SUONATA.getOrDefault(key, -1L) != day) {
				SUONATA.put(key, day);
				BlockPos bell = new BlockPos(t.x(CasaMaestrale.CAMPANA[0], CasaMaestrale.CAMPANA[1]), (int) y + 1, t.z(CasaMaestrale.CAMPANA[0], CasaMaestrale.CAMPANA[1]));
				for (int n = 0; n < 5; n++) {
					TrapaniScheduler.later(1 + 14 * n, server -> city.playSound(null, bell, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.6f, 1.5f));
				}
			}
		}
	}

	private static String ruolo(Resident r) {
		String key = Custodi.chiave(r.id());
		return key == null || !key.startsWith("maestrale/") ? "" : key;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String at = ruolo(r);
		if (at.isEmpty()) {
			String desk = String.valueOf(Custodi.chiave(r.id()));
			if (desk.startsWith("serd/ascolto/") && puoEntrare(p)) {
				out.add(new DialogueOptions.Option("ombre_maestrale", t("opzione.chiede"), 1));
			}
			return;
		}
		Comunita c = Taccuino.comunita(p);
		if (c.dentro() && Momento.ora(Taccuino.ora(p)) == Momento.CERCHIO && !c.fatto(Momento.CERCHIO)) {
			out.add(new DialogueOptions.Option("ombre_carrubo", t("opzione.cerchio"), 0));
		}
		if (at.startsWith("maestrale/casa/")) {
			out.add(new DialogueOptions.Option("ombre_oggi", t(c.dentro() ? "opzione.oggi" : "opzione.dove"), 1));
		} else {
			out.add(new DialogueOptions.Option("ombre_ospite", t("opzione.ospite"), 2));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		switch (id) {
			case "ombre_maestrale" -> {
				if (!puoEntrare(p)) {
					return null;
				}
				TrapaniScheduler.later(10, server -> Pagine.mostra(p, "maestrale:scelta"));
				return new DialogueOptions.Reply(Spoken.key(T + "dice.scelta"), true);
			}
			case "ombre_carrubo" -> {
				TrapaniScheduler.later(10, server -> Pagine.mostra(p, "maestrale:cerchio"));
				return new DialogueOptions.Reply(Spoken.key(T + "dice.cerchio"), true);
			}
			case "ombre_oggi" -> {
				if (ruolo(r).isEmpty()) {
					return null;
				}
				if (!Taccuino.comunita(p).dentro()) {
					return DialogueOptions.Reply.of(Spoken.key(T + "dice.dove." + Math.floorMod(Ombre.giorno(p), 2L)));
				}
				TrapaniScheduler.later(10, server -> Pagine.mostra(p, "maestrale:"));
				return new DialogueOptions.Reply(Spoken.key(T + "dice.oggi"), true);
			}
			case "ombre_ospite" -> {
				return ruolo(r).isEmpty() ? null : DialogueOptions.Reply.of(Spoken.key(T + "dice.ospite." + Math.floorMod(Ombre.giorno(p) + ruolo(r).hashCode(), 6L)));
			}
			default -> {
				return null;
			}
		}
	}
}
