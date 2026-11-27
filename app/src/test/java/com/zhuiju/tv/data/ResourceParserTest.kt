package com.zhuiju.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResourceParserTest {

    @Test
    fun `parseOnlineVideoSites filters category merges availability and sorts`() {
        val resourcesJson = """
            {
              "version": 1,
              "updated_at": "2026-11-27",
              "resources": [
                {
                  "id": "site-unreachable",
                  "name": "失效站",
                  "url": "https://dead.example.com",
                  "category": "online_video",
                  "summary": "无法访问的站",
                  "tags": [],
                  "scores": { "more": 5.0, "speed": 5.0, "clean": 5.0, "stable": 5.0, "ease": 5.0 },
                  "featured": true
                },
                {
                  "id": "site-good",
                  "name": "好站",
                  "url": "https://good.example.com",
                  "category": "online_video",
                  "summary": "高清无广告",
                  "summary_short": "高清无广告",
                  "tags": ["4K"],
                  "scores": { "more": 5.0, "speed": 4.5, "clean": 5.0, "stable": 4.5, "ease": 4.5 },
                  "featured": true
                },
                {
                  "id": "not-online-video",
                  "name": "开源工具",
                  "url": "https://github.com/example/repo",
                  "category": "open_source",
                  "summary": "不应被收录",
                  "tags": [],
                  "scores": { "more": 5.0, "speed": 5.0, "clean": 5.0, "stable": 5.0, "ease": 5.0 },
                  "featured": true
                }
              ]
            }
        """.trimIndent()

        val availabilityJson = """
            {
              "version": 1,
              "generated_at": "2026-11-27T09:20:53Z",
              "results": [
                {
                  "resource_id": "site-unreachable",
                  "status": "unreachable",
                  "response_ms": null
                },
                {
                  "resource_id": "site-good",
                  "status": "reachable",
                  "final_url": "https://www.good.example.com/",
                  "response_ms": 320
                }
              ]
            }
        """.trimIndent()

        val parsed = ResourceParser.parseOnlineVideoSites(resourcesJson, availabilityJson)

        assertEquals(2, parsed.size)
        assertEquals("site-good", parsed[0].id)
        assertEquals("https://www.good.example.com/", parsed[0].url)
        assertTrue(parsed[0].isReachable)
        assertEquals(5, parsed[0].stars)
        assertFalse(parsed[0].needsProxy)

        assertEquals("site-unreachable", parsed[1].id)
        assertTrue(parsed[1].isUnreachable)
    }
}
