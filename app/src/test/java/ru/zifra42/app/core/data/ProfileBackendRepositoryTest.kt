package ru.zifra42.app.core.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ProfileBackendRepositoryTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parseServerProfileJson_readsFlagsAndDigestDays() {
        val raw = """
            {
              "status": "ok",
              "user": {
                "notify_morning": 1,
                "notify_changes": true,
                "notify_before_pair": 0,
                "notify_marks": 1,
                "notify_assignments": false,
                "digest_days": "1,2,3,4,5"
              },
              "stats": {
                "group_users": 14
              }
            }
        """.trimIndent()
        val parsed = parseServerProfileJson(json.parseToJsonElement(raw).jsonObject)
        assertNotNull(parsed)
        assertEquals(true, parsed!!.notifyMorning)
        assertEquals(true, parsed.notifyChanges)
        assertEquals(false, parsed.notifyBeforePair)
        assertEquals(true, parsed.notifyMarks)
        assertEquals(false, parsed.notifyAssignments)
        assertEquals(setOf(1, 2, 3, 4, 5), parsed.digestDays)
        assertEquals(14, parsed.groupBotUsers)
        assertEquals(3, parsed.enabledCount(includeEios = true))
        assertEquals(2, parsed.enabledCount(includeEios = false))
    }

    @Test
    fun parseAcademicCalendarJson_computesCountdownsAndProgress() {
        val raw = """
            {
              "ok": true,
              "profile_calendar": {
                "semester": "1 семестр 2026/2027",
                "start": "2026-09-01",
                "session": "2026-12-20",
                "vacation": "2026-12-30"
              }
            }
        """.trimIndent()
        val parsed = parseAcademicCalendarJson(
            json.parseToJsonElement(raw).jsonObject,
            today = LocalDate.of(2026, 12, 10),
        )
        assertNotNull(parsed)
        assertEquals("1 семестр 2026/2027", parsed!!.semester)
        assertEquals("10", parsed.sessionValue)
        assertEquals("20", parsed.vacationValue)
        assertTrue(parsed.sessionCaption.contains("10"))
        assertEquals(83, parsed.progressPct)
    }

    @Test
    fun parseServerNewsFeedJson_extractsSectionsAndReactions() {
        val raw = """
            {
              "status": "ok",
              "posts": [
                {
                  "id": 42,
                  "kind": "updates",
                  "title": "Обновление 0.7.0",
                  "body": "Подробности",
                  "version": "v0.7.0",
                  "published_at": "2026-12-23T19:00:00Z",
                  "unread": true,
                  "sections": {
                    "features": ["Календарь оценок"],
                    "fixes": ["Фильтр нулей"],
                    "known_issues": []
                  },
                  "reactions": [
                    { "emoji": "👍", "count": 5, "reacted": true }
                  ]
                }
              ]
            }
        """.trimIndent()
        val items = parseServerNewsFeedJson(json.parseToJsonElement(raw).jsonObject)
        assertEquals(1, items.size)
        assertEquals("v0.7.0", items[0].version)
        assertTrue(items[0].unread)
        assertEquals(listOf("Календарь оценок"), items[0].features)
        assertEquals(listOf("Фильтр нулей"), items[0].fixes)
        assertEquals("👍", items[0].reactions[0].emoji)
        assertEquals(5, items[0].reactions[0].count)
        assertTrue(items[0].reactions[0].reacted)
    }

    @Test
    fun parseGitHubReleasesAsNews_skipsDraftsAndExtractsBullets() {
        val raw = """
            [
              {
                "tag_name": "v0.7.0",
                "name": "Цифра 42 v0.7.0",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-12-23T19:10:00Z",
                "html_url": "https://github.com/example/repo/releases/tag/v0.7.0",
                "body": "## Что нового\n- Календарь предмета\n- Новости и обновления\n| file | sha256 |"
              },
              {
                "tag_name": "v0.8.0-draft",
                "draft": true,
                "body": "- hidden"
              }
            ]
        """.trimIndent()
        val items = parseGitHubReleasesAsNews(raw, json)
        assertEquals(1, items.size)
        assertEquals("v0.7.0", items[0].version)
        assertTrue(items[0].isFromGitHubFallback)
        assertEquals(listOf("Календарь предмета", "Новости и обновления"), items[0].features)
    }

    @Test
    fun parseGitHubReleasesAsNews_stripsPlaceholdersBackticksAndRedundantBetas() {
        val raw = """
            [
              {
                "tag_name": "v0.7.0",
                "name": "Цифра 42 v0.7.0",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-12-23T19:10:00Z",
                "body": "## Что нового\n- **Календарь** с `Room` кэшем\n- Нет\n## Исправлено\n- Убраны нули\n## Известные проблемы\n- None"
              },
              {
                "tag_name": "v0.7.0-beta.1",
                "name": "Beta 1",
                "draft": false,
                "prerelease": true,
                "published_at": "2026-12-23T18:00:00Z",
                "body": "- Old beta"
              }
            ]
        """.trimIndent()
        val items = parseGitHubReleasesAsNews(raw, json)
        assertEquals(1, items.size)
        assertEquals(listOf("Календарь с Room кэшем"), items[0].features)
        assertEquals(listOf("Убраны нули"), items[0].fixes)
        assertTrue(items[0].knownIssues.isEmpty())
    }

    @Test
    fun parseDigestSummaryJson_readsTodayAndWeekBars() {
        val raw = """
            {
              "status": "ok",
              "today": { "pair_count": 3, "start_time": "09:55", "end_time": "14:30", "windows_count": 0 },
              "week": {
                "total_pairs": 14,
                "study_days": 5,
                "free_days": 1,
                "busiest_day": "Среда",
                "busiest_count": 4,
                "days": [
                  { "date": "2026-12-21", "short_label": "Пн", "pairs": 2, "is_today": false },
                  { "date": "2026-12-23", "short_label": "Ср", "pairs": 4, "is_today": true }
                ]
              }
            }
        """.trimIndent()
        val parsed = parseDigestSummaryJson(json.parseToJsonElement(raw).jsonObject)
        assertNotNull(parsed)
        assertEquals(3, parsed!!.todayPairs)
        assertEquals("09:55", parsed.todayStart)
        assertEquals(14, parsed.weekTotal)
        assertEquals(2, parsed.days.size)
        assertTrue(parsed.days[1].isToday)
    }

    @Test
    fun resolveAccountDisplayName_ignoresPunctuationOnlyName() {
        val dotted = ru.zifra42.app.core.security.AuthSession(
            isAuthenticated = true,
            displayName = "...",
            telegramUsername = "student42",
        )
        assertEquals("@student42", ru.zifra42.app.feature.profile.resolveAccountDisplayName(dotted))
        val emptyAll = ru.zifra42.app.core.security.AuthSession(isAuthenticated = true, displayName = " . . ")
        assertEquals("Студент Цифра 42", ru.zifra42.app.feature.profile.resolveAccountDisplayName(emptyAll))
    }
}
