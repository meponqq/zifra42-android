package ru.zifra42.app.feature.onboarding

import android.content.Context
import android.graphics.Bitmap
import android.opengl.Matrix
import android.view.Choreographer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.SwapChain
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.Utils
import kotlinx.coroutines.launch
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraColors
import ru.zifra42.app.core.model.UserSettings
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.tan

private data class PhonePoseRad(
    val x: Float,
    val y: Float,
    val z: Float,
)

// Exact poses matching Svelte Mini App IntroStage.svelte (radians, YXZ Euler).
private val introPoses = listOf(
    PhonePoseRad(x = -0.065f, y = -0.16f, z = -0.038f),
    PhonePoseRad(x = 0.045f, y = 0.16f, z = 0.028f),
    PhonePoseRad(x = -0.030f, y = -0.105f, z = -0.018f),
    PhonePoseRad(x = -0.055f, y = 0.18f, z = 0.036f),
)

private val hiddenBadgeNodes = setOf("Day", "Schedule", "Journal", "Style")

private fun interpolatePose(pagerOffset: Float): PhonePoseRad {
    val clamped = pagerOffset.coerceIn(0f, (introPoses.size - 1).toFloat())
    val i0 = floor(clamped).toInt().coerceIn(0, introPoses.lastIndex)
    val i1 = (i0 + 1).coerceIn(0, introPoses.lastIndex)
    val t = clamped - i0
    val a = introPoses[i0]
    val b = introPoses[i1]
    return PhonePoseRad(
        x = a.x + (b.x - a.x) * t,
        y = a.y + (b.y - a.y) * t,
        z = a.z + (b.z - a.z) * t,
    )
}

/**
 * Real native 3D smartphone stage rendering `assets/intro/cockpit.glb` via Google Filament (Apache-2.0).
 * Falls back cleanly to a 2D replica bitmap in Compose Preview or if GL init fails.
 */
@Composable
fun InteractivePhoneStage(
    step: Int,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    pagerOffset: Float = step.toFloat(),
) {
    val context = LocalContext.current
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val inspection = LocalInspectionMode.current
    val systemDark = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()

    val previewTokens = ZifraColors.tokens(settings.palette, settings.themeMode, systemDark)
    val beamColor = previewTokens.scheduleAccent

    var focusedPairIndex by remember { mutableIntStateOf(0) }
    var miniEiosTab by remember { mutableIntStateOf(0) }
    var filamentFailed by remember { mutableStateOf(false) }

    val screenBitmap = remember {
        Bitmap.createBitmap(PhoneScreenCanvas.BITMAP_W, PhoneScreenCanvas.BITMAP_H, Bitmap.Config.ARGB_8888)
    }
    var bitmapVersion by remember { mutableIntStateOf(0) }

    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }

    val basePose = interpolatePose(pagerOffset)
    val totalRotX = (basePose.x + dragY.value).coerceIn(-0.42f, 0.42f)
    val totalRotY = (basePose.y + dragX.value).coerceIn(-0.62f, 0.62f)
    val totalRotZ = basePose.z

    LaunchedEffect(step, settings.group, settings.subgroup, settings.palette, settings.themeMode, systemDark, focusedPairIndex, miniEiosTab) {
        PhoneScreenCanvas.renderInto(
            context = context,
            bitmap = screenBitmap,
            step = step,
            settings = settings,
            focusedPairIndex = focusedPairIndex,
            eiosTab = miniEiosTab,
            systemDark = systemDark,
        )
        bitmapVersion += 1
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!screenBitmap.isRecycled) screenBitmap.recycle()
        }
    }

    val useFilament = !inspection && !filamentFailed
    val rendererHolder = remember { arrayOfNulls<FilamentCockpitRenderer>(1) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            beamColor.copy(alpha = 0.24f),
                            beamColor.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.45f),
                        radius = size.minDimension * 0.72f,
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.50f, size.height * 0.45f),
                )
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (colors.isLight) 0.22f else 0.70f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.94f),
                        radius = size.width * 0.30f,
                    ),
                    topLeft = Offset(size.width * 0.24f, size.height * 0.89f),
                    size = Size(size.width * 0.52f, size.height * 0.08f),
                )
            }
            .pointerInput(step) {
                detectTapGestures {
                    when (step) {
                        0, 1 -> focusedPairIndex = (focusedPairIndex + 1) % 4
                        2 -> miniEiosTab = (miniEiosTab + 1) % 4
                        else -> Unit
                    }
                }
            }
            .pointerInput(animationsEnabled) {
                detectDragGestures(
                    onDragEnd = {
                        scope.launch {
                            launch { dragX.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) }
                            launch { dragY.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            launch { dragX.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)) }
                            launch { dragY.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)) }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            dragX.snapTo((dragX.value + dragAmount.x * 0.0042f).coerceIn(-0.48f, 0.48f))
                            dragY.snapTo((dragY.value + dragAmount.y * 0.0034f).coerceIn(-0.30f, 0.30f))
                        }
                    },
                )
            }
            .semantics {
                contentDescription = "Интерактивная 3D-модель смартфона Zifra 42. Потяните, чтобы повернуть, или нажмите на экран."
            },
        contentAlignment = Alignment.Center,
    ) {
        if (useFilament) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val textureView = TextureView(ctx).apply {
                        isOpaque = false
                    }
                    runCatching {
                        val r = FilamentCockpitRenderer(ctx, textureView) {
                            filamentFailed = true
                        }
                        rendererHolder[0] = r
                        r.updatePose(totalRotX, totalRotY, totalRotZ)
                        r.updateAccent(beamColor)
                        r.uploadScreenBitmap(screenBitmap)
                    }.onFailure {
                        filamentFailed = true
                    }
                    textureView
                },
                update = {
                    val r = rendererHolder[0] ?: return@AndroidView
                    r.updatePose(totalRotX, totalRotY, totalRotZ)
                    r.updateAccent(beamColor)
                    if (bitmapVersion >= 0) {
                        r.uploadScreenBitmap(screenBitmap)
                    }
                },
            )
            DisposableEffect(Unit) {
                onDispose {
                    rendererHolder[0]?.destroy()
                    rendererHolder[0] = null
                }
            }
        } else {
            // Safe 2D fallback replica matching the same 786x1572 canvas output.
            val frameShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxHeight(0.92f)
                    .aspectRatio(0.50f)
                    .graphicsLayer {
                        cameraDistance = 14f * this.density
                        rotationX = -(totalRotX * 180f / PI.toFloat())
                        rotationY = (totalRotY * 180f / PI.toFloat())
                        rotationZ = -(totalRotZ * 180f / PI.toFloat())
                    }
                    .clip(frameShape)
                    .background(lerp(Color(0xFF1A1D24), beamColor, 0.16f))
                    .border(1.5.dp, Color(0xFF5A6272), frameShape)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                if (bitmapVersion >= 0 && !screenBitmap.isRecycled) {
                    Image(
                        bitmap = screenBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

private class FilamentCockpitRenderer(
    context: Context,
    private val textureView: TextureView,
    private val onFailure: () -> Unit,
) : Choreographer.FrameCallback {
    private val choreographer = Choreographer.getInstance()
    private val uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
    private var engine: Engine? = null
    private var renderer: Renderer? = null
    private var scene: Scene? = null
    private var view: View? = null
    private var camera: Camera? = null
    private var swapChain: SwapChain? = null
    private var assetLoader: AssetLoader? = null
    private var resourceLoader: ResourceLoader? = null
    private var materialProvider: UbershaderProvider? = null
    private var asset: FilamentAsset? = null
    private var indirectLight: IndirectLight? = null
    private var screenTexture: Texture? = null
    private var displayMaterials: List<MaterialInstance> = emptyList()
    private var accentMaterials: List<MaterialInstance> = emptyList()
    private var keyLightEntity: Int = 0
    private var rimLightEntity: Int = 0
    private var fillLightEntity: Int = 0
    private var cameraEntity: Int = 0

    private var rotX = -0.065f
    private var rotY = -0.16f
    private var rotZ = -0.038f
    private var lastUploadedGeneration = -1
    private var currentAccentColor: Color? = null
    private var viewWidth = 0
    private var viewHeight = 0
    private var baseDistance = 8.4f
    private var destroyed = false
    private var dirty = true

    private val screenSampler = TextureSampler(
        TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
        TextureSampler.MagFilter.LINEAR,
        TextureSampler.WrapMode.CLAMP_TO_EDGE,
    )
    private val coolTint = Color(0xFFD8DFEA)
    private val modelMatrix = FloatArray(16)
    private var currentBitmapHash = 0

    init {
        Utils.init()
        val eng = Engine.create()
        engine = eng
        val ren = eng.createRenderer()
        renderer = ren
        val sc = eng.createScene()
        scene = sc
        val vw = eng.createView()
        view = vw
        cameraEntity = EntityManager.get().create()
        val cam = eng.createCamera(cameraEntity)
        camera = cam

        // Transparent clear so the Compose background and glow shine behind the 3D handset.
        ren.clearOptions = ren.clearOptions.apply {
            clear = true
            clearColor = doubleArrayOf(0.0, 0.0, 0.0, 0.0)
        }
        sc.skybox = null
        vw.scene = sc
        vw.camera = cam
        vw.blendMode = View.BlendMode.TRANSLUCENT
        vw.isShadowingEnabled = false

        setupLighting(eng, sc)
        loadCockpitGlb(context, eng, sc)

        uiHelper.isOpaque = false
        uiHelper.renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                val e = engine ?: return
                swapChain?.let { e.destroySwapChain(it) }
                swapChain = e.createSwapChain(surface)
                dirty = true
            }

            override fun onDetachedFromSurface() {
                val e = engine ?: return
                swapChain?.let {
                    e.destroySwapChain(it)
                    e.flushAndWait()
                }
                swapChain = null
            }

            override fun onResized(width: Int, height: Int) {
                if (width <= 0 || height <= 0) return
                viewWidth = width
                viewHeight = height
                view?.viewport = Viewport(0, 0, width, height)
                updateCameraProjection()
                dirty = true
            }
        }
        uiHelper.attachTo(textureView)
        choreographer.postFrameCallback(this)
    }

    private fun setupLighting(eng: Engine, sc: Scene) {
        // Soft studio spherical harmonics for realistic metallic graphite & titanium highlights.
        val bands = floatArrayOf(
            // L00
            0.52f, 0.54f, 0.58f,
            // L1-1, L10, L11
            0.18f, 0.19f, 0.22f,
            0.26f, 0.27f, 0.30f,
            0.15f, 0.16f, 0.20f,
            // L2
            0.06f, 0.06f, 0.08f,
            0.08f, 0.08f, 0.10f,
            0.05f, 0.05f, 0.07f,
            0.07f, 0.07f, 0.09f,
            0.04f, 0.04f, 0.06f,
        )
        indirectLight = IndirectLight.Builder()
            .irradiance(3, bands)
            .intensity(32_000f)
            .build(eng)
        sc.indirectLight = indirectLight

        val em = EntityManager.get()
        keyLightEntity = em.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.957f, 0.89f)
            .intensity(92_000f)
            .direction(-0.48f, -0.75f, -0.45f)
            .castShadows(false)
            .build(eng, keyLightEntity)
        sc.addEntity(keyLightEntity)

        rimLightEntity = em.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.847f, 0.875f, 0.918f)
            .intensity(68_000f)
            .direction(0.86f, -0.42f, 0.18f)
            .castShadows(false)
            .build(eng, rimLightEntity)
        sc.addEntity(rimLightEntity)

        fillLightEntity = em.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.847f, 0.875f, 0.918f)
            .intensity(28_000f)
            .direction(-0.30f, 0.90f, -0.14f)
            .castShadows(false)
            .build(eng, fillLightEntity)
        sc.addEntity(fillLightEntity)
    }

    private fun loadCockpitGlb(context: Context, eng: Engine, sc: Scene) {
        val bytes = context.assets.open("intro/cockpit.glb").use { it.readBytes() }
        val buffer = ByteBuffer.allocateDirect(bytes.size).apply {
            put(bytes)
            rewind()
        }
        val provider = UbershaderProvider(eng)
        materialProvider = provider
        val loader = AssetLoader(eng, provider, EntityManager.get())
        assetLoader = loader
        val loaded = loader.createAsset(buffer) ?: error("Unable to parse cockpit.glb")
        asset = loaded

        val resLoader = ResourceLoader(eng)
        resourceLoader = resLoader
        resLoader.loadResources(loaded)
        loaded.releaseSourceData()

        sc.addEntities(loaded.entities)
        // Remove baked floating side badges, matching cockpit.ts.
        for (badgeName in hiddenBadgeNodes) {
            val entity = loaded.getFirstEntityByName(badgeName)
            if (entity != 0) sc.remove(entity)
        }

        // Create dynamic display texture.
        val tex = Texture.Builder()
            .width(PhoneScreenCanvas.BITMAP_W)
            .height(PhoneScreenCanvas.BITMAP_H)
            .levels(4)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.SRGB8_A8)
            .build(eng)
        screenTexture = tex

        val foundDisplay = mutableListOf<MaterialInstance>()
        val foundAccent = mutableListOf<MaterialInstance>()
        val rm = eng.renderableManager
        for (entity in loaded.entities) {
            val ri = rm.getInstance(entity)
            if (ri == 0) continue
            val count = rm.getPrimitiveCount(ri)
            for (p in 0 until count) {
                val mi = rm.getMaterialInstanceAt(ri, p)
                when (mi.name) {
                    "Display" -> {
                        foundDisplay += mi
                        configureDisplayMaterial(mi, tex)
                    }
                    "Accent" -> foundAccent += mi
                }
            }
        }
        displayMaterials = foundDisplay
        accentMaterials = foundAccent
        applyTransform()
    }

    private fun configureDisplayMaterial(mi: MaterialInstance, tex: Texture) {
        val mat = mi.material
        if (mat.hasParameter("baseColorMap")) {
            runCatching { mi.setParameter("baseColorMap", tex, screenSampler) }
        }
        if (mat.hasParameter("emissiveMap")) {
            runCatching { mi.setParameter("emissiveMap", tex, screenSampler) }
        }
        if (mat.hasParameter("baseColorFactor")) {
            runCatching { mi.setParameter("baseColorFactor", 0.20f, 0.20f, 0.20f, 1.0f) }
        }
        if (mat.hasParameter("emissiveFactor")) {
            runCatching { mi.setParameter("emissiveFactor", 1.0f, 1.0f, 1.0f) }
        }
        if (mat.hasParameter("metallicFactor")) {
            runCatching { mi.setParameter("metallicFactor", 0.0f) }
        }
        if (mat.hasParameter("roughnessFactor")) {
            runCatching { mi.setParameter("roughnessFactor", 0.45f) }
        }
    }

    fun updatePose(x: Float, y: Float, z: Float) {
        if (destroyed) return
        if (rotX == x && rotY == y && rotZ == z) return
        rotX = x
        rotY = y
        rotZ = z
        applyTransform()
        updateCameraDistance()
        dirty = true
    }

    fun updateAccent(color: Color) {
        if (destroyed || color == currentAccentColor) return
        currentAccentColor = color
        val eng = engine ?: return
        val lm = eng.lightManager
        val rim = lerp(color, coolTint, 0.66f)
        val edge = lerp(color, coolTint, 0.82f)
        if (rimLightEntity != 0) {
            val ri = lm.getInstance(rimLightEntity)
            if (ri != 0) lm.setColor(ri, rim.red, rim.green, rim.blue)
        }
        if (fillLightEntity != 0) {
            val fi = lm.getInstance(fillLightEntity)
            if (fi != 0) lm.setColor(fi, edge.red, edge.green, edge.blue)
        }
        for (mi in accentMaterials) {
            val mat = mi.material
            if (mat.hasParameter("baseColorFactor")) {
                runCatching { mi.setParameter("baseColorFactor", color.red, color.green, color.blue, 1.0f) }
            }
            if (mat.hasParameter("emissiveFactor")) {
                runCatching { mi.setParameter("emissiveFactor", color.red * 0.34f, color.green * 0.34f, color.blue * 0.34f) }
            }
        }
        dirty = true
    }

    fun uploadScreenBitmap(bitmap: Bitmap) {
        if (destroyed || bitmap.isRecycled) return
        val gen = bitmap.generationId
        val hash = System.identityHashCode(bitmap) xor gen
        if (hash == currentBitmapHash && lastUploadedGeneration == gen) return
        currentBitmapHash = hash
        lastUploadedGeneration = gen
        val byteCount = bitmap.allocationByteCount
        val buf = ByteBuffer.allocateDirect(byteCount)
        bitmap.copyPixelsToBuffer(buf)
        buf.rewind()
        val tex = screenTexture ?: return
        val eng = engine ?: return
        runCatching {
            val descriptor = Texture.PixelBufferDescriptor(
                buf,
                Texture.Format.RGBA,
                Texture.Type.UBYTE,
            )
            tex.setImage(eng, 0, descriptor)
            tex.generateMipmaps(eng)
            dirty = true
        }
    }

    private fun applyTransform() {
        val eng = engine ?: return
        val loaded = asset ?: return
        val tm = eng.transformManager
        val rootInstance = tm.getInstance(loaded.root)
        if (rootInstance == 0) return

        // Match Three.js YXZ Euler order: R = Ry * Rx * Rz.
        val degX = (rotX * 180.0 / PI).toFloat()
        val degY = (rotY * 180.0 / PI).toFloat()
        val degZ = (rotZ * 180.0 / PI).toFloat()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, degY, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, degX, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, degZ, 0f, 0f, 1f)
        tm.setTransform(rootInstance, modelMatrix)

        val lm = eng.lightManager
        if (keyLightEntity != 0) {
            val ki = lm.getInstance(keyLightEntity)
            if (ki != 0) {
                val lx = -(3.2f + rotY * 3.0f)
                val ly = -5.0f
                val lz = -3.0f
                lm.setDirection(ki, lx, ly, lz)
            }
        }
        if (rimLightEntity != 0) {
            val ri = lm.getInstance(rimLightEntity)
            if (ri != 0) {
                lm.setDirection(ri, 4.0f, -(2.2f + rotX * 2.0f), 0.85f)
            }
        }
    }

    private fun updateCameraProjection() {
        val cam = camera ?: return
        if (viewWidth <= 0 || viewHeight <= 0) return
        val aspect = viewWidth.toDouble() / viewHeight.toDouble()
        val fov = 29.0
        baseDistance = (max(4.26, 2.68 / aspect) / (2.0 * tan(fov * PI / 360.0))).toFloat()
        cam.setProjection(fov, aspect, 0.1, 50.0, Camera.Fov.VERTICAL)
        updateCameraDistance()
    }

    private fun updateCameraDistance() {
        val cam = camera ?: return
        val z = baseDistance +
            0.84f * max(0f, abs(rotX) - 0.09f) +
            0.43f * max(0f, abs(rotY) - 0.25f)
        cam.lookAt(
            0.0, 0.0, z.toDouble(),
            0.0, 0.0, 0.0,
            0.0, 1.0, 0.0,
        )
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (destroyed) return
        choreographer.postFrameCallback(this)
        val sc = swapChain ?: return
        val ren = renderer ?: return
        val vw = view ?: return
        if (!dirty || !uiHelper.isReadyToRender) return
        dirty = false
        try {
            if (ren.beginFrame(sc, frameTimeNanos)) {
                ren.render(vw)
                ren.endFrame()
            }
        } catch (_: Throwable) {
            destroyed = true
            onFailure()
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        choreographer.removeFrameCallback(this)
        uiHelper.detach()
        runCatching {
            val eng = engine ?: return@runCatching
            asset?.let { assetLoader?.destroyAsset(it) }
            asset = null
            resourceLoader?.destroy()
            resourceLoader = null
            assetLoader?.destroy()
            assetLoader = null
            materialProvider?.destroyMaterials()
            materialProvider?.destroy()
            materialProvider = null
            screenTexture?.let { eng.destroyTexture(it) }
            screenTexture = null
            indirectLight?.let { eng.destroyIndirectLight(it) }
            indirectLight = null
            for (entity in listOf(keyLightEntity, rimLightEntity, fillLightEntity)) {
                if (entity != 0) {
                    scene?.remove(entity)
                    eng.destroyEntity(entity)
                    EntityManager.get().destroy(entity)
                }
            }
            if (cameraEntity != 0) {
                eng.destroyCameraComponent(cameraEntity)
                EntityManager.get().destroy(cameraEntity)
            }
            swapChain?.let { eng.destroySwapChain(it) }
            view?.let { eng.destroyView(it) }
            scene?.let { eng.destroyScene(it) }
            renderer?.let { eng.destroyRenderer(it) }
            eng.destroy()
        }
        engine = null
        renderer = null
        scene = null
        view = null
        camera = null
        swapChain = null
    }
}
