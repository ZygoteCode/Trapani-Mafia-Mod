package it.trapanimafia.ombre;

import it.trapanimafia.armi.Largo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.ombre.Prevenzione.Sosta;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The van that goes round to talk (phase 30 [DD-28, DD-30]): parked for some hours with its table, its wheel and its two people; some of the young stop at it. On the Saturday nearest to the 26th of June it stands in the square with the
 * services, a band plays, and at eight somebody reads a message. Server thread.
 */
final class Camper implements DialogueOptions.Provider {
	static final String T = PaginaPrevenzione.T;
	static final int BANDA = 6, PUBBLICO = 10, RAGAZZI = 3, RIGHE = 5;
	private static final double VEDE = 90;
	private static final Predicate<Resident> GIOVANI = r -> r.faction.isEmpty() && r.identity().age() >= 15 && r.identity().age() <= 24;
	/** The tune of the band: an old march of nobody's, in semitones over a low F, -1 for a rest. */
	private static final int[] MARCETTA = {12, -1, 12, 14, 16, -1, 16, 17, 19, -1, 16, -1, 12, -1, 7, -1, 14, -1, 14, 16, 17, -1, 14, -1, 16, -1, 12, -1, 7, -1, -1, -1, 12, -1, 12, 14, 16, -1, 19, -1, 21, -1, 19, 17, 16, -1, 14, -1, 17, 16, 14, 12, 11, -1, 14, -1, 12, -1, 7, -1, 12, -1, -1, -1};
	private static MezzoFermoEntity mezzo;
	/** Where the band plays, and until which tick. */
	private static double[] suona;
	private static long finoA;
	/** The day whose message is being read, and how many lines of it have been. */
	private static long letto = Long.MIN_VALUE;
	private static int riga;
	private static final Map<UUID, Ruota> GIRI = new HashMap<>();
	private static final Oggi GIRATO = new Oggi("ombre_ruota"), SENTITO = new Oggi("ombre_giornata");

	static void clear() {
		mezzo = null;
		suona = null;
		finoA = 0;
		letto = Long.MIN_VALUE;
		riga = 0;
		GIRI.clear();
	}

	static void register() {
		DialogueOptions.register(new Camper());
		SetUps.register(Camper::banco);
		Custodi.veduta("camper", 60, 14);
		Custodi.veduta("giornata", 64, 14);
		MezzoFermoEntity.usa = (p, which) -> {
			if (which != MezzoFermoEntity.CAMPER) {
				return false;
			}
			Pagine.mostra(p, "camper:");
			return true;
		};
		Pagine.register("camper", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long day = Ombre.giorno(p);
				return about.equals("dove") ? PaginaPrevenzione.dove(day) : PaginaPrevenzione.camper(Prevenzione.camper(day), GIRATO.getOrDefault(p.getUUID(), -1L) == day);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("ruota")) {
					gira(p);
				} else {
					Pagine.apri(p, action.equals("dove") ? "camper:dove" : "camper:");
				}
			}
		});
		Pagine.register("ruota", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Ruota r = GIRI.get(p.getUUID());
				return r == null ? null : r.finita() ? PaginaPrevenzione.fine() : PaginaPrevenzione.ruota(r, domanda(p, r));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Ruota r = GIRI.get(p.getUUID());
				if (r == null) {
					return;
				}
				if (action.equals("gira")) {
					Ruota next = r.gira();
					GIRI.put(p.getUUID(), next);
					if (next.finita()) {
						fatto(p);
					} else {
						OmbreSuoni.suona(p, OmbreSuoni.RUOTA, 0.7f);
					}
				} else if (action.length() == 1) {
					GIRI.put(p.getUUID(), r.risponde(action.charAt(0) - '0'));
				}
				Pagine.apri(p, "ruota:");
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	private static int domanda(ServerPlayer p, Ruota r) {
		return Ruota.domanda(p.getUUID().getLeastSignificantBits(), r.giorno(), r.turno());
	}

	static void gira(ServerPlayer p) {
		GIRI.put(p.getUUID(), Ruota.nuova(Ombre.giorno(p)));
		OmbreSuoni.suona(p, OmbreSuoni.RUOTA, 0.7f);
		Pagine.mostra(p, "ruota:");
	}

	/** Five times round: whoever has thought about it finds the word a little sooner, once a day. */
	private static void fatto(ServerPlayer p) {
		long day = Ombre.giorno(p);
		if (GIRATO.getOrDefault(p.getUUID(), -1L) != day) {
			GIRATO.put(p.getUUID(), day);
			Ombre.salva(p, Ombre.di(p).rifiuta());
		}
	}

	// ------------------------------------------------------------------ what stands beside it

	/** The table, the wheel, the board: ahead of the middle of the van or behind it, all on its right. */
	static List<SetUps.SetUp> banco(long day) {
		Sosta s = Prevenzione.camper(day);
		return s == null ? List.of() : banco(s);
	}

	static List<SetUps.SetUp> banco(Sosta s) {
		return List.of(pezzo(s, "tavolo_opuscoli", 3.4, -2.6), pezzo(s, "ruota_domande", 3.4, 1.6), pezzo(s, "cartello_prevenzione", 3.4, 4.6));
	}

	private static SetUps.SetUp pezzo(Sosta s, String piece, double right, double ahead) {
		double[] at = s.accanto(right, ahead);
		int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]), way = s.verso(false);
		return new SetUps.SetUp("camper/" + s.id() + (s.giornata() ? "/giornata/" : "/") + piece, x, z, s.dalle() - 0.25, s.alle() + 0.25, () -> new Pieces().add(piece, x, CityTerrain.standY(x, z), z, way).blocks()).vicino(1);
	}

	// ------------------------------------------------------------------ who is there

	private static void via() {
		if (mezzo != null) {
			mezzo.discard();
			mezzo = null;
		}
	}

	private static CittadinoEntity sta(ServerLevel city, String key, Predicate<Resident> who, double[] at, int way, Abito dress, Accessorio hand, Gesto habit) {
		int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
		return Custodi.tiene(city, key, 60_000, who, x, CityTerrain.standY(x, z), z, way, dress, null, hand, habit);
	}

	/** Every second. */
	static void gente(ServerLevel city, long day, double hour) {
		Sosta s = Prevenzione.camper(day);
		if (s == null || !s.ora(hour) || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - s.x(), p.getZ() - s.z()) < VEDE) || city.getChunkSource().getChunkNow((int) Math.floor(s.x()) >> 4, (int) Math.floor(s.z()) >> 4) == null) {
			via();
			return;
		}
		if (mezzo == null || mezzo.isRemoved()) {
			mezzo = new MezzoFermoEntity(OmbreFeature.MEZZO, city);
			mezzo.quale(MezzoFermoEntity.CAMPER);
			mezzo.snapTo(s.x(), CityTerrain.surfaceY(city, s.x(), s.z()), s.z(), s.yaw(), 0);
			mezzo.resta();
			if (!city.addFreshEntity(mezzo)) {
				mezzo = null;
				return;
			}
		}
		mezzo.resta();
		int out = s.verso(false), in = s.verso(true), beat = (int) (city.getGameTime() / 200);
		sta(city, "camper/tavolo", Custodi.ADULTI, s.accanto(2.3, -1.6), out, Abito.PASSO_ACCANTO, null, beat % 3 == 0 ? Gesto.PORGE : Gesto.CHIACCHIERA);
		sta(city, "camper/ruota", Custodi.ADULTI, s.accanto(3.4, 3.3), out, Abito.PASSO_ACCANTO, null, beat % 2 == 0 ? Gesto.CHIACCHIERA : Gesto.BRACCIA_CONSERTE);
		for (int k = 0; k < RAGAZZI; k++) {
			sta(city, "camper/ragazzo/" + k, GIOVANI, s.accanto(5.2 + 0.7 * (k % 2), 0.2 + 1.2 * k), in, null, null, (beat + k) % 4 == 0 ? Gesto.RIDE : (beat + k) % 4 == 1 ? Gesto.INDICA : Gesto.CHIACCHIERA);
		}
		if (s.giornata()) {
			giornata(city, s, day, hour);
		}
	}

	// ------------------------------------------------------------------ the Saturday of June

	/** Where the band stands: a small half ring beyond the front of the van. Where whoever listens stands: two rows before the wheel. */
	static double[] banda(Sosta s, int k) {
		double a = Math.PI * (k + 0.5) / BANDA;
		return s.accanto(5.2 - 2.6 * Math.sin(a), 9.4 - 3.0 * Math.cos(a));
	}

	static double[] pubblico(Sosta s, int k) {
		return s.accanto(8.4 + 1.5 * (k / 5), -3.6 + 1.6 * (k % 5) + 0.6 * (k / 5));
	}

	static double[] voce(Sosta s) {
		return s.accanto(4.6, -0.4);
	}

	private static void giornata(ServerLevel city, Sosta s, long day, double hour) {
		int out = s.verso(false), in = s.verso(true);
		double when = Prevenzione.messaggio(), quiet = when + 0.45;
		boolean reads = hour >= when && hour < quiet, plays = !reads && hour < s.alle() - 0.25;
		for (int k = 0; k < BANDA; k++) {
			boolean trumpet = k % 3 == 1, drum = k == 3, big = k == 5;
			CittadinoEntity e = sta(city, "giornata/banda/" + k, Custodi.ADULTI, banda(s, k), out, Abito.BANDISTA, null, null);
			if (e != null) {
				CitizenAccessories.part(e, Abito.BANDISTA, Accessorio.BERRETTO_BANDA, big ? Accessorio.MAZZA : drum ? Accessorio.BACCHETTA : trumpet ? Accessorio.TROMBA : Accessorio.CLARINETTO, big ? Accessorio.GRANCASSA : drum ? Accessorio.TAMBURO : null,
						!plays ? null : big ? Gesto.GRANCASSA : drum ? Gesto.TAMBURO : trumpet ? Gesto.TROMBA : Gesto.CLARINETTO);
			}
		}
		for (int k = 0; k < PUBBLICO; k++) {
			sta(city, "giornata/pubblico/" + k, Custodi.ADULTI, pubblico(s, k), in, null, null, hour >= quiet && hour < quiet + 0.12 ? Gesto.APPLAUDE : reads ? Gesto.BRACCIA_CONSERTE : k % 3 == 0 ? Gesto.CHIACCHIERA : null);
		}
		if (plays) {
			double[] at = banda(s, 2);
			suona = new double[] {at[0], CityTerrain.standY((int) Math.floor(at[0]), (int) Math.floor(at[1])) + 1, at[1]};
			finoA = city.getGameTime() + 30;
		}
		if (hour >= when - 0.1 && hour < quiet) {
			CittadinoEntity e = sta(city, "giornata/voce", r -> Custodi.ADULTI.test(r) && r.identity().age() >= 40, voce(s), out, null, Accessorio.OPUSCOLO, reads ? Gesto.LEGGE : null);
			if (letto != day) {
				letto = day;
				riga = 0;
			}
			if (reads && e != null && riga < RIGHE && hour >= when + riga * (quiet - when) / RIGHE) {
				Spoken.key(T + "messaggio." + riga).aloud(e, 170);
				for (ServerPlayer p : city.players()) {
					if (p.distanceTo(e) < 34) {
						p.sendSystemMessage(t("messaggio." + riga).copy().withStyle(ChatFormatting.AQUA));
						if (riga == RIGHE - 1 && SENTITO.getOrDefault(p.getUUID(), -1L) != day) {
							SENTITO.put(p.getUUID(), day);
							Ombre.salva(p, Ombre.di(p).rifiuta());
						}
					}
				}
				riga++;
			}
		}
	}

	/** Every tick: the band, a note at a time. */
	static void musica(ServerLevel city) {
		long now = city.getGameTime();
		if (suona == null || now > finoA || now % 5 != 0) {
			return;
		}
		long beat = now / 5;
		int step = (int) Math.floorMod(beat, (long) MARCETTA.length * 5 / 4); // a rest of one line out of five: one takes breath
		if (step < MARCETTA.length) {
			if (MARCETTA[step] >= 0) {
				float pitch = (float) Math.pow(2, (MARCETTA[step] - 12) / 12.0);
				city.playSound(null, suona[0], suona[1], suona[2], SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.RECORDS, 1.5f, pitch);
				if (step % 8 == 0) {
					city.playSound(null, suona[0], suona[1], suona[2], SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.RECORDS, 0.8f, pitch / 2 < 0.5f ? 0.5f : pitch / 2);
				}
			}
			if (step % 4 == 0) {
				city.playSound(null, suona[0], suona[1], suona[2], step % 8 == 0 ? SoundEvents.NOTE_BLOCK_BASEDRUM.value() : SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.RECORDS, 0.9f, 1f);
			}
		}
	}

	// ------------------------------------------------------------------ what one says there

	private static String dove(Resident r) {
		String key = Custodi.chiave(r.id());
		return key != null && (key.equals("camper/tavolo") || key.equals("camper/ruota")) ? key : "";
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!dove(r).isEmpty()) {
			out.add(new DialogueOptions.Option("camper_ruota", t("opzione.ruota"), 0));
			out.add(new DialogueOptions.Option("camper_chi", t("opzione.chi"), 1));
			out.add(new DialogueOptions.Option("camper_dove", t("opzione.dove"), 2));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("camper_") || dove(r).isEmpty()) {
			return null;
		}
		long day = Ombre.giorno(p);
		return switch (id.substring(7)) {
			case "ruota" -> {
				TrapaniScheduler.later(10, server -> gira(p));
				yield new DialogueOptions.Reply(Spoken.key(T + "dice.ruota"), true);
			}
			case "dove" -> {
				TrapaniScheduler.later(10, server -> Pagine.mostra(p, "camper:dove"));
				yield new DialogueOptions.Reply(Spoken.key(T + "dice.dove"), true);
			}
			case "chi" -> DialogueOptions.Reply.of(Spoken.key(T + "dice.chi." + Math.floorMod(day, 3L)));
			default -> null;
		};
	}
}
