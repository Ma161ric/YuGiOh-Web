package kartenduell.view

import kartenduell.model.Creature

/** Eigene Zeichnungen als SVG. `cut` ist die Hintergrundfarbe der Karte. */
object Emblem:
  def svg(creature: Creature): String =
    val shape = creature match
      case Creature.Dragon =>
        """<path d="M32 60 23 47 14 35 7 7 22 20q10-5 20 0L57 7l-7 28-9 12z"/>
          |<path class="cut" d="m19 31 9 4-7 3zM45 31l-9 4 7 3zM28 49l3 3-1 2zM36 49l-3 3 1 2z"/>""".stripMargin
      case Creature.Mage =>
        """<path d="M36 4 48 42H16z"/><ellipse cx="32" cy="46" rx="27" ry="8"/>
          |<path class="cut" d="m32 19 2.4 5 5.6.7-4 3.8 1 5.5-5-2.7-5 2.7 1-5.5-4-3.8 5.6-.7z"/>""".stripMargin
      case Creature.Warrior =>
        """<path d="M32 4 55 12v20q0 20-23 29Q9 52 9 32V12z"/>
          |<path class="cut" d="m32 13 3 5v20h7v4h-7v9h-6v-9h-7v-4h7V18z"/>""".stripMargin
      case Creature.Rider =>
        """<path d="M18 59h32c1-16-1-27-6-35C39 15 31 11 24 11l-3-7-4 9C12 20 9 28 6 36c0 5 5 7 8 5l11-6c2 9-7 13-7 24z"/>
          |<circle class="cut" cx="22" cy="22" r="2.6"/><path class="cut" d="M38 20c6 8 7 18 6 30h-2c1-12-1-21-6-29z"/>""".stripMargin
      case Creature.Warlock =>
        """<path d="M24 5h16v5h-3v13l16 26q4 10-6 10H17q-10 0-6-10l16-26V10h-3z"/>
          |<path class="cut" d="M22 40h20l5 9q1 4-3 4H20q-4 0-3-4z"/><circle cx="27" cy="47" r="2.6"/><circle cx="36" cy="45" r="1.8"/>""".stripMargin
      case Creature.Gnome =>
        """<path d="M35 3 50 31H14z"/><path d="M12 36q0 24 20 25 20-1 20-25-6 6-12 5-4 6-8 6t-8-6q-6 1-12-5z"/>
          |<circle cx="32" cy="38" r="5"/>""".stripMargin
    s"""<svg viewBox="0 0 64 64" aria-hidden="true">$shape</svg>"""
