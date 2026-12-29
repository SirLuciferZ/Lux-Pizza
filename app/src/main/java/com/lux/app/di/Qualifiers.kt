package com.lux.app.di

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** A scope that lives as long as the application, for work shared across screens. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
