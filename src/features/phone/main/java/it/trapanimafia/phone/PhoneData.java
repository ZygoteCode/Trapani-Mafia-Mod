package it.trapanimafia.phone;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * The player's phone: number, messages (line + subtitle), contacts met in the city and today's city news.
 * Immutable; replaced on every change, saved with the player and synced to its owner only.
 */
public record PhoneData(String number, List<Message> messages, List<Contact> contacts, List<String> news, long newsDay,
						long nextId) {
	public static final int MAX_MESSAGES = 80;
	public static final int MAX_CONTACTS = 200;

	/** @param sender display name; {@code senderKey} identifies the thread (resident uuid, "mamma", faction id...) */
	public record Message(long id, String sender, String senderKey, String text, String subtitle, long day, int hour, boolean read) {
		public static final Codec<Message> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("id").forGetter(Message::id),
				Codec.STRING.fieldOf("sender").forGetter(Message::sender),
				Codec.STRING.optionalFieldOf("key", "").forGetter(Message::senderKey),
				Codec.STRING.fieldOf("text").forGetter(Message::text),
				Codec.STRING.optionalFieldOf("subtitle", "").forGetter(Message::subtitle),
				Codec.LONG.optionalFieldOf("day", 0L).forGetter(Message::day),
				Codec.INT.optionalFieldOf("hour", 0).forGetter(Message::hour),
				Codec.BOOL.optionalFieldOf("read", false).forGetter(Message::read)
		).apply(i, Message::new));
	}

	public record Contact(String residentId, String name, String professionKey, String number) {
		public static final Codec<Contact> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("id").forGetter(Contact::residentId),
				Codec.STRING.fieldOf("name").forGetter(Contact::name),
				Codec.STRING.optionalFieldOf("profession", "").forGetter(Contact::professionKey),
				Codec.STRING.optionalFieldOf("number", "").forGetter(Contact::number)
		).apply(i, Contact::new));
	}

	public static final Codec<PhoneData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("number").forGetter(PhoneData::number),
			Message.CODEC.listOf().optionalFieldOf("messages", List.of()).forGetter(PhoneData::messages),
			Contact.CODEC.listOf().optionalFieldOf("contacts", List.of()).forGetter(PhoneData::contacts),
			Codec.STRING.listOf().optionalFieldOf("news", List.of()).forGetter(PhoneData::news),
			Codec.LONG.optionalFieldOf("news_day", -1L).forGetter(PhoneData::newsDay),
			Codec.LONG.optionalFieldOf("next_id", 1L).forGetter(PhoneData::nextId)
	).apply(i, PhoneData::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, PhoneData> STREAM_CODEC = StreamCodec.of(
			(buf, d) -> {
				buf.writeUtf(d.number, 32);
				buf.writeVarInt(d.messages.size());
				for (Message m : d.messages) {
					buf.writeVarLong(m.id());
					buf.writeUtf(m.sender(), 64);
					buf.writeUtf(m.senderKey(), 64);
					buf.writeUtf(m.text(), 512);
					buf.writeUtf(m.subtitle(), 512);
					buf.writeVarLong(m.day());
					buf.writeVarInt(m.hour());
					buf.writeBoolean(m.read());
				}
				buf.writeVarInt(d.contacts.size());
				for (Contact c : d.contacts) {
					buf.writeUtf(c.residentId(), 64);
					buf.writeUtf(c.name(), 64);
					buf.writeUtf(c.professionKey(), 128);
					buf.writeUtf(c.number(), 32);
				}
				buf.writeVarInt(d.news.size());
				for (String n : d.news) {
					buf.writeUtf(n, 256);
				}
				buf.writeVarLong(d.newsDay);
				buf.writeVarLong(d.nextId);
			},
			buf -> {
				String number = buf.readUtf(32);
				int nm = Math.min(MAX_MESSAGES, buf.readVarInt());
				List<Message> ms = new ArrayList<>(nm);
				for (int k = 0; k < nm; k++) {
					ms.add(new Message(buf.readVarLong(), buf.readUtf(64), buf.readUtf(64), buf.readUtf(512), buf.readUtf(512),
							buf.readVarLong(), buf.readVarInt(), buf.readBoolean()));
				}
				int nc = Math.min(MAX_CONTACTS, buf.readVarInt());
				List<Contact> cs = new ArrayList<>(nc);
				for (int k = 0; k < nc; k++) {
					cs.add(new Contact(buf.readUtf(64), buf.readUtf(64), buf.readUtf(128), buf.readUtf(32)));
				}
				int nn = Math.min(16, buf.readVarInt());
				List<String> news = new ArrayList<>(nn);
				for (int k = 0; k < nn; k++) {
					news.add(buf.readUtf(256));
				}
				return new PhoneData(number, List.copyOf(ms), List.copyOf(cs), List.copyOf(news), buf.readVarLong(), buf.readVarLong());
			});

	public long unread() {
		return messages.stream().filter(m -> !m.read()).count();
	}

	PhoneData withMessage(Message m) {
		List<Message> l = new ArrayList<>(messages);
		l.add(m);
		while (l.size() > MAX_MESSAGES) {
			l.removeFirst();
		}
		return new PhoneData(number, List.copyOf(l), contacts, news, newsDay, nextId + 1);
	}

	PhoneData withContact(Contact c) {
		List<Contact> l = new ArrayList<>(contacts);
		l.removeIf(x -> x.residentId().equals(c.residentId()));
		l.add(c);
		while (l.size() > MAX_CONTACTS) {
			l.removeFirst();
		}
		return new PhoneData(number, messages, List.copyOf(l), news, newsDay, nextId);
	}

	PhoneData allRead() {
		List<Message> l = new ArrayList<>(messages.size());
		for (Message m : messages) {
			l.add(m.read() ? m : new Message(m.id(), m.sender(), m.senderKey(), m.text(), m.subtitle(), m.day(), m.hour(), true));
		}
		return new PhoneData(number, List.copyOf(l), contacts, news, newsDay, nextId);
	}

	PhoneData withNews(List<String> today, long day) {
		return new PhoneData(number, messages, contacts, List.copyOf(today), day, nextId);
	}
}
