package yugioh.model

/** Computergegner. Er nutzt nur, was ein Mensch auch sieht: eigene Hand und beide Felder. */
object Computer:

  def next(game: Game): Action =
    val options = Vector(Action.Draw) ++ summon(game) ++ turn(game) ++ attack(game)
    options.find(Rules.isLegal(game, _)).getOrElse(Action.EndTurn)

  private def threat(game: Game): Int =
    game.opponent.monsters.map(_._1.card.attackOnOffence).maxOption.getOrElse(0)

  private def beats(card: Card, game: Game): Boolean =
    game.opponent.monsters.isEmpty ||
      game.opponent.monsters.exists((m, _) => card.attackOnOffence > m.guard)

  private def summon(game: Game): Vector[Action] =
    val hand = game.me.hand.zipWithIndex
    val strongest = hand.sortBy((c, _) => -c.attackOnOffence)
    val toughest = hand.sortBy((c, _) => -c.defence)
    val offence = strongest.collect {
      case (c, i) if beats(c, game) || c.attack >= threat(game) => Action.Summon(i, Position.Attack)
    }
    offence ++ toughest.map((_, i) => Action.Summon(i, Position.Defence))

  private def turn(game: Game): Vector[Action] =
    game.me.monsters.collect {
      case (m, i) if m.position == Position.Defence && beats(m.card, game) => Action.Turn(i)
      case (m, i)
          if m.position == Position.Attack && !beats(m.card, game) && m.card.attack < threat(game) =>
        Action.Turn(i)
    }

  /** Das schwächste Monster, das reicht, greift das stärkste Ziel an, das es schlagen kann. */
  private def attack(game: Game): Vector[Action] =
    val attackers = game.me.monsters.sortBy((m, _) => m.card.attackOnOffence)
    if game.opponent.monsters.isEmpty then attackers.map((_, i) => Action.Attack(i, None))
    else
      for
        (target, at) <- game.opponent.monsters.sortBy((m, _) => -m.guard)
        (m, i) <- attackers
        if m.card.attackOnOffence > target.guard
      yield Action.Attack(i, Some(at))
