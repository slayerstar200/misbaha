package com.misbaha.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateTest {
    private val base = "https://github.com/slayerstar200/misbaha/releases/download/v2/"
    private fun json(pre: Boolean) = """{"tag_name":"v2.0","prerelease":$pre,"draft":false,"body":"x","assets":[
        {"name":"alridwan-20.apk","browser_download_url":"${base}alridwan-20.apk"},
        {"name":"alridwan-20.apk.sha256","browser_download_url":"${base}alridwan-20.apk.sha256"}]}"""

    @Test fun readsManifest() {
        val u = UpdateManager.parseManifest("50\n1.50.0\nnotes")!!
        assertEquals(50L, u.code)
        assertEquals("https://github.com/slayerstar200/misbaha/releases/download/v1.50.0/alridwan-50.apk", u.apkUrl)
    }
    @Test fun rejectsBadManifest() = assertNull(UpdateManager.parseManifest("50\n../x"))

    @Test fun readsVersionCode() = assertEquals(20L, UpdateManager.parse(json(false))?.code)
    @Test fun ignoresPrerelease() = assertNull(UpdateManager.parse(json(true)))
    @Test fun ignoresDraft() =
        assertNull(UpdateManager.parse(json(false).replace("\"draft\":false", "\"draft\":true")))
    @Test fun requiresChecksumFile() =
        assertNull(UpdateManager.parse(json(false).replace("alridwan-20.apk.sha256\",", "other.txt\",")))
    @Test fun rejectsForeignDownloadHost() =
        assertNull(UpdateManager.parse(json(false).replace("github.com/slayerstar200", "example.com/x")))
}
