package ir.kitgroup.partnerManagement.core.database.model

import androidx.room.Embedded
import androidx.room.Relation
import ir.kitgroup.partnerManagement.core.database.entity.OrganizationEntity
import ir.kitgroup.partnerManagement.core.database.entity.RequestSubjectEntity
import ir.kitgroup.partnerManagement.core.database.entity.VisitorEntity
import ir.kitgroup.partnerManagement.core.database.entity.VisitorRequestEntity

data class RequestWithDetail(

    @Embedded
    val visitorRequest: VisitorRequestEntity,

    @Relation(
        parentColumn = "visitorId",
        entityColumn = "visitorId"
    )
    val visitor: VisitorEntity?,

    @Relation(
        parentColumn = "organizationId",
        entityColumn = "organizationId"
    )
    val organization: OrganizationEntity?,

    @Relation(
        parentColumn = "subjectTypeId",
        entityColumn = "subjectTypeId"
    )
    val requestSubjects: RequestSubjectEntity?
) {

    val visitorName: String
        get() = visitor?.name ?: visitorRequest.visitorName ?: ""

    val organizationName: String
        get() = organization?.name ?: visitorRequest.organizationName ?: ""

    val subjectTypeName: String
        get() = requestSubjects?.title ?: visitorRequest.subjectTypeName ?: ""

}