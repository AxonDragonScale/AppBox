package com.axondragonscale.respire.di

import org.koin.dsl.module

/**
 * Respire's whole Koin graph, in one module. The database, repositories and the alarm wiring join
 * this list as they land; one module per Gradle module is the house rule.
 */
val RespireModule = module {
}
