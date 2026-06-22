package com.lhh.imagenvideoprocessingapp.data.repository

import android.content.Context
import com.lhh.imagenvideoprocessingapp.domain.model.CollageLayoutTemplate
import org.json.JSONObject

class CollageLayoutRepository(private val context: Context) {

    fun loadTemplates(): List<CollageLayoutTemplate> {
        val json = context.assets.open("layouts/manifest.json").bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val layouts = root.getJSONArray("layouts")
        return buildList {
            for (i in 0 until layouts.length()) {
                val item = layouts.getJSONObject(i)
                add(
                    CollageLayoutTemplate(
                        id = item.getString("id"),
                        name = item.getString("name"),
                        rows = item.getInt("rows"),
                        cols = item.getInt("cols"),
                    ),
                )
            }
        }
    }

    fun findTemplate(id: String, templates: List<CollageLayoutTemplate>): CollageLayoutTemplate {
        return templates.firstOrNull { it.id == id }
            ?: templates.firstOrNull()
            ?: CollageLayoutTemplate("grid_4", "四宫格", 2, 2)
    }
}
