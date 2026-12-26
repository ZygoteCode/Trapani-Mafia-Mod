package it.trapanimafia.forze;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.forze.GuardiaCostiera.Caso;
import it.trapanimafia.forze.GuardiaCostiera.Intervento;
import it.trapanimafia.forze.GuardiaCostiera.Stato;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.live.mare.Viaggio.Ormeggio;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * The day of the coast guard (phase 28 [FA-40]): somebody is in trouble out at sea and can be seen from the shore; whoever sees them calls the 1530, or somebody else does after a while; the launch goes out, comes back with them, and there is
 * a rope to take on the quay. In the mornings, by the stalls of the fish, one can look on while they measure. Server thread; where everything is, {@link GuardiaCostiera} knows.
 */
public final class InMare implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.forze.mare.";
	/** From how far off the shore one can say what one sees, in blocks. */
	private static final double SI_VEDE = 760;
	/** Three good calls, and the town says thank you on the 2nd of June. */
	private static final int MERITO = 3;
	private static AttachmentType<Integer> buone;
	private static Stato ora = Stato.NIENTE;
	private static long giorno = Long.MIN_VALUE;
	private static final Oggi CHIAMATO = new Oggi("mare_chiamato"), A_VUOTO = new Oggi("mare_a_vuoto"), CIMA = new Oggi("mare_cima"), PESCE = new Oggi("mare_pesce");

	private InMare() {
	}

	/** What is going on, for the screens. */
	public record Notizia(Stato stato) implements CustomPacketPayload {
		public static final Type<Notizia> TYPE = new Type<>(TrapaniIds.id("forze_mare"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Notizia> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, n -> n.stato.caso() + 1, ByteBufCodecs.VAR_INT, n -> n.stato.zona(), ByteBufCodecs.VAR_LONG, n -> n.stato.da(), ByteBufCodecs.VAR_LONG,
				n -> n.stato.chiamata() + 1, (what, zone, from, call) -> new Notizia(new Stato(what - 1, zone, from, call - 1)));

		@Override
		public Type<Notizia> type() {
			return TYPE;
		}
	}

	static void clear() {
		ora = Stato.NIENTE;
		giorno = Long.MIN_VALUE;
	}

	static Stato stato() {
		return ora;
	}

	static void register() {
		buone = AttachmentRegistry.create(TrapaniIds.id("forze_segnalazioni_mare"), b -> b.persistent(Codec.INT).copyOnDeath());
		PayloadTypeRegistry.clientboundPlay().register(Notizia.TYPE, Notizia.CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> manda(handler.player));
		DialogueOptions.register(new InMare());
		Onorificenze.merito(p -> p.getAttachedOrElse(buone, 0) >= MERITO ? "mare" : null);
		Pagine.app("mare", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
				return about.equals("chiama") ? PaginaMare.chiama() : about.equals("misure") ? PaginaMare.misure() : PaginaMare.mare(day, CityCalendar.hour(clock), prossimaNave(day));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("chiama") || action.equals("misure")) {
					Pagine.mostra(p, "mare:" + action);
				} else if (action.equals("mare")) {
					Pagine.mostra(p, "mare:");
				} else if (action.startsWith("vedo_")) {
					chiama(p, action.substring(5));
					Pagine.chiudi(p);
				}
			}
		});
	}

	/** The next day the ship is in, or -1. */
	private static long prossimaNave(long day) {
		for (long d = day; d < day + 40; d++) {
			if (NaveInPorto.oggi(d)) {
				return d;
			}
		}
		return -1;
	}

	private static void manda(ServerPlayer p) {
		if (ServerPlayNetworking.canSend(p, Notizia.TYPE)) {
			ServerPlayNetworking.send(p, new Notizia(ora));
		}
	}

	private static void cambia(ServerLevel city, Stato now) {
		if (!now.equals(ora)) {
			ora = now;
			city.getServer().getPlayerList().getPlayers().forEach(InMare::manda);
		}
	}

	// ------------------------------------------------------------------ the call

	/** Somebody says on the telephone what they see out at sea. */
	private static void chiama(ServerPlayer p, String what) {
		if (!(p.level() instanceof ServerLevel city)) {
			return;
		}
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double[] at = GuardiaCostiera.daChiamare(ora, clock) ? GuardiaCostiera.chi(ora, clock) : null;
		boolean there = at != null && Math.hypot(at[0] - p.getX(), at[1] - p.getZ()) < SI_VEDE;
		if (!ora.niente() && ora.chiamata() >= 0 && !GuardiaCostiera.rientrati(ora, clock) && clock < GuardiaCostiera.tempi(ora)[3]) {
			sms(p, "gia");
		} else if (!there) {
			int times = A_VUOTO.getOrDefault(p.getUUID(), -1L) == day ? 1 : 0;
			A_VUOTO.put(p.getUUID(), day);
			sms(p, times == 0 ? "niente" : "niente.ancora");
		} else {
			cambia(city, new Stato(ora.caso(), ora.zona(), ora.da(), clock));
			boolean right = what.equals(ora.quale().id());
			double min = (GuardiaCostiera.tempi(ora)[1] - clock) * 60 / 1000;
			sms(p, right ? "partono" : "partono.lo_stesso", Component.translatable(K + "caso." + ora.quale().id()), Math.round(min));
			if (CHIAMATO.getOrDefault(p.getUUID(), -1L) != day) {
				CHIAMATO.put(p.getUUID(), day);
				p.setAttached(buone, p.getAttachedOrElse(buone, 0) + 1);
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, right ? 2 : 1));
			}
		}
	}

	private static void sms(ServerPlayer p, String key, Object... args) {
		PhoneService.notify(p, Component.literal("1530"), "1530", Component.translatable(K + "sms." + key, args));
	}

	// ------------------------------------------------------------------ the day

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		long clock = city.getServer().overworld().getOverworldClockTime();
		if (!ora.niente() && (ora.chiamata() >= 0 ? clock >= GuardiaCostiera.tempi(ora)[4] : clock - ora.da() > 9_000) || clock < ora.da() - 100) {
			cambia(city, Stato.NIENTE);
		}
		if (giorno != day && ora.niente()) {
			Intervento i = GuardiaCostiera.di(day);
			if (i == null || hour > i.ora() + 1.5) {
				giorno = day;
			} else if (hour >= i.ora()) {
				giorno = day;
				cambia(city, new Stato(i.caso().ordinal(), i.zona(), clock, -1));
			}
		}
		if (GuardiaCostiera.daChiamare(ora, clock) && clock - ora.da() > GuardiaCostiera.aspetta() * 1000) { // a lady on her balcony has a telephone too
			cambia(city, new Stato(ora.caso(), ora.zona(), ora.da(), clock));
		}
		molo(city, day, hour, clock);
	}

	/** A place on the quay beside the launch: so far towards its bow, so far from the water. */
	static int[] banchina(double ahead, double back) {
		Ormeggio m = GuardiaCostiera.molo();
		double a = Math.toRadians(m.yaw()), fx = -Math.sin(a), fz = Math.cos(a), off = 3.4 + back;
		return new int[] {(int) Math.floor(m.x() + fx * ahead - m.nx() * off), (int) Math.floor(m.z() + fz * ahead - m.nz() * off)};
	}

	private static void molo(ServerLevel city, long day, double hour, long clock) {
		Ormeggio m = GuardiaCostiera.molo();
		boolean near = city.players().stream().anyMatch(p -> Math.hypot(p.getX() - m.x(), p.getZ() - m.z()) < 70);
		if (!near) {
			return;
		}
		if (hour >= 7.5 && hour < 20) {
			for (int k = 0; k < 2; k++) {
				guardia(city, "mare/guardia/" + k, banchina(k == 0 ? 5 : -3, 1.6), k == 0 ? Gesto.MANI_DIETRO : Gesto.CHIACCHIERA);
			}
		}
		if (!GuardiaCostiera.rientrati(ora, clock)) {
			return;
		}
		Caso c = ora.quale();
		if (c == Caso.TARTARUGA) {
			int[] at = banchina(-7, 2.4);
			double until = Math.min(23.9, CityCalendar.hour((long) GuardiaCostiera.tempi(ora)[4]));
			SetUps.add(new SetUps.SetUp("mare/vasca", at[0], at[1], 0, until, () -> new Pieces().add("vasca_tartaruga", at[0], CityTerrain.standY(at[0], at[1]), at[1], 0).blocks()).vicino(2));
			int[] by = banchina(-5, 2.6);
			Custodi.tiene(city, "mare/centro", 9_000, r -> r.faction.isEmpty() && r.identity().age() >= 24 && r.identity().age() <= 45, by[0], CityTerrain.standY(by[0], by[1]), by[1], 3, Abito.PROTEZIONE_CIVILE, null, null, Gesto.SOCCORRE);
		} else if (c != Caso.BOA) {
			for (int k = 0; k < (c == Caso.GOMMONE ? 3 : 1); k++) {
				int[] at = banchina(-6 - 1.6 * k, 1.4 + k % 2);
				int kind = k;
				Custodi.tiene(city, "mare/salvi/" + k, 9_000, r -> r.faction.isEmpty() && (kind == 2 ? r.identity().age() >= 8 && r.identity().age() <= 14 : r.identity().age() >= 24 && r.identity().age() <= 50), at[0], CityTerrain.standY(at[0], at[1]), at[1], 0, null, null, null,
						k == 0 ? Gesto.CHIACCHIERA : null);
			}
		}
	}

	private static void guardia(ServerLevel city, String key, int[] at, Gesto habit) {
		Custodi.tiene(city, key, 9_000, r -> r.profession() == Profession.GUARDIA_COSTIERA, at[0], CityTerrain.standY(at[0], at[1]), at[1], 2, Abito.GUARDIA_COSTIERA, null, null, habit);
	}

	// ------------------------------------------------------------------ talking

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String key = Custodi.chiave(r.id());
		long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (key != null && key.startsWith("mare/")) {
			if (key.startsWith("mare/guardia") && GuardiaCostiera.rientrati(ora, clock) && !InCorso.occupato(p) && CIMA.getOrDefault(p.getUUID(), -1L) != day) {
				out.add(new DialogueOptions.Option("mare_aiuto", Component.translatable(K + "chiedi." + (ora.quale() == Caso.TARTARUGA ? "bagna" : "cima")), 0));
			}
			if (key.startsWith("mare/guardia") && GuardiaCostiera.daChiamare(ora, clock)) {
				out.add(new DialogueOptions.Option("mare_segnala", Component.translatable(K + "chiedi.segnala"), 1));
			}
			out.add(new DialogueOptions.Option("mare_parla", Component.translatable(K + "chiedi." + (key.startsWith("mare/salvi") ? "salvi" : key.startsWith("mare/centro") ? "centro" : "guardia")), 2));
		} else if (r.profession() == Profession.GUARDIA_COSTIERA && hour >= 8 && hour < 12 && !InCorso.occupato(p) && PESCE.getOrDefault(p.getUUID(), -1L) != day) {
			out.add(new DialogueOptions.Option("mare_pesce", Component.translatable(K + "chiedi.pesce"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("mare_")) {
			return null;
		}
		long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock), who = CityHash.mix(r.id().getLeastSignificantBits() ^ p.level().getGameTime() / 1_200);
		String key = Custodi.chiave(r.id());
		switch (id) {
			case "mare_aiuto" -> {
				if (!InCorso.occupato(p) && GuardiaCostiera.rientrati(ora, clock)) {
					CIMA.put(p.getUUID(), day);
					boolean turtle = ora.quale() == Caso.TARTARUGA;
					InCorso.comincia(p, new Lavoro.Ritmo(p, p.getX(), p.getZ(), turtle ? new int[] {46, 42, 40, 38, 38, 36} : new int[] {38, 34, 30, 28, 26, 26, 24, 24}, turtle ? "tartaruga" : "cima"), (q, city, w, vote, points) -> grazie(q, vote, turtle));
				}
				return new DialogueOptions.Reply(null, true);
			}
			case "mare_segnala" -> {
				Pagine.apri(p, "mare:chiama");
				return new DialogueOptions.Reply(null, true);
			}
			case "mare_pesce" -> {
				if (!InCorso.occupato(p)) {
					PESCE.put(p.getUUID(), day);
					InCorso.comincia(p, new Lavoro.Fogli(p, p.getX(), p.getZ(), Quesiti.Serie.PESCA, who ^ p.getUUID().getLeastSignificantBits()), (q, city, w, vote, points) -> {
						q.sendSystemMessage(Component.translatable(K + "pesce.fine." + vote).withStyle(ChatFormatting.AQUA));
						if (vote == 2) {
							FactionsFeature.setProfile(q, FactionsFeature.profile(q).withReputation(Profile.CITY, 1));
						}
					});
					Pagine.apri(p, "quesito:");
				}
				return new DialogueOptions.Reply(null, false);
			}
			case "mare_parla" -> {
				if (key == null) {
					return null;
				}
				String about = key.startsWith("mare/salvi") ? r.identity().age() < 15 ? "bimbo." + Math.floorMod(who, 3L) : "salvi." + ora.quale().id() + "." + Math.floorMod(who, 3L) : key.startsWith("mare/centro") ? "centro." + Math.floorMod(who, 4L) : "guardia." + Math.floorMod(who, 7L);
				return DialogueOptions.Reply.of(Spoken.key(K + about));
			}
			default -> {
				return null;
			}
		}
	}

	private static void grazie(ServerPlayer p, int vote, boolean turtle) {
		p.sendSystemMessage(Component.translatable(K + (turtle ? "bagna.fine." : "cima.fine.") + vote).withStyle(ChatFormatting.AQUA));
		if (vote > 0) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		}
	}

	/** For the tests and who tends a server: something begins now. */
	static void accada(ServerLevel city, Caso what, int zone) {
		cambia(city, new Stato(what.ordinal(), zone, city.getServer().overworld().getOverworldClockTime(), -1));
	}
}
