package md.ulim.serviceauto.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import md.ulim.serviceauto.model.RepairOrder;
import md.ulim.serviceauto.model.ServiceCatalog;

/**
 * Lucrul cu baza de date locală SQLite.
 * Creează tabela REPAIR_ORDERS și realizează operațiile CRUD:
 * adăugare, citire, modificare și ștergere a comenzilor.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "service_auto.db";
    private static final int DATABASE_VERSION = 1;

    // Numele tabelei și ale coloanelor
    public static final String TABLE_ORDERS = "repair_orders";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_CLIENT_NAME = "client_name";
    public static final String COLUMN_CLIENT_PHONE = "client_phone";
    public static final String COLUMN_CAR_BRAND = "car_brand";
    public static final String COLUMN_CAR_MODEL = "car_model";
    public static final String COLUMN_PLATE_NUMBER = "plate_number";
    public static final String COLUMN_CAR_YEAR = "car_year";
    public static final String COLUMN_FUEL_TYPE = "fuel_type";
    public static final String COLUMN_MILEAGE = "mileage";
    public static final String COLUMN_SERVICES = "services";
    public static final String COLUMN_DESCRIPTION = "description";
    public static final String COLUMN_PARTS_COST = "parts_cost";
    public static final String COLUMN_URGENT = "urgent";
    public static final String COLUMN_DISCOUNT = "discount";
    public static final String COLUMN_TOTAL_COST = "total_cost";
    public static final String COLUMN_RECEIVE_DATE = "receive_date";
    public static final String COLUMN_STATUS = "status";

    private static final String SQL_CREATE_TABLE =
            "CREATE TABLE " + TABLE_ORDERS + " ("
                    + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COLUMN_CLIENT_NAME + " TEXT NOT NULL, "
                    + COLUMN_CLIENT_PHONE + " TEXT NOT NULL, "
                    + COLUMN_CAR_BRAND + " TEXT NOT NULL, "
                    + COLUMN_CAR_MODEL + " TEXT NOT NULL, "
                    + COLUMN_PLATE_NUMBER + " TEXT NOT NULL, "
                    + COLUMN_CAR_YEAR + " INTEGER, "
                    + COLUMN_FUEL_TYPE + " TEXT, "
                    + COLUMN_MILEAGE + " INTEGER, "
                    + COLUMN_SERVICES + " TEXT, "
                    + COLUMN_DESCRIPTION + " TEXT, "
                    + COLUMN_PARTS_COST + " REAL, "
                    + COLUMN_URGENT + " INTEGER, "
                    + COLUMN_DISCOUNT + " INTEGER, "
                    + COLUMN_TOTAL_COST + " REAL, "
                    + COLUMN_RECEIVE_DATE + " TEXT, "
                    + COLUMN_STATUS + " TEXT)";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /** Se apelează o singură dată – la prima creare a bazei de date. */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_TABLE);
        insertSampleData(db);
    }

    /** Se apelează când crește DATABASE_VERSION: tabela se creează din nou. */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ORDERS);
        onCreate(db);
    }

    // =====================================================================
    //  Operații CRUD
    // =====================================================================

    /** Adaugă o comandă nouă și returnează id-ul ei (sau -1 la eroare). */
    public long insertOrder(RepairOrder order) {
        SQLiteDatabase db = getWritableDatabase();
        return db.insert(TABLE_ORDERS, null, toContentValues(order));
    }

    /** Modifică o comandă existentă; returnează numărul de rânduri modificate. */
    public int updateOrder(RepairOrder order) {
        SQLiteDatabase db = getWritableDatabase();
        return db.update(TABLE_ORDERS, toContentValues(order),
                COLUMN_ID + " = ?", new String[]{String.valueOf(order.getId())});
    }

    /** Modifică doar statusul comenzii. */
    public int updateStatus(long orderId, String newStatus) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_STATUS, newStatus);
        return db.update(TABLE_ORDERS, values,
                COLUMN_ID + " = ?", new String[]{String.valueOf(orderId)});
    }

    /** Șterge comanda cu id-ul indicat. */
    public int deleteOrder(long orderId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_ORDERS, COLUMN_ID + " = ?",
                new String[]{String.valueOf(orderId)});
    }

    /** Citește toate comenzile din baza de date. */
    public List<RepairOrder> getAllOrders() {
        List<RepairOrder> orders = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_ORDERS, null, null, null,
                null, null, COLUMN_ID + " DESC");
        while (cursor.moveToNext()) {
            orders.add(readOrder(cursor));
        }
        cursor.close();
        return orders;
    }

    /** Citește o singură comandă după id; returnează null dacă nu există. */
    public RepairOrder getOrderById(long orderId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_ORDERS, null, COLUMN_ID + " = ?",
                new String[]{String.valueOf(orderId)}, null, null, null);
        RepairOrder order = null;
        if (cursor.moveToFirst()) {
            order = readOrder(cursor);
        }
        cursor.close();
        return order;
    }

    // =====================================================================
    //  Metode auxiliare
    // =====================================================================

    /** Transformă obiectul RepairOrder în perechi „coloană – valoare”. */
    private ContentValues toContentValues(RepairOrder order) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_CLIENT_NAME, order.getClientName());
        values.put(COLUMN_CLIENT_PHONE, order.getClientPhone());
        values.put(COLUMN_CAR_BRAND, order.getCarBrand());
        values.put(COLUMN_CAR_MODEL, order.getCarModel());
        values.put(COLUMN_PLATE_NUMBER, order.getPlateNumber());
        values.put(COLUMN_CAR_YEAR, order.getCarYear());
        values.put(COLUMN_FUEL_TYPE, order.getFuelType());
        values.put(COLUMN_MILEAGE, order.getMileage());
        values.put(COLUMN_SERVICES, order.getServices());
        values.put(COLUMN_DESCRIPTION, order.getDescription());
        values.put(COLUMN_PARTS_COST, order.getPartsCost());
        values.put(COLUMN_URGENT, order.isUrgent() ? 1 : 0);
        values.put(COLUMN_DISCOUNT, order.getDiscountPercent());
        values.put(COLUMN_TOTAL_COST, order.getTotalCost());
        values.put(COLUMN_RECEIVE_DATE, order.getReceiveDate());
        values.put(COLUMN_STATUS, order.getStatus());
        return values;
    }

    /** Creează un obiect RepairOrder din rândul curent al cursorului. */
    private RepairOrder readOrder(Cursor cursor) {
        RepairOrder order = new RepairOrder();
        order.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)));
        order.setClientName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CLIENT_NAME)));
        order.setClientPhone(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CLIENT_PHONE)));
        order.setCarBrand(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CAR_BRAND)));
        order.setCarModel(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CAR_MODEL)));
        order.setPlateNumber(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PLATE_NUMBER)));
        order.setCarYear(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_CAR_YEAR)));
        order.setFuelType(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_FUEL_TYPE)));
        order.setMileage(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_MILEAGE)));
        order.setServices(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SERVICES)));
        order.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION)));
        order.setPartsCost(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_PARTS_COST)));
        order.setUrgent(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_URGENT)) == 1);
        order.setDiscountPercent(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_DISCOUNT)));
        order.setTotalCost(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_TOTAL_COST)));
        order.setReceiveDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_RECEIVE_DATE)));
        order.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
        return order;
    }

    /** Date fictive, adăugate la prima lansare, ca lista să nu fie goală. */
    private void insertSampleData(SQLiteDatabase db) {
        RepairOrder[] samples = {
                createSample("Ion Popescu", "069123456", "Dacia", "Logan", "ABC 123", 2014,
                        ServiceCatalog.FUEL_PETROL, 185000,
                        new String[]{"Schimb ulei și filtre", "Reparație frâne"},
                        "Zgomot la frânare, schimbul uleiului planificat.", 850, false, 0,
                        "02.12.2026", ServiceCatalog.STATUS_DONE),
                createSample("Maria Rusu", "078456789", "Toyota", "Corolla", "KLM 456", 2018,
                        ServiceCatalog.FUEL_HYBRID, 96000,
                        new String[]{"Diagnoză computerizată", "Lucrări electrice"},
                        "Se aprinde indicatorul Check Engine.", 0, true, 0,
                        "05.12.2026", ServiceCatalog.STATUS_IN_PROGRESS),
                createSample("Andrei Ceban", "060987654", "Volkswagen", "Passat", "CDE 789", 2011,
                        ServiceCatalog.FUEL_DIESEL, 287000,
                        new String[]{"Reparație suspensie", "Geometria roților"},
                        "Bătăi în partea din față la denivelări.", 2400, false, 10,
                        "06.12.2026", ServiceCatalog.STATUS_RECEIVED),
                createSample("Elena Lungu", "069222333", "Skoda", "Octavia", "MNO 321", 2016,
                        ServiceCatalog.FUEL_DIESEL, 210000,
                        new String[]{"Schimb ulei și filtre", "Încărcare climatizare"},
                        "Climatizarea nu răcește.", 300, false, 5,
                        "28.11.2026", ServiceCatalog.STATUS_DONE),
                createSample("Victor Moraru", "079111222", "BMW", "X5", "PRS 654", 2019,
                        ServiceCatalog.FUEL_PETROL, 74000,
                        new String[]{"Tinichigerie și vopsire"},
                        "Zgârietură pe ușa din dreapta după accident ușor.", 1500, true, 0,
                        "08.12.2026", ServiceCatalog.STATUS_IN_PROGRESS),
                createSample("Natalia Ursu", "068555777", "Renault", "Megane", "TUV 987", 2013,
                        ServiceCatalog.FUEL_PETROL, 199000,
                        new String[]{"Diagnoză computerizată"},
                        "Motorul pornește greu dimineața.", 0, false, 0,
                        "09.12.2026", ServiceCatalog.STATUS_RECEIVED)
        };
        for (RepairOrder order : samples) {
            db.insert(TABLE_ORDERS, null, toContentValues(order));
        }
    }

    private RepairOrder createSample(String client, String phone, String brand, String model,
                                     String plate, int year, String fuel, int mileage,
                                     String[] services, String description, double partsCost,
                                     boolean urgent, int discount, String date, String status) {
        RepairOrder order = new RepairOrder();
        order.setClientName(client);
        order.setClientPhone(phone);
        order.setCarBrand(brand);
        order.setCarModel(model);
        order.setPlateNumber(plate);
        order.setCarYear(year);
        order.setFuelType(fuel);
        order.setMileage(mileage);
        order.setServicesList(Arrays.asList(services));
        order.setDescription(description);
        order.setPartsCost(partsCost);
        order.setUrgent(urgent);
        order.setDiscountPercent(discount);
        double servicesSum = ServiceCatalog.calculateServicesSum(Arrays.asList(services));
        order.setTotalCost(ServiceCatalog.calculateTotal(servicesSum, partsCost, urgent, discount));
        order.setReceiveDate(date);
        order.setStatus(status);
        return order;
    }
}
