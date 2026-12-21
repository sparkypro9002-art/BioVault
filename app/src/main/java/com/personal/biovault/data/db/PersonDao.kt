package com.personal.biovault.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM people ORDER BY fullName COLLATE NOCASE ASC")
    fun getAllPeople(): Flow<List<PersonEntity>>

    @Query(
        """
        SELECT * FROM people
        WHERE fullName LIKE :escapedQuery ESCAPE '\'
           OR nickname LIKE :escapedQuery ESCAPE '\'
           OR houseName LIKE :escapedQuery ESCAPE '\'
           OR landmarks LIKE :escapedQuery ESCAPE '\'
           OR relationshipTag LIKE :escapedQuery ESCAPE '\'
           OR relationChain LIKE :escapedQuery ESCAPE '\'
           OR siblingsAndFamily LIKE :escapedQuery ESCAPE '\'
           OR connectionContext LIKE :escapedQuery ESCAPE '\'
           OR phoneNumber LIKE :escapedQuery ESCAPE '\'
        ORDER BY fullName COLLATE NOCASE ASC
        """
    )
    fun searchPeople(escapedQuery: String): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people WHERE id = :id")
    fun getPersonById(id: Long): Flow<PersonEntity?>

    @Upsert
    suspend fun upsertPerson(person: PersonEntity): Long

    @Delete
    suspend fun deletePerson(person: PersonEntity)
}
