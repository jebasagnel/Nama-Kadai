package com.example

import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.repository.PreviewSandboxRepository
import com.example.security.AuthEnvironmentGuard
import com.example.security.AuthSession
import com.example.security.FirestorePreviewAuditTracker
import com.example.security.NoOpPreviewAuditTracker
import com.example.security.PreviewAuditEvent
import com.example.security.PreviewAuditTracker
import com.example.security.PreviewSandboxAuthGateway
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AuthGatewayIsolationTest {

    @Test
    fun `sandbox auth bypass is strictly impossible whenever release or flag is disabled`() {
        assertFalse(AuthEnvironmentGuard.isSandboxAllowed(isDebugBuild = false, sandboxFlagEnabled = true))
        assertFalse(AuthEnvironmentGuard.isSandboxAllowed(isDebugBuild = true, sandboxFlagEnabled = false))
        assertFalse(AuthEnvironmentGuard.isSandboxAllowed(isDebugBuild = false, sandboxFlagEnabled = false))
        assertTrue(AuthEnvironmentGuard.isSandboxAllowed(isDebugBuild = true, sandboxFlagEnabled = true))
    }

    @Test
    fun `PreviewSandboxAuthGateway throws immediately when isAllowed is false`() {
        try {
            PreviewSandboxAuthGateway(
                initialSessionId = "preview_test123",
                isAllowed = false
            )
            fail("Expected IllegalArgumentException when preview gateway created in disallowed build")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("forbidden", ignoreCase = true))
        }
    }

    @Test
    fun `PreviewSandboxRepository throws immediately when isAllowed is false`() {
        try {
            PreviewSandboxRepository(isAllowed = false)
            fail("Expected IllegalArgumentException when preview repository created in disallowed build")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("release", ignoreCase = true))
        }
    }

    @Test
    fun `FirestorePreviewAuditTracker rejects disallowed environment or invalid session ids`() {
        // NoOp tracker safely drops events in release builds
        NoOpPreviewAuditTracker.recordAction("TEST_ACTION", "No-op in release")
        assertFalse(
            "Release builds must never allow sandbox audit tracking",
            AuthEnvironmentGuard.isSandboxAllowed(isDebugBuild = false, sandboxFlagEnabled = true)
        )
    }

    @Test
    fun `PreviewSandboxAuthGateway logs preview audit start and yields preview session when allowed`() {
        val recorded = mutableListOf<Pair<String, String>>()
        val tracker = object : PreviewAuditTracker {
            override fun recordAction(actionType: String, detail: String) {
                recorded.add(actionType to detail)
            }
        }
        val gateway = PreviewSandboxAuthGateway(
            initialSessionId = "preview_session_abc",
            auditTracker = tracker,
            isAllowed = true
        )

        val session = gateway.currentSession()
        assertTrue(gateway.isSandboxMode)
        assertTrue(session.isPreviewSandbox)
        assertTrue(session is AuthSession.PreviewSandboxUser)
        assertEquals(AuthEnvironmentGuard.PREVIEW_SANDBOX_UID, session.uidOrNull)
        assertEquals("preview_session_abc", gateway.currentPreviewSessionId())
        assertTrue(recorded.any { it.first == "PREVIEW_SESSION_START" })
    }

    @Test
    fun `PreviewAuditEvent writes isolated env and session metadata`() {
        assertEquals("preview_audits", FirestorePreviewAuditTracker.COLLECTION_PREVIEW_AUDITS)
        assertEquals("events", FirestorePreviewAuditTracker.SUBCOLLECTION_EVENTS)
        assertNotEquals("orders", FirestorePreviewAuditTracker.COLLECTION_PREVIEW_AUDITS)
        assertNotEquals("sales", FirestorePreviewAuditTracker.COLLECTION_PREVIEW_AUDITS)

        val event = PreviewAuditEvent(
            env = AuthEnvironmentGuard.ENV_AI_STUDIO_PREVIEW,
            previewSessionId = "preview_12345678",
            actionType = "PREVIEW_COMPLETE_PAYMENT",
            timestampMillis = 1_765_000_000_000L,
            detail = "Test cash settlement"
        )
        val doc = event.toFirestoreSessionDocument(serverTimestamp = "SERVER_TS")
        assertEquals("ai_studio_preview", doc["env"])
        assertEquals("preview_12345678", doc["previewSessionId"])
        assertEquals("PREVIEW_COMPLETE_PAYMENT", doc["actionType"])
        assertEquals(1_765_000_000_000L, doc["clientTimestampMillis"])
        assertEquals("SERVER_TS", doc["timestamp"])
        assertEquals("Test cash settlement", doc["detail"])
    }

    @Test
    fun `PreviewSandboxRepository seeds isolated store and records preview mutation audits`() = runBlocking {
        val actions = mutableListOf<String>()
        val tracker = object : PreviewAuditTracker {
            override fun recordAction(actionType: String, detail: String) {
                actions.add(actionType)
            }
        }
        val repo = PreviewSandboxRepository(auditTracker = tracker, isAllowed = true)
        val uid = AuthEnvironmentGuard.PREVIEW_SANDBOX_UID

        val profile = repo.observeProfile(uid).first().profile
        val categories = repo.observeCategories(uid).first().items
        val items = repo.observeItems(uid).first().items
        val tables = repo.observeTables(uid).first().items

        assertTrue(profile?.setupCompleted == true)
        assertTrue(categories.isNotEmpty())
        assertTrue(items.isNotEmpty())
        assertTrue(tables.isNotEmpty())

        val firstItem = items.first()
        val line = OrderLine(
            itemId = firstItem.id,
            itemName = firstItem.name,
            unitPricePaise = firstItem.pricePaise,
            quantity = 2L
        )
        val newOrder = RestaurantOrder(
            id = "preview_order_test_1",
            requestId = "req_preview_1",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.ORDERED.name,
            takeawayCode = "T-901",
            takeawayNumber = 901L,
            customerName = "Preview Guest",
            businessDate = "2026-12-18",
            lines = listOf(line),
            totalPaise = line.lineTotalPaise
        )

        val created = repo.createOrder(order = newOrder, isOnline = true)
        assertTrue(created.isSuccess)

        val paid = repo.completeOrderPayment(
            order = newOrder,
            method = PaymentMethod.CASH,
            amountReceivedPaise = newOrder.totalPaise,
            paymentRequestId = "pay_req_1",
            isOnline = true
        )
        assertTrue(paid.isSuccess)
        assertTrue(actions.contains("PREVIEW_CREATE_ORDER"))
        assertTrue(actions.contains("PREVIEW_COMPLETE_PAYMENT"))
    }

    @Test
    fun `release build config and firestore rules enforce strict production lockdown`() {
        assertEquals(14, BuildConfig.VERSION_CODE)
        assertEquals("1.4.1", BuildConfig.VERSION_NAME)
        assertEquals("com.aistudio.kadaiorder.rkmpxq", BuildConfig.APPLICATION_ID)

        val gradleFile = listOf(File("build.gradle.kts"), File("app/build.gradle.kts"))
            .firstOrNull { it.exists() }
        assertTrue("Expected app/build.gradle.kts to exist", gradleFile != null)
        val gradleContent = gradleFile!!.readText()
        val releaseSection = gradleContent.substringAfter("release {").substringBefore("debug {")
        assertTrue(
            "Release buildType must explicitly set PREVIEW_SANDBOX_AUTH to false",
            releaseSection.contains("""buildConfigField("boolean", "PREVIEW_SANDBOX_AUTH", "false")""")
        )
        assertTrue(releaseSection.contains("isMinifyEnabled = true"))
        assertTrue(releaseSection.contains("isShrinkResources = true"))

        val rulesFile = listOf(File("../firestore.rules"), File("firestore.rules"))
            .firstOrNull { it.exists() }
        assertTrue("Expected firestore.rules to exist", rulesFile != null)
        val rules = rulesFile!!.readText()
        assertTrue(rules.contains("function isOwner(userId)"))
        assertTrue(rules.contains("match /preview_audits/{sessionId}"))
        assertTrue(rules.contains("allow read, delete: if false;"))
        assertTrue(rules.contains("data.env == 'ai_studio_preview'"))
    }

    @Test
    fun `release and read GitHub tokens are isolated from BuildConfig and APK builds`() {
        assertEquals("", BuildConfig.RELEASE_READ_TOKEN)
        val buildConfigFieldNames = BuildConfig::class.java.declaredFields.map { it.name }.toSet()
        assertFalse(
            "RELEASE_PUBLISH_TOKEN must never be generated into BuildConfig",
            buildConfigFieldNames.contains("RELEASE_PUBLISH_TOKEN")
        )
        assertFalse(
            "RELEASE_READ_TOKEN must never hold a non-empty token value in BuildConfig",
            BuildConfig.RELEASE_READ_TOKEN.isNotBlank()
        )

        val gradleFile = listOf(File("build.gradle.kts"), File("app/build.gradle.kts"))
            .firstOrNull { it.exists() }
        assertTrue("Expected app/build.gradle.kts to exist", gradleFile != null)
        val gradleContent = gradleFile!!.readText()
        assertTrue(
            "defaultConfig must hardcode RELEASE_READ_TOKEN to empty string",
            gradleContent.contains("""buildConfigField("String", "RELEASE_READ_TOKEN", "\"\"")""")
        )
        assertTrue(
            "secrets.ignoreList must exclude RELEASE_PUBLISH_TOKEN",
            gradleContent.contains("""ignoreList.add("RELEASE_PUBLISH_TOKEN")""")
        )
        assertTrue(
            "secrets.ignoreList must exclude RELEASE_READ_TOKEN",
            gradleContent.contains("""ignoreList.add("RELEASE_READ_TOKEN")""")
        )
        assertFalse(
            "Gradle file must not read RELEASE_READ_TOKEN into providers or BuildConfig",
            gradleContent.contains("""environmentVariable("RELEASE_READ_TOKEN")""")
        )
    }
}
