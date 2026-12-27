package it.trapanimafia.forze;

import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.forze.Vernice.Esito;
import it.trapanimafia.forze.Vernice.Riparo;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A morning of the exercise with paint (phase 29 [AR-39], {@link Vernice}): from cover to cover up to the flag, a toy full of little balls in the hand, three of the other squad behind their sacks. Nobody is hurt: who is caught is stained, and
 * what they have on says how much it costs. The field with its covers is there on those mornings and on no others. Server thread.
 */
final class AllaVernice extends Lavoro {
	static final String V = "trapani_mafia.forze.vernice.";
	private static final int ARANCIO = 0xF07A1E, AZZURRO = 0x54AAE0, MASSIMO = 4_800, MACCHIE = 26;
	private static final double VEDE = 90;
	/** The last morning of each, for the sheet. */
	static final Map<UUID, Esito> ULTIMI = new HashMap<>();
	private static AllaVernice ora;
	/** What is on the field that is not of the plan, by its name; which round boards are painted; how many stains there are. */
	private static final boolean[] DIPINTE = new boolean[Vernice.TAVOLE.length];
	private static int macchieATerra;
	private static long mattina = Long.MIN_VALUE;

	/** A little ball in the air: whose it is (-1 of who plays), where it is and how it goes. */
	private static final class Palla {
		final int di;
		double[] b;
		int t;

		Palla(int of, double[] from) {
			di = of;
			b = from;
		}
	}

	private final List<Palla> volano = new ArrayList<>();
	private final boolean[] presi = new boolean[Vernice.ALTRI.length];
	private final List<double[]> via = new ArrayList<>(), dove = new ArrayList<>();
	private int palline = Vernice.PALLINE, macchie, guardati, visti, protezione;
	private long partito = -1, pronto, sporco, finito = -1;
	private boolean dato, arrivato;
	private Vec3 prima, passo = Vec3.ZERO;

	private AllaVernice(ServerPlayer who) {
		super(who, Terrequiete.x(26, 84), Terrequiete.z(26, 84), 46);
		ora = this;
		for (int k = 0; k < DIPINTE.length; k++) { // they are wiped for who comes next
			if (DIPINTE[k]) {
				DIPINTE[k] = false;
				SetUps.toglie("vernice/tavola/" + k + "/dipinta");
				SetUps.add(cosa("tavola/" + k, "sagoma_vernice", Vernice.TAVOLE[k][0], Vernice.TAVOLE[k][1]));
			}
		}
		dice(who, ChatFormatting.GRAY, "vernice");
	}

	static void clear() {
		ULTIMI.clear();
		ora = null;
		java.util.Arrays.fill(DIPINTE, false);
		macchieATerra = 0;
		mattina = Long.MIN_VALUE;
	}

	/** Somebody asks to take part: null while somebody else is on the field. */
	static AllaVernice chiede(ServerPlayer p) {
		return ora != null && ora.chi != p && InCorso.di(ora.chi) == ora ? null : new AllaVernice(p);
	}

	static boolean giorno(long day) {
		return Protezioni.esercizi(day) && Vernice.giorno(day);
	}

	static boolean aperta(long day, double hour) {
		return giorno(day) && Vernice.aperta(day, hour);
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Schizzo.TYPE, Schizzo.CODEC);
		SetUps.register((long day) -> giorno(day) ? campo() : List.of());
		Agenda.register((p, from, to, out) -> {
			for (long d = from; Protezioni.acceso() && Ferme.serve(p) && d <= to; d++) {
				if (giorno(d)) {
					out.accept(new Agenda.Impegno(d, Vernice.DALLE, Agenda.Tipo.IMPEGNO, Component.translatable(V + "agenda")));
				}
			}
		});
		Pagine.register("vernice", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Esito e = ULTIMI.get(p.getUUID());
				return e == null ? Pagina.VUOTA : PaginaCampo.vernice(e);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Pagine.chiudi(p);
				p.closeContainer();
			}
		});
	}

	// ------------------------------------------------------------------ the field

	private static SetUps.SetUp cosa(String id, String piece, int u, int v) {
		int x = Terrequiete.zona().x(u, v), z = Terrequiete.zona().z(u, v);
		return new SetUps.SetUp("vernice/" + id, x, z, Vernice.DALLE - 0.6, Vernice.ALLE + 1, () -> new Pieces().add(piece, x, Terrequiete.livello(), z, Terrequiete.zona().way(2)).blocks());
	}

	/** Everything that is put out on one of those mornings. */
	static List<SetUps.SetUp> campo() {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k = 0; k < Vernice.RIPARI.size(); k++) {
			Riparo r = Vernice.RIPARI.get(k);
			out.add(cosa("riparo/" + k, r.pezzo(), r.u(), r.v()));
		}
		for (int k = 0; k < Vernice.ALTRI.length; k++) {
			out.add(cosa("altri/" + k, "riparo_sacchi", Vernice.ALTRI[k][0], Vernice.ALTRI[k][1] - 1));
		}
		for (int k = 0; k < Vernice.TAVOLE.length; k++) {
			out.add(cosa("tavola/" + k, "sagoma_vernice", Vernice.TAVOLE[k][0], Vernice.TAVOLE[k][1]));
		}
		out.add(cosa("bandiera", "bandiera_arrivo", Vernice.BANDIERA[0], Vernice.BANDIERA[1]));
		return out;
	}

	/** One of the round boards is painted: it stays so until the end of the morning. */
	static SetUps.SetUp dipinta(int k) {
		return cosa("tavola/" + k + "/dipinta", "sagoma_vernice_colpita", Vernice.TAVOLE[k][0], Vernice.TAVOLE[k][1]);
	}

	/** Somebody of the field: who they are and what they have on, as the previews want them too. */
	private static CittadinoEntity tiene(ServerLevel city, int k, boolean caught, Gesto habit) {
		return InCampo.tiene(city, "vernice/" + k, Vernice.ALTRI[k][0], Vernice.ALTRI[k][1], 2, caught ? Abito.ESERCITAZIONE_MACCHIATA : Abito.ESERCITAZIONE, Accessorio.ELMETTO_ESERCITAZIONE, Accessorio.MARCATORE_VERNICE, habit, 18, 34);
	}

	/** Every second: who is there on those mornings. */
	static void gente(ServerLevel city, long day, double hour) {
		if (mattina != day) {
			mattina = day;
			java.util.Arrays.fill(DIPINTE, false);
			macchieATerra = 0;
		}
		double mx = Terrequiete.x(26, 84), mz = Terrequiete.z(26, 84);
		boolean busy = ora != null && InCorso.di(ora.chi) == ora;
		if (!giorno(day) || hour < Vernice.DALLE - 0.3 || hour >= Vernice.ALLE + 0.3 && !busy || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - mx, p.getZ() - mz) < VEDE)) {
			return;
		}
		InCampo.tiene(city, "arbitro", 15, 65, 0, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, Accessorio.TACCUINO, null, 34, 54);
		InCampo.tiene(city, "vernice/amico", Vernice.COMPAGNO[0], Vernice.COMPAGNO[1], 0, Abito.ESERCITAZIONE_ARANCIO, Accessorio.ELMETTO_ESERCITAZIONE, Accessorio.MARCATORE_VERNICE, busy ? Gesto.MIRA : null, 18, 34);
		for (int k = 0; k < Vernice.ALTRI.length; k++) {
			if (!busy) {
				tiene(city, k, false, k == 1 ? Gesto.BRACCIA_CONSERTE : null);
			}
		}
	}

	private static CittadinoEntity chiE(String key) {
		UUID who = Custodi.chi("campo/vernice/" + key);
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	// ------------------------------------------------------------------ the turn

	@Override
	int punti() {
		return esito().punti();
	}

	private Esito esito() {
		int boards = 0, others = 0;
		for (boolean b : DIPINTE) {
			boards += b ? 1 : 0;
		}
		for (boolean b : presi) {
			others += b ? 1 : 0;
		}
		return new Esito(boards, others, guardati == 0 ? 0 : 100 - 100 * visti / guardati, macchie, macchie == 0 ? Protezioni.di(chi, Protezioni.Caso.VERNICE) : Math.round(protezione / (float) macchie), arrivato, List.copyOf(via), List.copyOf(dove));
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (lontano() || now - da > MASSIMO) {
			return -2;
		}
		if (finito >= 0) {
			if (now - finito < 30) {
				return -1;
			}
			Esito e = esito();
			ULTIMI.put(chi.getUUID(), e);
			Pagine.mostra(chi, "vernice:");
			return e.voto();
		}
		if (!dato) {
			dato = true;
			if (!da(city)) {
				return -2;
			}
		}
		Vec3 here = chi.position();
		if (prima != null) {
			passo = here.subtract(prima).scale(0.3).add(passo.scale(0.7));
		}
		prima = here;
		double u = Terrequiete.u(here.x, here.z), v = Terrequiete.v(here.x, here.z);
		if (partito < 0) {
			return vestizione(city, now, u, v);
		}
		vola(city, now);
		altri(city, now);
		if (now % 10 == 0) {
			via.add(new double[] {u, v});
		}
		if (now % 5 == 0) {
			boolean seen = false;
			for (int k = 0; k < presi.length && !seen; k++) {
				CittadinoEntity e = presi[k] ? null : chiE(String.valueOf(k));
				seen = e != null && vede(city, e);
			}
			guardati++;
			visti += seen ? 1 : 0;
		}
		if (Math.hypot(u - Vernice.BANDIERA[0], v - Vernice.BANDIERA[1]) < 1.9) {
			arrivato = true;
			finito = now;
			city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1.2f, 1.4f);
			dice(chi, ChatFormatting.GREEN, "vernice.arrivo");
		} else if (macchie >= Vernice.FUORI) {
			finito = now;
			fischio(city);
			dice(chi, ChatFormatting.YELLOW, "vernice.fuori");
		} else if (v < 60 || u < 9 || u > 43) {
			if (now % 30 == 0) {
				chi.sendOverlayMessage(Component.translatable(V + "campo").withStyle(ChatFormatting.YELLOW));
			}
		} else if (now % 20 == 0 && now - sporco > 40) {
			Esito e = esito();
			chi.sendOverlayMessage(Component.translatable(V + "stato", palline, e.tavole(), Vernice.TAVOLE.length, e.compagni(), Vernice.ALTRI.length, macchie, e.punti()));
		}
		if (now % 8 == 0) {
			segna(city, Vernice.BANDIERA[0], Vernice.BANDIERA[1]);
		}
		return -1;
	}

	private void segna(ServerLevel city, double u, double v) {
		for (int k = 0; k < 4; k++) {
			city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, Terrequiete.x(u, v), Terrequiete.livello() + 0.4 + k * 0.6, Terrequiete.z(u, v), 1, 0.1, 0.05, 0.1, 0);
		}
	}

	private static void fischio(ServerLevel city) {
		city.playSound(null, Terrequiete.x(15, 65), Terrequiete.livello() + 1.5, Terrequiete.z(15, 65), it.trapanimafia.personaggi.PersonaggiFeature.FISCHIETTO, SoundSource.NEUTRAL, 2f, 1f);
	}

	/** Helmet and goggles first; then to the mark, and off one goes. */
	private int vestizione(ServerLevel city, long now, double u, double v) {
		boolean covered = Protezioni.addosso(chi).contains(Protezioni.ELMETTO);
		boolean there = Math.hypot(u - Vernice.PARTENZA[0], v - Vernice.PARTENZA[1]) < 1.8;
		if (now % 6 == 0 && covered) {
			segna(city, Vernice.PARTENZA[0], Vernice.PARTENZA[1]);
		}
		if (now % 20 == 0) {
			chi.sendOverlayMessage(Component.translatable(V + (covered ? "segno" : "elmetto")).withStyle(covered ? ChatFormatting.WHITE : ChatFormatting.YELLOW));
		}
		if (covered && there) {
			partito = now;
			prima = chi.position();
			fischio(city);
			int worth = Protezioni.di(chi, Protezioni.Caso.VERNICE);
			chi.sendSystemMessage(Component.translatable(V + "via", worth, Vernice.costo(worth)).withStyle(ChatFormatting.GREEN));
			CittadinoEntity friend = chiE("amico");
			if (friend != null) {
				Spoken.key(V + "dice.via").aloud(friend, 80);
			}
		}
		return -1;
	}

	private boolean da(ServerLevel city) {
		ItemStack one = new ItemStack(ForzeFeature.MARCATORE);
		if (chi.getMainHandItem().isEmpty()) {
			chi.setItemInHand(InteractionHand.MAIN_HAND, one);
		} else if (!chi.getInventory().add(one)) {
			chi.sendSystemMessage(Component.translatable(AlLancio.B + "mani").withStyle(ChatFormatting.YELLOW));
			return false;
		}
		for (String thing : new String[] {Protezioni.ELMETTO, Protezioni.GIUBBOTTO}) {
			if (!Protezioni.ha(chi, thing)) {
				Civili.dai(chi, thing);
			}
		}
		city.playSound(null, chi.blockPosition(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 0.8f, 0.9f);
		return true;
	}

	// ------------------------------------------------------------------ the others

	/** Whether one of them sees the chest of who plays: the head alone, over a row of sacks, is nothing to them. */
	private boolean vede(ServerLevel city, CittadinoEntity e) {
		Vec3 eye = new Vec3(e.getX(), e.getY() + 1.42, e.getZ()), chest = new Vec3(chi.getX(), chi.getY() + chi.getBbHeight() * 0.58, chi.getZ());
		return eye.distanceTo(chest) < 46 && city.clip(new ClipContext(eye, chest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS;
	}

	private void altri(ServerLevel city, long now) {
		boolean anyUp = false;
		for (int k = 0; k < presi.length; k++) {
			if (presi[k]) {
				if (now % 20 == 0) {
					tiene(city, k, true, Gesto.BRACCIA_CONSERTE);
				}
				continue;
			}
			int does = Vernice.fa(k, now);
			anyUp |= does > 0;
			CittadinoEntity e = chiE(String.valueOf(k));
			if (now % 20 == 0 || e != null && does != Vernice.fa(k, now - 1)) {
				e = tiene(city, k, false, does > 0 ? Gesto.MIRA : null);
			}
			if (e == null) {
				continue;
			}
			e.face(chi, 30);
			if (does == 2 && finito < 0 && vede(city, e)) {
				Vec3 from = new Vec3(e.getX(), e.getY() + 1.32, e.getZ()), to = new Vec3(chi.getX(), chi.getY() + chi.getBbHeight() * 0.58, chi.getZ());
				double time = from.distanceTo(to) / Vernice.PASSO_ALTRI, lead = 0.3 + 0.85 * city.getRandom().nextDouble();
				to = to.add(passo.x * time * lead + (city.getRandom().nextDouble() - 0.5) * 0.4, Vernice.CADE * time * time / 2 + (city.getRandom().nextDouble() - 0.5) * 0.3, passo.z * time * lead + (city.getRandom().nextDouble() - 0.5) * 0.4);
				Vec3 way = to.subtract(from).normalize().scale(Vernice.PASSO_ALTRI);
				Vec3 mouth = from.add(way.normalize().scale(0.9));
				volano.add(new Palla(k, new double[] {mouth.x, mouth.y, mouth.z, way.x, way.y, way.z}));
				city.playSound(null, e.blockPosition(), ForzeSuoni.VERNICE, SoundSource.NEUTRAL, 1.4f, 0.92f + 0.05f * k);
			}
		}
		if (!anyUp && Vernice.fa(0, now - 1) + Vernice.fa(1, now - 1) + Vernice.fa(2, now - 1) > 0) { // all of them have it down: the friend says so
			CittadinoEntity friend = chiE("amico");
			if (friend != null && now % 3 == 0) {
				Spoken.key(V + "dice.vai." + Math.floorMod(now / 3, 3L)).aloud(friend, 24);
			}
		}
	}

	// ------------------------------------------------------------------ what flies

	/** The button of the toy: a ball goes where one looks. */
	void spara(ServerLevel city) {
		long now = city.getGameTime();
		if (partito < 0 || finito >= 0 || now < pronto) {
			return;
		}
		if (palline <= 0) {
			chi.sendOverlayMessage(Component.translatable(V + "vuota").withStyle(ChatFormatting.YELLOW));
			return;
		}
		pronto = now + 6;
		palline--;
		Vec3 look = chi.getLookAngle(), from = chi.getEyePosition().add(look.scale(0.6)), way = look.scale(Vernice.PASSO);
		volano.add(new Palla(-1, new double[] {from.x, from.y - 0.08, from.z, way.x, way.y, way.z}));
		city.playSound(null, chi.blockPosition(), ForzeSuoni.VERNICE, SoundSource.PLAYERS, 1.2f, 1.04f);
	}

	private void vola(ServerLevel city, long now) {
		for (Palla p : List.copyOf(volano)) {
			double[] a = p.b, b = Vernice.passo(a);
			Vec3 from = new Vec3(a[0], a[1], a[2]), to = new Vec3(b[0], b[1], b[2]);
			int rgb = p.di < 0 ? ARANCIO : AZZURRO;
			BlockHitResult wall = city.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, chi));
			Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
			if (p.di < 0 ? mia(city, from, end) : loro(city, now, p, from, end)) {
				volano.remove(p);
				continue;
			}
			if (wall.getType() != HitResult.Type.MISS) {
				chiazza(city, wall, rgb);
				volano.remove(p);
				continue;
			}
			for (int k = 0; k < 3; k++) {
				Vec3 at = from.lerp(to, k / 3.0);
				city.sendParticles(new DustParticleOptions(rgb, 0.9f), at.x, at.y, at.z, 1, 0, 0, 0, 0);
			}
			p.b = b;
			if (++p.t > Vernice.DURATA) {
				volano.remove(p);
			}
		}
	}

	/** One of who plays: whom or what it meets on this stretch. */
	private boolean mia(ServerLevel city, Vec3 from, Vec3 to) {
		for (int k = 0; k < presi.length; k++) {
			CittadinoEntity e = chiE(String.valueOf(k));
			if (e != null && !presi[k] && e.getBoundingBox().inflate(0.22).clip(from, to).isPresent()) {
				presi[k] = true;
				schizza(city, e.getX(), e.getY() + 1.2, e.getZ(), ARANCIO);
				CitizenAccessories.part(e, Abito.ESERCITAZIONE_MACCHIATA, Accessorio.ELMETTO_ESERCITAZIONE, Accessorio.MARCATORE_VERNICE, null, Gesto.BRACCIA_CONSERTE);
				Spoken.key(V + "dice.preso." + k).aloud(e, 70);
				chi.sendOverlayMessage(Component.translatable(V + "compagno").withStyle(ChatFormatting.GREEN));
				city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
				sporco = city.getGameTime();
				return true;
			}
		}
		double v0 = Terrequiete.v(from.x, from.z), v1 = Terrequiete.v(to.x, to.z), u0 = Terrequiete.u(from.x, from.z), u1 = Terrequiete.u(to.x, to.z);
		for (int k = 0; k < Vernice.TAVOLE.length; k++) {
			double plane = Vernice.TAVOLE[k][1] - 0.05;
			if (v0 < plane && v1 >= plane) {
				double f = (plane - v0) / Math.max(1e-9, v1 - v0), u = u0 + (u1 - u0) * f, h = from.y + (to.y - from.y) * f - Terrequiete.livello();
				if (Math.abs(u - Vernice.TAVOLE[k][0]) <= Vernice.TAVOLA_MEZZA && Math.abs(h - Vernice.TAVOLA_ALTA) <= Vernice.TAVOLA_MEZZA) {
					Vec3 at = from.lerp(to, f);
					schizza(city, at.x, at.y, at.z, ARANCIO);
					if (!DIPINTE[k]) {
						DIPINTE[k] = true;
						SetUps.toglie("vernice/tavola/" + k);
						SetUps.add(dipinta(k));
						chi.sendOverlayMessage(Component.translatable(V + "tavola").withStyle(ChatFormatting.GREEN));
						city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.6f, 1f);
						sporco = city.getGameTime();
					}
					return true;
				}
			}
		}
		return false;
	}

	/** One of theirs: whether it catches who plays. */
	private boolean loro(ServerLevel city, long now, Palla p, Vec3 from, Vec3 to) {
		if (now - sporco < 24 && macchie > 0 || chi.getBoundingBox().inflate(0.06).clip(from, to).isEmpty()) {
			return false;
		}
		int worth = Protezioni.di(chi, Protezioni.Caso.VERNICE);
		macchie++;
		protezione += worth;
		sporco = now;
		dove.add(new double[] {Terrequiete.u(chi.getX(), chi.getZ()), Terrequiete.v(chi.getX(), chi.getZ())});
		schizza(city, chi.getX(), chi.getY() + chi.getBbHeight() * 0.6, chi.getZ(), AZZURRO);
		Protezioni.macchia(chi, true);
		if (ServerPlayNetworking.canSend(chi, Schizzo.TYPE)) {
			ServerPlayNetworking.send(chi, new Schizzo(AZZURRO));
		}
		chi.sendOverlayMessage(Component.translatable(V + "macchiato", Vernice.costo(worth), macchie, Vernice.FUORI).withStyle(ChatFormatting.AQUA));
		return true;
	}

	private static void schizza(ServerLevel city, double x, double y, double z, int rgb) {
		city.sendParticles(new DustParticleOptions(rgb, 1.6f), x, y, z, 26, 0.24, 0.28, 0.24, 0.02);
		city.playSound(null, x, y, z, ForzeSuoni.SCHIZZO, SoundSource.PLAYERS, 1.2f, 0.92f + city.getRandom().nextFloat() * 0.16f);
	}

	/** Where it meets the ground or a wall: a splash, and a stain that stays for the morning. */
	private static void chiazza(ServerLevel city, BlockHitResult hit, int rgb) {
		Vec3 at = hit.getLocation();
		schizza(city, at.x, at.y, at.z, rgb);
		Direction face = hit.getDirection();
		BlockPos on = hit.getBlockPos(), cell = on.relative(face);
		if (macchieATerra >= MACCHIE || face == Direction.DOWN || !city.getBlockState(on).isFaceSturdy(city, on, face) || !city.getBlockState(cell).isAir()) {
			return;
		}
		int n = macchieATerra++;
		String colour = rgb == ARANCIO ? "arancio" : "azzurra", piece = face == Direction.UP ? "macchia_" + colour : "macchia_muro_" + colour;
		int way = face == Direction.UP ? n & 3 : switch (face) {
			case NORTH -> 0;
			case EAST -> 1;
			case SOUTH -> 2;
			default -> 3;
		};
		SetUps.add(new SetUps.SetUp("vernice/macchia/" + n, cell.getX(), cell.getZ(), Vernice.DALLE - 0.6, Vernice.ALLE + 1, () -> new Pieces().add(piece, cell.getX(), cell.getY(), cell.getZ(), way).blocks()));
	}

	@Override
	void finisce(ServerLevel city) {
		if (ora == this) {
			ora = null;
		}
		volano.clear();
		Protezioni.macchia(chi, false); // they give it a rinse at the tap
		for (int k = 0; k < chi.getInventory().getContainerSize(); k++) {
			if (chi.getInventory().getItem(k).is(ForzeFeature.MARCATORE)) {
				chi.getInventory().setItem(k, ItemStack.EMPTY);
			}
		}
		for (ItemEntity e : city.getEntitiesOfClass(ItemEntity.class, new AABB(chi.blockPosition()).inflate(60), e -> e.getItem().is(ForzeFeature.MARCATORE))) {
			e.discard();
		}
	}

	/** The toy: it does something on that field, on those mornings, and nowhere else. */
	static final class Marcatore extends Item {
		Marcatore(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player who, InteractionHand hand) {
			if (who instanceof ServerPlayer p) {
				if (InCorso.di(p) instanceof AllaVernice turn) {
					turn.spara(p.level());
				} else {
					p.sendOverlayMessage(Component.translatable(V + "non_qui").withStyle(ChatFormatting.GRAY));
				}
			}
			return InteractionResult.CONSUME;
		}

		@Override
		public void inventoryTick(ItemStack stack, ServerLevel level, Entity who, EquipmentSlot slot) {
			if (who instanceof ServerPlayer p && p.tickCount % 10 == 0 && !(InCorso.di(p) instanceof AllaVernice) && !p.isCreative()) {
				stack.setCount(0);
			}
		}
	}
}
