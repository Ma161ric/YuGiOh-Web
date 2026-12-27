package yugioh.view

import scala.scalajs.js
import org.scalajs.dom
import org.scalajs.dom.{Element, HTMLElement}

import yugioh.controller.*
import yugioh.model.*

/** Zeichnet den Spielstand und übersetzt Klicks in Züge. Regeln kennt sie keine. */
class BrowserView(controller: Controller, root: Element) extends Observer[Message]:

  private val ComputerPause = 850.0
  private val calm = dom.window.matchMedia("(prefers-reduced-motion: reduce)").matches

  private var screen = Screen(controller.game, controller.mode, initialLang)
  private var busy = false

  /** Steigt mit jeder neuen Partie. Späte Timer der alten Partie laufen damit ins Leere. */
  private var round = 0

  def start(): Unit =
    controller.subscribe(this)
    root.addEventListener("click", (e: dom.MouseEvent) =>
      e.target match
        case el: Element => Option(el.closest("[data-act]")).foreach(b => act(b.getAttribute("data-act")))
        case _           => ()
    )
    dom.document.addEventListener("keydown", (e: dom.KeyboardEvent) =>
      if e.key == "Escape" then act(if screen.rules then "rules" else "cancel")
    )
    draw()

  override def update(message: Message): Unit = message match
    case Message.NewGame =>
      round += 1
      busy = false
      show(Screen(controller.game, controller.mode, screen.lang, playing = true))
    case Message.Rejected(reason) => show(screen.copy(status = text.illegal(reason)))
    case Message.Played(before, events) =>
      busy = true
      val now = round
      val attack = events.collectFirst { case a: Event.Attacked => a }
      attack.fold(0.0)(lunge) match
        case 0.0   => settle(before, events)
        case delay => later(delay, now)(settle(before, events))

  private def text = Text(screen.lang)

  private def settle(before: Game, events: Vector[Event]): Unit =
    busy = false
    val passed = events.exists { case Event.TurnStarted(_) => true; case _ => false }
    val twoPlayers = controller.mode == Mode.TwoPlayers
    val story = text.describe(before, events, controller.mode)
    show(screen.copy(
      game = controller.game,
      selection = Selection.Nothing,
      status = if story.isEmpty && passed then screen.status else story,
      viewer = if twoPlayers && passed then controller.game.active else screen.viewer,
      handover = twoPlayers && passed
    ))
    effects(events)
    val now = round
    if controller.game.result.isDefined then later(900, now)(show(screen.copy(showResult = true)))
    else if controller.computerToMove then later(ComputerPause, now)(controller.computerStep())

  private def act(name: String): Unit =
    name.split(":") match
      case Array("lang") =>
        val lang = screen.lang.other
        dom.window.localStorage.setItem("lang", lang.code)
        show(screen.copy(lang = lang, status = ""))
      case Array("rules")       => show(screen.copy(rules = !screen.rules))
      case Array("new", "cpu")  => controller.newGame(Mode.VsComputer)
      case Array("new", "two")  => controller.newGame(Mode.TwoPlayers)
      case Array("again")       => controller.newGame(controller.mode)
      case Array("menu")        =>
        round += 1
        show(Screen(controller.game, controller.mode, screen.lang))
      case Array("ready")       => show(screen.copy(handover = false))
      case _ if busy || !screen.playing || controller.computerToMove => ()
      case Array("cancel")      => show(screen.copy(selection = Selection.Nothing))
      case Array("hand", i)     => select(Selection.Hand(i.toInt))
      case Array("mine", i)     => pickMonster(i.toInt)
      case Array("draw")        => controller.play(Action.Draw)
      case Array("next")        => controller.play(Action.EndTurn)
      case Array("play")        => select(Selection.ChooseCard)
      case Array("attack")      => select(Selection.ChooseAttacker)
      case Array("summon", p)   => withHand(i => Action.Summon(i, if p == "attack" then Position.Attack else Position.Defence))
      case Array("turn")        => withField(Action.Turn(_))
      case Array("direct")      => withField(Action.Attack(_, None))
      case Array("foe", i)      => withField(Action.Attack(_, Some(i.toInt)))
      case _                    => ()

  private def select(s: Selection): Unit =
    show(screen.copy(selection = if screen.selection == s then Selection.Nothing else s))

  /** Nach „Attack“ greift das Monster sofort an, wenn kein Ziel im Weg steht. */
  private def pickMonster(slot: Int): Unit =
    val direct = Action.Attack(slot, None)
    if screen.selection == Selection.ChooseAttacker && Rules.isLegal(controller.game, direct) then
      controller.play(direct)
    else select(Selection.Field(slot))

  private def withHand(action: Int => Action): Unit = screen.selection match
    case Selection.Hand(i) => controller.play(action(i))
    case _                 => ()

  private def withField(action: Int => Action): Unit = screen.selection match
    case Selection.Field(i) => controller.play(action(i))
    case _                  => ()

  private def show(next: Screen): Unit =
    screen = next
    draw()

  /** Zeichnet neu und behält den Tastaturfokus. */
  private def draw(): Unit =
    val key = Option(dom.document.activeElement).flatMap(e => Option(e.getAttribute("data-key")))
    dom.document.documentElement.setAttribute("lang", screen.lang.code)
    dom.document.title = text.title
    root.innerHTML = Html(screen).render
    val dialog = Option(root.querySelector(".dialog .btn"))
    val previous = key.flatMap(k => Option(root.querySelector(s"[data-key='$k']")))
    dialog.orElse(previous).foreach { case e: HTMLElement => e.focus(); case _ => () }

  private def later(ms: Double, startedIn: Int)(body: => Unit): Unit =
    dom.window.setTimeout(() => if round == startedIn then body, ms)

  private def slot(player: Int, i: Int): Option[Element] =
    Option(root.querySelector(s"[data-slot='$player:$i']"))
  private def stats(player: Int): Option[Element] =
    Option(root.querySelector(s"[data-player='$player']"))

  private def animate(e: Element, frames: js.Array[js.Object], ms: Int): Unit =
    if !calm then e.asInstanceOf[js.Dynamic].animate(frames, js.Dynamic.literal(duration = ms, easing = "ease-in-out"))

  /** Der Angreifer springt zum Ziel. Rückgabe: Zeit bis zum Aufprall. */
  private def lunge(a: Event.Attacked): Double =
    val goal = a.target.fold(stats(1 - a.player))(slot(1 - a.player, _))
    (slot(a.player, a.slot).map(_.firstElementChild), goal) match
      case (Some(from), Some(to)) if from != null && !calm =>
        val (f, g) = (from.getBoundingClientRect(), to.getBoundingClientRect())
        val dx = (g.left + g.width / 2 - f.left - f.width / 2) * 0.8
        val dy = (g.top + g.height / 2 - f.top - f.height / 2) * 0.8
        from.classList.add("flying")
        animate(from, js.Array(
          js.Dynamic.literal(transform = "none"),
          js.Dynamic.literal(transform = s"translate(${-dx * 0.08}px,${-dy * 0.08}px) scale(1.06)", offset = 0.35),
          js.Dynamic.literal(transform = s"translate(${dx}px,${dy}px) scale(1.06)")
        ), 380)
        370
      case _ => 0

  private def effects(events: Vector[Event]): Unit = events.foreach {
    case Event.Summoned(p, i, _) =>
      slot(p, i).foreach(animate(_, js.Array(
        js.Dynamic.literal(transform = "translateY(24px) scale(.9)", opacity = 0),
        js.Dynamic.literal(transform = "none", opacity = 1)), 260))
    case Event.Turned(p, i, _) =>
      slot(p, i).foreach(animate(_, js.Array(
        js.Dynamic.literal(transform = "rotateY(90deg)"), js.Dynamic.literal(transform = "none")), 260))
    case Event.Destroyed(p, i, _) => slot(p, i).foreach(flash(_, "broken"))
    case Event.Damaged(p, n)      => stats(p).foreach { e => flash(e, "hurt"); float(e, s"−$n") }
    case Event.Healed(p, n)       => stats(p).foreach { e => flash(e, "healed"); float(e, s"+$n") }
    case _                        => ()
  }

  private def flash(e: Element, cls: String): Unit = e.classList.add(cls)

  private def float(e: Element, label: String): Unit =
    val note = dom.document.createElement("span")
    note.setAttribute("class", "float")
    note.setAttribute("aria-hidden", "true")
    note.textContent = label
    e.appendChild(note)

  private def initialLang: Lang =
    val query = dom.URLSearchParams(dom.window.location.search).get("lang")
    val wanted = Option(query).orElse(Option(dom.window.localStorage.getItem("lang"))).getOrElse(dom.window.navigator.language)
    if wanted.startsWith("de") then Lang.De else Lang.En
