package it.trapanimafia.provincia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The counter of the town hall of each town (phase 20 [PV-31]): the residence, the permit for the market, what does not work. One asks, waits, comes back, signs. Who has the residence votes
 * there on the day of the elections, in secret: nobody sees for whom, nobody can offer anything for it.
 */
public final class Municipio {
	private static final String KEY = "trapani_mafia.municipio.";
	/** How near the town hall one has to be. */
	public static final double VICINO = 34;

	/** Something that has been asked for: what, where, the day it is ready, the day it was asked, whether the stamp is still wanted. */
	public record Domanda(String tipo, String comune, long chiesta, long pronta, boolean bollo) {
		static final Codec<Domanda> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("tipo").forGetter(Domanda::tipo), Codec.STRING.fieldOf("comune").forGetter(Domanda::comune), Codec.LONG.fieldOf("chiesta").forGetter(Domanda::chiesta),
				Codec.LONG.fieldOf("pronta").forGetter(Domanda::pronta), Codec.BOOL.fieldOf("bollo").forGetter(Domanda::bollo)).apply(i, Domanda::new));
	}

	/** What the permit of the rod is called among the permits, that are otherwise named after the town of their market. */
	private static final String PESCA = "pesca_egadi";

	/** All that the towns know of a player: where they live, until when they have a place at which market (and the permit of the rod), what they are waiting for, where they voted last and on which day. */
	public record Fascicolo(String residenza, Map<String, Long> suolo, List<Domanda> domande, Map<String, Long> voti) {
		static final Codec<Fascicolo> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("residenza", "").forGetter(Fascicolo::residenza), Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("suolo", Map.of()).forGetter(Fascicolo::suolo),
				Domanda.CODEC.listOf().optionalFieldOf("domande", List.of()).forGetter(Fascicolo::domande), Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("voti", Map.of()).forGetter(Fascicolo::voti)).apply(i, Fascicolo::new));
		public static final Fascicolo VUOTO = new Fascicolo("", Map.of(), List.of(), Map.of());

		public Domanda di(String comune, Pratica what) {
			return domande.stream().filter(d -> d.comune.equals(comune) && d.tipo.equals(what.key())).findFirst().orElse(null);
		}

		private Fascicolo senza(Domanda d) {
			return new Fascicolo(residenza, suolo, domande.stream().filter(q -> !q.equals(d)).toList(), voti);
		}

		private Fascicolo con(Domanda d) {
			List<Domanda> all = new ArrayList<>(domande);
			all.add(d);
			return new Fascicolo(residenza, suolo, List.copyOf(all), voti);
		}
	}

	public static final AttachmentType<Fascicolo> FASCICOLO = AttachmentRegistry.create(TrapaniIds.id("fascicolo_comune"),
			b -> b.persistent(Fascicolo.CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodecTrusted(Fascicolo.CODEC), AttachmentSyncPredicate.targetOnly()));

	/** Client -> server: something at a counter, by its name; {@code voto} with the number of a candidate. */
	public record Chiede(String comune, String che, int numero) implements CustomPacketPayload {
		public static final Type<Chiede> TYPE = new Type<>(TrapaniIds.id("municipio_chiede"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Chiede> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(40), Chiede::comune, ByteBufCodecs.stringUtf8(16), Chiede::che, ByteBufCodecs.VAR_INT, Chiede::numero, Chiede::new);

		@Override
		public Type<Chiede> type() {
			return TYPE;
		}
	}

	private Municipio() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Chiede.TYPE, Chiede.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Chiede.TYPE, (c, context) -> chiede(context.player(), c));
	}

	/** Where the town hall of a comune is: before its door, or the middle of the town where the map has none; null while the map is not there. Both sides. */
	public static int[] sede(String comune) {
		return Piazze.municipio(comune);
	}

	/** Whether a player has a place of their own at the market of a town on a day. */
	static boolean suolo(ServerPlayer p, String comune, long day) {
		return p.getAttachedOrElse(FASCICOLO, Fascicolo.VUOTO).suolo.getOrDefault(comune, Long.MIN_VALUE) >= day;
	}

	/** Whether there is a vote in a town on a day: the first round, or the runoff. Both sides. */
	public static boolean urne(StatoProvincia s, Comuni.Profilo c, long day) {
		return s.paesi.get(c.id()).attesa == day || Elezioni.prossima(c, day) == day;
	}

	/** A ballot with nothing on it is a vote too. */
	public static final int BIANCA = -1;
	public static final double SEGGI_DA = 7, SEGGI_A = 22;

	private static Item marca() {
		return BuiltInRegistries.ITEM.getValue(TrapaniIds.id("marca_da_bollo"));
	}

	private static void dice(ServerPlayer p, String what, ChatFormatting colour, Object... args) {
		p.sendSystemMessage(Component.translatable(KEY + what, args).withStyle(colour));
	}

	private static void chiede(ServerPlayer p, Chiede q) {
		if (!(p.level() instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL || !Comuni.IDS.contains(q.comune)) {
			return;
		}
		if (q.che.equals("politica")) { // it is read everywhere, as the notice board on the net is
			it.trapanimafia.realestate.Pagine.mostra(p, "politica:" + q.comune);
			return;
		}
		if (q.comune.equals("trapani") && !q.che.equals("voto") && !q.che.equals(Pratica.RESIDENZA.key())) {
			return; // the capital has offices of its own (phase 18)
		}
		Comuni.Profilo c = Comuni.of(q.comune);
		int[] at = sede(q.comune);
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (at == null || Math.hypot(p.getX() - at[0], p.getZ() - at[1]) > VICINO) {
			dice(p, "lontano", ChatFormatting.GRAY, c.nome());
			return;
		}
		Fascicolo f = p.getAttachedOrElse(FASCICOLO, Fascicolo.VUOTO);
		if (q.che.equals("voto")) {
			vota(city, p, c, f, q.numero, day, hour);
			return;
		}
		Pratica what = Pratica.di(q.che);
		if (what == null) {
			return;
		}
		if (!Pratica.aperto(day, hour)) {
			dice(p, "chiuso", ChatFormatting.GRAY);
			return;
		}
		Domanda now = f.di(q.comune, what);
		if (now != null) {
			ritira(city, p, c, f, now, what, day);
			return;
		}
		if (what == Pratica.RESIDENZA && f.residenza.equals(q.comune)) {
			dice(p, "gia_residente", ChatFormatting.GRAY, c.nome());
			return;
		}
		if (what == Pratica.RESIDENZA && !abita(p, q.comune)) {
			dice(p, "senza_casa", ChatFormatting.GRAY, c.nome());
			return;
		}
		if (what == Pratica.PESCA && (!q.comune.equals("favignana") || pesca(p, day))) {
			dice(p, "pesca_no", ChatFormatting.GRAY);
			return;
		}
		if (what == Pratica.SUOLO && (it.trapanimafia.world.live.Mercati.di(q.comune) == null || suolo(p, q.comune, day))) {
			dice(p, "suolo_no", ChatFormatting.GRAY, c.nome());
			return;
		}
		Domanda asked = new Domanda(what.key(), q.comune, day, Pratica.pronta(q.comune, what, day), what.bollo);
		p.setAttached(FASCICOLO, f.con(asked));
		city.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.9f, 0.9f);
		dice(p, "chiesta." + what.key(), ChatFormatting.YELLOW, c.nome());
		if (what.bollo) {
			dice(p, "serve_bollo", ChatFormatting.YELLOW, it.trapanimafia.economy.Money.format(Pratica.BOLLO));
		}
	}

	/** Until which day a player may fish with a rod in the protected sea of the Egadi; long ago for who has never asked. */
	public static long pescaFino(net.minecraft.world.entity.player.Player p) {
		return p.getAttachedOrElse(FASCICOLO, Fascicolo.VUOTO).suolo.getOrDefault(PESCA, Long.MIN_VALUE);
	}

	static boolean pesca(ServerPlayer p, long day) {
		return pescaFino(p) >= day;
	}

	/** Whether a player is of the islands: resident, or with a house there. The five years that the regulation asks for are not counted. */
	static boolean isolano(ServerPlayer p) {
		return p.getAttachedOrElse(FASCICOLO, Fascicolo.VUOTO).residenza.equals("favignana") || abita(p, "favignana");
	}

	/** Whether a player has a home in a town, bought or let. */
	private static boolean abita(ServerPlayer p, String comune) {
		return RealEstateService.holdings(p.level().getServer(), p.getUUID()).stream().anyMatch(e -> {
			Comuni.Profilo where = RealEstateService.casa(e.getValue()) ? Comuni.at(e.getValue().x(), e.getValue().z()) : null;
			return where != null && where.id().equals(comune);
		});
	}

	private static void ritira(ServerLevel city, ServerPlayer p, Comuni.Profilo c, Fascicolo f, Domanda d, Pratica what, long day) {
		if (d.bollo) { // the stamp first: it can be brought at any time
			Item stamp = marca();
			if (!p.getInventory().contains(s -> s.is(stamp))) {
				dice(p, "manca_bollo", ChatFormatting.GOLD, it.trapanimafia.economy.Money.format(Pratica.BOLLO));
				return;
			}
			p.getInventory().clearOrCountMatchingItems(s -> s.is(stamp), false, 1, p.inventoryMenu.getCraftSlots());
			d = new Domanda(d.tipo, d.comune, d.chiesta, d.pronta, false);
			f = f.senza(f.di(c.id(), what)).con(d);
			p.setAttached(FASCICOLO, f);
			city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.BLOCKS, 0.8f, 0.7f);
			dice(p, "bollo_messo", ChatFormatting.GREEN);
		}
		if (day < d.pronta) {
			long due = d.chiesta + what.giorni;
			dice(p, day >= due && Pratica.ritardo(c.id(), what, d.chiesta) ? "scusa." + Pratica.scusa(c.id(), d.chiesta) : "non_pronta", ChatFormatting.GRAY, d.pronta - day);
			return;
		}
		f = f.senza(d);
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		switch (what) {
			case RESIDENZA -> {
				f = new Fascicolo(c.id(), f.suolo, f.domande, f.voti);
				s.muovi(c.id(), Problema.SPOPOLAMENTO, 1.5);
			}
			case SUOLO -> {
				Map<String, Long> places = new HashMap<>(f.suolo);
				places.put(c.id(), day + Pratica.DURATA_SUOLO);
				f = new Fascicolo(f.residenza, Map.copyOf(places), f.domande, f.voti);
			}
			case PESCA -> {
				Map<String, Long> permits = new HashMap<>(f.suolo);
				permits.put(PESCA, day + Pratica.DURATA_PESCA);
				f = new Fascicolo(f.residenza, Map.copyOf(permits), f.domande, f.voti);
			}
			case SEGNALAZIONE -> {
				Problema worst = Elezioni.pesante(c);
				for (Problema q : Problema.values()) {
					worst = c.problema(q) > 0 && s.paesi.get(c.id()).indice(q) < s.paesi.get(c.id()).indice(worst) ? q : worst;
				}
				s.muovi(c.id(), worst, 1.2);
			}
		}
		ProvinciaServer.save(city.getServer());
		p.setAttached(FASCICOLO, f);
		city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.BLOCKS, 1f, 0.8f);
		dice(p, "fatta." + what.key(), ChatFormatting.GREEN, c.nome(), Amministrazione.di(c, s.paesi.get(c.id())).sindaco().intero());
	}

	// ------------------------------------------------------------------ the vote

	/** The ballot in the box, at the school (phase 24): the same as at the counter. @return whether one has voted */
	public static boolean vota(ServerLevel city, ServerPlayer p, Comuni.Profilo c, int who) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		vota(city, p, c, p.getAttachedOrElse(FASCICOLO, Fascicolo.VUOTO), who, day, CityCalendar.hour(clock));
		return votato(p, c, day);
	}

	public static boolean votato(ServerPlayer p, Comuni.Profilo c, long day) {
		return p.getAttachedOrElse(FASCICOLO, Fascicolo.VUOTO).voti.getOrDefault(c.id(), Long.MIN_VALUE) == day;
	}

	private static void vota(ServerLevel city, ServerPlayer p, Comuni.Profilo c, Fascicolo f, int who, long day, double hour) {
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		if (!urne(s, c, day) || hour < SEGGI_DA || hour >= SEGGI_A) {
			dice(p, "seggi_chiusi", ChatFormatting.GRAY);
			return;
		}
		if (!f.residenza.equals(c.id())) {
			dice(p, "non_vota_qui", ChatFormatting.GRAY, c.nome());
			return;
		}
		if (f.voti.getOrDefault(c.id(), Long.MIN_VALUE) == day) {
			dice(p, "ha_votato", ChatFormatting.GRAY);
			return;
		}
		if (who != BIANCA && who < 0 || who >= Elezioni.candidati(c, s.paesi.get(c.id())).size()) {
			return;
		}
		Map<String, Long> votes = new HashMap<>(f.voti);
		votes.put(c.id(), day); // that one has voted is written down; for whom, nowhere
		p.setAttached(FASCICOLO, new Fascicolo(f.residenza, f.suolo, f.domande, Map.copyOf(votes)));
		city.playSound(null, p.blockPosition(), SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1f, 0.8f);
		dice(p, "votato", ChatFormatting.GREEN, c.nome());
	}
}
