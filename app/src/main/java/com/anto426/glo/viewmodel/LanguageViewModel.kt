package com.anto426.glo.viewmodel

import android.app.Application
import android.app.LocaleManager
import android.os.LocaleList
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LanguageViewModel(application: Application) : AndroidViewModel(application) {
    private val localeManager = application.getSystemService(LocaleManager::class.java)
    private val fallbackLanguage = application.resources.configuration.locales[0].language
    private val _selectedLanguage = MutableStateFlow(
        localeManager.applicationLocales[0]?.language ?: fallbackLanguage,
    )
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    fun selectLanguage(languageTag: String) {
        if (languageTag == _selectedLanguage.value) return
        _selectedLanguage.value = languageTag
        localeManager.applicationLocales = LocaleList.forLanguageTags(languageTag)
    }
}
