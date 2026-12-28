package com.yugahashimoto.andcode.feature.settings

import com.yugahashimoto.andcode.core.api.ConfiguredProvider
import com.yugahashimoto.andcode.core.api.OpenCodeAgent
import com.yugahashimoto.andcode.core.api.OpenCodeCommand
import com.yugahashimoto.andcode.core.api.OpenCodeEvent
import com.yugahashimoto.andcode.core.api.OpenCodeHealth
import com.yugahashimoto.andcode.core.api.OpenCodeMessage
import com.yugahashimoto.andcode.core.api.OpenCodeSession
import com.yugahashimoto.andcode.core.api.OpenCodeSkill
import com.yugahashimoto.andcode.core.api.PromptRequest
import com.yugahashimoto.andcode.core.api.ProviderCatalog
import com.yugahashimoto.andcode.data.connection.ConnectionProfile
import com.yugahashimoto.andcode.runtime.BackendKind
import com.yugahashimoto.andcode.runtime.LocalAgent
import com.yugahashimoto.andcode.runtime.PermissionResponse
import com.yugahashimoto.andcode.runtime.RuntimeCapabilities
import com.yugahashimoto.andcode.runtime.RuntimeConnectionStore
import com.yugahashimoto.andcode.runtime.RuntimeRegistry
import com.yugahashimoto.andcode.runtime.RuntimeState
import com.yugahashimoto.andcode.runtime.RuntimeTarget
import com.yugahashimoto.andcode.runtime.RuntimeType
import com.yugahashimoto.andcode.runtime.WorkspaceRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonElement
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ServerInfoViewModelTimeoutTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `hanging server probes time out cleanly and keep local diagnostics visible`() =
        runTest(dispatcher) {
            val registry =
                RuntimeRegistry(
                    store =
                        object : RuntimeConnectionStore {
                            override var selectedRuntimeId: String? = "local"

                            override fun connections(): List<ConnectionProfile> = emptyList()

                            override fun upsertConnection(profile: ConnectionProfile) = Unit

                            override fun deleteConnection(id: String) = Unit
                        },
                    localTarget = HangingTarget(),
                    remoteFactory = { error("unused") },
                )
            val expectedDiag = ServerDiagnostics(runtimeReady = true, abiLabel = "64-bit (arm64-v8a)")

            val vm =
                ServerInfoViewModel(
                    registry = registry,
                    diagnosticsProvider = { expectedDiag },
                    sectionTimeoutMillis = 500L,
                )
            advanceUntilIdle()

            val state = vm.state.value
            assertFalse(state.isLoading)
            assertFalse(state.providersLoading)
            assertFalse(state.commandsLoading)
            assertFalse(state.skillsLoading)
            assertTrue(state.configTimedOut)
            assertEquals("{}", state.configJson)
            assertNotNull(state.diagnostics)
            assertEquals("64-bit (arm64-v8a)", state.diagnostics?.abiLabel)
        }

    private class HangingTarget : RuntimeTarget {
        override val id: String = "local"
        override val displayName: String = "Local"
        override val type: RuntimeType = RuntimeType.LOCAL
        override val kind: BackendKind = BackendKind.LOCAL
        override val agent: LocalAgent = LocalAgent.OPEN_CODE
        override val capabilities: RuntimeCapabilities = RuntimeCapabilities()
        override val state = MutableStateFlow<RuntimeState>(RuntimeState.Connected("2.0"))

        override suspend fun connect(): Result<OpenCodeHealth> = Result.success(OpenCodeHealth(true, "2.0"))

        override fun disconnect() = Unit

        override suspend fun health(): OpenCodeHealth = OpenCodeHealth(true, "2.0")

        override suspend fun listSessions(directory: String?): List<OpenCodeSession> = emptyList()

        override suspend fun createSession(
            title: String?,
            directory: String?,
        ): OpenCodeSession = error("unused")

        override suspend fun listMessages(sessionId: String): List<OpenCodeMessage> = emptyList()

        override suspend fun listProviders(): ProviderCatalog = ProviderCatalog()

        override suspend fun listAgents(): List<OpenCodeAgent> = emptyList()

        override suspend fun listWorkspaces(): List<WorkspaceRef> = emptyList()

        override suspend fun config(): JsonElement {
            delay(Long.MAX_VALUE)
            error("unreachable")
        }

        override suspend fun configProviders(): List<ConfiguredProvider> {
            delay(Long.MAX_VALUE)
            return emptyList()
        }

        override suspend fun commands(): List<OpenCodeCommand> {
            delay(Long.MAX_VALUE)
            return emptyList()
        }

        override suspend fun skills(): List<OpenCodeSkill> {
            delay(Long.MAX_VALUE)
            return emptyList()
        }

        override suspend fun sendMessage(
            sessionId: String,
            request: PromptRequest,
        ) = Unit

        override suspend fun abortSession(sessionId: String): Boolean = true

        override suspend fun respondToPermission(
            sessionId: String,
            permissionId: String,
            response: PermissionResponse,
            remember: Boolean,
        ): Boolean = true

        override fun events(): Flow<OpenCodeEvent> = emptyFlow()
    }
}
