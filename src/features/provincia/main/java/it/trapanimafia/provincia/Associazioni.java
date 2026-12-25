package it.trapanimafia.provincia;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.processioni.Processioni;
import it.trapanimafia.events.processioni.Rito;
import it.trapanimafia.events.processioni.VaraEntity;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Campetti;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The associations of the towns, for who joins them (phase 20 [PV-26]): the Pro Loco that cooks for the food feast ({@link Sagre}), the band that rehearses on Sunday morning and wants somebody
 * to beat the time, those who walk under the vara of the patron, the supporters of the team. Nobody is paid: one gets known. What they are called and when they meet is in {@link Soci}.
 */
public final class Associazioni implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.associazioni.";

	public enum Tipo {
		PROLOCO, BANDA, PORTATORI, SQUADRA;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Those a player has joined ({@code alcamo/banda}), with how many times they have been of help. */
	public static final AttachmentType<Map<String, Integer>> SOCIO = AttachmentRegistry.create(TrapaniIds.id("associazioni"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).copyOnDeath()
			.syncWith(ByteBufCodecs.fromCodecTrusted(Codec.unboundedMap(Codec.STRING, Codec.INT)), AttachmentSyncPredicate.targetOnly()));

	/** Client -> server: from the page of a town, in or out. */
	public record Iscrizione(String comune, String tipo) implements CustomPacketPayload {
		public static final Type<Iscrizione> TYPE = new Type<>(TrapaniIds.id("associazione_iscrizione"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Iscrizione> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(40), Iscrizione::comune, ByteBufCodecs.stringUtf8(16), Iscrizione::tipo, Iscrizione::new);

		@Override
		public Type<Iscrizione> type() {
			return TYPE;
		}
	}

	/** At most so many at once: one has a life. */
	public static final int QUANTE = 6;

	private Associazioni() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Iscrizione.TYPE, Iscrizione.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Iscrizione.TYPE, (c, context) -> iscrive(context.player(), c));
		DialogueOptions.register(new Associazioni());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
	}

	public static String chiave(String comune, Tipo what) {
		return comune + "/" + what.key();
	}

	private static void iscrive(ServerPlayer p, Iscrizione q) {
		Tipo what = java.util.Arrays.stream(Tipo.values()).filter(t -> t.key().equals(q.tipo())).findFirst().orElse(null);
		if (what == null || !Comuni.IDS.contains(q.comune()) || q.comune().equals("trapani")) {
			return;
		}
		Map<String, Integer> now = new HashMap<>(p.getAttachedOrElse(SOCIO, Map.of()));
		String key = chiave(q.comune(), what), name = Soci.nome(q.comune(), what);
		if (now.remove(key) != null) {
			p.sendSystemMessage(Component.translatable(KEY + "esce", name).withStyle(ChatFormatting.GRAY));
		} else if (now.size() >= QUANTE) {
			p.sendSystemMessage(Component.translatable(KEY + "troppe", QUANTE).withStyle(ChatFormatting.GRAY));
			return;
		} else {
			now.put(key, 0);
			Soci.Presidente boss = Soci.presidente(q.comune(), what);
			PhoneService.notify(p, Component.literal(boss.nome()), "comune", Component.translatable(KEY + "benvenuto." + what.key(), name));
		}
		p.setAttached(SOCIO, Map.copyOf(now));
	}

	/** Somebody has been of help to one: the town is glad of it in any case, and who is a member of it gets on. */
	public static void fatto(ServerPlayer p, String comune, Tipo what) {
		StatoProvincia s = ProvinciaServer.today(p.level().getServer());
		s.muovi(comune, Problema.SPOPOLAMENTO, 0.5);
		ProvinciaServer.save(p.level().getServer());
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		Map<String, Integer> now = new HashMap<>(p.getAttachedOrElse(SOCIO, Map.of()));
		String key = chiave(comune, what);
		Integer before = now.get(key);
		if (before == null) {
			p.sendSystemMessage(Component.translatable(KEY + "senza_tessera", Soci.nome(comune, what)).withStyle(ChatFormatting.GRAY));
			return;
		}
		now.put(key, before + 1);
		p.setAttached(SOCIO, Map.copyOf(now));
		if (Soci.grado(before + 1) > Soci.grado(before)) {
			p.sendSystemMessage(Component.translatable(KEY + "grado." + Soci.grado(before + 1), Soci.nome(comune, what)).withStyle(ChatFormatting.GOLD));
		} else {
			p.sendSystemMessage(Component.translatable(KEY + "volte", Soci.nome(comune, what), before + 1).withStyle(ChatFormatting.GREEN));
		}
	}

	// ------------------------------------------------------------------ tick by tick

	private static final double PROVE_DA = 10.4, PROVE_A = 12;
	private static final int BANDISTI = 8, BATTUTE = 14, OGNI = 40, TEMPO = 15, GIUSTE = 9;
	/** Seconds under the vara, and beside the pitch, for it to count. */
	private static final int SOTTO = 75, A_BORDO = 70;

	/** Who is beating the time for a band. */
	private static final class Prova {
		final String comune;
		final long from;
		int cue = -1, right;
		long at = Long.MIN_VALUE;
		boolean hit, down;

		Prova(String comune, long from) {
			this.comune = comune;
			this.from = from;
		}
	}

	private static final Map<UUID, Prova> PROVE = new HashMap<>();
	/** Seconds spent today: player and association; what is over for today; who has been told in the morning. */
	private static final Map<String, Integer> SECONDI = new HashMap<>();
	private static final Set<String> FATTI = new HashSet<>();
	private static final Set<UUID> AVVISATI = new HashSet<>();
	private static long giorno = Long.MIN_VALUE;

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		if (day != giorno) {
			giorno = day;
			SECONDI.clear();
			FATTI.clear();
			AVVISATI.clear();
			PROVE.clear();
		}
		for (Map.Entry<UUID, Prova> e : List.copyOf(PROVE.entrySet())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null || p.level() != city) {
				PROVE.remove(e.getKey());
			} else {
				batte(city, p, e.getValue(), now);
			}
		}
		if (now % 20 != 11) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (hour >= 8 && hour < 20 && AVVISATI.add(p.getUUID())) {
				avvisa(p, day);
			}
			vara(city, p, day);
			campo(p, day, hour);
		}
		if (now % 40 == 11) {
			prove(city, day, hour, now);
		}
	}

	private static void avvisa(ServerPlayer p, long day) {
		for (String key : p.getAttachedOrElse(SOCIO, Map.of()).keySet()) {
			String[] v = key.split("/");
			Tipo what = Tipo.valueOf(v[1].toUpperCase(java.util.Locale.ROOT));
			if (Soci.impegno(v[0], what, day)) {
				PhoneService.notify(p, Component.literal(Soci.presidente(v[0], what).nome()), "comune", Component.translatable(KEY + "oggi." + what.key(), Comuni.of(v[0]).nome()));
			}
		}
	}

	private static boolean secondi(ServerPlayer p, String key, int needed, String text) {
		String mine = p.getUUID() + "/" + key;
		if (FATTI.contains(mine)) {
			return false;
		}
		int n = SECONDI.merge(mine, 1, Integer::sum);
		if (n % 15 == 0 || n == 1) {
			p.sendOverlayMessage(Component.translatable(KEY + text, Math.min(n, needed), needed).withStyle(ChatFormatting.YELLOW));
		}
		return n >= needed && FATTI.add(mine);
	}

	/** Beside the vara while it moves: a shoulder under the pole. */
	private static void vara(ServerLevel city, ServerPlayer p, long day) {
		for (Rito r : Rito.deiPaesi()) {
			VaraEntity v = null;
			for (int k = 0; k < r.gruppi.size() && r.on(day); k++) { // the one of the six one walks beside
				VaraEntity one = Processioni.vara(r, k);
				v = one != null && (v == null || p.distanceToSqr(one) < p.distanceToSqr(v)) ? one : v;
			}
			if (v != null && v.going() && !p.isPassenger() && Math.hypot(p.getX() - v.getX(), p.getZ() - v.getZ()) < 3.6 && secondi(p, chiave(r.paese.id(), Tipo.PORTATORI), SOTTO, "sotto_la_vara")) {
				p.sendSystemMessage(Component.translatable(KEY + "portata", r.patronale() ? r.paese.patrono().nome() : Component.translatable("trapani_mafia.vara.di_erice")).withStyle(ChatFormatting.GREEN));
				fatto(p, r.paese.id(), Tipo.PORTATORI);
			}
		}
	}

	/** Along the side of the pitch while they play. */
	private static void campo(ServerPlayer p, long day, double hour) {
		int turn = hour >= Torneo.INIZIO && hour < Torneo.FINE ? Torneo.turno(day) : -1;
		for (Torneo.Gara g : turn < 0 ? List.<Torneo.Gara>of() : Torneo.turno(Torneo.stagione(day), turn)) {
			Campetti.Campo c = Partita.noto(g.casa());
			if (c != null && Math.hypot(p.getX() - c.x(), p.getZ() - c.z()) < c.half() + 14 && secondi(p, chiave(g.casa(), Tipo.SQUADRA), A_BORDO, "a_bordo_campo")) {
				p.sendSystemMessage(Component.translatable(KEY + "tifato", Torneo.squadra(g.casa())).withStyle(ChatFormatting.GREEN));
				fatto(p, g.casa(), Tipo.SQUADRA);
			}
		}
	}

	// ------------------------------------------------------------------ the rehearsal

	/** Where the band of a town rehearses: a level place of the middle; null while it is looked for, or where there is none. */
	private static double[] pedana(String comune) {
		Piazze.Largo l = Piazze.di(comune, 3);
		return l == null ? null : l.accosto();
	}

	/** On Sunday morning, where somebody is there to hear it: eight in a half circle, who plays, who beats. */
	private static void prove(ServerLevel city, long day, double hour, long now) {
		Set<String> on = new HashSet<>();
		boolean time = hour >= PROVE_DA && hour < PROVE_A;
		for (Comuni.Profilo c : time ? Comuni.all() : List.<Comuni.Profilo>of()) {
			int[] middle = Piazze.centro(c.id());
			if (c.id().equals("trapani") || !Soci.impegno(c.id(), Tipo.BANDA, day) || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - middle[0], p.getZ() - middle[1]) < 900) || CityRepository.ready(middle[0], middle[1]) == null) {
				continue;
			}
			double[] at = pedana(c.id());
			if (at == null) {
				continue;
			}
			int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
			on.add("banda/" + c.id());
			boolean playing = now / 40 % 9 < 7;
			Volontari.tiene(city, "banda/" + c.id(), x, z, BANDISTI, true, (e, k) -> {
				double a = (k + 0.5) / BANDISTI * Math.PI;
				e.setTarget(x + (int) Math.round(Math.cos(a) * 3.2), z + (int) Math.round(Math.sin(a) * 3.2), Activity.WORK, 0);
				boolean trumpet = k % 3 == 1, drum = k == 3, big = k == 4;
				CitizenAccessories.part(e, Abito.BANDISTA, Accessorio.BERRETTO_BANDA, big ? Accessorio.MAZZA : drum ? Accessorio.BACCHETTA : trumpet ? Accessorio.TROMBA : Accessorio.CLARINETTO, big ? Accessorio.GRANCASSA : drum ? Accessorio.TAMBURO : null,
						!playing ? null : big ? Gesto.GRANCASSA : drum ? Gesto.TAMBURO : trumpet ? Gesto.TROMBA : Gesto.CLARINETTO);
			});
			if (playing) {
				int beat = (int) (now / 40 % 9);
				float pitch = (float) Math.pow(2, (new int[] {12, 16, 19, 17, 16, 14, 12}[beat] - 12) / 12.0);
				city.playSound(null, at[0], CityTerrain.streetY(x, z) + 1, at[1], SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.RECORDS, 1.4f, pitch);
				city.playSound(null, at[0], CityTerrain.streetY(x, z) + 1, at[1], SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.RECORDS, 1f, 1f);
			}
		}
		Volontari.soltanto("banda/", on);
	}

	/** One beat after the other: the sign appears, and one has to bend the knees in time. */
	private static void batte(ServerLevel city, ServerPlayer p, Prova t, long now) {
		long gone = now - t.from;
		int cue = (int) (gone / OGNI);
		boolean down = p.isShiftKeyDown(), pressed = down && !t.down;
		t.down = down;
		if (gone < 0) {
			return;
		}
		if (cue != t.cue) {
			t.cue = cue;
			if (cue >= BATTUTE) {
				PROVE.remove(p.getUUID());
				FATTI.add(p.getUUID() + "/" + chiave(t.comune, Tipo.BANDA));
				boolean good = t.right >= GIUSTE;
				p.sendSystemMessage(Component.translatable(KEY + (good ? "a_tempo" : "fuori_tempo"), t.right, BATTUTE).withStyle(good ? ChatFormatting.GREEN : ChatFormatting.GOLD));
				if (good) {
					fatto(p, t.comune, Tipo.BANDA);
				}
				return;
			}
			t.at = now;
			t.hit = false;
			p.sendOverlayMessage(Component.translatable(KEY + "ora", t.right, cue).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
			city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.RECORDS, 0.8f, 1.4f);
		} else if (now == t.at + TEMPO) {
			p.sendOverlayMessage(Component.translatable(KEY + (t.hit ? "bene" : "tardi"), t.right, cue + 1).withStyle(t.hit ? ChatFormatting.GREEN : ChatFormatting.GRAY));
		}
		if (pressed && !t.hit && now < t.at + TEMPO) {
			t.hit = true;
			t.right++;
			city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.RECORDS, 1.2f, 1.1f);
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String place = npc.distanceTo(p) <= 8 ? Volontari.posto("banda/", r.id()) : null;
		if (place != null && !PROVE.containsKey(p.getUUID()) && !FATTI.contains(p.getUUID() + "/" + chiave(place.substring(6), Tipo.BANDA))) {
			out.add(new DialogueOptions.Option("banda_prova", Component.translatable(KEY + "opzione.banda"), 12));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String place = id.equals("banda_prova") ? Volontari.posto("banda/", r.id()) : null;
		if (place == null || PROVE.containsKey(p.getUUID()) || FATTI.contains(p.getUUID() + "/" + chiave(place.substring(6), Tipo.BANDA))) {
			return null;
		}
		PROVE.put(p.getUUID(), new Prova(place.substring(6), npc.level().getGameTime() + 100));
		p.sendSystemMessage(Component.translatable(KEY + "comincia", BATTUTE, GIUSTE).withStyle(ChatFormatting.YELLOW));
		String key = KEY + "dice.banda." + r.identity().index() % 2;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
