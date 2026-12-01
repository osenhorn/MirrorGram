package com.drdisagree.MirrorGram.data.mapper

import com.drdisagree.MirrorGram.data.local.entity.ExclusionEntity
import com.drdisagree.MirrorGram.domain.model.Exclusion

fun ExclusionEntity.toDomain(): Exclusion = Exclusion(
    id = id,
    type = type,
    value = value,
    enabled = enabled,
    createdAt = createdAt
)

