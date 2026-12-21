package com.personal.biovault.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val fullName: String,
    val nickname: String = "",
    val avatarPath: String? = null,
    val relationshipTag: String = "Other",
    @ColumnInfo(defaultValue = "")
    val relationChain: String = "",
    @ColumnInfo(defaultValue = "")
    val siblingsAndFamily: String = "",
    @ColumnInfo(defaultValue = "")
    val connectionContext: String = "",
    val houseName: String = "",
    val fullAddress: String = "",
    val landmarks: String = "",
    val mapsLocation: String = "",
    val phoneNumber: String = "",
    val instagramHandle: String = "",
    val facebookLink: String = "",
    val whatsappNumber: String = "",
    val familyDetails: String = "",
    val jobOrSchool: String = "",
    val birthday: String = "",
    val generalNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
