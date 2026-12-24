package de.petanqueturniermanager.algorithmen.schweizer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import de.petanqueturniermanager.algorithmen.common.GewerteteRunde;
import de.petanqueturniermanager.algorithmen.common.GewerteteRunde.Partie;
import de.petanqueturniermanager.algorithmen.schweizer.SchweizerRundenRechner.Zweck;

/**
 * Die Auswertung der Runden für Rangliste und Auslosung ({@code 03_Schweizer.md} Kapitel 4 und 5.2).
 */
class SchweizerRundenRechnerTest {

	/** Wer gegen ein Team mit mehr Siegen gepaart war, hat hochgespielt, sein Gegner wurde heruntergelost. */
	@Test
	void vermerktHochspielenUndHerunterlosen() {
		// Runde 1: 1 und 3 gewinnen; Runde 2 paart über die Siege hinweg: 1–4 und 3–2
		var runden = List.of(runde(1, Partie.gespielt(1, 2, 13, 5), Partie.gespielt(3, 4, 13, 7)),
				runde(2, Partie.gespielt(1, 4, 13, 9), Partie.gespielt(3, 2, 8, 13)));

		var ergebnisse = jeTeam(berechne(runden, List.of(1, 2, 3, 4), Zweck.AUSLOSUNG));

		assertThat(ergebnisse.get(4).hochgespieltInRunden()).containsExactly(2);
		assertThat(ergebnisse.get(2).hochgespieltInRunden()).containsExactly(2);
		assertThat(ergebnisse.get(1).hochgespieltInRunden()).isEmpty();
		assertThat(ergebnisse.get(1).heruntergelostInRunden()).containsExactly(2);
		assertThat(ergebnisse.get(3).heruntergelostInRunden()).containsExactly(2);
	}

	@Test
	void summiertSiegePunkteUndGegner_freilosIstEinSiegMitDenEingestelltenPunkten() {
		var runden = List.of(runde(1, Partie.gespielt(1, 2, 13, 5), Partie.freilos(3)));

		var auswertung = berechne(runden, List.of(3, 2, 1, 9), Zweck.RANGLISTE);

		assertThat(auswertung.anzGewerteteRunden()).isEqualTo(1);
		assertThat(auswertung.teamsMitPartie()).containsExactlyInAnyOrder(1, 2, 3);
		assertThat(auswertung.ergebnisse()).extracting(SchweizerTeamErgebnis::teamNr).containsExactly(1, 2, 3, 9);
		var ergebnisse = jeTeam(auswertung);
		assertThat(ergebnisse.get(1)).satisfies(team -> {
			assertThat(team.siege()).isEqualTo(1);
			assertThat(team.punktedifferenz()).isEqualTo(8);
			assertThat(team.erzieltePunkte()).isEqualTo(13);
			assertThat(team.gegnerNrn()).containsExactly(2);
		});
		assertThat(ergebnisse.get(2).siege()).isZero();
		assertThat(ergebnisse.get(3)).satisfies(team -> {
			assertThat(team.siege()).isEqualTo(1);
			assertThat(team.punktedifferenz()).isEqualTo(6);
			assertThat(team.gegnerNrn()).isEmpty();
			assertThat(team.anzFreilose()).isEqualTo(1);
			assertThat(team.freilosInRunden()).containsExactly(1);
		});
		assertThat(ergebnisse.get(9).erzieltePunkte()).isZero();
	}

	@Test
	void offeneRunde_gegnerZaehltNurFuerDieAuslosung_freilosNochNichtFuerBuchholz() {
		var runden = List.of(runde(1, Partie.offen(1, 2), Partie.freilos(3)));

		var rangliste = berechne(runden, List.of(1, 2, 3), Zweck.RANGLISTE);
		var auslosung = berechne(runden, List.of(1, 2, 3), Zweck.AUSLOSUNG);

		assertThat(rangliste.anzGewerteteRunden()).isZero();
		assertThat(jeTeam(rangliste).get(1).gegnerNrn()).isEmpty();
		assertThat(jeTeam(auslosung).get(1).gegnerNrn()).containsExactly(2);
		assertThat(jeTeam(rangliste).get(3)).satisfies(team -> {
			assertThat(team.siege()).isEqualTo(1);
			assertThat(team.anzFreilose()).isZero();
			assertThat(team.freilosInRunden()).containsExactly(1);
		});
	}

	private static SchweizerAuswertung berechne(List<GewerteteRunde> runden, List<Integer> teams, Zweck zweck) {
		return SchweizerRundenRechner.berechne(runden, teams, 13, 7, zweck);
	}

	private static GewerteteRunde runde(int nr, Partie... partien) {
		return new GewerteteRunde(nr, List.of(partien));
	}

	private static Map<Integer, SchweizerTeamErgebnis> jeTeam(SchweizerAuswertung auswertung) {
		return auswertung.ergebnisse().stream()
				.collect(Collectors.toMap(SchweizerTeamErgebnis::teamNr, ergebnis -> ergebnis));
	}
}
