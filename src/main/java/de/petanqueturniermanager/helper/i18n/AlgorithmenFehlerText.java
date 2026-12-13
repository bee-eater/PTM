package de.petanqueturniermanager.helper.i18n;

import de.petanqueturniermanager.exception.AlgorithmenException;

/**
 * Liefert den Anzeigetext eines Fehlers aus dem Algorithmen-Kern ({@code ptm-core}).
 * <p>
 * Der Kern übersetzt nicht selbst, sondern übergibt einen Übersetzungsschlüssel samt Argumenten.
 * Hier wird der Schlüssel mit den Übersetzungen der Extension aufgelöst. Ein Fehler ohne
 * Schlüssel (verletzte interne Invariante) behält seinen technischen Text.
 */
public final class AlgorithmenFehlerText {

	private AlgorithmenFehlerText() {
	}

	public static String von(AlgorithmenException fehler) {
		return fehler.getTextSchluessel()
				.map(schluessel -> I18n.get(schluessel, fehler.getArgumente()))
				.orElseGet(fehler::getMessage);
	}
}
