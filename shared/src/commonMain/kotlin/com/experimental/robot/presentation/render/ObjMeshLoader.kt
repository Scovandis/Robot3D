package com.experimental.robot.presentation.render

import androidx.compose.ui.graphics.Color

object ObjMeshLoader {

    fun parseMaterials(mtlText: String): Map<String, Color> {
        val materials = mutableMapOf<String, Color>()
        var currentName: String? = null

        mtlText.lineSequence().forEach { rawLine ->
            val tokens = rawLine.substringBefore('#').trim().split(WHITESPACE)
            if (tokens.isEmpty() || tokens[0].isBlank()) return@forEach

            when (tokens[0]) {
                "newmtl" -> currentName = tokens.getOrNull(1)
                "Kd" -> {
                    val name = currentName ?: return@forEach
                    val r = tokens.getOrNull(1)?.toFloatOrNull() ?: return@forEach
                    val g = tokens.getOrNull(2)?.toFloatOrNull() ?: return@forEach
                    val b = tokens.getOrNull(3)?.toFloatOrNull() ?: return@forEach
                    materials[name] = Color(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f))
                }
            }
        }
        return materials
    }

    fun parse(
        objText: String,
        materials: Map<String, Color> = emptyMap(),
        fallbackColor: Color = Color.Gray,
        scale: Float = 1f,
        translate: Vec3 = Vec3.ZERO,
        emissiveMaterials: Set<String> = emptySet(),
    ): Mesh {
        val vertices = mutableListOf<Vec3>()
        val faces = mutableListOf<Face>()
        var currentColor = fallbackColor
        var currentEmissive = false

        objText.lineSequence().forEach { rawLine ->
            val tokens = rawLine.substringBefore('#').trim().split(WHITESPACE)
            if (tokens.isEmpty() || tokens[0].isBlank()) return@forEach

            when (tokens[0]) {
                "v" -> {
                    val x = tokens.getOrNull(1)?.toFloatOrNull() ?: return@forEach
                    val y = tokens.getOrNull(2)?.toFloatOrNull() ?: return@forEach
                    val z = tokens.getOrNull(3)?.toFloatOrNull() ?: return@forEach
                    vertices += Vec3(x, y, z) * scale + translate
                }

                "usemtl" -> {
                    val name = tokens.getOrNull(1)
                    currentColor = materials[name] ?: fallbackColor
                    currentEmissive = name in emissiveMaterials
                }

                "f" -> {
                    val indices = tokens.drop(1).mapNotNull { it.toObjVertexIndex(vertices.size) }
                    if (indices.size >= 3) {
                        faces += Face(indices.toIntArray(), currentColor, currentEmissive)
                    }
                }

            }
        }

        return Mesh(vertices, faces)
    }

    private fun String.toObjVertexIndex(vertexCountSoFar: Int): Int? {
        val raw = substringBefore('/').toIntOrNull() ?: return null
        return if (raw < 0) vertexCountSoFar + raw else raw - 1
    }

    private val WHITESPACE = Regex("\\s+")
}
