package com.music.ochord.data.innertube

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryArtistTest {
    @Test fun libraryGridAndListKeepFirstLinkedArtistIntact() {
        val credits = """{"runs":[
            {"text":"Album • "},
            {"text":"One & Two","navigationEndpoint":{"browseEndpoint":{"browseId":"UC1"}}},
            {"text":", "},
            {"text":"Three","navigationEndpoint":{"browseEndpoint":{"browseId":"UC3"}}}
        ]}"""
        val response = Json.parseToJsonElement("""
            {"contents":[
                {"musicTwoRowItemRenderer":{
                    "navigationEndpoint":{"browseEndpoint":{"browseId":"MPRE1"}},
                    "title":{"runs":[{"text":"Grid"}]},
                    "subtitle":$credits
                }},
                {"musicResponsiveListItemRenderer":{
                    "navigationEndpoint":{"browseEndpoint":{"browseId":"MPRE2"}},
                    "flexColumns":[
                        {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"List"}]}}},
                        {"musicResponsiveListItemFlexColumnRenderer":{"text":$credits}}
                    ]
                }}
            ]}
        """)
        val cards = InnertubeParser.parseLibraryItems(response)
        assertEquals(listOf("One & Two", "One & Two"), cards.map { it.libraryArtist })
    }
}
