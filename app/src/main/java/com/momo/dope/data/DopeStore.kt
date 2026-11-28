package com.momo.dope.data

import android.content.Context
import com.momo.dope.model.AppData
import kotlinx.serialization.json.Json
import java.io.File

/** Single JSON file persistence. Personal app: no database needed. */
class DopeStore(context: Context) {
    private val file = File(context.filesDir, "dope.json")
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun load(): AppData {
        val loaded = runCatching { if (file.exists()) json.decodeFromString<AppData>(file.readText()) else null }.getOrNull()
        val data = loaded ?: AppData()
        return if (data.profiles.isEmpty()) data.copy(profiles = Seed.profiles, activeProfileId = Seed.profiles.first().id) else data
    }

    fun save(data: AppData) {
        val tmp = File(file.parentFile, "dope.json.tmp")
        tmp.writeText(json.encodeToString(AppData.serializer(), data))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    fun export(): String = json.encodeToString(AppData.serializer(), load())
}
