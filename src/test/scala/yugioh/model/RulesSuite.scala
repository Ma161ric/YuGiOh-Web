package yugioh.model

import Creature.*
import Nature.*
import Position.{Attack as Att, Defence as Def}

class RulesSuite extends munit.FunSuite:

  private def ready(nature: Nature, creature: Creature, position: Position) =
    Some(Monster(Card(nature, creature), position, rested = false))

  private def board(mine: Option[Monster], theirs: Option[Monster], hand: Vector[Card] = Vector.empty) =
    def side(m: Option[Monster], h: Vector[Card]) = Side(4000, h, Vector(m, None, None, None, None))
    Game(Vector(side(mine, hand), side(theirs, Vector.empty)), Card.all.take(5), turn = 3)

  private def run(game: Game, action: Action): Game =
    Rules.play(game, action).fold(e => fail(s"Zug abgelehnt: $e"), _.game)

  private def lp(game: Game) = game.sides.map(_.lp)
  private val hit = Action.Attack(0, Some(0))

  test("Das Deck hat 36 verschiedene Karten, 28 bleiben nach dem Austeilen") {
    assertEquals(Card.all.distinct.size, 36)
    val g = Game.start(1)
    assertEquals(g.deck.size, 28)
    assertEquals((g.deck ++ g.sides.flatMap(_.hand)).toSet, Card.all.toSet)
  }

  test("Gleicher Startwert ergibt das gleiche Spiel") {
    assertEquals(Game.start(7), Game.start(7))
    assertNotEquals(Game.start(7), Game.start(8))
  }

  test("Angriff gegen Angriff: der Schwächere wird zerstört, die Differenz ist Schaden") {
    val g = run(board(ready(Good, Dragon, Att), ready(Good, Rider, Att)), hit)
    assertEquals(lp(g), Vector(4000, 3500))
    assertEquals(g.sides(1).field(0), None)
  }

  test("Angriff gegen ein stärkeres Monster schadet dem Angreifer") {
    val g = run(board(ready(Good, Rider, Att), ready(Good, Dragon, Att)), hit)
    assertEquals(lp(g), Vector(3500, 4000))
    assertEquals(g.sides(0).field(0), None)
  }

  test("Gleichstand zerstört beide") {
    val g = run(board(ready(Good, Mage, Att), ready(Mean, Mage, Att)), hit)
    assertEquals(lp(g), Vector(4000, 4000))
    assert(g.sides.forall(_.monsters.isEmpty))
  }

  test("Verteidigung schützt die Lebenspunkte") {
    val g = run(board(ready(Good, Dragon, Att), ready(Good, Rider, Def)), hit)
    assertEquals(lp(g), Vector(4000, 4000))
    assertEquals(g.sides(1).field(0), None)
  }

  test("An starker Verteidigung prallt der Angriff ab") {
    val g = run(board(ready(Good, Rider, Att), ready(Good, Gnome, Def)), hit)
    assertEquals(lp(g), Vector(3400, 4000))
    assert(g.sides.forall(_.monsters.size == 1))
  }

  test("Direkter Angriff geht nur auf ein leeres Feld") {
    assertEquals(lp(run(board(ready(Good, Dragon, Att), None), Action.Attack(0, None))), Vector(4000, 2000))
    val blocked = board(ready(Good, Dragon, Att), ready(Good, Gnome, Def))
    assertEquals(Rules.play(blocked, Action.Attack(0, None)).left.toOption, Some(Illegal.InvalidTarget))
  }

  test("Rot ist beim Angreifen stärker, aber nicht beim Verteidigen") {
    val attacks = run(board(ready(Red, Mage, Att), ready(Good, Dragon, Att)), hit)
    assertEquals(lp(attacks), Vector(4000, 3900))
    val defends = run(board(ready(Good, Dragon, Att), ready(Red, Mage, Att)), hit)
    assertEquals(lp(defends), Vector(4000, 3800))
  }

  test("Blau hält mehr aus") {
    assertEquals(Card(Blue, Rider).defence, 1900)
  }

  test("Schwarz rächt sich") {
    val g = run(board(ready(Good, Dragon, Att), ready(Black, Rider, Def)), hit)
    assertEquals(lp(g), Vector(3600, 4000))
  }

  test("Weiß heilt, Fies schadet, Gut zieht nach") {
    def summon(n: Nature) = run(board(None, None, Vector(Card(n, Gnome))), Action.Summon(0, Def))
    assertEquals(lp(summon(White)), Vector(4400, 4000))
    assertEquals(lp(summon(Mean)), Vector(4000, 3700))
    val good = summon(Good)
    assertEquals(good.sides(0).hand.size, 1)
    assertEquals(good.deck.size, 4)
  }

  test("Pro Zug wird einmal gezogen, spätestens beim Beenden") {
    val g = board(None, None)
    val drawn = run(g, Action.Draw)
    assertEquals(drawn.sides(0).hand.size, 1)
    assertEquals(Rules.play(drawn, Action.Draw).left.toOption, Some(Illegal.AlreadyDrawn))
    assertEquals(run(drawn, Action.EndTurn).deck.size, 4)
    assertEquals(run(g, Action.EndTurn).deck.size, 4)
  }

  test("Wer beginnt, zieht im ersten Zug nicht") {
    assertEquals(Rules.play(Game.start(3), Action.Draw).left.toOption, Some(Illegal.AlreadyDrawn))
  }

  test("Nur eine Beschwörung pro Zug") {
    val g = run(Game.start(3), Action.Summon(0, Att))
    assertEquals(Rules.play(g, Action.Summon(0, Att)).left.toOption, Some(Illegal.AlreadySummoned))
  }

  test("Im allerersten Zug wird nicht angegriffen") {
    val g = run(Game.start(3), Action.Summon(0, Att))
    assertEquals(Rules.play(g, Action.Attack(0, None)).left.toOption, Some(Illegal.FirstTurn))
  }

  test("Jedes Monster greift nur einmal an und dreht sich danach nicht mehr") {
    val g = run(board(ready(Good, Rider, Att), None), Action.Attack(0, None))
    assertEquals(Rules.play(g, Action.Attack(0, None)).left.toOption, Some(Illegal.AlreadyActed))
    assertEquals(Rules.play(g, Action.Turn(0)).left.toOption, Some(Illegal.AlreadyActed))
  }

  test("Null Lebenspunkte beenden das Spiel, danach geht kein Zug mehr") {
    val low = board(ready(Good, Dragon, Att), None)
    val g = run(low.copy(sides = low.sides.updated(1, low.sides(1).copy(lp = 500))), Action.Attack(0, None))
    assertEquals(g.result, Some(Result.Won(0)))
    assertEquals(Rules.play(g, Action.EndTurn).left.toOption, Some(Illegal.GameOver))
  }

  test("Leeres Deck: Wer mehr Lebenspunkte hat, gewinnt") {
    val g = board(None, None).copy(deck = Vector.empty)
    assertEquals(run(g, Action.EndTurn).result, Some(Result.Draw))
    val ahead = g.copy(sides = g.sides.updated(1, g.sides(1).copy(lp = 4100)))
    assertEquals(run(ahead, Action.EndTurn).result, Some(Result.Won(1)))
  }

  test("Bei voller Hand verfällt die gezogene Karte, das Deck wird trotzdem kleiner") {
    val g = board(None, None)
    val full = g.copy(sides = g.sides.updated(1, g.sides(1).copy(hand = Card.all.takeRight(Game.MaxHand))))
    val step = Rules.play(full.copy(active = 1), Action.Draw).toOption.get
    assertEquals(step.game.sides(1).hand.size, Game.MaxHand)
    assertEquals(step.game.deck.size, 4)
    assert(step.events.contains(Event.Discarded(1, full.deck.head)))
  }
