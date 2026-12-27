package it.trapanimafia.vehicles;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The driving school of the game (phase 19 [UL-22]), «Autoscuola Libeccio», on a ground floor of the new town that the map leaves free. Its instructor, a
 * clerk of the town, is at the door in the opening hours: one enrols there for the moped licence or the car licence, takes the theory exam of true or
 * false questions that he reads aloud, has the lessons and at last the practical exam in the car with «SCUOLA GUIDA» on the roof, the second pair of
 * pedals and him in the other front seat. The route goes round the real streets about the school, with a STOP to respect; the examiner counts the
 * zebra crossings taken too fast, the wheels on the pavement, the knocks, the STOP not respected; whoever runs into somebody or gets out has failed. The
 * car licence card comes home with one's name on it. Whoever drives without the licence the vehicle asks for risks, at a check, the heavy fine and the
 * vehicle held: the checks live with the vehicles (the checkpoint) and with the town (the Polizia Municipale), who hear it through {@link #WITHOUT}.
 */
public final class Autoscuola implements DialogueOptions.Provider {
	public static final String NAME = "Autoscuola Libeccio";
	/** How far from the door the instructor talks, and the vehicle of the drive waits. */
	static final double TALK = 8;
	static final int REACHED = 4, STOP_RADIUS = 5, STOP_TICKS = 20;

	/** What a player has of the licences: held, the one enrolled for, the day of the theory passed (the permit), the lessons and attempts on it, the day of the last theory exam. */
	public record Licenze(boolean am, boolean b, String enrolled, long theory, int lessons, int attempts, long quizDay) {
		static final Licenze NONE = new Licenze(false, false, "", -1, 0, 0, -1);
		static final Codec<Licenze> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.optionalFieldOf("am", false).forGetter(Licenze::am),
				Codec.BOOL.optionalFieldOf("b", false).forGetter(Licenze::b),
				Codec.STRING.optionalFieldOf("iscritto", "").forGetter(Licenze::enrolled),
				Codec.LONG.optionalFieldOf("teoria", -1L).forGetter(Licenze::theory),
				Codec.INT.optionalFieldOf("guide", 0).forGetter(Licenze::lessons),
				Codec.INT.optionalFieldOf("prove", 0).forGetter(Licenze::attempts),
				Codec.LONG.optionalFieldOf("quiz", -1L).forGetter(Licenze::quizDay)
		).apply(i, Licenze::new));

		public Set<Patente.Categoria> held() {
			Set<Patente.Categoria> out = EnumSet.noneOf(Patente.Categoria.class);
			if (am) {
				out.add(Patente.Categoria.AM);
			}
			if (b) {
				out.add(Patente.Categoria.B);
			}
			return out;
		}

		Patente.Categoria category() {
			return enrolled.isEmpty() ? null : Patente.Categoria.valueOf(enrolled);
		}
	}

	static final AttachmentType<Licenze> LICENZE = AttachmentRegistry.create(TrapaniIds.id("patenti"), b -> b.persistent(Licenze.CODEC).copyOnDeath());
	/** Who hears of a driver without the licence stopped at a check (the town writes the ticket): the player and the street. */
	public static final List<BiConsumer<ServerPlayer, String>> WITHOUT = new CopyOnWriteArrayList<>();

	public static Item FOGLIO_ROSA, PATENTE;

	/** A theory exam under way: with whom, which questions, where one is, the mistakes so far. */
	private record Quiz(int npc, int[] questions, int at, int mistakes) {
	}

	/** A drive under way: who, in which vehicle, the route and the faults, since when, and what the examiner has already seen. */
	private static final class Guida {
		final UUID player;
		final VehicleEntity vehicle;
		final Patente.Prova prova;
		final Patente.Categoria category;
		final long started;
		final List<int[]> crossings;
		final Set<Integer> crossed = new HashSet<>();
		final Map<Patente.Errore, Long> last = new HashMap<>();
		int still;
		boolean inStop;
		boolean helmet;

		Guida(UUID player, VehicleEntity vehicle, Patente.Prova prova, Patente.Categoria category, long started, List<int[]> crossings) {
			this.player = player;
			this.vehicle = vehicle;
			this.prova = prova;
			this.category = category;
			this.started = started;
			this.crossings = crossings;
		}
	}

	private static final Map<UUID, Quiz> QUIZZES = new HashMap<>();
	private static final Map<UUID, Guida> DRIVES = new ConcurrentHashMap<>();
	private static UUID instructor;
	private static Object instructorOf;

	private Autoscuola() {
	}

	static void register() {
		FOGLIO_ROSA = TrapaniItems.register("foglio_rosa", Item::new, new Item.Properties().stacksTo(1)
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.foglio_rosa.lore")))));
		PATENTE = TrapaniItems.register("patente_guida", Item::new, new Item.Properties().stacksTo(1));
		DialogueOptions.register(new Autoscuola());
		Programme.register(Autoscuola::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!DRIVES.isEmpty()) {
				tick(server);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			QUIZZES.remove(handler.player.getUUID());
			Guida g = DRIVES.get(handler.player.getUUID());
			if (g != null) {
				end(server, g, handler.player, "sceso");
			}
		});
	}

	// ------------------------------------------------------------------ what players hold

	public static Licenze licences(ServerPlayer p) {
		return p.getAttachedOrElse(LICENZE, Licenze.NONE);
	}

	private static void keep(ServerPlayer p, Licenze l) {
		p.setAttached(LICENZE, l);
	}

	/** Whether an office has taken somebody's licence away for some time (phase 30 [DD-15]). */
	public static volatile java.util.function.Predicate<ServerPlayer> SOSPESA = p -> false;

	/** Whether a player may drive a vehicle: with the licence it asks for, or always when the configuration does without licences. */
	public static boolean licensed(ServerPlayer p, VehicleType kind) {
		return !TrapaniConfig.get().vehicles.licence || Patente.covers(licences(p).held(), kind) && !(SOSPESA.test(p) && !Patente.covers(java.util.Set.of(), kind));
	}

	/** The fine for driving without the licence, in cents. */
	public static long fineWithout() {
		return Patente.WITHOUT;
	}

	/** A driver without the licence at a check: the ticket of the town, and the vehicle taken to the pound as held. */
	public static void caught(ServerPlayer p, VehicleEntity v, String street) {
		p.sendSystemMessage(Component.translatable(SOSPESA.test(p) ? "trapani_mafia.patente.sospesa" : "trapani_mafia.patente.senza", Component.translatable(v.kind().nameKey())).withStyle(ChatFormatting.RED));
		for (BiConsumer<ServerPlayer, String> l : WITHOUT) {
			l.accept(p, street);
		}
		p.stopRiding();
		Rimozione.tow(v, street, "trapani_mafia.patente.fermo");
	}

	// ------------------------------------------------------------------ the school and its instructor

	static OurPlaces.Place place() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		for (OurPlaces.Place p : OurPlaces.all(city.data(), city.index())) {
			if (NAME.equals(p.name())) {
				return p;
			}
		}
		return null;
	}

	/** The instructor: a clerk of the town between twenty-eight and sixty-two, the same every time. */
	static synchronized UUID instructor() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (instructorOf != census) {
			instructorOf = census;
			instructor = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.IMPIEGATO && r.identity().age() >= 28 && r.identity().age() <= 62
					&& r.faction.isEmpty()).min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xA0705C01AL))).map(Resident::id).orElse(null);
		}
		return instructor;
	}

	/** Open Monday to Friday nine to one and four to half past seven, Saturday morning to half past twelve. */
	public static boolean open(long day, double hour) {
		int w = CityCalendar.weekday(day);
		if (CityCalendar.holiday(day) || w == 6) {
			return false;
		}
		return w == 5 ? hour >= 9 && hour < 12.5 : hour >= 9 && hour < 13 || hour >= 16 && hour < 19.5;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!r.id().equals(instructor())) {
			return null;
		}
		// out on a drive with a player he is in the car, not at the door
		if (!open(day, hour) || !DRIVES.isEmpty()) {
			return null;
		}
		OurPlaces.Place p = place();
		return p == null ? null : new Programme.Duty(Activity.WORK, p.doorX(), p.doorZ());
	}

	// ------------------------------------------------------------------ what one says

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	/** A question read aloud: the paper is in Italian, as the true exam, with a few words of his around it. */
	private static Spoken question(String before, int k, int n, Patente.Domanda q) {
		String head = ModLang.text(ModLang.SICILIAN, "trapani_mafia.patente.domanda", k, n), headIt = ModLang.text(ModLang.ITALIAN, "trapani_mafia.patente.domanda", k, n),
				headEn = ModLang.text(ModLang.ENGLISH, "trapani_mafia.patente.domanda", k, n);
		String pre = before == null ? "" : ModLang.text(ModLang.SICILIAN, before) + " ", preIt = before == null ? "" : ModLang.text(ModLang.ITALIAN, before) + " ",
				preEn = before == null ? "" : ModLang.text(ModLang.ENGLISH, before) + " ";
		return new Spoken(pre + head + " «" + q.it() + "»", preIt + headIt + " «" + q.it() + "»", preEn + headEn + " “" + q.en() + "”", "comune");
	}

	private static boolean atWork(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return r.id().equals(instructor()) && npc.distanceTo(p) <= TALK && r.activity == Activity.WORK;
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		Quiz q = QUIZZES.get(p.getUUID());
		return q != null && q.npc() == npc.getId() && atWork(p, npc, r);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!atWork(p, npc, r)) {
			return;
		}
		Quiz q = QUIZZES.get(p.getUUID());
		if (q != null && q.npc() == npc.getId()) {
			out.add(new DialogueOptions.Option("patente_vero", Component.translatable("trapani_mafia.patente.opzione.vero"), 1));
			out.add(new DialogueOptions.Option("patente_falso", Component.translatable("trapani_mafia.patente.opzione.falso"), 2));
			out.add(new DialogueOptions.Option("patente_ritiro", Component.translatable("trapani_mafia.patente.opzione.ritiro"), 900));
			return;
		}
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		Licenze l = licences(p);
		Patente.Categoria c = l.category();
		out.add(new DialogueOptions.Option("patente_come", Component.translatable("trapani_mafia.patente.opzione.come"), 40));
		if (c == null) {
			if (!l.b()) {
				out.add(new DialogueOptions.Option("patente_iscrivi:B", Component.translatable("trapani_mafia.patente.opzione.iscrivi_b", Money.format(Patente.rule(Patente.Categoria.B).enrol())), 41));
			}
			if (!l.am() && !l.b()) {
				out.add(new DialogueOptions.Option("patente_iscrivi:AM", Component.translatable("trapani_mafia.patente.opzione.iscrivi_am", Money.format(Patente.rule(Patente.Categoria.AM).enrol())), 42));
			}
			return;
		}
		if (!Patente.permitHolds(l.theory(), day)) {
			out.add(l.quizDay() == day ? new DialogueOptions.Option("patente_domani", Component.translatable("trapani_mafia.patente.opzione.domani"), 43)
					: new DialogueOptions.Option("patente_teoria", l.quizDay() < 0 ? Component.translatable("trapani_mafia.patente.opzione.teoria")
					: Component.translatable("trapani_mafia.patente.opzione.teoria_ancora", Money.format(Patente.RETAKE)), 43));
			return;
		}
		out.add(new DialogueOptions.Option("patente_guida", Component.translatable("trapani_mafia.patente.opzione.guida", Money.format(Patente.LESSON), l.lessons(),
				Patente.rule(c).lessons()), 44));
		if (Patente.mayTakeExam(c, l.theory(), day, l.lessons(), l.attempts())) {
			out.add(new DialogueOptions.Option("patente_esame", Component.translatable("trapani_mafia.patente.opzione.esame", Money.format(Patente.rule(c).exam()),
					Patente.ATTEMPTS - l.attempts()), 45));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("patente_")) {
			return null;
		}
		if (!atWork(p, npc, r)) {
			QUIZZES.remove(p.getUUID());
			return new DialogueOptions.Reply(null, true);
		}
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		Licenze l = licences(p);
		switch (id) {
			case "patente_come" -> {
				return DialogueOptions.Reply.of(say("trapani_mafia.patente.dice.come", Patente.QUESTIONS, Patente.MISTAKES, Patente.PERMIT_DAYS, Patente.ATTEMPTS));
			}
			case "patente_domani" -> {
				return DialogueOptions.Reply.of(say("trapani_mafia.patente.dice.domani"));
			}
			case "patente_ritiro" -> {
				QUIZZES.remove(p.getUUID());
				keep(p, new Licenze(l.am(), l.b(), l.enrolled(), l.theory(), l.lessons(), l.attempts(), day));
				return DialogueOptions.Reply.of(say("trapani_mafia.patente.dice.ritiro"));
			}
			case "patente_teoria" -> {
				if (l.category() == null || l.quizDay() == day || Patente.permitHolds(l.theory(), day)) {
					return null;
				}
				if (l.quizDay() >= 0 && !EconomyService.pay(p, Patente.RETAKE, "trapani_mafia.ledger.patente", NAME)) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
					return null;
				}
				int[] questions = Patente.draw(p.getUUID().getLeastSignificantBits() ^ day * 0x9E3779B97F4A7C15L);
				QUIZZES.put(p.getUUID(), new Quiz(npc.getId(), questions, 0, 0));
				keep(p, new Licenze(l.am(), l.b(), l.enrolled(), -1, l.lessons(), 0, day));
				return DialogueOptions.Reply.of(question("trapani_mafia.patente.dice.via", 1, questions.length, Patente.BANK.get(questions[0])));
			}
			case "patente_vero", "patente_falso" -> {
				return DialogueOptions.Reply.of(answer(p, l, day, id.equals("patente_vero")));
			}
			case "patente_guida", "patente_esame" -> {
				return start(p, npc, l, day, id.equals("patente_esame"));
			}
			default -> {
				if (id.startsWith("patente_iscrivi:")) {
					Patente.Categoria c = Patente.Categoria.valueOf(id.substring("patente_iscrivi:".length()));
					if (l.category() != null || c == Patente.Categoria.B && l.b() || c == Patente.Categoria.AM && (l.am() || l.b())) {
						return null;
					}
					if (it.trapanimafia.core.Documento.manca(p)) {
						return null;
					}
					if (!EconomyService.pay(p, Patente.rule(c).enrol(), "trapani_mafia.ledger.patente", NAME)) {
						p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
						return null;
					}
					keep(p, new Licenze(l.am(), l.b(), c.name(), -1, 0, 0, -1));
					return DialogueOptions.Reply.of(say("trapani_mafia.patente.dice.iscritto_" + c.name().toLowerCase(java.util.Locale.ROOT), Patente.rule(c).lessons()));
				}
				return null;
			}
		}
	}

	private static Spoken answer(ServerPlayer p, Licenze l, long day, boolean said) {
		Quiz q = QUIZZES.get(p.getUUID());
		if (q == null) {
			return null;
		}
		Patente.Domanda d = Patente.BANK.get(q.questions()[q.at()]);
		boolean right = d.vero() == said;
		int mistakes = q.mistakes() + (right ? 0 : 1), at = q.at() + 1;
		if (at < q.questions().length) {
			QUIZZES.put(p.getUUID(), new Quiz(q.npc(), q.questions(), at, mistakes));
			return question(right ? "trapani_mafia.patente.dice.giusto" : "trapani_mafia.patente.dice.sbagliato", at + 1, q.questions().length,
					Patente.BANK.get(q.questions()[at]));
		}
		QUIZZES.remove(p.getUUID());
		if (!Patente.passed(mistakes)) {
			keep(p, new Licenze(l.am(), l.b(), l.enrolled(), -1, l.lessons(), 0, day));
			return say("trapani_mafia.patente.dice.bocciato_teoria", mistakes, Patente.MISTAKES);
		}
		keep(p, new Licenze(l.am(), l.b(), l.enrolled(), day, l.lessons(), 0, day));
		ItemStack permit = new ItemStack(FOGLIO_ROSA);
		permit.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.foglio_rosa.lore"),
				Component.translatable("item.trapani_mafia.foglio_rosa.di", p.getName().getString(), l.enrolled(), String.valueOf(day + 1)).withStyle(ChatFormatting.GRAY))));
		give(p, permit);
		p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.2f);
		return say("trapani_mafia.patente.dice.promosso_teoria_" + l.enrolled().toLowerCase(java.util.Locale.ROOT), mistakes, Patente.PERMIT_DAYS);
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack) || !stack.isEmpty()) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	// ------------------------------------------------------------------ the drive

	/** The points of the streets that carry cars around a place, a few blocks apart, for the route. */
	static List<Patente.Punto> streets(CityRepository.Loaded city, int x, int z, int radius) {
		List<Patente.Punto> out = new ArrayList<>();
		for (int idx : city.index().roads(x - radius, z - radius, x + radius, z + radius)) {
			Road road = city.data().roads().get(idx);
			String name = city.data().string(road.name());
			if (name == null || !road.kind().carriesCars()) {
				continue;
			}
			Polyline2 line = road.line();
			for (int s = 1; s < line.size(); s++) {
				double ax = line.x(s - 1) / 10.0, az = line.z(s - 1) / 10.0, bx = line.x(s) / 10.0, bz = line.z(s) / 10.0;
				int steps = Math.max(1, (int) (Math.hypot(bx - ax, bz - az) / 6));
				for (int k = 0; k <= steps; k++) {
					double t = k / (double) steps;
					int px = (int) Math.floor(ax + (bx - ax) * t), pz = (int) Math.floor(az + (bz - az) * t);
					if (Math.abs(px - x) <= radius && Math.abs(pz - z) <= radius) {
						out.add(new Patente.Punto(px, pz, name));
					}
				}
			}
		}
		return out;
	}

	private static DialogueOptions.Reply start(ServerPlayer p, CittadinoEntity npc, Licenze l, long day, boolean exam) {
		Patente.Categoria c = l.category();
		if (c == null || !Patente.permitHolds(l.theory(), day) || exam && !Patente.mayTakeExam(c, l.theory(), day, l.lessons(), l.attempts()) || DRIVES.containsKey(p.getUUID())) {
			return null;
		}
		if (!DRIVES.isEmpty()) {
			return DialogueOptions.Reply.of(say("trapani_mafia.patente.dice.occupato"));
		}
		CityRepository.Loaded city = CityRepository.get();
		OurPlaces.Place school = place();
		if (city == null || school == null || !(p.level() instanceof ServerLevel level) || level != TrapaniWorld.level(level.getServer())) {
			return null;
		}
		CityLocator.StreetHit front = CityLocator.nearestStreet(city, school.doorX() + 0.5, school.doorZ() + 0.5, 24);
		if (front == null) {
			return DialogueOptions.Reply.of(say("trapani_mafia.patente.dice.niente_strada"));
		}
		List<Patente.Tappa> route = Patente.route(streets(city, front.x(), front.z(), Patente.FAR + 6), front.x(), front.z(), front.name(), p.getUUID().getMostSignificantBits() ^ day * 31 + l.lessons());
		if (route == null) {
			return DialogueOptions.Reply.of(say("trapani_mafia.patente.dice.niente_strada"));
		}
		long cost = exam ? Patente.rule(c).exam() : Patente.LESSON;
		if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.patente", NAME)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return null;
		}
		VehicleType kind = c == Patente.Categoria.B ? VehicleType.UTILITARIA : VehicleType.MOTORINO;
		VehicleEntity v = VehiclesFeature.type(kind).create(level, EntitySpawnReason.EVENT);
		if (v == null) {
			return null;
		}
		Patente.Tappa first = route.getFirst();
		float yaw = (float) Math.toDegrees(Math.atan2(-(first.x() - front.x()), first.z() - front.z()));
		v.snapTo(front.x() + 0.5, CityTerrain.surfaceY(level, front.x() + 0.5, front.z() + 0.5), front.z() + 0.5, yaw, 0f);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
		v.setColor(1);
		v.setSchool(true);
		if (!level.addFreshEntity(v)) {
			return null;
		}
		List<int[]> crossings = new ArrayList<>();
		for (Poi poi : city.data().pois()) {
			if (poi.kind() == PoiKind.CROSSING && Math.hypot(poi.blockX() - front.x(), poi.blockZ() - front.z()) < Patente.FAR + 20) {
				crossings.add(new int[] {poi.blockX(), poi.blockZ()});
			}
		}
		Guida g = new Guida(p.getUUID(), v, new Patente.Prova(route, exam), c, level.getGameTime(), crossings);
		if (kind == VehicleType.MOTORINO && p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
			p.setItemSlot(EquipmentSlot.HEAD, helmet());
			g.helmet = true;
		}
		DRIVES.put(p.getUUID(), g);
		p.startRiding(v);
		if (exam) {
			keep(p, new Licenze(l.am(), l.b(), l.enrolled(), l.theory(), l.lessons(), l.attempts() + 1, l.quizDay()));
		}
		p.sendSystemMessage(Component.translatable(exam ? "trapani_mafia.patente.via_esame" : "trapani_mafia.patente.via_guida", route.size(), route.get(1).street())
				.withStyle(ChatFormatting.AQUA));
		return new DialogueOptions.Reply(say(exam ? "trapani_mafia.patente.dice.esame" : "trapani_mafia.patente.dice.guida", r(c)), true);
	}

	private static String r(Patente.Categoria c) {
		return c == Patente.Categoria.B ? "B" : "AM";
	}

	/** The white helmet of the school, lent for the moped and taken back after. */
	private static ItemStack helmet() {
		ItemStack h = new ItemStack(Items.LEATHER_HELMET);
		h.set(DataComponents.DYED_COLOR, new DyedItemColor(0xF2F2EE));
		h.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.patente.casco"));
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("autoscuola", true);
		h.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return h;
	}

	/** Whether a vehicle is the one of a drive under way. */
	static boolean active(VehicleEntity v) {
		for (Guida g : DRIVES.values()) {
			if (g.vehicle == v) {
				return true;
			}
		}
		return false;
	}

	/** Whether a player may get into the school vehicle: only the one whose drive it is. */
	static boolean mayRide(net.minecraft.world.entity.player.Player p, VehicleEntity v) {
		Guida g = DRIVES.get(p.getUUID());
		return g != null && g.vehicle == v;
	}

	/** The school vehicle ran into somebody: whoever drives has failed. */
	static void pedestrian(VehicleEntity v) {
		for (Guida g : DRIVES.values()) {
			if (g.vehicle == v) {
				g.prova.fault(Patente.Errore.PEDONE);
			}
		}
	}

	private static void tick(MinecraftServer server) {
		for (Guida g : List.copyOf(DRIVES.values())) {
			ServerPlayer p = server.getPlayerList().getPlayer(g.player);
			VehicleEntity v = g.vehicle;
			if (p == null || v.isRemoved()) {
				DRIVES.remove(g.player);
				if (!v.isRemoved()) {
					v.discard();
				}
				continue;
			}
			ServerLevel level = (ServerLevel) v.level();
			long now = level.getGameTime();
			if (!v.hasPassenger(p)) {
				g.prova.fault(Patente.Errore.SCESO);
			} else if (now - g.started > Patente.SECONDS * 20L) {
				g.prova.fault(Patente.Errore.TEMPO);
			} else {
				watch(p, g, v, now);
			}
			if (g.prova.over()) {
				end(server, g, p, null);
			} else if (now % 10 == 0) {
				show(p, g, v, level);
			}
		}
	}

	/** What the examiner sees in a tick: the stop reached, the STOP respected, the crossings, the pavement, the knocks. */
	private static void watch(ServerPlayer p, Guida g, VehicleEntity v, long now) {
		Patente.Tappa t = g.prova.next();
		if (t == null) {
			return;
		}
		double speed = v.passo(), kmh = Patente.kmh(speed);
		double d = Math.hypot(v.getX() - t.x() - 0.5, v.getZ() - t.z() - 0.5);
		if (t.stop()) {
			if (d < STOP_RADIUS) {
				g.inStop = true;
				g.still = speed < 0.02 ? g.still + 1 : 0;
				if (g.still >= STOP_TICKS) {
					g.prova.reached();
					g.inStop = false;
					g.still = 0;
					tell(p, g, "trapani_mafia.patente.istruttore.stop_bene");
				}
			} else if (g.inStop && d > STOP_RADIUS + 3) {
				g.inStop = false;
				fault(p, g, Patente.Errore.STOP, now, 0);
				g.prova.reached();
			}
		} else if (d < (t.last() ? REACHED + 1 : REACHED)) {
			g.prova.reached();
			if (!t.last()) {
				tell(p, g, "trapani_mafia.patente.istruttore.tappa");
			}
		}
		for (int k = 0; k < g.crossings.size(); k++) {
			int[] c = g.crossings.get(k);
			if (kmh > Patente.CROSSING_KMH && !g.crossed.contains(k) && Math.hypot(v.getX() - c[0] - 0.5, v.getZ() - c[1] - 0.5) < Patente.CROSSING_RADIUS) {
				g.crossed.add(k);
				fault(p, g, Patente.Errore.STRISCE, now, 0);
			}
		}
		BlockPos under = BlockPos.containing(v.getX(), v.getY() - 0.2, v.getZ());
		String block = BuiltInRegistries.BLOCK.getKey(v.level().getBlockState(under).getBlock()).getPath();
		if (speed > 0.05 && (block.contains("marciapiede") || block.contains("cordolo"))) {
			fault(p, g, Patente.Errore.MARCIAPIEDE, now, 60);
		}
		if (v.horizontalCollision && speed > 0.1) {
			fault(p, g, Patente.Errore.URTO, now, 40);
		}
	}

	private static void fault(ServerPlayer p, Guida g, Patente.Errore e, long now, int every) {
		Long before = g.last.get(e);
		if (every > 0 && before != null && now - before < every) {
			return;
		}
		g.last.put(e, now);
		g.prova.fault(e);
		String key = "trapani_mafia.patente.errore." + e.name().toLowerCase(java.util.Locale.ROOT);
		p.sendSystemMessage(g.prova.exam() ? Component.translatable("trapani_mafia.patente.esaminatore", Component.translatable(key), g.prova.points()).withStyle(ChatFormatting.GOLD)
				: Component.translatable("trapani_mafia.patente.istruttore", Component.translatable(key)).withStyle(ChatFormatting.YELLOW));
	}

	private static void tell(ServerPlayer p, Guida g, String key) {
		p.sendSystemMessage(Component.translatable("trapani_mafia.patente.istruttore", Component.translatable(key)).withStyle(ChatFormatting.AQUA));
	}

	/** Where the next stop is: a column of light over it, and in the bar the street, the distance and which way. */
	private static void show(ServerPlayer p, Guida g, VehicleEntity v, ServerLevel level) {
		Patente.Tappa t = g.prova.next();
		if (t == null) {
			return;
		}
		double y = CityTerrain.surfaceY(level, t.x() + 0.5, t.z() + 0.5);
		for (int k = 0; k < 4; k++) {
			level.sendParticles(p, t.stop() ? ParticleTypes.FLAME : ParticleTypes.END_ROD, true, false, t.x() + 0.5, y + 0.6 + k * 0.8, t.z() + 0.5, 2, 0.08, 0.3, 0.08, 0.0);
		}
		double dx = t.x() + 0.5 - v.getX(), dz = t.z() + 0.5 - v.getZ();
		double bearing = Math.toDegrees(Math.atan2(-dx, dz)) - v.getYRot();
		String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
		String arrow = arrows[(int) Math.floorMod(Math.round(bearing / 45.0), 8L)];
		Component bar = Component.translatable(t.last() ? "trapani_mafia.patente.barra_ritorno" : t.stop() ? "trapani_mafia.patente.barra_stop" : "trapani_mafia.patente.barra",
				g.prova.reachedCount() + 1, g.prova.stops().size(), t.street(), (int) Math.round(Math.hypot(dx, dz)), arrow);
		if (g.prova.exam()) {
			bar = bar.copy().append(Component.translatable("trapani_mafia.patente.barra_punti", g.prova.points(), Patente.FAIL_AT));
		}
		p.sendOverlayMessage(bar);
	}

	/** The end of a drive: out of the vehicle, which the instructor takes back, and what came of it. */
	private static void end(MinecraftServer server, Guida g, ServerPlayer p, String why) {
		DRIVES.remove(g.player);
		VehicleEntity v = g.vehicle;
		if (p.getVehicle() == v) {
			p.stopRiding();
		}
		if (!v.isRemoved()) {
			((ServerLevel) v.level()).sendParticles(ParticleTypes.POOF, v.getX(), v.getY() + 0.6, v.getZ(), 12, 0.6, 0.3, 0.6, 0.02);
			v.discard();
		}
		if (g.helmet) {
			ItemStack head = p.getItemBySlot(EquipmentSlot.HEAD);
			if (head.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr("autoscuola", false)) {
				p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
			}
		}
		if (why != null) {
			return;
		}
		Licenze l = licences(p);
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Patente.Prova prova = g.prova;
		if (!prova.exam()) {
			if (prova.passed()) {
				keep(p, new Licenze(l.am(), l.b(), l.enrolled(), l.theory(), l.lessons() + 1, l.attempts(), l.quizDay()));
				p.sendSystemMessage(Component.translatable("trapani_mafia.patente.guida_finita", l.lessons() + 1, Patente.rule(g.category).lessons()).withStyle(ChatFormatting.GREEN));
			} else {
				p.sendSystemMessage(Component.translatable("trapani_mafia.patente.guida_interrotta").withStyle(ChatFormatting.GOLD));
			}
			return;
		}
		if (prova.passed()) {
			boolean b = g.category == Patente.Categoria.B;
			keep(p, new Licenze(l.am() || !b, l.b() || b, "", -1, 0, 0, -1));
			ItemStack card = new ItemStack(PATENTE);
			Licenze now = licences(p);
			String cats = String.join(", ", now.held().stream().map(Enum::name).toList());
			card.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.patente_guida.di", p.getName().getString()).withStyle(ChatFormatting.GRAY),
					Component.translatable("item.trapani_mafia.patente_guida.categorie", cats).withStyle(ChatFormatting.GRAY),
					Component.translatable("item.trapani_mafia.patente_guida.rilascio", String.valueOf(day + 1)).withStyle(ChatFormatting.DARK_GRAY))));
			give(p, card);
			p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.0f);
			p.sendSystemMessage(Component.translatable("trapani_mafia.patente.promosso", r(g.category), prova.points()).withStyle(ChatFormatting.GREEN));
			return;
		}
		List<String> faults = prova.faults().stream().map(e -> ModLang.text(ModLang.code(p), "trapani_mafia.patente.errore." + e.name().toLowerCase(java.util.Locale.ROOT))).toList();
		boolean lapsed = l.attempts() >= Patente.ATTEMPTS;
		if (lapsed) {
			keep(p, new Licenze(l.am(), l.b(), l.enrolled(), -1, l.lessons(), 0, l.quizDay()));
		}
		p.sendSystemMessage(Component.translatable(lapsed ? "trapani_mafia.patente.respinto_scaduto" : "trapani_mafia.patente.respinto", String.join("; ", faults),
				Patente.ATTEMPTS - l.attempts()).withStyle(ChatFormatting.RED));
	}
}
