package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.shared.fakes.FakePushRegistration
import com.xperiencemusic.shared.fakes.FakePushTokenSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PushTokenUseCasesTest {
    private val token = "tok-1234567890123456789"

    @Test
    fun `le serveur apprend sur quel téléphone se trouve le membre`() = runTest {
        val registration = FakePushRegistration()
        SyncPushTokenUseCase(FakePushTokenSource(token), registration)()
        assertEquals(listOf(token to "android"), registration.registered)
    }

    @Test
    fun `sans service de notification rien n'est envoyé`() = runTest {
        val registration = FakePushRegistration()
        SyncPushTokenUseCase(FakePushTokenSource(null), registration)()
        assertTrue(registration.registered.isEmpty())
    }

    @Test
    fun `un service de notification en panne ne casse pas le démarrage`() = runTest {
        val registration = FakePushRegistration()
        SyncPushTokenUseCase(FakePushTokenSource(token, fails = true), registration)()
        assertTrue(registration.registered.isEmpty())
    }

    @Test
    fun `hors ligne l'inscription échoue sans bruit`() = runTest {
        SyncPushTokenUseCase(FakePushTokenSource(token), FakePushRegistration(fails = true))()
    }

    @Test
    fun `se déconnecter retire le téléphone de la liste`() = runTest {
        val registration = FakePushRegistration()
        ForgetPushTokenUseCase(FakePushTokenSource(token), registration)()
        assertEquals(listOf(token), registration.forgotten)
    }

    @Test
    fun `se déconnecter hors ligne ne bloque pas`() = runTest {
        ForgetPushTokenUseCase(FakePushTokenSource(token), FakePushRegistration(fails = true))()
    }

    @Test
    fun `se déconnecter n'attend pas un réseau mort plus de trois secondes`() = runTest {
        val registration = FakePushRegistration()
        ForgetPushTokenUseCase(FakePushTokenSource(token, delayMillis = 60_000), registration)()
        assertTrue(registration.forgotten.isEmpty())
        assertEquals(3_000L, testScheduler.currentTime)
    }
}
