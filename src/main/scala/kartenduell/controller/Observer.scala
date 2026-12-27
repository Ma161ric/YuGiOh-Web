package kartenduell.controller

/** Observer-Muster: Der Controller meldet Änderungen, ohne seine Views zu kennen. */
trait Observer[A]:
  def update(message: A): Unit

trait Observable[A]:
  private var observers: Vector[Observer[A]] = Vector.empty
  def subscribe(observer: Observer[A]): Unit = observers = observers :+ observer
  protected def notifyObservers(message: A): Unit = observers.foreach(_.update(message))
