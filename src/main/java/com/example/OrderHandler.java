package com.example;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.example.model.Order;
import com.example.repo.OrderRepository;
import com.example.repo.SheetsOrderRepository;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.util.*;

public class OrderHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
    private static final ObjectMapper M = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    private static OrderRepository repo;

    private static APIGatewayProxyResponseEvent res(int code, String body){
        return new APIGatewayProxyResponseEvent()
                .withStatusCode(code)
                .withHeaders(Map.of(
                        "Content-Type","application/json",
                        "Access-Control-Allow-Origin","*",
                        "Access-Control-Allow-Headers","Content-Type,Authorization",
                        "Access-Control-Allow-Methods","OPTIONS,GET,POST,PUT,DELETE"
                ))
                .withBody(body);
    }

    private static synchronized OrderRepository getRepo() throws Exception {
        if (repo == null) {
            String ssId  = System.getenv("SPREADSHEET_ID");
            String sheet = System.getenv().getOrDefault("SHEET_NAME", "Orders");
            String gjson = System.getenv("GOOGLE_CREDENTIALS_JSON_BASE64");
            if (ssId == null || gjson == null) throw new RuntimeException("Missing env SPREADSHEET_ID or GOOGLE_CREDENTIALS_JSON_BASE64");
            repo = new SheetsOrderRepository(ssId, sheet, gjson);
        }
        return repo;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent req, Context ctx) {
        try {
            String method = req.getHttpMethod()==null? "GET" : req.getHttpMethod().toUpperCase(Locale.ROOT);
            String path   = req.getPath()==null? "/" : req.getPath();
            Map<String,String> pathParams = req.getPathParameters()==null? new HashMap<>() : req.getPathParameters();

            if ("OPTIONS".equals(method)) return res(200, "{}");

            if ("POST".equals(method) && path.endsWith("/orders")) {
                Order o = M.readValue(req.getBody(), Order.class);
                Order created = getRepo().create(o);
                return res(201, M.writeValueAsString(created));
            }

            if ("GET".equals(method) && path.endsWith("/orders")) {
                int limit = 0;
                if (req.getQueryStringParameters()!=null && req.getQueryStringParameters().get("limit")!=null) {
                    try { limit = Integer.parseInt(req.getQueryStringParameters().get("limit")); } catch (Exception ignored){}
                }
                return res(200, M.writeValueAsString(getRepo().listAll(limit)));
            }

            String id = pathParams.get("id");
            if (id == null) {
                String[] parts = path.split("/");
                if (parts.length>=3 && "orders".equals(parts[parts.length-2])) id = parts[parts.length-1];
            }

            if (id != null && "GET".equals(method)) {
                return getRepo().findById(id).<APIGatewayProxyResponseEvent>map(o -> {
                    try { return res(200, M.writeValueAsString(o)); } catch (Exception e){ return res(500, "{\"error\":\"json\"}"); }
                }).orElse(res(404, "{\"error\":\"not_found\"}"));
            }

            if (id != null && "PUT".equals(method)) {
                Order o = M.readValue(req.getBody(), Order.class);
                boolean ok = getRepo().update(id, o);
                return ok ? res(200, M.writeValueAsString(Map.of("updated", true))) :
                        res(404, "{\"error\":\"not_found\"}");
            }

            if (id != null && "DELETE".equals(method)) {
                boolean ok = getRepo().delete(id);
                return ok ? res(204, "") : res(404, "{\"error\":\"not_found\"}");
            }

            return res(404, "{\"error\":\"route_not_found\"}");
        } catch (Exception e) {
            return res(500, "{\"error\":\""+e.getMessage().replace("\"","'")+"\"}");
        }
    }
}
