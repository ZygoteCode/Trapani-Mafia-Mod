package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.Conversation;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.vehicles.ProfiloTraffico;
import it.trapanimafia.vehicles.TrafficDirector;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.signals.Linee;
import it.trapanimafia.world.signals.Righe;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;
import java.util.Set;

/**
 * The traffic plan of the town (phase 19 [UL-46], PianoTraffico): in the app one puts the measures together and sees what the model says of them; who has the
 * esteem of the town, and not the organisations behind, brings the package to the council, once a cycle; the day after at six the twenty-four vote. A plan
 * approved is in force from then on, for everybody: the evening ZTL, the price of the blue stripes, the free pollicino, the cars one meets in each quarter,
 * the speed in the narrow streets, the takings of the shops, a line in the budget of the Comune, the red lane for the bicycles on Via Fardella painted in
 * the night after the vote (PistaFardella), and what the people say of it. Until the elections of the
 * town (phase 24) the council is made of nobody in particular.
 */
public final class PianoComune {
	static final double VOTE_AT = 18;

	/** The hour of the night after the vote when the cycle lane is painted. */
	static final double PAINTED_AT = 2;

	/**
	 * The plan in force and since when; the one before the council, who brought it, with how much esteem, the day of the vote; the cycle of the last proposal;
	 * whether the avenue ever had its cycle lane, so that the streets that never did are not looked at.
	 */
	record Data(int active, long since, int proposed, String by, int esteem, long voteDay, long cycle, boolean lane) {
		static final Data NONE = new Data(0, 0, 0, "", 0, Long.MIN_VALUE, Long.MIN_VALUE, false);
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.optionalFieldOf("active", 0).forGetter(Data::active), Codec.LONG.optionalFieldOf("since", 0L).forGetter(Data::since),
				Codec.INT.optionalFieldOf("proposed", 0).forGetter(Data::proposed), Codec.STRING.optionalFieldOf("by", "").forGetter(Data::by),
				Codec.INT.optionalFieldOf("esteem", 0).forGetter(Data::esteem), Codec.LONG.optionalFieldOf("vote_day", Long.MIN_VALUE).forGetter(Data::voteDay),
				Codec.LONG.optionalFieldOf("cycle", Long.MIN_VALUE).forGetter(Data::cycle), Codec.BOOL.optionalFieldOf("lane", false).forGetter(Data::lane)
		).apply(i, Data::new));
	}

	/** Server -> client: the plan in force, the one before the council, in how many days it is voted, and why one may not bring another ("" when one may). */
	public record Stato(int active, int proposed, int days, String why) implements CustomPacketPayload {
		public static final Type<Stato> TYPE = new Type<>(TrapaniIds.id("piano_stato"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Stato> CODEC = StreamCodec.of((buf, s) -> {
			buf.writeVarInt(s.active);
			buf.writeVarInt(s.proposed);
			buf.writeVarInt(s.days);
			buf.writeUtf(s.why, 32);
		}, buf -> new Stato(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(32)));

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Who sits in the council, since there are elections (phase 24): how those who are with the mayor and those who are not vote on a plan that so many would want, and who the mayor is. */
	@FunctionalInterface
	public interface Consiglio {
		Voto vota(MinecraftServer server, int plan, int wanted, String by);
	}

	/** A vote: how many said yes, among how many, on the side of the mayor and on the other. */
	public record Voto(int si, int con, int siCon, int contro, int siContro, String sindaco) {
	}

	/** Null while nobody has been elected, or knows of it. */
	public static volatile Consiglio consiglio;

	private static volatile int current;
	private static volatile Set<PianoTraffico.Misura> measures = Set.of();

	private PianoComune() {
	}

	/** The plan in force, as a number; 0 for none. */
	static int current() {
		return current;
	}

	static boolean has(PianoTraffico.Misura m) {
		return measures.contains(m);
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Stato.TYPE, Stato.CODEC);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> apply(data(server).active()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			apply(0);
			Righe.cycle = false;
			PistaFardella.forget();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 57) {
				vote(server);
			}
			if (server.getTickCount() % 20 == 13) {
				lane(server);
			}
		});
		Conversation.talking((r, topics) -> {
			for (PianoTraffico.Misura m : measures) {
				topics.put("piano_" + m.name().toLowerCase(Locale.ROOT), 2);
			}
		});
	}

	private static Data data(MinecraftServer server) {
		return server.overworld().getAttachedOrElse(CivicFeature.PIANO, Data.NONE);
	}

	/** Puts a plan in force: the parts of the town that follow it read it from here. */
	private static void apply(int bits) {
		Set<PianoTraffico.Misura> plan = PianoTraffico.decode(bits);
		current = PianoTraffico.code(plan);
		measures = Set.copyOf(plan);
		boolean none = plan.isEmpty();
		ProfiloTraffico.plan = none ? quarter -> 1 : quarter -> PianoTraffico.traffic(plan, quarter);
		ProfiloTraffico.bells = plan.contains(PianoTraffico.Misura.SCUOLE) ? 0.55 : 1;
		it.trapanimafia.world.signals.Sensi.nuovi = plan.contains(PianoTraffico.Misura.SENSI_UNICI) ? Velocita.dati().sensi() : java.util.List.of();
		TrafficDirector.streets = plan.contains(PianoTraffico.Misura.ZONA_30) ? 0.6f : 0.75f;
		Linee.free = plan.contains(PianoTraffico.Misura.NAVETTA) ? (line, day) -> line.small : (line, day) -> false;
		RealEstateService.plan = none ? (x, z) -> 1 : (x, z) -> PianoTraffico.shops(plan, Quartiere.at(x, z).name());
	}

	/** Whether the cycle lane is on the avenue: from two in the night after the vote that wanted it. Pure. */
	static boolean painted(Set<PianoTraffico.Misura> plan, long since, long day, double hour) {
		return plan.contains(PianoTraffico.Misura.CICLABILE) && (day > since + 1 || day == since + 1 && hour >= PAINTED_AT);
	}

	/** The cycle lane of the avenue: the crew paints it in the night after the vote, and takes it away in the same way when another plan does without it. */
	private static void lane(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		Data d = data(server);
		long clock = city.getOverworldClockTime();
		boolean on = painted(measures, d.since(), CityCalendar.day(clock), CityCalendar.hour(clock));
		if (on && !d.lane()) {
			server.overworld().setAttached(CivicFeature.PIANO, new Data(d.active(), d.since(), d.proposed(), d.by(), d.esteem(), d.voteDay(), d.cycle(), true));
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				PhoneService.notify(p, Component.translatable("trapani_mafia.phone.app.viabilita"), "comune", Component.translatable("trapani_mafia.piano.pista_dipinta"));
			}
		}
		Righe.cycle = on;
		if (on || d.lane()) {
			PistaFardella.tick(city);
		}
	}

	/** Why somebody may not bring a plan to the council now; "" when they may. */
	static String why(ServerPlayer p, Data d, long day) {
		Profile profile = FactionsFeature.profile(p);
		if (Comune.data(p.level().getServer()).dissolved(day)) {
			return "commissario";
		}
		if (!profile.faction().isEmpty()) {
			return "famiglia";
		}
		if (d.proposed() != 0) {
			return "voto";
		}
		if (d.cycle() == Math.floorDiv(day, (long) CityCalendar.CYCLE)) {
			return "ciclo";
		}
		return profile.rep(Profile.CITY) < PianoTraffico.HEARD ? "stima" : "";
	}

	static void request(ServerPlayer p, String action, int bits) {
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Data d = data(server);
		if (action.equals("piano_proponi")) {
			int plan = PianoTraffico.code(PianoTraffico.decode(bits));
			if (plan != 0 && plan != d.active() && why(p, d, day).isEmpty()) {
				d = new Data(d.active(), d.since(), plan, p.getName().getString(), FactionsFeature.profile(p).rep(Profile.CITY), day + 1, Math.floorDiv(day, (long) CityCalendar.CYCLE), d.lane());
				server.overworld().setAttached(CivicFeature.PIANO, d);
				PhoneService.notify(p, Component.translatable("trapani_mafia.piano.consiglio"), "comune", Component.translatable("trapani_mafia.piano.depositato", list(plan)));
			}
		}
		if (ServerPlayNetworking.canSend(p, Stato.TYPE)) {
			ServerPlayNetworking.send(p, new Stato(d.active(), d.proposed(), (int) Math.max(0, d.voteDay() - day), why(p, d, day)));
		}
	}

	/** The names of the measures of a plan, one after the other. */
	static MutableComponent list(int bits) {
		MutableComponent out = Component.empty();
		int k = 0;
		for (PianoTraffico.Misura m : PianoTraffico.decode(bits)) {
			out.append(k++ == 0 ? "" : ", ").append(Component.translatable("trapani_mafia.piano.misura." + m.name().toLowerCase(Locale.ROOT)));
		}
		return out;
	}

	/** At six of the day of the vote the council says yes or no, and the phones of the town with it. */
	private static void vote(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		Data d = data(server);
		if (city == null || d.proposed() == 0) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (day < d.voteDay() || day == d.voteDay() && CityCalendar.hour(clock) < VOTE_AT) {
			return;
		}
		Set<PianoTraffico.Misura> asked = PianoTraffico.decode(d.proposed());
		int yes = Math.clamp(PianoTraffico.votes(asked, d.esteem()) + (asked.contains(PianoTraffico.Misura.AUTOVELOX) ? Velocita.umore(server, day) : 0), 0, PianoTraffico.SEATS);
		Voto voto = consiglio == null ? null : consiglio.vota(server, d.proposed(), yes, d.by());
		yes = voto == null ? yes : voto.si();
		boolean passed = yes >= PianoTraffico.MAJORITY && !Comune.data(server).dissolved(day);
		Data after = new Data(passed ? d.proposed() : d.active(), passed ? day : d.since(), 0, "", 0, Long.MIN_VALUE, d.cycle(), d.lane());
		server.overworld().setAttached(CivicFeature.PIANO, after);
		if (passed) {
			apply(after.active());
			it.trapanimafia.world.live.SetUps.again(); // the signs of the streets for one way, the bags on the cameras
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.translatable("trapani_mafia.piano.consiglio"), "comune", Component.translatable(passed ? "trapani_mafia.piano.approvato" : "trapani_mafia.piano.respinto",
					yes, PianoTraffico.SEATS, list(d.proposed()), d.by()));
			if (voto != null) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.piano.voto_dettaglio", voto.sindaco(), voto.siCon(), voto.con(), voto.siContro(), voto.contro()).withStyle(net.minecraft.ChatFormatting.GRAY));
			}
			if (passed && p.getName().getString().equals(d.by())) {
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
			}
		}
	}
}
