package com.example.repo;

import com.example.model.Order;
import com.example.commons.utils.Utils;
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

/**
 * Implementación genérica del repositorio para entidades Order.
 * Utiliza Google Sheets como backend de almacenamiento.
 */
public class OrderRepositoryImpl implements GenericRepository<Order, String> {
    private final Sheets sheets;
    private final String spreadsheetId;
    private final String sheetName;

    /**
     * Constructor que inicializa la conexión con Google Sheets.
     * 
     * @param spreadsheetId ID de la hoja de cálculo de Google Sheets
     * @param sheetName Nombre de la hoja dentro del documento
     * @param base64ServiceJson Credenciales de servicio en formato Base64
     * @throws Exception Si ocurre un error durante la inicialización
     */
    public OrderRepositoryImpl(String spreadsheetId, String sheetName, String base64ServiceJson) throws Exception {
        this.sheets = buildSheets(base64ServiceJson);
        this.spreadsheetId = spreadsheetId;
        this.sheetName = sheetName;
        ensureHeader();
    }

    /**
     * Construye el cliente de Google Sheets con las credenciales proporcionadas.
     */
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

    /**
     * Asegura que la hoja tenga los encabezados necesarios.
     */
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

    /**
     * Convierte un objeto Order a una fila de datos para Google Sheets.
     */
    private static List<Object> toRow(Order o) {
        return Arrays.asList(
            o.id,
            o.createdAt != null ? o.createdAt.toString() : "",
            Utils.nullToEmpty(o.firstName),
            Utils.nullToEmpty(o.lastName),
            Utils.nullToEmpty(o.phone),
            o.verduras ? "TRUE" : "FALSE",
            o.frutas ? "TRUE" : "FALSE",
            o.cantidadVerduras != null ? o.cantidadVerduras : "",
            o.cantidadFrutas   != null ? o.cantidadFrutas   : "",
            o.promoLimpieza ? "TRUE" : "FALSE",
            o.promoGalletas ? "TRUE" : "FALSE",
            Utils.nullToEmpty(o.metodoPago),
            Utils.nullToEmpty(o.horario)
        );
    }

    /**
     * Convierte una fila de Google Sheets a un objeto Order.
     */
    private static Order fromRow(List<Object> row) {
        Order o = new Order();
        o.id          = Utils.getValue(row,0);
        String ts     = Utils.getValue(row,1);
        o.createdAt   = ts==null||ts.isEmpty()? null : java.time.Instant.parse(ts);
        o.firstName   = Utils.getValue(row,2);
        o.lastName    = Utils.getValue(row,3);
        o.phone       = Utils.getValue(row,4);
        o.verduras    = Utils.stringToBoolean(Utils.getValue(row,5));
        o.frutas      = Utils.stringToBoolean(Utils.getValue(row,6));
        o.cantidadVerduras = Utils.stringToInteger(Utils.getValue(row,7));
        o.cantidadFrutas   = Utils.stringToInteger(Utils.getValue(row,8));
        o.promoLimpieza    = Utils.stringToBoolean(Utils.getValue(row,9));
        o.promoGalletas    = Utils.stringToBoolean(Utils.getValue(row,10));
        o.metodoPago       = Utils.getValue(row,11);
        o.horario          = Utils.getValue(row,12);
        return o;
    }


    /**
     * Lee todas las filas de datos (excluyendo el encabezado).
     */
    private List<List<Object>> readAllRows() throws Exception {
        ValueRange vr = sheets.spreadsheets().values().get(spreadsheetId, sheetName + "!A2:M").execute();
        return vr.getValues() == null ? new java.util.ArrayList<>() : vr.getValues();
    }

    /**
     * Encuentra el índice de fila (basado en 1) para un ID dado.
     */
    private Integer findRowIndex1Based(String id) throws Exception {
        List<List<Object>> rows = readAllRows();
        for (int i=0;i<rows.size();i++) {
            List<Object> row = rows.get(i);
            if (row.size()>0 && id.equals(String.valueOf(row.get(0)))) {
                return i + 2; // +2 porque los datos empiezan en la fila 2 (después del encabezado)
            }
        }
        return null;
    }

    // Implementación de los métodos de GenericRepository

    @Override
    public Order create(Order entity) throws Exception {
        entity.id = java.util.UUID.randomUUID().toString();
        entity.createdAt = Instant.now();
        ValueRange body = new ValueRange().setValues(java.util.Collections.singletonList(toRow(entity)));
        sheets.spreadsheets().values()
                .append(spreadsheetId, sheetName + "!A:M", body)
                .setValueInputOption("RAW")
                .setInsertDataOption("INSERT_ROWS")
                .execute();
        return entity;
    }

    @Override
    public Optional<Order> findById(String id) throws Exception {
        List<List<Object>> rows = readAllRows();
        for (int i=0;i<rows.size();i++) {
            List<Object> row = rows.get(i);
            if (row.size()>0 && id.equals(String.valueOf(row.get(0)))) {
                return Optional.of(fromRow(row));
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Order> listAll(int limit) throws Exception {
        List<List<Object>> rows = readAllRows();
        return rows.stream()
                .limit(limit>0? limit: rows.size())
                .map(OrderRepositoryImpl::fromRow)
                .collect(Collectors.toList());
    }

    @Override
    public boolean update(String id, Order entity) throws Exception {
        Integer row = findRowIndex1Based(id);
        if (row == null) return false;
        entity.id = id;
        if (entity.createdAt == null) entity.createdAt = Instant.now();
        ValueRange vr = new ValueRange().setValues(java.util.Collections.singletonList(toRow(entity)));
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
