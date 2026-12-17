// compose-raven's documentation site, applied at the root: one Dokka reference over every module
// that applies raven.dokka, and `docsSite`, which builds the guide with Zensical and puts the
// reference under its api/ folder, in compose/build/site/.
//
// Zensical comes from compose/.venv (`python3 -m venv .venv && .venv/bin/pip install -r
// requirements.txt`), from the ZENSICAL environment variable, or from the PATH. The site's base
// URL comes from SITE_URL (the deploy sets it from actions/configure-pages), with a local default
// in mkdocs.yml.

import org.jetbrains.dokka.gradle.DokkaExtension

plugins {
    id("org.jetbrains.dokka")
}

extensions.configure<DokkaExtension> {
    moduleName.set("compose-raven")
}

// Every subproject that applies raven.dokka is part of the reference.
subprojects {
    pluginManager.withPlugin("raven.dokka") {
        rootProject.dependencies.add("dokka", project(path))
    }
}

val siteDir = layout.buildDirectory.dir("site")

val zensical: String = System.getenv("ZENSICAL")
    ?: rootDir.resolve(".venv/bin/zensical").takeIf { it.canExecute() }?.path
    ?: "zensical"

val docsGuide = tasks.register<Exec>("docsGuide") {
    group = "documentation"
    description = "Builds the guide (compose/docs/guide/) with Zensical, in strict mode."
    workingDir = rootDir
    commandLine(zensical, "build", "--strict", "--config-file", "mkdocs.yml")
    inputs.file("mkdocs.yml")
    inputs.dir("docs/guide")
    inputs.property("siteUrl", System.getenv("SITE_URL") ?: "")
    outputs.dir(siteDir)
    doFirst { delete(siteDir) }
}

tasks.register<Copy>("docsSite") {
    group = "documentation"
    description = "Builds the documentation site into build/site: the guide, and the API reference under api/."
    dependsOn(docsGuide)
    from(tasks.named("dokkaGeneratePublicationHtml"))
    into(siteDir.map { it.dir("api") })
}
