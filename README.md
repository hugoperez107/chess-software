# Sistema de salas para jugar ajedrez - Chess4U

## Objetivo de la entrega

Desarrollar un sistema para crear salas de ajedrez y jugar partidas entre usuarios con una separación clara entre frontend y backend.

## Dependencias y versión de JDK

El proyecto utiliza Apache Maven como herramienta de construcción y emplea la biblioteca estándar de Java junto con las siguientes dependencias para el servidor web, la persistencia en JSON y las pruebas:

* Versión de JDK: Java 26
* Gestor de construcción: Apache Maven
* Codificación de caracteres: UTF-8
* `io.javalin:javalin:7.2.4`: servidor HTTP y exposición de la API REST.
* `com.google.code.gson:gson:2.15.0`: serialización y persistencia de partidas en ficheros JSON.
* `org.slf4j:slf4j-simple:2.0.17`: registro de logs en consola para el servidor.
* `org.junit.jupiter:junit-jupiter:5.11.4`: tests unitarios del dominio, operaciones y serialización.

## Estructura de la entrega y clases principales

El código fuente se organiza en un único módulo Apache Maven (`game-service`) bajo el paquete `software.ulpgc.chess`, separado en las capas `architecture` e `infrastructure`, junto con el frontend web servido desde `src/main/resources/public` y las pruebas unitarias en `src/test/java`:

`game-service/pom.xml`: Descriptor del módulo del proyecto Maven configurado para compilar con Java 26 y codificación UTF-8.
`.gitignore`: Exclusión de archivos en git.
`src/main/java/software/ulpgc/chess/architecture/`: núcleo de la aplicación con el modelo de dominio, las reglas del juego, los puertos de persistencia y los casos de uso.
`src/main/java/software/ulpgc/chess/infrastructure/`: adaptadores de persistencia en JSON dentro de `data/games` y .properties en `data/rooms` y punto de entrada `Main.java` que levanta el servidor Javalin.
`src/main/resources/public/`: interfaz web de Chess4U (`index.html`, `style.css`, `logo.png`) y frontend modular en JavaScript desacoplado mediante un adaptador HTTP.
`src/test/java/software/ulpgc/chess/`: suite de pruebas unitarias con JUnit 5 para dominio, operaciones y serialización.

## Cómo compilar y ejecutar

Para ejecutar este proyecto se ha de clonar el repositorio, abrir la carpeta `game-service` en IntelliJ IDEA con SDK Java 26 y sincronizar las dependencias desde el panel de Maven para descargar Javalin, Gson, SLF4J y JUnit 5. No se requiere Docker ni bases de datos externas, ya que la persistencia se realiza en ficheros JSON locales dentro de `data/games` y .properties en `data/rooms`. A continuación, se ejecuta la clase `Main`, que levanta el servidor Javalin y sirve la interfaz web de Chess4U junto con la API REST para luego probar la aplicación abriendo `http://localhost:8080` en el navegador. 

## Arquitectura de sistemas

La aplicación se divide en tres capas conectadas mediante HTTP/JSON:

El frontend web (`index.html`, `style.css`, `app.js`, `chessService.js`, `httpAdapter.js`) sirve como contenido estático desde el propio backend y gestiona la interacción con el tablero y las salas en el navegador.

El backend en Java con Javalin (puerto 8080) expone la API REST, ejecuta la lógica de ajedrez, valida cada movimiento en el servidor y coordina la comunicación entre los jugadores de una misma sala.

La persistencia se resuelve mediante ficheros locales gestionados desde `infrastructure/adapters/persistence/`, almacenando el estado de las partidas en `data/games` y el de las salas en `data/rooms`.

El contrato de comunicación se basa en peticiones HTTP con cuerpos en JSON. Los endpoints cubren la creación y unión a salas, la consulta del estado de la partida, el envío de movimientos y las reacciones entre jugadores. Ante peticiones inválidas (como sala inexistente, sala llena o movimiento ilegal), la API responde con el código HTTP correspondiente (`400`, `404` o `409`) y un objeto JSON de error.

## Arquitectura hexagonal del backend

El backend separa la lógica de negocio de los detalles técnicos bajo el paquete `software.ulpgc.chess`:

El núcleo (`architecture/`) no depende de Javalin ni del sistema de ficheros. Contiene las entidades en `model/` (`Room`, `Player`, `RoomStatus`, `Position`), las reglas puras en `domain/` (como la detección de jaque), los contratos de almacenamiento en `ports/` (`RoomStore`, `GameStore`) y los casos de uso en `operations/`.

La capa externa (`infrastructure/`) implementa los puertos mediante adaptadores concretos en `adapters/persistence/` usando Gson para serializar y leer en disco, e incluye `Main.java` como punto que instancia los adaptadores y registra las rutas de Javalin.

## Arquitectura hexagonal ligera del frontend

El cliente en `src/main/resources/public/` replica la misma separación en tres módulos JavaScript:

`httpAdapter.js` actúa como adaptador de salida y encapsula las llamadas `fetch` hacia el backend.

`chessService.js` actúa como capa de aplicación: recibe el adaptador por inyección de dependencias (`createChessService(adapter)`) y expone las operaciones que necesita la interfaz sin acoplarse al protocolo HTTP.

`app.js` actúa como adaptador de entrada y gestión de vista, conectando los eventos del DOM y el renderizado del tablero de Chess4U con `chessService`.

## Modelo de datos

Las entidades principales del dominio son:

`Player` representa a un participante mediante un identificador único y su nombre.

`Room` modela una sala de juego con `id`, `whitePlayer`, `blackPlayer` (nulo mientras espera rival), `gameId`, `status` (enum `RoomStatus`: `WAITING`, `PLAYING`, `FINISHED`) y `createdAt` (`Instant`). Sus métodos `create`, `join` y `finish` garantizan que no se creen salas sin código ni se unan más de dos jugadores.

`Game` (persistida en `data/games`) almacena el estado de la partida, el turno actual, la disposición del tablero y el histórico de movimientos asociados al `gameId` de la sala.

`Position` y los movimientos representan las coordenadas y desplazamientos de las piezas sobre el tablero.

## Mecanismo para conectar usuarios

Los jugadores se conectan mediante un código de sala compartido o uniéndose desde la lista de salas disponibles si esta es pública. Un usuario crea una sala nueva, el backend genera el `Room` en estado `WAITING` asignándole las piezas blancas y crea la partida asociada (`gameId`). El segundo jugador se une introduciendo ese código de sala o desde la lista de salas disponibles; el backend ejecuta `join()`, le asigna las piezas negras y cambia el estado de la sala a `PLAYING`.

## Idea propia incorporada

Se ha incorporado una identidad visual propia (Chess4U, con cabecera y logotipo propio `logo.png`) junto con endpoints de reacciones en la API para que los jugadores y espectadores puedan enviarse reacciones durante la partida. Esta funcionalidad encaja con el proyecto porque aprovecha el mismo contrato HTTP y la separación por adaptadores del frontend sin alterar las reglas ni el dominio del ajedrez.

## Capturas de pantalla

Pantalla principal y lista de salas activas:
![Lobby](docs/screenshots/lobby.png)

Tablero funcionando durante una partida:
![Tablero funcionando](docs/screenshots/inGameBoard.png)

Sala creada / esperando o conectando jugadores:
![Sala esperando rival](docs/screenshots/waitingForPlayer.png)

Partida o histórico registrado:
![Histórico de partida](docs/screenshots/gameHistory.png)

## Verificación realizada

El proyecto cuenta con una suite de pruebas unitarias con JUnit 5 en `game-service/src/test/java/software/ulpgc/chess/` que se puede ejecutar desde la carpeta java con `Run 'All Tests'`:

* `CheckDetectorTest`: validación de la detección de jaque en el dominio.
* `PositionTest`: comprobaciones del modelo de coordenadas en el tablero.
* `AddMoveOperationTest`: prueba del caso de uso de movimientos.
* `RoomOperationTest`: verificación de la creación de salas, unión del segundo jugador, transición de `WAITING` a `PLAYING`, rechazo cuando la sala está llena y validación de identificador vacío.
* `JsonGameSerializationTest`: comprobación de la serialización y deserialización JSON de las partidas.
