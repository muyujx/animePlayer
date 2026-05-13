import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractJLinkTask
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.plugin.compose)
    alias(libs.plugins.kotlin.plugin.serialization)
}

dependencies {
    implementation(project(":app:shared:application"))
    implementation(project(":app:shared:ui-foundation"))
    implementation(project(":app:shared:datasource-bangumi"))
    implementation(project(":app:shared:video-source"))
    implementation(project(":utils:logging"))
    implementation(compose.desktop.currentOs)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.jna)
    implementation(libs.jna.platform)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.vlcj)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
}

compose.desktop {
    application {
        mainClass = "com.animeplayer.MainKt"

        jvmArgs(
            "-Xmx512m",
            "-Dorg.slf4j.simpleLogger.defaultLogLevel=TRACE",
            "-Dsun.java2d.metal=true",
            "-Djogamp.debug.JNILibLoader=true", // JCEF 加载 native 库的日志, 方便 debug
            // JCEF
            "--add-opens=java.desktop/java.awt.peer=ALL-UNNAMED",
            "--add-opens=java.desktop/sun.awt=ALL-UNNAMED",
            "-XX:+EnableDynamicAgentLoading", // ByteBuddy agent
        )
        if (getOs() == Os.MacOS) {
            jvmArgs(
                "--add-opens=java.desktop/sun.lwawt=ALL-UNNAMED",
                "--add-opens=java.desktop/sun.lwawt.macosx=ALL-UNNAMED",
            )
        }

        nativeDistributions {
            System.getenv("ANI_COMPOSE_JAVA_HOME")?.let {
                javaHome = it
            }
            modules(
                "jdk.unsupported", // sun.misc.Unsafe used by androidx datastore
                "java.management", // javax.management.MBeanRegistrationException
                "java.net.http",
                "jcef",
                "gluegen.rt",
                "jogl.all",
                "java.instrument", // ByteBuddy, for disabling PagingLogger
                "jdk.security.auth", // com.sun.security.auth.module.UnixSystem used by dbus-java SASL auth
            )

            appResourcesRootDir.set(file("appResources"))
            targetFormats(TargetFormat.Msi)
            packageName = "AnimePlayer"
        }
    }
}

afterEvaluate {
    val os = getOs()
    when (os) {
        Os.Windows -> {
            tasks.named("createRuntimeImage", AbstractJLinkTask::class) {
                val dirsNames = listOf(
                    // From your (JBR's) Java Home to Packed Java Home
                    "bin/jcef_helper.exe" to "bin/jcef_helper.exe",
                    "bin/icudtl.dat" to "bin/icudtl.dat",
                    "bin/v8_context_snapshot.bin" to "bin/v8_context_snapshot.bin",
                )

                dirsNames.forEach { (sourcePath, destPath) ->
                    val source = File(javaHome.get()).resolve(sourcePath)
                    inputs.file(source)
                    val dest = destinationDir.file(destPath)
                    outputs.file(dest)
                    doLast("copy $sourcePath") {
                        source.copyTo(dest.get().asFile)
                        logger.info("Copied $source to $dest")
                    }
                }
            }
        }

        Os.MacOS -> {
            tasks.named("createReleaseDistributable", AbstractJPackageTask::class) {
                val dirsNames = listOf(
                    // From your (JBR's) Java Home to Packed Java Home 
                    "../Frameworks" to "Contents/runtime/Contents",
                )

                dirsNames.forEach { (sourcePath, destPath) ->
                    val source = File(javaHome.get()).resolve(sourcePath).normalize()
                    inputs.dir(source)
                    doLast("copy $sourcePath") {
                        val appBundle =
                            destinationDir.get().asFile.walk().find { it.name.endsWith(".app") && it.isDirectory }
                        var dest = appBundle?.resolve(destPath)?.normalize()
                            ?: throw GradleException("Cannot find .app bundle in $appBundle")
                        ProcessBuilder().run {
                            command("cp", "-r", source.absolutePath, dest.absolutePath)
                            inheritIO()
                            start()
                        }.waitFor().let {
                            if (it != 0) {
                                throw GradleException("Failed to copy $sourcePath")
                            }
                        }
                        logger.info("Copied $source to $dest")
                    }
                }
            }
        }

        Os.Linux -> {}
        Os.Unknown -> {}
    }
}

afterEvaluate {
    tasks.named("run", JavaExec::class) {
        configureDevProperties()
    }
}

fun JavaExec.configureDevProperties() {
    this.jvmArgs(
        "-Xmx512m",
        "-XX:+EnableDynamicAgentLoading",
    )
    systemProperty("org.slf4j.simpleLogger.defaultLogLevel", "TRACE")
    systemProperty("kotlinx.coroutines.debug", "on")
}
