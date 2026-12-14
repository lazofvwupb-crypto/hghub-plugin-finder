pluginManagement {
    repositories {
        google()
        // 国内镜像优先，避免直连 repo.maven.apache.org（本机被 403 拦截）
        maven { url = uri("https://maven.aliyun.com/repository/central/") }
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin/") }
        maven { url = uri("https://mirrors.huaweicloud.com/repository/maven/") }
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://maven.aliyun.com/repository/central/") }
        maven { url = uri("https://maven.aliyun.com/repository/google/") }
        maven { url = uri("https://mirrors.huaweicloud.com/repository/maven/") }
    }
}
rootProject.name = "HGhubPluginFinder"
include(":app")
