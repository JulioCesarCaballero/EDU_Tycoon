package io.moviles.IPN_Tycoon

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputMultiplexer
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.input.GestureDetector
import com.badlogic.gdx.input.GestureDetector.GestureAdapter
import com.badlogic.gdx.maps.objects.PointMapObject
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.maps.tiled.TmxMapLoader
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Scaling
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import com.kotcrab.vis.ui.widget.VisWindow
import io.moviles.IPN_Tycoon.engine.AudioManager
import io.moviles.IPN_Tycoon.engine.BuildingIncomeManager
import io.moviles.IPN_Tycoon.engine.CycleTimeController
import io.moviles.IPN_Tycoon.engine.DecisionEngine
import io.moviles.IPN_Tycoon.engine.DecisionEvent
import io.moviles.IPN_Tycoon.engine.EconomyEngine
import io.moviles.IPN_Tycoon.engine.EstudiantesEngine
import io.moviles.IPN_Tycoon.engine.EventEngine
import io.moviles.IPN_Tycoon.engine.EventoEfecto
import io.moviles.IPN_Tycoon.engine.GameCycleEngine
import io.moviles.IPN_Tycoon.engine.GameEvent
import io.moviles.IPN_Tycoon.engine.HudMetricsHelper
import io.moviles.IPN_Tycoon.engine.OpcionDecision
import io.moviles.IPN_Tycoon.engine.ProgressiveMoneyCounter
import io.moviles.IPN_Tycoon.engine.VelocidadCiclo
import io.moviles.IPN_Tycoon.engine.Resultado
import io.moviles.IPN_Tycoon.engine.RivalEngine
import io.moviles.IPN_Tycoon.rival.MercadoAlumnos
import io.moviles.IPN_Tycoon.rival.RivalAccion
import io.moviles.IPN_Tycoon.rival.RivalAgent
import io.moviles.IPN_Tycoon.rival.RivalState
import io.moviles.IPN_Tycoon.map.MapCameraController
import io.moviles.IPN_Tycoon.map.OptimizedCampusRenderer
import io.moviles.IPN_Tycoon.theme.ThemeManager
import io.moviles.IPN_Tycoon.theme.ViceThemeUi
import io.moviles.IPN_Tycoon.ui.CoinCollectionAnimator
import io.moviles.IPN_Tycoon.ui.MoneyInfoWindow
import io.moviles.IPN_Tycoon.ui.ReputationInfoWindow
import io.moviles.IPN_Tycoon.ui.StudentsInfoWindow
import io.moviles.IPN_Tycoon.ui.TopHudBar
import ktx.actors.onChange
import ktx.app.clearScreen
import ktx.assets.toInternalFile
import ktx.scene2d.*

class GameScreen(game: Main) : BaseScreen(game) {

    // ── Motor de ciclos ───────────────────────────────────────────────
    private val cycleEngine       = GameCycleEngine()
    private val economyEngine     = EconomyEngine()
    private val estudiantesEngine = EstudiantesEngine()
    private val eventEngine       = EventEngine { evento -> showEventToast(evento) }
    private val decisionEngine    = DecisionEngine { evento -> mostrarDecision(evento) }
    private var decisionWindow: DecisionEventWindow? = null
    private val rivalEngine       = RivalEngine(
        RivalAgent(),
        onAccion    = { accion -> onRivalAccion(accion) },
        // El contador del motor no se reinicia entre partidas; ciclosJugados si.
        cicloActual = { GameState.ciclosJugados },
        onFinPartida = { resultado -> mostrarFinPartida(resultado) }
    )
    private var cycleTimer        = 0f

    // ── Guardado automático (cada ciclo, al pausar y al salir) ───────
    private val autoGuardado = AutoGuardado(game.saveManager) { ok ->
        if (!ok) Gdx.app.error("AUTOSAVE", "No se pudo guardar automáticamente")
    }
    private val cycleDuration     = 30f
    private val cycleTimeController = CycleTimeController(cycleDuration)

    // ── Ajustes de Optimización ──────────────────────────────────────
    private val maxZoomForLabels = 5.2f

    init {
        cycleEngine.addListener(economyEngine)
        cycleEngine.addListener(estudiantesEngine)
        cycleEngine.addListener(eventEngine)
        cycleEngine.addListener(decisionEngine)
        cycleEngine.addListener(rivalEngine)
    }

    // ── Mapa ──────────────────────────────────────────────────────────
    private val map: TiledMap? by lazy {
        try {
            TmxMapLoader().load("Mapa/Mapa_General.tmx")
        } catch (e: Exception) {
            Gdx.app.error("MAP_ERROR", "Error cargando mapa: ${e.message}")
            null
        }
    }
    private val worldBatch: SpriteBatch by lazy {
        // Buffer amplio de 4096 sprites para minimizar flushes de OpenGL en zoom out
        SpriteBatch(4096)
    }
    private val campusRenderer: OptimizedCampusRenderer? by lazy {
        map?.let { OptimizedCampusRenderer(it, puntosAPropiedad) }
    }

    // ── Cámara y controlador fluido (1:1 pan + inercia independiente de FPS) ──
    private val cameraController = MapCameraController()
    private val camera = OrthographicCamera().apply {
        setToOrtho(false, 800f, 480f)
        zoom = cameraController.zoom
        position.set(cameraController.x, cameraController.y, 0f)
    }

    // ── OPTIMIZACIÓN: Screen-space rect para culling 2D barato ────────
    // Reusable para no generar GC cada frame
    private val screenRect = Rectangle()
    private val tempBubblePos = Vector2()

    /**
     * Actualiza screenRect con los límites del mundo visibles en pantalla.
     * Mucho más rápido que frustum.boundsInFrustum para sprites 2D isométricos.
     * Se llama una vez por frame en actualizarCamara().
     */
    private fun updateScreenRect() {
        val halfW = camera.viewportWidth  * camera.zoom * 0.5f
        val halfH = camera.viewportHeight * camera.zoom * 0.5f

        val margin = when {
            camera.zoom > 6f -> 60f
            camera.zoom > 4f -> 100f
            else             -> 140f
        } * camera.zoom

        screenRect.set(
            camera.position.x - halfW - margin,
            camera.position.y - halfH - margin,
            (halfW + margin) * 2f,
            (halfH + margin) * 2f
        )
    }

    /** Culling 2D: más rápido que frustum 3D para sprites isométricos */
    private fun isVisible(worldX: Float, worldY: Float, w: Float, h: Float): Boolean {
        return screenRect.overlaps(
            // Reutilizar un Rectangle temporal para evitar allocations
            tempRect.also { it.set(worldX - w * 0.5f, worldY - h * 0.5f, w, h) }
        )
    }
    private val tempRect = Rectangle()

    // ── Caché de texturas de edificios ────────────────────────────────
    private val buildingTextureCache = mutableMapOf<String, Texture?>()

    // OPTIMIZACIÓN: Pre-resolvemos la textura en BuildingRenderInfo para
    // no llamar a getBuildingTexture() cada frame (evita hashmap lookup + lambda)
    private fun getBuildingTexture(propiedad: Propiedad): Texture? {
        val prefix = propiedad.texturePrefix ?: return null
        val key    = "${prefix}lvl${propiedad.nivel}"
        // getOrPut con valor ya computado evita la lambda en cache hit
        val cached = buildingTextureCache[key]
        if (cached != null) return cached
        val file = "Mapa/Edificios/$key.png".toInternalFile()
        val tex = if (file.exists()) {
            // Mipmaps habilitados para nitidez y alto rendimiento de caché GPU al hacer zoom out
            Texture(file, true).apply {
                setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
            }
        } else null
        if (tex == null) Gdx.app.error("TEXTURE", "No encontrado: $key.png")
        buildingTextureCache[key] = tex
        return tex
    }

    private val worldFont: BitmapFont by lazy {
        val skinFont = Scene2DSkin.defaultSkin.getFont("default-font")
        skinFont.data.setScale(1.0f)
        val fontData = com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData(
            skinFont.data.fontFile,
            skinFont.data.flipped
        )
        BitmapFont(fontData, skinFont.regions, false).apply {
            data.setScale(4.5f)
        }
    }

    private val labelBgTexture: Texture by lazy {
        val pixmap = Pixmap(1, 1, Pixmap.Format.RGBA8888)
        pixmap.setColor(Color(0f, 0f, 0f, 0.6f))
        pixmap.fill()
        val tex = Texture(pixmap)
        pixmap.dispose()
        tex.apply { setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear) }
    }

    // ── Diálogo ───────────────────────────────────────────────────────
    private var dialogoActor: DialogoActor? = null
    private var currentInfoWindow: BuildingInfoWindow? = null
    private val backgroundTexture: Texture by lazy {
        Texture("background.png".toInternalFile()).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }
    }
    private var backgroundImage: Image? = null

    // ── Icono Menú ────────────────────────────────────────────────────
    private val menuIconTexture: Texture by lazy {
        Texture("menuicon.png".toInternalFile()).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }
    }

    // ── HUD ───────────────────────────────────────────────────────────
    private var topHudBar:          TopHudBar? = null
    private var activeHudWindow:    VisWindow? = null
    private val moneyCounter        = ProgressiveMoneyCounter(GameState.dinero)
    private var toastLine1:         Label? = null
    private var toastLine2:         Label? = null
    private var toastTable:         Table? = null
    private var eventTituloLabel:   Label? = null
    private var eventEfectoLabel:   Label? = null
    private var eventTable:         Table? = null
    private var rivalShareLabel:  Label? = null
    private var lastCuota:        Int = -1
    private var cachedCuota:      Int = 50
    private var lastRivalActivo:  Boolean? = null
    private var rivalToastLabel:  Label? = null
    private var rivalToastTable:  Table? = null
    private val rivalTexCache     = HashMap<String, Pair<Int, Texture?>>()

    // ── Estado ────────────────────────────────────────────────────────
    var modoCarga: Boolean = false
    private var tutorialHighlightPos: Vector3? = null
    private var tutorialTimer = 0f
    private val highlightTexture: Texture by lazy {
        val pixmap = Pixmap(64, 64, Pixmap.Format.RGBA8888)
        pixmap.setColor(Color(1f, 1f, 1f, 1f))
        pixmap.fillCircle(32, 32, 30)
        Texture(pixmap).apply { setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear) }
    }

    // ── Burbujas interactivas de ingresos (Tycoon) ────────────────────
    private var bubbleAnimTimer = 0f
    private val bubbleTexture: Texture by lazy {
        try {
            val file = "bubble_coin.png".toInternalFile()
            if (file.exists()) {
                Texture(file).apply {
                    setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                }
            } else {
                crearTexturaBurbujaFallback()
            }
        } catch (_: Exception) {
            crearTexturaBurbujaFallback()
        }
    }

    private fun crearTexturaBurbujaFallback(): Texture {
        val pixmap = Pixmap(128, 128, Pixmap.Format.RGBA8888)
        pixmap.setColor(Color(0.85f, 0.7f, 0.1f, 1f))
        pixmap.fillCircle(64, 64, 60)
        pixmap.setColor(Color(1f, 0.85f, 0f, 1f))
        pixmap.fillCircle(64, 64, 52)
        val tex = Texture(pixmap)
        pixmap.dispose()
        return tex.apply { setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear) }
    }

    private val coinAnimator: CoinCollectionAnimator by lazy {
        CoinCollectionAnimator(bubbleTexture)
    }
    private val bubbleLabelLayout = GlyphLayout()

    // ── OPTIMIZACIÓN: Datos de renderizado pre-calculados ─────────────
    /**
     * Combina edificio + etiqueta en un solo objeto para:
     * 1. Iterar la lista UNA sola vez (antes eran 3 pasadas separadas)
     * 2. Evitar búsquedas repetidas por propiedad
     * 3. Almacenar la textura resuelta para no hacer hashmap lookup cada frame
     */
    private data class RenderEntry(
        val propiedad:   Propiedad,
        // Coordenadas del Edificio (Building)
        val bWorldX:     Float,
        val bWorldY:     Float,
        val bDrawX:      Float,   // bWorldX - renderW/2
        // Coordenadas de la Etiqueta (Label)
        val lWorldX:     Float,
        val lWorldY:     Float,
        val nameLayout:  GlyphLayout?,
        val nameBgW:     Float,
        val nameBgH:     Float,
        // Posición del texto centrado
        val nameTextX:   Float,
        val nameTextY:   Float,
        // Textura resuelta (se invalida al subir de nivel)
        var cachedTex:   Texture?
    )
    private val renderEntries = mutableListOf<RenderEntry>()

    // OPTIMIZACIÓN: Acumuladores pre-calculados para HUD — solo se recalculan
    // cuando cambia el estado de una propiedad, no en cada frame
    private var cachedTotalAlumnos:   Int = 0
    private var cachedTotalMaxLevel:  Int = 0
    private var cachedCurrentLevel:   Int = 0
    private var hudDirty = true   // Marca que hay que recalcular los acumuladores

    // ── Mapa auxiliar punto → propiedad ───────────────────────────────
    private val puntosAPropiedad = mapOf(
        "escom"          to "escom_hitbox",
        "escom_hitbox"   to "escom_hitbox",
        "ESCOM"          to "escom_hitbox",
        "Computacion"    to "escom_hitbox",
        "computacion"    to "escom_hitbox",
        "Direccion"      to "Direccion",
        "direccion"      to "Direccion",
        "Mac_and_cheese" to "Mac_and_cheese",
        "cafeteria"      to "cafeteria",
        "Cafeteria"      to "cafeteria",
        "auditorio"      to "auditorio",
        "Auditorio"      to "auditorio",
        "Arquitectura"   to "Arquitectura",
        "arquitectura"   to "Arquitectura",
        "Biologicas"     to "Biologicas",
        "biologicas"     to "Biologicas",
        "Bioquimica"     to "Bioquimica",
        "bioquimica"     to "Bioquimica",
        "Matematicas"    to "Matematicas",
        "matematicas"    to "Matematicas",
        "Edificio1"      to "Edificio1",
        "edificio1"      to "Edificio1",
        "Edificio2"      to "Edificio2",
        "edificio2"      to "Edificio2",
        "Museo"          to "Museo",
        "museo"          to "Museo",
        "Turismo"        to "Turismo",
        "turismo"        to "Turismo",
        "Palapas"        to "palapas",
        "palapas"        to "palapas"
    )

    // ─────────────────────────────────────────────────────────────────
    override fun show() {
        super.show()
        io.moviles.IPN_Tycoon.engine.AudioManager.iniciarMusicaAmbiental()
        val skin   = Scene2DSkin.defaultSkin
        val fuente = skin.getFont("default-font")

        buildingTextureCache.clear()

        if (dialogoActor == null) {
            dialogoActor = DialogoActor(fuente) { path ->
                TextureRegion(Texture(path.toInternalFile()))
            }
        }

        if (backgroundImage == null) {
            backgroundImage = Image(backgroundTexture).apply {
                setScaling(Scaling.fill)
                setAlign(Align.center)
            }
            backgroundImage?.setFillParent(true)
        }
        backgroundImage?.drawable = com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable(
            if (ThemeManager.isViceCity) ViceThemeUi.getViceGradientTexture() else backgroundTexture
        )

        stage.clear()

        stage.addListener(object : InputListener() {
            override fun keyDown(event: InputEvent?, keycode: Int): Boolean {
                if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
                    if (!modoCarga && dialogoActor?.isVisible == true) {
                        if (!(dialogoActor?.retroceder() ?: false)) game.setScreen<SeleccionPartida>()
                        return true
                    } else if (modoCarga) {
                        game.setScreen<SeleccionPartida>()
                        return true
                    }
                }
                return false
            }
        })

        if (!modoCarga) {
            backgroundImage?.let { stage.addActor(it) }
            dialogoActor?.let { actor ->
                stage.addActor(actor)
                actor.width  = stage.width
                actor.height = stage.height

                actor.alTerminarNombre = { nombre ->
                    GameState.nombreJugador = nombre
                    actor.variables["nombre"] = nombre
                    ThemeManager.aplicarSegunNombreJugador(nombre)
                    actor.aplicarTemaActual()
                    if (ThemeManager.isViceCity) {
                        backgroundImage?.drawable = com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable(
                            ViceThemeUi.getViceGradientTexture()
                        )
                    }
                }
                actor.alTerminarEscuela = { escuela ->
                    GameState.nombreEscuela = escuela
                    actor.variables["escuela"] = escuela
                }

                actor.mostrarConversacion(listOf(
                    Dialogo("?????",         "¡Hola! Soy el Ing. Lázaro Cárdenas.",                                       "sprite_saludando.png"),
                    Dialogo("Ing. Cárdenas", "Bienvenido a EDU-TYCOON. Aquí podrás crear tu propia institución educativa.", "sprite_apenado.png"),
                    Dialogo("Ing. Cárdenas", "¿Y por qué no? Llegar a construir un ¡¡IMPERIO EDUCATIVO!!",                 "sprite_explicando.png"),
                    Dialogo("Ing. Cárdenas", "Pero antes que nada, empecemos por lo básico....",                           "sprite_serio.png"),
                    Dialogo("Ing. Cárdenas", "¿Cuál es tu nombre?",                                                        "sprite_hablando.png", TipoDialogo.INPUT),
                    Dialogo("Ing. Cárdenas", "¡Un gusto conocerte {nombre}! Prepárate para el resto.",                     "sprite_saludando.png"),
                    Dialogo("Ing. Cárdenas", "Tener un buen nombre para tu institución lo es todo.",                       "sprite_serio.png"),
                    Dialogo("Ing. Cárdenas", "Así que dime, ¿qué nombre llevará?",                                         "sprite_hablando.png", TipoDialogo.INPUT),
                    Dialogo("Ing. Cárdenas", "¿{escuela}? Suena genial",                                                   "sprite_explicando.png")
                ))
            }

            stage.addListener(object : ClickListener() {
                override fun clicked(event: InputEvent?, x: Float, y: Float) {
                    if (event?.isHandled == true) return
                    dialogoActor?.let { actor ->
                        if (actor.isVisible) {
                            actor.avanzar()
                        } else if (!modoCarga) {
                            modoCarga = true
                            backgroundImage?.remove()
                            stage.root.clearListeners()
                            reAgregarListenerBack()
                            configurarControlesMapa()
                            mostrarTutorial()
                        }
                    }
                }
            })
            Gdx.input.inputProcessor = stage
        } else {
            configurarControlesMapa()
        }

        Gdx.input.setCatchKey(Input.Keys.BACK, true)
    }

    private fun reAgregarListenerBack() {
        stage.addListener(object : InputListener() {
            override fun keyDown(event: InputEvent?, keycode: Int): Boolean {
                if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
                    game.setScreen<SeleccionPartida>()
                    return true
                }
                return false
            }
        })
    }

    // ── Controles ────────────────────────────────────────────────────
    private fun configurarControlesMapa() {
        lastCuota      = -1
        lastRivalActivo = null
        cycleTimer     = 0f
        cycleTimeController.reiniciar()
        hudDirty       = true
        moneyCounter.reset(GameState.dinero)
        coinAnimator.clear()

        // stage.clear() ya quitó las ventanas activas
        decisionWindow  = null
        activeHudWindow = null
        decisionEngine.reset()

        val multiplexer = InputMultiplexer()
        multiplexer.addProcessor(stage)

        val gestureDetector = GestureDetector(object : GestureAdapter() {

            override fun tap(x: Float, y: Float, count: Int, button: Int): Boolean {
                // Con una decisión abierta no se pueden abrir edificios
                if (decisionWindow != null) return true
                val m = map ?: return false
                val worldTouch = Vector3(x, y, 0f)
                camera.unproject(worldTouch)

                val tileWidth  = 64f
                val tileHeight = 32f
                val tiledX = (worldTouch.x / (tileWidth  / 2f) - worldTouch.y / (tileHeight / 2f)) / 2f * tileHeight
                val tiledY = (worldTouch.y / (tileHeight / 2f) + worldTouch.x / (tileWidth  / 2f)) / 2f * tileHeight

                // Al tocar el mapa, cerramos cualquier ficha o ventana del HUD que esté abierta.
                // Si tocamos una estructura, se abrirá la nueva abajo.
                cerrarVentanasAbiertas()

                // 1. PRIORIDAD: Comprobar si se tocó alguna burbuja de ingresos interactiva
                for (entry in renderEntries) {
                    if (entry.propiedad.comprada && BuildingIncomeManager.tieneIngresoListo(entry.propiedad.id)) {
                        val bubblePos = calcularPosicionBurbuja(entry, tempBubblePos)
                        val touchRadius = 280f * camera.zoom.coerceAtMost(3.8f)
                        val dist = Vector2.dst(worldTouch.x, worldTouch.y, bubblePos.x, bubblePos.y)
                        if (dist <= touchRadius) {
                            val recolectado = BuildingIncomeManager.recolectar(entry.propiedad.id)
                            if (recolectado > 0L) {
                                AudioManager.reproducirSonidoDinero()
                                moneyCounter.reservarMontoEnVuelo(recolectado)
                                coinAnimator.triggerCollection(bubblePos.x, bubblePos.y, recolectado)
                                hudDirty = true
                                Gdx.app.log("TYCOON", "Recaudados \$${recolectado} en ${entry.propiedad.nombre}")
                                return true
                            }
                        }
                    }
                }

                try {
                    val logicaLayer = m.layers["Logica_Clics"] ?: return false
                    logicaLayer.objects.filterIsInstance<RectangleMapObject>().forEach { obj ->
                        if (obj.rectangle.contains(tiledX, tiledY)) {
                            val rawName   = obj.name ?: ""
                            val propId    = puntosAPropiedad[rawName] ?: rawName
                            val propiedad = PropiedadRepository.getPropiedad(propId) ?: return false

                            currentInfoWindow = BuildingInfoWindow(propiedad) {
                                // Invalidar HUD y refrescar la textura cacheada del entry
                                hudDirty = true
                                invalidateRenderEntry(propId)
                                Gdx.app.log("GAME", "${propiedad.nombre} → nivel ${propiedad.nivel}")
                            }
                            currentInfoWindow?.show(stage)
                            return true
                        }
                    }
                } catch (_: Exception) {}
                return false
            }

            override fun touchDown(x: Float, y: Float, pointer: Int, button: Int): Boolean {
                cameraController.onTouchDown()
                return false
            }

            override fun pan(x: Float, y: Float, deltaX: Float, deltaY: Float): Boolean {
                cameraController.onPan(deltaX, deltaY, Gdx.graphics.width, Gdx.graphics.height)
                return true
            }

            override fun fling(velocityX: Float, velocityY: Float, button: Int): Boolean {
                cameraController.onFling(velocityX, velocityY, Gdx.graphics.width, Gdx.graphics.height)
                return true
            }

            override fun zoom(initialDistance: Float, distance: Float): Boolean {
                cameraController.onZoom(initialDistance, distance)
                return true
            }

            override fun pinchStop() {
                cameraController.onPinchStop()
            }
        })

        multiplexer.addProcessor(gestureDetector)
        Gdx.input.inputProcessor = multiplexer

        prepararRenderEntries()
        cameraController.viewportWidth = camera.viewportWidth
        cameraController.viewportHeight = camera.viewportHeight
        cameraController.snapTo(
            MapCameraController.DEFAULT_CENTER_X,
            MapCameraController.DEFAULT_CENTER_Y,
            MapCameraController.DEFAULT_ZOOM
        )
        setupHUD()
    }

    /**
     * Invalida la textura cacheada de un entry específico cuando sube de nivel.
     * Así no tenemos que regenerar toda la lista.
     */
    private fun invalidateRenderEntry(propId: String) {
        renderEntries.find { it.propiedad.id == propId }?.let { entry ->
            entry.cachedTex = getBuildingTexture(entry.propiedad)
        }
    }

    /**
     * Calcula la posición en el mundo de la burbuja interactiva de recaudación
     * encima del edificio (sin asignar memoria por frame).
     */
    private fun calcularPosicionBurbuja(entry: RenderEntry, out: Vector2): Vector2 {
        val bubbleY = entry.bWorldY + entry.propiedad.renderH * 0.88f
        return out.set(entry.bWorldX, bubbleY)
    }

    /**
     * OPTIMIZACIÓN PRINCIPAL: Combina la preparación de edificios y etiquetas
     * en una sola pasada. Pre-calcula todo lo necesario para el render loop.
     * Solo se llama al cargar el mapa, no cada frame.
     */
    private fun prepararRenderEntries() {
        renderEntries.clear()

        val edificiosLayer = map?.layers?.get("Puntos_origen") ?: return
        val nombresLayer   = map?.layers?.get("Puntos_Nombres")

        // Construir mapa de posiciones de etiquetas indexado por nombre
        val nombresPorId = mutableMapOf<String, Pair<Float, Float>>()
        nombresLayer?.objects?.filterIsInstance<PointMapObject>()?.forEach { obj ->
            val rawName = obj.name ?: ""
            val propId  = puntosAPropiedad[rawName] ?: rawName
            val wx = obj.point.x + obj.point.y
            val wy = (obj.point.y - obj.point.x) * 0.5f
            nombresPorId[propId] = Pair(wx, wy)
        }

        // Una sola pasada para edificios — también une info de etiqueta si existe
        edificiosLayer.objects.filterIsInstance<PointMapObject>().forEach { obj ->
            val rawName   = obj.name ?: ""
            val propId    = puntosAPropiedad[rawName] ?: rawName
            val propiedad = PropiedadRepository.getPropiedad(propId) ?: return@forEach

            val buildingWorldX = obj.point.x + obj.point.y
            val buildingWorldY = (obj.point.y - obj.point.x) * 0.5f

            // Datos de la etiqueta flotante (si hay punto de nombre asociado)
            val (labelWorldX, labelWorldY) = nombresPorId[propId] ?: Pair(buildingWorldX, buildingWorldY)
            val texto   = "Edificio de ${propiedad.nombre}"
            val layout  = GlyphLayout(worldFont, texto)
            val padX    = 40f; val padY = 20f
            val bgW     = layout.width  + padX * 2f
            val bgH     = layout.height + padY * 2f

            renderEntries.add(RenderEntry(
                propiedad  = propiedad,
                bWorldX    = buildingWorldX,
                bWorldY    = buildingWorldY,
                bDrawX     = buildingWorldX - (propiedad.renderW / 2f),
                lWorldX    = labelWorldX,
                lWorldY    = labelWorldY,
                nameLayout = layout,
                nameBgW    = bgW,
                nameBgH    = bgH,
                nameTextX  = labelWorldX - (layout.width  / 2f),
                nameTextY  = labelWorldY + (layout.height / 2f),
                cachedTex  = getBuildingTexture(propiedad)
            ))
        }

        // Ordenar de arriba hacia abajo para solapamiento isométrico correcto de edificios ampliados
        renderEntries.sortByDescending { it.bWorldY }

        // Precalcular acumuladores para el HUD
        recalcularHUDCache()
    }

    /** Recalcula los totales para el HUD. Se llama solo cuando cambia el estado. */
    private fun recalcularHUDCache() {
        val props = PropiedadRepository.propiedades.values
        cachedTotalAlumnos  = MercadoAlumnos.alumnosJugador()
        cachedCuota         = Math.round(MercadoAlumnos.cuotaJugador() * 100).toInt()
        cachedTotalMaxLevel = props.sumOf { it.mejoraMax }
        cachedCurrentLevel  = props.filter { it.comprada }.sumOf { it.nivel }
        hudDirty = false
    }

    // ── HUD ───────────────────────────────────────────────────────────
    private fun cerrarVentanasAbiertas() {
        currentInfoWindow?.remove()
        currentInfoWindow = null
        activeHudWindow?.remove()
        activeHudWindow = null
    }

    private fun calcularProgresoEdificios(): Int {
        if (hudDirty) recalcularHUDCache()
        return if (cachedTotalMaxLevel > 0) {
            ((cachedCurrentLevel.toFloat() / cachedTotalMaxLevel) * 100).toInt().coerceIn(0, 100)
        } else 0
    }

    private fun abrirVentanaHUD(ventana: VisWindow) {
        if (decisionWindow != null) return
        cerrarVentanasAbiertas()
        io.moviles.IPN_Tycoon.theme.ViceThemeUi.estilizarVentana(ventana)
        activeHudWindow = ventana
        stage.addActor(ventana)
        ventana.centerWindow()
    }

    private fun setupHUD() {
        val skin    = Scene2DSkin.defaultSkin
        val font    = skin.getFont("default-font")
        val isVice  = ThemeManager.isViceCity
        val p       = ThemeManager.palette
        val toastBg = skin.newDrawable(
            "white",
            if (isVice) ViceThemeUi.colorOf(p.deepViolet, 0.88f) else Color(0f, 0f, 0f, 0.72f)
        )

        toastLine1 = Label("", Label.LabelStyle(font, if (isVice) ViceThemeUi.colorOf(p.warmYellow) else Color.GREEN))
        toastLine2 = Label("", Label.LabelStyle(font, if (isVice) ViceThemeUi.colorOf(p.viceBlue) else Color.CYAN))

        val sw = stage.width
        val sh = stage.height

        toastTable = Table().apply {
            background = toastBg
            pad(8f, 16f, 8f, 16f)
            defaults().left().padBottom(2f)
            add(toastLine1).row()
            add(toastLine2)
            pack()
            color.a = 0f
            setPosition((sw - width) / 2f, sh * 0.08f)
        }
        stage.addActor(toastTable)

        eventTituloLabel = Label("", Label.LabelStyle(font, Color.WHITE))
        eventEfectoLabel = Label("", Label.LabelStyle(font, Color.WHITE))
        val eventBg = skin.newDrawable(
            "white",
            if (isVice) ViceThemeUi.colorOf(p.oceanBlack, 0.90f) else Color(0.1f, 0.05f, 0.2f, 0.85f)
        )
        eventTable = Table().apply {
            background = eventBg
            pad(10f, 18f, 10f, 18f)
            defaults().left().padBottom(3f)
            add(eventTituloLabel).row()
            add(eventEfectoLabel)
            pack()
            color.a = 0f
            setPosition((sw - width) / 2f, sh * 0.22f)
        }
        stage.addActor(eventTable)

        rivalToastLabel = Label("", Label.LabelStyle(font, Color.SALMON))
        rivalToastTable = Table().apply {
            background = skin.newDrawable("white", Color(0.25f, 0.05f, 0.05f, 0.85f))
            pad(8f, 16f, 8f, 16f)
            add(rivalToastLabel)
            pack()
            color.a = 0f
            setPosition((sw - width) / 2f, sh * 0.30f)
        }
        stage.addActor(rivalToastTable)

        topHudBar?.dispose()
        val hudBar = TopHudBar(
            skin = skin,
            onMoneyClicked = { abrirVentanaHUD(MoneyInfoWindow()) },
            onStudentsClicked = { abrirVentanaHUD(StudentsInfoWindow()) },
            onReputationClicked = {
                val progreso = calcularProgresoEdificios()
                val rep = GameState.reputacionTotal(progreso)
                abrirVentanaHUD(ReputationInfoWindow(progreso, rep))
            },
            onToggleSpeed = { cycleTimeController.alternarVelocidad() }
        )
        topHudBar = hudBar
        ViceThemeUi.aplicarAHudYMonedas(hudBar, coinAnimator, bubbleTexture)

        val hudTable = Table().apply {
            setFillParent(true)
            top()
            add(hudBar).left().pad(8f)
            rivalShareLabel = Label("", Label.LabelStyle(font, Color.SALMON)).apply { setFontScale(1.1f) }
            add(rivalShareLabel).left().expandX().padLeft(10f)

            add(scene2d.image(menuIconTexture) {
                setScaling(Scaling.fit)
                setAlign(Align.center)
                if (isVice) color = ViceThemeUi.colorOf(p.coralPink)
                addListener(object : ClickListener() {
                    override fun clicked(event: InputEvent?, x: Float, y: Float) {
                        cerrarVentanasAbiertas()
                        PauseMenuWindow(game) {
                            // Antes de modoCarga = false: hide() ya no guardaría.
                            autoGuardado.guardarAhora()
                            modoCarga = false
                            game.setScreen<SeleccionPartida>()
                        }.show(stage)
                    }
                })
            }).right().pad(8f).size(66f)
        }
        stage.addActor(hudTable)

        // Capa de monedas voladoras encima del HUD
        coinAnimator.attachToStage(stage)
        moneyCounter.reset(GameState.dinero)
        hudBar.setDisplayedMoney(GameState.dinero)
    }

    // ── Render ────────────────────────────────────────────────────────
    override fun render(delta: Float) {
        if (modoCarga) {
            // Color base acorde al tema activo (elimina por completo cualquier franja o fondo negro)
            if (ThemeManager.isViceCity) {
                clearScreen(0.23f, 0.08f, 0.42f, 1f)
            } else {
                clearScreen(0.37f, 0.63f, 0.19f, 1f)
            }
            actualizarCamara(delta) // También llama updateScreenRect()
            renderizarMundo(delta)
            actualizarCicloDeJuego(delta)
            coinAnimator.update(
                delta = delta,
                camera = camera,
                stage = stage,
                getMoneyTarget = { out ->
                    topHudBar?.getMoneyTargetStagePosition(out) ?: out.set(70f, stage.height - 28f)
                },
                onCoinLanded = { partialAmount ->
                    moneyCounter.registrarImpactoMoneda(partialAmount)
                    topHudBar?.triggerMoneyBounce()
                }
            )
            actualizarIndicadoresHUD(delta)
        } else {
            clearScreen(0f, 0f, 0f, 1f)
        }

        stage.act(delta)
        stage.draw()
    }

    private fun actualizarCamara(delta: Float) {
        cameraController.update(delta)
        camera.position.set(cameraController.x, cameraController.y, 0f)
        camera.zoom = cameraController.zoom
        camera.update()
        worldBatch.projectionMatrix = camera.combined
        // OPTIMIZACIÓN: Actualizar el rect de culling 2D una vez por frame
        updateScreenRect()
    }

    private fun renderizarMundo(delta: Float) {
        val campus = campusRenderer ?: return
        val zoom = camera.zoom

        worldBatch.begin()
        try {
            worldBatch.color = Color.WHITE

            // 1. Terreno verde ampliado estilo Sims 3 (1 draw call), lotes y calles con culling espacial
            campus.renderGroundAndRoads(worldBatch, screenRect)

            // 2. Arboledas y vegetación estilo Sims 3 (1 atlas con culling por chunks)
            campus.renderScenery(worldBatch, screenRect)

            val drawLabels = zoom <= maxZoomForLabels

            // ====================== EDIFICIOS COMPRADOS ======================
            for (entry in renderEntries) {
                val p = entry.propiedad
                val rivalNivel = if (p.comprada) 0 else RivalState.nivel(p.id)
                if (!p.comprada && rivalNivel == 0) continue

                val tex = (if (rivalNivel > 0) rivalTexture(p, rivalNivel) else entry.cachedTex) ?: continue

                // Culling 2D usando coordenadas del EDIFICIO
                if (!isVisible(entry.bWorldX, entry.bWorldY, p.renderW, p.renderH)) continue

                // Sombra de contacto suave debajo del edificio
                campus.renderBuildingShadow(worldBatch, entry.bWorldX, entry.bWorldY, p.renderW, p.renderH)

                if (rivalNivel > 0) worldBatch.setColor(1f, 0.55f, 0.55f, 1f)
                worldBatch.draw(tex, entry.bDrawX, entry.bWorldY, p.renderW, p.renderH)
                if (rivalNivel > 0) worldBatch.color = Color.WHITE
            }

            // ====================== ETIQUETAS (solo si cerca) ======================
            if (drawLabels) {
                // PASO B: Fondos de etiquetas (no comprados)
                worldBatch.color = Color.WHITE
                for (entry in renderEntries) {
                    if (entry.propiedad.comprada || RivalState.posee(entry.propiedad.id)) continue
                    // Culling 2D usando coordenadas de la ETIQUETA
                    if (!isVisible(entry.lWorldX, entry.lWorldY, entry.nameBgW * 0.9f, entry.nameBgH * 0.9f)) continue
                    worldBatch.draw(
                        labelBgTexture,
                        entry.lWorldX - (entry.nameBgW / 2f),
                        entry.lWorldY - (entry.nameBgH / 2f),
                        entry.nameBgW,
                        entry.nameBgH
                    )
                }

                // PASO C: Textos (la fuente mantiene el color internamente)
                worldFont.color = if (ThemeManager.isViceCity) ViceThemeUi.colorOf(ThemeManager.palette.warmYellow) else Color.GOLD
                for (entry in renderEntries) {
                    if (entry.propiedad.comprada || RivalState.posee(entry.propiedad.id)) continue
                    val layout = entry.nameLayout ?: continue
                    // Culling 2D usando coordenadas de la ETIQUETA
                    if (!isVisible(entry.lWorldX, entry.lWorldY, entry.nameBgW, entry.nameBgH)) continue
                    worldFont.draw(worldBatch, layout, entry.nameTextX, entry.nameTextY)
                }
            }

            // Tutorial highlight
            tutorialHighlightPos?.let { pos ->
                tutorialTimer += delta
                val pulse = 1f + 0.3f * MathUtils.sin(tutorialTimer * 10f)
                val size  = 380f * pulse
                worldBatch.color = Color(1f, 0.9f, 0f, 0.45f)
                worldBatch.draw(highlightTexture, pos.x - size / 2f, pos.y - size / 4f, size, size / 2f)
                worldBatch.color = Color.WHITE
            }

            // ====================== BURBUJAS DE RECAUDACIÓN TYCOON ======================
            bubbleAnimTimer += delta
            val bobOffset = MathUtils.sin(bubbleAnimTimer * 4.5f) * 20f
            val bubblePulse = 1f + 0.08f * MathUtils.sin(bubbleAnimTimer * 5.5f)
            val activeBubbleTex = if (ThemeManager.isViceCity) ViceThemeUi.getBuckMeTexture() else bubbleTexture

            for (entry in renderEntries) {
                if (!entry.propiedad.comprada) continue
                if (!BuildingIncomeManager.tieneIngresoListo(entry.propiedad.id)) continue

                val bubblePos = calcularPosicionBurbuja(entry, tempBubblePos)
                val baseSize = 380f * bubblePulse
                val drawBX = bubblePos.x - baseSize / 2f
                val drawBY = bubblePos.y + bobOffset - baseSize / 2f

                // Dibujar burbuja circular interactiva (BuckMe en Vice City, dorada en tema normal)
                worldBatch.color = Color.WHITE
                worldBatch.draw(activeBubbleTex, drawBX, drawBY, baseSize, baseSize)

                // Etiqueta flotante con el importe listo para recaudar
                val monto = BuildingIncomeManager.obtenerGananciasListas(entry.propiedad.id)
                val labelTexto = "+$${formatMoney(monto)}"
                bubbleLabelLayout.setText(worldFont, labelTexto)

                val labelX = bubblePos.x - bubbleLabelLayout.width / 2f
                val labelY = drawBY - 12f
                worldFont.color = if (ThemeManager.isViceCity) ViceThemeUi.colorOf(ThemeManager.palette.viceBlue) else Color.GREEN
                worldFont.draw(worldBatch, bubbleLabelLayout, labelX, labelY)
            }

            // ====================== EFECTOS DE PONCHADO Y LEYENDA (+$X) ======================
            coinAnimator.renderWorldEffects(worldBatch, worldFont)

        } catch (e: Exception) {
            Gdx.app.error("RENDER", "Error en renderizado de mundo: ${e.message}")
        }
        worldBatch.color = Color.WHITE
        worldBatch.end()
    }

    /**
     * true con una ventana que detiene el juego abierta: una decisión sin responder,
     * el menú de pausa (y lo que se abre desde él) o el fin de partida.
     */
    private fun juegoBloqueado(): Boolean {
        if (decisionWindow != null) return true
        for (actor in stage.actors) {
            if (actor is PauseMenuWindow || actor is FinPartidaWindow) return true
        }
        return false
    }

    private fun actualizarCicloDeJuego(delta: Float) {
        // Juego en pausa con una ventana bloqueante abierta o con el reloj en PAUSA
        val bloqueado = juegoBloqueado()
        val ciclosCompletados = cycleTimeController.avanzar(delta, bloqueado = bloqueado)
        cycleTimer = cycleTimeController.tiempoTranscurrido
        repeat(ciclosCompletados) {
            if (decisionWindow != null) return@repeat
            cycleEngine.advanceCycle()
            hudDirty = true   // El ciclo avanza semestre y eventos → invalidar caché HUD
            autoGuardado.alTerminarCiclo()
        }

        // Actualizar ciclos independientes por edificio respetando la velocidad seleccionada (1x / 2x / PAUSA)
        if (!bloqueado && !cycleTimeController.estaPausado) {
            val completados = BuildingIncomeManager.actualizar(delta * cycleTimeController.velocidadActual.multiplicador)
            if (completados.isNotEmpty()) {
                hudDirty = true
            }
        }
    }

    /**
     * OPTIMIZACIÓN: Ya no hace sumOf en cada frame.
     * Solo recalcula si hudDirty = true (al comprar/mejorar/fin de ciclo).
     */
    private fun actualizarIndicadoresHUD(delta: Float) {
        // El rival se puede encender o apagar desde el menú con la partida abierta.
        val rivalActivo = Configuracion.rivalActivo
        if (rivalActivo != lastRivalActivo) {
            lastRivalActivo = rivalActivo
            lastCuota = -1
            hudDirty  = true
            if (!rivalActivo) rivalShareLabel?.setText("")
        }

        if (hudDirty) recalcularHUDCache()
        val hud = topHudBar ?: return

        val saldoVisual = moneyCounter.actualizar(GameState.dinero, delta)
        hud.setDisplayedMoney(saldoVisual)
        hud.setStudents(cachedTotalAlumnos)

        if (rivalActivo && cachedCuota != lastCuota) {
            lastCuota = cachedCuota
            rivalShareLabel?.setText("Tú $lastCuota% | Rival ${100 - lastCuota}%")
        }

        val progresoEdificios = calcularProgresoEdificios()
        val reputation = GameState.reputacionTotal(progresoEdificios)
        hud.setReputation(reputation)

        // Actualizar barra y etiqueta del ciclo escolar en tiempo real
        hud.setCycleInfo(
            numCiclo = GameState.ciclosJugados + 1,
            segundosRestantes = cycleTimeController.segundosRestantes(),
            progreso = cycleTimeController.progreso(),
            velocidad = cycleTimeController.velocidadActual
        )
    }

    // ── Ciclo de vida: guardar al pausar la app o salir de la partida ─
    /** La app pasa a segundo plano (botón Home, llamada, cambiar de app). */
    override fun pause() {
        super.pause()
        if (modoCarga) autoGuardado.guardarAhora()
    }

    /** Se sale de la partida (menú principal o botón Atrás). */
    override fun hide() {
        super.hide()
        if (modoCarga) autoGuardado.guardarAhora()
    }

    // ── Resize / Dispose ──────────────────────────────────────────────
    override fun resize(width: Int, height: Int) {
        super.resize(width, height)
        dialogoActor?.setSize(stage.width, stage.height)
        camera.viewportWidth  = width.toFloat()
        camera.viewportHeight = height.toFloat()
        cameraController.viewportWidth = camera.viewportWidth
        cameraController.viewportHeight = camera.viewportHeight
        cameraController.clampToBounds()
        camera.position.set(cameraController.x, cameraController.y, 0f)
        camera.update()
    }

    override fun dispose() {
        super.dispose()
        backgroundTexture.dispose()
        menuIconTexture.dispose()
        highlightTexture.dispose()
        bubbleTexture.dispose()
        coinAnimator.dispose()
        topHudBar?.dispose()
        worldFont.dispose()
        labelBgTexture.dispose()
        buildingTextureCache.values.forEach { it?.dispose() }
        buildingTextureCache.clear()
        campusRenderer?.dispose()
        worldBatch.dispose()
        map?.dispose()
    }

    // ── Tutorial ──────────────────────────────────────────────────────
    private fun getBuildingPos(id: String): Vector3? {
        return renderEntries.find { it.propiedad.id == id }
            ?.let { Vector3(it.bWorldX, it.bWorldY, 0f) }
    }

    private fun mostrarTutorial() {
        val posEscom     = getBuildingPos("escom_hitbox")
        val posDireccion = getBuildingPos("Direccion")

        dialogoActor?.let { actor ->
            actor.isVisible = true
            actor.mostrarConversacion(listOf(
                Dialogo("Ing. Cárdenas", "¡Bienvenido, Director! Vamos a darte un recorrido rápido por las herramientas de gestión.", "sprite_saludando.png") {
                    cameraController.focusOn(
                        MapCameraController.DEFAULT_CENTER_X,
                        MapCameraController.DEFAULT_CENTER_Y,
                        5.2f
                    )
                    tutorialHighlightPos = null
                },
                Dialogo("Ing. Cárdenas", "Mira arriba a la izquierda. Ese es tu Presupuesto. Úsalo sabiamente para expandir el campus.", "sprite_explicando.png"),
                Dialogo("Ing. Cárdenas", "A su lado verás el número de Alumnos. Entre más y mejores edificios tengas, más estudiantes atraerás.", "sprite_hablando.png"),
                Dialogo("Ing. Cárdenas", "La Reputación indica el progreso global de tu institución. ¡Tu meta es alcanzar el 100%!", "sprite_serio.png"),
                Dialogo("Ing. Cárdenas", "Para crecer, simplemente toca cualquier edificio o terreno en el mapa.", "sprite_hablando.png") {
                    posEscom?.let {
                        cameraController.focusOn(it.x, it.y, 2.8f)
                        tutorialHighlightPos = it
                    }
                },
                Dialogo("Ing. Cárdenas", "Al tocar un lugar como la ESCOM, se abrirá una ventana para comprarlo o subirlo de nivel.", "sprite_explicando.png"),
                Dialogo("Ing. Cárdenas", "Subir de nivel un edificio aumenta su capacidad de alumnos y la reputación de la escuela.", "sprite_hablando.png") {
                    posDireccion?.let {
                        cameraController.focusOn(it.x, it.y, 3.6f)
                        tutorialHighlightPos = it
                    }
                },
                Dialogo("Ing. Cárdenas", "No olvides explorar todo el campus arrastrando el dedo y haciendo zoom.", "sprite_saludando.png") {
                    cameraController.focusOn(
                        MapCameraController.DEFAULT_CENTER_X,
                        MapCameraController.DEFAULT_CENTER_Y,
                        MapCameraController.DEFAULT_ZOOM
                    )
                    tutorialHighlightPos = null
                },
                Dialogo("Ing. Cárdenas", "¡Ahora sí, pon la técnica al servicio de la patria! ¡¡HUÉLUM!!", "sprite_saludando.png")
            ))
        }
    }

    // ── Toasts ────────────────────────────────────────────────────────
    private fun showCycleToast(result: EconomyEngine.CycleResult) {
        val toast = toastTable ?: return
        toastLine1?.setText("Ingresos:  +${formatMoney(result.ingresos)}")
        toastLine2?.setText("Alumnos:    ${formatAlumnos(GameState.alumnosTotales)}")
        toast.clearActions()
        toast.color.a = 0f
        toast.invalidateHierarchy(); toast.pack()
        toast.setPosition((stage.width - toast.width) / 2f, stage.height * 0.08f)
        toast.addAction(Actions.sequence(
            Actions.fadeIn(0.25f), Actions.delay(3.5f), Actions.fadeOut(0.4f)
        ))
    }

    private fun showEventToast(evento: GameEvent) {
        val toast   = eventTable ?: return
        val esGasto = evento.efecto is EventoEfecto.Gasto
        val cantidad = when (val e = evento.efecto) {
            is EventoEfecto.Gasto   -> e.cantidad
            is EventoEfecto.Ingreso -> e.cantidad
        }
        val signo = if (esGasto) "-" else "+"
        eventTituloLabel?.setText(evento.titulo)
        eventTituloLabel?.setColor(if (esGasto) Color.RED else Color.GREEN)
        eventEfectoLabel?.setText("${signo}\$${formatMoney(cantidad)}  —  ${evento.descripcion}")
        eventEfectoLabel?.setColor(if (esGasto) Color.RED else Color.GREEN)
        toast.clearActions()
        toast.color.a = 0f
        toast.invalidateHierarchy(); toast.pack()
        toast.setPosition((stage.width - toast.width) / 2f, stage.height * 0.22f)
        toast.addAction(Actions.sequence(
            Actions.fadeIn(0.25f), Actions.delay(5f), Actions.fadeOut(0.4f)
        ))
    }

    // ── Eventos de decisión ───────────────────────────────────────────
    private fun mostrarDecision(evento: DecisionEvent) {
        cerrarVentanasAbiertas()

        decisionWindow = DecisionEventWindow(
            evento      = evento,
            puedeElegir = decisionEngine::puedeElegir
        ) { opcion ->
            decisionWindow = null
            if (decisionEngine.elegir(opcion)) {
                hudDirty = true
                showDecisionToast(evento, opcion)
            }
        }
        decisionWindow?.show(stage)
    }

    private fun showDecisionToast(evento: DecisionEvent, opcion: OpcionDecision) {
        val toast = eventTable ?: return
        val positivo = opcion.dinero >= 0 && opcion.reputacion >= 0
        val color = if (positivo) Color.GREEN else Color.ORANGE
        eventTituloLabel?.setText("${evento.titulo}: ${opcion.texto}")
        eventTituloLabel?.setColor(color)
        eventEfectoLabel?.setText(DecisionEventWindow.efectos(opcion))
        eventEfectoLabel?.setColor(color)
        toast.clearActions()
        toast.color.a = 0f
        toast.invalidateHierarchy(); toast.pack()
        toast.setPosition((stage.width - toast.width) / 2f, stage.height * 0.22f)
        toast.addAction(Actions.sequence(
            Actions.fadeIn(0.25f), Actions.delay(4f), Actions.fadeOut(0.4f)
        ))
    }

    /** Textura del edificio segun el nivel del rival (cache por id, sin asignaciones por frame). */
    private fun rivalTexture(p: Propiedad, nivel: Int): Texture? {
        val cached = rivalTexCache[p.id]
        if (cached != null && cached.first == nivel) return cached.second
        val prefix = p.texturePrefix ?: return null
        val key = "${prefix}lvl$nivel"
        val tex = buildingTextureCache[key] ?: run {
            val file = "Mapa/Edificios/$key.png".toInternalFile()
            (if (file.exists()) Texture(file) else null).also { buildingTextureCache[key] = it }
        }
        rivalTexCache[p.id] = nivel to tex
        return tex
    }

    private fun onRivalAccion(accion: RivalAccion) {
        when (accion) {
            is RivalAccion.Compra -> {
                Gdx.app.log("RIVAL", "Compra ${accion.propId} por ${accion.precio} (dinero=${RivalState.dinero})")
                showRivalToast("Instituto Rival compró: ${accion.nombre}")
            }
            is RivalAccion.Mejora -> {
                Gdx.app.log("RIVAL", "Mejora ${accion.propId} a nivel ${accion.nivel} por ${accion.costo} (dinero=${RivalState.dinero})")
                showRivalToast("Instituto Rival mejoró: ${accion.nombre} (Nv ${accion.nivel})")
            }
            is RivalAccion.CambioEstado ->
                Gdx.app.log("RIVAL", "Estado ${accion.de} -> ${accion.a}")
        }
        hudDirty = true
    }

    private fun mostrarFinPartida(resultado: Resultado) {
        val tu = Math.round(MercadoAlumnos.cuotaJugador() * 100).toInt()
        Gdx.app.log("RIVAL", "Fin de partida: $resultado (Tú $tu% | Rival ${100 - tu}%)")
        FinPartidaWindow(resultado, tu) {
            autoGuardado.guardarAhora()
            modoCarga = false
            game.setScreen<SeleccionPartida>()
        }.show(stage)
    }

    private fun showRivalToast(texto: String) {
        val toast = rivalToastTable ?: return
        rivalToastLabel?.setText(texto)
        toast.clearActions()
        toast.color.a = 0f
        toast.invalidateHierarchy(); toast.pack()
        toast.setPosition((stage.width - toast.width) / 2f, stage.height * 0.30f)
        toast.addAction(Actions.sequence(
            Actions.fadeIn(0.25f), Actions.delay(4f), Actions.fadeOut(0.4f)
        ))
    }

    private fun formatMoney(v: Long) = when {
        v >= 1_000_000L -> "${"%.2f".format(v / 1_000_000.0)}M"
        v >= 1_000L     -> "${"%.1f".format(v / 1_000.0)}K"
        else            -> v.toString()
    }

    private fun formatAlumnos(v: Int) = when {
        v >= 1_000 -> "${"%.1f".format(v / 1_000.0)}K"
        else       -> v.toString()
    }
}
