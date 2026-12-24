# Änderungen gegenüber dem Original

`ptm-core` ist eine geänderte Fassung von Teilen des
[Pétanque-Turnier-Managers](https://github.com/michaelmassee/Petanque-Turnier-Manager) von Michael Massee und
Mitwirkenden. Original und Änderungen stehen unter der EUPL-1.2 (`LICENSE` im Wurzelordner). Diese Liste ist der
Änderungshinweis nach Art. 5 EUPL; jede Änderung steht mit Datum auch in der Git-Historie.

| Datum | Von | Änderung |
| --- | --- | --- |
| 13.12.2026 | Marcel Krausert | Algorithmen und Modell aus der LibreOffice-Extension als eigenes Gradle-Projekt herausgelöst; der Kern übersetzt nicht mehr selbst (`AlgorithmenException` mit Textschlüssel); `KoSetzliste` aus `KoTurnierbaumSheet` herausgelöst |
| 23.12.2026 | Marcel Krausert | `MeleeAnmeldungTeamBildner`: gleiche Setzpositionen werden getrennt, solange es möglich ist |
| 23.12.2026 | Marcel Krausert | `SchweizerSystem`: möglichst wenige Paarungen über Sieggruppen, Hochspieler geschont; neu `MinimalkostenPaarung` und `GewichtetesMatching` |
| 24.12.2026 | Marcel Krausert | Neu, nach Klassen der Extension und ohne Tabellenblatt: `SchweizerRundenRechner` (`SchweizerRundenLeser`), `FormuleXWertung` (`FormuleXRanglisteSheet`), `KaskadenVerteilung` (`KaskadeRundenErgebnisLeser`), `JgjWertung` (`JGJRanglisteRechner`), `JgjSpielplan` (`JGJGruppenAufteiler`), `PouleAufteilung` (`PouleSeedingService`); dazu `GewerteteRunde` |
