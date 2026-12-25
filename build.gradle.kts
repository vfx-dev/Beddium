plugins {
    id("com.falsepattern.fpgradle-mc") version "4.1.0"
}

group = "com.ventooth"

minecraft_fp {
    java {
        compatibility = jvmDowngrader
    }

    mod {
        modid = "beddium"
        name = "Beddium"
        rootPkg = "$group.beddium"
    }

    api {
        packages = listOf("api")
    }

    mixin {
        pkg = "mixin.mixins"
    }

    core {
        coreModClass = "asm.CoreLoadingPlugin"
        accessTransformerFile = "beddium_at.cfg"
    }

    tokens {
        tokenClass = "Tags"
    }

    publish {
        changelog = "https://github.com/vfx-dev/Beddium/blob/master/CHANGELOG.md"
        maven {
            repoUrl = "https://mvn.ventooth.com/releases"
            repoName = "venmaven"
        }
        curseforge {
            projectId = "1065808"
            side = Client
            dependencies {
                required("fplib")
                incompatible("lwjgl3ify")
                optional("lumi")
                optional("rple")
                optional("mcpatcher")
                optional("falsetweaks")
                optional("swansong")
            }
        }
        modrinth {
            projectId = "kPtHpb7z"
            dependencies {
                required("fplib")
                incompatible("lwjgl3ify")
                optional("lumi1710")
                optional("rple")
                optional("mcpatcher")
                optional("falsetweaks")
                optional("swansong")
            }
        }
    }
}

tasks.processResources {
    from(file("LICENSE"))
    from(file(".idea/icon.png")) {
        rename { "beddium.png" }
    }
}

repositories {
    exclusive(mavenpattern(), "com.falsepattern")
    exclusive(maven("taumcMirror", "https://mvn.falsepattern.com/taumc"), "org.embeddedt.celeritas")
    exclusive(mega(), "mega")
    exclusive(venmaven(), "com.ventooth")
    cursemavenEX()
}

dependencies {
    apiSplit("com.falsepattern:falsepatternlib-mc1.7.10:1.12.2")

    compileOnlyApi("org.joml:joml:1.10.8")
    compileOnlyApi("it.unimi.dsi:fastutil:8.5.16")

    compileOnlyApi("org.embeddedt.celeritas:celeritas-common:2.6.0-dev.3:downgraded-8")
    shadowImplementation("org.embeddedt.celeritas:celeritas-common:2.6.0-dev.3:downgraded-8") {
        excludeDeps()
    }

    compileOnly("xyz.wagyourtail.jvmdowngrader:jvmdowngrader-java-api:1.3.6:downgraded-8")

    compileOnly("mega:megatraceservice:1.3.0")
    compileOnly("mega:fluidlogged-mc1.7.10:0.1.2:api")

    devOnlyNonPublishable("com.ventooth:swansong-mc1.7.10:1.3.7:dev")

    // netherlicious-3.2.8.jar
    compileOnly(deobfCurse("netherlicious-385860:4363437"))
    // FlenixCitiesCore_[1.7.10]-0.17.0-b139.jar
    compileOnly(deobfCurse("flenixcities-237634:2722234"))

    // iChunUtil-4.2.3.jar
    // Needed for doors mod when testing
//    runtimeOnly(deobfCurse("ichunutil-229060:2338148"))

    // Doors-4.0.1.jar
    compileOnly(deobfCurse("doorsbyichun-229070:2232517"))

    // WelcomeToTheJungle-1.0.9-1.7.10.jar
    // Here for testing the Fast Fog implementation
//    runtimeOnly(deobfCurse("welcometothejungle-246895:2775633"))
}

tasks.processResources.configure {
    into("META-INF/falsepatternlib_repo/mega/megatraceservice/1.3.0/") {
        from(configurations.compileClasspath.map { it.filter { file -> file.name.contains("megatraceservice") } })
    }
}