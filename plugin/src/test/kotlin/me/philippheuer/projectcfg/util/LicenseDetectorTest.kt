package me.philippheuer.projectcfg.util

import me.philippheuer.projectcfg.domain.IProjectLicense
import me.philippheuer.projectcfg.domain.ProjectLicense
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LicenseDetectorTest {

    @Test
    fun testMit() {
        assertEquals(ProjectLicense.MIT, LicenseDetector.detectFromText("MIT License\n\nCopyright (c) 2021 Someone\n"))
        assertEquals(ProjectLicense.MIT, LicenseDetector.detectFromText("The MIT License (MIT)\r\n\r\nCopyright"))
        assertEquals(ProjectLicense.MIT, LicenseDetector.detectFromText("# MIT License\n"))
    }

    @Test
    fun testApache() {
        val text = "\n                                 Apache License\n                           Version 2.0, January 2004\n"
        assertEquals(ProjectLicense.APACHE_2_0, LicenseDetector.detectFromText(text))
    }

    @Test
    fun testBsd() {
        assertEquals(ProjectLicense.BSD_3_CLAUSE, LicenseDetector.detectFromText("BSD 3-Clause License\n\nCopyright"))
        assertEquals(ProjectLicense.BSD_2_CLAUSE, LicenseDetector.detectFromText("BSD 2-Clause License\n\nCopyright"))
    }

    @Test
    fun testUnknownOrGpl() {
        assertNull(LicenseDetector.detectFromText("Proprietary - all rights reserved"))
        assertNull(LicenseDetector.detectFromText("                    GNU GENERAL PUBLIC LICENSE\n                       Version 3, 29 June 2007"))
        assertNull(LicenseDetector.detectFromText(""))
    }

    @Test
    fun testDetectFromDirs(@TempDir tmp: File) {
        val project = ProjectBuilder.builder().withProjectDir(tmp).build()
        val sub = File(tmp, "sub").apply { mkdirs() }
        fun detect() = LicenseDetector.detect(project.providers, project.objects, sub, tmp).get()

        assertEquals(emptyList<IProjectLicense>(), detect())

        File(tmp, "LICENSE").writeText("MIT License\n")
        assertEquals(listOf(ProjectLicense.MIT), detect())

        // subproject file wins over the root file
        File(sub, "LICENSE.md").writeText("Apache License\nVersion 2.0, January 2004\n")
        assertEquals(listOf(ProjectLicense.APACHE_2_0), detect())
    }
}
