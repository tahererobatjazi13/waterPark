package ir.kitgroup.partnerManagement.core.network.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ir.kitgroup.partnerManagement.core.network.apiService.NeshanApiService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NeshanNetworkModule {

    @Provides
    @Singleton
    @Named("NeshanClient")
    fun provideNeshanClient(): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                }
            )
            .build()

    @Provides
    @Singleton
    @Named("NeshanRetrofit")
    fun provideNeshanRetrofit(
        @Named("NeshanClient") client: OkHttpClient
    ): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://api.neshan.org/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideNeshanRoutingApi(
        @Named("NeshanRetrofit") retrofit: Retrofit
    ): NeshanApiService = retrofit.create(NeshanApiService::class.java)
}
