package juloo.keyboard2.ui.dictionaries

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.net.URL
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import juloo.cdict.Cdict
import juloo.keyboard2.Logs
import juloo.keyboard2.R
import juloo.keyboard2.Utils
import juloo.keyboard2.dict.Dictionaries
import juloo.keyboard2.dict.SupportedDictionaries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DictionariesViewModel(application: Application) : AndroidViewModel(application) {
    private val dictionaries = Dictionaries.instance(application)
    val supported: SupportedDictionaries = SupportedDictionaries.get(application.resources)

    private val _installed = MutableStateFlow<Set<String>>(dictionaries.get_installed().toSet())
    val installed: StateFlow<Set<String>> = _installed.asStateFlow()

    private val _pending = MutableStateFlow<Set<String>>(emptySet())
    val pending: StateFlow<Set<String>> = _pending.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    /** Dictionary actions hit the file system and the network, serialize them. */
    private val actionMutex = Mutex()

    fun toggle(dictName: String) {
        if (_pending.value.contains(dictName)) return
        _pending.update { it + dictName }
        viewModelScope.launch(Dispatchers.IO) {
            var message: String? = null
            try {
                actionMutex.withLock {
                    if (dictionaries.get_installed().contains(dictName)) {
                        dictionaries.uninstall(dictName)
                    } else {
                        val data = DictionaryDownloader.download(supported, dictName)
                        dictionaries.install(dictName, data)
                        message = getApplication<Application>()
                            .getString(R.string.dictionaries_download_success)
                    }
                }
            } catch (e: Exception) {
                Logs.exn(dictName, e)
                message = getApplication<Application>()
                    .getString(R.string.dictionaries_download_failed) +
                    " (" + (e.message ?: "") + ")"
            } finally {
                _installed.value = dictionaries.get_installed().toSet()
                _pending.update { it - dictName }
                message?.let { _messages.trySend(it) }
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DictionariesViewModel(application) as T
        }
    }
}

/** Downloads dictionaries from the same repository as the legacy list view. */
object DictionaryDownloader {
    private const val DICT_REPO_URL =
        "https://raw.githubusercontent.com/Julow/Unexpected-Keyboard-dictionaries/refs/heads/main"

    @Throws(Exception::class)
    fun download(supported: SupportedDictionaries, dictName: String): ByteArray {
        val url = URL("$DICT_REPO_URL/v${Cdict.format_version()}/$dictName.dict")
        val connection = url.openConnection()
        // Remote files are compressed with gzip at rest. Do not use server side
        // compression and force decompression.
        connection.setRequestProperty("Accept-Encoding", "identity")
        val data = GZIPInputStream(connection.getInputStream()).use {
            Utils.read_all_bytes(it)
        }
        check_sha256(supported, dictName, data)
        Cdict.of_bytes(data) // Check that the dictionary can load.
        return data
    }

    private fun check_sha256(
        supported: SupportedDictionaries,
        dictName: String,
        data: ByteArray,
    ) {
        val expected = supported.get_sha256(dictName) ?: throw Exception("Unknown dict name")
        val got = MessageDigest.getInstance("SHA-256").digest(data)
        if (!MessageDigest.isEqual(expected, got)) {
            throw Exception("Checksum mismatch")
        }
    }
}
