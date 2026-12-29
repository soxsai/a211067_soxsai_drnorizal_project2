package com.example.a211067_soxsai_drnorizal_project1

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppState(
    val sightings: List<SightingEntity> = emptyList(),
    val selectedSighting: SightingEntity? = null,
    val selectedCloudSighting: CloudSighting? = null,
    val draftName: String = "",
    val draftLocation: String = "",
    val draftPhoto: String? = null,
    val apiResults: List<SpeciesResult> = emptyList(),
    val apiLoading: Boolean = false,
    val apiError: String? = null,
    val communitySightings: List<CloudSighting> = emptyList(),
    val communityLoading: Boolean = false,
    val communityMessage: String? = null
)

class VerdentEyeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = VerdentEyeRepository(app.applicationContext)
    private val _state = MutableStateFlow(AppState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    private fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(sightings = repo.all())
        }
    }

    fun selectSighting(item: SightingEntity) {
        _state.value = _state.value.copy(selectedSighting = item)
    }

    fun selectCloudSighting(item: CloudSighting) {
        _state.value = _state.value.copy(selectedCloudSighting = item)
    }

    fun setSpecies(name: String) {
        _state.value = _state.value.copy(draftName = name)
    }

    fun setPhoto(uri: String) {
        _state.value = _state.value.copy(draftPhoto = uri)
    }

    fun setLocation(location: String) {
        _state.value = _state.value.copy(draftLocation = location)
    }

    fun addSighting(
        name: String,
        location: String,
        threat: String,
        count: Int,
        notes: String
    ) {
        val photo = _state.value.draftPhoto.orEmpty()
        viewModelScope.launch {
            val newItem = SightingEntity(
                speciesName = name,
                location = location,
                threatLevel = threat,
                populationCount = count,
                notes = notes,
                photoUri = photo
            )
            repo.save(newItem)
            _state.value = _state.value.copy(
                draftName = "",
                draftLocation = "",
                draftPhoto = null,
                selectedSighting = newItem
            )
            refresh()
        }
    }

    fun deleteSighting(item: SightingEntity) {
        viewModelScope.launch {
            repo.delete(item)
            refresh()
        }
    }

    fun searchSpecies(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(apiLoading = true, apiError = null)
            try {
                val results = repo.search(query)
                _state.value = _state.value.copy(
                    apiResults = results,
                    apiLoading = false,
                    apiError = if (results.isEmpty()) "No observations found. Try another keyword." else null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    apiLoading = false,
                    apiError = "Could not load iNaturalist data: ${e.localizedMessage}"
                )
            }
        }
    }

    fun loadCommunity() {
        viewModelScope.launch {
            _state.value = _state.value.copy(communityLoading = true)
            val (items, error) = repo.fetchCommunity()
            _state.value = _state.value.copy(
                communitySightings = items,
                communityLoading = false,
                communityMessage = error
            )
        }
    }

    fun syncSightingToCloud(item: SightingEntity) {
        viewModelScope.launch {
            _state.value = _state.value.copy(communityLoading = true)
            val msg = repo.sync(item)
            val (items, _) = repo.fetchCommunity()
            _state.value = _state.value.copy(
                communitySightings = items,
                communityLoading = false,
                communityMessage = msg
            )
        }
    }

    fun syncLatestToCloud() {
        val latest = _state.value.sightings.firstOrNull()
        if (latest == null) {
            _state.value = _state.value.copy(communityMessage = "No local sighting to sync yet.")
            return
        }
        syncSightingToCloud(latest)
    }

    fun clearCommunityMessage() {
        _state.value = _state.value.copy(communityMessage = null)
    }
}