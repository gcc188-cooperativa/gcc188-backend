plugins {
    java
    jacoco
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
}

group = "br.ufla.cooperativa"

java {
    toolchain { languageVersion = JavaLanguageVersion.of(25) }
}

tasks.withType<JavaCompile>().configureEach {
    // Warnings de unchecked/depreciação no código do projeto quebram o build.
    options.compilerArgs.addAll(listOf("-Xlint:unchecked", "-Xlint:deprecation", "-Werror"))
}

repositories {
    maven {
        name = "GitHubPackages"
        url = uri("https://maven.pkg.github.com/gcc188-cooperativa/gcc188-api-contract")
        credentials {
            username = providers.gradleProperty("gpr.user")
                .orElse(providers.environmentVariable("GITHUB_ACTOR"))
                .orNull
            password = providers.gradleProperty("gpr.key")
                .orElse(providers.environmentVariable("GITHUB_TOKEN"))
                .orNull
        }
    }
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")
    implementation(libs.nimbus.jose.jwt)
    implementation(libs.api.contract)

    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation(libs.archunit.junit5)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)

    // Ambivalência Docker/Podman: se não houver socket Docker padrão, tenta o socket do Podman.
    if (System.getenv("DOCKER_HOST").isNullOrBlank()) {
        val dockerSocket = file("/var/run/docker.sock")
        val podmanCandidates = mutableListOf<File>()
        System.getenv("XDG_RUNTIME_DIR")?.let { podmanCandidates += file("$it/podman/podman.sock") }
        podmanCandidates += file("/run/podman/podman.sock")
        file("/run/user").listFiles()?.forEach { u -> podmanCandidates += file("${u.absolutePath}/podman/podman.sock") }
        val podmanSocket = podmanCandidates.firstOrNull { it.exists() }
        if (!dockerSocket.exists() && podmanSocket != null) {
            environment("DOCKER_HOST", "unix://${podmanSocket.absolutePath}")
            environment("TESTCONTAINERS_RYUK_DISABLED", "true")
        }
    }
}

// Testes unitários e de arquitetura, sem Testcontainers (usado no pre-push e disponível localmente).
tasks.register<Test>("unitTest") {
    description = "Executa somente os testes unitários e de arquitetura, sem Docker/Podman."
    group = "verification"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    filter {
        excludeTestsMatching("*IntegrationTest")
        excludeTestsMatching("br.ufla.cooperativa.MigracaoAtualizacaoTest")
    }
}

tasks.jacocoTestReport {
    reports {
        xml.required.set(true)
        csv.required.set(true)
        html.required.set(true)
    }
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    violationRules {
        rule {
            limit {
                counter = "INSTRUCTION"
                value = "COVEREDRATIO"
                minimum = "0.95".toBigDecimal()
            }
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.95".toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}

tasks.bootBuildImage {
    val owner = providers.environmentVariable("GITHUB_REPOSITORY_OWNER").orElse("gcc188-cooperativa").get().lowercase()
    imageName = "ghcr.io/$owner/gcc188-backend:${project.version}"
    environment.put("BP_JVM_VERSION", "25")
    // Inclui o thc, usado pelo healthcheck do Compose (THC_PORT/THC_PATH).
    // O builder padrão não traz o health-checker; ele é adicionado ao final da ordem.
    buildpacks = listOf(
        "urn:cnb:builder:paketo-buildpacks/java",
        "docker://paketobuildpacks/health-checker:2.14.6",
    )
    environment.put("BP_HEALTH_CHECKER_ENABLED", "true")
}
