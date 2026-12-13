package de.petanqueturniermanager.helper.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import de.petanqueturniermanager.exception.AlgorithmenException;

class AlgorithmenFehlerTextTest {

	@BeforeEach
	void deutscheTexte() {
		I18n.initFuerTest(Locale.GERMAN);
	}

	@Test
	void fehlerMitTextSchluessel_wirdUebersetzt() {
		var fehler = AlgorithmenException.mitTextSchluessel("error.algorithmus.spieleranzahl.doublette", 7);

		assertThat(AlgorithmenFehlerText.von(fehler)).isEqualTo("Ungültige Spieleranzahl für Doublette-Modus: 7");
	}

	@Test
	void fehlerMitMehrerenArgumenten_setztAllePlatzhalterEin() {
		var fehler = AlgorithmenException.mitTextSchluessel("error.algorithmus.knotenlimit", 3, 50_000, 2, 5);

		assertThat(AlgorithmenFehlerText.von(fehler))
				.startsWith("Keine gültige Spielrunde für Runde 3 möglich")
				.contains("50000 × 2 Pässe × 5 Versuche");
	}

	@Test
	void technischerFehler_behaeltSeinenText() {
		var fehler = new AlgorithmenException("Ungerade Teamanzahl (3)");

		assertThat(AlgorithmenFehlerText.von(fehler)).isEqualTo("Ungerade Teamanzahl (3)");
	}
}
