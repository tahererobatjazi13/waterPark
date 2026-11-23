package ir.kitgroup.partnerManagement.feature.tracking

import ir.kitgroup.partnerManagement.core.database.entity.VisitorEntity

 data class FakeVisitor(
    val visitor: VisitorEntity,
    val lastActiveTime: Long,
    val latitude: Double,
    val longitude: Double
)