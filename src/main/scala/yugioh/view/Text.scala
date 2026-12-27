package yugioh.view

import yugioh.controller.Mode
import yugioh.model.*

enum Lang(val code: String):
  case De extends Lang("de")
  case En extends Lang("en")
  def other: Lang = if this == De then En else De

/** Alle sichtbaren Texte in beiden Sprachen. */
class Text(lang: Lang):
  private def t(de: String, en: String): String = if lang == Lang.De then de else en

  // Beschriftungen wie in der Swing-Oberfläche des Originals
  val title = "Yu-Gi-Oh!"
  val attackButton = "Attack"
  val playButton = "Play Card"
  val drawButton = "Draw"
  val nextButton = "Next"
  def note = t("Inoffizielles Uni- und Fanprojekt, nicht mit Konami verbunden.", "Unofficial university and fan project, not affiliated with Konami.")
  def original = t("Uni-Projekt von 2023", "University project from 2023")
  def intro = t(
    "36 Karten, 4000 Lebenspunkte. Wer den anderen auf null bringt, gewinnt.",
    "36 cards, 4000 life points. Bring the other side to zero to win."
  )
  def vsComputer = t("Gegen den Computer", "Play the computer")
  def twoPlayers = t("Zu zweit an einem Gerät", "Two players, one device")
  def rules = t("Regeln", "Rules")
  def close = t("Schließen", "Close")
  def menu = t("Menü", "Menu")
  def switchLang = t("English", "Deutsch")
  def switchLangLabel = t("Switch to English", "Auf Deutsch umstellen")
  def lp = t("LP", "LP")
  def attack = t("Angriff", "Attack")
  def defence = t("Verteidigung", "Defence")
  def cancel = t("Abbrechen", "Cancel")
  def toDefence = t("In Verteidigung drehen", "Switch to defence")
  def toAttack = t("In Angriff drehen", "Switch to attack")
  def again = t("Nochmal spielen", "Play again")
  def ready = t("Bereit", "Ready")
  def emptySlot = t("leerer Platz", "empty slot")
  def source = t("Code auf GitHub", "Code on GitHub")
  def direct = t("Direkt angreifen", "Attack directly")
  def yourField = t("Dein Feld", "Your field")
  def foeField = t("Feld des Gegners", "Opponent's field")
  def yourHand = t("Deine Hand", "Your hand")
  def handCount(n: Int) = t(s"$n Handkarten", if n == 1 then "1 card in hand" else s"$n cards in hand")

  def player(i: Int, mode: Mode): String = mode match
    case Mode.VsComputer => if i == 0 then t("Du", "You") else "Computer"
    case Mode.TwoPlayers => t(s"Spieler ${i + 1}", s"Player ${i + 1}")

  def handover(i: Int): String = t(s"Spieler ${i + 1} ist dran", s"Player ${i + 1}'s turn")
  def handoverHint = t("Gerät weitergeben, dann auf „Bereit“ tippen.", "Pass the device, then tap “Ready”.")

  def result(r: Result, mode: Mode): String = (r, mode) match
    case (Result.Draw, _)                   => t("Unentschieden", "Draw")
    case (Result.Won(0), Mode.VsComputer)   => t("Du hast gewonnen", "You win")
    case (Result.Won(_), Mode.VsComputer)   => t("Der Computer hat gewonnen", "The computer wins")
    case (Result.Won(p), Mode.TwoPlayers)   => t(s"Spieler ${p + 1} hat gewonnen", s"Player ${p + 1} wins")

  def name(card: Card): String = s"${nature(card.nature)} ${creature(card.creature)}"

  def nature(n: Nature): String = n match
    case Nature.Red   => t("Roter", "Red")
    case Nature.Blue  => t("Blauer", "Blue")
    case Nature.White => t("Weisser", "White")
    case Nature.Black => t("Schwarzer", "Black")
    case Nature.Mean  => t("Fieser", "Mean")
    case Nature.Good  => t("Guter", "Good")

  def creature(c: Creature): String = c match
    case Creature.Dragon  => t("Drache", "Dragon")
    case Creature.Mage    => t("Magier", "Mage")
    case Creature.Warrior => t("Krieger", "Warrior")
    case Creature.Rider   => t("Reiter", "Rider")
    case Creature.Warlock => t("Hexer", "Warlock")
    case Creature.Gnome   => t("Gnom", "Gnome")

  def ability(n: Nature): String = n match
    case Nature.Red   => t(s"+${Card.RedAttack} beim Angreifen", s"+${Card.RedAttack} when attacking")
    case Nature.Blue  => t(s"+${Card.BlueDefence} Verteidigung", s"+${Card.BlueDefence} defence")
    case Nature.White => t(s"Heilt dich beim Ausspielen um ${Card.WhiteHeal}", s"Heals you for ${Card.WhiteHeal} when played")
    case Nature.Black => t(s"Zerstört: Gegner verliert ${Card.BlackRevenge}", s"Destroyed: opponent loses ${Card.BlackRevenge}")
    case Nature.Mean  => t(s"Beim Ausspielen verliert der Gegner ${Card.MeanDamage}", s"Opponent loses ${Card.MeanDamage} when played")
    case Nature.Good  => t("Beim Ausspielen ziehst du eine Karte", "Draw a card when played")

  def ruleList: Vector[String] = Vector(
    t("Pro Zug ziehst du eine Karte (Draw) und darfst ein Monster ausspielen (Play Card).", "Each turn you draw a card (Draw) and may play one monster (Play Card)."),
    t("Im Angriff zählt der linke Wert, in Verteidigung der rechte.", "In attack the left value counts, in defence the right one."),
    t("Zwei Angreifer: Der schwächere wird zerstört, die Differenz kostet Lebenspunkte.", "Two attackers: the weaker one is destroyed and the difference costs life points."),
    t("Gegen Verteidigung gibt es keinen Schaden. Prallst du ab, zahlst du die Differenz.", "Defence takes no damage. If you bounce off, you pay the difference."),
    t("Hat der Gegner keine Monster, greifst du direkt an. Im allerersten Zug geht kein Angriff.", "If the opponent has no monsters, attack directly. No attacks on the very first turn."),
    t("Ist das Deck leer, gewinnt, wer mehr Lebenspunkte hat.", "When the deck runs out, the higher life total wins.")
  )
  def abilities = t("Die Farbe bestimmt die Fähigkeit", "The colour decides the ability")

  def illegal(i: Illegal): String = i match
    case Illegal.AlreadyDrawn    => t("Du hast in diesem Zug schon gezogen.", "You already drew a card this turn.")
    case Illegal.AlreadySummoned => t("Du hast in diesem Zug schon ein Monster ausgespielt.", "You already played a monster this turn.")
    case Illegal.FieldFull       => t("Dein Feld ist voll.", "Your field is full.")
    case Illegal.FirstTurn       => t("Im ersten Zug wird noch nicht angegriffen.", "No attacks on the first turn.")
    case Illegal.AlreadyActed    => t("Dieses Monster war in diesem Zug schon dran.", "This monster has already acted this turn.")
    case Illegal.WrongPosition   => t("Monster in Verteidigung greifen nicht an.", "Monsters in defence cannot attack.")
    case Illegal.InvalidTarget   => t("Dieses Ziel geht nicht.", "That is not a valid target.")
    case Illegal.GameOver        => t("Das Spiel ist vorbei.", "The game is over.")
    case Illegal.NoSuchCard | Illegal.NoSuchMonster => t("Diese Karte gibt es nicht mehr.", "That card is gone.")

  def hint(game: Game): String =
    if !game.drawn then t("Du bist dran. Zieh eine Karte mit „Draw“.", "Your turn. Press “Draw” to draw a card.")
    else if !game.summoned && game.me.freeSlot.isDefined && game.me.hand.nonEmpty then
      t("Spiel ein Monster mit „Play Card“.", "Play a monster with “Play Card”.")
    else if game.turn > 1 && game.me.monsters.exists((m, _) => m.position == Position.Attack && !m.attacked) then
      t("Greif mit „Attack“ an oder beende den Zug mit „Next“.", "Strike with “Attack” or end your turn with “Next”.")
    else t("Beende deinen Zug mit „Next“.", "End your turn with “Next”.")
  def chooseCard = t("Wähle eine Karte aus deiner Hand.", "Choose a card from your hand.")
  def chooseAttacker = t("Wähle dein Monster für den Angriff.", "Choose the monster that attacks.")
  def chooseTarget = t("Wähle ein Ziel auf dem Feld des Gegners.", "Choose a target on the opponent's field.")
  def thinking = t("Der Computer ist am Zug.", "The computer is playing.")

  /** Fasst einen Zug in einem Satz zusammen. */
  def describe(before: Game, events: Vector[Event], mode: Mode): String =
    def who(i: Int) = player(i, mode)
    def cardAt(p: Int, slot: Int) = before.sides(p).field(slot).fold("")(m => name(m.card))
    val head = events.collectFirst {
      case Event.Summoned(p, _, c) => s"${who(p)}: ${name(c)}"
      case Event.Turned(p, s, pos) =>
        s"${who(p)}: ${cardAt(p, s)} → ${if pos == Position.Attack then attack else defence}"
      case Event.Attacked(p, s, Some(target)) => s"${cardAt(p, s)} ⚔ ${cardAt(1 - p, target)}"
      case Event.Attacked(p, s, None)         => s"${cardAt(p, s)}: ${t("direkter Angriff", "direct attack")}"
    }
    val tail = events.collect {
      case Event.Drew(p) if head.isEmpty => s"${who(p)}: ${t("zieht eine Karte", "draws a card")}"
      case Event.Damaged(p, n) => s"${who(p)} −$n $lp"
      case Event.Healed(p, n)  => s"${who(p)} +$n $lp"
      case Event.Destroyed(_, _, c) => s"${name(c)} ${t("zerstört", "destroyed")}"
      case Event.Discarded(p, c) => s"${who(p)}: ${t("Hand voll", "hand full")}, ${name(c)} ${t("verfällt", "is discarded")}"
    }
    (head.toVector ++ tail).mkString(" · ")
