package com.pdm0126.vane

import android.app.Application
import com.pdm0126.vane.data.VaneProvider
import kotlin.getValue

class VaneApplication : Application() {
    val vaneProvider by lazy { VaneProvider(this) }
}

