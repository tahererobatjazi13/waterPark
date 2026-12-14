package ir.kitgroup.partnerManagement.core.repository

import ir.kitgroup.partnerManagement.core.database.dao.AppConfigDao
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppConfigRepository @Inject constructor(
    private val appConfigDao: AppConfigDao
) {

    fun observeConfig() = appConfigDao.observeConfig()

    suspend fun getConfig() = appConfigDao.getConfig()
}