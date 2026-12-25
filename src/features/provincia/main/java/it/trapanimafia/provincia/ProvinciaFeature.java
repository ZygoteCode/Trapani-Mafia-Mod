package it.trapanimafia.provincia;

import net.fabricmc.api.ModInitializer;

/** The province that lives (phase 20): the comuni, who runs them, their roads, their problems, day by day. The last of the features. */
public final class ProvinciaFeature implements ModInitializer {
	@Override
	public void onInitialize() {
		ProvinciaServer.register();
		Compaesani.register();
		RadioFicodindia.register();
		ChiusureInStrada.register();
		AsfaltoConsumato.register();
		Allagamenti.register();
		Sacchi.register();
		Guadi.register();
		AllerteMeteo.register();
		AcquaInPaese.register();
		GiroAutobotte.register();
		CaseVuote.register();
		OpereInStrada.register();
		AulaConsiliare.register();
		it.trapanimafia.residents.sim.Paesani.riservate = CaseAntiche::riservate;
		CantieriEuro.register();
		Listino.register();
		PrezziEFatti.register();
		Partiti.register();
		Servizi.register();
		Scuolabus.register();
		ScuolaInStrada.register();
		Commissioni.register();
		Isole.register();
		PescaEgadi.register();
		Navetta.register();
		AlMare.register();
		Opifici.register();
		Officine.register();
		Anticorpi.register();
		Affiliati.register();
		Cronoscalata.register();
		it.trapanimafia.provincia.giornate.Giornate.register();
		Conferimento.register();
		Raccolta.register();
		BancoMercato.register();
		Marmo.register();
		it.trapanimafia.provincia.cava.Cava.register();
		RitornoInPorto.register();
		Partita.register();
		Sagre.register();
		Municipio.register();
		it.trapanimafia.provincia.politica.Politica.register();
		it.trapanimafia.provincia.politica.Urne.register();
		it.trapanimafia.provincia.politica.Partecipazione.register();
		it.trapanimafia.provincia.politica.SindacoInGiro.register();
		it.trapanimafia.provincia.politica.Scrivania.register();
		it.trapanimafia.provincia.attrezzi.Attrezzi.register();
		it.trapanimafia.provincia.orto.Orti.register();
		it.trapanimafia.provincia.podere.Terreni.register();
		it.trapanimafia.provincia.impresa.Imprese.register();
		it.trapanimafia.provincia.usura.Usure.register();
		it.trapanimafia.provincia.gozzo.Gozzi.register();
		it.trapanimafia.provincia.corallo.Gioielli.register();
		it.trapanimafia.provincia.fiera.Fiere.register();
		it.trapanimafia.provincia.fiera.Camera.register();
		it.trapanimafia.provincia.ritrovata.Bilancio.register();
		Associazioni.register();
		it.trapanimafia.provincia.fuoco.Fuochi.register();
		it.trapanimafia.provincia.pompieri.Pompieri.register();
		it.trapanimafia.provincia.prevenzione.Prevenzione.register();
	}
}
