package it.trapanimafia.phone;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Locale;

/** Server API of the phone: send messages, add contacts, keep the daily news up to date. */
public final class PhoneService {
	private PhoneService() {
	}

	public static PhoneData data(ServerPlayer player) {
		PhoneData d = player.getAttached(PhoneFeature.PHONE);
		if (d == null) {
			long h = player.getUUID().getMostSignificantBits() ^ player.getUUID().getLeastSignificantBits();
			String number = String.format(Locale.ROOT, "+39 3%02d %03d %04d", Math.floorMod(h, 50) + 20,
					Math.floorMod(h >> 8, 1000), Math.floorMod(h >> 20, 10000));
			d = new PhoneData(number, java.util.List.of(), java.util.List.of(), java.util.List.of(), -1, 1);
			player.setAttached(PhoneFeature.PHONE, d);
		}
		return refreshNews(player, d);
	}

	private static PhoneData refreshNews(ServerPlayer player, PhoneData d) {
		long day = RoutinePlanner.day(player.level().getOverworldClockTime());
		if (d.newsDay() != day) {
			d = d.withNews(NewsDesk.printed(day, player.level().getServer().overworld().getSeed()), day);
			player.setAttached(PhoneFeature.PHONE, d);
		}
		return d;
	}

	/** Where a phone does not ring: it only shakes in the pocket (phase 23 [CC-2]: in church). A later feature fills it. */
	public static volatile java.util.function.Predicate<ServerPlayer> SILENZIO = p -> false;

	/**
	 * Delivers a message: {@code text} in the speaker's language (often Sicilian), {@code subtitle} in Italian.
	 * The player hears a notification and sees who wrote.
	 */
	public static void message(ServerPlayer player, String sender, String senderKey, String text, String subtitle) {
		PhoneData d = data(player);
		long clock = player.level().getOverworldClockTime();
		PhoneData.Message m = new PhoneData.Message(d.nextId(), sender, senderKey, text, subtitle == null ? "" : subtitle,
				RoutinePlanner.day(clock), (int) RoutinePlanner.hour(clock), false);
		player.setAttached(PhoneFeature.PHONE, d.withMessage(m));
		if (SILENZIO.test(player)) {
			player.sendOverlayMessage(Component.translatable("trapani_mafia.phone.silenzioso", sender).withStyle(ChatFormatting.DARK_AQUA));
			return;
		}
		player.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_CHIME, SoundSource.PLAYERS,
				player.getX(), player.getY(), player.getZ(), 0.7f, 1.7f, player.getRandom().nextLong()));
		player.sendOverlayMessage(Component.translatable("trapani_mafia.phone.new_message", sender).withStyle(ChatFormatting.AQUA));
	}

	/**
	 * A message written in the language of whoever reads it: {@code sender} and {@code text} are components of the
	 * mod (keys, or literal proper names), turned into text with the mod's own tables ({@link ModLang}), so a dedicated
	 * server writes Italian or Sicilian too. With the Sicilian language the Italian goes into the subtitle and the phone
	 * shows both (docs/studi/SICILIANIZZAZIONE.md).
	 */
	public static void notify(ServerPlayer player, Component sender, String senderKey, Component text) {
		String code = ModLang.code(player);
		String line = ModLang.text(code, text);
		String subtitle = "";
		if (ModLang.SICILIAN.equals(code)) {
			String italian = ModLang.text(ModLang.ITALIAN, text);
			if (!italian.equals(line)) {
				subtitle = italian;
			}
		}
		message(player, ModLang.text(code, sender), senderKey, line, subtitle);
	}

	/**
	 * What somebody says in Sicilian, whatever the language of who reads: the words are the Sicilian ones of a key, and under them the same in the reader's own language, English for who reads English
	 * and Italian for everybody else (leftover of phase 17).
	 */
	public static void detta(ServerPlayer player, String sender, String senderKey, String key, Object... words) {
		Component said = Component.translatable(key, words);
		String code = ModLang.code(player), under = ModLang.text(code.startsWith("en") ? "en_us" : ModLang.ITALIAN, said), line = ModLang.text(ModLang.SICILIAN, said);
		message(player, sender, senderKey, line, under.equals(line) ? "" : under);
	}

	/** A name or title of the mod (for instance a sender) in the language of the player. */
	public static String inLanguageOf(ServerPlayer player, Component text) {
		return ModLang.text(ModLang.code(player), text);
	}

	public static void addContact(ServerPlayer player, String residentId, String name, String professionKey) {
		PhoneData d = data(player);
		long h = residentId.hashCode();
		String number = String.format(Locale.ROOT, "+39 3%02d %03d %04d", Math.floorMod(h, 50) + 20,
				Math.floorMod(h >> 6, 1000), Math.floorMod(h >> 16, 10000));
		player.setAttached(PhoneFeature.PHONE, d.withContact(new PhoneData.Contact(residentId, name, professionKey, number)));
	}

	public static void markAllRead(ServerPlayer player) {
		player.setAttached(PhoneFeature.PHONE, data(player).allRead());
	}

	// ------------------------------------------------------------------ messages between players

	/** Longest text of a message between players. */
	public static final int MAX_TEXT = 240;
	private static final java.util.Map<java.util.UUID, java.util.ArrayDeque<Long>> SENT = new java.util.HashMap<>();

	/** Thread key of a conversation with a player. */
	public static String playerKey(java.util.UUID player) {
		return "player:" + player;
	}

	/** A text without formatting codes or control characters, trimmed and cut to {@link #MAX_TEXT}. */
	public static String clean(String raw) {
		if (raw == null) {
			return "";
		}
		// formatting codes are a section sign and one character
		String t = raw.replaceAll("\u00A7.?", "").replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").trim();
		return t.length() > MAX_TEXT ? t.substring(0, MAX_TEXT) : t;
	}

	/**
	 * A message from one player to another (who must be online: a phone that is switched off cannot receive).
	 * At most one message every 1.5 seconds and 12 a minute per sender. Like vanilla whispers, the message is written
	 * in the server log. @return a translation key explaining a refusal, or null when delivered
	 */
	public static String sendToPlayer(ServerPlayer from, java.util.UUID to, String raw) {
		String text = clean(raw);
		if (text.isEmpty()) {
			return "trapani_mafia.phone.sms.empty";
		}
		if (it.trapanimafia.core.NomiBloccati.contains(text)) {
			return "trapani_mafia.nomi_bloccati";
		}
		if (!puo(from)) {
			return "trapani_mafia.phone.sms.slow_down";
		}
		ServerPlayer target = from.level().getServer().getPlayerList().getPlayer(to);
		if (target == null) {
			return "trapani_mafia.phone.sms.unreachable";
		}
		scritto(from);
		String fromName = from.getName().getString();
		String toName = target.getName().getString();
		message(target, fromName, playerKey(from.getUUID()), text, "");
		if (target != from) {
			// the sender keeps a copy in the same thread
			PhoneData d = data(from);
			long clock = from.level().getOverworldClockTime();
			from.setAttached(PhoneFeature.PHONE, d.withMessage(new PhoneData.Message(d.nextId(), "\u2192 " + toName, playerKey(to), text, "",
					RoutinePlanner.day(clock), (int) RoutinePlanner.hour(clock), true)));
		}
		it.trapanimafia.TrapaniMafiaMod.LOGGER.info("[SMS] {} -> {}: {}", fromName, toName, text);
		return null;
	}

	/** Whether somebody may write now: at most one message every second and a half, and twelve a minute. */
	public static boolean puo(ServerPlayer from) {
		long now = from.level().getGameTime();
		java.util.ArrayDeque<Long> recent = SENT.computeIfAbsent(from.getUUID(), k -> new java.util.ArrayDeque<>());
		while (!recent.isEmpty() && now - recent.peekFirst() > 1200) {
			recent.pollFirst();
		}
		return recent.size() < 12 && (recent.isEmpty() || now - recent.peekLast() >= 30);
	}

	/** Somebody has written a message now. */
	public static void scritto(ServerPlayer from) {
		SENT.computeIfAbsent(from.getUUID(), k -> new java.util.ArrayDeque<>()).addLast(from.level().getGameTime());
	}

	public static void forget(java.util.UUID player) {
		SENT.remove(player);
	}

	private static java.util.function.BiConsumer<ServerPlayer, String> callHandler = (p, id) -> {
	};

	/** Who answers phone calls to contacts (the dialogue feature: the resident speaks). */
	public static void onCall(java.util.function.BiConsumer<ServerPlayer, String> handler) {
		callHandler = handler;
	}

	static void call(ServerPlayer player, String residentId) {
		callHandler.accept(player, residentId);
	}
}
