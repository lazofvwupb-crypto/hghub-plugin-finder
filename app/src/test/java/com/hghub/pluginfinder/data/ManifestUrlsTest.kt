package com.hghub.pluginfinder.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManifestUrlsTest {

    @Test
    fun githubRepoPageBecomesRawManifest() {
        assertEquals(
            "https://raw.githubusercontent.com/CoderL98/hghub-plugins/main/manifest.json",
            ManifestUrls.normalize("https://github.com/CoderL98/hghub-plugins")
        )
    }

    @Test
    fun githubTreeSubdirBecomesRawManifest() {
        assertEquals(
            "https://raw.githubusercontent.com/foo/bar/dev/sub/manifest.json",
            ManifestUrls.normalize("https://github.com/foo/bar/tree/dev/sub/")
        )
    }

    @Test
    fun rawAndPlainHttpsAreKept() {
        val raw = "https://raw.githubusercontent.com/a/b/main/manifest.json"
        assertEquals(raw, ManifestUrls.normalize(raw))
        assertEquals("https://cdn.example.com/m.json", ManifestUrls.normalize("https://cdn.example.com/m.json"))
    }

    @Test
    fun gitlabRepoBecomesRawManifest() {
        assertEquals(
            "https://gitlab.com/foo/bar/-/raw/main/manifest.json",
            ManifestUrls.normalize("https://gitlab.com/foo/bar")
        )
    }

    @Test
    fun invalidInputRejected() {
        assertNull(ManifestUrls.normalize(""))
        assertNull(ManifestUrls.normalize("CoderL98/hghub-plugins"))
        assertNull(ManifestUrls.normalize("ftp://x/y"))
    }

    @Test
    fun normalizeAllDeduplicatesAndReportsRejected() {
        val (ok, bad) = ManifestUrls.normalizeAll(
            listOf(
                "https://github.com/CoderL98/hghub-plugins",
                "https://github.com/CoderL98/hghub-plugins",
                "not-a-url",
                "https://cdn.example.com/m.json"
            )
        )
        assertEquals(2, ok.size)
        assertTrue(ok.contains("https://cdn.example.com/m.json"))
        assertEquals(1, bad.size)
    }

    @Test
    fun repoLabelReadsGithubRawOwnerAndRepo() {
        assertEquals(
            "CoderL98/hghub-plugins",
            ManifestUrls.repoLabel("https://raw.githubusercontent.com/CoderL98/hghub-plugins/main/manifest.json")
        )
    }

    @Test
    fun repoLabelReadsJsdelivrAndGitlab() {
        assertEquals(
            "CoderL98/hghub-plugins",
            ManifestUrls.repoLabel("https://cdn.jsdelivr.net/gh/CoderL98/hghub-plugins@main/manifest.json")
        )
        assertEquals(
            "foo/bar",
            ManifestUrls.repoLabel("https://gitlab.com/foo/bar/-/raw/main/manifest.json")
        )
    }

    @Test
    fun repoLabelFallsBackToHostAndHandlesNull() {
        assertEquals("cdn.example.com", ManifestUrls.repoLabel("https://cdn.example.com/m.json"))
        assertNull(ManifestUrls.repoLabel(null))
        assertNull(ManifestUrls.repoLabel("   "))
    }

    @Test
    fun mirrorOfBuildsJsdelivrUrlForRawGithub() {
        assertEquals(
            "https://cdn.jsdelivr.net/gh/lionlee0724/hghub-plugin@main/manifest.json",
            ManifestUrls.mirrorOf("https://raw.githubusercontent.com/lionlee0724/hghub-plugin/main/manifest.json")
        )
        assertEquals(
            "https://cdn.jsdelivr.net/gh/foo/bar@dev/sub/manifest.json",
            ManifestUrls.mirrorOf("https://raw.githubusercontent.com/foo/bar/dev/sub/manifest.json")
        )
    }

    @Test
    fun mirrorOfReturnsNullForNonRawUrls() {
        assertNull(ManifestUrls.mirrorOf("https://cdn.jsdelivr.net/gh/a/b@main/manifest.json"))
        assertNull(ManifestUrls.mirrorOf("https://gitlab.com/a/b/-/raw/main/manifest.json"))
        assertNull(ManifestUrls.mirrorOf(null))
    }
}
