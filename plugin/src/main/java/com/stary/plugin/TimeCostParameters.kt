package com.stary.plugin

import com.android.build.api.instrumentation.InstrumentationParameters


interface TimeCostParameters : InstrumentationParameters {
    var threshold: Long
    var includePackages: Set<String>
    var excludePackages: Set<String>
}