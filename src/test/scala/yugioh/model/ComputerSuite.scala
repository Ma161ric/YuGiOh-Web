package yugioh.model

import Creature.*
import Nature.*
import Position.Attack as Att

class ComputerSuite extends munit.FunSuite:

  private def finish(seed: Long): (Game, Int) =
    var game = Game.start(seed)
    var moves = 0
    while game.result.isEmpty && moves < 600 do
      val action = Computer.next(game)
      game = Rules.play(game, action).fold(e => fail(s"Seed $seed: $action ist ungültig ($e)"), _.game)
      moves += 1
      assert(game.sides.forall(s => s.lp >= 0 && s.hand.size <= Game.MaxHand), s"Seed $seed")
    (game, moves)

  test("500 Partien Computer gegen Computer laufen regelkonform zu Ende") {
    val games = (1L to 500L).map(finish)
    assert(games.forall(_._1.result.isDefined))
    val first = games.count(_._1.result.contains(Result.Won(0)))
    val turns = games.map(_._1.turn).sum / games.size
    println(s"Startspieler gewinnt $first von 500, im Schnitt $turns Züge")
    assert(first > 175 && first < 325, s"unausgewogen: $first von 500")
  }

  test("Der Computer nimmt den Sieg mit, wenn das Feld frei ist") {
    val s = Side(1000, Vector.empty, Vector(Some(Monster(Card(Red, Dragon), Att, rested = false)), None, None, None, None))
    val g = Game(Vector(s, s.copy(field = Vector.fill(5)(None))), Card.all.take(3), turn = 4, drawn = true)
    assertEquals(Computer.next(g), Action.Attack(0, None))
  }
