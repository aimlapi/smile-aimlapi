/*
 * Copyright (c) 2026 Haifeng Li. All rights reserved.
 *
 * SPDX-License-Identifier: BUSL-1.1
 *
 * This software is licensed under the Business Source License version 1.1 (BSL 1.1).
 * Use of this work is governed by the BSL 1.1 terms and conditions set forth in
 * the studio/LICENSE file (or LICENSE file in standalone distributions) and at
 * https://mariadb.com/bsl11.
 *
 * Use of this work is strictly for evaluation and/or non-production purposes.
 * For commercial production use, please contact sales@aihalo.dev.
 *
 * Effective on the Change Date (four years from the first publication of this
 * version), this file automatically converts to the GNU Affero General Public
 * License version 3.0 (AGPLv3) or later.
 */
package smile.studio;

import java.net.URI;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import tools.jackson.core.json.JsonReadFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the bundled {@code conf/mcp.json} that Studio connects to at startup.
 *
 * @author Haifeng Li
 */
public class BundledMcpConfigTest {
    /** The bundled MCP config, relative to the repository root (the test working dir). */
    private static final Path CONFIG = Path.of("studio/src/universal/conf/mcp.json");

    private static JsonNode servers() throws Exception {
        var mapper = JsonMapper.builder().enable(JsonReadFeature.ALLOW_JAVA_COMMENTS).build();
        JsonNode servers = mapper.readTree(CONFIG.toFile()).get("servers");
        assertNotNull(servers, "mcp.json must have a servers map");
        return servers;
    }

    @Test
    public void testAimlapiServerIsListedButDisabled() throws Exception {
        // Given
        JsonNode servers = servers();

        // When
        JsonNode aimlapi = servers.get("aimlapi");

        // Then: listed, but off until the user opts in, so startup never
        // tries to connect for users who have not configured it.
        assertNotNull(aimlapi, "aimlapi server must be listed");
        assertEquals("streamable-http", aimlapi.get("type").asString());
        assertTrue(aimlapi.path("disabled").asBoolean(false), "aimlapi must be disabled by default");
    }

    @Test
    public void testAimlapiServerUsesExactHostWithoutInlineSecret() throws Exception {
        // Given
        JsonNode aimlapi = servers().get("aimlapi");
        assertNotNull(aimlapi);

        // When
        URI url = URI.create(aimlapi.get("url").asString());

        // Then: https on the exact host, and no credential baked into the bundled file.
        assertEquals("https", url.getScheme());
        assertEquals("mcp.aimlapi.com", url.getHost());
        assertEquals(-1, url.getPort());
        assertEquals("/mcp", url.getPath());
        assertNull(url.getUserInfo());
        assertNull(url.getQuery());
        assertNull(aimlapi.get("headers"), "no Authorization header in the bundled config");
        assertNull(aimlapi.get("env"));
        assertFalse(aimlapi.toString().toLowerCase().contains("bearer"));
    }

    @Test
    public void testExistingDefaultsAreUnchanged() throws Exception {
        // Given
        JsonNode servers = servers();

        // When
        JsonNode exa = servers.get("exa");

        // Then: Exa stays the enabled web-search default.
        assertNotNull(exa);
        assertEquals("https://mcp.exa.ai/mcp", exa.get("url").asString());
        assertFalse(exa.path("disabled").asBoolean(false));
        assertNotNull(servers.get("chrome-devtools"));
    }
}
