package kartenduell.view

import kartenduell.controller.Mode
import kartenduell.model.*

class HtmlSuite extends munit.FunSuite:

  private val game = Game.start(3)
  private def html(mode: Mode = Mode.VsComputer, change: Screen => Screen = identity) =
    Html(change(Screen(game, mode, Lang.De, playing = true))).render

  test("Die eigene Hand ist sichtbar, vom Gegner nur die Anzahl der Karten") {
    val page = html()
    val text = Text(Lang.De)
    game.sides(0).hand.foreach(c => assert(page.contains(text.name(c)), text.name(c)))
    game.sides(1).hand.foreach(c => assert(!page.contains(text.name(c)), text.name(c)))
    assert(page.contains("4 Handkarten"))
  }

  test("Beim Weitergeben des Geräts bleibt die Hand verdeckt") {
    val page = html(Mode.TwoPlayers, _.copy(handover = true))
    val text = Text(Lang.De)
    game.sides(0).hand.foreach(c => assert(!page.contains(text.name(c)), text.name(c)))
    assert(page.contains("Spieler 1 ist dran"))
  }

  test("Eine gewählte Handkarte bietet Angriff und Verteidigung an") {
    val page = html(change = _.copy(selection = Selection.Hand(0)))
    assert(page.contains("summon:attack") && page.contains("summon:defence"))
  }

  test("Jede Karte hat in beiden Sprachen einen eigenen Namen") {
    Lang.values.foreach(l => assertEquals(Card.all.map(Text(l).name).distinct.size, 36))
  }
