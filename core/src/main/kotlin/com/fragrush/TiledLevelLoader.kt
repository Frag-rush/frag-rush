package com.fragrush

import com.badlogic.gdx.assets.loaders.FileHandleResolver
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver
import com.badlogic.gdx.maps.MapObject
import com.badlogic.gdx.maps.MapProperties
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.maps.tiled.TmxMapLoader
import kotlin.math.abs

internal class TiledLevelLoader(private val resolver: FileHandleResolver = InternalFileHandleResolver()) {
    fun load(path: String): Level {
        return try {
            // libGDX converts Tiled's top-left origin to the game's bottom-left origin.
            val map = TmxMapLoader(resolver).load(path)
            try {
                readLevel(map)
            } finally {
                map.dispose()
            }
        } catch (error: RuntimeException) {
            throw IllegalArgumentException("Invalid level $path: ${error.message}", error)
        }
    }

    private fun readLevel(map: TiledMap): Level {
        val props = map.properties
        val scale = props.positiveNumber("pixelsPerMeter")
        require(props.requiredText("orientation") == "orthogonal") { "Use an orthogonal map" }
        val width = props.positiveNumber("width") * props.positiveNumber("tilewidth") / scale
        val height = props.positiveNumber("height") * props.positiveNumber("tileheight") / scale
        require(abs(width - Arena.WIDTH) < 0.001f && abs(height - Arena.HEIGHT) < 0.001f) {
            "The map must cover ${Arena.WIDTH} × ${Arena.HEIGHT} world units"
        }

        val platforms = map.objects("Terrain").map { readTerrain(it, scale) }
        require(platforms.any { it.kind == TerrainKind.FLOOR }) { "Terrain needs a floor" }
        require(platforms.distinct().size == platforms.size) { "Terrain contains duplicate objects" }
        val actors = map.objects("Actors")
        val heroes = actors.filter { it.type() == "hero" }
        require(heroes.size == 1) { "Actors needs exactly one hero point" }
        val hero = readPoint(heroes.single(), scale)
        val targets = actors.filter { it.type() != "hero" }.map { readGuard(it, scale) }
        require(targets.isNotEmpty()) { "Actors needs at least one guard" }
        require(targets.distinctBy { it.x to it.y }.size == targets.size) { "Guards need distinct positions" }
        val releasePoint = YardRig.hand(ThrowPose.RELEASE, hero)
        require(inBounds(releasePoint)) { "The hero's release point must be on the map" }

        return Level(
            name = props.requiredText("title"),
            targets = targets,
            platforms = platforms,
            charge = Charge(props.positiveNumber("fuseSeconds"), props.positiveNumber("blastRadius")),
            yard = YardPresentation(hero, props.positiveNumber("dragScale"), props.requiredText("hint")),
            throwLimit = props.positiveInt("throwLimit"),
            launchPoint = releasePoint,
        )
    }

    private fun readTerrain(item: MapObject, scale: Float): Platform {
        require(item is RectangleMapObject) { "${item.label()} must be a rectangle" }
        requireUpright(item)
        val rect = item.rectangle
        val kind = when (item.type()) {
            "floor" -> TerrainKind.FLOOR
            "barrier" -> TerrainKind.BARRIER
            "crate" -> TerrainKind.CRATE
            else -> error("Unknown terrain type '${item.type()}' on ${item.label()}")
        }
        val platform = Platform(rect.x / scale, rect.y / scale, rect.width / scale, rect.height / scale, kind)
        require(platform.width > 0f && platform.height > 0f &&
            inBounds(WorldPoint(platform.x, platform.y)) &&
            inBounds(WorldPoint(platform.x + platform.width, platform.y + platform.height))
        ) { "${item.label()} must have positive size and fit inside the map" }
        return platform
    }

    private fun readGuard(item: MapObject, scale: Float): RelayTarget {
        val type = when (item.type()) {
            "guard-blue" -> GuardType.BLUE
            "guard-red" -> GuardType.RED
            else -> error("Unknown actor type '${item.type()}' on ${item.label()}")
        }
        val feet = readPoint(item, scale)
        val center = WorldPoint(feet.x, feet.y + GUARD_TARGET_OFFSET)
        require(inBounds(center)) { "${item.label()}'s target center must be on the map" }
        return RelayTarget(center.x, center.y, GuardSpawn(type, feet.y))
    }

    private fun readPoint(item: MapObject, scale: Float): WorldPoint {
        // In the pinned libGDX loader a Tiled point is a zero-sized rectangle.
        require(item is RectangleMapObject && item.rectangle.width == 0f && item.rectangle.height == 0f) {
            "${item.label()} must be a point"
        }
        requireUpright(item)
        val point = WorldPoint(item.rectangle.x / scale, item.rectangle.y / scale)
        require(inBounds(point)) { "${item.label()} must be on the map" }
        return point
    }

    private fun inBounds(point: WorldPoint): Boolean =
        point.x in 0f..Arena.WIDTH && point.y in 0f..Arena.HEIGHT

    private fun requireUpright(item: MapObject) {
        val rotation = item.properties["rotation"] as? Number
        require(rotation == null || rotation.toFloat() == 0f) { "${item.label()} must have zero rotation" }
    }

    private fun TiledMap.objects(name: String): List<MapObject> =
        requireNotNull(layers.get(name)) { "Missing object layer '$name'" }.objects.toList()

    private fun MapObject.type(): String = properties["type"] as? String ?: error("${label()} needs a type")

    private fun MapObject.label(): String = name?.takeIf { it.isNotBlank() } ?: "object #${properties["id"]}"

    private fun MapProperties.requiredText(name: String): String =
        (this[name] as? String)?.takeIf { it.isNotBlank() } ?: error("Missing text property '$name'")

    private fun MapProperties.positiveNumber(name: String): Float =
        (this[name] as? Number)?.toFloat()?.takeIf { it.isFinite() && it > 0f }
            ?: error("'$name' must be a positive number")

    private fun MapProperties.positiveInt(name: String): Int =
        (this[name] as? Int)?.takeIf { it > 0 } ?: error("'$name' must be a positive integer")

    private companion object {
        const val GUARD_TARGET_OFFSET = 0.64f
    }
}
