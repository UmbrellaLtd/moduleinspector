dependencies {
    api(project(":core-domain"))
    implementation(projects.commons)
    // external dependency must be ignored:
    implementation("com.google.code.gson:gson:2.11.0")
}
