package kartenduell.controller

import kartenduell.model.*

enum Mode:
  case VsComputer, TwoPlayers

enum Message:
  /** @param before Spielstand vor dem Zug, damit die View den Weg dorthin zeigen kann */
  case Played(before: Game, events: Vector[Event])
  case Rejected(reason: Illegal)
  case NewGame

/** Vermittelt zwischen Model und View. Er hält den aktuellen Spielstand und sagt, wer am Zug ist. */
class Controller(seeds: () => Long) extends Observable[Message]:

  private var current: Game = Game.start(seeds())
  private var currentMode: Mode = Mode.VsComputer

  def game: Game = current
  def mode: Mode = currentMode

  def computerToMove: Boolean =
    currentMode == Mode.VsComputer && current.active == 1 && current.result.isEmpty

  def newGame(mode: Mode): Unit =
    currentMode = mode
    current = Game.start(seeds())
    notifyObservers(Message.NewGame)

  /** Zug eines Menschen. Während der Computer dran ist, passiert nichts. */
  def play(action: Action): Unit = if !computerToMove then perform(action)

  /** Genau ein Schritt des Computers. Das Tempo bestimmt die View. */
  def computerStep(): Unit = if computerToMove then perform(Computer.next(current))

  private def perform(action: Action): Unit =
    Rules.play(current, action) match
      case Left(reason) => notifyObservers(Message.Rejected(reason))
      case Right(step) =>
        val before = current
        current = step.game
        notifyObservers(Message.Played(before, step.events))
