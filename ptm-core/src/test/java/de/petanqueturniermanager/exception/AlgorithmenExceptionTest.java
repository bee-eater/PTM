package de.petanqueturniermanager.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AlgorithmenExceptionTest {

	@Test
	void technischerFehler_hatKeinenTextSchluessel() {
		var fehler = new AlgorithmenException("Invariante verletzt");

		assertThat(fehler.getMessage()).isEqualTo("Invariante verletzt");
		assertThat(fehler.getTextSchluessel()).isEmpty();
		assertThat(fehler.getArgumente()).isEmpty();
	}

	@Test
	void mitTextSchluessel_liefertSchluesselUndArgumenteAlsText() {
		var fehler = AlgorithmenException.mitTextSchluessel("error.algorithmus.knotenlimit", 3, 50_000, "x");

		assertThat(fehler.getTextSchluessel()).contains("error.algorithmus.knotenlimit");
		assertThat(fehler.getArgumente()).containsExactly("3", "50000", "x");
	}

	@Test
	void mitTextSchluessel_technischeMeldungEnthaeltSchluesselUndArgumente() {
		var fehler = AlgorithmenException.mitTextSchluessel("error.algorithmus.spieleranzahl.doublette", 7);

		assertThat(fehler.getMessage()).isEqualTo("error.algorithmus.spieleranzahl.doublette [7]");
	}

	@Test
	void getArgumente_liefertKopie() {
		var fehler = AlgorithmenException.mitTextSchluessel("error.algorithmus.spieler.vorhanden", 5);

		fehler.getArgumente()[0] = "verändert";

		assertThat(fehler.getArgumente()).containsExactly("5");
	}
}
