package yugioh.view

import yugioh.controller.Mode
import yugioh.model.*

enum Selection:
  case Nothing
  case ChooseCard
  case ChooseAttacker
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

/** Reine Funktion vom Zustand zum HTML. Aufbau und Beschriftung folgen der Swing-Oberfläche von 2023. */
class Html(s: Screen):
  private val t = Text(s.lang)
  private val game = s.game
  private val foe = 1 - s.viewer
  private val myTurn = game.active == s.viewer && game.result.isEmpty

  def render: String =
    if !s.playing then start + (if s.rules then rulesDialog else "")
    else window + overlay

  private def button(act: String, label: String, cls: String = "", enabled: Boolean = true) =
    val off = if enabled then "" else " disabled"
    s"""<button class="btn $cls" data-act="$act" data-key="$act"$off>$label</button>"""

  private def logo(tag: String) = s"""<$tag class="logo">${t.title}</$tag>"""

  private def menu(extra: String) =
    s"""<nav>$extra<button class="link" data-act="lang" data-key="lang" aria-label="${t.switchLangLabel}">${t.switchLang}</button></nav>"""

  private def start: String =
    val fan = Vector(Card(Nature.Blue, Creature.Gnome), Card(Nature.Red, Creature.Dragon), Card(Nature.Good, Creature.Mage))
      .map(c => s"""<div class="card ${tone(c)}">${face(c, None)}</div>""")
    s"""<main class="start"><div class="fan" aria-hidden="true">${fan.mkString}</div>
       |${logo("h1")}<p>${t.intro}</p>
       |<div class="stack">${button("new:cpu", t.vsComputer)}${button("new:two", t.twoPlayers)}${button("rules", t.rules)}</div>
       |<div class="foot">${menu("")}<a class="link" href="https://github.com/Ma161ric/YuGiOh-Web">${t.source}</a><a class="link" href="https://github.com/Ma161ric/YuGiOh">${t.original}</a></div>
       |<p class="note">${t.note}</p></main>""".stripMargin

  private def window: String =
    val mine = game.sides(s.viewer)
    val cards =
      if s.handover then mine.hand.map(_ => """<div class="slot"><div class="card back"></div></div>""")
      else mine.hand.zipWithIndex.map(handCard)
    val hand = cards ++ Vector.fill(Game.MaxHand - cards.size)(empty(""))
    s"""<main class="window${if myTurn then "" else " waiting"}">
       |<header class="menubar">${logo("strong")}${menu(
        s"""<button class="link" data-act="rules" data-key="rules">${t.rules}</button><button class="link" data-act="menu" data-key="menu">${t.menu}</button>"""
      )}</header>
       |<div class="playfield">${stats(foe)}
       |<div class="middle"><aside class="side"><span>Round: ${game.turn}</span><span>Deck: ${game.deck.size}</span></aside>
       |<div class="board"><section class="row" aria-label="${t.foeField}">${fieldRow(foe)}</section>
       |<section class="row" aria-label="${t.yourField}">${fieldRow(s.viewer)}</section>
       |<section class="row hand" aria-label="${t.yourHand}">${hand.mkString}</section></div></div>
       |${stats(s.viewer)}</div>
       |<div class="prompt"><p class="status" role="status">${s.status}</p>$prompt</div>
       |<footer class="actionsbar">$actionsBar</footer></main>""".stripMargin

  private def stats(p: Int): String =
    val count = if p == s.viewer then "" else s"""<span class="count">${t.handCount(game.sides(p).hand.size)}</span>"""
    s"""<div class="stats${if game.active == p then " active" else ""}" data-player="$p"><span class="box">Player: ${t.player(p, s.mode)}</span>$count
       |<span class="box lp">LP: ${game.sides(p).lp}</span></div>""".stripMargin

  private def tone(c: Card) = s"n-${c.nature.toString.toLowerCase}"

  private def face(c: Card, position: Option[Position]): String =
    def cls(p: Position) = if position.exists(_ != p) then "value off" else "value"
    s"""<span class="name">${t.nature(c.nature)}<br>${t.creature(c.creature)}</span>
       |<span class="${cls(Position.Attack)}"><i>ATK: </i>${c.attack}</span><span class="${cls(Position.Defence)}"><i>DEF: </i>${c.defence}</span>${Emblem.svg(c.creature)}""".stripMargin

  private def label(c: Card) =
    s"${t.name(c)}, ATK ${c.attack}, DEF ${c.defence}. ${t.ability(c.nature)}"

  private def empty(id: String) = s"""<div class="slot empty"$id role="img" aria-label="${t.emptySlot}"></div>"""

  private def handCard(c: Card, i: Int): String =
    val picked = s.selection == Selection.Hand(i)
    val offered = s.selection == Selection.ChooseCard && Rules.isLegal(game, Action.Summon(i, Position.Attack))
    val classes = Vector("card", tone(c), if picked then "picked" else "", if offered then "offered" else "")
    s"""<div class="slot"><button class="${classes.filter(_.nonEmpty).mkString(" ")}" data-act="hand:$i" data-key="hand:$i"
       | aria-pressed="$picked" aria-label="${label(c)}" title="${t.ability(c.nature)}">${face(c, None)}</button></div>""".stripMargin

  private def fieldRow(p: Int): String =
    game.sides(p).field.zipWithIndex.map {
      case (None, i) => empty(s""" data-slot="$p:$i"""")
      case (Some(m), i) =>
        val picked = p == s.viewer && s.selection == Selection.Field(i)
        val offered = p == s.viewer && s.selection == Selection.ChooseAttacker && attackers.contains(i)
        val target = p == foe && canHit(Some(i))
        val classes = Vector(
          "card", tone(m.card),
          if m.position == Position.Defence then "defending" else "",
          if picked then "picked" else "", if offered then "offered" else "",
          if target then "target" else "", if p == game.active && m.attacked then "spent" else ""
        ).filter(_.nonEmpty).mkString(" ")
        val act = if p == s.viewer then s"mine:$i" else s"foe:$i"
        val position = if m.position == Position.Attack then t.attack else t.defence
        s"""<div class="slot" data-slot="$p:$i"><button class="$classes" data-act="$act" data-key="$act" aria-pressed="$picked"
           | aria-label="${label(m.card)}. $position" title="${t.ability(m.card.nature)}">${face(m.card, Some(m.position))}</button></div>""".stripMargin
    }.mkString

  /** Plätze mit einem Monster, das jetzt irgendetwas angreifen darf. */
  private def attackers: Vector[Int] =
    val targets = None +: game.opponent.monsters.map((_, i) => Some(i))
    game.me.monsters.map(_._2).filter(slot => targets.exists(x => Rules.isLegal(game, Action.Attack(slot, x))))

  private def canHit(target: Option[Int]): Boolean = s.selection match
    case Selection.Field(slot) => myTurn && Rules.isLegal(game, Action.Attack(slot, target))
    case _                     => false

  private def actionsBar: String =
    val canPlay = myTurn && game.me.hand.nonEmpty && Rules.isLegal(game, Action.Summon(0, Position.Attack))
    def on(selection: Selection) = if s.selection == selection then "on" else ""
    button("attack", t.attackButton, on(Selection.ChooseAttacker), myTurn && attackers.nonEmpty) +
      button("play", t.playButton, on(Selection.ChooseCard), canPlay) +
      button("draw", t.drawButton, "", myTurn && !game.drawn) +
      button("next", t.nextButton, "", myTurn)

  private def prompt: String =
    if !myTurn then hint(if s.mode == Mode.VsComputer && game.result.isEmpty then t.thinking else "")
    else
      s.selection match
        case Selection.ChooseCard     => hint(t.chooseCard)
        case Selection.ChooseAttacker => hint(t.chooseAttacker)
        case Selection.Hand(i) if game.me.hand.isDefinedAt(i) =>
          val c = game.me.hand(i)
          Rules.play(game, Action.Summon(i, Position.Attack)) match
            case Right(_)  => info(c, button("summon:attack", s"${t.attack} ${c.attack}") + button("summon:defence", s"${t.defence} ${c.defence}"))
            case Left(why) => info(c, s"""<span class="hint">${t.illegal(why)}</span>""")
        case Selection.Field(i) if game.me.field(i).isDefined =>
          val m = game.me.field(i).get
          val turn =
            if !Rules.isLegal(game, Action.Turn(i)) then ""
            else button("turn", if m.position == Position.Attack then t.toDefence else t.toAttack)
          val direct = if canHit(None) then button("direct", t.direct) else ""
          val why =
            if direct.nonEmpty then ""
            else if attackers.contains(i) then t.chooseTarget
            else Rules.play(game, Action.Attack(i, None)).left.toOption.fold("")(t.illegal)
          info(m.card, s"""<span class="hint">$why</span>$direct$turn""")
        case _ => hint(t.hint(game))

  private def hint(text: String) = s"""<p class="hint">$text</p>"""

  private def info(c: Card, buttons: String) =
    s"""<p class="hint"><strong>${t.name(c)}:</strong> ${t.ability(c.nature)}</p><div class="buttons">$buttons</div>"""

  private def overlay: String =
    if s.rules then rulesDialog
    else if s.showResult then
      dialog(t.result(game.result.getOrElse(Result.Draw), s.mode),
        s"<p>LP ${game.sides(0).lp} : ${game.sides(1).lp}</p>",
        button("again", t.again) + button("menu", t.menu))
    else if s.handover then dialog(t.handover(s.viewer), s"<p>${t.handoverHint}</p>", button("ready", t.ready))
    else ""

  private def rulesDialog: String =
    val abilities = Nature.values.map(n =>
      s"""<li><i class="dot n-${n.toString.toLowerCase}"></i><strong>${t.nature(n)}</strong> ${t.ability(n)}</li>""").mkString
    dialog(t.rules, s"<ul>${t.ruleList.map(r => s"<li>$r</li>").mkString}</ul><h3>${t.abilities}</h3><ul class=\"plain\">$abilities</ul>",
      button("rules", t.close))

  private def dialog(title: String, body: String, buttons: String) =
    s"""<div class="shade"><div class="dialog" role="dialog" aria-modal="true" aria-label="$title"><h2>$title</h2><div class="body">$body<div class="stack">$buttons</div></div></div></div>"""
