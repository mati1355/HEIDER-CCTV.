# HEIDER CCTV

Aplicación profesional de videovigilancia para Android, **100 % gratuita**, sin anuncios, sin suscripciones y sin servidores de pago obligatorios.

- **Propietario:** Haider Herrera
- **Identificador Android:** `com.heider.cctv`
- **Repositorio oficial:** https://github.com/mati1355/HEIDER-CCTV
- **Idioma:** Español

---

## Arquitectura modular

El proyecto está estructurado en 13 módulos Gradle independientes:

- `:app` — Aplicación principal, navegación, panel de control y vistas principales en Jetpack Compose (Material 3).
- `:core:database` — Base de datos local Room (cámaras, grabaciones, eventos, horarios y configuración).
- `:core:security` — Cifrado AES-256-GCM en Android Keystore, hash PBKDF2 de contraseña y desbloqueo biométrico.
- `:core:onvif` — Descubrimiento automático WS-Discovery (UDP multicast), cliente SOAP ONVIF (Profile S/T) y diagnóstico RTSP.
- `:core:rtsp-player` — Reproductor Media3 ExoPlayer RTSP con reconexión automática, zoom táctil y cuadrículas 1 / 4 / 9 / 16.
- `:core:recording` — Capturas locales, administración de cuota de almacenamiento, exportación vía FileProvider y WorkManager.
- `:core:motion` — Detección local de movimiento por análisis de luminancia de fotogramas.
- `:core:notifications` — Canales y notificaciones locales Android 8+.
- `:core:ptz` — Control PTZ (mover, detener, zoom) y modo nocturno (IR-Cut) por ONVIF SOAP.
- `:core:audio` — Captura de micrófono PCM -> G.711 u-law para audio bidireccional compatible.
- `:core:remote-access` — Monitor de red local y túnel VPN seguro (WireGuard / Tailscale) sin abrir puertos.
- `:feature:cameras` — Asistente de conexión de cámaras y herramienta de diagnóstico para HX-G0008F-S2 / ZiiCam.
- `:feature:settings` — Pantalla de seguridad, almacenamiento, alertas y acceso remoto.

---

## Cómo obtener el APK (`HEIDER-CCTV.apk`) automáticamente sin programar

Este repositorio incluye un flujo automático de **GitHub Actions** (`.github/workflows/build-apk.yml`) que compila el proyecto, ejecuta las pruebas unitarias y genera **`HEIDER-CCTV.apk`** de forma gratuita en la nube:

1. Sube el contenido de este ZIP al repositorio `https://github.com/mati1355/HEIDER-CCTV` (rama `main`).
2. Entra a la pestaña **Actions** en GitHub.
3. Abre la ejecución **Compilar HEIDER-CCTV.apk** cuando aparezca en verde.
4. Descarga el artefacto **HEIDER-CCTV-APK**, descomprímelo e instala **`HEIDER-CCTV.apk`** en tu teléfono Android.

### Compilación local opcional (Android Studio)
1. Abre la carpeta `HEIDER-CCTV` en Android Studio (Ladybug o superior con JDK 17).
2. Espera la sincronización de Gradle.
3. Menú **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

---

## Compatibilidad con HX-G0008F-S2 (ZiiCam)

Las cámaras operadas con ZiiCam suelen utilizar protocolos P2P propietarios cerrados en la nube del fabricante. HEIDER CCTV incluye un **Asistente de diagnóstico HX-G0008F-S2** dentro de *Agregar dispositivo* para escanear los puertos reales de tu cámara en la red local (554, 8554, 80, 8000, 8080, 8899) y verificar si tu firmware permite RTSP/ONVIF sin inventar credenciales ni rutas falsas.
