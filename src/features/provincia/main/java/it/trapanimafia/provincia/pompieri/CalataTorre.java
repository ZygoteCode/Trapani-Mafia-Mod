package it.trapanimafia.provincia.pompieri;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.provincia.pompieri.Calata.Fatto;
import it.trapanimafia.provincia.pompieri.Calata.Tappa;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The drill with the rope at the tower of Milo (phase 26 [VF-42]): the harness on the top, two ropes that are really climbed down, the dummy, the mark. For who has done the course. Server thread. */
public final class CalataTorre {
	private static final String K = Pompieri.K + "calata.";
	private static final Map<UUID, Calata> IN_CORSO = new HashMap<>();
	private static final double LONTANO = 60;
	private static DelMondo<Map<String, Integer>> voti;

	private CalataTorre() {
	}

	static void clear() {
		IN_CORSO.clear();
	}

	static void register() {
		voti = new DelMondo<>("vvf_calata", Codec.unboundedMap(Codec.STRING, Codec.INT), Map.of());
		SetUps.register((long day) -> cose());
		Usi.on((p, city, pos, state) -> {
			if (Math.hypot(pos.getX() - Calata.IMBRACO[0], pos.getZ() - Calata.IMBRACO[1]) > 2) {
				return false;
			}
			imbraco(p, city);
			return true;
		}, "imbraco_corda");
		Usi.on((p, city, pos, state) -> {
			Calata c = IN_CORSO.get(p.getUUID());
			if (c == null || !c.aggancia(p.getX(), p.getY(), p.getZ())) {
				p.sendOverlayMessage(Component.translatable(K + "manichino"));
				return true;
			}
			SetUps.toglie("vvf/calata/manichino");
			city.playSound(null, pos, SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 1f, 1f);
			p.sendOverlayMessage(Component.translatable(K + "fatto.agganciato").withStyle(ChatFormatting.GREEN));
			TurnoVolontario.meta(p, Calata.BASSA[0], Calata.BASSA[1], K + "meta.terra");
			return true;
		}, "manichino_appeso");
		Pagine.register("vvf_calata", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Calata c = IN_CORSO.get(p.getUUID());
				return c == null || c.tappa() != Tappa.IMBRACO ? Pagina.VUOTA : domanda(c.domanda());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Calata c = IN_CORSO.get(p.getUUID());
				if (c == null || c.tappa() != Tappa.IMBRACO || action.length() != 1 || action.charAt(0) < '0' || action.charAt(0) >= '0' + Calata.RISPOSTE) {
					return;
				}
				int asked = c.domanda();
				boolean right = c.risponde(action.charAt(0) - '0');
				p.sendSystemMessage(Component.translatable(K + (right ? "si." : "no.") + asked).withStyle(right ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
				if (c.tappa() == Tappa.TETTO) {
					p.sendSystemMessage(Component.translatable(K + "vai").withStyle(ChatFormatting.AQUA));
					p.level().playSound(null, p.blockPosition(), PersonaggiFeature.FISCHIETTO, SoundSource.PLAYERS, 1f, 1f);
					TurnoVolontario.meta(p, Calata.ALTA[0], Calata.ALTA[1], K + "meta.tetto");
				}
			}
		});
	}

	/** Pure. */
	static Pagina domanda(int k) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).piccolo(Component.translatable(K + "numero", k + 1, Calata.GIUSTE.size())).testo(Component.translatable(K + "domanda." + k));
		for (int a = 0; a < Calata.RISPOSTE; a++) {
			w.tasto(Component.translatable(K + "domanda." + k + "." + a), "vvf_calata:" + a);
		}
		return w.pagina("vvf_calata");
	}

	/** The harness, the two ropes against their walls, who hangs there. */
	public static List<SetUps.SetUp> cose() {
		List<SetUps.SetUp> out = new ArrayList<>();
		out.add(new SetUps.SetUp("vvf/calata/imbraco", Calata.IMBRACO[0], Calata.IMBRACO[1], 0, 24, () -> new Pieces().add("imbraco_corda", Calata.IMBRACO[0], Calata.CIMA, Calata.IMBRACO[1], 0).blocks()));
		out.add(new SetUps.SetUp("vvf/calata/alta", Calata.ALTA[0], Calata.ALTA[1], 0, 24, () -> corda(Calata.ALTA, Calata.TETTO, Calata.CIMA + 1).blocks()));
		out.add(new SetUps.SetUp("vvf/calata/bassa", Calata.BASSA[0], Calata.BASSA[1], 0, 24, () -> corda(Calata.BASSA, Calata.CORTE, Calata.TETTO).blocks()));
		out.add(manichino());
		return out;
	}

	private static Pieces corda(int[] at, int from, int to) {
		Pieces p = new Pieces();
		for (int y = from; y <= to; y++) {
			p.add("corda_torre", at[0], y, at[1], 2);
		}
		return p;
	}

	private static SetUps.SetUp manichino() {
		return new SetUps.SetUp("vvf/calata/manichino", Calata.BASSA[0] - 1, Calata.BASSA[1], 0, 24, () -> new Pieces().add("manichino_appeso", Calata.BASSA[0] - 1, Calata.APPESO, Calata.BASSA[1], 2).blocks());
	}

	/** The harness is put on: for who has done the course, one at a time, by day. */
	private static void imbraco(ServerPlayer p, ServerLevel city) {
		double hour = CityCalendar.hour(city.getOverworldClockTime());
		String why = !Pompieri.volontario(p) && !Carriere.di(p).inServizio() ? "corso" : hour < 8 || hour >= 19 ? "ora" : CampoProve.corre(p) || !IN_CORSO.isEmpty() && !IN_CORSO.containsKey(p.getUUID()) ? "occupato" : null;
		if (why != null) {
			p.sendOverlayMessage(Component.translatable(K + "no." + why).withStyle(ChatFormatting.GRAY));
			return;
		}
		SetUps.toglie("vvf/calata/salvo");
		SetUps.add(manichino());
		IN_CORSO.put(p.getUUID(), new Calata());
		Pagine.mostra(p, "vvf_calata:");
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now) {
		for (Map.Entry<UUID, Calata> e : Map.copyOf(IN_CORSO).entrySet()) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Calata c = e.getValue();
			if (p == null || p.level() != city || Math.hypot(p.getX() - Calata.ALTA[0], p.getZ() - Calata.ALTA[1]) > LONTANO || c.tardi() || p.getAbilities().flying) {
				IN_CORSO.remove(e.getKey());
				SetUps.add(manichino());
				if (p != null) {
					TurnoVolontario.meta(p, 0, 0, "");
					p.sendSystemMessage(Component.translatable(K + "lasciato").withStyle(ChatFormatting.GRAY));
				}
				continue;
			}
			if (c.tappa() != Tappa.IMBRACO) {
				p.fallDistance = 0; // the second rope holds
			}
			Fatto what = c.passo(p.getX(), p.getY(), p.getZ(), p.onGround());
			if (c.tappa() == Tappa.TERRA) {
				p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6, 1, true, false, false));
			}
			switch (what) {
				case SICURA -> {
					double[] at = c.daCapo();
					p.teleportTo(city, at[0], at[1], at[2], Set.of(), p.getYRot(), p.getXRot(), true);
					city.playSound(null, p.blockPosition(), PersonaggiFeature.FISCHIETTO, SoundSource.PLAYERS, 0.8f, 0.8f);
					p.sendSystemMessage(Component.translatable(K + "fatto.sicura").withStyle(ChatFormatting.RED));
				}
				case SUL_TETTO -> {
					p.sendOverlayMessage(Component.translatable(K + "fatto.sul_tetto").withStyle(ChatFormatting.GREEN));
					TurnoVolontario.meta(p, Calata.BASSA[0], Calata.BASSA[1], K + "meta.manichino");
				}
				case A_TERRA -> aTerra(p, city, c);
				default -> {
					if (now % 10 == 0 && c.tappa() != Tappa.IMBRACO) {
						p.sendOverlayMessage(Component.translatable(K + "adesso." + c.tappa().name().toLowerCase(java.util.Locale.ROOT)).append(Component.literal("  " + (int) c.secondi() + "\"")).withStyle(ChatFormatting.AQUA));
					}
				}
			}
		}
	}

	private static void aTerra(ServerPlayer p, ServerLevel city, Calata c) {
		IN_CORSO.remove(p.getUUID());
		TurnoVolontario.meta(p, 0, 0, "");
		SetUps.add(new SetUps.SetUp("vvf/calata/salvo", Calata.BASSA[0] - 1, Calata.BASSA[1] + 3, 0, 24, () -> new Pieces().add("manichino_percorso", Calata.BASSA[0] - 1, Calata.CORTE, Calata.BASSA[1] + 3, 0).blocks()));
		int mark = c.voto();
		p.sendSystemMessage(Component.translatable(K + "voto", mark, (int) c.secondi()).withStyle(mark >= 6 ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		p.sendSystemMessage(Component.translatable(K + "giudizio." + (mark >= 9 ? 3 : mark >= 7 ? 2 : mark >= 6 ? 1 : 0)).withStyle(ChatFormatting.GRAY));
		String name = p.getUUID().toString();
		Map<String, Integer> all = new HashMap<>(voti.di(city.getServer()));
		int before = all.getOrDefault(name, 0);
		if (mark > before) {
			all.put(name, mark);
			voti.salva(city.getServer(), Map.copyOf(all));
		}
		if (mark >= 6 && before < 6) { // the first time it goes well people get to know of it
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
		}
	}
}
