package com.zhuiju.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class KanmovieParserTest {

    @Test
    fun `parseSuggest parses kanmovie search items`() {
        val raw = """
            {"list":[
              {"apiId":"360zy.com~60174","sourceKey":"360zy.com","sourceName":"","name":"蜘蛛侠","remarks":"正片","typeName":"科幻片"}
            ]}
        """.trimIndent()
        val items = KanmovieParser.parseSuggest(raw)
        assertEquals(1, items.size)
        assertEquals("360zy.com~60174", items[0].id)
        assertEquals(VodProvider.KANMOVIE, items[0].provider)
        assertEquals("360zy.com", items[0].sourceName)
    }

    @Test
    fun `parseDetail parses multi-group maccms playFrom and playUrl`() {
        val raw = """
            {"video":{
              "name":"蜘蛛侠",
              "actor":"托比·马奎尔",
              "area":"美国",
              "content":"<p>科幻经典</p>",
              "playFrom":"360zy${'$'}${'$'}${'$'}备用线路",
              "playUrl":"第1集${'$'}https://vod.example.com/1.m3u8#第2集${'$'}https://vod.example.com/2.m3u8${'$'}${'$'}${'$'}正片${'$'}https://cdn.example.com/full.m3u8"
            }}
        """.trimIndent()
        val detail = KanmovieParser.parseDetail(raw)
        assertNotNull(detail)
        assertEquals("科幻经典", detail!!.content)
        assertEquals(2, detail.groups.size)
        assertEquals("360zy", detail.groups[0].group)
        assertEquals(2, detail.groups[0].episodes.size)
        assertEquals("https://vod.example.com/1.m3u8", detail.groups[0].episodes[0].url)
        assertEquals("备用线路", detail.groups[1].group)
        assertEquals(1, detail.groups[1].episodes.size)
    }
}
