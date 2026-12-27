package kartenduell.controller

import kartenduell.model.*

class ControllerSuite extends munit.FunSuite:

  private def setup(mode: Mode) =
    val controller = Controller(() => 5L)
    controller.newGame(mode)
    var messages = Vector.empty[Message]
    controller.subscribe(m => messages = messages :+ m)
    (controller, () => messages)

  test("Gültige Züge ändern das Spiel und werden gemeldet") {
    val (c, messages) = setup(Mode.TwoPlayers)
    val before = c.game
    c.play(Action.Summon(0, Position.Attack))
    assert(c.game.summoned)
    messages() match
      case Vector(Message.Played(b, events)) =>
        assertEquals(b, before)
        assert(events.nonEmpty)
      case other => fail(s"unerwartet: $other")
  }

  test("Ungültige Züge ändern nichts und nennen den Grund") {
    val (c, messages) = setup(Mode.TwoPlayers)
    val before = c.game
    c.play(Action.Attack(0, None))
    assertEquals(c.game, before)
    assertEquals(messages(), Vector(Message.Rejected(Illegal.FirstTurn)))
  }

  test("Der Mensch kann nicht für den Computer ziehen") {
    val (c, _) = setup(Mode.VsComputer)
    c.play(Action.EndTurn)
    assert(c.computerToMove)
    val before = c.game
    c.play(Action.EndTurn)
    assertEquals(c.game, before)
  }

  test("Der Computer spielt seinen Zug und gibt wieder ab") {
    val (c, _) = setup(Mode.VsComputer)
    c.play(Action.EndTurn)
    var steps = 0
    while c.computerToMove && steps < 20 do
      c.computerStep()
      steps += 1
    assertEquals(c.game.active, 0)
    assertEquals(c.game.turn, 3)
  }

  test("Zu zweit zieht der Computer nie") {
    val (c, _) = setup(Mode.TwoPlayers)
    c.play(Action.EndTurn)
    val before = c.game
    c.computerStep()
    assertEquals(c.game, before)
  }
