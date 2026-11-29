package com.example.myapplication

import com.example.myapplication.classes.DataB.ViewModelData
import com.example.myapplication.widget.CbrApi
import com.example.myapplication.widget.GoldRateRepository
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module
import retrofit2.Retrofit

val appModule = module {
    single {
        Retrofit.Builder()
            .baseUrl("http://www.cbr.ru/")
            .build()
            .create(CbrApi::class.java)
    }

    single { GoldRateRepository(get()) }

    viewModel { ViewModelData(get()) }
}