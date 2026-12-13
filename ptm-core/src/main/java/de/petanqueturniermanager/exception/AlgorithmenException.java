package de.petanqueturniermanager.exception;

import java.util.Arrays;
import java.util.Optional;

/**
 * Fehler eines Kernalgorithmus (Paarung, Auslosung, Validierung).
 * <p>
 * Der Kern übersetzt keine Texte selbst: Eine für den Anwender bestimmte Meldung wird über
 * {@link #mitTextSchluessel(String, Object...)} als Übersetzungsschlüssel samt Argumenten
 * übergeben. Die jeweilige Anwendung (LibreOffice-Extension, Web-Version) löst den Schlüssel
 * mit ihren eigenen Übersetzungen auf. {@link #getMessage()} liefert dann nur einen technischen
 * Text für das Log.
 * <p>
 * Erstellung : 01.09.2017 / Michael Massee
 */
@SuppressWarnings("serial")
public class AlgorithmenException extends Exception {

	private final String textSchluessel;
	private final String[] argumente;

	/**
	 * Fehler mit rein technischem Text, ohne Übersetzung (z.&nbsp;B. verletzte interne Invarianten).
	 */
	public AlgorithmenException(String technischeMeldung) {
		this(technischeMeldung, null, new String[0]);
	}

	private AlgorithmenException(String technischeMeldung, String textSchluessel, String[] argumente) {
		super(technischeMeldung);
		this.textSchluessel = textSchluessel;
		this.argumente = argumente;
	}

	/**
	 * Fehler mit einer für den Anwender bestimmten, zu übersetzenden Meldung.
	 *
	 * @param textSchluessel Schlüssel der Übersetzung, z.&nbsp;B. {@code error.algorithmus.keine.triplette}
	 * @param argumente      Werte für die Platzhalter {@code {0}}, {@code {1}}, … der Übersetzung
	 */
	public static AlgorithmenException mitTextSchluessel(String textSchluessel, Object... argumente) {
		String[] argumenteAlsText = Arrays.stream(argumente).map(String::valueOf).toArray(String[]::new);
		String technischeMeldung = textSchluessel + " " + Arrays.toString(argumenteAlsText);
		return new AlgorithmenException(technischeMeldung, textSchluessel, argumenteAlsText);
	}

	/**
	 * @return Übersetzungsschlüssel, leer bei einem rein technischen Fehler
	 */
	public Optional<String> getTextSchluessel() {
		return Optional.ofNullable(textSchluessel);
	}

	/**
	 * @return Argumente für die Platzhalter der Übersetzung, als Text
	 */
	public Object[] getArgumente() {
		return argumente.clone();
	}
}
