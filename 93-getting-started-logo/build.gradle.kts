@file:OptIn(ExperimentalWasmDsl::class)

import org.apache.tools.ant.filters.ReplaceTokens
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvmToolchain(25)

    jvm()
    wasmJs {
        browser()
        // The wasm test bundle needs Skiko: the compose plugin unpacks it, and CMP-4906 wants an executable, as in :game-engine.
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":game-engine"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
        }
    }
}

compose.desktop {
    application {
        mainClass = "logo.MainKt"
        jvmArgs += listOf("--enable-native-access=ALL-UNNAMED")
    }
}

val readerTokens = mapOf(
    "KOTLIN" to libs.versions.kotlin.get(),
    "COMPOSE" to libs.versions.compose.multiplatform.get(),
    "ENGINE" to version.toString(),
)

val assembleReader = tasks.register<Sync>("assembleReader") {
    description = "Assembles the reader's project of the Getting started page into build/reader."
    inputs.property("tokens", readerTokens)
    into(layout.buildDirectory.dir("reader"))
    from("reader") {
        filter<ReplaceTokens>("tokens" to readerTokens)
    }
    from("src/commonMain/kotlin") { into("src/main/kotlin") }
    from("src/jvmMain/kotlin") { into("src/main/kotlin") }
}

val wrapperGradle: Provider<String> = providers
    .fileContents(rootProject.layout.projectDirectory.file("gradle/wrapper/gradle-wrapper.properties")).asText
    .map { text ->
        val versions = Regex("""distributionUrl=.*/gradle-([^/]+)-(?:bin|all)\.zip""").findAll(text).map { it.groupValues[1] }.toList()
        versions.singleOrNull() ?: error("gradle-wrapper.properties: expected one distributionUrl, found ${versions.size}")
    }

abstract class ExtractSnippets : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val reader: DirectoryProperty

    @get:Input
    abstract val versions: MapProperty<String, String>

    @get:OutputDirectory
    abstract val out: DirectoryProperty

    @TaskAction
    fun extract() {
        val root = reader.get().asFile
        val logo = lines(root.resolve("src/main/kotlin/logo/Logo.kt"))
        val build = lines(root.resolve("build.gradle.kts"))

        val head = single(logo, "Logo.kt: `override fun update() {`") { it.trim() == "override fun update() {" }
        check(head > 0 && logo[head - 1].trim() == "context(step: Step)") { "Logo.kt: `context(step: Step)` must precede update" }
        val indent = logo[head].takeWhile { it == ' ' }
        val end = closing(logo, head, indent, "Logo.kt: update's closing brace")
        check(end > head + 1) { "Logo.kt: update has an empty body" }
        val live = logo.subList(head - 1, end + 1)
        val draw = logo.subList(0, head + 1) + "$indent    // empty for now..." + logo.subList(end, logo.size)

        val repo = single(build, "build.gradle.kts: the repo.fromcrackpot.com repository") { "maven(\"https://repo.fromcrackpot.com\")" in it }
        val repoEnd = closing(build, repo, build[repo].takeWhile { it == ' ' }, "build.gradle.kts: the repository's closing brace")
        val engine = single(build, "build.gradle.kts: the kintsugi-game-engine dependency") { "\"com.fromcrackpot:kintsugi-game-engine:" in it }
        val jdk = Regex("""^\s*jvmToolchain\((\d+)\)\s*$""").let { re ->
            build[single(build, "build.gradle.kts: jvmToolchain") { re.matches(it) }].let { re.find(it)!!.groupValues[1] }
        }

        val dir = out.get().asFile.apply { deleteRecursively() }
        val snippets = dir.resolve("snippets").apply { mkdirs() }
        snippets.resolve("Logo.draw.kt").writeText(text(draw))
        snippets.resolve("update.live.kt").writeText(text(live))
        snippets.resolve("marks.json").writeText(
            "{\n" +
                "  \"build.gradle.kts\": { \"mark\": [[${repo + 1}, ${repoEnd + 1}], [${engine + 1}, ${engine + 1}]] },\n" +
                "  \"update.live.kt\": { \"ins\": [[3, ${live.size - 1}]] }\n" +
                "}\n",
        )
        val all = versions.get() + ("jdk" to jdk)
        dir.resolve("versions.json").writeText(
            all.entries.joinToString(",\n", "{\n", "\n}\n") { (k, v) -> "  ${json(k)}: ${json(v)}" },
        )
    }

    private fun lines(file: File): List<String> {
        val text = file.readText()
        check('\r' !in text) { "${file.name}: CRLF line endings" }
        check(text.endsWith("\n")) { "${file.name}: no final newline" }
        return text.removeSuffix("\n").split("\n")
    }

    private fun text(lines: List<String>): String = lines.joinToString("\n", postfix = "\n")

    private fun single(lines: List<String>, what: String, match: (String) -> Boolean): Int {
        val hits = lines.indices.filter { match(lines[it]) }
        check(hits.size == 1) { "$what: expected exactly one line, found ${hits.size}" }
        return hits.single()
    }

    private fun closing(lines: List<String>, from: Int, indent: String, what: String): Int =
        (from + 1 until lines.size).firstOrNull { lines[it] == "$indent}" } ?: error("$what not found")

    private fun json(s: String): String = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}

abstract class CheckSnippets : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val extracted: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val approved: DirectoryProperty

    @TaskAction
    fun compare() {
        fun files(dir: File) = dir.walkTopDown().filter { it.isFile }.associateBy { it.relativeTo(dir).invariantSeparatorsPath }
        val got = files(extracted.get().asFile)
        val want = files(approved.get().asFile)
        val differ = (got.keys + want.keys).sorted().filter { got[it]?.readText() != want[it]?.readText() }
        if (differ.isNotEmpty()) {
            throw GradleException(
                "The Getting started page's snippets changed (${differ.joinToString()}). " +
                    "Get the change approved as page copy, then run :getting-started-logo:approveSnippets and commit snippets/.",
            )
        }
    }
}

val extractSnippets = tasks.register<ExtractSnippets>("extractSnippets") {
    description = "Extracts the Getting started page's snippets and versions from the reader's project into build/page."
    reader.set(layout.buildDirectory.dir("reader"))
    dependsOn(assembleReader)
    versions.putAll(readerTokens.mapKeys { it.key.lowercase() })
    versions.put("gradle", wrapperGradle)
    out.set(layout.buildDirectory.dir("page"))
}

val checkSnippets = tasks.register<CheckSnippets>("checkSnippets") {
    description = "Fails when the extracted snippets differ from the approved ones in snippets/."
    group = "verification"
    extracted.set(extractSnippets.flatMap { it.out.dir("snippets") })
    approved.set(layout.projectDirectory.dir("snippets"))
}

tasks.register<Sync>("approveSnippets") {
    description = "Copies the extracted snippets into snippets/, once the page change is approved."
    from(extractSnippets.flatMap { it.out.dir("snippets") })
    into(layout.projectDirectory.dir("snippets"))
}

tasks.register<Sync>("assembleGettingStarted") {
    description = "Assembles the Getting started archive's content into build/getting-started: project/, snippets/, versions.json."
    dependsOn(checkSnippets)
    into(layout.buildDirectory.dir("getting-started"))
    from(assembleReader) { into("project") }
    from(extractSnippets)
}

tasks.named("check") { dependsOn(checkSnippets) }
