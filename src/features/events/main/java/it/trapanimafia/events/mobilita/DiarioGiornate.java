package it.trapanimafia.events.mobilita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.vehicles.ProfiloTraffico;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.route.StreetGraph;
import it.trapanimafia.world.signals.Linee;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The day of somebody one knows, in the diary of the phone (phase 19 [UL-45], GiornataCittadino): one asks a friend how the day goes, they tell it, and from
 * then on the diary keeps their page: the strip of the day from midnight to midnight, the ways between by their means, the minutes in a queue, the stops of
 * the bus. The day is today's, with the feasts, the strikes and the errands the town already gives them; it is worked out again when the diary is opened.
 * Only who is on good terms tells it.
 */
public final class DiarioGiornate implements DialogueOptions.Provider {
	/** From how good terms somebody tells their day. */
	static final int FRIENDLY = 10, STEP = 10;
	/** Whose day a player's diary keeps. */
	static final AttachmentType<UUID> DI = AttachmentRegistry.create(TrapaniIds.id("giornata_di"), b -> b.persistent(UUIDUtil.CODEC).copyOnDeath());
	private static final Map<String, List<GiornataCittadino.Pezzo>> KEPT = new HashMap<>();

	/** Client -> server: the diary is open, tell me the page again. */
	public record Chiedi() implements CustomPacketPayload {
		public static final Type<Chiedi> TYPE = new Type<>(TrapaniIds.id("giornata_chiedi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Chiedi> CODEC = StreamCodec.of((buf, c) -> {
		}, buf -> new Chiedi());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Server -> client: the page: who (empty when nobody), the age, the key of the job, the pieces of the day. */
	public record Pagina(String name, int age, String job, List<GiornataCittadino.Pezzo> day) implements CustomPacketPayload {
		public static final Pagina NONE = new Pagina("", 0, "", List.of());
		public static final Type<Pagina> TYPE = new Type<>(TrapaniIds.id("giornata_pagina"));
		private static final GiornataCittadino.Mezzo[] MEANS = GiornataCittadino.Mezzo.values();
		public static final StreamCodec<RegistryFriendlyByteBuf, Pagina> CODEC = StreamCodec.of((buf, p) -> {
			buf.writeUtf(p.name, 96);
			buf.writeVarInt(p.age);
			buf.writeUtf(p.job, 64);
			buf.writeVarInt(p.day.size());
			for (GiornataCittadino.Pezzo z : p.day) {
				buf.writeVarInt(z.from());
				buf.writeVarInt(z.to());
				buf.writeUtf(z.what(), 32);
				buf.writeVarInt(z.mezzo() == null ? 0 : z.mezzo().ordinal() + 1);
				buf.writeVarInt(z.metres());
				buf.writeVarInt(z.queue());
				buf.writeUtf(z.line(), 16);
				buf.writeUtf(z.up(), 96);
				buf.writeUtf(z.down(), 96);
				buf.writeVarInt(z.stops());
			}
		}, buf -> {
			String name = buf.readUtf(96);
			int age = buf.readVarInt();
			String job = buf.readUtf(64);
			int n = Math.min(128, buf.readVarInt());
			List<GiornataCittadino.Pezzo> day = new ArrayList<>(n);
			for (int k = 0; k < n; k++) {
				int from = buf.readVarInt(), to = buf.readVarInt();
				String what = buf.readUtf(32);
				int m = Math.clamp(buf.readVarInt(), 0, MEANS.length);
				day.add(new GiornataCittadino.Pezzo(from, to, what, m == 0 ? null : MEANS[m - 1], buf.readVarInt(), buf.readVarInt(), buf.readUtf(16), buf.readUtf(96), buf.readUtf(96), buf.readVarInt()));
			}
			return new Pagina(name, age, job, List.copyOf(day));
		});

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private DiarioGiornate() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Chiedi.TYPE, Chiedi.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Pagina.TYPE, Pagina.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Chiedi.TYPE, (c, context) -> send(context.player()));
		DialogueOptions.register(new DiarioGiornate());
	}

	/** The day of a resident as the town has it for them today; kept until tomorrow. */
	static List<GiornataCittadino.Pezzo> day(Resident r, Census census, long clock) {
		long day = CityCalendar.day(clock);
		String key = r.id() + "@" + day;
		List<GiornataCittadino.Pezzo> known = KEPT.get(key);
		if (known != null) {
			return known;
		}
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return List.of();
		}
		long midnight = day * 24_000L - 6_000L;
		PlaceBook places = PlaceBook.get();
		List<GiornataCittadino.Momento> moments = GiornataCittadino.moments(minute -> {
			long at = midnight + Math.round(minute * 1000 / 60.0);
			Programme.Duty duty = Programme.of(r, at);
			Activity a = duty != null ? duty.activity() : RoutinePlanner.activity(r, at);
			int[] t = duty != null ? new int[] {duty.x(), duty.z()} : RoutinePlanner.target(r, a, places, census);
			return new GiornataCittadino.Momento(minute, a.name(), t[0], t[1]);
		}, STEP);
		List<GiornataCittadino.Pezzo> out = GiornataCittadino.build(moments, r.identity().age(), r.id().getLeastSignificantBits() & Long.MAX_VALUE, day, Linee.all(), (ax, az, bx, bz) -> {
			StreetGraph.Path p = StreetGraph.of(city.data(), city.index()).walk(ax, az, bx, bz);
			return p == null ? Math.hypot(ax - bx, az - bz) * 1.3 : p.metres();
		}, h -> ProfiloTraffico.factor(day, h, "", false));
		if (KEPT.size() > 64) {
			KEPT.clear();
		}
		KEPT.put(key, out);
		return out;
	}

	private static void send(ServerPlayer p) {
		if (!ServerPlayNetworking.canSend(p, Pagina.TYPE)) {
			return;
		}
		Census census = ResidentsFeature.census();
		UUID who = p.getAttached(DI);
		Resident r = census == null || who == null ? null : census.get(who);
		ServerPlayNetworking.send(p, r == null || !r.alive ? Pagina.NONE : new Pagina(r.fullName(), r.identity().age(), "trapani_mafia.profession." + r.profession().name().toLowerCase(java.util.Locale.ROOT),
				day(r, census, p.level().getOverworldClockTime())));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.relation(p.getUUID()).affinity >= FRIENDLY && r.identity().age() >= 12) {
			out.add(new DialogueOptions.Option("giornata", Component.translatable("trapani_mafia.giornata.opzione"), 44));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("giornata")) {
			return null;
		}
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		p.setAttached(DI, r.id());
		List<GiornataCittadino.Pezzo> day = day(r, census, p.level().getOverworldClockTime());
		send(p);
		GiornataCittadino.Pezzo first = day.stream().filter(z -> z.mezzo() != null).findFirst().orElse(null);
		if (first == null) {
			return DialogueOptions.Reply.of(say("trapani_mafia.giornata.dice.casa", null, null, null, null));
		}
		GiornataCittadino.Conto c = GiornataCittadino.count(day);
		String means = "trapani_mafia.giornata.mezzo." + first.mezzo().name().toLowerCase(java.util.Locale.ROOT);
		return DialogueOptions.Reply.of(say("trapani_mafia.giornata.dice." + (c.queue() >= 10 ? "coda" : "strada"), hhmm(first.from()), means, c.travel(), c.queue()));
	}

	/** A line in the three languages, the means of the first way with its name in each. */
	private static Spoken say(String key, String when, String means, Integer minutes, Integer queue) {
		String[] out = new String[3];
		String[] codes = {ModLang.SICILIAN, ModLang.ITALIAN, ModLang.ENGLISH};
		for (int k = 0; k < 3; k++) {
			out[k] = when == null ? ModLang.text(codes[k], key) : ModLang.text(codes[k], key, when, ModLang.text(codes[k], means), minutes, queue);
		}
		return new Spoken(out[0], out[1], out[2], "comune");
	}

	public static String hhmm(int minute) {
		return String.format(java.util.Locale.ROOT, "%d:%02d", minute / 60 % 24, minute % 60);
	}
}
