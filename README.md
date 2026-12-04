# Junta Zaror — App de arriendos y finanzas

App Android para la **Junta de Vecinos Población Zaror**. Permite a los vecinos pedir la sede en arriendo y a la directiva aprobar solicitudes y llevar las finanzas de la junta.

Proyecto de **DSY1105 — Desarrollo de Aplicaciones Móviles** (DUOC UC).

## ¿Qué hace cada rol?

| Rol | Qué puede hacer |
|---|---|
| **Vecino** | Pedir la sede (fecha y bloque horario), ver sus reservas, subir con la cámara la foto del comprobante de pago y cancelar |
| **Secretaría** | Revisar las solicitudes pendientes y aprobarlas o rechazarlas |
| **Tesorería** | Registrar ingresos y egresos (si el ingreso es el pago de un arriendo, la reserva queda PAGADA) y ver informes con filtros |
| **Directiva** | Ver movimientos e informes |
| **Admin** | CRUD de usuarios, reservas y movimientos |

**Reglas principales:** no se puede reservar dos veces la misma fecha y horario, ni reservar una fecha pasada. Una reserva pasa por PENDIENTE → APROBADA → PAGADA, o termina RECHAZADA o CANCELADA. Si la fecha elegida es feriado, la app lo avisa.

## Tecnologías

- **Kotlin + Jetpack Compose**
- **MVVM**: pantallas → ViewModels (`StateFlow`) → `ZarorRepository` (única fuente de datos)
- **Navigation Compose** con transiciones animadas
- **Room**: copia local de los datos (la app funciona sin conexión)
- **DataStore**: recuerda la sesión iniciada
- **Retrofit + Gson**: conexión con el backend y con la API de feriados
- **Cámara + Coil**: foto del comprobante de pago
- **JUnit**: pruebas unitarias

## Arquitectura

```
Pantallas (Compose)
     │  observan StateFlow
ViewModels (Auth, Reserva, Tesorería, Admin)
     │
ZarorRepository ──► Room (copia sin conexión)
     │
     ├─► API Spring Boot (datos oficiales)   http://10.0.2.2:8080
     └─► API de feriados (externa)           https://date.nager.at
```

- **Backend propio:** microservicio Spring Boot con H2 → repo [appmoviles-springbootapi](https://github.com/Jhincita/appmoviles-springbootapi). Cada cambio se envía a la API. Si la API lo rechaza (horario ocupado, sin permiso), la app lo deshace y muestra el error. Si no hay conexión, el cambio queda en Room y se avisa.
- **API externa:** [Nager.Date](https://date.nager.at), con los feriados de Chile.

## Estructura

```
app/src/main/java/com/example/myapplication/
├── model/          Usuario, Reserva, Movimiento y enums (Rol, Horario, EstadoReserva…)
├── data/           Room (DAOs, AppDatabase), DataStore y ZarorRepository
│   └── remote/     Retrofit: ZarorApi, ApiClient, DTOs, FeriadosApi
├── ui/
│   ├── screens/    Login, Registro, Formulario, Mis Reservas, Solicitudes, Tesorería, Admin…
│   ├── viewmodel/  ViewModels y estados de los formularios
│   ├── components/ Componentes reutilizables (selector, badge de estado, comprobante, Snackbar)
│   ├── navigation/ Rutas y menú lateral por rol
│   └── theme/      Colores y tema Material 3
└── util/           Validaciones (RUT con módulo 11, mail, contraseña)
```

## Cómo ejecutar

1. **Backend:** clonar [appmoviles-springbootapi](https://github.com/Jhincita/appmoviles-springbootapi) y correr `.\gradlew.bat bootRun` (Java 17). Queda en `http://localhost:8080`, con Swagger en `/swagger-ui.html`.
2. **App:** abrir este proyecto en Android Studio y ejecutarlo en un emulador (API 35 recomendado). El emulador llega al backend en `10.0.2.2:8080`.
   - Desde la terminal: `.\gradlew installDebug` con el emulador abierto.

**Usuarios de prueba** (contraseña `1234`): `admin@zaror.cl`, `maria@correo.cl` (vecina), `carlos@correo.cl` (vecino), `tesoreria@zaror.cl`, `secretaria@zaror.cl`, `directiva@zaror.cl`. También están los botones de **modo demo** en el login.

## Pruebas unitarias

```
.\gradlew testDebugUnitTest
```

Son 23 pruebas en `app/src/test/`:
- **ValidacionesTest:** RUT, mail, nombre y contraseña
- **TesoreriaTest:** categorías por tipo de movimiento y formato de pesos
- **ApiTest:** conversión de los datos de la API y mensajes de error

El reporte queda en `app/build/reports/tests/testDebugUnitTest/index.html`.

## Certificado APK

**Generar el APK** (desde la raíz del proyecto, con Java 17):

```powershell
.\gradlew assembleRelease
```

El archivo queda en `app/build/outputs/apk/release/app-release.apk`.
Si no existe `keystore.properties`, Gradle genera `app-release-unsigned.apk` (sin firma).

**Verificar la firma:**

```powershell
$bt = Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" | Sort-Object Name | Select-Object -Last 1
& "$($bt.FullName)\apksigner.bat" verify --print-certs app\build\outputs\apk\release\app-release.apk
```

## Equipo

- Eneida Saavedra ([@Jhincita](https://github.com/Jhincita))
- Ignacio Ruiz ([@ignacioruizberenguela](https://github.com/ignacioruizberenguela))
