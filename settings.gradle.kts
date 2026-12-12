pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://www.jitpack.io") }
    }
}
rootProject.name = "mido-tachiyomi-extensions"

// Every directory extensions/<lang>/<site> containing a build.gradle.kts is
// included automatically, so adding a site does not require editing this file.
val extensionsDir = file("extensions")
if (extensionsDir.isDirectory) {
    extensionsDir.walkTopDown()
        .maxDepth(3)
        .filter { it.isFile && it.name == "build.gradle.kts" }
        .map { it.parentFile }
        .sortedBy { it.path }
        .forEach { moduleDir ->
            val relative = moduleDir.relativeTo(rootDir).path.replace(File.separatorChar, ':')
            include(":$relative")
        }
}
