package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.provincia.pompieri.Centrale.Mossa;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.vehicles.VehiclesFeature;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The desk of the operations room (phase 26 [VF-40]): who has done the course of the volunteers may sit at it for a shift, once a day. The screen plays it, the server plays it again from the choices and pays. Server thread. */
public final class SalaOperativa {
	/** Server -> client: a shift begins. */
	public record Comincia(long seme) implements CustomPacketPayload {
		public static final Type<Comincia> TYPE = new Type<>(TrapaniIds.id("vvf_sala_comincia"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Comincia> CODEC = StreamCodec.composite(ByteBufCodecs.LONG, Comincia::seme, Comincia::new);

		@Override
		public Type<Comincia> type() {
			return TYPE;
		}
	}

	/** Client -> server: it is over, with all that was chosen. */
	public record Finita(List<Mossa> mosse) implements CustomPacketPayload {
		public static final Type<Finita> TYPE = new Type<>(TrapaniIds.id("vvf_sala_finita"));
		private static final StreamCodec<RegistryFriendlyByteBuf, Mossa> ONE = StreamCodec.composite(ByteBufCodecs.VAR_INT, Mossa::voce, ByteBufCodecs.VAR_INT, Mossa::sede, ByteBufCodecs.VAR_INT, Mossa::decimi, Mossa::new);
		public static final StreamCodec<RegistryFriendlyByteBuf, Finita> CODEC = StreamCodec.composite(ONE.apply(ByteBufCodecs.list(40)), Finita::mosse, Finita::new);

		@Override
		public Type<Finita> type() {
			return TYPE;
		}
	}

	private record Turno(long seme, long da) {
	}

	private static final String K = Pompieri.K + "sala.";
	/** The score that is paid, the one people talk about. */
	static final int BASTA = 45, BENE = 70, OTTIMO = 88;
	private static final Oggi FATTO = new Oggi("vvf_sala");
	private static final Map<UUID, Turno> SEDUTI = new HashMap<>();
	/** When the gong was last struck by hand. */
	private static long gong = Long.MIN_VALUE / 2;

	private SalaOperativa() {
	}

	static void clear() {
		SEDUTI.clear();
		gong = Long.MIN_VALUE / 2;
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Comincia.TYPE, Comincia.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Finita.TYPE, Finita.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Finita.TYPE, (q, context) -> finita(context.player(), q.mosse()));
		Usi.on((p, city, pos, state) -> {
			Pagine.mostra(p, "vvf_sala:");
			return true;
		}, "consolle_operativa", "mappa_operativa");
		// what else one touches in a station: the gong, that is no toy; the old helmet; the stone in the yard
		Usi.on((p, city, pos, state) -> {
			long now = city.getGameTime();
			if (now - gong > 1_200) {
				gong = now;
				city.playSound(null, pos, VehiclesFeature.GONG_CASERMA, SoundSource.BLOCKS, 0.7f, 1f);
				p.sendOverlayMessage(Component.translatable(Pompieri.K + "gong").withStyle(ChatFormatting.YELLOW));
			}
			return true;
		}, "gong_caserma");
		Usi.on((p, city, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(Pompieri.K + "vetrina"));
			return true;
		}, "vetrina_storica");
		Usi.on((p, city, pos, state) -> {
			if (!InFesta.stele(p, city)) { // the wreath of Santa Barbara, for who carries it
				p.sendOverlayMessage(Component.translatable(Pompieri.K + "stele"));
			}
			return true;
		}, "stele_caduti");
		Pagine.register("vvf_sala", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				// just sat down: the sheet is put away, or it would cover the screens
				Turno t = SEDUTI.get(p.getUUID());
				if (t != null && p.level().getGameTime() - t.da() < 40) {
					return Pagina.VUOTA;
				}
				Pagina desk = SalaOperativa.pagina(perche(p));
				if ("corso".equals(perche(p)) || !(p.level() instanceof net.minecraft.server.level.ServerLevel city) || !Radio.libera(p, city)) {
					return desk;
				}
				java.util.List<Pagina.Voce> all = new java.util.ArrayList<>(desk.voci()); // there are players out with the pumpers: somebody can guide them (phase 26 [VF-49])
				all.addAll(new Pagina.Penna().riga().testo(Component.translatable(Pompieri.K + "radio.spiega")).tasto(Component.translatable(Pompieri.K + "radio.tasto.prende"), "vvf_sala:radio").pagina("vvf_sala").voci());
				return new Pagina(desk.id(), java.util.List.copyOf(all));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("radio") && !"corso".equals(perche(p)) && p.level() instanceof net.minecraft.server.level.ServerLevel city && Radio.libera(p, city)) {
					Radio.prende(p);
					return;
				}
				if (action.equals("inizia") && perche(p) == null) {
					long now = p.level().getGameTime();
					Turno t = new Turno(p.getRandom().nextLong(), now);
					FATTO.put(p.getUUID(), CityCalendar.day(p.level().getOverworldClockTime()));
					SEDUTI.put(p.getUUID(), t);
					ServerPlayNetworking.send(p, new Comincia(t.seme()));
				}
			}
		});
	}

	/** Why one cannot sit there now, as the end of a key; null when one can. */
	private static String perche(ServerPlayer p) {
		Volontario v = TurnoVolontario.di(p);
		return v == null || !v.abilitato() ? "corso" : FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == CityCalendar.day(p.level().getOverworldClockTime()) ? "gia" : null;
	}

	static Pagina pagina(String why) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(Component.translatable(K + "titolo"));
		w.testo(Component.translatable(K + "spiega"));
		w.piccolo(Component.translatable(K + "regole", Centrale.PAZIENZA));
		w.riga();
		if (why == null) {
			w.dato(Component.translatable(K + "paga"), Component.literal(Money.format(Volontario.regole().sala())));
			w.tasto(Component.translatable(K + "tasto"), "vvf_sala:inizia");
		} else {
			w.avviso(Component.translatable(K + "no." + why));
		}
		return w.pagina("vvf_sala");
	}

	/** The end of the key of what is said of a score. */
	public static String giudizio(int mean) {
		return mean >= OTTIMO ? "ottimo" : mean >= BENE ? "bene" : mean >= BASTA ? "basta" : "male";
	}

	private static void finita(ServerPlayer p, List<Mossa> moves) {
		Turno t = SEDUTI.remove(p.getUUID());
		if (t == null) {
			return;
		}
		// it cannot have gone by faster than it does
		double ticks = (Centrale.FINE - Centrale.INIZIO) / Centrale.VELOCE * 20;
		Centrale c = p.level().getGameTime() - t.da() < ticks * 0.8 ? null : Centrale.rigioca(t.seme(), moves);
		if (c == null) {
			return;
		}
		int mean = c.media();
		if (mean >= BASTA) {
			long pay = Volontario.regole().sala();
			EconomyService.earn(p, pay, true, "trapani_mafia.ledger.vigile_volontario", "Vigili del fuoco");
			p.sendSystemMessage(Component.translatable(K + "pagato", mean, Money.format(pay)).withStyle(ChatFormatting.GREEN));
		}
		if (mean >= BENE) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		}
		p.sendSystemMessage(Component.translatable(K + "giudizio." + giudizio(mean), mean).withStyle(ChatFormatting.GRAY));
	}
}
