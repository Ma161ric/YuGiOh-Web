# Kartenduell

Ein Kartenspiel für eine oder zwei Personen, geschrieben in Scala 3 und mit Scala.js in den Browser gebracht.

**[Jetzt spielen](https://ma161ric.github.io/kartenduell/)** (ohne Installation, auch auf dem Handy, Deutsch und Englisch)

![Spielfeld mit einem Angriff](docs/spielfeld.png)

## Woher die Idee kommt

2023 entstand im Fach Software Engineering an der HTWG Konstanz zu zweit ein [Kartenspiel in Scala](https://github.com/Ma161ric/YuGiOh) mit Terminal und Swing-Oberfläche. Kartenauswahl und Kampf waren dort nur angelegt. Kartenduell ist ein eigenständiger Neubau: Karten und MVC-Aufbau sind vom Uni-Projekt übernommen, Regeln, Computergegner und Oberfläche sind neu.

## Aufbau (MVC)

| Paket | Aufgabe |
|---|---|
| `model` | Spielstand, Regeln und Computergegner. Reine Funktionen ohne Browser, Zufall nur beim Mischen. |
| `controller` | Hält den aktuellen Spielstand, prüft, wer am Zug ist, und meldet Änderungen über das Observer-Muster. |
| `view` | Macht aus dem Zustand HTML und aus Klicks Züge. Kennt keine Regeln. |

Jeder Zug läuft durch eine einzige Funktion:

```scala
Rules.play(game: Game, action: Action): Either[Illegal, Step]
```

Sie liefert entweder den Grund, warum der Zug nicht geht, oder den neuen Spielstand mit einer Liste der Ereignisse. Aus dieser Liste macht die View Text und Animationen. Der Computer benutzt dieselbe Funktion wie der Mensch und kann deshalb nicht schummeln.

## Tests

`sbt test` prüft Regeln, Controller und das erzeugte HTML. Zusätzlich spielt der Computer 500 Partien gegen sich selbst. Dabei darf kein ungültiger Zug vorkommen, jede Partie muss enden, und keine Seite darf deutlich im Vorteil sein. Dieser Test hat beim Bauen einen Fehler gefunden: Bei vollem Feld und voller Hand endete eine Partie nie.

## Lokal starten

Voraussetzungen: JDK 17, sbt und Node.js.

```sh
sbt test   # Tests
sbt site   # baut site/main.js, danach site/index.html öffnen
```

Jeder Pull Request wird getestet. Nach dem Merge auf `main` veröffentlicht GitHub Actions das Spiel auf GitHub Pages.

## Lizenz

[MIT](LICENSE)
