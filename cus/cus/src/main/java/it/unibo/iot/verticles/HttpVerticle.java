package it.unibo.iot.verticles;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import it.unibo.iot.Configuration;
import it.unibo.iot.model.Enums.*;
import it.unibo.iot.data.WaterLevelData;
import java.util.LinkedList;

public class HttpVerticle extends AbstractVerticle {
    
    private LinkedList<WaterLevelData> waterLevelHistory;
    private volatile State currentState = State.UNCONNECTED;
    private volatile int valvePercent = 0;
    private volatile AlertLevel currentAlert = AlertLevel.NORMAL;
    
    @Override
    public void start(Promise<Void> startPromise) {
        waterLevelHistory = new LinkedList<>();
        
        Router router = Router.router(vertx);
        router.route().handler(BodyHandler.create());
        
        router.get("/api/data").handler(this::handleGetData);
        router.post("/api/mode").handler(this::handleSetMode);
        router.post("/api/valve").handler(this::handleSetValve);
        
        setupEventBusConsumers();
        
        vertx.createHttpServer()
            .requestHandler(router)
            .listen(Configuration.HTTP_PORT)
            .onSuccess(server -> {
                log("Server ready on port: " + Configuration.HTTP_PORT);
                startPromise.complete();
            })
            .onFailure(startPromise::fail);
    }
    
    private void setupEventBusConsumers() {
        vertx.eventBus().consumer(Configuration.EB_SYSTEM_STATE, msg -> {
            this.currentState = State.valueOf(msg.body().toString());
        });
        
        vertx.eventBus().consumer(Configuration.EB_SYSTEM_VALVE, msg -> {
            this.valvePercent = Integer.parseInt(msg.body().toString());
        });
        
        vertx.eventBus().consumer(Configuration.EB_SYSTEM_ALERT, msg -> {
            this.currentAlert = AlertLevel.valueOf(msg.body().toString());
        });
        
        vertx.eventBus().consumer(Configuration.EB_SYSTEM_WATER_LEVEL, msg -> {
            double level = Double.parseDouble(msg.body().toString());
            synchronized (waterLevelHistory) {
                waterLevelHistory.addFirst(new WaterLevelData(level, System.currentTimeMillis()));
                if (waterLevelHistory.size() > Configuration.MAX_HISTORY) {
                    waterLevelHistory.removeLast();
                }
            }
        });
    }
    
    private void handleGetData(RoutingContext ctx) {
        JsonObject response = new JsonObject();
        response.put("state", currentState.toString());
        response.put("alert", currentAlert.toString());
        response.put("valvePercent", valvePercent);
        response.put("cusReachable", true);
        
        JsonArray history = new JsonArray();
        synchronized (waterLevelHistory) {
            for (WaterLevelData data : waterLevelHistory) {
                JsonObject point = new JsonObject();
                point.put("time", data.getTime());
                point.put("level", data.getLevel());
                history.add(point);
            }
        }
        response.put("waterLevelHistory", history);
        
        ctx.response()
            .putHeader("content-type", "application/json")
            .putHeader("Access-Control-Allow-Origin", "*")
            .end(response.encodePrettily());
    }
    
    private void handleSetMode(RoutingContext ctx) {
        HttpServerResponse response = ctx.response();
        response.putHeader("Access-Control-Allow-Origin", "*");
        
        JsonObject body = ctx.body().asJsonObject();
        if (body == null || !body.containsKey("mode")) {
            response.setStatusCode(400).end();
            return;
        }
        
        try {
            String modeStr = body.getString("mode");
            State newState = State.valueOf(modeStr);
            
            if (newState == State.AUTOMATIC || newState == State.MANUAL) {
                log("Mode change request from Dashboard: " + newState);
                vertx.eventBus().publish(Configuration.EB_DASHBOARD_MODE, newState.toString());
                response.setStatusCode(200).end();
            } else {
                response.setStatusCode(400).end();
            }
        } catch (IllegalArgumentException e) {
            response.setStatusCode(400).end();
        }
    }
    
    private void handleSetValve(RoutingContext ctx) {
        HttpServerResponse response = ctx.response();
        response.putHeader("Access-Control-Allow-Origin", "*");
        
        JsonObject body = ctx.body().asJsonObject();
        if (body == null || !body.containsKey("percent")) {
            response.setStatusCode(400).end();
            return;
        }
        
        int percent = body.getInteger("percent");
        if (percent >= 0 && percent <= 100) {
            log("Valve change request from Dashboard: " + percent + "%");
            vertx.eventBus().publish(Configuration.EB_DASHBOARD_VALVE, String.valueOf(percent));
            response.setStatusCode(200).end();
        } else {
            response.setStatusCode(400).end();
        }
    }
    
    private void log(String msg) {
        System.out.println("HTTP: " + msg);
    }
}
