package me.philippheuer.projectcfg.domain

import java.io.Serializable

/**
 * A license that is written into the published POM.
 *
 * Use one of the predefined [ProjectLicense] entries, or [CustomProjectLicense] for anything else.
 */
interface IProjectLicense : Serializable {
    /**
     * SPDX license identifier, e.g. `MIT` or `Apache-2.0`
     */
    val spdxId: String

    /**
     * License name as written into the POM, should match the SPDX full name so SBOM tools can resolve it
     */
    val licenseName: String

    /**
     * License URL as written into the POM
     */
    val url: String
}

/**
 * A license that is not covered by [ProjectLicense].
 */
data class CustomProjectLicense(
    override val spdxId: String,
    override val licenseName: String,
    override val url: String,
) : IProjectLicense
