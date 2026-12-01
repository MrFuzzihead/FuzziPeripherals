import org.gradle.api.attributes.java.TargetJvmVersion
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport

// -------------------------------------------------------------------------------------------------------------
// Unit tests
// -------------------------------------------------------------------------------------------------------------

apply(plugin = "jacoco")

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    extensions.configure(JacocoTaskExtension::class.java) {
        isEnabled = true
    }
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStackTraces = true
        showCauses = true
    }
}

val verifyTestSuiteExecuted = tasks.register("verifyTestSuiteExecuted") {
    group = "verification"
    description = "Fails unless the unit test suite actually produced results."
    dependsOn("test")
    val resultsDir = layout.buildDirectory.dir("test-results/test")
    doLast {
        val results = resultsDir.get().asFile
        val ran = results.isDirectory &&
            results.listFiles { file -> file.isFile && file.name.endsWith(".xml") }?.isNotEmpty() == true
        if (!ran) {
            throw org.gradle.api.GradleException(
                "The test suite did not run: no JUnit XML in $results. A green build with zero tests is not a pass."
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------------------
// Coverage
// -------------------------------------------------------------------------------------------------------------

project.extensions.configure(JacocoPluginExtension::class.java) {
    toolVersion = "0.8.16"
}

val jacocoExecFile = layout.buildDirectory.file("jacoco/test.exec").get().asFile
val jacocoXmlFile = layout.buildDirectory.file("reports/jacoco/test/jacocoTestReport.xml").get().asFile
val mainSourceSet = project.extensions.getByType(SourceSetContainer::class.java).getByName("main")
val mainClasses = mainSourceSet.output.classesDirs

tasks.named<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Generates HTML and XML coverage reports from the unit test run"
    dependsOn("test")

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
        xml.outputLocation.set(jacocoXmlFile)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/test/html"))
    }

    classDirectories.setFrom(mainClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(jacocoExecFile)
}

val jacocoCoverageVerification = tasks.named<JacocoCoverageVerification>("jacocoTestCoverageVerification")

tasks.named<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    group = "verification"
    description = "Fails when unit test coverage drops below the recorded floor"
    dependsOn("test")

    classDirectories.setFrom(mainClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(jacocoExecFile)

    violationRules {
        rule {
            // A regression guard, not a target. Raise it as the suite grows; do not lower it to make a change pass.
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = java.math.BigDecimal("0.20")
            }
            limit {
                counter = "BRANCH"
                value = "COVEREDRATIO"
                minimum = java.math.BigDecimal("0.10")
            }
        }
    }
}

val verifyCoverageReported = tasks.register("verifyCoverageReported") {
    group = "verification"
    description = "Fails unless the JaCoCo report actually matched the classes the tests ran"
    dependsOn("jacocoTestReport")
    val xmlFile = layout.buildDirectory.file("reports/jacoco/test/jacocoTestReport.xml").get().asFile
    doLast {
        if (!xmlFile.isFile) {
            throw org.gradle.api.GradleException("JaCoCo XML report missing at $xmlFile")
        }
        val text = xmlFile.readText()
        val marker = "<counter type=\"LINE\" "
        val counterStart = text.lastIndexOf(marker)
        if (counterStart < 0) {
            throw org.gradle.api.GradleException(
                "No LINE counter in $xmlFile; the report did not analyse any classes."
            )
        }
        val counter = text.substring(counterStart, text.indexOf("/>", counterStart))
        val covered = counter.substringAfter("covered=\"").substringBefore("\"").toLongOrNull()
        if (covered == null || covered <= 0L) {
            throw org.gradle.api.GradleException(
                "JaCoCo reported 0 covered lines; the execution data and class files disagree."
            )
        }
    }
}

tasks.named("check") {
    dependsOn(verifyTestSuiteExecuted, jacocoCoverageVerification, verifyCoverageReported)
}

// -------------------------------------------------------------------------------------------------------------
// Game test source set (never shipped)
//
// The test mod boots a real dedicated server, runs assertions and exits with a marker. It compiles with
// --release 8 because FML 1.7.10 scans every classpath entry with ASM 5.0.3 and silently ignores anything newer.
// -------------------------------------------------------------------------------------------------------------

val gameTestSourceSet = project.extensions.getByType(SourceSetContainer::class.java).create("gameTest")

configurations.getByName(gameTestSourceSet.compileClasspathConfigurationName)
    .extendsFrom(configurations.getByName("compileClasspath"))
configurations.getByName(gameTestSourceSet.runtimeClasspathConfigurationName)
    .extendsFrom(configurations.getByName("runtimeClasspath"))
// Jabel is only for the main source set's syntax. A game-test compile must not load the plugin.
configurations.getByName(gameTestSourceSet.compileClasspathConfigurationName).exclude(
    mapOf("group" to "com.github.GTNewHorizons", "module" to "jabel-javac-plugin")
)
configurations.getByName(gameTestSourceSet.compileClasspathConfigurationName).exclude(
    mapOf("group" to "com.github.GTNewHorizons", "module" to "jabel-stubs")
)
gameTestSourceSet.compileClasspath += mainSourceSet.output
gameTestSourceSet.runtimeClasspath += mainSourceSet.output

afterEvaluate {
    // Copy the main compile classpath's TargetJvmVersion consumer hint, so dependency resolution for the
    // game-test source set follows the same rules as main even though javac emits Java 8 bytecode.
    val targetJvm = TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE
    val mainJvmVersion = configurations.getByName("compileClasspath").attributes.getAttribute(targetJvm)
    if (mainJvmVersion != null) {
        listOf(
            gameTestSourceSet.compileClasspathConfigurationName,
            gameTestSourceSet.runtimeClasspathConfigurationName
        ).forEach { name ->
            configurations.getByName(name).attributes { attribute(targetJvm, mainJvmVersion) }
        }
    }

    // RetroFuturaGradle puts Minecraft and Forge on compileJava's classpath as task output directories rather
    // than in a configuration. Copy that classpath so gameTest can see net.minecraft.*.
    val mainCompile = tasks.named<JavaCompile>("compileJava")
    tasks.named<JavaCompile>(gameTestSourceSet.compileJavaTaskName).configure {
        dependsOn(mainCompile)
        // Jabel is a Java 8 syntax backport for the main sources. The game test is plain Java 8, and leaving the
        // plugin jar on this compile classpath makes javac load it without its ByteBuddy dependencies.
        classpath += mainCompile.get().classpath.filter { file -> !file.name.contains("jabel") }
        options.annotationProcessorPath = files()
    }
}

tasks.named<JavaCompile>(gameTestSourceSet.compileJavaTaskName).configure {
    options.release.set(8)
    options.encoding = "UTF-8"
}

val verifyGameTestBytecode = tasks.register("verifyGameTestBytecode") {
    group = "verification"
    description = "Fails unless the game-test mod is Java 8 bytecode"
    dependsOn(gameTestSourceSet.classesTaskName)
    val classDirs = gameTestSourceSet.output.classesDirs.files.toList()
    doLast {
        var checked = 0
        val tooNew = ArrayList<String>()
        classDirs.forEach { dir ->
            if (dir.isDirectory) {
                dir.walkTopDown()
                    .filter { it.isFile && it.extension == "class" }
                    .forEach { file ->
                        checked++
                        val header = ByteArray(8)
                        val read = file.inputStream().use { it.read(header) }
                        if (read >= 8 && header[0] == 0xCA.toByte() && header[1] == 0xFE.toByte()) {
                            val major = ((header[6].toInt() and 0xFF) shl 8) or (header[7].toInt() and 0xFF)
                            if (major > 52) tooNew.add("${file.name} (version $major)")
                        }
                    }
            }
        }
        if (checked == 0) {
            throw org.gradle.api.GradleException("No game-test classes found; compileGameTestJava produced nothing.")
        }
        if (tooNew.isNotEmpty()) {
            throw org.gradle.api.GradleException(
                "The game-test mod contains class files newer than Java 8; FML would ignore the classpath entry: $tooNew"
            )
        }
    }
}

val gameTestRun = project.hasProperty("gameTest") ||
    gradle.startParameter.taskNames.any { it.contains("gameTestServer") }
val smokeTestRun = project.hasProperty("smokeTest")

if (gameTestRun || smokeTestRun) {
    tasks.withType<JavaExec>().configureEach {
        if (name.startsWith("runClient") || name.startsWith("runServer")) {
            classpath += gameTestSourceSet.output
            systemProperty("fml.queryResult", "confirm")
            // The debug block is disabled by default. Both harness layers need it: the game test asserts it, and a
            // smoke run that reuses the game-test world would otherwise log missing block ids.
            systemProperty("fuzziperipherals.debug", "true")
            if (smokeTestRun) {
                systemProperty("fuzziperipherals.smokeTest", "true")
            } else {
                systemProperty("fuzziperipherals.gameTest", "true")
            }
        }
    }
}

tasks.register("gameTestServer") {
    group = "verification"
    description = "Boots a dedicated server, runs the in-game game test mod, and exits with its result"
    dependsOn(tasks.named("runServer25"))
}

tasks.named("check") {
    dependsOn(gameTestSourceSet.classesTaskName, verifyGameTestBytecode)
}

// The shared GTNH CI workflow runs the plain `runServer` task. That task uses the Java 8 runtime classpath, which
// has no lwjgl3ify; ComputerCraft 3.x requires lwjgl3ify and Java 17+, so it dies with "Missing Mods: lwjgl3ify".
// Forward the alias instead of shipping a task that silently boots without ComputerCraft. `runServer25` labels the
// modern run task, and its `superTask` field is only a label, so there is no dependency cycle.
afterEvaluate {
    if (tasks.findByName("runServer25") != null) {
        tasks.named("runServer") {
            description = "Runs the modded dedicated server on Java 25 with lwjgl3ify (forwards to runServer25)"
            dependsOn("runServer25")
            onlyIf("runServer is a no-op alias for runServer25 in this project") { false }
        }
    }
}

// -------------------------------------------------------------------------------------------------------------
// Generated Lua reference
//
// The reference is generated from @ScriptCallable/@Arg metadata, the same source as getAdvancedMethodsData(). It is
// committed so the wiki and repo pages are reviewable; verifyDocs keeps it from drifting.
// -------------------------------------------------------------------------------------------------------------
val testSourceSet = project.extensions.getByType(SourceSetContainer::class.java).getByName("test")
val referenceDir = layout.projectDirectory.dir("docs/reference")

val generateDocs = tasks.register<JavaExec>("generateDocs") {
    group = "documentation"
    description = "Regenerates docs/reference from the adapter metadata"
    dependsOn("testClasses")
    classpath = testSourceSet.runtimeClasspath
    mainClass.set("com.mrfuzzihead.fuzziperipherals.core.doc.DocGenerator")
    args(referenceDir.asFile.absolutePath)
}

val verifyDocs = tasks.register<JavaExec>("verifyDocs") {
    group = "verification"
    description = "Fails when docs/reference is missing or out of date"
    dependsOn("testClasses")
    classpath = testSourceSet.runtimeClasspath
    mainClass.set("com.mrfuzzihead.fuzziperipherals.core.doc.DocGenerator")
    args("--check", referenceDir.asFile.absolutePath)
}

verifyDocs.configure { mustRunAfter(generateDocs) }

tasks.named("check") {
    dependsOn(verifyDocs)
}
