package ru.course.cityservices.repository

import ru.course.cityservices.model.Notice
import ru.course.cityservices.model.RequestItem
import ru.course.cityservices.network.RequestDto
import ru.course.cityservices.storage.NoticeEntity
import ru.course.cityservices.storage.RequestEntity
import ru.course.cityservices.storage.SyncState

internal fun RequestDto.toEntity() = RequestEntity(
    clientRequestId, userId, serviceId, comment, address, createdAt, status, SyncState.SYNCED, serverId
)

internal fun RequestEntity.toDto() = RequestDto(
    clientRequestId, userId, serviceId, comment, address, createdAt, status, serverId
)

internal fun RequestEntity.toItem() = RequestItem(
    clientRequestId, serviceId, comment, address, createdAt, status, syncState == SyncState.PENDING,
    syncState == SyncState.UNCONFIRMED, serverId?.toString() ?: clientRequestId.take(8)
)

internal fun NoticeEntity.toItem() = Notice(id, text, createdAt, isRead)
