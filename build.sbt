import org.scalajs.linker.interface.ModuleKind

lazy val site = taskKey[File]("Baut das Spiel und legt es in site/ ab")

lazy val root = project
  .in(file("."))
  .enablePlugins(ScalaJSPlugin)
  .settings(
    name := "kartenduell",
    scalaVersion := "3.3.9",
    scalacOptions ++= Seq("-deprecation", "-feature", "-Wunused:all", "-Werror"),
    scalaJSUseMainModuleInitializer := true,
    scalaJSLinkerConfig ~= (_.withModuleKind(ModuleKind.NoModule).withSourceMap(false)),
    libraryDependencies ++= Seq(
      "org.scala-js" %%% "scalajs-dom" % "2.8.1",
      "org.scalameta" %%% "munit" % "1.3.7" % Test
    ),
    site := {
      (Compile / fullLinkJS).value
      val out = (Compile / fullLinkJS / scalaJSLinkerOutputDirectory).value / "main.js"
      val target = baseDirectory.value / "site" / "main.js"
      IO.copyFile(out, target)
      target
    }
  )
