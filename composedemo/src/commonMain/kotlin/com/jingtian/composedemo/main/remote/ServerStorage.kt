package com.jingtian.composedemo.main.remote

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.toLowerCase
import com.jingtian.composedemo.multiplatform.GlobalAutoIncreaseIdStorage
import com.jingtian.composedemo.multiplatform.KVStorage
import com.jingtian.composedemo.multiplatform.getLongStorage
import kotlinx.serialization.KSerializer

expect fun sftpServerImplSerializer(): KSerializer<out SftpServer>

object ServerStorage {

    class Storage<T : RemoteServer>(private val serverType: ServerType, kSerializer: KSerializer<T>) {
        private val storageObject =
            KVStorage(name = "server_storage_${serverType.type}", vSerializer = kSerializer)

        private val storageIdState = GlobalAutoIncreaseIdStorage.storage
        private var storageId by storageIdState.asMutableState("server_type_${serverType.type}", defaultValue = 0L)
        fun allServer(): Map<String, T> {
            return storageObject.asState()
        }

        fun getServer(serverId: String): T? {
            return storageObject[serverId]
        }

        fun updateServer(serverId: String, sftpServer: T) {
            storageObject[serverId] = sftpServer
        }

        fun allocateServerId(server: RemoteServer) {
            val nextId = storageId++
            val serverId = "${serverType.name.toLowerCase(Locale.current)}serve_$nextId"
            server.serverId = serverId
        }

        fun addServer(server: T) {
            storageObject[server.serverId] = server
        }

        fun deleteServer(serverId: String) {
            storageObject.remove(serverId)
        }
    }

    private val sftpServerStorage by lazy {
        Storage(ServerType.SFTP, sftpServerImplSerializer())
    }

    fun <T: RemoteServer> getStorage(serverType: ServerType): Storage<T> {
        return when(serverType) {
            ServerType.SFTP -> {
                sftpServerStorage as Storage<T>
            }
        }
    }
}