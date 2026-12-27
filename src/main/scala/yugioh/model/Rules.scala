package yugioh.model

enum Action:
  case Draw
  case Summon(hand: Int, position: Position)
  case Turn(slot: Int)

  /** Ohne Ziel ist es ein direkter Angriff auf die Lebenspunkte. */
  case Attack(slot: Int, target: Option[Int])
  case EndTurn

enum Event:
  case Summoned(player: Int, slot: Int, card: Card)
  case Turned(player: Int, slot: Int, position: Position)
  case Attacked(player: Int, slot: Int, target: Option[Int])
  case Destroyed(player: Int, slot: Int, card: Card)
  case Damaged(player: Int, amount: Int)
  case Healed(player: Int, amount: Int)
  case Drew(player: Int)
  case Discarded(player: Int, card: Card)
  case TurnStarted(player: Int)
  case Finished(result: Result)

enum Illegal:
  case GameOver, AlreadyDrawn, NoSuchCard, AlreadySummoned, FieldFull, NoSuchMonster, AlreadyActed,
    WrongPosition, FirstTurn, InvalidTarget

/** Neuer Spielstand plus alles, was dabei passiert ist. */
case class Step(game: Game, events: Vector[Event] = Vector.empty):

  private def side(player: Int)(change: Side => Side): Game =
    game.copy(sides = game.sides.updated(player, change(game.sides(player))))

  def log(event: Event): Step = copy(events = events :+ event)
  def set(change: Game => Game): Step = copy(game = change(game))

  def put(player: Int, slot: Int, monster: Option[Monster]): Step =
    copy(side(player)(s => s.copy(field = s.field.updated(slot, monster))))

  def damage(player: Int, amount: Int): Step =
    if amount <= 0 then this
    else
      copy(side(player)(s => s.copy(lp = math.max(0, s.lp - amount))))
        .log(Event.Damaged(player, amount))

  def heal(player: Int, amount: Int): Step =
    copy(side(player)(s => s.copy(lp = s.lp + amount))).log(Event.Healed(player, amount))

  /** Bei voller Hand verfällt die Karte. So wird das Deck immer kleiner und jede Partie endet. */
  def draw(player: Int): Step =
    game.deck.headOption.fold(this) { card =>
      val rest = set(_.copy(deck = game.deck.tail))
      if game.sides(player).hand.size >= Game.MaxHand then rest.log(Event.Discarded(player, card))
      else
        rest.copy(rest.side(player)(s => s.copy(hand = s.hand :+ card))).log(Event.Drew(player))
    }

  def destroy(player: Int, slot: Int): Step =
    game.sides(player).field(slot).fold(this) { monster =>
      val gone = put(player, slot, None).log(Event.Destroyed(player, slot, monster.card))
      if monster.card.nature == Nature.Black then gone.damage(1 - player, Card.BlackRevenge)
      else gone
    }

  def finish(result: Result): Step =
    set(_.copy(result = Some(result))).log(Event.Finished(result))

  def checkLifePoints: Step =
    game.sides.map(_.lp <= 0) match
      case Vector(true, true)  => finish(Result.Draw)
      case Vector(true, false) => finish(Result.Won(1))
      case Vector(false, true) => finish(Result.Won(0))
      case _                   => this

object Rules:

  /** Einzige Stelle, an der sich ein Spielstand ändert. Ungültige Züge ändern nichts. */
  def play(game: Game, action: Action): Either[Illegal, Step] =
    if game.result.isDefined then Left(Illegal.GameOver)
    else
      val step = action match
        case Action.Draw                   => draw(game)
        case Action.Summon(hand, position) => summon(game, hand, position)
        case Action.Turn(slot)             => turn(game, slot)
        case Action.Attack(slot, target)   => attack(game, slot, target)
        case Action.EndTurn                => Right(endTurn(game))
      step.map(s => if s.game.result.isDefined then s else s.checkLifePoints)

  def isLegal(game: Game, action: Action): Boolean = play(game, action).isRight

  private def draw(game: Game): Either[Illegal, Step] =
    Either.cond(!game.drawn, Step(game.copy(drawn = true)).draw(game.active), Illegal.AlreadyDrawn)

  private def summon(game: Game, hand: Int, position: Position): Either[Illegal, Step] =
    for
      card <- game.me.hand.lift(hand).toRight(Illegal.NoSuchCard)
      _ <- Either.cond(!game.summoned, (), Illegal.AlreadySummoned)
      slot <- game.me.freeSlot.toRight(Illegal.FieldFull)
    yield
      val me = game.active
      val rest = game.me.copy(hand = game.me.hand.patch(hand, Nil, 1))
      val placed = Step(game.copy(sides = game.sides.updated(me, rest), summoned = true))
        .put(me, slot, Some(Monster(card, position)))
        .log(Event.Summoned(me, slot, card))
      card.nature match
        case Nature.White => placed.heal(me, Card.WhiteHeal)
        case Nature.Mean  => placed.damage(1 - me, Card.MeanDamage)
        case Nature.Good  => placed.draw(me)
        case _            => placed

  private def turn(game: Game, slot: Int): Either[Illegal, Step] =
    for
      monster <- own(game, slot)
      _ <- Either.cond(!monster.rested && !monster.attacked, (), Illegal.AlreadyActed)
    yield
      val position = monster.position.other
      Step(game)
        .put(game.active, slot, Some(monster.copy(position = position, rested = true)))
        .log(Event.Turned(game.active, slot, position))

  private def attack(game: Game, slot: Int, target: Option[Int]): Either[Illegal, Step] =
    for
      _ <- Either.cond(game.turn > 1, (), Illegal.FirstTurn)
      attacker <- own(game, slot)
      _ <- Either.cond(attacker.position == Position.Attack, (), Illegal.WrongPosition)
      _ <- Either.cond(!attacker.attacked, (), Illegal.AlreadyActed)
      defender <- target match
        case None => Either.cond(game.opponent.monsters.isEmpty, None, Illegal.InvalidTarget)
        case Some(i) => game.opponent.field.lift(i).flatten.map(Some(_)).toRight(Illegal.InvalidTarget)
    yield
      val me = game.active
      val foe = 1 - me
      val power = attacker.card.attackOnOffence
      val start = Step(game)
        .put(me, slot, Some(attacker.copy(attacked = true)))
        .log(Event.Attacked(me, slot, target))
      (defender, target) match
        case (Some(monster), Some(at)) =>
          val diff = power - monster.guard
          monster.position match
            case Position.Attack if diff > 0  => start.destroy(foe, at).damage(foe, diff)
            case Position.Attack if diff < 0  => start.destroy(me, slot).damage(me, -diff)
            case Position.Attack              => start.destroy(foe, at).destroy(me, slot)
            case Position.Defence if diff > 0 => start.destroy(foe, at)
            case Position.Defence             => start.damage(me, -diff)
        case _ => start.damage(foe, power)

  /** Wer nicht selbst gezogen hat, zieht hier. Sonst würde das Deck nie leer. */
  private def endTurn(current: Game): Step =
    val start = if current.drawn then Step(current) else Step(current).draw(current.active)
    val game = start.game
    if game.deck.isEmpty then
      val Vector(a, b) = game.sides.map(_.lp): @unchecked
      start.finish(if a == b then Result.Draw else Result.Won(if a > b then 0 else 1))
    else
      val next = 1 - game.active
      val ready = game.sides(next).copy(field =
        game.sides(next).field.map(_.map(_.copy(rested = false, attacked = false)))
      )
      start
        .set(
          _.copy(
            sides = game.sides.updated(next, ready),
            active = next,
            turn = game.turn + 1,
            summoned = false,
            drawn = false
          )
        )
        .log(Event.TurnStarted(next))

  private def own(game: Game, slot: Int): Either[Illegal, Monster] =
    game.me.field.lift(slot).flatten.toRight(Illegal.NoSuchMonster)
