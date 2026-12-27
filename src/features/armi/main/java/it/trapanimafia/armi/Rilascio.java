package it.trapanimafia.armi;

import it.trapanimafia.armi.Associazioni.Quale;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The mornings on which rabbits are let go (phase 29 [AR-42]): some crates in the grass, some members about; one opens them slowly, one after the other, and whoever is in them runs. Server thread.
 */
final class Rilascio {
	private static final Oggi FATTO = new Oggi("armi_rilascio");
	/** Which of the crates are open, and of which day. */
	private static final Set<Integer> APERTE = new HashSet<>();
	private static long giorno = Long.MIN_VALUE;

	private Rilascio() {
	}

	static void clear() {
		APERTE.clear();
		giorno = Long.MIN_VALUE;
	}

	private static int casse() {
		return Associazioni.parte("rilascio").get("casse").getAsInt();
	}

	/** Where the k-th crate is: in a short row in the grass. */
	static int[] cassa(long day, int k) {
		Uscite.Meta m = Associazioni.dove(day);
		return new int[] {m.postaX() + 3 * k - 4, m.postaZ() + (k % 2 == 0 ? 0 : 1)};
	}

	private static SetUps.SetUp cosa(long day, int k, boolean open) {
		int[] at = cassa(day, k);
		double from = Associazioni.parte("rilascio").get("dalle").getAsDouble() - 0.6, to = Associazioni.parte("rilascio").get("alle").getAsDouble() + 1;
		return new SetUps.SetUp("rilascio/" + k + (open ? "/aperta" : ""), at[0], at[1], from, to, () -> new Pieces().add(open ? "cassa_lancio_aperta" : "cassa_lancio", at[0], CityTerrain.standY(at[0], at[1]), at[1], 2).blocks()).vicino(2);
	}

	/** The crates of a morning, all shut. */
	static List<SetUps.SetUp> cose(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k = 0; Associazioni.rilascio(day) && k < casse(); k++) {
			out.add(cosa(day, k, false));
		}
		return out;
	}

	static void register() {
		SetUps.register((long day) -> Parte.CACCIA.acceso() ? cose(day) : List.of());
		Usi.on((p, city, pos, state) -> apre(p, city, pos), "cassa_lancio");
	}

	private static boolean apre(ServerPlayer p, ServerLevel city, BlockPos pos) {
		long day = Carte.giorno(p);
		if (!Associazioni.rilascio(day, Carte.ora(p))) {
			return false;
		}
		int which = -1;
		for (int k = 0; k < casse(); k++) {
			BlockPos at = SetUps.dove("rilascio/" + k);
			if (at != null && at.distManhattan(pos) <= 1 && !APERTE.contains(k)) {
				which = k;
			}
		}
		if (which < 0) {
			return false;
		}
		APERTE.add(which);
		SetUps.toglie("rilascio/" + which);
		SetUps.add(cosa(day, which, true));
		city.playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.9f, 0.8f);
		// away from who has opened it, into the grass
		double dx = pos.getX() + 0.5 - p.getX(), dz = pos.getZ() + 0.5 - p.getZ(), n = Math.max(0.5, Math.hypot(dx, dz));
		Selvatici.spinge(city, "coniglio", Associazioni.parte("rilascio").get("conigli").getAsInt() + which % 2, pos.getX() + 0.5 + dx / n * 1.6, pos.getZ() + 0.5 + dz / n * 1.6, pos.getX() + dx / n * 46, pos.getZ() + dz / n * 46);
		int left = casse() - APERTE.size();
		p.sendOverlayMessage(Associazioni.t(left > 0 ? "rilascio.restano" : "rilascio.finite", left).copy().withStyle(ChatFormatting.GREEN));
		Socio s = Carte.socio(p);
		if (left == 0 && s.di(Quale.ALBA, day) && FATTO.getOrDefault(p.getUUID(), -1L) != day) {
			FATTO.put(p.getUUID(), day);
			Carte.salva(p, s.rilascia());
			Sedi.stima(p, 1);
			p.sendSystemMessage(Associazioni.t("rilascio.grazie").copy().withStyle(ChatFormatting.GREEN));
		}
		return true;
	}

	static void tick(ServerLevel city, long day, double hour) {
		if (giorno != day) {
			giorno = day;
			APERTE.clear();
		}
		if (!Associazioni.rilascio(day, hour)) {
			return;
		}
		Uscite.Meta m = Associazioni.dove(day);
		if (CityRepository.ready(m.postaX(), m.postaZ()) == null || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - m.postaX(), p.getZ() - m.postaZ()) < 90)) {
			return;
		}
		for (int k = 0; k < 3; k++) {
			int x = m.postaX() - 3 + 4 * k, z = m.postaZ() - 4 - k % 2;
			Custodi.tiene(city, "sede/rilascio/" + k, 9_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 34 && r.identity().age() <= 72, x, CityTerrain.standY(x, z), z, 2, Abito.CACCIATORE, Accessorio.COPPOLA, k == 1 ? Accessorio.TACCUINO : null, k == 0 ? Gesto.BRACCIA_CONSERTE : null);
		}
	}
}
