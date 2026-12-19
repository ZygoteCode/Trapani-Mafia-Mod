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
	 * @param photo the name of the photograph, or empty
	 */
	public record Pagina(long day, String title, String text, String photo, List<String> others) implements CustomPacketPayload {
		public static final Type<Pagina> TYPE = new Type<>(TrapaniIds.id("gazzetta"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pagina> CODEC = StreamCodec.of((buf, p) -> {
			buf.writeVarLong(p.day);
			buf.writeUtf(p.title);
			buf.writeUtf(p.text);
			buf.writeUtf(p.photo);
			buf.writeVarInt(p.others.size());
			p.others.forEach(buf::writeUtf);
		}, buf -> {
			long day = buf.readVarLong();
			String title = buf.readUtf(), text = buf.readUtf(), photo = buf.readUtf();
			List<String> others = new ArrayList<>();
			for (int n = Math.min(buf.readVarInt(), 16); n > 0; n--) {
				others.add(buf.readUtf());
			}
			return new Pagina(day, title, text, photo, List.copyOf(others));
		});

		@Override
		public Type<Pagina> type() {
			return TYPE;
		}
	}

	private Gazzetta() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Pagina.TYPE, Pagina.CODEC);
		NewsDesk.photographer(headline -> Foto.of(headline, TrapaniConfig.get().gameplay.schoolMode));
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (player.isSpectator() || !player.getItemInHand(hand).is(PersonaggiFeature.item(Accessorio.GIORNALE))) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer p) {
				read(p);
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** Today's front page: first the news that has a photograph. */
	public static Pagina today(ServerPlayer p) {
		List<String> news = new ArrayList<>(PhoneService.data(p).news());
		String lead = news.stream().filter(n -> NewsDesk.photo(n) != null).findFirst().orElse(news.isEmpty() ? "" : news.getFirst());
		news.remove(lead);
		String photo = NewsDesk.photo(lead);
		return new Pagina(CityCalendar.day(p.level().getOverworldClockTime()), NewsDesk.words(lead), "", photo == null ? "" : photo, news.stream().map(NewsDesk::words).toList());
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
		ServerPlayNetworking.send(p, new Pagina(day.day(), title, text, photo, others));
	}
}
