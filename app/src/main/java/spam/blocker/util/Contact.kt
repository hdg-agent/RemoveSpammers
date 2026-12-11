package spam.blocker.util

import android.annotation.SuppressLint
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.PhoneLookup
import android.util.LruCache
import androidx.core.net.toUri

private const val MAX_CONTACT_CACHE_ENTRIES = 512
private const val MAX_AVATAR_CACHE_ENTRIES = 64

data class ContactInfo(
    val id: String,
    val name: String,
    val iconUri: String? = null
) {
    // icon is Bitmap
    fun loadAvatar(ctx: Context): Bitmap? {
        val uriStr = iconUri ?: return null
        return Contacts.loadAvatar(ctx, uriStr)
    }
}


class ContactsCache {
    private val lock = Any()
    private val cache = object : LinkedHashMap<String, ContactInfo?>(
        MAX_CONTACT_CACHE_ENTRIES,
        0.75f,
        true,
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ContactInfo?>?): Boolean {
            return size > MAX_CONTACT_CACHE_ENTRIES
        }
    }

    fun peek(rawNumber: String): Pair<Boolean, ContactInfo?> = synchronized(lock) {
        if (cache.containsKey(rawNumber)) {
            true to cache[rawNumber]
        } else {
            false to null
        }
    }

    fun findContactByRawNumber(ctx: Context, rawNumber: String): ContactInfo? {
        if (!Permission.contacts.isGranted) {
            return null
        }
        synchronized(lock) {
            if (cache.containsKey(rawNumber)) {
                return cache[rawNumber]
            }
        }
        val result = Contacts.findContactByRawNumber(ctx, rawNumber)
        synchronized(lock) {
            cache[rawNumber] = result  // store even if null
        }
        return result
    }
}

object Contacts {
    val cache = ContactsCache()
    private val avatarCache = LruCache<String, Bitmap>(MAX_AVATAR_CACHE_ENTRIES)

    fun peekAvatar(iconUri: String?): Bitmap? {
        val key = iconUri ?: return null
        val cached = avatarCache.get(key) ?: return null
        return if (!cached.isRecycled) cached else {
            avatarCache.remove(key)
            null
        }
    }

    fun loadAvatar(ctx: Context, iconUri: String): Bitmap? {
        peekAvatar(iconUri)?.let { return it }
        return try {
            val source = ImageDecoder.createSource(ctx.contentResolver, iconUri.toUri())

            val icon = ImageDecoder.decodeBitmap(source)
            // convert hardware bitmap to software bitmap, otherwise it shows error:
            //   "Software rendering doesn't support hardware bitmaps"
            val software = icon.copy(Bitmap.Config.ARGB_8888, false)
            if (software !== icon && !icon.isRecycled) {
                icon.recycle()
            }
            if (software != null) {
                avatarCache.put(iconUri, software)
            }
            software
        } catch (_: Exception) {
            null
        }
    }

    fun findContactByRawNumber(ctx: Context, rawNumber: String): ContactInfo? {
        if (!Permission.contacts.isGranted) {
            return null
        }

        val uri = Uri.withAppendedPath(
            PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(rawNumber)
        )

        val cursor: Cursor? = try {
            ctx.contentResolver.query(
                uri,
                arrayOf(
                    PhoneLookup.CONTACT_ID,
                    PhoneLookup.DISPLAY_NAME,
                    PhoneLookup.PHOTO_URI
                ),
                null,
                null,
                null
            )
        } catch (e: Exception) {
            null
        }

        cursor?.use {
            val idIndex = it.getColumnIndex(PhoneLookup.CONTACT_ID)
            val nameIndex = it.getColumnIndex(PhoneLookup.DISPLAY_NAME)
            val iconIndex = it.getColumnIndex(PhoneLookup.PHOTO_URI)

            while (it.moveToNext()) {
                val ci = ContactInfo(
                    id = it.getString(idIndex),
                    name = it.getString(nameIndex),
                    iconUri = it.getString(iconIndex)
                )
//                logd("---- contact matches, name: ${ci.name}, icon: ${ci.iconUri}")
                return ci
            }
        }
        return null
    }

    fun findContactByNumberPrefix(
        ctx: Context,
        rawNumber: String, // This function assumes the `incomingNumber` matches the `pattern`
        pattern: String,
        patternFlags: Int,
    ): ContactInfo? {
        if (!Permission.contacts.isGranted) {
            return null
        }
        val tolerance = pattern.takeLastWhile { it == '.' }.length

        // 1. Process `Ignore Country Code` and `Raw Number` first
        val number = rawNumber.applyRegexFlags(ctx, patternFlags)

        if (number.length <= tolerance) {
            return null
        }

        val prefixLength = number.length - tolerance
        val prefix = number.substring(0, prefixLength)

        // Here we can't search with `LIKE%` because contact numbers can contain special characters, e.g.
        //  + 1 222-333-4444
        // So we list all contacts and compare them one by one. The performance should be okay...
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        val cursor = try {
            ctx.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,   // No selection → fetch all (usually fast enough)
                null,
                null
            )
        } catch (e: Exception) {
            null
        }

        cursor?.use {
            val idIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val photoIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

            while (it.moveToNext()) {
                val contactNumber = it.getString(numberIndex) ?: continue
                // Remove these characters: ( ) - space
                //   "+1 (555) 999-0000" -> "+15559990000"
                val cleanContactNumber = contactNumber.replace(Regex("[^+0-9]+"), "")

                // The number must match the regex
                if (!pattern.regexMatchesNumber(ctx, cleanContactNumber, patternFlags)) {
                    continue
                }

                // Check if the contact number starts with the prefix AND has 'tolerance' more digits
                if (cleanContactNumber.startsWith(prefix) &&
                    cleanContactNumber.length == prefix.length + tolerance) {

                    return ContactInfo(
                        id = it.getString(idIndex) ?: "",
                        name = it.getString(nameIndex) ?: "",
                        iconUri = it.getString(photoIndex)
                    )
                }
            }
        }

        return null
    }

    // Find a list of groups that contain this number,
    // returns the group names
    @SuppressLint("Range")
    fun findGroupsContainNumber(ctx: Context, rawNumber: String): List<String> {
        val groupNames = mutableListOf<String>()

        if (!Permission.contacts.isGranted) {
            return groupNames
        }

        val contactId = findContactByRawNumber(ctx, rawNumber)?.id

        if (contactId != null) {

            // Query to get the group IDs this contact belongs to
            val groupCursor = ctx.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(GroupMembership.GROUP_ROW_ID),
                "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(contactId, GroupMembership.CONTENT_ITEM_TYPE),
                null
            )

            // iterate all groups
            groupCursor?.use { gc ->
                while (gc.moveToNext()) {
                    val groupId = gc.getString(gc.getColumnIndex(GroupMembership.GROUP_ROW_ID))

                    // Query the group details to get the group name
                    val cursor = ctx.contentResolver.query(
                        ContactsContract.Groups.CONTENT_URI,
                        arrayOf(ContactsContract.Groups.TITLE),
                        "${ContactsContract.Groups._ID} = ?",
                        arrayOf(groupId),
                        null
                    )

                    cursor?.use { gcDetail ->
                        if (gcDetail.moveToFirst()) {
                            val groupName =
                                gcDetail.getString(gcDetail.getColumnIndex(ContactsContract.Groups.TITLE))
                            groupNames.add(groupName)
                        }
                    }
                }
            }
        }

        return groupNames
    }
}