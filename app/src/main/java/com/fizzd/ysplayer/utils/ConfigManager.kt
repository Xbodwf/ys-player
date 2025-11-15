package com.fizzd.ysplayer.utils

import android.content.Context
import com.fizzd.ysplayer.model.ConfigFile
import com.fizzd.ysplayer.model.VideoItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.IOException

class ConfigManager(private val context: Context) {
    
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
    
    private val configAdapter = moshi.adapter(ConfigFile::class.java)
    
    private val configDir: File
        get() {
            val dir = File(context.filesDir, "configs")
            if (!dir.exists()) {
                dir.mkdirs()
            }
            return dir
        }
    
    fun getConfigFiles(): List<File> {
        return configDir.listFiles()?.filter { it.extension == "json" } ?: emptyList()
    }
    
    fun createNewConfig(name: String, videoCount: Int): ConfigFile {
        val config = ConfigFile(
            videos = MutableList(videoCount) { index ->
                VideoItem(
                    id = index,
                    name = "Video ${index + 1}",
                    comments = ""
                )
            }
        )
        
        saveConfig(name, config)
        return config
    }
    
    fun loadConfig(fileName: String): ConfigFile? {
        val file = File(configDir, "$fileName.json")
        if (!file.exists()) return null
        
        return try {
            val json = file.readText()
            configAdapter.fromJson(json)
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }
    
    fun saveConfig(fileName: String, config: ConfigFile): Boolean {
        val file = File(configDir, "$fileName.json")
        
        return try {
            val json = configAdapter.toJson(config)
            file.writeText(json)
            true
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }
    
    fun deleteConfig(fileName: String): Boolean {
        val file = File(configDir, "$fileName.json")
        return file.delete()
    }
    
    fun exportConfig(fileName: String, destinationPath: String): Boolean {
        val sourceFile = File(configDir, "$fileName.json")
        val destFile = File(destinationPath)
        
        return try {
            sourceFile.copyTo(destFile, overwrite = true)
            true
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }
    
    fun importConfig(sourcePath: String): String? {
        val sourceFile = File(sourcePath)
        if (!sourceFile.exists()) return null
        
        val fileName = sourceFile.nameWithoutExtension
        val destFile = File(configDir, "${fileName}.json")
        
        return try {
            sourceFile.copyTo(destFile, overwrite = true)
            fileName
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }
}

