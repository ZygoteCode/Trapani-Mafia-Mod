package it.trapanimafia.investigation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * A procedural case for law enforcement and journalists: a fictional offence in a real place of Trapani, three
 * suspects among the residents, five leads (three witness statements, two clues). The player collects the leads,
 * compares them with the suspects on the board and accuses one. Nothing here describes how real crimes are done.
 *
 * @param kind    furto, truffa or busta
 * @param place   where it happened (a real shop or street name)
 * @param culprit census id of the culprit (never sent to the client)
 * @param status  aperto, accusato (warrant signed, arrest pending), risolto, fallito
 */
public record InvestigationCase(String id, String kind, String victimName, String place, int sceneX, int sceneZ, String culprit,
								List<Suspect> suspects, List<Lead> leads, long openedDay, String status) {
	/** The most cards and leads a case carries to the client (a network case has the seven groups of the province). */
	static final int MAX_SUSPECTS = 12, MAX_LEADS = 10;
	public static final String OPEN = "aperto";
	public static final String CHARGED = "accusato";
	public static final String SOLVED = "risolto";
	public static final String FAILED = "fallito";

	/** What the board shows about a suspect. */
	public record Suspect(String id, String name, int age, boolean female, String professionKey, String homeStreet, String initials,
						  String barStreet) {
		public static final Codec<Suspect> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("id").forGetter(Suspect::id),
				Codec.STRING.fieldOf("name").forGetter(Suspect::name),
				Codec.INT.fieldOf("age").forGetter(Suspect::age),
				Codec.BOOL.fieldOf("female").forGetter(Suspect::female),
				Codec.STRING.fieldOf("profession").forGetter(Suspect::professionKey),
				Codec.STRING.fieldOf("home_street").forGetter(Suspect::homeStreet),
				Codec.STRING.fieldOf("initials").forGetter(Suspect::initials),
				Codec.STRING.fieldOf("bar_street").forGetter(Suspect::barStreet)
		).apply(i, Suspect::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Suspect> STREAM_CODEC = StreamCodec.of(
				(buf, s) -> {
					buf.writeUtf(cut(s.id, 64), 64);
					buf.writeUtf(cut(s.name, 128), 128);
					buf.writeVarInt(s.age);
					buf.writeBoolean(s.female);
					buf.writeUtf(cut(s.professionKey, 96), 96);
					buf.writeUtf(cut(s.homeStreet, 128), 128);
					buf.writeUtf(cut(s.initials, 16), 16);
					buf.writeUtf(cut(s.barStreet, 128), 128);
				},
				buf -> new Suspect(buf.readUtf(64), buf.readUtf(128), buf.readVarInt(), buf.readBoolean(), buf.readUtf(96), buf.readUtf(128),
						buf.readUtf(16), buf.readUtf(128)));

		/** The value of one attribute, in the same form as a lead's value. */
		public String attribute(String attribute) {
			return switch (attribute) {
				case Lead.SEX_AGE -> (female ? "F" : "M") + ":" + (age / 10) * 10;
				case Lead.JOB -> professionKey;
				case Lead.HOME -> homeStreet;
				case Lead.INITIALS -> initials;
				case Lead.BAR -> barStreet;
				default -> "";
			};
		}

		public boolean matches(Lead lead) {
			return lead.value().equals(attribute(lead.attribute()));
		}
	}

	/**
	 * A witness statement or a clue.
	 *
	 * @param witness census id of the witness ("" for a clue)
	 * @param x       where to go (the witness's home or workplace, or the place of the clue)
	 */
	public record Lead(String id, String type, String witness, String witnessName, int x, int z, String attribute, String value, boolean found) {
		public static final String WITNESS = "testimone";
		public static final String CLUE = "indizio";
		public static final String SEX_AGE = "sesso_eta";
		public static final String JOB = "mestiere";
		public static final String HOME = "via_casa";
		public static final String INITIALS = "iniziali";
		public static final String BAR = "bar";

		public static final Codec<Lead> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("id").forGetter(Lead::id),
				Codec.STRING.fieldOf("type").forGetter(Lead::type),
				Codec.STRING.optionalFieldOf("witness", "").forGetter(Lead::witness),
				Codec.STRING.optionalFieldOf("witness_name", "").forGetter(Lead::witnessName),
				Codec.INT.fieldOf("x").forGetter(Lead::x),
				Codec.INT.fieldOf("z").forGetter(Lead::z),
				Codec.STRING.fieldOf("attribute").forGetter(Lead::attribute),
				Codec.STRING.fieldOf("value").forGetter(Lead::value),
				Codec.BOOL.optionalFieldOf("found", false).forGetter(Lead::found)
		).apply(i, Lead::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lead> STREAM_CODEC = StreamCodec.of(
				(buf, l) -> {
					buf.writeUtf(cut(l.id, 16), 16);
					buf.writeUtf(cut(l.type, 16), 16);
					buf.writeUtf(cut(l.witness, 64), 64);
					buf.writeUtf(cut(l.witnessName, 128), 128);
					buf.writeVarInt(l.x);
					buf.writeVarInt(l.z);
					buf.writeUtf(cut(l.attribute, 16), 16);
					// what a lead says stays on the server until it is found
					buf.writeUtf(l.found ? cut(l.value, 128) : "", 128);
					buf.writeBoolean(l.found);
				},
				buf -> new Lead(buf.readUtf(16), buf.readUtf(16), buf.readUtf(64), buf.readUtf(128), buf.readVarInt(), buf.readVarInt(),
						buf.readUtf(16), buf.readUtf(128), buf.readBoolean()));

		public Lead discovered() {
			return new Lead(id, type, witness, witnessName, x, z, attribute, value, true);
		}
	}

	public static final Codec<InvestigationCase> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("id").forGetter(InvestigationCase::id),
			Codec.STRING.fieldOf("kind").forGetter(InvestigationCase::kind),
			Codec.STRING.optionalFieldOf("victim", "").forGetter(InvestigationCase::victimName),
			Codec.STRING.optionalFieldOf("place", "").forGetter(InvestigationCase::place),
			Codec.INT.fieldOf("scene_x").forGetter(InvestigationCase::sceneX),
			Codec.INT.fieldOf("scene_z").forGetter(InvestigationCase::sceneZ),
			Codec.STRING.fieldOf("culprit").forGetter(InvestigationCase::culprit),
			Suspect.CODEC.listOf().fieldOf("suspects").forGetter(InvestigationCase::suspects),
			Lead.CODEC.listOf().fieldOf("leads").forGetter(InvestigationCase::leads),
			Codec.LONG.optionalFieldOf("day", 0L).forGetter(InvestigationCase::openedDay),
			Codec.STRING.optionalFieldOf("status", OPEN).forGetter(InvestigationCase::status)
	).apply(i, InvestigationCase::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, InvestigationCase> STREAM_CODEC = StreamCodec.of(
			(buf, c) -> {
				buf.writeUtf(cut(c.id, 32), 32);
				buf.writeUtf(cut(c.kind, 16), 16);
				buf.writeUtf(cut(c.victimName, 128), 128);
				buf.writeUtf(cut(c.place, 128), 128);
				buf.writeVarInt(c.sceneX);
				buf.writeVarInt(c.sceneZ);
				// the culprit stays on the server
				buf.writeUtf("", 64);
				// the same caps on both sides: a count the reader does not take whole would shift every later field
				int ns = Math.min(MAX_SUSPECTS, c.suspects.size());
				buf.writeVarInt(ns);
				c.suspects.subList(0, ns).forEach(s -> Suspect.STREAM_CODEC.encode(buf, s));
				int nl = Math.min(MAX_LEADS, c.leads.size());
				buf.writeVarInt(nl);
				c.leads.subList(0, nl).forEach(l -> Lead.STREAM_CODEC.encode(buf, l));
				buf.writeVarLong(c.openedDay);
				buf.writeUtf(cut(c.status, 16), 16);
			},
			buf -> {
				String id = buf.readUtf(32);
				String kind = buf.readUtf(16);
				String victim = buf.readUtf(128);
				String place = buf.readUtf(128);
				int sx = buf.readVarInt();
				int sz = buf.readVarInt();
				String culprit = buf.readUtf(64);
				int ns = buf.readVarInt();
				if (ns < 0 || ns > MAX_SUSPECTS) {
					throw new IllegalArgumentException("too many suspects: " + ns);
				}
				List<Suspect> suspects = new ArrayList<>(ns);
				for (int k = 0; k < ns; k++) {
					suspects.add(Suspect.STREAM_CODEC.decode(buf));
				}
				int nl = buf.readVarInt();
				if (nl < 0 || nl > MAX_LEADS) {
					throw new IllegalArgumentException("too many leads: " + nl);
				}
				List<Lead> leads = new ArrayList<>(nl);
				for (int k = 0; k < nl; k++) {
					leads.add(Lead.STREAM_CODEC.decode(buf));
				}
				return new InvestigationCase(id, kind, victim, place, sx, sz, culprit, List.copyOf(suspects), List.copyOf(leads),
						buf.readVarLong(), buf.readUtf(16));
			});

	/**
	 * A text cut to what the network codec allows: a name longer than expected must never close the player's
	 * connection (it did once, with a leader's name on a card of the province).
	 */
	static String cut(String s, int max) {
		return s == null ? "" : s.length() <= max ? s : s.substring(0, max);
	}

	public int found() {
		return (int) leads.stream().filter(Lead::found).count();
	}

	/** The phases of an investigation, as the board shows them (phase 13 [12]): the names are translation keys {@code trapani_mafia.case.fase.<name>}. */
	public static final List<String> PHASES = List.of("notizia", "primi_elementi", "richiesta_gip", "riscontri", "informativa", "misura");
	/** From how many leads the prosecutor asks the GIP for the decree. */
	public static final int DECREE_AT = 3;

	/**
	 * Where the case stands: the report of the offence; the first elements; the request to the GIP; the cross-checks; the police report once one suspect
	 * alone fits, or every lead is in; the precautionary measure once the warrant is signed.
	 */
	public int phase() {
		if (CHARGED.equals(status) || SOLVED.equals(status)) {
			return 5;
		}
		int found = found();
		if (found > 0 && (compatible().size() == 1 || found == leads.size())) {
			return 4;
		}
		return found == 0 ? 0 : found < DECREE_AT ? 1 : found == DECREE_AT ? 2 : 3;
	}

	public InvestigationCase withLead(Lead lead) {
		List<Lead> l = new ArrayList<>(leads.size());
		for (Lead x : leads) {
			l.add(x.id().equals(lead.id()) ? lead : x);
		}
		return new InvestigationCase(id, kind, victimName, place, sceneX, sceneZ, culprit, suspects, List.copyOf(l), openedDay, status);
	}

	public InvestigationCase withStatus(String newStatus) {
		return new InvestigationCase(id, kind, victimName, place, sceneX, sceneZ, culprit, suspects, leads, openedDay, newStatus);
	}

	public Suspect suspect(String suspectId) {
		for (Suspect s : suspects) {
			if (s.id().equals(suspectId)) {
				return s;
			}
		}
		return null;
	}

	/** Suspects compatible with every lead found so far. */
	public List<Suspect> compatible() {
		return suspects.stream().filter(s -> leads.stream().filter(Lead::found).allMatch(s::matches)).toList();
	}
}
