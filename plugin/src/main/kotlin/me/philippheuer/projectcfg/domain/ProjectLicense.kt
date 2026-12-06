package me.philippheuer.projectcfg.domain

/**
 * Common licenses, using the SPDX identifiers and full names (https://spdx.org/licenses/).
 */
enum class ProjectLicense(
    override val spdxId: String,
    override val licenseName: String,
    override val url: String,
) : IProjectLicense {
    MIT("MIT", "MIT License", "https://opensource.org/license/mit"),
    APACHE_2_0("Apache-2.0", "Apache License 2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    BSD_2_CLAUSE("BSD-2-Clause", "BSD 2-Clause \"Simplified\" License", "https://opensource.org/license/bsd-2-clause"),
    BSD_3_CLAUSE("BSD-3-Clause", "BSD 3-Clause \"New\" or \"Revised\" License", "https://opensource.org/license/bsd-3-clause"),
    EPL_2_0("EPL-2.0", "Eclipse Public License 2.0", "https://www.eclipse.org/legal/epl-2.0/"),
    MPL_2_0("MPL-2.0", "Mozilla Public License 2.0", "https://www.mozilla.org/en-US/MPL/2.0/"),
    GPL_3_0_ONLY("GPL-3.0-only", "GNU General Public License v3.0 only", "https://www.gnu.org/licenses/gpl-3.0.html"),
    LGPL_3_0_ONLY("LGPL-3.0-only", "GNU Lesser General Public License v3.0 only", "https://www.gnu.org/licenses/lgpl-3.0.html"),
    AGPL_3_0_ONLY("AGPL-3.0-only", "GNU Affero General Public License v3.0 only", "https://www.gnu.org/licenses/agpl-3.0.html"),
    UNLICENSE("Unlicense", "The Unlicense", "https://unlicense.org/"),
}
