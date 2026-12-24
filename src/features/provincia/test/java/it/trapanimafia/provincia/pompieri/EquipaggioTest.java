package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.provincia.pompieri.Equipaggio.Membro;
import it.trapanimafia.provincia.pompieri.Equipaggio.Ruolo;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Several players on one pumper (phase 26 [VF-49]). */
class EquipaggioTest {
	private static Membro uno(int n, int rank) {
		return new Membro(new UUID(26, n), "G" + n, rank);
	}

	/** Every role has somebody, or somebody of the station in their place. */
	@Test
	void everyRoleIsFilled() {
		SplittableRandom rng = new SplittableRandom(49);
		for (int round = 0; round < 2_000; round++) {
			List<Membro> aboard = new ArrayList<>();
			for (int k = 0; k < 1 + rng.nextInt(Equipaggio.SEDILI); k++) {
				aboard.add(uno(k, rng.nextInt(7)));
			}
			Map<UUID, Ruolo> roles = Equipaggio.ruoli(aboard);
			assertEquals(aboard.size(), roles.size());
			assertEquals(Ruolo.AUTISTA, roles.get(aboard.getFirst().chi()));
			assertEquals(1, Collections.frequency(roles.values(), Ruolo.AUTISTA));
			assertTrue(Collections.frequency(roles.values(), Ruolo.CAPO) <= 1);
			Membro chief = Equipaggio.capo(aboard);
			if (chief != null) {
				assertTrue(aboard.stream().noneMatch(m -> Equipaggio.guida(m.grado()) && m.grado() > chief.grado()), "nobody aboard is higher");
				assertTrue(roles.get(chief.chi()) == Ruolo.CAPO || chief == aboard.getFirst());
			} else {
				assertTrue(aboard.stream().noneMatch(m -> Equipaggio.guida(m.grado())), "one of the station is in charge");
			}
			assertTrue(Equipaggio.colleghi(aboard.size()) >= 1 && aboard.size() + Equipaggio.colleghi(aboard.size()) >= Equipaggio.UOMINI);
			for (String[] line : Equipaggio.appello(aboard)) {
				PagineScritte.testo(Component.translatable(Pompieri.K + "turno.ruolo." + line[0], line[1]));
			}
			Membro next = Equipaggio.sostituto(aboard);
			assertEquals(aboard.size() > 1, next != null, "somebody takes the wheel, if there is anybody");
		}
		// between equals it is not the driver who is in charge
		assertEquals(Ruolo.CAPO, Equipaggio.ruoli(List.of(uno(0, 1), uno(1, 1))).get(new UUID(26, 1)));
		assertEquals(Ruolo.VIGILE, Equipaggio.ruoli(List.of(uno(0, 5), uno(1, 1))).get(new UUID(26, 1)));
		assertNull(Equipaggio.capo(List.of(uno(0, 0), uno(1, 3))), "a fireman of some years is not yet a leader");
	}

	@Test
	void howHighSomebodyIs() {
		assertEquals(0, Equipaggio.grado(null, null));
		assertEquals(0, Equipaggio.grado(new Volontario(4, 1, 3), Carriera.NIENTE));
		assertEquals(1, Equipaggio.grado(new Volontario(4, 1, 13), Carriera.NIENTE));
		int last = 1;
		for (Carriera.Grado g : Carriera.Grado.values()) {
			int now = Equipaggio.grado(new Volontario(4, 1, 13), new Carriera(Carriera.Passo.SERVIZIO, 0, 0, 0, 0, 0, 0, 4, 0, g, 0, 0, 0, 0, 0));
			assertTrue(now > last);
			assertEquals(g.capo(), Equipaggio.guida(now), g.name());
			last = now;
		}
		for (String key : new String[] {"ospite", "equipaggio", "ruolo.capo_sede", "guida_tu"}) {
			PagineScritte.testo(Component.translatable(Pompieri.K + "turno." + key));
		}
		PagineScritte.testo(Component.translatable(Pompieri.K + "turno.ruolo.colleghi", 3));
	}
}
