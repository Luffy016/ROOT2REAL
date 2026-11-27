// Pure Kotlin/JVM: no Android dependencies, so all rules are testable on the JVM (03-architecture §3.3).
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}
kotlin { jvmToolchain(21) }
dependencies {
    implementation(libs.serialization.json)
    testImplementation(libs.kotlin.test)
}
