package yugioh

import scala.scalajs.js
import org.scalajs.dom

import yugioh.controller.Controller
import yugioh.view.BrowserView

@main def run(): Unit =
  val controller = Controller(() => js.Date.now().toLong)
  BrowserView(controller, dom.document.getElementById("app")).start()
