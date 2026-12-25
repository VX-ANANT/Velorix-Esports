package com.tournaments.velorix.data

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class VelorixCoreLogicTest {

    @Test
    fun isAdminEmail_acceptsBothVerifiedAdminEmails_caseAndWhitespaceInsensitive() {
        assertTrue(isAdminEmail("anantisback47@gmail.com"))
        assertTrue(isAdminEmail("service.veloxyra@gmail.com"))
        assertTrue(isAdminEmail("  ANANTISBACK47@GMAIL.COM  "))
        assertTrue(isAdminEmail("Service.Veloxyra@Gmail.com\n"))
    }

    @Test
    fun isAdminEmail_rejectsNonAdminsAndBlankOrNullValues() {
        assertFalse(isAdminEmail(null))
        assertFalse(isAdminEmail(""))
        assertFalse(isAdminEmail("   "))
        assertFalse(isAdminEmail("player@gmail.com"))
        assertFalse(isAdminEmail("anantisback47@gmail.com.evil.com"))
        assertEquals(2, ADMIN_EMAILS.size)
        assertTrue(ADMIN_EMAILS.contains(ADMIN_EMAIL))
    }

    @Test
    fun skewGuard_safeNonNegative_sanitizesNonFiniteAndNegativeValues() {
        assertEquals(0.0, VelorixSkewGuard.safeNonNegative(Double.NaN), 0.0)
        assertEquals(5.0, VelorixSkewGuard.safeNonNegative(Double.POSITIVE_INFINITY, default = 5.0), 0.0)
        assertEquals(0.0, VelorixSkewGuard.safeNonNegative(Double.NEGATIVE_INFINITY), 0.0)
        assertEquals(0.0, VelorixSkewGuard.safeNonNegative(-42.5), 0.0)
        assertEquals(123.45, VelorixSkewGuard.safeNonNegative(123.45), 0.0)
    }

    @Test
    fun skewGuard_effectiveFilledSlots_clampsBetweenParticipantsAndMaxSlots() {
        assertEquals(12, VelorixSkewGuard.effectiveFilledSlots(reportedFilled = 10, participantsCount = 12, maxSlots = 48))
        assertEquals(15, VelorixSkewGuard.effectiveFilledSlots(reportedFilled = 15, participantsCount = 12, maxSlots = 48))
        assertEquals(48, VelorixSkewGuard.effectiveFilledSlots(reportedFilled = 60, participantsCount = 50, maxSlots = 48))
        assertEquals(1, VelorixSkewGuard.effectiveFilledSlots(reportedFilled = 5, participantsCount = 0, maxSlots = 0))
        assertEquals(0, VelorixSkewGuard.effectiveFilledSlots(reportedFilled = -3, participantsCount = -1, maxSlots = 48))
    }

    @Test
    fun skewGuard_evaluateVersionSkew_detectsAllSeverities() {
        val schemaAhead = VelorixSkewGuard.evaluateVersionSkew(
            currentVersionCode = 5,
            minSupportedVersionCode = 1,
            latestVersionCode = 5,
            backendSchemaVersion = VelorixSkewGuard.SUPPORTED_SCHEMA_VERSION + 1
        )
        assertEquals(VelorixSkewGuard.SkewSeverity.SCHEMA_AHEAD, schemaAhead.severity)

        val forceUpdate = VelorixSkewGuard.evaluateVersionSkew(
            currentVersionCode = 1,
            minSupportedVersionCode = 3,
            latestVersionCode = 5,
            backendSchemaVersion = VelorixSkewGuard.SUPPORTED_SCHEMA_VERSION
        )
        assertEquals(VelorixSkewGuard.SkewSeverity.FORCE_UPDATE, forceUpdate.severity)

        val softUpdate = VelorixSkewGuard.evaluateVersionSkew(
            currentVersionCode = 3,
            minSupportedVersionCode = 2,
            latestVersionCode = 5,
            backendSchemaVersion = VelorixSkewGuard.SUPPORTED_SCHEMA_VERSION
        )
        assertEquals(VelorixSkewGuard.SkewSeverity.SOFT_UPDATE, softUpdate.severity)

        val ok = VelorixSkewGuard.evaluateVersionSkew(
            currentVersionCode = 5,
            minSupportedVersionCode = 2,
            latestVersionCode = 5,
            backendSchemaVersion = VelorixSkewGuard.SUPPORTED_SCHEMA_VERSION
        )
        assertEquals(VelorixSkewGuard.SkewSeverity.OK, ok.severity)
        assertEquals(ok.summary, VelorixSkewGuard.lastVersionSkewLabel)
    }

    @Test
    fun skewGuard_observeFreshServerTimestamp_ignoresNullAndFarFutureOrPastTimestamps() {
        val before = VelorixSkewGuard.nowServerMillis()
        VelorixSkewGuard.observeFreshServerTimestamp(null)
        // Timestamp 30 days in the future should be ignored (exceeds MAX_TRUSTED_OFFSET_MS)
        val farFuture = Timestamp(Date(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L))
        VelorixSkewGuard.observeFreshServerTimestamp(farFuture)
        val after = VelorixSkewGuard.nowServerMillis()
        assertTrue("Clock offset should not jump by 30 days", (after - before) < 5_000L)
    }

    @Test
    fun artworkResolver_sanitizeMediaKey_normalizesUnsafeCharsAndBoundsLength() {
        assertEquals("match_123", TournamentArtworkResolver.sanitizeMediaKey("match_123"))
        assertEquals("Free_Fire_Final_S1", TournamentArtworkResolver.sanitizeMediaKey("  Free Fire / Final #S1!!  "))
        assertEquals("asset", TournamentArtworkResolver.sanitizeMediaKey("///   ..."))
        assertEquals("asset", TournamentArtworkResolver.sanitizeMediaKey(""))
        val longKey = "a".repeat(150)
        assertEquals(96, TournamentArtworkResolver.sanitizeMediaKey(longKey).length)
    }

    @Test
    fun systemAppConfig_defaultsMatchSparkPlanRulesAndRepoLinks() {
        val cfg = SystemAppConfig()
        assertEquals(DEFAULT_UPI_ID, cfg.upiId)
        assertEquals(DEFAULT_MERCHANT_NAME, cfg.merchantName)
        assertEquals(SUPPORT_EMAIL, cfg.supportEmail)
        assertEquals("https://github.com/VX-ANANT/Velorix-Esports", cfg.githubUrl)
        assertFalse(cfg.maintenanceMode)
        assertEquals(10.0, cfg.minDeposit, 0.0)
        assertEquals(50000.0, cfg.maxDeposit, 0.0)
        assertEquals(50.0, cfg.minWithdrawal, 0.0)
        assertEquals(10000.0, cfg.maxWithdrawal, 0.0)
        assertEquals(0.20, cfg.bonusCapRatio, 0.0)
        assertEquals(10L, cfg.dailyCheckInTokens)
        assertEquals(10L, cfg.tokensPerBonusVt)
        assertEquals(RESTRICTED_STATES, cfg.restrictedStates)
        assertTrue(cfg.depositsEnabled)
        assertTrue(cfg.withdrawalsEnabled)
        assertTrue(cfg.referralsEnabled)
        assertTrue(cfg.hourlyInvitesEnabled)
        assertFalse(cfg.promoCodesEnabled)
        assertFalse(cfg.aiSentinelEnabled)
    }

    @Test
    fun safeHttpsUrl_acceptsHttpsAndNormalizesSchemeAndWhitespace() {
        assertEquals("https://discord.gg/ghvrpQAAC2", safeHttpsUrl("https://discord.gg/ghvrpQAAC2"))
        assertEquals("https://github.com/VX-ANANT/Velorix-Esports", safeHttpsUrl("HTTPS://github.com/VX-ANANT/Velorix-Esports"))
        assertEquals("https://x.com/Anant__sgh", safeHttpsUrl("  Https://x.com/Anant__sgh  "))
    }

    @Test
    fun safeHttpsUrl_rejectsUnsafeSchemesMalformedAndBlankUrls() {
        val fb = "https://github.com/VX-ANANT/Velorix-Esports"
        assertEquals(fb, safeHttpsUrl("javascript:alert(1)", fallback = fb))
        assertEquals(fb, safeHttpsUrl("intent://scan/#Intent;scheme=zxing;end", fallback = fb))
        assertEquals(fb, safeHttpsUrl("file:///etc/passwd", fallback = fb))
        assertEquals(fb, safeHttpsUrl("http://insecure.example.com", fallback = fb))
        assertEquals(fb, safeHttpsUrl("tel:+911234567890", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://foo bar.com", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://example.com/\nfoo", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://example.com\u0000evil.com", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://\u00A0example.com", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://\\evil.com", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://\\", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://@evil.com", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://@", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://.", fallback = fb))
        assertEquals(fb, safeHttpsUrl("https://:443", fallback = fb))
        assertEquals(fb, safeHttpsUrl("", fallback = fb))
        assertEquals(fb, safeHttpsUrl("   ", fallback = fb))
        assertEquals(fb, safeHttpsUrl(null, fallback = fb))
        assertEquals("", safeHttpsUrl("http://example.com"))
    }
}
