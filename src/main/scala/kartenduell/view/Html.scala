package kartenduell.view

import kartenduell.controller.Mode
import kartenduell.model.*

enum Selection:
  case Nothing
  case Hand(index: Int)
  case Field(slot: Int)

/** Was die View zusätzlich zum Spielstand wissen muss. */
case class Screen(
    game: Game,
    mode: Mode,
    lang: Lang,
    selection: Selection = Selection.Nothing,
    viewer: Int = 0,
    status: String = "",
    playing: Boolean = false,
    handover: Boolean = false,
    rules: Boolean = false,
    showResult: Boolean = false
)

/** Reine Funktion vom Zustand zum HTML. Kein Zugriff auf den Browser. */
class Html(s: Screen):
  private val t = Text(s.lang)
  private val game = s.game
  private val foe = 1 - s.viewer
  private val myTurn = game.active == s.viewer && game.result.isEmpty

  def render: String =
    if !s.playing then start + (if s.rules then rulesDialog else "")
    else table + overlay

  private def button(act: String, label: String, cls: String = "") =
    s"""<button class="btn $cls" data-act="$act" data-key="$act">$label</button>"""

  private def lang =
    s"""<button class="link" data-act="lang" data-key="lang" aria-label="${t.switchLangLabel}">${t.switchLang}</button>"""

  private def start: String =
    val fan = Vector(Card(Nature.Blue, Creature.Gnome), Card(Nature.Red, Creature.Dragon), Card(Nature.Good, Creature.Mage))
      .map(c => s"""<div class="card ${tone(c)}">${face(c, None)}</div>""")
    s"""<main class="start"><div class="fan" aria-hidden="true">${fan.mkString}</div>
       |<h1>${t.title}</h1><p>${t.intro}</p>
       |<div class="stack">${button("new:cpu", t.vsComputer, "primary")}${button("new:two", t.twoPlayers)}${button("rules", t.rules)}</div>
       |<p class="foot">$lang<a class="link" href="https://github.com/Ma161ric/kartenduell">${t.source}</a></p></main>""".stripMargin

  private def table: String =
    val mine = game.sides(s.viewer)
    val hidden = s.handover
    val hand =
      if hidden then mine.hand.map(_ => """<div class="place"><div class="card back"></div></div>""")
      else mine.hand.zipWithIndex.map(handCard)
    s"""<main class="table${if myTurn then "" else " waiting"}">
       |<header class="bar"><strong>${t.title}</strong><span>${t.deck} ${game.deck.size}</span>
       |<nav>${lang}<button class="link" data-act="rules" data-key="rules">${t.rules}</button><button class="link" data-act="menu" data-key="menu">${t.menu}</button></nav></header>
       |${stats(foe)}
       |<section class="row" aria-label="${t.foeField}">${fieldRow(foe)}</section>
       |<p class="status" role="status">${s.status}</p>
       |<section class="row" aria-label="${t.yourField}">${fieldRow(s.viewer)}</section>
       |${stats(s.viewer)}
       |<section class="hand" aria-label="${t.yourHand}">${hand.mkString}</section>
       |<footer class="actions">$actions</footer></main>""".stripMargin

  private def stats(p: Int): String =
    val side = game.sides(p)
    val share = math.min(100, side.lp * 100 / Game.StartLp)
    val count = if p == s.viewer then "" else s"""<span class="count">${t.handCount(side.hand.size)}</span>"""
    s"""<div class="stats${if game.active == p then " active" else ""}" data-player="$p"><span class="who">${t.player(p, s.mode)}</span>$count
       |<span class="life"><i style="width:$share%"></i></span><b class="lp">${side.lp} <small>${t.lp}</small></b></div>""".stripMargin

  private def tone(c: Card) = s"n-${c.nature.toString.toLowerCase}"

  private def face(c: Card, position: Option[Position]): String =
    def cls(p: Position) = if position.exists(_ != p) then "off" else ""
    s"""<span class="name">${t.nature(c.nature)}<br>${t.creature(c.creature)}</span>${Emblem.svg(c.creature)}
       |<span class="values"><b class="${cls(Position.Attack)}">${c.attack}</b><b class="${cls(Position.Defence)}">${c.defence}</b></span>""".stripMargin

  private def label(c: Card) =
    s"${t.name(c)}, ${t.attack} ${c.attack}, ${t.defence} ${c.defence}. ${t.ability(c.nature)}"

  private def handCard(c: Card, i: Int): String =
    val picked = s.selection == Selection.Hand(i)
    val usable = myTurn && !game.summoned && game.me.freeSlot.isDefined
    s"""<div class="place"><button class="card ${tone(c)}${if picked then " picked" else ""}${if usable then "" else " idle"}" data-act="hand:$i" data-key="hand:$i"
       | aria-pressed="$picked" aria-label="${label(c)}" title="${t.ability(c.nature)}">${face(c, None)}</button></div>""".stripMargin

  private def fieldRow(p: Int): String =
    game.sides(p).field.zipWithIndex.map {
      case (None, i) => s"""<div class="slot" data-slot="$p:$i" role="img" aria-label="${t.emptySlot}"></div>"""
      case (Some(m), i) =>
        val picked = p == s.viewer && s.selection == Selection.Field(i)
        val target = p == foe && selectedAttack(Some(i))
        val spent = p == game.active && m.attacked
        val classes = Vector(
          "card", tone(m.card), if m.position == Position.Defence then "defending" else "attacking",
          if picked then "picked" else "", if target then "target" else "", if spent then "spent" else ""
        ).filter(_.nonEmpty).mkString(" ")
        val act = if p == s.viewer then s"mine:$i" else s"foe:$i"
        val pos = if m.position == Position.Attack then t.attack else t.defence
        s"""<div class="slot" data-slot="$p:$i"><button class="$classes" data-act="$act" data-key="$act" aria-pressed="$picked"
           | aria-label="${label(m.card)}. ${t.attack}/${t.defence}: $pos" title="${t.ability(m.card.nature)}">${face(m.card, Some(m.position))}</button></div>""".stripMargin
    }.mkString

  private def selectedAttack(target: Option[Int]): Boolean = s.selection match
    case Selection.Field(slot) => myTurn && Rules.isLegal(game, Action.Attack(slot, target))
    case _                     => false

  private def actions: String =
    if !myTurn then s"""<p class="hint">${if s.mode == Mode.VsComputer && game.result.isEmpty then t.thinking else ""}</p>"""
    else
      s.selection match
        case Selection.Hand(i) if game.me.hand.isDefinedAt(i) =>
          val c = game.me.hand(i)
          val choices = Rules.play(game, Action.Summon(i, Position.Attack)) match
            case Right(_) => button("summon:attack", s"${t.attack} ${c.attack}", "primary") + button("summon:defence", s"${t.defence} ${c.defence}", "primary")
            case Left(why) => s"""<span class="hint">${t.illegal(why)}</span>"""
          info(c) + s"""<div class="buttons">$choices${button("cancel", t.cancel)}</div>"""
        case Selection.Field(i) if game.me.field(i).isDefined =>
          val m = game.me.field(i).get
          val direct = if selectedAttack(None) then button("direct", t.direct, "primary") else ""
          val turn = if Rules.isLegal(game, Action.Turn(i)) then button("turn", if m.position == Position.Attack then t.toDefence else t.toAttack) else ""
          val aim = game.opponent.monsters.exists((_, j) => selectedAttack(Some(j)))
          val why = if aim then t.chooseTarget
            else if direct.nonEmpty then "" else Rules.play(game, Action.Attack(i, None)).left.toOption.fold("")(t.illegal)
          info(m.card) + s"""<div class="buttons"><span class="hint">$why</span>$direct$turn${button("cancel", t.cancel)}</div>"""
        case _ => s"""<p class="hint">${t.hint(game)}</p><div class="buttons">${button("end", t.endTurn, "primary")}</div>"""

  private def info(c: Card) = s"""<p class="info"><strong>${t.name(c)}</strong> ${t.ability(c.nature)}</p>"""

  private def overlay: String =
    if s.rules then rulesDialog
    else if s.showResult then
      dialog(t.result(game.result.getOrElse(Result.Draw), s.mode),
        s"<p>${game.sides(0).lp} : ${game.sides(1).lp} ${t.lp}</p>",
        button("again", t.again, "primary") + button("menu", t.menu))
    else if s.handover then dialog(t.handover(s.viewer), s"<p>${t.handoverHint}</p>", button("ready", t.ready, "primary"))
    else ""

  private def rulesDialog: String =
    val abilities = Nature.values.map(n =>
      s"""<li><i class="dot n-${n.toString.toLowerCase}"></i><strong>${t.nature(n)}</strong> ${t.ability(n)}</li>""").mkString
    dialog(t.rules, s"<ul>${t.ruleList.map(r => s"<li>$r</li>").mkString}</ul><h3>${t.abilities}</h3><ul class=\"plain\">$abilities</ul>",
      button("rules", t.close, "primary"))

  private def dialog(title: String, body: String, buttons: String) =
    s"""<div class="shade"><div class="dialog" role="dialog" aria-modal="true" aria-label="$title"><h2>$title</h2>$body<div class="stack">$buttons</div></div></div>"""
