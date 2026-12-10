package md.ulim.serviceauto.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Comanda de reparație din service-ul auto.
 * Un obiect reunește datele despre client, automobil și lucrările de reparație.
 */
public class RepairOrder {

    /** Separatorul folosit la salvarea listei de servicii într-o singură coloană TEXT. */
    public static final String SERVICES_SEPARATOR = ";";

    private long id;

    // Date despre client
    private String clientName;
    private String clientPhone;

    // Date despre automobil
    private String carBrand;
    private String carModel;
    private String plateNumber;
    private int carYear;
    private String fuelType;
    private int mileage;

    // Date despre lucrările de reparație
    private String services;        // ex.: "Diagnoză computerizată;Reparație frâne"
    private String description;
    private double partsCost;
    private boolean urgent;
    private int discountPercent;
    private double totalCost;
    private String receiveDate;     // format dd.MM.yyyy
    private String status;

    public RepairOrder() {
        // Constructor gol, folosit la citirea din baza de date
    }

    /** Denumirea completă a automobilului, ex.: "Dacia Logan". */
    public String getCarTitle() {
        return carBrand + " " + carModel;
    }

    /** Lista serviciilor sub formă de colecție. */
    public List<String> getServicesList() {
        if (services == null || services.trim().isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(services.split(SERVICES_SEPARATOR)));
    }

    /** Salvează lista serviciilor într-un singur șir de caractere. */
    public void setServicesList(List<String> serviceNames) {
        this.services = String.join(SERVICES_SEPARATOR, serviceNames);
    }

    // ---------- Getteri și setteri ----------

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getClientName() {
        return clientName;
    }

    public void setClientName(String clientName) {
        this.clientName = clientName;
    }

    public String getClientPhone() {
        return clientPhone;
    }

    public void setClientPhone(String clientPhone) {
        this.clientPhone = clientPhone;
    }

    public String getCarBrand() {
        return carBrand;
    }

    public void setCarBrand(String carBrand) {
        this.carBrand = carBrand;
    }

    public String getCarModel() {
        return carModel;
    }

    public void setCarModel(String carModel) {
        this.carModel = carModel;
    }

    public String getPlateNumber() {
        return plateNumber;
    }

    public void setPlateNumber(String plateNumber) {
        this.plateNumber = plateNumber;
    }

    public int getCarYear() {
        return carYear;
    }

    public void setCarYear(int carYear) {
        this.carYear = carYear;
    }

    public String getFuelType() {
        return fuelType;
    }

    public void setFuelType(String fuelType) {
        this.fuelType = fuelType;
    }

    public int getMileage() {
        return mileage;
    }

    public void setMileage(int mileage) {
        this.mileage = mileage;
    }

    public String getServices() {
        return services;
    }

    public void setServices(String services) {
        this.services = services;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPartsCost() {
        return partsCost;
    }

    public void setPartsCost(double partsCost) {
        this.partsCost = partsCost;
    }

    public boolean isUrgent() {
        return urgent;
    }

    public void setUrgent(boolean urgent) {
        this.urgent = urgent;
    }

    public int getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(int discountPercent) {
        this.discountPercent = discountPercent;
    }

    public double getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(double totalCost) {
        this.totalCost = totalCost;
    }

    public String getReceiveDate() {
        return receiveDate;
    }

    public void setReceiveDate(String receiveDate) {
        this.receiveDate = receiveDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
