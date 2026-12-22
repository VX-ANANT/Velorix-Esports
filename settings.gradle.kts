pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
buildscript {
    configurations.all {
        resolutionStrategy.eachDependency {
            fun isOlderThan(current: String?, target: String): Boolean {
                if (current.isNullOrBlank()) return false
                val cParts = current.substringBefore("-").split(".").mapNotNull { it.toIntOrNull() }
                val tParts = target.substringBefore("-").split(".").mapNotNull { it.toIntOrNull() }
                val maxLen = maxOf(cParts.size, tParts.size)
                for (i in 0 until maxLen) {
                    val c = cParts.getOrElse(i) { 0 }
                    val t = tParts.getOrElse(i) { 0 }
                    if (c != t) return c < t
                }
                return false
            }

            val group = requested.group
            val name = requested.name
            val version = requested.version
            when {
                group == "org.bouncycastle" && name.endsWith("-jdk18on") && isOlderThan(version, "1.87") -> {
                    useVersion("1.87")
                    because("Patch critical/high Bouncy Castle CVEs")
                }
                group == "io.netty" && version != null && version.startsWith("4.1.") && isOlderThan(version, "4.1.142.Final") -> {
                    useVersion("4.1.142.Final")
                    because("Patch critical/high Netty 4.1.x CVEs")
                }
                group == "io.netty" && version != null && version.startsWith("4.2.") && isOlderThan(version, "4.2.22.Final") -> {
                    useVersion("4.2.22.Final")
                    because("Patch critical/high Netty 4.2.x CVEs")
                }
                group == "com.google.guava" && name == "guava" -> {
                    val target = if (version?.endsWith("-android") == true) "33.8.0-android" else "33.8.0-jre"
                    if (isOlderThan(version, target)) {
                        useVersion(target)
                        because("Patch high Guava deserialization OOM CVE-2026-102554")
                    }
                }
                group == "org.jdom" && name == "jdom2" && isOlderThan(version, "2.0.6.1") -> {
                    useVersion("2.0.6.1")
                    because("Patch high JDOM2 XXE vulnerability CVE-2021-33813")
                }
                group == "org.bitbucket.b_c" && name == "jose4j" && isOlderThan(version, "0.9.7") -> {
                    useVersion("0.9.7")
                    because("Patch high jose4j compressed JWE DoS CVE-2024-29371")
                }
                group == "org.apache.commons" && name == "commons-compress" && isOlderThan(version, "1.28.0") -> {
                    useVersion("1.28.0")
                    because("Patch Apache Commons Compress DoS CVEs")
                }
                group == "com.google.protobuf" && (name == "protobuf-java" || name == "protobuf-java-util") -> {
                    if (version != null && version.startsWith("3.") && isOlderThan(version, "3.25.9")) {
                        useVersion("3.25.9")
                        because("Patch Protobuf 3.x parsing DoS CVEs (incl. CVE-2024-7254)")
                    } else if (version != null && version.startsWith("4.") && isOlderThan(version, "4.34.2")) {
                        useVersion("4.34.2")
                        because("Patch Protobuf 4.x parsing DoS CVEs")
                    }
                }
                // Apache HttpComponents Client 4.5.x: CVE-2020-13956 (Dependabot alert #55)
                group == "org.apache.httpcomponents" && (name == "httpclient" || name == "httpmime") && version != null && version.startsWith("4.5.") && isOlderThan(version, "4.5.14") -> {
                    useVersion("4.5.14")
                    because("Patch moderate Apache HttpClient URI validation CVE-2020-13956")
                }
            }
        }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "Velorix"
include(":app")
