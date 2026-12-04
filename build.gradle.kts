import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import java.util.Properties

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.4.20"
    id("org.jetbrains.intellij.platform") version "2.19.0"
}

// Rechnerspezifische Einstellungen (nicht eingecheckt), z. B. platformLocalPath=/Applications/PhpStorm.app
val localProperties = Properties().apply {
    file("local.properties").takeIf { it.exists() }?.reader()?.use { load(it) }
}
val platformLocalPath: String? = localProperties.getProperty("platformLocalPath")?.takeIf { file(it).exists() }

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

kotlin {
    jvmToolchain(25)
}

// ./gradlew runIde -Pscreenshots=<ordner> baut den Screenshot-Helfer mit ein (nie für Releases verwenden).
val screenshotDir = providers.gradleProperty("screenshots").orNull

sourceSets {
    main {
        if (screenshotDir != null) kotlin.srcDir("src/screenshot/kotlin")
    }
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.opentest4j:opentest4j:1.3.0")

    intellijPlatform {
        if (platformLocalPath != null) {
            local(platformLocalPath)
        } else {
            create(IntelliJPlatformType.PhpStorm, providers.gradleProperty("platformVersion").get())
        }
        bundledPlugin("com.jetbrains.php")
        bundledPlugin("org.jetbrains.plugins.yaml")
        bundledModule("intellij.spellchecker")
        // Ab 2026.3 ist XML ein eigenes Plugin - beim Bau gegen eine lokale 2026.3 mitnehmen
        if (platformLocalPath != null && file("$platformLocalPath/Contents/plugins/xml-plugin").isDirectory) bundledPlugin("com.intellij.xml")
        testFramework(TestFrameworkType.Platform)
    }
}

intellijPlatform {
    pluginConfiguration {
        version = providers.gradleProperty("pluginVersion")
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = provider { null }
        }
        changeNotes = """
            <h3>1.5.0</h3>
            <ul>
              <li>Fluid: syntax errors in inline expressions are marked - an unclosed <code>{</code> or string, a missing or extra
                  <code>)</code> (Fluid would print such an expression as plain text).</li>
              <li>Fluid: the matching brace or parenthesis of an inline expression is highlighted at the caret.</li>
              <li>TypoScript: type hints in comments (<code># @var plugin.tx_shop.settings.title stdWrap</code>, relative to the
                  block with <code>@var .tx_shop TEXT</code>) for completion where the type is not set by an assignment; types are
                  completed and unknown types marked.</li>
              <li>TypoScript: spell checking in comments.</li>
            </ul>
            <h3>1.4.1</h3>
            <ul>
              <li>Clearer plugin description for TYPO3 Fluid templates and components.</li>
            </ul>
            <h3>1.4.0</h3>
            <ul>
              <li>Fluid 4 components (TYPO3 v14): global namespaces pointing to a <code>ComponentCollection</code> class are
                  resolved via its template path; <code>&lt;f:argument&gt;</code> parameters are completed.</li>
              <li>Settings: detected component folders are listed, own folders can be added per prefix
                  (<code>portal = EXT:portal/Resources/Private/Components</code>).</li>
            </ul>
            <h3>1.3.0</h3>
            <ul>
              <li>TypoScript: own language for <code>.typoscript</code>, <code>.tsconfig</code>, <code>setup.txt</code> and
                  <code>constants.txt</code> - highlighting, folding, structure view, breadcrumbs, formatter, commenter, brace matching.</li>
              <li>TypoScript completion by object type (PAGE, CONFIG, FLUIDTEMPLATE, PAGEVIEW, stdWrap, data processors, TSconfig …)
                  across files and copies, plus all keys set in the project; values, constants (also site settings), functions,
                  conditions and <code>EXT:</code> paths.</li>
              <li>TypoScript navigation (paths, copy sources, constants, PHP classes and methods, <code>@import</code> patterns),
                  documentation on hover, checks for unclosed blocks, missing imports and undefined constants, quick-fix
                  <code>&lt;INCLUDE_TYPOSCRIPT:</code> → <code>@import</code>.</li>
              <li>Fluid inline syntax: highlighting, completion of ViewHelpers, arguments and variables, argument documentation,
                  unknown ViewHelpers as errors, intentions inline ↔ tag and HTML comment → <code>&lt;f:comment&gt;</code>.</li>
              <li>Extbase: gutter icons between <code>…Action()</code> and its template.</li>
              <li>TCA: completion of keys and values, navigation from <code>foreign_table</code>, <code>foreign_field</code>,
                  <code>MM</code>, <code>ctrl</code> fields and <code>showitem</code>.</li>
              <li>New | TYPO3 | TypoScript File.</li>
            </ul>
            <h3>1.2.0</h3>
            <ul>
              <li>Labels (XLIFF): Cmd/Ctrl-click <code>LLL:EXT:…xlf:key</code> in any file, short keys in
                  <code>f:translate</code>, own <code>translate</code> ViewHelpers and <code>LocalizationUtility::translate()</code>;
                  completion of language files and keys; missing files and keys as errors with quick-fix <i>Create label</i>.</li>
              <li>Labels are folded and show their text; hover shows all translations; Rename (Shift+F6) changes a key in
                  every language file and usage.</li>
              <li>Language files: usages of each label in the gutter, warnings for missing or obsolete translations.</li>
              <li>Settings: own translation calls (ViewHelpers, methods, functions) with their key argument.</li>
              <li>ViewHelpers: completion of tags (also without colon, <code>&lt;frend</code> → <code>f:render</code>) and
                  arguments, warning for missing required arguments, documentation on hover.</li>
              <li>Completion of partial, layout and section names.</li>
              <li>Icons: Cmd/Ctrl-click and completion for <code>&lt;core:icon identifier="…"/&gt;</code>.</li>
              <li>Subtler gutter icon, faded when a file or label is not used anywhere.</li>
            </ul>
            <h3>1.1.0</h3>
            <ul>
              <li>Fluid Components: completion of component tags (prefix while typing, then all components of the
                  namespace, required parameters inserted).</li>
              <li>Fluid Components: gutter icon and Navigate | Related Symbol to the component files (fixture, styles,
                  scripts …) and back.</li>
              <li>New | TYPO3 | Fluid Component with a parameter table (name, type, optional) and fixture.</li>
              <li>Partials, layouts and components that cannot be found are marked as errors.</li>
              <li>New | TYPO3 | Middleware, registered in <code>Configuration/RequestMiddlewares.php</code>.</li>
              <li>New | TYPO3 | Event Listener: completion for the event class.</li>
              <li>HTML: no more "Unresolved file reference" for Fluid expressions like <code>href="{f:uri.typolink(…)}"</code>.</li>
              <li>New | TYPO3: existing files are reported in the dialog instead of failing.</li>
            </ul>
            <h3>1.0.0</h3>
            <ul>
              <li>First release.</li>
              <li>Fluid: navigation to partials, layouts and sections (TypoScript root paths and constants included),
                  usages of partials, layouts, templates and components in the gutter.</li>
              <li>Fluid Components (fluid_components): navigation to components and their parameters, parameter
                  completion, warning for missing required parameters.</li>
              <li>ViewHelpers: navigation to the class and to <code>registerArgument()</code>; global namespaces detected
                  from ext_localconf.php and configurable in Settings | Languages &amp; Frameworks | T3 Toolkit.</li>
              <li>Variables: navigation to <code>f:for</code>/<code>f:variable</code>, <code>&lt;fc:param&gt;</code>,
                  <code>f:render</code> arguments, TypoScript and PHP (<code>assign()</code>, <code>${"$"}processedData</code>).</li>
              <li>Services.yaml: navigation in both directions, quick-fix to move tags to PHP attributes, New | TYPO3 for
                  listeners, commands, message handlers, backend controllers and services.</li>
            </ul>
        """.trimIndent()
    }

    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
            .orElse(providers.gradleProperty("jetbrainsMarketplaceToken"))
    }

    pluginVerification {
        ides {
            platformLocalPath?.let { local(it) }
            create(IntelliJPlatformType.PhpStorm, providers.gradleProperty("verifyOldestVersion").get())
            create(IntelliJPlatformType.PhpStorm, providers.gradleProperty("verifyNewestVersion").get())
        }
    }
}

// Apache 2.0 verlangt, dass LICENSE und NOTICE mit dem Plugin verteilt werden.
tasks.jar {
    from(files("LICENSE", "NOTICE")) { into("META-INF") }
}

// Für Screenshots wird das Demo-Projekt an einen neutralen Ort kopiert, damit kein lokaler Benutzerpfad im Bild erscheint.
val screenshotProjectDir = "/Users/Shared/t3-demo"

val prepareScreenshotProject = tasks.register<Sync>("prepareScreenshotProject") {
    from("marketplace/demo-project")
    into(screenshotProjectDir)
}

tasks.runIde {
    jvmArgs("-Didea.trust.all.projects=true")
    // Fester MCP-Port der Sandbox (wie Handoff), damit Claude Code Prüfungen und Probleme der Sandbox abfragen kann
    jvmArgs("-Didea.mcp.server.force.port=" + (providers.gradleProperty("sandboxMcpPort").orNull ?: "64499"))
    if (screenshotDir != null) {
        dependsOn(prepareScreenshotProject)
        args(screenshotProjectDir)
        jvmArgs("-Dt3toolkit.screenshots=${file(screenshotDir).absolutePath}")
    } else {
        // ./gradlew runIde -PopenProject=/pfad/zum/projekt öffnet direkt ein Projekt in der Sandbox.
        providers.gradleProperty("openProject").orNull?.let { args(it) }
    }
}

tasks.withType<Zip>().configureEach {
    includeEmptyDirs = false
}

// Release nie gegen die lokale IDE bauen: Gegen 2026.3 kompiliert landet z. B. FileEditorManager.getInstance auf
// FileEditorManager.Companion, das ältere IDEs nicht haben (ai-handoff 1.11.1, LatherIt 1.4.0). Vor dem Veröffentlichen
// local.properties wegbenennen.
tasks.named("publishPlugin") {
    // Plain value, not the script variable: doFirst must not reference the script (configuration cache).
    val localPlatform = platformLocalPath != null
    doFirst {
        if (localPlatform) throw GradleException(
            "platformLocalPath is set (local.properties): rename local.properties and rebuild against platformVersion before publishing."
        )
    }
}
