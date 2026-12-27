package kartenduell

import scala.scalajs.js
import org.scalajs.dom

import kartenduell.controller.Controller
import kartenduell.view.BrowserView

@main def run(): Unit =
  val controller = Controller(() => js.Date.now().toLong)
  BrowserView(controller, dom.document.getElementById("app")).start()
