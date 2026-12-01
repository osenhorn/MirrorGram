package com.drdisagree.MirrorGram.presentation.di

import com.drdisagree.MirrorGram.presentation.AppViewModel
import com.drdisagree.MirrorGram.presentation.channels.ChannelsViewModel
import com.drdisagree.MirrorGram.presentation.collection.CollectionViewModel
import com.drdisagree.MirrorGram.presentation.files.FileClipboard
import com.drdisagree.MirrorGram.presentation.files.FilesViewModel
import com.drdisagree.MirrorGram.presentation.gallery.GalleryViewModel
import com.drdisagree.MirrorGram.presentation.home.HomeViewModel
import com.drdisagree.MirrorGram.presentation.onboarding.OnboardingViewModel
import com.drdisagree.MirrorGram.presentation.note.NoteEditorViewModel
import com.drdisagree.MirrorGram.presentation.preview.PreviewContentResolver
import com.drdisagree.MirrorGram.presentation.preview.PreviewViewModel
import com.drdisagree.MirrorGram.presentation.proxy.ProxyViewModel
import com.drdisagree.MirrorGram.presentation.search.SearchViewModel
import com.drdisagree.MirrorGram.presentation.settings.ExclusionsViewModel
import com.drdisagree.MirrorGram.presentation.settings.SettingsViewModel
import com.drdisagree.MirrorGram.presentation.transfers.TransfersViewModel
import com.drdisagree.MirrorGram.presentation.trash.TrashViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val sharedUiModule = module {
    singleOf(::PreviewContentResolver)
    singleOf(::FileClipboard)
    viewModelOf(::AppViewModel)
    viewModelOf(::PreviewViewModel)
    viewModelOf(::ChannelsViewModel)
    viewModelOf(::CollectionViewModel)
    viewModelOf(::FilesViewModel)
    viewModelOf(::GalleryViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::NoteEditorViewModel)
    viewModelOf(::ProxyViewModel)
    viewModelOf(::SearchViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::ExclusionsViewModel)
    viewModelOf(::TransfersViewModel)
    viewModelOf(::TrashViewModel)
}

