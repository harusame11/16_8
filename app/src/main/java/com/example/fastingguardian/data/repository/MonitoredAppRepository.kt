package com.example.fastingguardian.data.repository

import com.example.fastingguardian.data.local.db.dao.MonitoredAppDao
import com.example.fastingguardian.data.local.db.entity.MonitoredAppEntity
import com.example.fastingguardian.data.local.db.entity.RiskLevel
import kotlinx.coroutines.flow.Flow

class MonitoredAppRepository(private val dao: MonitoredAppDao) {

    fun getAll(): Flow<List<MonitoredAppEntity>> = dao.getAll()

    fun getEnabled(): Flow<List<MonitoredAppEntity>> = dao.getEnabled()

    suspend fun getByPackageName(packageName: String): MonitoredAppEntity? =
        dao.getByPackageName(packageName)

    suspend fun getEnabledByPackageName(packageName: String): MonitoredAppEntity? =
        dao.getEnabledByPackageName(packageName)

    suspend fun isMonitored(packageName: String): Boolean =
        dao.getEnabledByPackageName(packageName) != null

    suspend fun add(entity: MonitoredAppEntity): Long = dao.insert(entity)

    suspend fun addAll(entities: List<MonitoredAppEntity>) = dao.insertAll(entities)

    suspend fun ensureDefaultApps() {
        val existingPackages = dao.getPackageNames().toSet()
        val missingDefaults = createDefaultList()
            .filter { it.packageName !in existingPackages }
        if (missingDefaults.isNotEmpty()) {
            dao.insertAll(missingDefaults)
        }
    }

    suspend fun update(entity: MonitoredAppEntity) = dao.update(entity)

    suspend fun remove(entity: MonitoredAppEntity) = dao.delete(entity)

    suspend fun removeByPackageName(packageName: String) = dao.deleteByPackageName(packageName)

    suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)

    suspend fun getEnabledCount(): Int = dao.getEnabledCount()

    companion object {
        /**
         * 生成 MVP 默认监控 App 列表。
         * packageName 是稳定标识，appName 仅作为显示建议。
         */
        fun createDefaultList(): List<MonitoredAppEntity> = listOf(
            // 外卖 - HIGH
            MonitoredAppEntity(packageName = "com.sankuai.meituan", appName = "美团", category = "food_delivery", riskLevel = RiskLevel.HIGH),
            MonitoredAppEntity(packageName = "com.meituan.android.pt", appName = "美团外卖", category = "food_delivery", riskLevel = RiskLevel.HIGH),
            MonitoredAppEntity(packageName = "me.ele", appName = "饿了么", category = "food_delivery", riskLevel = RiskLevel.HIGH),
            MonitoredAppEntity(packageName = "com.mcdonalds.app", appName = "麦当劳", category = "food_delivery", riskLevel = RiskLevel.HIGH),
            MonitoredAppEntity(packageName = "com.yum.brandc", appName = "肯德基", category = "food_delivery", riskLevel = RiskLevel.HIGH),
            MonitoredAppEntity(packageName = "com.lucky.luckyclient", appName = "瑞幸咖啡", category = "food_delivery", riskLevel = RiskLevel.HIGH),
            MonitoredAppEntity(packageName = "com.starbucks.cn", appName = "星巴克", category = "food_delivery", riskLevel = RiskLevel.HIGH),
            // 电商 - MEDIUM
            MonitoredAppEntity(packageName = "com.taobao.taobao", appName = "淘宝", category = "ecommerce", riskLevel = RiskLevel.MEDIUM),
            MonitoredAppEntity(packageName = "com.tmall.wireless", appName = "天猫", category = "ecommerce", riskLevel = RiskLevel.MEDIUM),
            MonitoredAppEntity(packageName = "com.jingdong.app.mall", appName = "京东", category = "ecommerce", riskLevel = RiskLevel.MEDIUM),
            MonitoredAppEntity(packageName = "com.xunmeng.pinduoduo", appName = "拼多多", category = "ecommerce", riskLevel = RiskLevel.MEDIUM),
            MonitoredAppEntity(packageName = "com.ss.android.ugc.aweme", appName = "抖音", category = "ecommerce", riskLevel = RiskLevel.MEDIUM),
            // 生鲜零食 - HIGH
            MonitoredAppEntity(packageName = "com.freshhema.app", appName = "盒马", category = "grocery", riskLevel = RiskLevel.HIGH),
            MonitoredAppEntity(packageName = "cn.samsclub.app", appName = "山姆会员商店", category = "grocery", riskLevel = RiskLevel.HIGH),
            MonitoredAppEntity(packageName = "com.dingdong.android", appName = "叮咚买菜", category = "grocery", riskLevel = RiskLevel.HIGH),
            MonitoredAppEntity(packageName = "com.pupumall.customer", appName = "朴朴超市", category = "grocery", riskLevel = RiskLevel.HIGH),
            MonitoredAppEntity(packageName = "com.xingin.xhs", appName = "小红书", category = "social_ecommerce", riskLevel = RiskLevel.MEDIUM)
        )
    }
}
