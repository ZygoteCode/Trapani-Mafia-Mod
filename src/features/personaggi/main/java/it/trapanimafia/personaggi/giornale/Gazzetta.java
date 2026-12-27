package it.trapanimafia.personaggi.giornale;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

import java.util.ArrayList;
import java.util.List;

/**
 * The "Gazzetta della Falce" on paper: who holds a newspaper and uses it reads the front page of the day, and the career in an organisation ends on a front page of its own. Invented and
 * satirical as everything it tells.
 */
public final class Gazzetta {
	/**
	 * A front page. Title, text and the other news are written as the headlines are: "key|argument|...".
	 *
	 * @param photo   the name of the photograph, or empty
	 * @param cronaca the second page: what has happened in the town and in the others; {@code sport} the third; {@code tempo} the last, the weather and what is on (phase 32 [NC3-129])
	 */
	public record Pagina(long day, String title, String text, String photo, List<String> others, List<String> cronaca, List<String> sport, List<String> tempo) implements CustomPacketPayload {
		public static final Type<Pagina> TYPE = new Type<>(TrapaniIds.id("gazzetta"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pagina> CODEC = StreamCodec.of((buf, p) -> {
			buf.writeVarLong(p.day);
			buf.writeUtf(p.title);
			buf.writeUtf(p.text);
			buf.writeUtf(p.photo);
			for (List<String> page : List.of(p.others, p.cronaca, p.sport, p.tempo)) {
				buf.writeVarInt(page.size());
				page.forEach(buf::writeUtf);
			}
		}, buf -> {
			long day = buf.readVarLong();
			String title = buf.readUtf(), text = buf.readUtf(), photo = buf.readUtf();
			return new Pagina(day, title, text, photo, righe(buf), righe(buf), righe(buf), righe(buf));
		});

		private static List<String> righe(RegistryFriendlyByteBuf buf) {
			List<String> out = new ArrayList<>();
			for (int n = Math.min(buf.readVarInt(), 16); n > 0; n--) {
				out.add(buf.readUtf());
			}
			return List.copyOf(out);
		}

		/** Its inside pages, those that have something to say. */
		public List<List<String>> dentro() {
			return List.of(cronaca, sport, tempo);
		}

		/** As a copy of the paper keeps it. */
		static final com.mojang.serialization.Codec<Pagina> SAVED = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(com.mojang.serialization.Codec.LONG.fieldOf("giorno").forGetter(Pagina::day),
				com.mojang.serialization.Codec.STRING.fieldOf("titolo").forGetter(Pagina::title), com.mojang.serialization.Codec.STRING.optionalFieldOf("testo", "").forGetter(Pagina::text),
				com.mojang.serialization.Codec.STRING.optionalFieldOf("foto", "").forGetter(Pagina::photo), com.mojang.serialization.Codec.STRING.listOf().optionalFieldOf("altre", List.of()).forGetter(Pagina::others),
				com.mojang.serialization.Codec.STRING.listOf().optionalFieldOf("cronaca", List.of()).forGetter(Pagina::cronaca), com.mojang.serialization.Codec.STRING.listOf().optionalFieldOf("sport", List.of()).forGetter(Pagina::sport),
				com.mojang.serialization.Codec.STRING.listOf().optionalFieldOf("tempo", List.of()).forGetter(Pagina::tempo)).apply(i, Pagina::new));

		@Override
		public Type<Pagina> type() {
			return TYPE;
		}
	}

	/** The front page printed on a copy of the paper: the one bought on Tuesday stays that of Tuesday (phase 15 [NC3-129]). */
	private static net.minecraft.core.component.DataComponentType<Pagina> STAMPATA;

	private Gazzetta() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Pagina.TYPE, Pagina.CODEC);
		STAMPATA = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE, TrapaniIds.id("gazzetta"),
				net.minecraft.core.component.DataComponentType.<Pagina>builder().persistent(Pagina.SAVED).networkSynchronized(Pagina.CODEC).build());
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 13) {
				server.getPlayerList().getPlayers().forEach(Gazzetta::stampa);
			}
		});
		NewsDesk.photographer(headline -> Foto.of(headline, TrapaniConfig.get().gameplay.schoolMode));
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (player.isSpectator() || !player.getItemInHand(hand).is(PersonaggiFeature.item(Accessorio.GIORNALE))) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer p) {
				Pagina own = player.getItemInHand(hand).get(STAMPATA);
				ServerPlayNetworking.send(p, own == null ? today(p) : own);
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** Whoever has just got a copy has that of today. */
	private static void stampa(ServerPlayer p) {
		var bag = p.getInventory();
		Pagina now = null;
		for (int k = 0; k < bag.getContainerSize(); k++) {
			net.minecraft.world.item.ItemStack stack = bag.getItem(k);
			if (stack.is(PersonaggiFeature.item(Accessorio.GIORNALE)) && !stack.has(STAMPATA)) {
				now = now == null ? today(p) : now;
				segna(stack, now);
			}
		}
	}

	private static void segna(net.minecraft.world.item.ItemStack stack, Pagina page) {
		stack.set(STAMPATA, page);
		stack.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(it.trapanimafia.phone.Agenda.data(page.day()))));
	}

	/** Today's front page: first the news that has a photograph. */
	public static Pagina today(ServerPlayer p) {
		List<String> news = new ArrayList<>(PhoneService.data(p).news());
		String lead = news.stream().filter(n -> NewsDesk.photo(n) != null).findFirst().orElse(news.isEmpty() ? "" : news.getFirst());
		news.remove(lead);
		String photo = NewsDesk.photo(lead);
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		return new Pagina(day, NewsDesk.words(lead), "", photo == null ? "" : photo, news.stream().map(NewsDesk::words).toList(), NewsDesk.pagina(NewsDesk.Foglio.CRONACA, p, day), NewsDesk.pagina(NewsDesk.Foglio.SPORT, p, day),
				NewsDesk.pagina(NewsDesk.Foglio.TEMPO, p, day));
	}

	public static void read(ServerPlayer p) {
		ServerPlayNetworking.send(p, today(p));
	}

	/** A front page about the player's own story. */
	public static void print(ServerPlayer p, String title, String text, String photo) {
		Pagina day = today(p);
		List<String> others = new ArrayList<>(day.others());
		if (!day.title().isEmpty()) {
			others.addFirst(day.title());
		}
		Pagina own = new Pagina(day.day(), title, text, photo, others, day.cronaca(), day.sport(), day.tempo());
		ServerPlayNetworking.send(p, own);
		// a copy one keeps: it is not every day that one is on the front page
		net.minecraft.world.item.ItemStack copy = new net.minecraft.world.item.ItemStack(PersonaggiFeature.item(Accessorio.GIORNALE));
		segna(copy, own);
		p.getInventory().placeItemBackInInventory(copy, net.minecraft.util.Prediction.SERVER_ONLY);
	}
}
