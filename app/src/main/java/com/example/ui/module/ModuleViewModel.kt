package com.example.ui.module

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoParijotoData
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.Module
import com.example.domain.model.ModuleContent
import com.example.domain.model.User
import com.example.domain.repository.ModuleRepository
import com.example.domain.repository.StorageRepository
import com.example.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ModuleHomeData(
    val module: Module,
    val contents: List<ModuleContent>,
    val isUsingDemoData: Boolean
)

@HiltViewModel
class ModuleViewModel @Inject constructor(
    private val moduleRepository: ModuleRepository,
    private val storageRepository: StorageRepository
) : ViewModel() {

    private val activeUser = MutableStateFlow<User?>(null)

    private val _pdfState = MutableStateFlow<UiState<String>>(
        UiState.Empty(
            title = "PDF Berizin Belum Dimuat",
            message = "Tekan muat dokumen untuk memeriksa file PDF berizin dari Firebase Storage."
        )
    )
    val pdfState: StateFlow<UiState<String>> = _pdfState.asStateFlow()

    fun bindUser(user: User) {
        if (activeUser.value?.id != user.id) {
            activeUser.value = user
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<ModuleHomeData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || user.id.isBlank()) {
                flowOf(UiState.Loading)
            } else {
                combine(
                    moduleRepository.observeModules(user.id),
                    moduleRepository.observeModuleContents(DemoParijotoData.demoModule.id, user.id)
                ) { modules, contents ->
                    val useDemo = modules.isEmpty()
                    UiState.Success(
                        ModuleHomeData(
                            module = modules.firstOrNull() ?: DemoParijotoData.demoModule,
                            contents = contents.ifEmpty { DemoParijotoData.demoModule.learningUnits },
                            isUsingDemoData = useDemo
                        )
                    ) as UiState<ModuleHomeData>
                }.catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Gagal memuat modul."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun loadLicensedPdf(storagePath: String) {
        if (storagePath.isBlank()) {
            _pdfState.value = UiState.Empty(
                title = "Path Storage Belum Dikonfigurasi",
                message = "Unggah PDF berizin ke Firebase Storage dan cantumkan path-nya pada dokumen modul."
            )
            return
        }
        _pdfState.value = UiState.Loading
        viewModelScope.launch {
            val result = storageRepository.getLicensedPdfUrl(storagePath)
            _pdfState.value = result.fold(
                onSuccess = { url -> UiState.Success(url) },
                onFailure = { err ->
                    UiState.Error(
                        "File PDF berizin belum tersedia di Firebase Storage ($storagePath). " +
                            "Detail: ${err.localizedMessage ?: "Objek tidak ditemukan"}"
                    )
                }
            )
        }
    }
}
