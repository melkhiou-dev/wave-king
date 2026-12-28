package com.example.game.render

/**
 * Articulated giant water serpent meshes for the rarest legendary surprise: "Sea Guardian".
 * Built in 13-float VEHICLE_FS PBR format: pos(3), normal(3), uv(2), colorRough(4), metallic(1).
 * The serpent is assembled from:
 * - Sculpted horned dragon-serpent head with snout, brow ridges, glowing eyes & collar crest
 * - Tapered scaly body segment with dorsal fin spine & side water-ridge fins
 * - Sweeping wide forked fluke tail fin
 */
class SeaGuardianMesh {
    private val layout = intArrayOf(3, 3, 2, 4, 1)
    val headMesh: GpuMesh
    val bodyMesh: GpuMesh
    val tailMesh: GpuMesh

    init {
        headMesh = MeshBuilder(6144, 3072).also { buildHead(it) }.build(layout)
        bodyMesh = MeshBuilder(4096, 2048).also { buildBodySegment(it) }.build(layout)
        tailMesh = MeshBuilder(2048, 1024).also { buildTailFin(it) }.build(layout)
    }

    fun release() {
        headMesh.release()
        bodyMesh.release()
        tailMesh.release()
    }

    private fun buildHead(b: MeshBuilder) {
        // Armored sea-emerald cranium & elongated horned snout facing +Z
        MeshGeo.sphere(b, 0f, 0.25f, 0f, 1.35f, 1.05f, 1.65f, 14, 10, 0.16f, 0.72f, 0.78f, 0.20f, 0.35f)
        // Upper jaw snout
        MeshGeo.cylinderZ(b, 0f, 0.12f, 1.65f, 1.12f, 0.62f, 1.85f, 12, 0.18f, 0.78f, 0.84f, 0.18f, 0.32f)
        // Lower hinged jaw slightly open for dramatic roar silhouette
        MeshGeo.rotatedBoxX(b, 0f, -0.52f, 1.35f, 1.50f, 0.42f, 2.25f, 0.16f, 0.72f, 0.90f, 0.92f, 0.30f, 0.15f)
        // Bright pearl-foam belly throat scale plate
        MeshGeo.box(b, 0f, -0.45f, -0.25f, 1.65f, 0.38f, 1.45f, 0.82f, 0.96f, 0.96f, 0.28f, 0.12f)
        // Fierce sweeping brow ridges & glowing gold-aqua serpent eyes
        for (side in floatArrayOf(-1f, 1f)) {
            MeshGeo.rotatedBoxZ(b, side * 0.96f, 0.68f, 0.65f, 0.56f, 0.24f, 1.05f, side * -0.24f, 0.12f, 0.56f, 0.68f, 0.22f, 0.45f)
            MeshGeo.sphere(b, side * 1.02f, 0.46f, 0.86f, 0.24f, 0.20f, 0.28f, 8, 6, 1.0f, 0.92f, 0.36f, 0.08f, 0.65f)
            // Long swept pearl-gold guardian horns curving backward
            MeshGeo.cylinderZ(b, side * 0.82f, 1.15f, -0.78f, 0.26f, 0.06f, 2.15f, 10, 0.92f, 0.88f, 0.58f, 0.22f, 0.62f)
            // Cheek fin whiskers / flowing gills
            MeshGeo.rotatedBoxZ(b, side * 1.52f, 0.08f, -0.65f, 0.95f, 0.14f, 1.45f, side * 0.32f, 0.34f, 0.94f, 0.88f, 0.16f, 0.25f)
        }
        // Central dorsal crown crest spine
        MeshGeo.rotatedBoxX(b, 0f, 1.32f, -0.45f, 0.22f, 1.15f, 1.45f, -0.58f, 0.42f, 0.96f, 0.90f, 0.18f, 0.25f)
        MeshGeo.rotatedBoxX(b, 0f, 1.05f, -1.45f, 0.18f, 0.95f, 1.10f, -0.68f, 0.32f, 0.92f, 0.88f, 0.18f, 0.25f)
    }

    private fun buildBodySegment(b: MeshBuilder) {
        // Thick muscular scaled sea-emerald body cylinder with bright aquamarine belly
        MeshGeo.cylinderZ(b, 0f, 0f, 0f, 1.18f, 1.24f, 2.35f, 14, 0.14f, 0.68f, 0.78f, 0.22f, 0.36f)
        MeshGeo.box(b, 0f, -0.82f, 0f, 1.52f, 0.55f, 2.15f, 0.78f, 0.96f, 0.95f, 0.28f, 0.10f)
        // Tall translucent-style dorsal ridge spine running down the back
        MeshGeo.rotatedBoxX(b, 0f, 1.42f, 0f, 0.18f, 0.98f, 1.85f, -0.22f, 0.36f, 0.96f, 0.90f, 0.16f, 0.28f)
        // Side stabilizing hydro-ridges
        for (side in floatArrayOf(-1f, 1f)) {
            MeshGeo.box(b, side * 1.24f, 0.05f, 0f, 0.52f, 0.16f, 1.75f, 0.24f, 0.86f, 0.88f, 0.20f, 0.30f)
        }
    }

    private fun buildTailFin(b: MeshBuilder) {
        MeshGeo.cylinderZ(b, 0f, 0f, 0.6f, 0.38f, 0.92f, 2.1f, 12, 0.14f, 0.68f, 0.78f, 0.22f, 0.34f)
        // Wide sweeping forked marine fluke tail
        for (side in floatArrayOf(-1f, 1f)) {
            MeshGeo.rotatedBoxZ(b, side * 1.55f, 0.25f, -1.05f, 2.85f, 0.18f, 1.65f, side * -0.18f, 0.30f, 0.94f, 0.90f, 0.16f, 0.26f)
        }
    }
}
