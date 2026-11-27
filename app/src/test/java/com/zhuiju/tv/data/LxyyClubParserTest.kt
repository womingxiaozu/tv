package com.zhuiju.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class LxyyClubParserTest {

    @Test
    fun `parseRanking parses items`() {
        val raw = """
            {"available":true,"items":[{"mediaType":"tv","people":102,"title":"兰香如故"}]}
        """.trimIndent()
        val items = LxyyParser.parseRanking(raw)
        assertEquals(1, items.size)
        assertEquals("兰香如故", items[0].title)
    }

    @Test
    fun `parseSearch handles string and numeric ids`() {
        val raw = """
            {"keyword":"蜘蛛侠","page":1,"results":[
              {"id":"35056","name":"蜘蛛侠","remarks":"高清","source":"mj","source_name":"4k60帧🔥","type":"科幻"},
              {"id":8438,"name":"蜘蛛侠：崭新之日","remarks":"预告","source":"qilin","source_name":"官采蓝光","type":"其他片"}
            ]}
        """.trimIndent()
        val items = LxyyParser.parseSearch(raw)
        assertEquals(2, items.size)
        assertEquals("35056", items[0].id)
        assertEquals("mj", items[0].source)
        assertEquals("8438", items[1].id)
    }

    @Test
    fun `parseDetail extracts playable m3u8 episodes and strips html`() {
        val raw = """
            {"details":[{
              "id":"35056",
              "name":"蜘蛛侠",
              "actor":"托比·马奎尔",
              "area":"美国",
              "content":"<p>经典电影</p>",
              "episodes":[{"group":"mjzy","episodes":[{"name":"正片","url":"https://mujizybf08.com/index.m3u8"}]}]
            }]}
        """.trimIndent()
        val detail = LxyyParser.parseDetail(raw)
        assertNotNull(detail)
        assertEquals("经典电影", detail!!.content)
        assertEquals(1, detail.groups.size)
        assertEquals("https://mujizybf08.com/index.m3u8", detail.groups[0].episodes[0].url)
    }
}
