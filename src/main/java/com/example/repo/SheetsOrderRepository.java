package com.example.repo;

import com.example.model.Order;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.SheetsScopes;
import com.google.api.services.sheets.v4.model.*;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class SheetsOrderRepository implements OrderRepository {
    private final Sheets sheets;
    private final String spreadsheetId;
    private final String sheetName;

    public SheetsOrderRepository(String spreadsheetId, String sheetName, String base64ServiceJson) throws Exception {
        this.sheets = buildSheets(base64ServiceJson);
        this.spreadsheetId = spreadsheetId;
        this.sheetName = sheetName;
        ensureHeader();
    }

    private Sheets buildSheets(String base64Json) throws Exception {
        byte[] jsonBytes = Base64.getDecoder().decode(base64Json);
        GoogleCredentials creds = GoogleCredentials.fromStream(new ByteArrayInputStream(jsonBytes))
                .createScoped(Collections.singleton(SheetsScopes.SPREADSHEETS));
        return new Sheets.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(creds)
        ).setApplicationName("OrdersLambda").build();
    }

    private void ensureHeader() throws Exception {
        ValueRange response = sheets.spreadsheets().values()
                .get(spreadsheetId, sheetName + "!A1:M1").execute();
        List<List<Object>> values = response.getValues();
        if (values == null || values.isEmpty()) {
            List<Object> header = new ArrayList<>(Order.headers());
            ValueRange body = new ValueRange().setValues(Collections.singletonList(header));
            sheets.spreadsheets().values().update(spreadsheetId, sheetName + "!A1:M1", body)
                    .setValueInputOption("RAW").execute();
        }
    }

    private static List<Object> toRow(Order o) {
        return Arrays.asList(
            o.id,
            o.createdAt != null ? o.createdAt.toString() : "",
            n(o.firstName),
            n(o.lastName),
            n(o.phone),
            o.verduras ? "TRUE" : "FALSE",
            o.frutas ? "TRUE" : "FALSE",
            o.cantidadVerduras != null ? o.cantidadVerduras : "",
            o.cantidadFrutas   != null ? o.cantidadFrutas   : "",
            o.promoLimpieza ? "TRUE" : "FALSE",
            o.promoGalletas ? "TRUE" : "FALSE",
            n(o.metodoPago),
            n(o.horario)
        );
    }

    private static String n(String s){ return s==null? "" : s; }

    private static Order fromRow(List<Object> row) {
        Order o = new Order();
        o.id          = get(row,0);
        String ts     = get(row,1);
        o.createdAt   = ts==null||ts.isEmpty()? null : java.time.Instant.parse(ts);
        o.firstName   = get(row,2);
        o.lastName    = get(row,3);
        o.phone       = get(row,4);
        o.verduras    = asBool(get(row,5));
        o.frutas      = asBool(get(row,6));
        o.cantidadVerduras = asInt(get(row,7));
        o.cantidadFrutas   = asInt(get(row,8));
        o.promoLimpieza    = asBool(get(row,9));
        o.promoGalletas    = asBool(get(row,10));
        o.metodoPago       = get(row,11);
        o.horario          = get(row,12);
        return o;
    }
    private static String get(List<Object> row, int idx){
        return idx < row.size() ? String.valueOf(row.get(idx)) : "";
    }
    private static boolean asBool(String v){
        if (v==null) return false;
        return v.equalsIgnoreCase("true") || v.equalsIgnoreCase("yes") || v.equalsIgnoreCase("1") || v.equalsIgnoreCase("si");
    }
    private static Integer asInt(String v){
        try { return (v==null||v.isBlank())? null : Integer.valueOf(v.trim()); } catch (Exception e) { return null; }
    }

    @Override
    public Order create(Order o) throws Exception {
        o.id = java.util.UUID.randomUUID().toString();
        o.createdAt = Instant.now();
        ValueRange body = new ValueRange().setValues(java.util.Collections.singletonList(toRow(o)));
        sheets.spreadsheets().values()
                .append(spreadsheetId, sheetName + "!A:M", body)
                .setValueInputOption("RAW")
                .setInsertDataOption("INSERT_ROWS")
                .execute();
        return o;
    }

    private List<List<Object>> readAllRows() throws Exception {
        ValueRange vr = sheets.spreadsheets().values().get(spreadsheetId, sheetName + "!A2:M").execute();
        return vr.getValues() == null ? new java.util.ArrayList<>() : vr.getValues();
    }

    @Override
    public java.util.Optional<Order> findById(String id) throws Exception {
        List<List<Object>> rows = readAllRows();
        for (int i=0;i<rows.size();i++) {
            List<Object> row = rows.get(i);
            if (row.size()>0 && id.equals(String.valueOf(row.get(0)))) {
                return java.util.Optional.of(fromRow(row));
            }
        }
        return java.util.Optional.empty();
    }

    @Override
    public java.util.List<Order> listAll(int limit) throws Exception {
        List<List<Object>> rows = readAllRows();
        return rows.stream().limit(limit>0? limit: rows.size()).map(SheetsOrderRepository::fromRow).collect(Collectors.toList());
    }

    private Integer findRowIndex1Based(String id) throws Exception {
        List<List<Object>> rows = readAllRows();
        for (int i=0;i<rows.size();i++) {
            List<Object> row = rows.get(i);
            if (row.size()>0 && id.equals(String.valueOf(row.get(0)))) {
                return i + 2;
            }
        }
        return null;
    }

    @Override
    public boolean update(String id, Order o) throws Exception {
        Integer row = findRowIndex1Based(id);
        if (row == null) return false;
        o.id = id;
        if (o.createdAt == null) o.createdAt = Instant.now();
        ValueRange vr = new ValueRange().setValues(java.util.Collections.singletonList(toRow(o)));
        String range = String.format("%s!A%d:M%d", sheetName, row, row);
        UpdateValuesResponse res = sheets.spreadsheets().values()
                .update(spreadsheetId, range, vr).setValueInputOption("RAW").execute();
        return res.getUpdatedCells()!=null && res.getUpdatedCells() > 0;
    }

    @Override
    public boolean delete(String id) throws Exception {
        Integer row = findRowIndex1Based(id);
        if (row == null) return false;
        String range = String.format("%s!A%d:M%d", sheetName, row, row);
        ClearValuesRequest clr = new ClearValuesRequest();
        sheets.spreadsheets().values().clear(spreadsheetId, range, clr).execute();
        return true;
    }
}
