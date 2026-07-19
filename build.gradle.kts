plugins {
    application
    idea
}

group = "com.moduleinspector"
version = "0.1.0"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

dependencies {
    implementation("com.google.code.gson:gson:2.11.0") {
        // error_prone_annotations are compile-time-only annotations (CLASS retention)
        // that Gson does not need at runtime; keep them off our classpath.
        exclude(group = "com.google.errorprone", module = "error_prone_annotations")
    }
}

testing {
    suites {
        val test by getting(JvmTestSuite::class) {
            useJUnitJupiter("5.10.3")
        }
    }
}

application {
    mainClass = "com.moduleinspector.Main"
    // Safety net against "Can't create offscreen surface" under X pixmap pressure (see Main).
    applicationDefaultJvmArgs = listOf("-Dsun.java2d.pmoffscreen=false")
}
