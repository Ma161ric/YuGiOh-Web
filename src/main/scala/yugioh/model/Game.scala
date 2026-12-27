package yugioh.model

import scala.util.Random

/** Das Adjektiv einer Karte. Es bestimmt ihre Fähigkeit. */
enum Nature:
  case Red, Blue, White, Black, Mean, Good

/** Das Wesen auf der Karte. Es bestimmt die Grundwerte. */
enum Creature(val attack: Int, val defence: Int):
  case Dragon extends Creature(2000, 1200)
  case Mage extends Creature(1800, 1000)
  case Warrior extends Creature(1700, 1300)
  case Rider extends Creature(1500, 1500)
  case Warlock extends Creature(1300, 1800)
  case Gnome extends Creature(900, 2100)

case class Card(nature: Nature, creature: Creature):
  def attack: Int = creature.attack
  def defence: Int = creature.defence + (if nature == Nature.Blue then Card.BlueDefence else 0)

  /** Rote Karten sind stärker, solange sie selbst angreifen. */
  def attackOnOffence: Int = attack + (if nature == Nature.Red then Card.RedAttack else 0)

object Card:
  val RedAttack = 300
  val BlueDefence = 400
  val WhiteHeal = 400
  val BlackRevenge = 400
  val MeanDamage = 300

  /** Jede Kombination aus Adjektiv und Wesen genau einmal: 36 Karten. */
  val all: Vector[Card] =
    for
      nature <- Nature.values.toVector
      creature <- Creature.values.toVector
    yield Card(nature, creature)

enum Position:
  case Attack, Defence
  def other: Position = if this == Attack then Defence else Attack

/** @param rested
  *   true, wenn das Monster in diesem Zug beschworen oder gedreht wurde
  */
case class Monster(
    card: Card,
    position: Position,
    rested: Boolean = true,
    attacked: Boolean = false
):
  /** Der Wert, den ein Angreifer überbieten muss. */
  def guard: Int = if position == Position.Attack then card.attack else card.defence

case class Side(lp: Int, hand: Vector[Card], field: Vector[Option[Monster]]):
  def monsters: Vector[(Monster, Int)] =
    field.zipWithIndex.collect { case (Some(m), i) => (m, i) }
  def freeSlot: Option[Int] = Some(field.indexWhere(_.isEmpty)).filter(_ >= 0)

enum Result:
  case Won(player: Int)
  case Draw

case class Game(
    sides: Vector[Side],
    deck: Vector[Card],
    active: Int = 0,
    turn: Int = 1,
    summoned: Boolean = false,
    drawn: Boolean = false,
    result: Option[Result] = None
):
  def me: Side = sides(active)
  def opponent: Side = sides(1 - active)

object Game:
  val StartLp = 4000
  val StartHand = 4
  val MaxHand = 6
  val Slots = 6

  /** Der Zufall steckt nur hier im Mischen. Gleicher Startwert, gleiches Spiel. */
  def start(seed: Long): Game =
    val cards = Random(seed).shuffle(Card.all)
    def side(hand: Vector[Card]) = Side(StartLp, hand, Vector.fill(Slots)(None))
    val (first, rest) = cards.splitAt(StartHand)
    val (second, deck) = rest.splitAt(StartHand)
    // Wer beginnt, zieht im ersten Zug nicht. Das gleicht den Vorteil des Anfangens aus.
    Game(Vector(side(first), side(second)), deck, drawn = true)
