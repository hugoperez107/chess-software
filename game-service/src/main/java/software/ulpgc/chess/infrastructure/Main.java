package software.ulpgc.chess.infrastructure;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.json.JsonMapper;
import software.ulpgc.chess.architecture.domain.CheckDetector;
import software.ulpgc.chess.architecture.operations.*;
import software.ulpgc.chess.architecture.ports.GameDeserializer;
import software.ulpgc.chess.architecture.ports.GameSerializer;
import software.ulpgc.chess.architecture.ports.GameStore;
import software.ulpgc.chess.architecture.ports.RoomStore;
import software.ulpgc.chess.infrastructure.adapters.ChatController;
import software.ulpgc.chess.infrastructure.adapters.GameController;
import software.ulpgc.chess.infrastructure.adapters.ReactionController;
import software.ulpgc.chess.infrastructure.adapters.RoomController;
import software.ulpgc.chess.infrastructure.adapters.persistence.FileGameStore;
import software.ulpgc.chess.infrastructure.adapters.persistence.FileRoomStore;
import software.ulpgc.chess.infrastructure.adapters.persistence.JsonGameDeserializer;
import software.ulpgc.chess.infrastructure.adapters.persistence.JsonGameSerializer;
import software.ulpgc.chess.infrastructure.services.ChatService;
import software.ulpgc.chess.infrastructure.services.ClockManager;
import software.ulpgc.chess.infrastructure.services.ReactionService;
import software.ulpgc.chess.infrastructure.services.RoomStateService;

import java.io.File;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.NoSuchElementException;

public class Main {

    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        Javalin.create(Main::init).start(port);
    }

    private static void init(JavalinConfig config) {
        Gson gson = new Gson();
        config.jsonMapper(new JsonMapper() {
            @Override
            public String toJsonString(Object obj, Type type) {
                return gson.toJson(obj, type);
            }

            @Override
            public <T> T fromJsonString(String json, Type type) {
                return gson.fromJson(json, type);
            }
        });

        config.bundledPlugins.enableCors(cors -> cors.addRule(it -> it.anyHost()));
        config.staticFiles.add("/public");

        GameStore gameStore = new FileGameStore(new File("data/games"));
        RoomStore roomStore = new FileRoomStore(new File("data/rooms"));
        GameSerializer gameSerializer = new JsonGameSerializer();
        GameDeserializer gameDeserializer = new JsonGameDeserializer();
        CheckDetector checkDetector = new CheckDetector();
        ClockManager clockManager = new ClockManager();
        ChatService chatService = new ChatService();
        ReactionService reactionService = new ReactionService();
        RoomStateService roomStateService = new RoomStateService();

        CreateGameOperation createGame = new CreateGameOperation(gameStore);
        RetrieveGameOperation retrieveGame = new RetrieveGameOperation(gameStore);
        AddMoveOperation addMove = new AddMoveOperation(gameStore, gameSerializer, gameDeserializer);
        CreateRoomOperation createRoom = new CreateRoomOperation(roomStore, createGame);
        JoinRoomOperation joinRoom = new JoinRoomOperation(roomStore);
        ListRoomsOperation listRooms = new ListRoomsOperation(roomStore);
        RetrieveRoomOperation retrieveRoom = new RetrieveRoomOperation(roomStore);

        RoomController roomController = new RoomController(
                gameStore,
                roomStore,
                createRoom,
                joinRoom,
                listRooms,
                retrieveRoom,
                clockManager,
                chatService,
                reactionService,
                roomStateService
        );
        GameController gameController = new GameController(
                gson,
                roomStore,
                gameDeserializer,
                checkDetector,
                retrieveGame,
                addMove,
                retrieveRoom,
                clockManager,
                roomStateService
        );
        ChatController chatController = new ChatController(retrieveRoom, chatService);
        ReactionController reactionController = new ReactionController(retrieveRoom, reactionService);

        roomController.registerRoutes(config);
        gameController.registerRoutes(config);
        chatController.registerRoutes(config);
        reactionController.registerRoutes(config);

        config.routes.exception(IllegalArgumentException.class, (e, c) ->
                c.status(400).json(Map.of("error", e.getMessage())));
        config.routes.exception(NoSuchElementException.class, (e, c) ->
                c.status(404).json(Map.of("error", e.getMessage())));
        config.routes.exception(IllegalStateException.class, (e, c) ->
                c.status(409).json(Map.of("error", e.getMessage())));
    }
}
