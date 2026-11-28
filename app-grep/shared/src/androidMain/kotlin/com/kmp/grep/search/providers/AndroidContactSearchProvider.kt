package com.kmp.grep.search.providers

import android.content.ContentResolver
import android.provider.ContactsContract
import android.util.Log
import com.kmp.grep.search.ResultType
import com.kmp.grep.search.SearchAction
import com.kmp.grep.search.SearchProvider
import com.kmp.grep.search.SearchResult

class AndroidContactSearchProvider(
    private val contentResolver: ContentResolver,
) : SearchProvider {

    companion object {
        private const val MAX_RESULTS = 15
    }

    override suspend fun search(query: String): List<SearchResult> {
        if (query.isBlank()) return emptyList()

        return try {
            val results = queryContacts(query)
            Log.d("GrepContacts", "query='$query' => ${results.size} results")
            results
        } catch (e: SecurityException) {
            Log.e("GrepContacts", "SecurityException for query='$query'", e)
            emptyList()
        } catch (e: Exception) {
            Log.e("GrepContacts", "Exception for query='$query'", e)
            emptyList()
        }
    }

    private fun queryContacts(query: String): List<SearchResult> {
        val candidates = mutableListOf<Triple<Long, String, String>>()
        val sanitized = query.replace("'", "''")

        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.LOOKUP_KEY,
        )

        val selection = "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} LIKE ?"
        val selectionArgs = arrayOf("%$sanitized%")

        val cursor = contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null,
        ) ?: return emptyList()

        val q = query.lowercase()

        cursor.use {
            val idCol = it.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
            val nameCol = it.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            val lookupCol = it.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)

            var rank = 0
            while (it.moveToNext() && candidates.size < MAX_RESULTS * 3) {
                val id = it.getLong(idCol)
                val name = it.getString(nameCol) ?: continue
                val lookupKey = it.getString(lookupCol)
                val nl = name.lowercase()

                val relevance = when {
                    nl == q -> 1.0f
                    nl.startsWith(q) -> 0.92f
                    else -> 0.8f - (rank * 0.005f)
                }
                candidates.add(Triple(id, name, lookupKey))
                rank++
            }
        }

        return candidates
            .sortedByDescending { (_, name, _) ->
                val nl = name.lowercase()
                when {
                    nl == q -> 1.0f
                    nl.startsWith(q) -> 0.92f
                    else -> 0.8f
                }
            }
            .take(MAX_RESULTS)
            .map { (id, name, lookupKey) ->
                val phones = getPhoneNumbers(id)
                val emails = getEmails(id)

                val actions = mutableListOf<SearchAction>()
                phones.firstOrNull()?.let { p -> actions.add(SearchAction.Call(p)) }
                phones.firstOrNull()?.let { p -> actions.add(SearchAction.Text(p)) }
                emails.firstOrNull()?.let { e -> actions.add(SearchAction.Email(e)) }
                actions.add(SearchAction.OpenContact(lookupKey))

                val nl = name.lowercase()
                val relevance = when {
                    nl == q -> 1.0f
                    nl.startsWith(q) -> 0.92f
                    else -> 0.7f
                }

                SearchResult(
                    id = "contact_$id",
                    title = name,
                    subtitle = phones.firstOrNull() ?: emails.firstOrNull(),
                    type = ResultType.CONTACT,
                    actions = actions,
                    relevance = relevance,
                )
            }
    }

    private fun getPhoneNumbers(contactId: Long): List<String> {
        val phones = mutableListOf<String>()
        contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            null,
        )?.use { cursor ->
            val numCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                cursor.getString(numCol)?.let { phones.add(it) }
            }
        }
        return phones
    }

    private fun getEmails(contactId: Long): List<String> {
        val emails = mutableListOf<String>()
        contentResolver.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
            "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            null,
        )?.use { cursor ->
            val emailCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Email.ADDRESS)
            while (cursor.moveToNext()) {
                cursor.getString(emailCol)?.let { emails.add(it) }
            }
        }
        return emails
    }
}
