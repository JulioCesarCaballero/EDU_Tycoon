# Matriz de pruebas — Edutycoon-IA (Instituto Rival controlado por IA)

> La matriz de la Entrega 2 (burbujas de ingresos, decisiones, autoguardado,
> audio y control de ciclos) está en [`pruebas-entrega-2.md`](pruebas-entrega-2.md).

> Plan escrito antes de ejecutar y resultados llenados después de correr los
> casos en celulares físicos (08/11/2026). Equipo: Jesús Ángel González
> Arellano (`jesusGoliat`) y Javier Gamez (`Javier-Gamez`).

# PARTE 0: MATRIZ DE QA - EDIFICIOS FANTASMA, CONSTRUCCIÓN ANIMADA, CUADRILLAS Y VISTA COMPLETA DEL MAPA

**Rama:** `feature/brandon-construccion-campus`  
**Versión de la app:** `1.3.1` (versionCode `5`), build debug  
**Dispositivo:** Samsung SM-A566E, Android 17 (API 37)  
**Pruebas automatizadas:** 41 pruebas unitarias nuevas (`ConstruccionTest`, `VistaMapaTest`, `FantasmasEncimadosTest`, `MejorasTest`, `CuadrillasTest`)

| ID | Caso de Prueba | Categoría | Pasos de Ejecución | Resultado Esperado | Resultado Observado | Estado |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **CP-OBRA-01** | Edificios sin comprar visibles como fantasmas | Flujo principal | 1. Iniciar partida.<br>2. Recorrer el mapa. | Cada terreno sin comprar muestra su edificio translúcido. | Los edificios sin comprar se ven como fantasmas. | ✅ APROBADO |
| **CP-OBRA-02** | Construcción animada al comprar | Flujo principal | 1. Tocar un edificio sin comprar.<br>2. Comprarlo.<br>3. Esperar el tiempo de obra. | Grúa y trabajadores arman el edificio por bloques; la barra muestra el tiempo restante y el edificio se entrega al llegar a 0:00. | La obra avanza con contador, ESCOM se entrega, los alumnos pasan de 0 a 600 y aparece el aviso. | ✅ APROBADO |
| **CP-OBRA-03** | Mejora con remodelación por zonas | Flujo principal | 1. Comprar ESCOM.<br>2. Mejorar a nivel 2. | La grúa retira lo anterior y coloca lo nuevo sin que aparezcan elementos de golpe al final. | La mejora corre de 0:59 a 0:00 sin pausas; ESCOM sube a nivel 2 y los alumnos pasan de 600 a 1.2K. | ✅ APROBADO |
| **CP-OBRA-04** | Alejar la cámara hasta ver todo el terreno | Navegación | 1. Alejar el zoom al máximo. | El terreno completo cabe en pantalla. | Se ve el mapa completo. | ✅ APROBADO |
| **CP-OBRA-05** | Transparencia gradual de fantasmas que tapan | Usabilidad | 1. Comprar ESCOM.<br>2. Acercarse a ESCOM.<br>3. Deslizar la cámara hacia Biológicas. | El fantasma se aclara al enfocar ESCOM y recupera opacidad al alejarse. | El cambio es gradual en ambos sentidos. | ✅ APROBADO |
| **CP-OBRA-06** | Compra con saldo insuficiente | Estado alterno | 1. Abrir un edificio más caro que el saldo. | El botón queda deshabilitado, no inicia obra y el edificio sigue como fantasma. | Sin saldo suficiente no se permite comprar. | ✅ APROBADO |
| **CP-OBRA-07** | Pausa y velocidad 2x durante la obra | Estado alterno | 1. Comprar un edificio.<br>2. Pausar, reanudar y cambiar a 2x. | La obra y su contador se detienen en pausa y avanzan al doble en 2x. | El contador se detiene en pausa y avanza al doble en 2x. | ✅ APROBADO |
| **CP-OBRA-08** | Minimizar la app durante la obra | Ciclo de vida | 1. Comprar un edificio y anotar el tiempo.<br>2. Ir a Inicio, esperar 20 s y regresar. | La app regresa sin cierres y el contador descontó el tiempo fuera. | Al regresar, el contador descontó el tiempo fuera. | ✅ APROBADO |
| **CP-OBRA-09** | Texto del sistema ampliado | Accesibilidad | 1. Subir el tamaño de fuente al máximo.<br>2. Comprar un edificio. | La barra y su texto siguen legibles y la ventana de compra es usable. | Con la letra al máximo, la barra y las ventanas se pueden usar. | ✅ APROBADO |
| **CP-OBRA-10** | Cola de obras | Flujo principal | 1. Con 1 cuadrilla, encargar dos edificios. | El segundo muestra "En cola 1" y arranca solo al terminar el primero. | La obra en cola inicia sola al terminar la anterior. | ✅ APROBADO |
| **CP-OBRA-11** | Contratar cuadrilla | Flujo principal | 1. Abrir OBRAS.<br>2. Contratar una cuadrilla con una obra en cola. | Se descuenta el costo y la obra en cola inicia. | Se contrata la segunda cuadrilla y el panel muestra 2. | ✅ APROBADO |
| **CP-OBRA-12** | Terminar ya y cancelar | Estado alterno | 1. Tocar una obra y usar TERMINAR YA.<br>2. En otra, tocar CANCELAR dos veces. | TERMINAR YA cobra y entrega el edificio; cancelar devuelve el monto indicado y quita la obra. | TERMINAR YA y cancelar funcionan como se espera. | ✅ APROBADO |
| **CP-OBRA-13** | Obras con la app cerrada | Ciclo de vida | 1. Encargar una obra.<br>2. Cerrar la app, esperar y abrir la misma partida. | El contador avanzó o la obra aparece terminada con su aviso. | Al reabrir la partida, la obra avanzó o terminó. | ✅ APROBADO |
| **CP-OBRA-14** | Actualizar sin perder partidas | Compatibilidad | 1. Con una partida guardada en la versión anterior, instalar esta versión.<br>2. Cargarla. | La partida conserva dinero y edificios, con 1 cuadrilla y sin obras. | La partida guardada en main se carga correctamente tras instalar esta versión encima. | ✅ APROBADO |

---

# PARTE I: MATRIZ DE QA OFICIAL - ENTREGA 2 (ACTUALIZACIÓN GOOGLE PLAY)
## Entorno

| Campo | Valor |
|---|---|
| Dispositivo 1 | Xiaomi 25062PC34G, Android 16 (API 36), físico por USB — probó Jesús |
| Dispositivo 2 | Samsung SM-G998U, Android 14 (API 34), físico por USB — probó Javier |
| App | 1.3.1 (`versionCode 5`), APK debug |
| Compilación | JDK 21, Gradle 9.5.0, AGP 9.3.1 |
| Fecha | 08/11/2026 |

### Sobre el código probado

La QA manual se ejecutó en el fork del equipo
([`jesusGoliat/EDU_Tycoon`](https://github.com/jesusGoliat/EDU_Tycoon), PR
[#10](https://github.com/jesusGoliat/EDU_Tycoon/pull/10)), cuya rama además
contiene la regla de compra de la Entrega 1 del curso. Comparado con esta rama,
el código de la app **solo difiere en `BuildingInfoWindow.kt` y
`ReglaCompra.kt`** (`git diff --stat` sobre `core/src/main` y
`android/src/main`). La lógica del rival, la economía, la persistencia,
`StatsWindow` y el diálogo de fin de partida son idénticos, así que la evidencia
aplica a este PR.

La única diferencia observable es el saldo insuficiente (segunda parte de
CP-R2): en el fork el botón aparece deshabilitado con el aviso «Te faltan $X»;
en este repositorio se conserva el comportamiento original, donde el botón
queda activo y al pulsarlo muestra «¡Saldo insuficiente!» sin cobrar.

## Criterios de aceptación

1. **Dado** una partida en curso, **cuando** pasan al menos 4 ciclos, **entonces** el rival actúa (compra o mejora) y el HUD muestra `Tú X% | Rival Y%` sumando 100 %.
2. **Dado** un edificio comprado por el rival, **cuando** el jugador abre su ventana, **entonces** dice «Propiedad del Instituto Rival (Nivel N)» y no ofrece botón de compra.
3. **Dado** un guardado con rival en curso, **cuando** se guarda, se sale y se vuelve a cargar, **entonces** el rival conserva sus edificios y su dinero.
4. **Dado** un edificio comprado por el jugador, **cuando** se abre su ventana, **entonces** «Ingreso/ciclo» usa el mismo factor ×100 que la economía y ya no muestra 10× menos.
5. **Dado** que el jugador alcanza la victoria, **cuando** se muestra el diálogo, **entonces** el título dice «¡Victoria!» con el signo de apertura.
6. **Dado** el menú de pausa, **cuando** se abren las Estadísticas, **entonces** la cuota Tú/Rival, los alumnos y el ingreso coinciden con el HUD y con `MercadoAlumnos`.

## Riesgos

| # | Riesgo | Impacto | Caso que lo cubre |
|---|---|---|---|
| R1 | La migración Room 4→5 borra partidas existentes | Pérdida de datos del jugador | CP-R4 y `MigracionRivalTest` |
| R2 | El balance del rival hace la partida trivial o imposible | Mala experiencia de juego | CP-R1, CP-R7 y simulación en `docs/rival-ia.md` |
| R3 | El rival bloquea una compra legítima o permite comprar un edificio ajeno | Regla de juego incorrecta | CP-R2 |
| R4 | Las estadísticas contradicen al HUD | Información engañosa al jugador | CP-R8 y `StatsEscuelaTest` |

## Pruebas automáticas

- `./gradlew :core:test` → **48/48** en verde: 42 de las clases de `rival/` y
  `engine/`, 2 de `PipelineCompletoTest` (Economy + Students + Rival en un mismo
  motor) y 4 de `StatsEscuelaTest`. Las correcciones posteriores sumaron 2
  pruebas de `MercadoAlumnos.ingresoEdificio` (50/50).
- `./gradlew :android:assembleDebugAndroidTest` → compila en esta rama.
- `./gradlew :android:connectedAndroidTest` en el celular físico de Javier →
  **5/5**: `DatabaseTest` (4) y `MigracionRivalTest` (1, cubre `MIGRATION_4_5`
  sin migración destructiva). Se ejecutó en el fork; las pruebas y la capa de
  base de datos son idénticas en esta rama. Salida:
  [`connected-android-test.txt`](evidencia/edutycoon-ia/connected-android-test.txt).

## Pruebas manuales

Las capturas (`.png`) ya no están en el repositorio: se conservan en el commit
[`f41e313`](https://github.com/gabrielhuav/EDU_Tycoon/tree/f41e313/docs/evidencia/edutycoon-ia).
Los registros de texto (`.txt`) siguen en
[`docs/evidencia/edutycoon-ia/`](evidencia/edutycoon-ia/).

| ID | Caso | Pasos | Resultado esperado | Resultado real | Estado | Evidencia |
|---|---|---|---|---|---|---|
| CP-R1 | Ruta feliz: rival activo | 1. Partida nueva. 2. Jugar hasta el ciclo 4. 3. Revisar HUD y log `RIVAL`. | El rival no actúa en los ciclos 1–3; en el 4 compra o mejora; la cuota suma 100 % | Al ciclo 4 compró la Cafetería por $150.0K; el HUD pasó a `Tú 0% \| Rival 100%` y apareció «Instituto Rival compró: Cafetería». | ✅ Pasa | `qa-cp-r1.png`, `qa-cp-r1-log.txt` |
| CP-R2 | Estado alterno: propiedad del rival | 1. Abrir un edificio que ya compró el rival. | Sin botón de compra y con la etiqueta de propiedad | La Cafetería mostró «Propiedad del Instituto Rival (Nivel 1)» sin botón. | ✅ Pasa | `qa-cp-r2a-propiedad-rival.png` |
| CP-R2b | Estado alterno: saldo insuficiente | 1. Abrir un edificio más caro que el saldo. 2. Pulsar comprar. | No cobra y avisa la falta de saldo | Ver «Sobre el código probado»: la captura muestra la regla de compra del fork («Te faltan $400.0K»). En este repositorio aplica el aviso original «¡Saldo insuficiente!». | ⚠️ Evidencia del fork | `qa-cp-r2b-saldo-insuficiente.png` |
| CP-R3 | Regresión: compra, mejora e ingreso | 1. Comprar ESCOM. 2. Mejorarla. 3. Revisar «Ingreso/ciclo». | La compra y la mejora funcionan; el ingreso usa ×100 | ESCOM quedó en 2/2 con «Ingreso/ciclo: $120.0K» (600 × 2 × 100). | ✅ Pasa | `qa-cp-r3-escuela-nivel2.png` |
| CP-R4 | Navegación y estado: guardar, salir y recargar | 1. Guardar en un slot. 2. Salir al menú. 3. Cargar. 4. Revisar rival y HUD. | El rival conserva edificios y dinero; el HUD reconstruye la cuota | «Guardado correctamente»; al recargar volvió `Tú 80% \| Rival 20%` y la Cafetería siguió como propiedad del rival (Nivel 2). | ✅ Pasa | `qa-cp-r4a-guardado.png`, `qa-cp-r4b-cargado.png`, `qa-cp-r4c-propiedad-rival-nivel2.png` |
| CP-R5 | Accesibilidad: texto ampliado | 1. Tamaño de texto del sistema al máximo. 2. Abrir el juego y una ventana. | Los textos crecen o siguen legibles | Con `font_scale = 1.45` los textos del juego no cambian: limitación preexistente de libGDX, no de esta característica. | ❌ Falla (preexistente) | `qa-cp-r5a-texto-xxl.png`, `qa-cp-r5-font-scale.txt` |
| CP-R6 | Compatibilidad: sin red | 1. Activar modo avión. 2. Jugar y abrir ventanas. | El juego funciona igual (100 % local) | Con `airplane_mode_on = 1` el HUD, los ciclos y las ventanas siguieron funcionando. | ✅ Pasa | `qa-cp-r6-sin-red.png`, `qa-cp-r6-airplane.txt` |
| CP-R7 | Fin de partida: derrota y victoria | 1. Mantener ≤ 25 % o ≥ 70 % de cuota 3 ciclos después del ciclo 10. | El diálogo aparece una vez; «Derrota» o «¡Victoria!» | Derrota al 0 %; victoria al 80 % con «¡Victoria!» y el signo de apertura visible. | ✅ Pasa | `qa-cp-r7-derrota.png`, `qa-cp-r7-victoria.png`, logs |
| CP-R8 | Regresión: Estadísticas | 1. Abrir pausa. 2. Estadísticas. 3. Comparar con el HUD. | Cuota, alumnos e ingreso coinciden con el HUD | HUD: `Alumnos: 690`, `Tú 80% \| Rival 20%`; Estadísticas: 690 alumnos, $69K/ciclo (600 × 100 × 1.15) y la misma cuota. | ✅ Pasa | `qa-cp-r8.png` |

Ficha de QA de Javier (J-CP1 a J-CP4):
[`pruebas-javier.md`](evidencia/edutycoon-ia/pruebas-javier.md).

Evidencia individual de ejecución:
[`gonzalez-jesus-edutycoon-ia.png`](https://github.com/gabrielhuav/EDU_Tycoon/blob/f41e313/docs/evidencia/edutycoon-ia/gonzalez-jesus-edutycoon-ia.png) y
[`gamez-javier-edutycoon-ia.png`](https://github.com/gabrielhuav/EDU_Tycoon/blob/f41e313/docs/evidencia/edutycoon-ia/gamez-javier-edutycoon-ia.png).

## Observaciones

- Para CP-R3 y CP-R7 se usó una compilación local temporal que iniciaba con
  100 M (`GameState.DINERO_INICIAL_TEST`). Ese cambio no se commiteó.
- La QA preliminar del rival (06/11/2026) está en
  [`docs/rival-ia.md`](rival-ia.md#qa-manual-en-dispositivo) y
  [`docs/evidencia/rival-ia/`](evidencia/rival-ia/).
- Hallazgos preexistentes, no causados por esta característica: el tamaño de
  texto del sistema se ignora (CP-R5) y cambiar `font_scale` con el juego
  abierto recrea la actividad y provoca `VisUI cannot be loaded twice` en
  `Main.kt` (J-CP4 de Javier). Después de esta QA, `DatabaseProvider` dejó de
  usar `fallbackToDestructiveMigration()`: solo recrea la base desde las
  versiones 1 a 3, y de la 4 en adelante exige una migración.

## Seguimiento en el fork del equipo

El repositorio original tiene las issues deshabilitadas, así que el seguimiento
vive en el fork:

| Issue | Tema | Estado |
|---|---|---|
| [#9](https://github.com/jesusGoliat/EDU_Tycoon/issues/9) | Instituto Rival controlado por IA | Cerrada |
| [#3](https://github.com/jesusGoliat/EDU_Tycoon/issues/3) | Ingreso 10× menor en la ventana de edificio | Cerrada |
| [#11](https://github.com/jesusGoliat/EDU_Tycoon/issues/11) | Signo «¡» del diálogo de victoria | Cerrada |
| [#18](https://github.com/jesusGoliat/EDU_Tycoon/issues/18) | Estadísticas con cuota y rival | Cerrada |
| [#19](https://github.com/jesusGoliat/EDU_Tycoon/issues/19) | `DatabaseTest` y migración 4→5 | Cerrada |
