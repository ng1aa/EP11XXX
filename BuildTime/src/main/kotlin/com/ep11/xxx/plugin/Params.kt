package com.ep11.xxx.plugin

import com.android.build.api.instrumentation.InstrumentationParameters
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional

interface Params : InstrumentationParameters {

    @get:Input
    val algorithm: Property<String>

    @get:Input
    val key: Property<String>

    @get:Input
    val fogPackages: ListProperty<String>

    @get:Input
    val excludePackages: ListProperty<String>

    @get:Input
    val minLength: Property<Int>

    @get:Input
    val bytesMode: Property<Boolean>

    @get:Input
    val packedMode: Property<Boolean>

    @get:Input
    val perStringSeed: Property<Boolean>

    @get:Input
    val polymorphicDispatch: Property<Boolean>

    @get:Input
    val buildSalt: Property<Long>

    @get:Input
    val randomKeyPerString: Property<Boolean>

    @get:Input
    val randomKeyLength: Property<Int>

    @get:Input
    @get:Optional
    val mappingFilePath: Property<String>
}